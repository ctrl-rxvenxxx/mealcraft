package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EggAlt
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.MealIllustrationKind
import com.example.domain.StoreSection
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.BerryRose
import com.example.ui.theme.BerryRoseSoft
import com.example.ui.theme.BotanicalTeal
import com.example.ui.theme.BotanicalTealSoft
import com.example.ui.theme.OliveAccent
import com.example.ui.theme.OliveDeep
import com.example.ui.theme.OlivePrimary
import com.example.ui.theme.SageSoft

@Composable
fun CurvedOliveHeader(
    title: String,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(OliveDeep, OlivePrimary)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (onBackClick != null) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Navigate back",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Column {
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    content = actions
                )
            }
            if (bottomContent != null) {
                Spacer(modifier = Modifier.height(12.dp))
                bottomContent()
            }
        }
    }
}

@Composable
fun AiStatusBanner(
    isAiGenerated: Boolean,
    isGenerating: Boolean = false,
    errorMessage: String? = null,
    onGenerateWithAi: (() -> Unit)? = null,
    onDismissError: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (errorMessage != null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = BerryRoseSoft,
            border = BorderStroke(1.dp, BerryRose.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = "AI Error",
                        tint = BerryRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = BerryRose
                    )
                }
                if (onGenerateWithAi != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BerryRose,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                onDismissError?.invoke()
                                onGenerateWithAi()
                            }
                    ) {
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (onDismissError != null) {
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss error",
                            tint = BerryRose,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        return
    }

    val container = if (isAiGenerated) SageSoft else AmberSoft
    val borderColor = if (isAiGenerated) OlivePrimary.copy(alpha = 0.3f) else AmberWarm.copy(alpha = 0.35f)
    val textColor = if (isAiGenerated) OliveDeep else Color(0xFF5D3A13)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = OlivePrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Gemini AI",
                        tint = if (isAiGenerated) OlivePrimary else AmberWarm,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isGenerating -> "Generating personalized week with Gemini AI..."
                        isAiGenerated -> "Powered by Gemini 3.8 Flash · Live AI meal plan"
                        else -> "Starter menu loaded · Tap to generate with Gemini AI"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    fontWeight = FontWeight.Medium
                )
            }
            if (onGenerateWithAi != null && !isGenerating) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = OlivePrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onGenerateWithAi)
                        .testTag("banner_generate_ai_button")
                ) {
                    Text(
                        text = if (isAiGenerated) "Refresh AI" else "Use Gemini",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun <T> PillSegmentedControl(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) OlivePrimary else MaterialTheme.colorScheme.surface,
                animationSpec = spring(),
                label = "pillContainer"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) Color.White else OliveDeep,
                animationSpec = spring(),
                label = "pillContent"
            )
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(option) }
                    .testTag("${testTagPrefix}_${labelFor(option).lowercase()}"),
                shape = RoundedCornerShape(50),
                color = containerColor,
                border = BorderStroke(1.2.dp, OlivePrimary)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = labelFor(option),
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun MealArtBadge(
    kind: MealIllustrationKind,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val bgTint = when (kind) {
        MealIllustrationKind.OAT_BOWL -> Color(0xFFF6ECDD)
        MealIllustrationKind.OMELET_PLATE -> Color(0xFFFDF2DA)
        MealIllustrationKind.SMOOTHIE_PARFAIT -> Color(0xFFF8E8EC)
        MealIllustrationKind.HARVEST_BOWL -> SageSoft
        MealIllustrationKind.CURRY_BOWL -> AmberSoft
        MealIllustrationKind.SHEET_PAN_ROAST -> Color(0xFFECEFE4)
        MealIllustrationKind.WRAP_TACOS -> Color(0xFFF3ECE2)
        MealIllustrationKind.GREEN_SALAD -> BotanicalTealSoft
        MealIllustrationKind.PASTA_NOODLES -> Color(0xFFFAF0E1)
        MealIllustrationKind.SNACK_BITE -> Color(0xFFEDF3E5)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(bgTint)
            .border(1.dp, Color.Black.copy(alpha = 0.05f), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.42f

            // Ceramic Plate
            drawCircle(
                color = Color.White,
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFFE3DDD3),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )

            when (kind) {
                MealIllustrationKind.OAT_BOWL, MealIllustrationKind.SMOOTHIE_PARFAIT -> {
                    drawCircle(color = Color(0xFFE7D3B5), radius = r * 0.72f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFB43D56), radius = r * 0.16f, center = Offset(cx - r * 0.25f, cy - r * 0.15f))
                    drawCircle(color = Color(0xFF425E9B), radius = r * 0.13f, center = Offset(cx + r * 0.2f, cy - r * 0.22f))
                    drawCircle(color = Color(0xFFC98A3D), radius = r * 0.12f, center = Offset(cx + r * 0.1f, cy + r * 0.22f))
                }
                MealIllustrationKind.OMELET_PLATE -> {
                    // Folded golden omelet
                    val path = Path().apply {
                        moveTo(cx - r * 0.55f, cy + r * 0.15f)
                        quadraticTo(cx, cy - r * 0.55f, cx + r * 0.55f, cy + r * 0.15f)
                        close()
                    }
                    drawPath(path, color = Color(0xFFF0BE4D))
                    // Greens beside
                    drawCircle(color = OliveAccent, radius = r * 0.22f, center = Offset(cx - r * 0.2f, cy + r * 0.25f))
                    drawCircle(color = Color(0xFFD6543A), radius = r * 0.12f, center = Offset(cx + r * 0.28f, cy + r * 0.22f))
                }
                MealIllustrationKind.CURRY_BOWL -> {
                    drawCircle(color = Color(0xFFD9872B), radius = r * 0.68f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFF9F4E8), radius = r * 0.34f, center = Offset(cx - r * 0.2f, cy + r * 0.1f))
                    drawCircle(color = OliveDeep, radius = r * 0.12f, center = Offset(cx + r * 0.15f, cy - r * 0.2f))
                }
                MealIllustrationKind.GREEN_SALAD, MealIllustrationKind.HARVEST_BOWL -> {
                    drawCircle(color = Color(0xFF6B9329), radius = r * 0.66f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFD87A31), radius = r * 0.22f, center = Offset(cx - r * 0.22f, cy - r * 0.15f))
                    drawCircle(color = Color(0xFFE8C882), radius = r * 0.2f, center = Offset(cx + r * 0.22f, cy + r * 0.12f))
                    drawCircle(color = Color(0xFFC9443B), radius = r * 0.12f, center = Offset(cx + r * 0.18f, cy - r * 0.24f))
                }
                MealIllustrationKind.SHEET_PAN_ROAST -> {
                    drawRoundRect(
                        color = Color(0xFF56771E),
                        topLeft = Offset(cx - r * 0.55f, cy - r * 0.45f),
                        size = Size(r * 1.1f, r * 0.9f),
                        cornerRadius = CornerRadius(8.dp.toPx())
                    )
                    drawCircle(color = Color(0xFFE58C45), radius = r * 0.2f, center = Offset(cx - r * 0.2f, cy))
                    drawCircle(color = Color(0xFFF3C668), radius = r * 0.22f, center = Offset(cx + r * 0.2f, cy - r * 0.08f))
                }
                MealIllustrationKind.WRAP_TACOS -> {
                    drawRoundRect(
                        color = Color(0xFFE3C288),
                        topLeft = Offset(cx - r * 0.55f, cy - r * 0.28f),
                        size = Size(r * 1.1f, r * 0.56f),
                        cornerRadius = CornerRadius(14.dp.toPx())
                    )
                    drawCircle(color = OliveAccent, radius = r * 0.18f, center = Offset(cx - r * 0.25f, cy - r * 0.24f))
                    drawCircle(color = Color(0xFFC9443B), radius = r * 0.13f, center = Offset(cx + r * 0.15f, cy - r * 0.24f))
                }
                MealIllustrationKind.PASTA_NOODLES -> {
                    drawCircle(color = Color(0xFFF2D28B), radius = r * 0.62f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFFC74A36), radius = r * 0.28f, center = Offset(cx, cy))
                    drawCircle(color = OlivePrimary, radius = r * 0.12f, center = Offset(cx + r * 0.22f, cy - r * 0.18f))
                }
                MealIllustrationKind.SNACK_BITE -> {
                    drawCircle(color = Color(0xFFC84336), radius = r * 0.34f, center = Offset(cx - r * 0.16f, cy + r * 0.05f))
                    drawCircle(color = Color(0xFFC78E4E), radius = r * 0.24f, center = Offset(cx + r * 0.24f, cy - r * 0.1f))
                    drawLine(
                        color = OliveDeep,
                        start = Offset(cx - r * 0.16f, cy - r * 0.28f),
                        end = Offset(cx - r * 0.05f, cy - r * 0.45f),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

fun storeSectionIcon(section: StoreSection): ImageVector = when (section) {
    StoreSection.PRODUCE -> Icons.Outlined.Eco
    StoreSection.PROTEINS -> Icons.Outlined.EggAlt
    StoreSection.DAIRY_AND_ALT -> Icons.Outlined.LocalDrink
    StoreSection.GRAINS_AND_BAKERY -> Icons.Outlined.BakeryDining
    StoreSection.PANTRY -> Icons.Outlined.Inventory2
    StoreSection.SPICES_AND_OILS -> Icons.Outlined.Spa
    StoreSection.FROZEN -> Icons.Outlined.AcUnit
}

fun storeSectionTint(section: StoreSection): Color = when (section) {
    StoreSection.PRODUCE -> BotanicalTeal
    StoreSection.PROTEINS -> BerryRose
    StoreSection.DAIRY_AND_ALT -> Color(0xFF4F7296)
    StoreSection.GRAINS_AND_BAKERY -> AmberWarm
    StoreSection.PANTRY -> OlivePrimary
    StoreSection.SPICES_AND_OILS -> Color(0xFF7B6532)
    StoreSection.FROZEN -> Color(0xFF3E7B9C)
}
