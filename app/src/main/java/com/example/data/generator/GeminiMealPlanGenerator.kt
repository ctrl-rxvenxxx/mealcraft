package com.example.data.generator

import android.util.Log
import com.example.domain.DayOfWeekPlan
import com.example.domain.DinnerBalance
import com.example.domain.GroceryItem
import com.example.domain.Meal
import com.example.domain.MealIllustrationKind
import com.example.domain.MealIngredient
import com.example.domain.MealSlot
import com.example.domain.PlanPreferences
import com.example.domain.StoreSection
import com.example.domain.WeeklyMealPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

private const val TAG = "GeminiMealPlanGen"
private const val GEMINI_PRIMARY_MODEL = "gemini-3.8-flash"
private const val GEMINI_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val AI_TIMEOUT_MS = 60_000L
private const val PRIMARY_ATTEMPT_TIMEOUT_MS = 15_000L

class GeminiMealPlanGenerator(
    private val groceryBuilder: SampleMealPlanGenerator = SampleMealPlanGenerator()
) : MealPlanGenerator {

    @Volatile
    private var preferLiteForSession: Boolean = false

    private val ingredientSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Normalized ingredient name shared across meals"),
            "quantityPerPerson" to Schema.double(description = "Numeric quantity per 1 person"),
            "unit" to Schema.string(description = "Short unit: cup, tbsp, whole, lb, oz, slice"),
            "storeSection" to Schema.enumeration(
                values = StoreSection.entries.map { it.name },
                description = "Grocery store aisle section"
            ),
            "estimatedCostPerPerson" to Schema.double(description = "Estimated USD cost per 1 person")
        )
    )

    private val mealOutlineSchema = Schema.obj(
        properties = mapOf(
            "day" to Schema.enumeration(DayOfWeekPlan.entries.map { it.name }),
            "slot" to Schema.enumeration(MealSlot.entries.map { it.name }),
            "title" to Schema.string(description = "Short appetizing meal title"),
            "subtitle" to Schema.string(description = "Short 1-line description"),
            "prepMinutes" to Schema.integer(description = "Prep time in minutes"),
            "cookMinutes" to Schema.integer(description = "Cook time in minutes"),
            "caloriesPerServing" to Schema.integer(description = "Calories per serving"),
            "proteinGrams" to Schema.integer(description = "Protein grams per serving"),
            "carbsGrams" to Schema.integer(description = "Carbs grams per serving"),
            "fatGrams" to Schema.integer(description = "Fat grams per serving"),
            "isLeftoverMeal" to Schema.boolean(description = "True if reusing leftovers from an earlier day"),
            "leftoverSourceDay" to Schema.string(description = "Day name like MONDAY if isLeftoverMeal is true", nullable = true),
            "leftoverSourceMealTitle" to Schema.string(description = "Earlier meal title if isLeftoverMeal is true", nullable = true),
            "sharedIngredients" to Schema.array(
                items = Schema.string(),
                description = "2-3 key shared ingredient names"
            ),
            "dinnerProteinSource" to Schema.string(description = "Primary protein for dinner", nullable = true),
            "dinnerCarbSource" to Schema.string(description = "Primary carb for dinner", nullable = true),
            "dinnerVegetableSource" to Schema.string(description = "Vegetables for dinner", nullable = true),
            "dinnerVeggieServings" to Schema.integer(description = "Vegetable servings in dinner (0 for non-dinner)"),
            "illustrationKind" to Schema.enumeration(MealIllustrationKind.entries.map { it.name })
        ),
        optionalProperties = listOf(
            "leftoverSourceDay",
            "leftoverSourceMealTitle",
            "dinnerProteinSource",
            "dinnerCarbSource",
            "dinnerVegetableSource",
            "dinnerVeggieServings"
        )
    )

    private val mealSchema = Schema.obj(
        properties = mapOf(
            "day" to Schema.enumeration(DayOfWeekPlan.entries.map { it.name }),
            "slot" to Schema.enumeration(MealSlot.entries.map { it.name }),
            "title" to Schema.string(description = "Short appetizing meal title"),
            "subtitle" to Schema.string(description = "1-line description highlighting key ingredients or leftover reuse"),
            "prepMinutes" to Schema.integer(description = "Estimated prep time in minutes"),
            "cookMinutes" to Schema.integer(description = "Estimated cook time in minutes"),
            "caloriesPerServing" to Schema.integer(description = "Estimated calories per single serving"),
            "proteinGrams" to Schema.integer(description = "Protein grams per serving"),
            "carbsGrams" to Schema.integer(description = "Carbohydrates grams per serving"),
            "fatGrams" to Schema.integer(description = "Fat grams per serving"),
            "isLeftoverMeal" to Schema.boolean(description = "True if this meal reuses leftovers from an earlier day"),
            "leftoverSourceDay" to Schema.string(description = "Day name like MONDAY if isLeftoverMeal is true", nullable = true),
            "leftoverSourceMealTitle" to Schema.string(description = "Title of earlier meal reused if isLeftoverMeal is true", nullable = true),
            "sharedIngredients" to Schema.array(
                items = Schema.string(),
                description = "Ingredients in this meal shared with other meals this week"
            ),
            "dinnerProteinSource" to Schema.string(description = "Primary protein for dinner balance", nullable = true),
            "dinnerCarbSource" to Schema.string(description = "Primary carb for dinner balance", nullable = true),
            "dinnerVegetableSource" to Schema.string(description = "Vegetables for dinner balance", nullable = true),
            "dinnerVeggieServings" to Schema.integer(description = "Vegetable servings in dinner (0 for non-dinner)"),
            "illustrationKind" to Schema.enumeration(MealIllustrationKind.entries.map { it.name }),
            "ingredients" to Schema.array(items = ingredientSchema),
            "steps" to Schema.array(items = Schema.string(), description = "3-4 concise step-by-step instructions")
        ),
        optionalProperties = listOf(
            "leftoverSourceDay",
            "leftoverSourceMealTitle",
            "dinnerProteinSource",
            "dinnerCarbSource",
            "dinnerVegetableSource",
            "dinnerVeggieServings"
        )
    )

    private val recipeDetailsItemSchema = Schema.obj(
        properties = mapOf(
            "day" to Schema.enumeration(DayOfWeekPlan.entries.map { it.name }),
            "slot" to Schema.enumeration(MealSlot.entries.map { it.name }),
            "ingredients" to Schema.array(
                items = ingredientSchema,
                description = "3-5 core ingredients with per-person quantities"
            ),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "3-4 concise cooking steps"
            )
        )
    )

    private val weeklyOutlineSchema = Schema.obj(
        properties = mapOf(
            "meals" to Schema.array(
                items = mealOutlineSchema,
                description = "28 meals: Monday through Sunday, each with BREAKFAST, LUNCH, DINNER, SNACK"
            )
        )
    )

    private val recipeBatchSchema = Schema.obj(
        properties = mapOf(
            "recipes" to Schema.array(
                items = recipeDetailsItemSchema,
                description = "Recipe ingredients and steps for each meal in this batch"
            )
        )
    )

    private val swapOptionsSchema = Schema.obj(
        properties = mapOf(
            "alternatives" to Schema.array(
                items = mealSchema,
                description = "3 distinct alternative meals matching the slot and constraints"
            )
        )
    )

    private val outlinePrimaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyOutlineSchema
            }
        )
    }

    private val outlineFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyOutlineSchema
            }
        )
    }

    private val batchFastModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recipeBatchSchema
            }
        )
    }

    private val batchBackupModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recipeBatchSchema
            }
        )
    }

    private val swapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = swapOptionsSchema
            }
        )
    }

    private val swapFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = swapOptionsSchema
            }
        )
    }

    override suspend fun generateWeeklyPlan(preferences: PlanPreferences): WeeklyMealPlan {
        // Phase 1: Compact 28-meal weekly blueprint (cohesive shared ingredients, leftovers, nutrition)
        val outlinePrompt = buildWeeklyPrompt(preferences)
        val outlineRoot = generateJsonWithFallback(
            primary = if (preferLiteForSession) outlineFallbackModel else outlinePrimaryModel,
            fallback = if (preferLiteForSession) outlinePrimaryModel else outlineFallbackModel,
            prompt = outlinePrompt,
            taskLabel = "weekly plan outline",
            usingPrimaryFirst = !preferLiteForSession
        )

        val outlineMeals = parseMealsArray(outlineRoot.optJSONArray("meals") ?: JSONArray(), preferences)
            .distinctBy { it.id }
        if (outlineMeals.isEmpty()) {
            throw IllegalStateException("Gemini returned zero meals. Please try generating again.")
        }

        // Phase 2: Expand ingredients & steps in 2 parallel half-week batches to avoid burst rate-limits
        val dayBatches = listOf(
            listOf(DayOfWeekPlan.MONDAY, DayOfWeekPlan.TUESDAY, DayOfWeekPlan.WEDNESDAY, DayOfWeekPlan.THURSDAY),
            listOf(DayOfWeekPlan.FRIDAY, DayOfWeekPlan.SATURDAY, DayOfWeekPlan.SUNDAY)
        )

        val detailsByKey: Map<String, Pair<List<MealIngredient>, List<String>>> = coroutineScope {
            dayBatches.mapNotNull { days ->
                val batchMeals = outlineMeals.filter { it.day in days }
                if (batchMeals.isEmpty()) return@mapNotNull null
                async {
                    try {
                        val batchPrompt = buildRecipeBatchPrompt(batchMeals, preferences)
                        val batchRoot = generateJsonWithFallback(
                            primary = batchFastModel,
                            fallback = batchBackupModel,
                            prompt = batchPrompt,
                            taskLabel = "recipe details (${days.first().shortLabel}-${days.last().shortLabel})",
                            usingPrimaryFirst = false
                        )
                        parseRecipeBatch(batchRoot)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Batch expansion fallback used for ${days.first().shortLabel}-${days.last().shortLabel}", e)
                        emptyMap()
                    }
                }
            }.awaitAll().fold(mutableMapOf<String, Pair<List<MealIngredient>, List<String>>>()) { acc, map ->
                acc.putAll(map)
                acc
            }
        }

        val people = preferences.peopleCount.coerceAtLeast(1)
        val completeMeals = outlineMeals.map { meal ->
            val key = "${meal.day.name}_${meal.slot.name}"
            val details = detailsByKey[key]
            val ingredients = details?.first?.takeIf { it.isNotEmpty() } ?: fallbackIngredientsFor(meal)
            val steps = details?.second?.takeIf { it.isNotEmpty() } ?: fallbackStepsFor(meal)
            val estCost = ((ingredients.sumOf { it.estimatedCostPerPerson } * people) * 100).roundToInt() / 100.0
            meal.copy(
                ingredients = ingredients,
                steps = steps,
                estimatedCostForHousehold = estCost
            )
        }

        val groceries = buildGroceryListFromMeals(completeMeals, preferences.peopleCount)
        val totalCost = groceries.sumOf { it.estimatedCost }

        return WeeklyMealPlan(
            preferences = preferences,
            meals = completeMeals,
            groceryList = groceries,
            totalEstimatedCost = totalCost,
            leftoverMealCount = completeMeals.count { it.isLeftoverMeal },
            sharedIngredientCount = groceries.count { it.usedInMealCount >= 2 },
            isSampleNoticeVisible = false,
            isAiGenerated = true
        )
    }

    override suspend fun getSwapAlternatives(currentMeal: Meal, preferences: PlanPreferences): List<Meal> {
        val maxTime = if (currentMeal.day.isWeekend) preferences.weekendMaxMinutes else preferences.weekdayMaxMinutes
        val dietaryList = if (preferences.dietaryTags.isEmpty()) "None" else preferences.dietaryTags.joinToString(", ") { it.label }
        val prompt = """
            Generate 3 distinct alternative ${currentMeal.slot.label} recipes for ${currentMeal.day.fullName} replacing "${currentMeal.title}".
            Requirements:
            - Household size: ${preferences.peopleCount} people (provide per-person ingredient quantities)
            - Dietary needs: $dietaryList
            - Allergies / exclusions: ${preferences.customAllergiesOrNotes.ifBlank { "None" }}
            - Cooking skill: ${preferences.cookingSkill.label}
            - Max prep + cook time: $maxTime minutes
            - Weekly budget target: $${preferences.weeklyBudgetDollars}
            ${if (currentMeal.slot == MealSlot.DINNER) "- Must be a balanced dinner with dinnerProteinSource, dinnerCarbSource, dinnerVegetableSource, and dinnerVeggieServings." else ""}
            - Set day = "${currentMeal.day.name}" and slot = "${currentMeal.slot.name}".
            - Keep each recipe concise: 3-5 ingredients and 3-4 short steps.
        """.trimIndent()

        val root = generateJsonWithFallback(
            primary = if (preferLiteForSession) swapFallbackModel else swapModel,
            fallback = if (preferLiteForSession) swapModel else swapFallbackModel,
            prompt = prompt,
            taskLabel = "meal swap",
            usingPrimaryFirst = !preferLiteForSession
        )

        val arr = root.optJSONArray("alternatives") ?: JSONArray()
        return parseMealsArray(arr, preferences)
            .map { alt -> alt.copy(id = currentMeal.id) }
            .take(3)
    }

    private suspend fun streamValidatedJson(model: GenerativeModel, prompt: String): JSONObject {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            sb.append(chunk.text.orEmpty())
        }
        val text = sb.toString().trim()
        if (text.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return JSONObject(text)
    }

    private suspend fun generateJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
        taskLabel: String,
        usingPrimaryFirst: Boolean = true
    ): JSONObject {
        return try {
            withTimeout(AI_TIMEOUT_MS) {
                try {
                    val primaryObj = withTimeoutOrNull(PRIMARY_ATTEMPT_TIMEOUT_MS) {
                        streamValidatedJson(primary, prompt)
                    }
                    if (primaryObj != null) {
                        return@withTimeout primaryObj
                    }
                    if (usingPrimaryFirst) preferLiteForSession = true
                    Log.w(TAG, "First model exceeded ${PRIMARY_ATTEMPT_TIMEOUT_MS}ms for $taskLabel; switching to backup model")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isAuthOrConfigError(e)) throw e
                    if (usingPrimaryFirst) preferLiteForSession = true
                    Log.w(TAG, "First model failed for $taskLabel (${e::class.simpleName}: ${e.message}); switching to backup model", e)
                    delay(500L)
                }

                try {
                    streamValidatedJson(fallback, prompt)
                } catch (e2: CancellationException) {
                    throw e2
                } catch (e2: Exception) {
                    if (isAuthOrConfigError(e2)) throw e2
                    Log.w(TAG, "Backup model failed for $taskLabel (${e2::class.simpleName}: ${e2.message}); retrying once", e2)
                    delay(1000L)
                    streamValidatedJson(fallback, prompt)
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini $taskLabel timed out", e)
            throw IllegalStateException("Gemini took longer than 60 seconds for $taskLabel. Please tap Retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini $taskLabel failed", e)
            val friendlyMessage = when {
                isAuthOrConfigError(e) ->
                    "Firebase App Check or AI authorization failed (${e.localizedMessage ?: "403"}). Try restarting the app."
                isTransientDemandError(e) ->
                    "Gemini servers are temporarily busy. Please tap Retry in a moment."
                else ->
                    e.localizedMessage ?: "Failed to generate $taskLabel with Gemini."
            }
            throw IllegalStateException(friendlyMessage)
        }
    }

    private fun isAuthOrConfigError(error: Throwable): Boolean {
        val msg = "${error.message} ${error.cause?.message}".lowercase()
        return msg.contains("403") ||
            msg.contains("app check") ||
            msg.contains("appcheck") ||
            msg.contains("permission_denied") ||
            msg.contains("api key")
    }

    private fun isTransientDemandError(error: Throwable): Boolean {
        val msg = "${error.message} ${error.cause?.message}".lowercase()
        return msg.contains("high demand") ||
            msg.contains("503") ||
            msg.contains("unavailable") ||
            msg.contains("overloaded") ||
            msg.contains("temporarily") ||
            msg.contains("resource exhausted") ||
            msg.contains("429") ||
            msg.contains("try again")
    }

    private fun buildRecipeBatchPrompt(meals: List<Meal>, preferences: PlanPreferences): String {
        val dietaryStr = if (preferences.dietaryTags.isEmpty()) "None" else preferences.dietaryTags.joinToString(", ") { it.label }
        val mealSummary = meals.joinToString("\n") { m ->
            val shared = if (m.sharedIngredients.isEmpty()) "" else " | shared: ${m.sharedIngredients.joinToString(", ")}"
            val leftover = if (m.isLeftoverMeal) " | leftovers from ${m.leftoverSourceMealTitle ?: m.leftoverSourceDay?.fullName}" else ""
            val balance = m.dinnerBalance?.let { " | protein: ${it.proteinSource}, carb: ${it.carbSource}, veg: ${it.vegetableSource}" } ?: ""
            "- ${m.day.name} ${m.slot.name}: \"${m.title}\" (${m.subtitle})$shared$leftover$balance"
        }
        return """
            Expand the following planned meals with concise ingredients and cooking steps.
            Household: ${preferences.peopleCount} people | Diet: $dietaryStr | Allergies: ${preferences.customAllergiesOrNotes.ifBlank { "None" }} | Skill: ${preferences.cookingSkill.label} | Budget: $${preferences.weeklyBudgetDollars}/week.
            Rules:
            - Output an entry in "recipes" for EVERY meal listed below with exact matching day and slot.
            - Use consistent exact ingredient names matching the shared ingredients so groceries combine cleanly.
            - Provide 3-5 core ingredients per meal with realistic per-person quantities and estimatedCostPerPerson.
            - Provide 3-4 short practical cooking steps per meal.

            Meals:
            $mealSummary
        """.trimIndent()
    }

    private fun parseRecipeBatch(root: JSONObject): Map<String, Pair<List<MealIngredient>, List<String>>> {
        val arr = root.optJSONArray("recipes") ?: JSONArray()
        val result = mutableMapOf<String, Pair<List<MealIngredient>, List<String>>>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val dayName = obj.optString("day", "MONDAY")
            val slotName = obj.optString("slot", "BREAKFAST")
            val key = "${dayName}_${slotName}"
            val ingArr = obj.optJSONArray("ingredients") ?: JSONArray()
            val ingList = List(ingArr.length()) { idx ->
                val ingObj = ingArr.getJSONObject(idx)
                val sectionName = ingObj.optString("storeSection", "PRODUCE")
                val section = StoreSection.entries.firstOrNull { it.name == sectionName } ?: StoreSection.PRODUCE
                MealIngredient(
                    name = ingObj.optString("name", "Ingredient"),
                    quantityPerPerson = ingObj.optDouble("quantityPerPerson", 1.0).coerceAtLeast(0.1),
                    unit = ingObj.optString("unit", "serving"),
                    storeSection = section,
                    estimatedCostPerPerson = ingObj.optDouble("estimatedCostPerPerson", 0.75).coerceAtLeast(0.0)
                )
            }
            val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
            val stepsList = List(stepsArr.length()) { idx -> stepsArr.optString(idx) }.filter { it.isNotBlank() }
            result[key] = ingList to stepsList
        }
        return result
    }

    private fun fallbackIngredientsFor(meal: Meal): List<MealIngredient> {
        val names = meal.sharedIngredients.ifEmpty { listOf(meal.title) }
        return names.map { name ->
            MealIngredient(
                name = name,
                quantityPerPerson = 1.0,
                unit = "portion",
                storeSection = StoreSection.PRODUCE,
                estimatedCostPerPerson = 1.25
            )
        }
    }

    private fun fallbackStepsFor(meal: Meal): List<String> = listOf(
        "Gather and prep ${meal.sharedIngredients.joinToString(", ").ifBlank { "ingredients" }} (${meal.prepMinutes} min).",
        "Cook or assemble ${meal.title} according to your ${meal.slot.label.lowercase()} prep (${meal.cookMinutes} min).",
        "Plate and serve warm."
    )

    override fun buildGroceryListFromMeals(meals: List<Meal>, peopleCount: Int): List<GroceryItem> {
        return groceryBuilder.buildGroceryListFromMeals(meals, peopleCount)
    }

    private fun buildWeeklyPrompt(preferences: PlanPreferences): String {
        val dietaryStr = if (preferences.dietaryTags.isEmpty()) {
            "No strict restrictions"
        } else {
            preferences.dietaryTags.joinToString(", ") { it.label }
        }
        val exclusionsStr = preferences.customAllergiesOrNotes.ifBlank { "None" }

        return """
            Create a complete, practical 7-day weekly meal plan (MONDAY through SUNDAY) for ${preferences.peopleCount} people.
            User profile:
            - Dietary needs: $dietaryStr
            - Allergies / foods to avoid: $exclusionsStr
            - Weekly grocery budget: $${preferences.weeklyBudgetDollars} USD total for ${preferences.peopleCount} people
            - Cooking skill: ${preferences.cookingSkill.label} (${preferences.cookingSkill.description})
            - Max cooking time (prep + cook): ${preferences.weekdayMaxMinutes} min on weekdays (Mon-Fri), ${preferences.weekendMaxMinutes} min on weekends (Sat-Sun)

            Strict rules:
            1. Produce all 28 meals: for every day MONDAY..SUNDAY include BREAKFAST, LUNCH, DINNER, and SNACK.
            2. Include realistic prepMinutes, cookMinutes, caloriesPerServing, proteinGrams, carbsGrams, fatGrams for every meal.
            3. Keep weekday meals within ${preferences.weekdayMaxMinutes} total minutes and weekend meals within ${preferences.weekendMaxMinutes} total minutes.
            4. Share core ingredients across multiple meals (list 2-3 consistent ingredient names in sharedIngredients like "Baby Spinach", "Quinoa", "Chickpeas", "Bell Peppers", "Sweet Potatoes") to reduce food waste and stay within $${preferences.weeklyBudgetDollars}.
            5. Include at least 2 (ideally 3) meals where isLeftoverMeal = true (e.g., Tuesday Lunch reusing Monday Dinner, Thursday Lunch reusing Wednesday Dinner, Saturday Lunch reusing Friday Dinner) and populate leftoverSourceDay and leftoverSourceMealTitle.
            6. Every single DINNER (all 7 days) must balance protein, carbs, and vegetables, and populate dinnerProteinSource, dinnerCarbSource, dinnerVegetableSource, and dinnerVeggieServings.
            7. Keep titles and subtitles concise and budget-friendly for $${preferences.weeklyBudgetDollars}/week.
        """.trimIndent()
    }

    private fun parseMealsArray(array: JSONArray, preferences: PlanPreferences): List<Meal> {
        val people = preferences.peopleCount.coerceAtLeast(1)
        val parsed = mutableListOf<Meal>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val dayName = obj.optString("day", "MONDAY")
            val slotName = obj.optString("slot", "BREAKFAST")
            val day = DayOfWeekPlan.entries.firstOrNull { it.name == dayName } ?: DayOfWeekPlan.MONDAY
            val slot = MealSlot.entries.firstOrNull { it.name == slotName } ?: MealSlot.BREAKFAST

            val sharedArr = obj.optJSONArray("sharedIngredients") ?: JSONArray()
            val sharedList = List(sharedArr.length()) { idx -> sharedArr.optString(idx) }.filter { it.isNotBlank() }

            val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
            val stepsList = List(stepsArr.length()) { idx -> stepsArr.optString(idx) }.filter { it.isNotBlank() }

            val ingArr = obj.optJSONArray("ingredients") ?: JSONArray()
            val ingList = List(ingArr.length()) { idx ->
                val ingObj = ingArr.getJSONObject(idx)
                val sectionName = ingObj.optString("storeSection", "PRODUCE")
                val section = StoreSection.entries.firstOrNull { it.name == sectionName } ?: StoreSection.PRODUCE
                MealIngredient(
                    name = ingObj.optString("name", "Ingredient"),
                    quantityPerPerson = ingObj.optDouble("quantityPerPerson", 1.0).coerceAtLeast(0.1),
                    unit = ingObj.optString("unit", "serving"),
                    storeSection = section,
                    estimatedCostPerPerson = ingObj.optDouble("estimatedCostPerPerson", 0.75).coerceAtLeast(0.0)
                )
            }

            val proteinG = obj.optInt("proteinGrams", 20)
            val carbsG = obj.optInt("carbsGrams", 45)
            val dinnerProtein = obj.optString("dinnerProteinSource", "").takeIf { it.isNotBlank() && it != "null" }
            val dinnerCarb = obj.optString("dinnerCarbSource", "").takeIf { it.isNotBlank() && it != "null" }
            val dinnerVeg = obj.optString("dinnerVegetableSource", "").takeIf { it.isNotBlank() && it != "null" }

            val dinnerBalance = if (slot == MealSlot.DINNER) {
                DinnerBalance(
                    proteinSource = dinnerProtein ?: "Balanced Protein",
                    carbSource = dinnerCarb ?: "Whole Grains",
                    vegetableSource = dinnerVeg ?: "Seasonal Vegetables",
                    proteinGrams = proteinG,
                    carbsGrams = carbsG,
                    veggiesServings = obj.optInt("dinnerVeggieServings", 2).coerceAtLeast(1)
                )
            } else {
                null
            }

            val isLeftover = obj.optBoolean("isLeftoverMeal", false)
            val sourceDayStr = obj.optString("leftoverSourceDay", "").takeIf { it.isNotBlank() && it != "null" }
            val sourceDay = sourceDayStr?.let { s -> DayOfWeekPlan.entries.firstOrNull { it.name == s } }
            val sourceTitle = obj.optString("leftoverSourceMealTitle", "").takeIf { it.isNotBlank() && it != "null" }

            val kindStr = obj.optString("illustrationKind", "HARVEST_BOWL")
            val kind = MealIllustrationKind.entries.firstOrNull { it.name == kindStr } ?: MealIllustrationKind.HARVEST_BOWL

            val estCostHousehold = ((ingList.sumOf { it.estimatedCostPerPerson } * people) * 100).roundToInt() / 100.0

            parsed.add(
                Meal(
                    id = "${day.name}_${slot.name}",
                    day = day,
                    slot = slot,
                    title = obj.optString("title", "${day.shortLabel} ${slot.label}"),
                    subtitle = obj.optString("subtitle", ""),
                    prepMinutes = obj.optInt("prepMinutes", 10).coerceAtLeast(1),
                    cookMinutes = obj.optInt("cookMinutes", 15).coerceAtLeast(0),
                    caloriesPerServing = obj.optInt("caloriesPerServing", 450).coerceAtLeast(80),
                    proteinGrams = proteinG,
                    carbsGrams = carbsG,
                    fatGrams = obj.optInt("fatGrams", 15),
                    estimatedCostForHousehold = estCostHousehold,
                    isLeftoverMeal = isLeftover,
                    leftoverSourceDay = sourceDay,
                    leftoverSourceMealTitle = sourceTitle,
                    sharedIngredients = sharedList,
                    dinnerBalance = dinnerBalance,
                    ingredients = ingList,
                    steps = stepsList,
                    illustrationKind = kind
                )
            )
        }
        return parsed.sortedWith(compareBy<Meal> { it.day.dayIndex }.thenBy { it.slot.sortOrder })
    }
}
