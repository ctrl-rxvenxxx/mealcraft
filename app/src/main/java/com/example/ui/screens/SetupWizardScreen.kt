package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CookingSkill
import com.example.domain.DietaryOption
import com.example.domain.PlanPreferences
import com.example.ui.MealPlannerUiState
import com.example.ui.components.AiStatusBanner
import com.example.ui.components.CurvedOliveHeader
import com.example.ui.theme.OliveDeep
import com.example.ui.theme.OlivePrimary
import com.example.ui.theme.SageSoft
import com.example.ui.theme.WarmOutline
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanSetupTabScreen(
    uiState: MealPlannerUiState,
    onOpenWizard: () -> Unit,
    onRegeneratePlan: (PlanPreferences) -> Unit,
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CurvedOliveHeader(
            title = "Plan Setup",
            subtitle = "Customize household, diet, budget, skill & cooking time"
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
                        errorMessage = uiState.errorMessage,
                        onGenerateWithAi = { onRegeneratePlan(prefs) },
                        onDismissError = onDismissError
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Active Weekly Profile",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            SetupSummaryRow("Household Size", "${prefs.peopleCount} ${if (prefs.peopleCount == 1) "person" else "people"}")
                            SetupSummaryRow("Weekly Budget", "$${prefs.weeklyBudgetDollars} / week")
                            SetupSummaryRow("Cooking Skill", prefs.cookingSkill.label)
                            SetupSummaryRow("Cooking Time", "${prefs.weekdayMaxMinutes}m weekday · ${prefs.weekendMaxMinutes}m weekend")

                            Text(
                                text = "Dietary Needs & Allergies",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (prefs.dietaryTags.isEmpty() && prefs.customAllergiesOrNotes.isBlank()) {
                                    Surface(shape = RoundedCornerShape(50), color = SageSoft) {
                                        Text(
                                            text = "No restrictions",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OliveDeep,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                } else {
                                    prefs.dietaryTags.forEach { tag ->
                                        Surface(shape = RoundedCornerShape(50), color = SageSoft) {
                                            Text(
                                                text = tag.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = OliveDeep,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    if (prefs.customAllergiesOrNotes.isNotBlank()) {
                                        Surface(shape = RoundedCornerShape(50), color = SageSoft) {
                                            Text(
                                                text = prefs.customAllergiesOrNotes,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = OliveDeep,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = onOpenWizard,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = OlivePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_setup_wizard_button")
                    ) {
                        Icon(imageVector = Icons.Outlined.Tune, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Preferences & Rebuild Plan", style = MaterialTheme.typography.labelLarge)
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Quick Presets",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            PresetButtonRow(
                                label = "Vegetarian Family of 4 · $150/wk · Beginner",
                                onClick = {
                                    onRegeneratePlan(
                                        PlanPreferences(
                                            peopleCount = 4,
                                            dietaryTags = setOf(DietaryOption.VEGETARIAN),
                                            weeklyBudgetDollars = 150,
                                            cookingSkill = CookingSkill.BEGINNER,
                                            weekdayMaxMinutes = 25,
                                            weekendMaxMinutes = 45
                                        )
                                    )
                                }
                            )
                            PresetButtonRow(
                                label = "Gluten & Dairy-Free Couple · $130/wk",
                                onClick = {
                                    onRegeneratePlan(
                                        PlanPreferences(
                                            peopleCount = 2,
                                            dietaryTags = setOf(DietaryOption.GLUTEN_FREE, DietaryOption.DAIRY_FREE, DietaryOption.HIGH_PROTEIN),
                                            weeklyBudgetDollars = 130,
                                            cookingSkill = CookingSkill.INTERMEDIATE,
                                            weekdayMaxMinutes = 35,
                                            weekendMaxMinutes = 60
                                        )
                                    )
                                }
                            )
                            PresetButtonRow(
                                label = "Solo Budget Prep · $75/wk · 25m Weekdays",
                                onClick = {
                                    onRegeneratePlan(
                                        PlanPreferences(
                                            peopleCount = 1,
                                            dietaryTags = setOf(DietaryOption.HIGH_PROTEIN),
                                            weeklyBudgetDollars = 75,
                                            cookingSkill = CookingSkill.BEGINNER,
                                            weekdayMaxMinutes = 25,
                                            weekendMaxMinutes = 50
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun SetupSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PresetButtonRow(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SageSoft.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, OlivePrimary.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = OliveDeep,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = "Apply preset",
                tint = OlivePrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Guided 4-step Onboarding/Customize Wizard matching the design reference's olive top banner,
 * clean white selectable option cards with checkmarks, and bottom step progress bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupWizardScreen(
    initialPreferences: PlanPreferences,
    onDismiss: () -> Unit,
    onGeneratePlan: (PlanPreferences) -> Unit,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }
    var peopleCount by remember { mutableIntStateOf(initialPreferences.peopleCount) }
    var selectedDietary by remember { mutableStateOf(initialPreferences.dietaryTags) }
    var customNotes by remember { mutableStateOf(initialPreferences.customAllergiesOrNotes) }
    var budgetDollars by remember { mutableIntStateOf(initialPreferences.weeklyBudgetDollars) }
    var cookingSkill by remember { mutableStateOf(initialPreferences.cookingSkill) }
    var weekdayMinutes by remember { mutableIntStateOf(initialPreferences.weekdayMaxMinutes) }
    var weekendMinutes by remember { mutableIntStateOf(initialPreferences.weekendMaxMinutes) }

    BackHandler {
        if (step > 0) step -= 1 else onDismiss()
    }

    val stepTitle = when (step) {
        0 -> "How many people are you cooking for?"
        1 -> "Any dietary needs or allergies?"
        2 -> "What is your cooking skill & weekly budget?"
        else -> "How much time do you have to cook?"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        CurvedOliveHeader(
            title = stepTitle,
            subtitle = "Let's tailor your Monday–Sunday plan",
            onBackClick = {
                if (step > 0) step -= 1 else onDismiss()
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (errorMessage != null) {
                    item {
                        AiStatusBanner(
                            isAiGenerated = false,
                            errorMessage = errorMessage,
                            onDismissError = onDismissError
                        )
                    }
                }
                when (step) {
                    0 -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Servings per meal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Scales all grocery quantities", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { if (peopleCount > 1) peopleCount-- },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("wizard_people_minus")
                                        ) {
                                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease people", tint = OlivePrimary)
                                        }
                                        Text(
                                            text = "$peopleCount",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = OliveDeep,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        )
                                        IconButton(
                                            onClick = { if (peopleCount < 8) peopleCount++ },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("wizard_people_plus")
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "Increase people", tint = OlivePrimary)
                                        }
                                    }
                                }
                            }
                        }
                        listOf(
                            1 to "Solo (1 person)",
                            2 to "Couple / Pair (2 people)",
                            4 to "Family (4 people)",
                            6 to "Large Household (6 people)"
                        ).forEach { (count, label) ->
                            item {
                                WizardSelectableCard(
                                    title = label,
                                    selected = peopleCount == count,
                                    onClick = { peopleCount = count },
                                    testTag = "wizard_people_option_$count"
                                )
                            }
                        }
                    }

                    1 -> {
                        item {
                            Text(
                                text = "Select all that apply",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DietaryOption.entries.forEach { option ->
                                    val selected = option in selectedDietary
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                selectedDietary = if (selected) selectedDietary - option else selectedDietary + option
                                            }
                                            .testTag("wizard_diet_${option.name.lowercase()}"),
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) OlivePrimary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.2.dp, if (selected) OlivePrimary else WarmOutline)
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = customNotes,
                                onValueChange = { customNotes = it },
                                label = { Text("Allergies or ingredients to avoid") },
                                placeholder = { Text("e.g., shellfish, mushrooms, sesame") },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_allergies_input")
                            )
                        }
                    }

                    2 -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Weekly Grocery Budget", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("$$budgetDollars", style = MaterialTheme.typography.titleLarge, color = OliveDeep, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = budgetDollars.toFloat(),
                                        onValueChange = { budgetDollars = (it / 5f).roundToInt() * 5 },
                                        valueRange = 50f..350f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = OlivePrimary,
                                            activeTrackColor = OlivePrimary
                                        )
                                    )
                                    Text(
                                        text = "Approx. $${String.format("%.2f", budgetDollars.toDouble() / peopleCount / 7.0)} per person / day",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        CookingSkill.entries.forEach { skill ->
                            item {
                                WizardSelectableCard(
                                    title = skill.label,
                                    subtitle = skill.description,
                                    selected = cookingSkill == skill,
                                    onClick = { cookingSkill = skill },
                                    testTag = "wizard_skill_${skill.name.lowercase()}"
                                )
                            }
                        }
                    }

                    else -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Weekday Cooking Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("$weekdayMinutes min", style = MaterialTheme.typography.titleLarge, color = OliveDeep, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = weekdayMinutes.toFloat(),
                                        onValueChange = { weekdayMinutes = (it / 5f).roundToInt() * 5 },
                                        valueRange = 15f..75f,
                                        colors = SliderDefaults.colors(thumbColor = OlivePrimary, activeTrackColor = OlivePrimary)
                                    )
                                }
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, WarmOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Weekend Cooking Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("$weekendMinutes min", style = MaterialTheme.typography.titleLarge, color = OliveDeep, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = weekendMinutes.toFloat(),
                                        onValueChange = { weekendMinutes = (it / 5f).roundToInt() * 5 },
                                        valueRange = 20f..120f,
                                        colors = SliderDefaults.colors(thumbColor = OlivePrimary, activeTrackColor = OlivePrimary)
                                    )
                                }
                            }
                        }
                        item {
                            Text(
                                text = "Includes 4 daily slots (Breakfast, Lunch, Dinner, Snack), shared zero-waste ingredients, >=2 leftover reuse meals, and balanced dinners.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom CTA & Step Progress Indicator matching the reference onboarding screen
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = {
                    if (step < 3) {
                        step++
                    } else {
                        onGeneratePlan(
                            PlanPreferences(
                                peopleCount = peopleCount,
                                dietaryTags = selectedDietary,
                                customAllergiesOrNotes = customNotes.trim(),
                                weeklyBudgetDollars = budgetDollars,
                                cookingSkill = cookingSkill,
                                weekdayMaxMinutes = weekdayMinutes,
                                weekendMaxMinutes = weekendMinutes
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = OlivePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("wizard_next_button")
            ) {
                Text(
                    text = if (step < 3) "Next" else "Generate Monday–Sunday Plan",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (idx <= step) OlivePrimary else WarmOutline)
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardSelectableCard(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) OlivePrimary else WarmOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = OlivePrimary,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Unselected",
                    tint = WarmOutline,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
