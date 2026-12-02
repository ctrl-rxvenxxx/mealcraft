package com.example.data

import com.example.data.generator.MealPlanGenerator
import com.example.data.generator.SampleMealPlanGenerator
import com.example.data.local.MealPlanDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.GroceryItem
import com.example.domain.Meal
import com.example.domain.PlanPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MealPlanRepository(
    private val dao: MealPlanDao,
    private val aiGenerator: MealPlanGenerator,
    private val seedGenerator: MealPlanGenerator = SampleMealPlanGenerator()
) {
    val preferencesFlow: Flow<PlanPreferences?> =
        dao.observePreferences().map { it?.toDomain() }

    val isAiGeneratedFlow: Flow<Boolean> =
        dao.observePreferences().map { it?.isAiGenerated ?: false }

    val mealsFlow: Flow<List<Meal>> =
        dao.observeMeals().map { list -> list.map { it.toDomain() } }

    val groceriesFlow: Flow<List<GroceryItem>> =
        dao.observeGroceries().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        if (dao.getMealCount() == 0) {
            val plan = seedGenerator.generateWeeklyPlan(PlanPreferences())
            dao.replaceFullPlan(
                preferences = plan.preferences.toEntity(isAiGenerated = false),
                meals = plan.meals.map { it.toEntity() },
                groceries = plan.groceryList.map { it.toEntity() }
            )
        }
    }

    suspend fun generateAndSavePlan(preferences: PlanPreferences) {
        val plan = aiGenerator.generateWeeklyPlan(preferences)
        dao.replaceFullPlan(
            preferences = plan.preferences.toEntity(isAiGenerated = plan.isAiGenerated),
            meals = plan.meals.map { it.toEntity() },
            groceries = plan.groceryList.map { it.toEntity() }
        )
    }

    suspend fun toggleMealCompleted(mealId: String, completed: Boolean) {
        dao.updateMealCompleted(mealId, completed)
    }

    suspend fun toggleMealFavorite(mealId: String, favorite: Boolean) {
        dao.updateMealFavorite(mealId, favorite)
    }

    suspend fun toggleGroceryChecked(itemId: String, checked: Boolean) {
        dao.updateGroceryChecked(itemId, checked)
    }

    suspend fun uncheckAllGroceries() {
        dao.uncheckAllGroceries()
    }

    suspend fun getSwapOptions(meal: Meal, preferences: PlanPreferences): List<Meal> {
        return aiGenerator.getSwapAlternatives(meal, preferences)
    }

    suspend fun applyMealSwap(newMeal: Meal, allCurrentMeals: List<Meal>, peopleCount: Int) {
        val updatedMeals = allCurrentMeals.map { if (it.id == newMeal.id) newMeal else it }
        val rebuiltGroceries = aiGenerator.buildGroceryListFromMeals(updatedMeals, peopleCount)
        dao.upsertMeal(newMeal.toEntity())
        dao.clearGroceries()
        dao.upsertGroceries(rebuiltGroceries.map { it.toEntity() })
    }
}
