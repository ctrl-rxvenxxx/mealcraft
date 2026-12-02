package com.example.data.generator

import com.example.domain.GroceryItem
import com.example.domain.Meal
import com.example.domain.PlanPreferences
import com.example.domain.WeeklyMealPlan

interface MealPlanGenerator {
    suspend fun generateWeeklyPlan(preferences: PlanPreferences): WeeklyMealPlan
    suspend fun getSwapAlternatives(currentMeal: Meal, preferences: PlanPreferences): List<Meal>
    fun buildGroceryListFromMeals(meals: List<Meal>, peopleCount: Int): List<GroceryItem>
}
