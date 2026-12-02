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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.GroceryItem
import com.example.domain.StoreSection
import com.example.ui.MealPlannerUiState
import com.example.ui.components.CurvedOliveHeader
import com.example.ui.components.storeSectionIcon
import com.example.ui.components.storeSectionTint
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.BerryRose
import com.example.ui.theme.OliveDeep
import com.example.ui.theme.OlivePrimary
import com.example.ui.theme.SageSoft
import com.example.ui.theme.WarmOutline
import java.util.Locale

@Composable
fun GroceriesScreen(
    uiState: MealPlannerUiState,
    onSelectSection: (StoreSection?) -> Unit,
    onToggleItem: (GroceryItem) -> Unit,
    onUncheckAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSection = uiState.selectedGrocerySection
    val filteredGroceries = if (activeSection == null) {
        uiState.groceries
    } else {
        uiState.groceries.filter { it.storeSection == activeSection }
    }
    val grouped = filteredGroceries.groupBy { it.storeSection }
        .toSortedMap(compareBy { it.sortOrder })

    val checkedCount = uiState.groceries.count { it.isChecked }
    val totalCount = uiState.groceries.size
    val totalCost = uiState.totalEstimatedCost
    val budget = uiState.preferences.weeklyBudgetDollars.toDouble()
    val withinBudget = totalCost <= budget

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CurvedOliveHeader(
            title = activeSection?.label ?: "Groceries",
            subtitle = "$checkedCount of $totalCount items checked · For ${uiState.preferences.peopleCount} ${if (uiState.preferences.peopleCount == 1) "person" else "people"}",
            actions = {
                IconButton(
                    onClick = onUncheckAll,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("groceries_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = "Reset checked items",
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionFilterRow(
                        selectedSection = activeSection,
                        onSelectSection = onSelectSection
                    )
                }

                item {
                    BudgetMeterCard(
                        estimatedTotal = totalCost,
                        weeklyBudget = budget,
                        withinBudget = withinBudget,
                        checkedCount = checkedCount,
                        totalCount = totalCount
                    )
                }

                grouped.forEach { (section, itemsInSection) ->
                    item(key = "header_${section.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = storeSectionIcon(section),
                                    contentDescription = null,
                                    tint = storeSectionTint(section),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${itemsInSection.size} items · $${String.format(Locale.US, "%.2f", itemsInSection.sumOf { it.estimatedCost })}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(itemsInSection, key = { it.id }) { item ->
                        GroceryRowCard(
                            item = item,
                            onToggle = { onToggleItem(item) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun SectionFilterRow(
    selectedSection: StoreSection?,
    onSelectSection: (StoreSection?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            SectionFilterChip(
                label = "All",
                selected = selectedSection == null,
                onClick = { onSelectSection(null) },
                testTag = "grocery_filter_all"
            )
        }
        items(StoreSection.entries, key = { it.name }) { section ->
            SectionFilterChip(
                label = section.label,
                selected = selectedSection == section,
                onClick = { onSelectSection(section) },
                testTag = "grocery_filter_${section.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun SectionFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = if (selected) OlivePrimary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) OlivePrimary else WarmOutline)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else OliveDeep,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun BudgetMeterCard(
    estimatedTotal: Double,
    weeklyBudget: Double,
    withinBudget: Boolean,
    checkedCount: Int,
    totalCount: Int
) {
    val progress = if (weeklyBudget > 0) (estimatedTotal / weeklyBudget).toFloat().coerceIn(0f, 1f) else 0.5f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Weekly Grocery Estimate",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (withinBudget) "Within your $${weeklyBudget.toInt()} weekly budget" else "Slightly over $${weeklyBudget.toInt()} budget — try swapping protein or staples",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (withinBudget) OlivePrimary else BerryRose
                    )
                }
                Text(
                    text = "$${String.format(Locale.US, "%.2f", estimatedTotal)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (withinBudget) OliveDeep else AmberWarm,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (withinBudget) OlivePrimary else AmberWarm,
                trackColor = WarmOutline.copy(alpha = 0.45f),
                strokeCap = StrokeCap.Round
            )
            Text(
                text = "$checkedCount/$totalCount shopped · Organized by store aisle",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GroceryRowCard(
    item: GroceryItem,
    onToggle: () -> Unit
) {
    val tint = storeSectionTint(item.storeSection)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle)
            .testTag("grocery_item_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (item.isChecked) MaterialTheme.colorScheme.surface.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (item.isChecked) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                contentDescription = if (item.isChecked) "Checked" else "Unchecked",
                tint = if (item.isChecked) OlivePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = storeSectionIcon(item.storeSection),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.quantityLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = OliveDeep,
                        fontWeight = FontWeight.Medium
                    )
                    if (item.usedInMealCount >= 2) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(shape = RoundedCornerShape(50), color = SageSoft) {
                            Text(
                                text = "Used in ${item.usedInMealCount} meals (${item.usedInDaysLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = OliveDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "· ${item.usedInDaysLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$${String.format(Locale.US, "%.2f", item.estimatedCost)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
