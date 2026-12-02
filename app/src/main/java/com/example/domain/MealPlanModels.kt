package com.example.domain

enum class DayOfWeekPlan(
    val shortLabel: String,
    val fullName: String,
    val dayIndex: Int,
    val isWeekend: Boolean
) {
    MONDAY("Mon", "Monday", 0, false),
    TUESDAY("Tue", "Tuesday", 1, false),
    WEDNESDAY("Wed", "Wednesday", 2, false),
    THURSDAY("Thu", "Thursday", 3, false),
    FRIDAY("Fri", "Friday", 4, false),
    SATURDAY("Sat", "Saturday", 5, true),
    SUNDAY("Sun", "Sunday", 6, true);

    companion object {
        fun fromIndex(index: Int): DayOfWeekPlan =
            entries.firstOrNull { it.dayIndex == index } ?: MONDAY
    }
}

enum class MealSlot(val label: String, val sortOrder: Int) {
    BREAKFAST("Breakfast", 0),
    LUNCH("Lunch", 1),
    DINNER("Dinner", 2),
    SNACK("Snack", 3)
}

enum class CookingSkill(
    val label: String,
    val description: String
) {
    BEGINNER("Beginner", "One-pan, minimal chopping, straightforward steps"),
    INTERMEDIATE("Intermediate", "Balanced prep, stir-fries, sheet pans & grain bowls"),
    ADVANCED("Advanced", "Scratch sauces, layered aromatics & multi-step prep")
}

enum class DietaryOption(val label: String) {
    VEGETARIAN("Vegetarian"),
    VEGAN("Vegan"),
    GLUTEN_FREE("Gluten-Free"),
    DAIRY_FREE("Dairy-Free"),
    NUT_FREE("Nut-Free"),
    PESCATARIAN("Pescatarian"),
    HIGH_PROTEIN("High-Protein")
}

enum class StoreSection(val label: String, val sortOrder: Int) {
    PRODUCE("Produce", 0),
    PROTEINS("Proteins", 1),
    DAIRY_AND_ALT("Dairy & Alt", 2),
    GRAINS_AND_BAKERY("Grains & Bakery", 3),
    PANTRY("Pantry & Canned", 4),
    SPICES_AND_OILS("Spices & Oils", 5),
    FROZEN("Frozen", 6)
}

enum class MealIllustrationKind {
    OAT_BOWL,
    OMELET_PLATE,
    SMOOTHIE_PARFAIT,
    HARVEST_BOWL,
    CURRY_BOWL,
    SHEET_PAN_ROAST,
    WRAP_TACOS,
    GREEN_SALAD,
    PASTA_NOODLES,
    SNACK_BITE
}

data class PlanPreferences(
    val peopleCount: Int = 2,
    val dietaryTags: Set<DietaryOption> = setOf(DietaryOption.HIGH_PROTEIN),
    val customAllergiesOrNotes: String = "",
    val weeklyBudgetDollars: Int = 120,
    val cookingSkill: CookingSkill = CookingSkill.INTERMEDIATE,
    val weekdayMaxMinutes: Int = 35,
    val weekendMaxMinutes: Int = 60
)

data class MealIngredient(
    val name: String,
    val quantityPerPerson: Double,
    val unit: String,
    val storeSection: StoreSection,
    val estimatedCostPerPerson: Double,
    val isPantryStaple: Boolean = false
)

data class DinnerBalance(
    val proteinSource: String,
    val carbSource: String,
    val vegetableSource: String,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val veggiesServings: Int
)

data class Meal(
    val id: String,
    val day: DayOfWeekPlan,
    val slot: MealSlot,
    val title: String,
    val subtitle: String,
    val prepMinutes: Int,
    val cookMinutes: Int,
    val caloriesPerServing: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val estimatedCostForHousehold: Double,
    val isLeftoverMeal: Boolean = false,
    val leftoverSourceDay: DayOfWeekPlan? = null,
    val leftoverSourceMealTitle: String? = null,
    val sharedIngredients: List<String> = emptyList(),
    val dinnerBalance: DinnerBalance? = null,
    val ingredients: List<MealIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val illustrationKind: MealIllustrationKind = MealIllustrationKind.HARVEST_BOWL,
    val isCompleted: Boolean = false,
    val isFavorite: Boolean = false
) {
    val totalMinutes: Int get() = prepMinutes + cookMinutes
}

data class GroceryItem(
    val id: String,
    val name: String,
    val quantityLabel: String,
    val storeSection: StoreSection,
    val estimatedCost: Double,
    val usedInMealCount: Int,
    val usedInDaysLabel: String,
    val isChecked: Boolean = false
)

data class WeeklyMealPlan(
    val preferences: PlanPreferences,
    val meals: List<Meal>,
    val groceryList: List<GroceryItem>,
    val totalEstimatedCost: Double,
    val leftoverMealCount: Int,
    val sharedIngredientCount: Int,
    val isSampleNoticeVisible: Boolean = true,
    val isAiGenerated: Boolean = false
)
