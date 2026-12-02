package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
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
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "plan_preferences")
data class PlanPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val peopleCount: Int,
    val dietaryTagsCsv: String,
    val customAllergiesOrNotes: String,
    val weeklyBudgetDollars: Int,
    val cookingSkillName: String,
    val weekdayMaxMinutes: Int,
    val weekendMaxMinutes: Int,
    val isAiGenerated: Boolean = false
)

@Entity(tableName = "meals")
data class MealEntity(
    @PrimaryKey val id: String,
    val dayIndex: Int,
    val slotOrder: Int,
    val slotName: String,
    val title: String,
    val subtitle: String,
    val prepMinutes: Int,
    val cookMinutes: Int,
    val caloriesPerServing: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val estimatedCostForHousehold: Double,
    val isLeftoverMeal: Boolean,
    val leftoverSourceDayIndex: Int?,
    val leftoverSourceMealTitle: String?,
    val sharedIngredientsJson: String,
    val dinnerBalanceJson: String?,
    val ingredientsJson: String,
    val stepsJson: String,
    val illustrationKindName: String,
    val isCompleted: Boolean,
    val isFavorite: Boolean
)

@Entity(tableName = "grocery_items")
data class GroceryItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val quantityLabel: String,
    val storeSectionName: String,
    val sectionOrder: Int,
    val estimatedCost: Double,
    val usedInMealCount: Int,
    val usedInDaysLabel: String,
    val isChecked: Boolean
)

fun PlanPreferences.toEntity(isAiGenerated: Boolean = false): PlanPreferencesEntity = PlanPreferencesEntity(
    id = 1,
    peopleCount = peopleCount,
    dietaryTagsCsv = dietaryTags.joinToString(",") { it.name },
    customAllergiesOrNotes = customAllergiesOrNotes,
    weeklyBudgetDollars = weeklyBudgetDollars,
    cookingSkillName = cookingSkill.name,
    weekdayMaxMinutes = weekdayMaxMinutes,
    weekendMaxMinutes = weekendMaxMinutes,
    isAiGenerated = isAiGenerated
)

fun PlanPreferencesEntity.toDomain(): PlanPreferences {
    val tags = dietaryTagsCsv
        .split(",")
        .filter { it.isNotBlank() }
        .mapNotNull { name -> DietaryOption.entries.firstOrNull { it.name == name } }
        .toSet()
    val skill = CookingSkill.entries.firstOrNull { it.name == cookingSkillName }
        ?: CookingSkill.INTERMEDIATE
    return PlanPreferences(
        peopleCount = peopleCount,
        dietaryTags = tags,
        customAllergiesOrNotes = customAllergiesOrNotes,
        weeklyBudgetDollars = weeklyBudgetDollars,
        cookingSkill = skill,
        weekdayMaxMinutes = weekdayMaxMinutes,
        weekendMaxMinutes = weekendMaxMinutes
    )
}

fun Meal.toEntity(): MealEntity {
    val sharedArr = JSONArray().apply { sharedIngredients.forEach { put(it) } }
    val stepsArr = JSONArray().apply { steps.forEach { put(it) } }
    val ingredientsArr = JSONArray().apply {
        ingredients.forEach { ing ->
            put(
                JSONObject().apply {
                    put("name", ing.name)
                    put("quantityPerPerson", ing.quantityPerPerson)
                    put("unit", ing.unit)
                    put("storeSection", ing.storeSection.name)
                    put("estimatedCostPerPerson", ing.estimatedCostPerPerson)
                    put("isPantryStaple", ing.isPantryStaple)
                }
            )
        }
    }
    val balanceObj = dinnerBalance?.let { b ->
        JSONObject().apply {
            put("proteinSource", b.proteinSource)
            put("carbSource", b.carbSource)
            put("vegetableSource", b.vegetableSource)
            put("proteinGrams", b.proteinGrams)
            put("carbsGrams", b.carbsGrams)
            put("veggiesServings", b.veggiesServings)
        }.toString()
    }

    return MealEntity(
        id = id,
        dayIndex = day.dayIndex,
        slotOrder = slot.sortOrder,
        slotName = slot.name,
        title = title,
        subtitle = subtitle,
        prepMinutes = prepMinutes,
        cookMinutes = cookMinutes,
        caloriesPerServing = caloriesPerServing,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        estimatedCostForHousehold = estimatedCostForHousehold,
        isLeftoverMeal = isLeftoverMeal,
        leftoverSourceDayIndex = leftoverSourceDay?.dayIndex,
        leftoverSourceMealTitle = leftoverSourceMealTitle,
        sharedIngredientsJson = sharedArr.toString(),
        dinnerBalanceJson = balanceObj,
        ingredientsJson = ingredientsArr.toString(),
        stepsJson = stepsArr.toString(),
        illustrationKindName = illustrationKind.name,
        isCompleted = isCompleted,
        isFavorite = isFavorite
    )
}

fun MealEntity.toDomain(): Meal {
    val sharedArr = JSONArray(sharedIngredientsJson)
    val sharedList = List(sharedArr.length()) { idx -> sharedArr.optString(idx) }.filter { it.isNotBlank() }

    val stepsArr = JSONArray(stepsJson)
    val stepsList = List(stepsArr.length()) { idx -> stepsArr.optString(idx) }.filter { it.isNotBlank() }

    val ingArr = JSONArray(ingredientsJson)
    val ingList = List(ingArr.length()) { idx ->
        val obj = ingArr.getJSONObject(idx)
        val section = StoreSection.entries.firstOrNull { it.name == obj.optString("storeSection") }
            ?: StoreSection.PRODUCE
        MealIngredient(
            name = obj.optString("name"),
            quantityPerPerson = obj.optDouble("quantityPerPerson", 1.0),
            unit = obj.optString("unit"),
            storeSection = section,
            estimatedCostPerPerson = obj.optDouble("estimatedCostPerPerson", 0.0),
            isPantryStaple = obj.optBoolean("isPantryStaple", false)
        )
    }

    val balance = dinnerBalanceJson?.let { raw ->
        val obj = JSONObject(raw)
        DinnerBalance(
            proteinSource = obj.optString("proteinSource"),
            carbSource = obj.optString("carbSource"),
            vegetableSource = obj.optString("vegetableSource"),
            proteinGrams = obj.optInt("proteinGrams", 25),
            carbsGrams = obj.optInt("carbsGrams", 45),
            veggiesServings = obj.optInt("veggiesServings", 2)
        )
    }

    return Meal(
        id = id,
        day = DayOfWeekPlan.fromIndex(dayIndex),
        slot = MealSlot.entries.firstOrNull { it.name == slotName } ?: MealSlot.BREAKFAST,
        title = title,
        subtitle = subtitle,
        prepMinutes = prepMinutes,
        cookMinutes = cookMinutes,
        caloriesPerServing = caloriesPerServing,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        estimatedCostForHousehold = estimatedCostForHousehold,
        isLeftoverMeal = isLeftoverMeal,
        leftoverSourceDay = leftoverSourceDayIndex?.let { DayOfWeekPlan.fromIndex(it) },
        leftoverSourceMealTitle = leftoverSourceMealTitle,
        sharedIngredients = sharedList,
        dinnerBalance = balance,
        ingredients = ingList,
        steps = stepsList,
        illustrationKind = MealIllustrationKind.entries.firstOrNull { it.name == illustrationKindName }
            ?: MealIllustrationKind.HARVEST_BOWL,
        isCompleted = isCompleted,
        isFavorite = isFavorite
    )
}

fun GroceryItem.toEntity(): GroceryItemEntity = GroceryItemEntity(
    id = id,
    name = name,
    quantityLabel = quantityLabel,
    storeSectionName = storeSection.name,
    sectionOrder = storeSection.sortOrder,
    estimatedCost = estimatedCost,
    usedInMealCount = usedInMealCount,
    usedInDaysLabel = usedInDaysLabel,
    isChecked = isChecked
)

fun GroceryItemEntity.toDomain(): GroceryItem = GroceryItem(
    id = id,
    name = name,
    quantityLabel = quantityLabel,
    storeSection = StoreSection.entries.firstOrNull { it.name == storeSectionName } ?: StoreSection.PRODUCE,
    estimatedCost = estimatedCost,
    usedInMealCount = usedInMealCount,
    usedInDaysLabel = usedInDaysLabel,
    isChecked = isChecked
)
