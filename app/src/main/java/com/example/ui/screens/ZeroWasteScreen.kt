package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.Meal
import com.example.domain.MealSlot
import com.example.ui.MealPlannerUiState
import com.example.ui.components.AiStatusBanner
import com.example.ui.components.CurvedOliveHeader
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.BotanicalTeal
import com.example.ui.theme.BotanicalTealSoft
import com.example.ui.theme.OliveDeep
import com.example.ui.theme.OlivePrimary
import com.example.ui.theme.SageSoft
import com.example.ui.theme.WarmOutline

@Composable
fun ZeroWasteScreen(
    uiState: MealPlannerUiState,
    onOpenMealDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val leftoverMeals = uiState.meals.filter { it.isLeftoverMeal }.sortedBy { it.day.dayIndex }
    val sharedGroceries = uiState.groceries.filter { it.usedInMealCount >= 2 }
        .sortedByDescending { it.usedInMealCount }
    val dinners = uiState.meals.filter { it.slot == MealSlot.DINNER }.sortedBy { it.day.dayIndex }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CurvedOliveHeader(
            title = "Zero-Waste & Balance",
            subtitle = "${leftoverMeals.size} leftover meals · ${sharedGroceries.size} shared staples · ${dinners.size} balanced dinners"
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
                    AiStatusBanner(
                        isAiGenerated = uiState.isAiGenerated,
                        isGenerating = uiState.isGenerating,
                        errorMessage = uiState.errorMessage
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZeroWasteMetricCard(
                            title = "Leftover Meals",
                            value = "${leftoverMeals.size}",
                            subtitle = "Target: at least 2",
                            tint = AmberWarm,
                            bg = AmberSoft,
                            modifier = Modifier.weight(1f)
                        )
                        ZeroWasteMetricCard(
                            title = "Shared Items",
                            value = "${sharedGroceries.size}",
                            subtitle = "Cross-meal overlap",
                            tint = OliveDeep,
                            bg = SageSoft,
                            modifier = Modifier.weight(1f)
                        )
                        ZeroWasteMetricCard(
                            title = "Balanced Dinners",
                            value = "${dinners.count { it.dinnerBalance != null }}/7",
                            subtitle = "Protein + Carb + Veg",
                            tint = BotanicalTeal,
                            bg = BotanicalTealSoft,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    SectionHeading(
                        title = "Leftover Reuse Schedule",
                        subtitle = "Cook extra on dinner nights to save weekday prep time"
                    )
                }

                items(leftoverMeals, key = { it.id }) { meal ->
                    LeftoverChainCard(
                        leftoverMeal = meal,
                        onOpenMealDetail = { onOpenMealDetail(meal.id) }
                    )
                }

                item {
                    SectionHeading(
                        title = "Shared Ingredients (Waste Cutters)",
                        subtitle = "Ingredients used across multiple recipes Monday–Sunday"
                    )
                }

                items(sharedGroceries.take(10), key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Recycling,
                                    contentDescription = null,
                                    tint = OlivePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${item.quantityLabel} · ${item.usedInDaysLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(50), color = SageSoft) {
                                Text(
                                    text = "${item.usedInMealCount} meals",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OliveDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    SectionHeading(
                        title = "7-Day Dinner Balance Check",
                        subtitle = "Every dinner pairs protein, complex carbs, and vegetables"
                    )
                }

                items(dinners, key = { it.id }) { dinner ->
                    val balance = dinner.dinnerBalance
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenMealDetail(dinner.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${dinner.day.shortLabel} · ${dinner.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Balanced",
                                    tint = BotanicalTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (balance != null) {
                                Text(
                                    text = "Protein: ${balance.proteinSource} (${balance.proteinGrams}g)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OliveDeep
                                )
                                Text(
                                    text = "Carbs: ${balance.carbSource} · Veggies: ${balance.vegetableSource}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun ZeroWasteMetricCard(
    title: String,
    value: String,
    subtitle: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = tint,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = tint
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tint.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun LeftoverChainCard(
    leftoverMeal: Meal,
    onOpenMealDetail: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AmberWarm.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenMealDetail)
            .testTag("leftover_chain_${leftoverMeal.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(50), color = AmberSoft) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Eco,
                            contentDescription = null,
                            tint = AmberWarm,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${leftoverMeal.leftoverSourceDay?.shortLabel} Dinner",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6B3E0F),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "reused for",
                    tint = AmberWarm,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(shape = RoundedCornerShape(50), color = SageSoft) {
                    Text(
                        text = "${leftoverMeal.day.shortLabel} ${leftoverMeal.slot.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OliveDeep,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = leftoverMeal.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Reuses ${leftoverMeal.leftoverSourceMealTitle ?: "previous dinner"} · Ready in ${leftoverMeal.totalMinutes} min",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
