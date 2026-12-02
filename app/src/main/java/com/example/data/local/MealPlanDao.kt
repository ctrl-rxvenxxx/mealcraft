package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanDao {
    @Query("SELECT * FROM plan_preferences WHERE id = 1")
    fun observePreferences(): Flow<PlanPreferencesEntity?>

    @Query("SELECT * FROM meals ORDER BY dayIndex ASC, slotOrder ASC")
    fun observeMeals(): Flow<List<MealEntity>>

    @Query("SELECT * FROM grocery_items ORDER BY sectionOrder ASC, name ASC")
    fun observeGroceries(): Flow<List<GroceryItemEntity>>

    @Query("SELECT COUNT(*) FROM meals")
    suspend fun getMealCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(preferences: PlanPreferencesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeals(meals: List<MealEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeal(meal: MealEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroceries(items: List<GroceryItemEntity>)

    @Query("DELETE FROM meals")
    suspend fun clearMeals()

    @Query("DELETE FROM grocery_items")
    suspend fun clearGroceries()

    @Transaction
    suspend fun replaceFullPlan(
        preferences: PlanPreferencesEntity,
        meals: List<MealEntity>,
        groceries: List<GroceryItemEntity>
    ) {
        upsertPreferences(preferences)
        clearMeals()
        clearGroceries()
        upsertMeals(meals)
        upsertGroceries(groceries)
    }

    @Query("UPDATE meals SET isCompleted = :completed WHERE id = :mealId")
    suspend fun updateMealCompleted(mealId: String, completed: Boolean)

    @Query("UPDATE meals SET isFavorite = :favorite WHERE id = :mealId")
    suspend fun updateMealFavorite(mealId: String, favorite: Boolean)

    @Query("UPDATE grocery_items SET isChecked = :checked WHERE id = :itemId")
    suspend fun updateGroceryChecked(itemId: String, checked: Boolean)

    @Query("UPDATE grocery_items SET isChecked = 0")
    suspend fun uncheckAllGroceries()
}
