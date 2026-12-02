package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MealPlanRepository
import com.example.domain.DayOfWeekPlan
import com.example.domain.GroceryItem
import com.example.domain.Meal
import com.example.domain.MealSlot
import com.example.domain.PlanPreferences
import com.example.domain.StoreSection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MealPlanVM"

enum class AppTab(val label: String) {
    PLANNER("Planner"),
    ZERO_WASTE("Zero Waste"),
    GROCERIES("Groceries"),
    SETUP("Plan Setup")
}

enum class PlannerViewMode(val label: String) {
    DAY("Day"),
    WEEK("Week")
}

private data class NavUiState(
    val selectedTab: AppTab = AppTab.PLANNER,
    val plannerMode: PlannerViewMode = PlannerViewMode.DAY,
    val selectedDay: DayOfWeekPlan = DayOfWeekPlan.MONDAY,
    val activeMealId: String? = null,
    val isWizardOpen: Boolean = false,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val selectedGrocerySection: StoreSection? = null,
    val isGenerating: Boolean = false,
    val isLoadingSwap: Boolean = false,
    val swapSourceMeal: Meal? = null,
    val swapOptions: List<Meal> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class MealPlannerUiState(
    val isLoading: Boolean = true,
    val preferences: PlanPreferences = PlanPreferences(),
    val isAiGenerated: Boolean = false,
    val meals: List<Meal> = emptyList(),
    val groceries: List<GroceryItem> = emptyList(),
    val selectedTab: AppTab = AppTab.PLANNER,
    val plannerMode: PlannerViewMode = PlannerViewMode.DAY,
    val selectedDay: DayOfWeekPlan = DayOfWeekPlan.MONDAY,
    val activeMeal: Meal? = null,
    val isWizardOpen: Boolean = false,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val selectedGrocerySection: StoreSection? = null,
    val isGenerating: Boolean = false,
    val isLoadingSwap: Boolean = false,
    val swapSourceMeal: Meal? = null,
    val swapOptions: List<Meal> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val totalEstimatedCost: Double
        get() = groceries.sumOf { it.estimatedCost }

    val leftoverMealCount: Int
        get() = meals.count { it.isLeftoverMeal }

    val sharedIngredientCount: Int
        get() = groceries.count { it.usedInMealCount >= 2 }

    val dinnersBalancedCount: Int
        get() = meals.count { it.slot == MealSlot.DINNER && it.dinnerBalance != null }
}

class MealPlanViewModel(
    private val repository: MealPlanRepository
) : ViewModel() {

    private val navState = MutableStateFlow(NavUiState())

    val uiState: StateFlow<MealPlannerUiState> = combine(
        repository.preferencesFlow,
        repository.isAiGeneratedFlow,
        repository.mealsFlow,
        repository.groceriesFlow,
        navState
    ) { prefs, isAiGenerated, meals, groceries, nav ->
        val resolvedPrefs = prefs ?: PlanPreferences()
        val activeMeal = nav.activeMealId?.let { id -> meals.firstOrNull { it.id == id } }
        MealPlannerUiState(
            isLoading = meals.isEmpty(),
            preferences = resolvedPrefs,
            isAiGenerated = isAiGenerated,
            meals = meals,
            groceries = groceries,
            selectedTab = nav.selectedTab,
            plannerMode = nav.plannerMode,
            selectedDay = nav.selectedDay,
            activeMeal = activeMeal,
            isWizardOpen = nav.isWizardOpen,
            isSearchActive = nav.isSearchActive,
            searchQuery = nav.searchQuery,
            selectedGrocerySection = nav.selectedGrocerySection,
            isGenerating = nav.isGenerating,
            isLoadingSwap = nav.isLoadingSwap,
            swapSourceMeal = nav.swapSourceMeal,
            swapOptions = nav.swapOptions,
            statusMessage = nav.statusMessage,
            errorMessage = nav.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MealPlannerUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: AppTab) {
        navState.update { it.copy(selectedTab = tab, activeMealId = null, isSearchActive = false, searchQuery = "") }
    }

    fun setPlannerMode(mode: PlannerViewMode) {
        navState.update { it.copy(plannerMode = mode) }
    }

    fun selectDay(day: DayOfWeekPlan) {
        navState.update { it.copy(selectedDay = day) }
    }

    fun openMealDetail(mealId: String) {
        navState.update { it.copy(activeMealId = mealId) }
    }

    fun closeMealDetail() {
        navState.update { it.copy(activeMealId = null) }
    }

    fun openSetupWizard() {
        navState.update { it.copy(isWizardOpen = true) }
    }

    fun closeSetupWizard() {
        navState.update { it.copy(isWizardOpen = false) }
    }

    fun toggleSearch() {
        navState.update {
            val next = !it.isSearchActive
            it.copy(isSearchActive = next, searchQuery = if (!next) "" else it.searchQuery)
        }
    }

    fun updateSearchQuery(query: String) {
        navState.update { it.copy(searchQuery = query) }
    }

    fun selectGrocerySection(section: StoreSection?) {
        navState.update { it.copy(selectedGrocerySection = section) }
    }

    fun toggleMealCompleted(meal: Meal) {
        viewModelScope.launch {
            repository.toggleMealCompleted(meal.id, !meal.isCompleted)
        }
    }

    fun toggleMealFavorite(meal: Meal) {
        viewModelScope.launch {
            repository.toggleMealFavorite(meal.id, !meal.isFavorite)
        }
    }

    fun toggleGroceryChecked(item: GroceryItem) {
        viewModelScope.launch {
            repository.toggleGroceryChecked(item.id, !item.isChecked)
        }
    }

    fun uncheckAllGroceries() {
        viewModelScope.launch {
            repository.uncheckAllGroceries()
            navState.update { it.copy(statusMessage = "Grocery checkboxes cleared") }
        }
    }

    fun regenerateCurrentWithAi() {
        generatePlan(uiState.value.preferences)
    }

    fun generatePlan(preferences: PlanPreferences) {
        viewModelScope.launch {
            navState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                repository.generateAndSavePlan(preferences)
                navState.update {
                    it.copy(
                        isGenerating = false,
                        isWizardOpen = false,
                        selectedTab = AppTab.PLANNER,
                        selectedDay = DayOfWeekPlan.MONDAY,
                        activeMealId = null,
                        errorMessage = null,
                        statusMessage = "Gemini generated your ${preferences.peopleCount}-person weekly plan"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI plan generation failed", e)
                navState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate weekly plan with Gemini AI."
                    )
                }
            }
        }
    }

    fun openSwapSheet(meal: Meal) {
        viewModelScope.launch {
            navState.update {
                it.copy(
                    swapSourceMeal = meal,
                    swapOptions = emptyList(),
                    isLoadingSwap = true,
                    errorMessage = null
                )
            }
            try {
                val options = repository.getSwapOptions(meal, uiState.value.preferences)
                navState.update {
                    it.copy(
                        isLoadingSwap = false,
                        swapOptions = options
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI swap options failed", e)
                navState.update {
                    it.copy(
                        isLoadingSwap = false,
                        swapSourceMeal = null,
                        errorMessage = e.localizedMessage ?: "Could not load swap ideas from Gemini AI."
                    )
                }
            }
        }
    }

    fun dismissSwapSheet() {
        navState.update { it.copy(swapSourceMeal = null, swapOptions = emptyList(), isLoadingSwap = false) }
    }

    fun applySwap(newMeal: Meal) {
        val currentMeals = uiState.value.meals
        val peopleCount = uiState.value.preferences.peopleCount
        viewModelScope.launch {
            repository.applyMealSwap(newMeal, currentMeals, peopleCount)
            navState.update {
                it.copy(
                    swapSourceMeal = null,
                    swapOptions = emptyList(),
                    isLoadingSwap = false,
                    statusMessage = "Swapped to ${newMeal.title} & updated grocery list"
                )
            }
        }
    }

    fun clearStatusMessage() {
        navState.update { it.copy(statusMessage = null) }
    }

    fun clearErrorMessage() {
        navState.update { it.copy(errorMessage = null) }
    }

    companion object {
        fun provideFactory(repository: MealPlanRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    MealPlanViewModel(repository)
                }
            }
    }
}
