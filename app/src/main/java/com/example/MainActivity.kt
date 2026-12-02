package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MealPlanRepository
import com.example.data.generator.GeminiMealPlanGenerator
import com.example.data.generator.SampleMealPlanGenerator
import com.example.data.local.AppDatabase
import com.example.domain.Meal
import com.example.ui.AppTab
import com.example.ui.MealPlanViewModel
import com.example.ui.MealPlannerUiState
import com.example.ui.components.MealArtBadge
import com.example.ui.screens.GroceriesScreen
import com.example.ui.screens.MealDetailScreen
import com.example.ui.screens.PlanSetupTabScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.screens.ZeroWasteScreen
import com.example.ui.theme.MealCraftTheme
import com.example.ui.theme.OliveDeep
import com.example.ui.theme.OlivePrimary
import com.example.ui.theme.SageSoft
import com.example.ui.theme.WarmOutline

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or AI operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MealCraftTheme {
                MealCraftApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealCraftApp() {
    val context = LocalContext.current.applicationContext
    val repository = remember {
        val db = AppDatabase.getInstance(context)
        MealPlanRepository(
            dao = db.mealPlanDao(),
            aiGenerator = GeminiMealPlanGenerator(),
            seedGenerator = SampleMealPlanGenerator()
        )
    }
    val viewModel: MealPlanViewModel = viewModel(
        factory = MealPlanViewModel.provideFactory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val err = uiState.errorMessage
        if (err != null && uiState.isWizardOpen) {
            snackbarHostState.showSnackbar(err)
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = OlivePrimary)
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = Triple(uiState.isWizardOpen, uiState.activeMeal?.id, uiState.selectedTab),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "rootNavigation"
        ) { (isWizardOpen, _, selectedTab) ->
            when {
                isWizardOpen -> {
                    SetupWizardScreen(
                        initialPreferences = uiState.preferences,
                        onDismiss = viewModel::closeSetupWizard,
                        onGeneratePlan = viewModel::generatePlan,
                        errorMessage = uiState.errorMessage,
                        onDismissError = viewModel::clearErrorMessage
                    )
                }

                uiState.activeMeal != null -> {
                    val activeMeal = uiState.activeMeal!!
                    MealDetailScreen(
                        meal = activeMeal,
                        peopleCount = uiState.preferences.peopleCount,
                        onBack = viewModel::closeMealDetail,
                        onToggleCompleted = viewModel::toggleMealCompleted,
                        onToggleFavorite = viewModel::toggleMealFavorite,
                        onSwapMeal = viewModel::openSwapSheet
                    )
                }

                else -> {
                    MainTabbedScaffold(
                        uiState = uiState,
                        selectedTab = selectedTab,
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel
                    )
                }
            }
        }

        if (uiState.swapSourceMeal != null) {
            ModalBottomSheet(
                onDismissRequest = viewModel::dismissSwapSheet,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                SwapMealSheetContent(
                    sourceMeal = uiState.swapSourceMeal!!,
                    isLoading = uiState.isLoadingSwap,
                    options = uiState.swapOptions,
                    onSelectOption = viewModel::applySwap
                )
            }
        }

        if (uiState.isGenerating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = OlivePrimary)
                        Text(
                            text = "Crafting Your Weekly Plan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gemini is balancing protein, carbs, veggies, leftovers, and store aisles...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainTabbedScaffold(
    uiState: MealPlannerUiState,
    selectedTab: AppTab,
    snackbarHostState: SnackbarHostState,
    viewModel: MealPlanViewModel
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            },
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.navigationBarsPadding(),
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = OliveDeep,
                                        selectedTextColor = OliveDeep,
                                        indicatorColor = SageSoft,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = OliveDeep,
                                    selectedTextColor = OliveDeep,
                                    indicatorColor = SageSoft
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        AppTab.PLANNER -> PlannerScreen(
                            uiState = uiState,
                            onSelectMode = viewModel::setPlannerMode,
                            onSelectDay = viewModel::selectDay,
                            onToggleSearch = viewModel::toggleSearch,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onOpenWizard = viewModel::openSetupWizard,
                            onGenerateWithAi = viewModel::regenerateCurrentWithAi,
                            onDismissError = viewModel::clearErrorMessage,
                            onOpenMealDetail = viewModel::openMealDetail,
                            onToggleMealCompleted = viewModel::toggleMealCompleted,
                            onToggleMealFavorite = viewModel::toggleMealFavorite,
                            onSwapMeal = viewModel::openSwapSheet
                        )

                        AppTab.ZERO_WASTE -> ZeroWasteScreen(
                            uiState = uiState,
                            onOpenMealDetail = viewModel::openMealDetail
                        )

                        AppTab.GROCERIES -> GroceriesScreen(
                            uiState = uiState,
                            onSelectSection = viewModel::selectGrocerySection,
                            onToggleItem = viewModel::toggleGroceryChecked,
                            onUncheckAll = viewModel::uncheckAllGroceries
                        )

                        AppTab.SETUP -> PlanSetupTabScreen(
                            uiState = uiState,
                            onOpenWizard = viewModel::openSetupWizard,
                            onRegeneratePlan = viewModel::generatePlan,
                            onDismissError = viewModel::clearErrorMessage
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.PLANNER -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.ZERO_WASTE -> if (selected) Icons.Filled.Recycling else Icons.Outlined.Recycling
    AppTab.GROCERIES -> if (selected) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart
    AppTab.SETUP -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
}

@Composable
private fun SwapMealSheetContent(
    sourceMeal: Meal,
    isLoading: Boolean,
    options: List<Meal>,
    onSelectOption: (Meal) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Swap ${sourceMeal.day.shortLabel} ${sourceMeal.slot.label}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Replacing: ${sourceMeal.title}. Groceries update automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = OlivePrimary,
                    strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Asking Gemini for tailored alternatives...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            options.forEach { alt ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectOption(alt) }
                        .testTag("swap_option_${alt.title.lowercase().replace(" ", "_")}"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, WarmOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MealArtBadge(kind = alt.illustrationKind, size = 56.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alt.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${alt.caloriesPerServing} kcal · ${alt.prepMinutes}m prep · ${alt.cookMinutes}m cook",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = SageSoft) {
                            Text(
                                text = "Use",
                                style = MaterialTheme.typography.labelMedium,
                                color = OliveDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
