package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DayOfWeekPlan
import com.example.domain.Meal
import com.example.domain.MealSlot
import com.example.ui.MealPlannerUiState
import com.example.ui.PlannerViewMode
import com.example.ui.components.AiStatusBanner
import com.example.ui.components.CurvedOliveHeader
import com.example.ui.components.MealArtBadge
import com.example.ui.components.PillSegmentedControl
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.BotanicalTeal
import com.example.ui.theme.BotanicalTealSoft
import com.example.ui.theme.OliveDeep
import com.example.ui.theme.OlivePrimary
import com.example.ui.theme.SageSoft
import com.example.ui.theme.WarmOutline
import java.util.Locale

@Composable
fun PlannerScreen(
    uiState: MealPlannerUiState,
    onSelectMode: (PlannerViewMode) -> Unit,
    onSelectDay: (DayOfWeekPlan) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenWizard: () -> Unit,
    onGenerateWithAi: () -> Unit,
    onDismissError: () -> Unit,
    onOpenMealDetail: (String) -> Unit,
    onToggleMealCompleted: (Meal) -> Unit,
    onToggleMealFavorite: (Meal) -> Unit,
    onSwapMeal: (Meal) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val query = uiState.searchQuery.trim().lowercase()
    val dayMeals = uiState.meals
        .filter { it.day == uiState.selectedDay }
        .filter {
            query.isEmpty() ||
                it.title.lowercase().contains(query) ||
                it.subtitle.lowercase().contains(query) ||
                it.sharedIngredients.any { ing -> ing.lowercase().contains(query) }
        }
        .sortedBy { it.slot.sortOrder }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CurvedOliveHeader(
            title = "Meal Planner",
            subtitle = "${prefs.peopleCount} ${if (prefs.peopleCount == 1) "person" else "people"} · $${prefs.weeklyBudgetDollars}/wk · ${prefs.cookingSkill.label}",
            actions = {
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("planner_search_button")
                ) {
                    Icon(
                        imageVector = if (uiState.isSearchActive) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search meals",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onOpenWizard,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("planner_customize_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Customize meal plan",
                        tint = Color.White
                    )
                }
            },
            bottomContent = {
                AnimatedVisibility(visible = uiState.isSearchActive) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search meals or shared ingredients...", color = Color.White.copy(alpha = 0.7f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.8f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                            cursorColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("planner_search_input")
                    )
                }
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    PillSegmentedControl(
                        options = PlannerViewMode.entries,
                        selected = uiState.plannerMode,
                        labelFor = { it.label },
                        onSelect = onSelectMode,
                        testTagPrefix = "planner_mode"
                    )
                }

                item {
                    AiStatusBanner(
                        isAiGenerated = uiState.isAiGenerated,
                        isGenerating = uiState.isGenerating,
                        errorMessage = uiState.errorMessage,
                        onGenerateWithAi = onGenerateWithAi,
                        onDismissError = onDismissError
                    )
                }

                if (uiState.plannerMode == PlannerViewMode.DAY) {
                    item {
                        DaySelectorStrip(
                            selectedDay = uiState.selectedDay,
                            meals = uiState.meals,
                            onSelectDay = onSelectDay
                        )
                    }

                    item {
                        DailySummaryProgressCard(
                            day = uiState.selectedDay,
                            dayMeals = uiState.meals.filter { it.day == uiState.selectedDay },
                            maxMinutes = if (uiState.selectedDay.isWeekend) prefs.weekendMaxMinutes else prefs.weekdayMaxMinutes,
                            dailyBudgetTarget = prefs.weeklyBudgetDollars / 7.0
                        )
                    }

                    if (dayMeals.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Restaurant,
                                        contentDescription = null,
                                        tint = OlivePrimary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No matching meals on ${uiState.selectedDay.fullName}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    } else {
                        items(dayMeals, key = { it.id }) { meal ->
                            MealSlotSectionCard(
                                meal = meal,
                                peopleCount = prefs.peopleCount,
                                onClick = { onOpenMealDetail(meal.id) },
                                onToggleCompleted = { onToggleMealCompleted(meal) },
                                onToggleFavorite = { onToggleMealFavorite(meal) },
                                onSwap = { onSwapMeal(meal) }
                            )
                        }
                    }
                } else {
                    item {
                        WeeklyOverviewSummaryBanner(
                            uiState = uiState,
                            onOpenWizard = onOpenWizard
                        )
                    }

                    items(DayOfWeekPlan.entries, key = { it.name }) { day ->
                        val mealsForDay = uiState.meals
                            .filter { it.day == day }
                            .sortedBy { it.slot.sortOrder }
                        WeekDayTimelineCard(
                            day = day,
                            meals = mealsForDay,
                            maxMinutesPerMeal = if (day.isWeekend) prefs.weekendMaxMinutes else prefs.weekdayMaxMinutes,
                            onSelectDayForDetail = {
                                onSelectDay(day)
                                onSelectMode(PlannerViewMode.DAY)
                            },
                            onOpenMealDetail = onOpenMealDetail
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun DaySelectorStrip(
    selectedDay: DayOfWeekPlan,
    meals: List<Meal>,
    onSelectDay: (DayOfWeekPlan) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(DayOfWeekPlan.entries, key = { it.name }) { day ->
            val isSelected = day == selectedDay
            val dayMeals = meals.filter { it.day == day }
            val hasLeftover = dayMeals.any { it.isLeftoverMeal }
            val completedCount = dayMeals.count { it.isCompleted }

            Surface(
                modifier = Modifier
                    .width(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectDay(day) }
                    .testTag("day_pill_${day.shortLabel.lowercase()}"),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) OliveDeep else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) OliveDeep else WarmOutline
                )
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasLeftover) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color(0xFFF6C677) else AmberWarm)
                            )
                        }
                        Text(
                            text = "$completedCount/4",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailySummaryProgressCard(
    day: DayOfWeekPlan,
    dayMeals: List<Meal>,
    maxMinutes: Int,
    dailyBudgetTarget: Double
) {
    val totalCalories = dayMeals.sumOf { it.caloriesPerServing }
    val totalProtein = dayMeals.sumOf { it.proteinGrams }
    val totalCarbs = dayMeals.sumOf { it.carbsGrams }
    val totalPrepCook = dayMeals.sumOf { it.totalMinutes }
    val dinnerTime = dayMeals.firstOrNull { it.slot == MealSlot.DINNER }?.totalMinutes ?: 0
    val dayCost = dayMeals.sumOf { it.estimatedCostForHousehold }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${day.fullName} Snapshot",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SageSoft
                ) {
                    Text(
                        text = if (day.isWeekend) "Weekend cap ${maxMinutes}m" else "Weekday cap ${maxMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = OliveDeep,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            MacroBarRow(
                label = "Daily Energy",
                valueText = "$totalCalories kcal / 2000",
                progress = (totalCalories / 2000f).coerceIn(0f, 1f),
                barColor = OlivePrimary
            )
            MacroBarRow(
                label = "Protein & Carbs",
                valueText = "${totalProtein}g P · ${totalCarbs}g C",
                progress = (totalProtein / 100f).coerceIn(0f, 1f),
                barColor = BotanicalTeal
            )
            MacroBarRow(
                label = "Dinner Cook Time",
                valueText = "$dinnerTime / $maxMinutes min (Day total ${totalPrepCook}m)",
                progress = if (maxMinutes > 0) (dinnerTime.toFloat() / maxMinutes).coerceIn(0f, 1f) else 0.5f,
                barColor = AmberWarm
            )
            MacroBarRow(
                label = "Est. Day Spend",
                valueText = "$${String.format(Locale.US, "%.2f", dayCost)} / $${String.format(Locale.US, "%.2f", dailyBudgetTarget)} target",
                progress = if (dailyBudgetTarget > 0) (dayCost / dailyBudgetTarget).toFloat().coerceIn(0f, 1f) else 0.5f,
                barColor = OliveAccentBarColor
            )
        }
    }
}

private val OliveAccentBarColor = Color(0xFF6B8E23)

@Composable
private fun MacroBarRow(
    label: String,
    valueText: String,
    progress: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = barColor,
            trackColor = WarmOutline.copy(alpha = 0.45f),
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun MealSlotSectionCard(
    meal: Meal,
    peopleCount: Int,
    onClick: () -> Unit,
    onToggleCompleted: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSwap: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggleCompleted)
                    .padding(vertical = 2.dp, horizontal = 2.dp)
                    .testTag("meal_complete_toggle_${meal.id}")
            ) {
                Icon(
                    imageVector = if (meal.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = if (meal.isCompleted) "Completed" else "Mark completed",
                    tint = if (meal.isCompleted) OlivePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = meal.slot.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${meal.caloriesPerServing} Cal · ${meal.proteinGrams}g protein · for $peopleCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSwap,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("meal_swap_${meal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Autorenew,
                        contentDescription = "Swap ${meal.title}",
                        tint = OlivePrimary
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("meal_fav_${meal.id}")
                ) {
                    Icon(
                        imageVector = if (meal.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite ${meal.title}",
                        tint = if (meal.isFavorite) Color(0xFFB43D56) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onClick)
                .testTag("meal_card_${meal.id}"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (meal.isLeftoverMeal) AmberWarm.copy(alpha = 0.45f) else WarmOutline),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MealArtBadge(kind = meal.illustrationKind, size = 78.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = meal.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BadgePill(
                            text = "${meal.caloriesPerServing} kcal",
                            containerColor = AmberSoft,
                            contentColor = Color(0xFF6B3E0F)
                        )
                        TimeChip(prep = meal.prepMinutes, cook = meal.cookMinutes)
                        if (meal.isLeftoverMeal) {
                            BadgePill(
                                text = "Leftovers (${meal.leftoverSourceDay?.shortLabel})",
                                containerColor = AmberSoft,
                                contentColor = Color(0xFF6B3E0F)
                            )
                        } else if (meal.dinnerBalance != null) {
                            BadgePill(
                                text = "Balanced P·C·V",
                                containerColor = BotanicalTealSoft,
                                contentColor = BotanicalTeal
                            )
                        }
                    }
                    if (meal.sharedIngredients.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Recycling,
                                contentDescription = null,
                                tint = OlivePrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Shares ${meal.sharedIngredients.take(3).joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OliveDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeChip(prep: Int, cook: Int) {
    Surface(
        shape = RoundedCornerShape(50),
        color = SageSoft
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = OliveDeep,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (cook > 0) "${prep}m prep · ${cook}m cook" else "${prep}m prep",
                style = MaterialTheme.typography.labelSmall,
                color = OliveDeep,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WeeklyOverviewSummaryBanner(
    uiState: MealPlannerUiState,
    onOpenWizard: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SageSoft,
        border = BorderStroke(1.dp, OlivePrimary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monday – Sunday Overview",
                    style = MaterialTheme.typography.titleMedium,
                    color = OliveDeep,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OlivePrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenWizard)
                        .testTag("week_edit_prefs_pill")
                ) {
                    Text(
                        text = "Edit Plan",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Text(
                text = "Est. groceries $${String.format(Locale.US, "%.2f", uiState.totalEstimatedCost)} / $${uiState.preferences.weeklyBudgetDollars} budget · ${uiState.leftoverMealCount} leftover meals · ${uiState.sharedIngredientCount} shared ingredients · ${uiState.dinnersBalancedCount}/7 balanced dinners",
                style = MaterialTheme.typography.bodySmall,
                color = OliveDeep
            )
        }
    }
}

@Composable
private fun WeekDayTimelineCard(
    day: DayOfWeekPlan,
    meals: List<Meal>,
    maxMinutesPerMeal: Int,
    onSelectDayForDetail: () -> Unit,
    onOpenMealDetail: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("week_day_card_${day.shortLabel.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSelectDayForDetail)
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = day.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OliveDeep
                )
                Text(
                    text = "Max ${maxMinutesPerMeal}m/meal · Open Day →",
                    style = MaterialTheme.typography.labelSmall,
                    color = OlivePrimary
                )
            }
            meals.forEach { meal ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenMealDetail(meal.id) }
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = meal.slot.label.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            if (meal.isLeftoverMeal) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• Leftovers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarm,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = meal.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${meal.caloriesPerServing} kcal · ${meal.totalMinutes}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = OliveDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
