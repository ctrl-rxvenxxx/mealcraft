package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.Meal
import com.example.domain.MealIngredient
import com.example.ui.components.CurvedOliveHeader
import com.example.ui.components.MealArtBadge
import com.example.ui.components.PillSegmentedControl
import com.example.ui.components.storeSectionIcon
import com.example.ui.components.storeSectionTint
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.BotanicalTeal
import com.example.ui.theme.BotanicalTealSoft
import com.example.ui.theme.OliveDeep
import com.example.ui.theme.OlivePrimary
import com.example.ui.theme.SageSoft
import com.example.ui.theme.WarmOutline
import java.util.Locale
import kotlin.math.roundToInt

private enum class DetailTab(val label: String) {
    INGREDIENTS("Ingredients"),
    STEPS("Steps")
}

@Composable
fun MealDetailScreen(
    meal: Meal,
    peopleCount: Int,
    onBack: () -> Unit,
    onToggleCompleted: (Meal) -> Unit,
    onToggleFavorite: (Meal) -> Unit,
    onSwapMeal: (Meal) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedDetailTab by remember { mutableStateOf(DetailTab.INGREDIENTS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        CurvedOliveHeader(
            title = meal.title,
            subtitle = "${meal.day.fullName} · ${meal.slot.label}",
            onBackClick = onBack,
            actions = {
                IconButton(
                    onClick = { onToggleFavorite(meal) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("detail_favorite_button")
                ) {
                    Icon(
                        imageVector = if (meal.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite meal",
                        tint = Color.White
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeroMealCard(
                        meal = meal,
                        peopleCount = peopleCount,
                        onToggleCompleted = { onToggleCompleted(meal) },
                        onToggleFavorite = { onToggleFavorite(meal) },
                        onSwap = { onSwapMeal(meal) }
                    )
                }

                if (meal.isLeftoverMeal && meal.leftoverSourceMealTitle != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = AmberSoft,
                            border = BorderStroke(1.dp, AmberWarm.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Recycling,
                                    contentDescription = null,
                                    tint = AmberWarm
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Leftover Reuse Meal",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF6B3E0F),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Uses saved portions from ${meal.leftoverSourceDay?.fullName} Dinner (${meal.leftoverSourceMealTitle}) to cut prep time & waste.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF6B3E0F)
                                    )
                                }
                            }
                        }
                    }
                }

                if (meal.dinnerBalance != null) {
                    item {
                        DinnerBalanceCard(meal = meal)
                    }
                }

                if (meal.sharedIngredients.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SageSoft,
                            border = BorderStroke(1.dp, OlivePrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestaurantMenu,
                                    contentDescription = null,
                                    tint = OliveDeep
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Zero-Waste Shared Ingredients",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OliveDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${meal.sharedIngredients.joinToString(", ")} — reused across other meals this week.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OliveDeep
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    PillSegmentedControl(
                        options = DetailTab.entries,
                        selected = selectedDetailTab,
                        labelFor = { it.label },
                        onSelect = { selectedDetailTab = it },
                        testTagPrefix = "detail_tab"
                    )
                }

                if (selectedDetailTab == DetailTab.INGREDIENTS) {
                    items(meal.ingredients) { ing ->
                        IngredientRowCard(ingredient = ing, peopleCount = peopleCount)
                    }
                } else {
                    itemsIndexed(meal.steps) { index, step ->
                        StepCard(stepNumber = index + 1, text = step)
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun HeroMealCard(
    meal: Meal,
    peopleCount: Int,
    onToggleCompleted: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSwap: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SageSoft.copy(alpha = 0.55f))
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                MealArtBadge(kind = meal.illustrationKind, size = 148.dp)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HeroActionItem(
                    icon = if (meal.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                    label = if (meal.isCompleted) "Cooked" else "Mark Cooked",
                    tint = if (meal.isCompleted) OlivePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onToggleCompleted,
                    testTag = "detail_action_cooked"
                )
                HeroActionItem(
                    icon = if (meal.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (meal.isFavorite) "Saved" else "Favorite",
                    tint = if (meal.isFavorite) Color(0xFFB43D56) else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onToggleFavorite,
                    testTag = "detail_action_favorite"
                )
                HeroActionItem(
                    icon = Icons.Outlined.Autorenew,
                    label = "Swap Meal",
                    tint = OlivePrimary,
                    onClick = onSwap,
                    testTag = "detail_action_swap"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NutritionPill(
                    label = "Calories",
                    value = "${meal.caloriesPerServing} kcal",
                    bg = AmberSoft,
                    fg = Color(0xFF6B3E0F),
                    modifier = Modifier.weight(1f)
                )
                NutritionPill(
                    label = "Protein",
                    value = "${meal.proteinGrams}g",
                    bg = SageSoft,
                    fg = OliveDeep,
                    modifier = Modifier.weight(1f)
                )
                NutritionPill(
                    label = "Carbs",
                    value = "${meal.carbsGrams}g",
                    bg = MaterialTheme.colorScheme.background,
                    fg = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                NutritionPill(
                    label = "Fat",
                    value = "${meal.fatGrams}g",
                    bg = BotanicalTealSoft,
                    fg = BotanicalTeal,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = OliveDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${meal.prepMinutes}m prep · ${meal.cookMinutes}m cook (${meal.totalMinutes}m total)",
                            style = MaterialTheme.typography.labelLarge,
                            color = OliveDeep
                        )
                    }
                    Text(
                        text = "$${String.format(Locale.US, "%.2f", meal.estimatedCostForHousehold)} ($peopleCount ppl)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun NutritionPill(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun HeroActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}

@Composable
private fun DinnerBalanceCard(meal: Meal) {
    val balance = meal.dinnerBalance ?: return
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Balanced Dinner Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            BalanceItemRow("Protein", balance.proteinSource, "${balance.proteinGrams}g", OlivePrimary, SageSoft)
            BalanceItemRow("Carbs", balance.carbSource, "${balance.carbsGrams}g", AmberWarm, AmberSoft)
            BalanceItemRow("Vegetables", balance.vegetableSource, "${balance.veggiesServings} servings", BotanicalTeal, BotanicalTealSoft)
        }
    }
}

@Composable
private fun BalanceItemRow(
    category: String,
    source: String,
    metric: String,
    accent: Color,
    bg: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = source,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = metric,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun IngredientRowCard(
    ingredient: MealIngredient,
    peopleCount: Int
) {
    val scaledQty = ingredient.quantityPerPerson * peopleCount.coerceAtLeast(1)
    val rounded = (scaledQty * 4).roundToInt() / 4.0
    val qtyStr = if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else String.format(Locale.US, "%.1f", rounded)
    val tint = storeSectionTint(ingredient.storeSection)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = storeSectionIcon(ingredient.storeSection),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = ingredient.storeSection.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$qtyStr ${ingredient.unit}".trim(),
                style = MaterialTheme.typography.labelLarge,
                color = OliveDeep,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StepCard(stepNumber: Int, text: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(OlivePrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$stepNumber",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
