package com.example

import com.example.data.generator.SampleMealPlanGenerator
import com.example.domain.CookingSkill
import com.example.domain.DayOfWeekPlan
import com.example.domain.DietaryOption
import com.example.domain.MealSlot
import com.example.domain.PlanPreferences
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleMealPlanGeneratorTest {

    private val generator = SampleMealPlanGenerator()

    @Test
    fun generatedPlanSatisfiesAllWeeklyMealPlanConstraints() = runTest {
        val prefs = PlanPreferences(
            peopleCount = 3,
            dietaryTags = setOf(DietaryOption.VEGETARIAN, DietaryOption.GLUTEN_FREE),
            weeklyBudgetDollars = 140,
            cookingSkill = CookingSkill.BEGINNER,
            weekdayMaxMinutes = 30,
            weekendMaxMinutes = 50
        )

        val plan = generator.generateWeeklyPlan(prefs)

        // 1. Monday-Sunday, 4 meals per day (breakfast, lunch, dinner, snack) = 28 meals
        assertEquals(28, plan.meals.size)
        DayOfWeekPlan.entries.forEach { day ->
            val slots = plan.meals.filter { it.day == day }.map { it.slot }.toSet()
            assertEquals(MealSlot.entries.toSet(), slots)
        }

        // 2. Estimated prep and cook time per meal within weekday/weekend budget
        plan.meals.forEach { meal ->
            assertTrue("Prep time should be > 0", meal.prepMinutes > 0)
            val cap = if (meal.day.isWeekend) prefs.weekendMaxMinutes else prefs.weekdayMaxMinutes
            assertTrue("${meal.title} exceeds cap $cap", meal.totalMinutes <= cap)
        }

        // 3. Meals share ingredients to reduce waste
        assertTrue("Expected >= 5 shared ingredients", plan.sharedIngredientCount >= 5)

        // 4. At least 2 meals use leftovers from previous days
        assertTrue("Expected >= 2 leftover meals", plan.leftoverMealCount >= 2)

        // 5. Balanced protein, carbs, and vegetables in every dinner
        val dinners = plan.meals.filter { it.slot == MealSlot.DINNER }
        assertEquals(7, dinners.size)
        dinners.forEach { dinner ->
            val balance = dinner.dinnerBalance
            assertTrue("Dinner ${dinner.title} missing DinnerBalance", balance != null)
            assertTrue(balance!!.proteinSource.isNotBlank())
            assertTrue(balance.carbSource.isNotBlank())
            assertTrue(balance.vegetableSource.isNotBlank())
        }

        // 6. Complete grocery list organized by store section
        assertTrue(plan.groceryList.isNotEmpty())
        val sections = plan.groceryList.map { it.storeSection }.distinct()
        assertTrue("Expected multiple store sections", sections.size >= 4)
    }
}
