package com.example.data.generator

import com.example.domain.CookingSkill
import com.example.domain.DayOfWeekPlan
import com.example.domain.DietaryOption
import com.example.domain.DinnerBalance
import com.example.domain.GroceryItem
import com.example.domain.Meal
import com.example.domain.MealIllustrationKind
import com.example.domain.MealIngredient
import com.example.domain.MealSlot
import com.example.domain.PlanPreferences
import com.example.domain.StoreSection
import com.example.domain.WeeklyMealPlan
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Sample / placeholder implementation used when Firebase AI Logic is not enabled.
 * Generates a coherent 7-day (Monday-Sunday) plan with:
 * - Breakfast, Lunch, Dinner, and Snack every day
 * - Prep & cook time respecting weekday/weekend limits
 * - Shared ingredients across multiple days to reduce food waste
 * - 3 leftover-reuse meals (exceeding the >= 2 requirement)
 * - Balanced protein, carbs, and vegetables in all 7 dinners
 * - Store-section grocery list scaled to household size and budget
 */
class SampleMealPlanGenerator : MealPlanGenerator {

    private data class AdaptedTokens(
        val isPlantOnly: Boolean,
        val isVeg: Boolean,
        val isPescatarian: Boolean,
        val isGlutenFree: Boolean,
        val isDairyFree: Boolean,
        val isNutFree: Boolean,
        val isHighProtein: Boolean,
        val excludedWords: List<String>,
        val budgetFactor: Double
    ) {
        val milk: String get() = if (isDairyFree || isPlantOnly) "Unsweetened Oat Milk" else "Whole or 2% Milk"
        val yogurt: String get() = if (isDairyFree || isPlantOnly) "Coconut Greek Yogurt" else "Plain Greek Yogurt"
        val fetaOrAlt: String get() = if (isDairyFree || isPlantOnly) "Avocado & Lemon Dressing" else "Crumbled Feta"
        val nutButter: String get() = if (isNutFree) "Sunflower Seed Butter" else "Almond Butter"
        val nutsOrSeeds: String get() = if (isNutFree) "Roasted Pumpkin Seeds" else "Sliced Almonds"
        val bread: String get() = if (isGlutenFree) "Gluten-Free Seeded Bread" else "Whole Grain Sourdough"
        val tortilla: String get() = if (isGlutenFree) "Corn Tortillas" else "Whole Wheat Tortillas"
        val pasta: String get() = if (isGlutenFree) "Brown Rice Penne" else "Whole Wheat Penne"
        val oats: String get() = if (isGlutenFree) "Certified GF Rolled Oats" else "Old-Fashioned Rolled Oats"

        val primaryPoultryOrAlt: String
            get() = when {
                isPlantOnly || isVeg -> "Organic Firm Tofu"
                isPescatarian -> "Wild Cod Fillet"
                else -> "Chicken Breast"
            }

        val fishOrAlt: String
            get() = when {
                isPlantOnly || isVeg -> "Herb-Crusted Tempeh"
                else -> "Atlantic Salmon Fillet"
            }

        val eggOrAlt: String
            get() = if (isPlantOnly || excludedWords.any { it.contains("egg") }) {
                "Spiced Chickpea Scramble"
            } else {
                "Pasture-Raised Eggs"
            }

        val breakfastEggTitle: String
            get() = if (isPlantOnly || excludedWords.any { it.contains("egg") }) {
                "Herbed Chickpea & Spinach Scramble"
            } else {
                "Herb Garden Egg & Spinach Omelet"
            }
    }

    override suspend fun generateWeeklyPlan(preferences: PlanPreferences): WeeklyMealPlan {
        val tokens = analyzePreferences(preferences)
        val meals = buildWeekMeals(preferences, tokens)
        val groceries = buildGroceryListFromMeals(meals, preferences.peopleCount)
        val totalCost = groceries.sumOf { it.estimatedCost }
        val leftoverCount = meals.count { it.isLeftoverMeal }
        val sharedCount = groceries.count { it.usedInMealCount >= 2 }

        return WeeklyMealPlan(
            preferences = preferences,
            meals = meals,
            groceryList = groceries,
            totalEstimatedCost = totalCost,
            leftoverMealCount = leftoverCount,
            sharedIngredientCount = sharedCount,
            isSampleNoticeVisible = true
        )
    }

    override suspend fun getSwapAlternatives(currentMeal: Meal, preferences: PlanPreferences): List<Meal> {
        val tokens = analyzePreferences(preferences)
        val day = currentMeal.day
        val people = preferences.peopleCount.coerceAtLeast(1)
        val maxTime = if (day.isWeekend) preferences.weekendMaxMinutes else preferences.weekdayMaxMinutes

        val candidates = when (currentMeal.slot) {
            MealSlot.BREAKFAST -> listOf(
                makeBreakfastOats(day, preferences, tokens, variant = 1),
                makeBreakfastOmelet(day, preferences, tokens),
                makeBreakfastParfait(day, preferences, tokens, variant = 1)
            )
            MealSlot.LUNCH -> listOf(
                makeLunchBowl(day, preferences, tokens, variant = 1),
                makeLunchWrap(day, preferences, tokens, isLeftover = false, sourceDay = null, sourceTitle = null),
                makeLunchSalad(day, preferences, tokens)
            )
            MealSlot.DINNER -> listOf(
                makeMondayDinner(day, preferences, tokens),
                makeWednesdayDinner(day, preferences, tokens),
                makeFridayDinner(day, preferences, tokens),
                makeSundayDinner(day, preferences, tokens)
            )
            MealSlot.SNACK -> listOf(
                makeSnackHummus(day, preferences, tokens),
                makeSnackAppleSeeds(day, preferences, tokens),
                makeSnackYogurtBerry(day, preferences, tokens)
            )
        }

        return candidates
            .filter { it.title != currentMeal.title }
            .map { alt ->
                val cappedPrep = min(alt.prepMinutes, max(5, maxTime / 2))
                val cappedCook = min(alt.cookMinutes, max(0, maxTime - cappedPrep))
                alt.copy(
                    id = currentMeal.id,
                    prepMinutes = cappedPrep,
                    cookMinutes = cappedCook,
                    estimatedCostForHousehold = (alt.ingredients.sumOf { it.estimatedCostPerPerson } * people * tokens.budgetFactor * 100).roundToInt() / 100.0
                )
            }
            .take(3)
    }

    override fun buildGroceryListFromMeals(meals: List<Meal>, peopleCount: Int): List<GroceryItem> {
        val people = peopleCount.coerceAtLeast(1)
        val grouped = linkedMapOf<Triple<String, String, StoreSection>, MutableList<Pair<Meal, MealIngredient>>>()

        meals.forEach { meal ->
            // Leftover meals reuse cooked portions from an earlier day; don't double-count main batch items,
            // only count fresh add-ons marked as non-leftover or count 0.25x garnish if needed.
            if (meal.isLeftoverMeal) {
                // Still track day usage on existing ingredients if present, or skip duplicating grocery cost.
                return@forEach
            }
            // If another leftover meal points to THIS meal, scale primary ingredients by 1.45x so enough leftovers exist!
            val hasDownstreamLeftover = meals.any { it.isLeftoverMeal && it.leftoverSourceDay == meal.day }
            val batchMultiplier = if (hasDownstreamLeftover) 1.45 else 1.0

            meal.ingredients.forEach { ing ->
                val key = Triple(ing.name.trim(), ing.unit.trim(), ing.storeSection)
                val scaledIng = ing.copy(
                    quantityPerPerson = ing.quantityPerPerson * batchMultiplier,
                    estimatedCostPerPerson = ing.estimatedCostPerPerson * batchMultiplier
                )
                grouped.getOrPut(key) { mutableListOf() }.add(meal to scaledIng)
            }
        }

        return grouped.entries.mapIndexed { idx, (key, usages) ->
            val (name, unit, section) = key
            val totalQty = usages.sumOf { it.second.quantityPerPerson * people }
            val totalCost = usages.sumOf { it.second.estimatedCostPerPerson * people }
            val days = usages.map { it.first.day }.distinct().sortedBy { it.dayIndex }
            val daysLabel = days.joinToString(", ") { it.shortLabel }
            val mealCount = usages.map { it.first.id }.distinct().size

            GroceryItem(
                id = "groc_${idx}_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}",
                name = name,
                quantityLabel = formatQuantity(totalQty, unit),
                storeSection = section,
                estimatedCost = (totalCost * 100).roundToInt() / 100.0,
                usedInMealCount = mealCount,
                usedInDaysLabel = daysLabel,
                isChecked = false
            )
        }.sortedWith(compareBy<GroceryItem> { it.storeSection.sortOrder }.thenBy { it.name })
    }

    private fun analyzePreferences(preferences: PlanPreferences): AdaptedTokens {
        val tags = preferences.dietaryTags
        val isPlantOnly = DietaryOption.VEGAN in tags
        val isVeg = DietaryOption.VEGETARIAN in tags || isPlantOnly
        val isPescatarian = DietaryOption.PESCATARIAN in tags && !isVeg
        val isGlutenFree = DietaryOption.GLUTEN_FREE in tags
        val isDairyFree = DietaryOption.DAIRY_FREE in tags || isPlantOnly
        val isNutFree = DietaryOption.NUT_FREE in tags
        val isHighProtein = DietaryOption.HIGH_PROTEIN in tags
        val excludedWords = preferences.customAllergiesOrNotes
            .lowercase()
            .split(",", ";", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val perPersonWeekly = preferences.weeklyBudgetDollars.toDouble() / preferences.peopleCount.coerceAtLeast(1)
        val budgetFactor = (perPersonWeekly / 60.0).coerceIn(0.75, 1.15)

        return AdaptedTokens(
            isPlantOnly = isPlantOnly,
            isVeg = isVeg,
            isPescatarian = isPescatarian,
            isGlutenFree = isGlutenFree,
            isDairyFree = isDairyFree,
            isNutFree = isNutFree,
            isHighProtein = isHighProtein,
            excludedWords = excludedWords,
            budgetFactor = budgetFactor
        )
    }

    private fun buildWeekMeals(preferences: PlanPreferences, tokens: AdaptedTokens): List<Meal> {
        val list = mutableListOf<Meal>()

        // Day-by-day meals crafted so ingredients overlap heavily across Mon-Sun
        // and 3 lunches reuse previous dinners (Tue <- Mon, Thu <- Wed, Sat <- Fri).
        val monDinner = makeMondayDinner(DayOfWeekPlan.MONDAY, preferences, tokens)
        val tueDinner = makeTuesdayDinner(DayOfWeekPlan.TUESDAY, preferences, tokens)
        val wedDinner = makeWednesdayDinner(DayOfWeekPlan.WEDNESDAY, preferences, tokens)
        val thuDinner = makeThursdayDinner(DayOfWeekPlan.THURSDAY, preferences, tokens)
        val friDinner = makeFridayDinner(DayOfWeekPlan.FRIDAY, preferences, tokens)
        val satDinner = makeSaturdayDinner(DayOfWeekPlan.SATURDAY, preferences, tokens)
        val sunDinner = makeSundayDinner(DayOfWeekPlan.SUNDAY, preferences, tokens)

        DayOfWeekPlan.entries.forEach { day ->
            val breakfast = when (day) {
                DayOfWeekPlan.MONDAY, DayOfWeekPlan.THURSDAY -> makeBreakfastOats(day, preferences, tokens, 0)
                DayOfWeekPlan.TUESDAY, DayOfWeekPlan.FRIDAY, DayOfWeekPlan.SUNDAY -> makeBreakfastOmelet(day, preferences, tokens)
                DayOfWeekPlan.WEDNESDAY, DayOfWeekPlan.SATURDAY -> makeBreakfastParfait(day, preferences, tokens, 0)
            }

            val lunch = when (day) {
                DayOfWeekPlan.MONDAY -> makeLunchBowl(day, preferences, tokens, 0)
                DayOfWeekPlan.TUESDAY -> makeLunchWrap(
                    day = day,
                    prefs = preferences,
                    t = tokens,
                    isLeftover = true,
                    sourceDay = DayOfWeekPlan.MONDAY,
                    sourceTitle = monDinner.title
                )
                DayOfWeekPlan.WEDNESDAY -> makeLunchSalad(day, preferences, tokens)
                DayOfWeekPlan.THURSDAY -> makeLeftoverBento(
                    day = day,
                    prefs = preferences,
                    t = tokens,
                    sourceDay = DayOfWeekPlan.WEDNESDAY,
                    sourceTitle = wedDinner.title
                )
                DayOfWeekPlan.FRIDAY -> makeLunchBowl(day, preferences, tokens, 1)
                DayOfWeekPlan.SATURDAY -> makeLeftoverMediterraneanPlate(
                    day = day,
                    prefs = preferences,
                    t = tokens,
                    sourceDay = DayOfWeekPlan.FRIDAY,
                    sourceTitle = friDinner.title
                )
                DayOfWeekPlan.SUNDAY -> makeLunchSalad(day, preferences, tokens)
            }

            val dinner = when (day) {
                DayOfWeekPlan.MONDAY -> monDinner
                DayOfWeekPlan.TUESDAY -> tueDinner
                DayOfWeekPlan.WEDNESDAY -> wedDinner
                DayOfWeekPlan.THURSDAY -> thuDinner
                DayOfWeekPlan.FRIDAY -> friDinner
                DayOfWeekPlan.SATURDAY -> satDinner
                DayOfWeekPlan.SUNDAY -> sunDinner
            }

            val snack = when (day) {
                DayOfWeekPlan.MONDAY, DayOfWeekPlan.THURSDAY -> makeSnackAppleSeeds(day, preferences, tokens)
                DayOfWeekPlan.TUESDAY, DayOfWeekPlan.FRIDAY -> makeSnackHummus(day, preferences, tokens)
                DayOfWeekPlan.WEDNESDAY, DayOfWeekPlan.SATURDAY, DayOfWeekPlan.SUNDAY -> makeSnackYogurtBerry(day, preferences, tokens)
            }

            list.addAll(listOf(breakfast, lunch, dinner, snack))
        }

        return list.map { capToTimeBudget(it, preferences) }
    }

    private fun capToTimeBudget(meal: Meal, preferences: PlanPreferences): Meal {
        val cap = if (meal.day.isWeekend) preferences.weekendMaxMinutes else preferences.weekdayMaxMinutes
        if (meal.totalMinutes <= cap) return meal
        val newPrep = min(meal.prepMinutes, max(5, cap / 3))
        val newCook = max(0, cap - newPrep)
        return meal.copy(prepMinutes = newPrep, cookMinutes = newCook)
    }

    private fun scaledCost(ingredients: List<MealIngredient>, preferences: PlanPreferences, tokens: AdaptedTokens): Double {
        val raw = ingredients.sumOf { it.estimatedCostPerPerson } * preferences.peopleCount.coerceAtLeast(1) * tokens.budgetFactor
        return (raw * 100).roundToInt() / 100.0
    }

    // --- BREAKFAST TEMPLATES ---
    private fun makeBreakfastOats(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens, variant: Int): Meal {
        val ings = listOf(
            MealIngredient(t.oats, 0.5, "cup", StoreSection.GRAINS_AND_BAKERY, 0.35),
            MealIngredient(t.milk, 0.75, "cup", StoreSection.DAIRY_AND_ALT, 0.40),
            MealIngredient("Mixed Berries", 0.5, "cup", StoreSection.PRODUCE, 0.95),
            MealIngredient(t.nutButter, 1.0, "tbsp", StoreSection.PANTRY, 0.45),
            MealIngredient("Chia Seeds", 1.0, "tbsp", StoreSection.PANTRY, 0.30)
        )
        val steps = when (prefs.cookingSkill) {
            CookingSkill.BEGINNER -> listOf(
                "Combine ${t.oats.lowercase()}, ${t.milk.lowercase()}, and chia seeds in a bowl or jar.",
                "Microwave for 90 seconds (or soak overnight) until creamy.",
                "Top with mixed berries and a swirl of ${t.nutButter.lowercase()}."
            )
            else -> listOf(
                "Simmer ${t.oats.lowercase()} with ${t.milk.lowercase()} and a pinch of cinnamon for 5 minutes.",
                "Fold in chia seeds off heat so the porridge thickens naturally.",
                "Warm berries briefly in a small pan or top fresh with ${t.nutButter.lowercase()}."
            )
        }
        return Meal(
            id = "${day.name}_BREAKFAST",
            day = day,
            slot = MealSlot.BREAKFAST,
            title = if (variant == 0) "Warm Berry & Chia Oat Bowl" else "Cinnamon Seed Oatmeal",
            subtitle = "Creamy oats with berries & healthy fats",
            prepMinutes = 5,
            cookMinutes = if (prefs.cookingSkill == CookingSkill.BEGINNER) 3 else 7,
            caloriesPerServing = 390,
            proteinGrams = if (t.isHighProtein) 16 else 12,
            carbsGrams = 54,
            fatGrams = 13,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf(t.oats, "Mixed Berries", t.milk),
            ingredients = ings,
            steps = steps,
            illustrationKind = MealIllustrationKind.OAT_BOWL
        )
    }

    private fun makeBreakfastOmelet(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient(t.eggOrAlt, 2.0, "servings", StoreSection.PROTEINS, 0.95),
            MealIngredient("Baby Spinach", 1.0, "cup", StoreSection.PRODUCE, 0.55),
            MealIngredient("Cherry Tomatoes", 0.5, "cup", StoreSection.PRODUCE, 0.65),
            MealIngredient(t.bread, 1.0, "slice", StoreSection.GRAINS_AND_BAKERY, 0.45),
            MealIngredient("Olive Oil", 1.0, "tsp", StoreSection.SPICES_AND_OILS, 0.15, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_BREAKFAST",
            day = day,
            slot = MealSlot.BREAKFAST,
            title = t.breakfastEggTitle,
            subtitle = "Savory greens & toasted ${t.bread.lowercase()}",
            prepMinutes = 6,
            cookMinutes = 8,
            caloriesPerServing = 380,
            proteinGrams = 22,
            carbsGrams = 26,
            fatGrams = 19,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Baby Spinach", "Cherry Tomatoes", t.bread),
            ingredients = ings,
            steps = listOf(
                "Warm olive oil in a non-stick skillet over medium heat and wilt baby spinach with halved cherry tomatoes.",
                "Pour in whisked ${t.eggOrAlt.lowercase()} and cook gently until set.",
                "Serve alongside toasted ${t.bread.lowercase()}."
            ),
            illustrationKind = MealIllustrationKind.OMELET_PLATE
        )
    }

    private fun makeBreakfastParfait(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens, variant: Int): Meal {
        val ings = listOf(
            MealIngredient(t.yogurt, 0.75, "cup", StoreSection.DAIRY_AND_ALT, 0.95),
            MealIngredient("Mixed Berries", 0.5, "cup", StoreSection.PRODUCE, 0.95),
            MealIngredient(t.oats, 0.25, "cup", StoreSection.GRAINS_AND_BAKERY, 0.20),
            MealIngredient(t.nutsOrSeeds, 2.0, "tbsp", StoreSection.PANTRY, 0.45)
        )
        return Meal(
            id = "${day.name}_BREAKFAST",
            day = day,
            slot = MealSlot.BREAKFAST,
            title = if (variant == 0) "Berry & Seed Crunch Parfait" else "Toasted Oat Yogurt Bowl",
            subtitle = "5-minute probiotic morning bowl",
            prepMinutes = 5,
            cookMinutes = 0,
            caloriesPerServing = 350,
            proteinGrams = 19,
            carbsGrams = 40,
            fatGrams = 11,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf(t.yogurt, "Mixed Berries", t.oats),
            ingredients = ings,
            steps = listOf(
                "Spoon ${t.yogurt.lowercase()} into serving bowls.",
                "Layer with fresh mixed berries, ${t.oats.lowercase()}, and ${t.nutsOrSeeds.lowercase()}."
            ),
            illustrationKind = MealIllustrationKind.SMOOTHIE_PARFAIT
        )
    }

    // --- LUNCH TEMPLATES (Including >= 2 Leftover Reuse Meals!) ---
    private fun makeLunchBowl(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens, variant: Int): Meal {
        val ings = listOf(
            MealIngredient("Quinoa", 0.5, "cup", StoreSection.GRAINS_AND_BAKERY, 0.55),
            MealIngredient("Chickpeas", 0.5, "cup", StoreSection.PANTRY, 0.45),
            MealIngredient("Baby Spinach", 1.5, "cup", StoreSection.PRODUCE, 0.75),
            MealIngredient("Bell Peppers", 0.5, "whole", StoreSection.PRODUCE, 0.65),
            MealIngredient("Lemon", 0.5, "whole", StoreSection.PRODUCE, 0.30),
            MealIngredient("Olive Oil", 1.0, "tbsp", StoreSection.SPICES_AND_OILS, 0.20, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_LUNCH",
            day = day,
            slot = MealSlot.LUNCH,
            title = if (variant == 0) "Mediterranean Quinoa & Chickpea Bowl" else "Lemon Herb Chickpea Power Bowl",
            subtitle = "Meal-prepped quinoa with crisp peppers & greens",
            prepMinutes = 10,
            cookMinutes = 15,
            caloriesPerServing = 470,
            proteinGrams = 20,
            carbsGrams = 60,
            fatGrams = 15,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Quinoa", "Chickpeas", "Baby Spinach", "Bell Peppers", "Lemon"),
            ingredients = ings,
            steps = listOf(
                "Simmer quinoa (cook extra for later in the week) until fluffy.",
                "Toss rinsed chickpeas and diced bell peppers with olive oil and lemon juice.",
                "Serve warm or chilled over fresh baby spinach."
            ),
            illustrationKind = MealIllustrationKind.HARVEST_BOWL
        )
    }

    private fun makeLunchWrap(
        day: DayOfWeekPlan,
        prefs: PlanPreferences,
        t: AdaptedTokens,
        isLeftover: Boolean,
        sourceDay: DayOfWeekPlan?,
        sourceTitle: String?
    ): Meal {
        val ings = listOf(
            MealIngredient(t.tortilla, 1.0, "whole", StoreSection.GRAINS_AND_BAKERY, 0.45),
            MealIngredient("Baby Spinach", 1.0, "cup", StoreSection.PRODUCE, 0.55),
            MealIngredient("Hummus", 2.0, "tbsp", StoreSection.DAIRY_AND_ALT, 0.45)
        )
        return Meal(
            id = "${day.name}_LUNCH",
            day = day,
            slot = MealSlot.LUNCH,
            title = if (isLeftover) "Leftover Harvest & Hummus Wrap" else "Crisp Spinach Hummus Wrap",
            subtitle = if (isLeftover) "Repurposes ${sourceDay?.shortLabel} dinner in 6 minutes" else "Quick midday wrap with shared greens",
            prepMinutes = 6,
            cookMinutes = 2,
            caloriesPerServing = 450,
            proteinGrams = 24,
            carbsGrams = 48,
            fatGrams = 16,
            estimatedCostForHousehold = if (isLeftover) 0.90 * prefs.peopleCount else scaledCost(ings, prefs, t),
            isLeftoverMeal = isLeftover,
            leftoverSourceDay = sourceDay,
            leftoverSourceMealTitle = sourceTitle,
            sharedIngredients = listOf("Baby Spinach", "Hummus", "Sweet Potatoes"),
            ingredients = ings,
            steps = listOf(
                "Warm leftover ${sourceTitle ?: "roasted harvest"} for 90 seconds.",
                "Spread hummus across ${t.tortilla.lowercase()} and layer with baby spinach.",
                "Fill with warm leftovers, roll tightly, and slice in half."
            ),
            illustrationKind = MealIllustrationKind.WRAP_TACOS
        )
    }

    private fun makeLeftoverBento(
        day: DayOfWeekPlan,
        prefs: PlanPreferences,
        t: AdaptedTokens,
        sourceDay: DayOfWeekPlan,
        sourceTitle: String
    ): Meal {
        val ings = listOf(
            MealIngredient("Brown Rice", 0.5, "cup", StoreSection.GRAINS_AND_BAKERY, 0.30),
            MealIngredient("Cucumber", 0.5, "whole", StoreSection.PRODUCE, 0.45)
        )
        return Meal(
            id = "${day.name}_LUNCH",
            day = day,
            slot = MealSlot.LUNCH,
            title = "Leftover Curry & Crisp Cucumber Bento",
            subtitle = "Zero-waste encore from ${sourceDay.shortLabel} dinner",
            prepMinutes = 5,
            cookMinutes = 3,
            caloriesPerServing = 490,
            proteinGrams = 22,
            carbsGrams = 62,
            fatGrams = 15,
            estimatedCostForHousehold = 0.75 * prefs.peopleCount,
            isLeftoverMeal = true,
            leftoverSourceDay = sourceDay,
            leftoverSourceMealTitle = sourceTitle,
            sharedIngredients = listOf("Brown Rice", "Baby Spinach", "Chickpeas"),
            ingredients = ings,
            steps = listOf(
                "Reheat your saved portion of $sourceTitle gently on the stove or microwave.",
                "Serve with steamed brown rice and cool sliced cucumber on the side."
            ),
            illustrationKind = MealIllustrationKind.CURRY_BOWL
        )
    }

    private fun makeLeftoverMediterraneanPlate(
        day: DayOfWeekPlan,
        prefs: PlanPreferences,
        t: AdaptedTokens,
        sourceDay: DayOfWeekPlan,
        sourceTitle: String
    ): Meal {
        val ings = listOf(
            MealIngredient("Cherry Tomatoes", 0.5, "cup", StoreSection.PRODUCE, 0.60),
            MealIngredient("Lemon", 0.25, "whole", StoreSection.PRODUCE, 0.20)
        )
        return Meal(
            id = "${day.name}_LUNCH",
            day = day,
            slot = MealSlot.LUNCH,
            title = "Mediterranean Quinoa Leftover Plate",
            subtitle = "Fresh twist on ${sourceDay.shortLabel} dinner",
            prepMinutes = 7,
            cookMinutes = 0,
            caloriesPerServing = 460,
            proteinGrams = 28,
            carbsGrams = 42,
            fatGrams = 18,
            estimatedCostForHousehold = 0.85 * prefs.peopleCount,
            isLeftoverMeal = true,
            leftoverSourceDay = sourceDay,
            leftoverSourceMealTitle = sourceTitle,
            sharedIngredients = listOf("Quinoa", "Cherry Tomatoes", "Lemon"),
            ingredients = ings,
            steps = listOf(
                "Fluff leftover quinoa and protein from $sourceTitle.",
                "Toss with fresh halved cherry tomatoes, baby spinach, and a squeeze of lemon."
            ),
            illustrationKind = MealIllustrationKind.GREEN_SALAD
        )
    }

    private fun makeLunchSalad(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient("Baby Spinach", 2.0, "cup", StoreSection.PRODUCE, 0.90),
            MealIngredient(t.primaryPoultryOrAlt, 0.25, "lb", StoreSection.PROTEINS, 1.45),
            MealIngredient("Cucumber", 0.5, "whole", StoreSection.PRODUCE, 0.45),
            MealIngredient("Cherry Tomatoes", 0.5, "cup", StoreSection.PRODUCE, 0.65),
            MealIngredient("Avocado", 0.5, "whole", StoreSection.PRODUCE, 0.85),
            MealIngredient("Olive Oil", 1.0, "tbsp", StoreSection.SPICES_AND_OILS, 0.20, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_LUNCH",
            day = day,
            slot = MealSlot.LUNCH,
            title = "Garden Avocado & ${t.primaryPoultryOrAlt.split(" ").last()} Salad",
            subtitle = "Crisp cucumber, tomatoes & herb vinaigrette",
            prepMinutes = 10,
            cookMinutes = 8,
            caloriesPerServing = 440,
            proteinGrams = 28,
            carbsGrams = 24,
            fatGrams = 24,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Baby Spinach", "Cucumber", "Cherry Tomatoes", "Avocado"),
            ingredients = ings,
            steps = listOf(
                "Pan-sear ${t.primaryPoultryOrAlt.lowercase()} with olive oil, salt, and oregano for 6–8 minutes.",
                "Toss baby spinach, diced cucumber, and cherry tomatoes in lemon-olive oil dressing.",
                "Top with sliced avocado and warm protein."
            ),
            illustrationKind = MealIllustrationKind.GREEN_SALAD
        )
    }

    // --- DINNER TEMPLATES (ALL 7 BALANCE PROTEIN + CARBS + VEGETABLES) ---
    private fun makeMondayDinner(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient(t.primaryPoultryOrAlt, 0.35, "lb", StoreSection.PROTEINS, 1.85),
            MealIngredient("Sweet Potatoes", 1.0, "whole", StoreSection.PRODUCE, 0.85),
            MealIngredient("Broccoli Florets", 1.5, "cup", StoreSection.PRODUCE, 0.95),
            MealIngredient("Bell Peppers", 0.5, "whole", StoreSection.PRODUCE, 0.65),
            MealIngredient("Olive Oil", 1.0, "tbsp", StoreSection.SPICES_AND_OILS, 0.20, isPantryStaple = true),
            MealIngredient("Garlic Powder & Paprika", 1.0, "tsp", StoreSection.SPICES_AND_OILS, 0.15, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_DINNER",
            day = day,
            slot = MealSlot.DINNER,
            title = "Sheet-Pan Herb ${t.primaryPoultryOrAlt.split(" ").last()} & Sweet Potato",
            subtitle = "Cook once, pack extras for Tue Lunch",
            prepMinutes = 12,
            cookMinutes = 22,
            caloriesPerServing = 560,
            proteinGrams = 36,
            carbsGrams = 54,
            fatGrams = 19,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Sweet Potatoes", "Broccoli Florets", "Bell Peppers"),
            dinnerBalance = DinnerBalance(
                proteinSource = t.primaryPoultryOrAlt,
                carbSource = "Roasted Sweet Potatoes",
                vegetableSource = "Broccoli & Bell Peppers",
                proteinGrams = 36,
                carbsGrams = 54,
                veggiesServings = 3
            ),
            ingredients = ings,
            steps = listOf(
                "Preheat oven to 425°F (220°C). Cube sweet potatoes and cut broccoli and bell peppers.",
                "Toss vegetables and ${t.primaryPoultryOrAlt.lowercase()} with olive oil, garlic powder, paprika, salt, and pepper.",
                "Roast 20–22 minutes until caramelized. Reserve extra roasted harvest for Tuesday's lunch wrap!"
            ),
            illustrationKind = MealIllustrationKind.SHEET_PAN_ROAST
        )
    }

    private fun makeTuesdayDinner(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient("Black Beans", 0.5, "cup", StoreSection.PANTRY, 0.45),
            MealIngredient("Brown Rice", 0.5, "cup", StoreSection.GRAINS_AND_BAKERY, 0.35),
            MealIngredient("Bell Peppers", 0.5, "whole", StoreSection.PRODUCE, 0.65),
            MealIngredient("Avocado", 0.5, "whole", StoreSection.PRODUCE, 0.85),
            MealIngredient("Cherry Tomatoes", 0.5, "cup", StoreSection.PRODUCE, 0.65),
            MealIngredient("Cumin & Chili Powder", 1.0, "tsp", StoreSection.SPICES_AND_OILS, 0.15, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_DINNER",
            day = day,
            slot = MealSlot.DINNER,
            title = "Smoky Black Bean & Pepper Fajita Bowls",
            subtitle = "Balanced 25-min weeknight rice bowl",
            prepMinutes = 10,
            cookMinutes = 15,
            caloriesPerServing = 540,
            proteinGrams = 24,
            carbsGrams = 68,
            fatGrams = 18,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Brown Rice", "Bell Peppers", "Avocado", "Cherry Tomatoes"),
            dinnerBalance = DinnerBalance(
                proteinSource = "Spiced Black Beans",
                carbSource = "Steamed Brown Rice",
                vegetableSource = "Sautéed Bell Peppers & Tomatoes",
                proteinGrams = 24,
                carbsGrams = 68,
                veggiesServings = 2
            ),
            ingredients = ings,
            steps = listOf(
                "Simmer brown rice (make extra for Thursday's curry bento).",
                "Sauté sliced bell peppers with cumin and chili powder for 5 minutes, then warm black beans in the skillet.",
                "Assemble bowls over rice with halved cherry tomatoes and creamy avocado."
            ),
            illustrationKind = MealIllustrationKind.HARVEST_BOWL
        )
    }

    private fun makeWednesdayDinner(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient("Chickpeas", 0.75, "cup", StoreSection.PANTRY, 0.60),
            MealIngredient("Coconut Milk (Canned)", 0.5, "cup", StoreSection.PANTRY, 0.75),
            MealIngredient("Brown Rice", 0.5, "cup", StoreSection.GRAINS_AND_BAKERY, 0.35),
            MealIngredient("Baby Spinach", 1.5, "cup", StoreSection.PRODUCE, 0.75),
            MealIngredient("Sweet Potatoes", 0.5, "whole", StoreSection.PRODUCE, 0.45),
            MealIngredient("Curry Powder & Ginger", 1.0, "tbsp", StoreSection.SPICES_AND_OILS, 0.20, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_DINNER",
            day = day,
            slot = MealSlot.DINNER,
            title = "Golden Coconut Chickpea & Spinach Curry",
            subtitle = "Make extra batch for Thursday's bento lunch",
            prepMinutes = 10,
            cookMinutes = 20,
            caloriesPerServing = 570,
            proteinGrams = 22,
            carbsGrams = 66,
            fatGrams = 21,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Chickpeas", "Baby Spinach", "Sweet Potatoes", "Brown Rice"),
            dinnerBalance = DinnerBalance(
                proteinSource = "Simmered Chickpeas",
                carbSource = "Brown Rice & Sweet Potato",
                vegetableSource = "Baby Spinach & Aromatics",
                proteinGrams = 22,
                carbsGrams = 66,
                veggiesServings = 3
            ),
            ingredients = ings,
            steps = listOf(
                "Simmer diced sweet potato with curry powder, ginger, and coconut milk for 12 minutes.",
                "Add chickpeas and simmer 5 more minutes until thick and fragrant.",
                "Stir in baby spinach until wilted. Serve over rice and pack leftovers for Thursday."
            ),
            illustrationKind = MealIllustrationKind.CURRY_BOWL
        )
    }

    private fun makeThursdayDinner(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val proteinName = if (t.isPlantOnly || t.isVeg) "Red Lentils" else if (t.isPescatarian) "Wild Shrimp" else "Ground Turkey"
        val ings = listOf(
            MealIngredient(proteinName, 0.3, "lb", StoreSection.PROTEINS, 1.65),
            MealIngredient(t.pasta, 2.5, "oz", StoreSection.GRAINS_AND_BAKERY, 0.65),
            MealIngredient("Broccoli Florets", 1.5, "cup", StoreSection.PRODUCE, 0.90),
            MealIngredient("Cherry Tomatoes", 0.75, "cup", StoreSection.PRODUCE, 0.75),
            MealIngredient("Olive Oil", 1.0, "tbsp", StoreSection.SPICES_AND_OILS, 0.20, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_DINNER",
            day = day,
            slot = MealSlot.DINNER,
            title = "Garlic Herb ${t.pasta.split(" ").last()} & Broccoli Skillet",
            subtitle = "One-pot balanced pasta with blistered tomatoes",
            prepMinutes = 8,
            cookMinutes = 18,
            caloriesPerServing = 550,
            proteinGrams = 31,
            carbsGrams = 62,
            fatGrams = 17,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Broccoli Florets", "Cherry Tomatoes"),
            dinnerBalance = DinnerBalance(
                proteinSource = proteinName,
                carbSource = t.pasta,
                vegetableSource = "Broccoli & Blistered Tomatoes",
                proteinGrams = 31,
                carbsGrams = 62,
                veggiesServings = 3
            ),
            ingredients = ings,
            steps = listOf(
                "Boil ${t.pasta.lowercase()}, adding broccoli florets during the final 3 minutes.",
                "In a skillet, cook ${proteinName.lowercase()} with olive oil and halved cherry tomatoes until saucy.",
                "Toss pasta and broccoli into the skillet with a splash of pasta water."
            ),
            illustrationKind = MealIllustrationKind.PASTA_NOODLES
        )
    }

    private fun makeFridayDinner(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient(t.fishOrAlt, 0.35, "lb", StoreSection.PROTEINS, 2.35),
            MealIngredient("Quinoa", 0.5, "cup", StoreSection.GRAINS_AND_BAKERY, 0.55),
            MealIngredient("Broccoli Florets", 1.25, "cup", StoreSection.PRODUCE, 0.85),
            MealIngredient("Lemon", 0.5, "whole", StoreSection.PRODUCE, 0.30),
            MealIngredient("Olive Oil", 1.0, "tbsp", StoreSection.SPICES_AND_OILS, 0.20, isPantryStaple = true)
        )
        return Meal(
            id = "${day.name}_DINNER",
            day = day,
            slot = MealSlot.DINNER,
            title = "Lemon Herb ${t.fishOrAlt.split(" ").last()} & Quinoa",
            subtitle = "Bright citrus roast — extra goes to Sat Lunch",
            prepMinutes = 10,
            cookMinutes = 18,
            caloriesPerServing = 580,
            proteinGrams = 35,
            carbsGrams = 46,
            fatGrams = 24,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Quinoa", "Broccoli Florets", "Lemon"),
            dinnerBalance = DinnerBalance(
                proteinSource = t.fishOrAlt,
                carbSource = "Fluffy Tri-Color Quinoa",
                vegetableSource = "Lemon-Roasted Broccoli",
                proteinGrams = 35,
                carbsGrams = 46,
                veggiesServings = 2
            ),
            ingredients = ings,
            steps = listOf(
                "Season ${t.fishOrAlt.lowercase()} with lemon zest, olive oil, and dried herbs.",
                "Roast alongside broccoli florets at 400°F (205°C) for 15–18 minutes.",
                "Serve over warm quinoa and save leftover portions for Saturday's Mediterranean plate."
            ),
            illustrationKind = MealIllustrationKind.SHEET_PAN_ROAST
        )
    }

    private fun makeSaturdayDinner(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient(t.primaryPoultryOrAlt, 0.35, "lb", StoreSection.PROTEINS, 1.85),
            MealIngredient(t.tortilla, 2.0, "whole", StoreSection.GRAINS_AND_BAKERY, 0.70),
            MealIngredient("Black Beans", 0.4, "cup", StoreSection.PANTRY, 0.40),
            MealIngredient("Bell Peppers", 0.5, "whole", StoreSection.PRODUCE, 0.65),
            MealIngredient("Avocado", 0.5, "whole", StoreSection.PRODUCE, 0.85)
        )
        return Meal(
            id = "${day.name}_DINNER",
            day = day,
            slot = MealSlot.DINNER,
            title = "Weekend Street Tacos & Black Beans",
            subtitle = "Charred peppers, avocado & warm ${t.tortilla.lowercase()}",
            prepMinutes = 15,
            cookMinutes = 18,
            caloriesPerServing = 590,
            proteinGrams = 32,
            carbsGrams = 58,
            fatGrams = 22,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf(t.tortilla, "Black Beans", "Bell Peppers", "Avocado"),
            dinnerBalance = DinnerBalance(
                proteinSource = "${t.primaryPoultryOrAlt} & Black Beans",
                carbSource = t.tortilla,
                vegetableSource = "Charred Peppers & Avocado Salsa",
                proteinGrams = 32,
                carbsGrams = 58,
                veggiesServings = 2
            ),
            ingredients = ings,
            steps = listOf(
                "Sear seasoned ${t.primaryPoultryOrAlt.lowercase()} and sliced bell peppers in a hot skillet.",
                "Warm ${t.tortilla.lowercase()} and black beans.",
                "Build tacos topped with sliced avocado and fresh lime or lemon."
            ),
            illustrationKind = MealIllustrationKind.WRAP_TACOS
        )
    }

    private fun makeSundayDinner(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient("Chickpeas", 0.5, "cup", StoreSection.PANTRY, 0.45),
            MealIngredient("Sweet Potatoes", 1.0, "whole", StoreSection.PRODUCE, 0.85),
            MealIngredient("Quinoa", 0.5, "cup", StoreSection.GRAINS_AND_BAKERY, 0.55),
            MealIngredient("Baby Spinach", 1.5, "cup", StoreSection.PRODUCE, 0.75),
            MealIngredient(t.fetaOrAlt, 2.0, "tbsp", StoreSection.DAIRY_AND_ALT, 0.65)
        )
        return Meal(
            id = "${day.name}_DINNER",
            day = day,
            slot = MealSlot.DINNER,
            title = "Sunday Harvest Quinoa & Crispy Chickpeas",
            subtitle = "Uses remaining week produce with zero waste",
            prepMinutes = 15,
            cookMinutes = 25,
            caloriesPerServing = 550,
            proteinGrams = 24,
            carbsGrams = 66,
            fatGrams = 19,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Chickpeas", "Sweet Potatoes", "Quinoa", "Baby Spinach"),
            dinnerBalance = DinnerBalance(
                proteinSource = "Crispy Roasted Chickpeas & Quinoa",
                carbSource = "Sweet Potato & Quinoa",
                vegetableSource = "Wilted Baby Spinach & Herbs",
                proteinGrams = 24,
                carbsGrams = 66,
                veggiesServings = 3
            ),
            ingredients = ings,
            steps = listOf(
                "Roast cubed sweet potatoes and spiced chickpeas on a sheet pan for 22–25 minutes.",
                "Warm remaining quinoa and fold in fresh baby spinach.",
                "Top with ${t.fetaOrAlt.lowercase()} and a drizzle of olive oil."
            ),
            illustrationKind = MealIllustrationKind.HARVEST_BOWL
        )
    }

    // --- SNACK TEMPLATES ---
    private fun makeSnackAppleSeeds(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient("Crisp Apples", 1.0, "whole", StoreSection.PRODUCE, 0.65),
            MealIngredient(t.nutButter, 1.5, "tbsp", StoreSection.PANTRY, 0.55)
        )
        return Meal(
            id = "${day.name}_SNACK",
            day = day,
            slot = MealSlot.SNACK,
            title = "Apple Slices & ${t.nutButter}",
            subtitle = "Sweet-crunchy afternoon pick-me-up",
            prepMinutes = 3,
            cookMinutes = 0,
            caloriesPerServing = 210,
            proteinGrams = 6,
            carbsGrams = 24,
            fatGrams = 11,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf(t.nutButter),
            ingredients = ings,
            steps = listOf("Slice apples and serve with ${t.nutButter.lowercase()} for dipping."),
            illustrationKind = MealIllustrationKind.SNACK_BITE
        )
    }

    private fun makeSnackHummus(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient("Hummus", 3.0, "tbsp", StoreSection.DAIRY_AND_ALT, 0.60),
            MealIngredient("Cucumber", 0.5, "whole", StoreSection.PRODUCE, 0.45),
            MealIngredient("Bell Peppers", 0.25, "whole", StoreSection.PRODUCE, 0.35)
        )
        return Meal(
            id = "${day.name}_SNACK",
            day = day,
            slot = MealSlot.SNACK,
            title = "Crisp Veggie Sticks & Hummus",
            subtitle = "Uses leftover peppers & cucumber",
            prepMinutes = 4,
            cookMinutes = 0,
            caloriesPerServing = 180,
            proteinGrams = 7,
            carbsGrams = 18,
            fatGrams = 9,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf("Hummus", "Cucumber", "Bell Peppers"),
            ingredients = ings,
            steps = listOf("Slice cucumber and bell peppers into spears and pair with hummus."),
            illustrationKind = MealIllustrationKind.SNACK_BITE
        )
    }

    private fun makeSnackYogurtBerry(day: DayOfWeekPlan, prefs: PlanPreferences, t: AdaptedTokens): Meal {
        val ings = listOf(
            MealIngredient(t.yogurt, 0.5, "cup", StoreSection.DAIRY_AND_ALT, 0.65),
            MealIngredient("Mixed Berries", 0.25, "cup", StoreSection.PRODUCE, 0.50),
            MealIngredient(t.nutsOrSeeds, 1.0, "tbsp", StoreSection.PANTRY, 0.25)
        )
        return Meal(
            id = "${day.name}_SNACK",
            day = day,
            slot = MealSlot.SNACK,
            title = "Berry & ${t.nutsOrSeeds.split(" ").last()} Snack Cup",
            subtitle = "Protein-rich afternoon cup",
            prepMinutes = 3,
            cookMinutes = 0,
            caloriesPerServing = 195,
            proteinGrams = 12,
            carbsGrams = 16,
            fatGrams = 8,
            estimatedCostForHousehold = scaledCost(ings, prefs, t),
            sharedIngredients = listOf(t.yogurt, "Mixed Berries", t.nutsOrSeeds),
            ingredients = ings,
            steps = listOf("Top ${t.yogurt.lowercase()} with berries and ${t.nutsOrSeeds.lowercase()}."),
            illustrationKind = MealIllustrationKind.SMOOTHIE_PARFAIT
        )
    }

    private fun formatQuantity(qty: Double, unit: String): String {
        val rounded = (qty * 4).roundToInt() / 4.0
        val numStr = when {
            rounded == rounded.toLong().toDouble() -> rounded.toLong().toString()
            (rounded * 2) == (rounded * 2).toLong().toDouble() -> String.format("%.1f", rounded)
            else -> String.format("%.2f", rounded)
        }
        return if (unit.isBlank()) numStr else "$numStr $unit"
    }
}
