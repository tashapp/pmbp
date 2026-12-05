package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BeverageEntity
import com.example.data.model.BeverageCategory
import com.example.data.model.LanguageMode
import com.example.data.model.ShiftType
import com.example.data.model.ThemeMode
import com.example.data.model.formatLiters
import com.example.data.model.pick
import com.example.ui.theme.ChartColdCoffee
import com.example.ui.theme.ChartCustom
import com.example.ui.theme.ChartHotCoffee
import com.example.ui.theme.ChartSpanishMilk
import com.example.ui.theme.ChartTeaCooler
import com.example.ui.theme.MetricHeroStyle
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.MetricMediumStyle
import com.example.ui.theme.PalmCrema
import com.example.ui.theme.PalmCremaBright
import com.example.ui.theme.PalmForest
import com.example.ui.theme.PalmForestLight
import com.example.ui.theme.PalmForestMid
import com.example.ui.theme.PalmSuccess

fun categoryColor(category: BeverageCategory): Color = when (category) {
    BeverageCategory.HOT_COFFEE -> ChartHotCoffee
    BeverageCategory.COLD_COFFEE -> ChartColdCoffee
    BeverageCategory.SIGNATURE_MILK -> ChartSpanishMilk
    BeverageCategory.TEA_REFRESHER -> ChartTeaCooler
    BeverageCategory.CUSTOM, BeverageCategory.ALL -> ChartCustom
}

fun categoryIcon(category: BeverageCategory): ImageVector = when (category) {
    BeverageCategory.HOT_COFFEE -> Icons.Outlined.Coffee
    BeverageCategory.COLD_COFFEE -> Icons.Outlined.AcUnit
    BeverageCategory.SIGNATURE_MILK -> Icons.Outlined.LocalCafe
    BeverageCategory.TEA_REFRESHER -> Icons.Outlined.LocalDrink
    BeverageCategory.CUSTOM, BeverageCategory.ALL -> Icons.Outlined.LocalDrink
}

fun shiftIcon(shift: ShiftType): ImageVector = when (shift) {
    ShiftType.MORNING -> Icons.Outlined.WbSunny
    ShiftType.NIGHT -> Icons.Outlined.NightsStay
}

@Composable
fun PalmMetricTopBar(
    languageMode: LanguageMode,
    themeMode: ThemeMode,
    onSelectLanguage: (LanguageMode) -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(50.dp),
            shape = RoundedCornerShape(15.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, PalmCrema.copy(alpha = 0.55f))
        ) {
            Image(
                painter = painterResource(id = R.drawable.palm_metric_logo),
                contentDescription = stringResource(R.string.cd_palm_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier.padding(4.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(PalmSuccess)
                )
            }
            Text(
                text = if (languageMode == LanguageMode.ARABIC) {
                    stringResource(R.string.brand_subtitle_ar)
                } else {
                    stringResource(R.string.brand_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Sleek Dual-Language Segmented Switcher (EN | عربي)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.testTag("language_segmented_toggle")
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageMode.entries.forEach { mode ->
                    val selected = languageMode == mode
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        label = "langBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "langFg"
                    )
                    Surface(
                        onClick = { onSelectLanguage(mode) },
                        shape = RoundedCornerShape(11.dp),
                        color = bg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lang_option_${mode.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mode == LanguageMode.ENGLISH) "EN" else "عربي",
                                style = MaterialTheme.typography.labelMedium,
                                color = fg
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .testTag("theme_toggle_button")
        ) {
            Icon(
                imageVector = if (themeMode == ThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = stringResource(R.string.cd_toggle_theme),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ShiftTargetHeroCard(
    totalLiters: Double,
    targetLiters: Double,
    targetPercent: Int,
    activeSkuCount: Int,
    hasHistory: Boolean,
    languageMode: LanguageMode,
    onEditTarget: () -> Unit,
    onLoadLastShift: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (targetLiters > 0) (totalLiters / targetLiters).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "targetProgress"
    )
    val goalReached = totalLiters >= targetLiters && targetLiters > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(PalmForest, PalmForestMid, PalmForestLight)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        PalmCremaBright.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.12f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .drawBehind {
                // Luxury atmospheric champagne glow & geometric botanical rings
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PalmCremaBright.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.18f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.88f, size.height * 0.18f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.height * 0.65f,
                    center = Offset(size.width * 0.92f, size.height * 0.1f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = PalmCremaBright.copy(alpha = 0.08f),
                    radius = size.height * 0.42f,
                    center = Offset(size.width * 0.92f, size.height * 0.1f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = PalmCrema.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, PalmCremaBright.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = languageMode.pick("LIVE SHIFT OUTPUT", "إنتاج الوردية المباشر"),
                            style = MaterialTheme.typography.labelSmall,
                            color = PalmCremaBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatLiters(totalLiters),
                            style = MetricHeroStyle,
                            color = PalmCremaBright,
                            modifier = Modifier.testTag("hero_total_liters")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = languageMode.pick("LITERS", "لتر"),
                            style = MaterialTheme.typography.labelLarge,
                            color = PalmCremaBright,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }

                // Engaging Radial Goal Ring
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(66.dp)) {
                        val stroke = 6.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke)
                        )
                        drawArc(
                            color = if (goalReached) Color(0xFF7BE8A6) else PalmCremaBright,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${targetPercent.coerceAtMost(999)}%",
                        style = MetricMediumStyle,
                        color = if (goalReached) Color(0xFF9DF5BE) else Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = if (goalReached) Color(0xFF7BE8A6) else PalmCremaBright,
                trackColor = Color.White.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusLabel = when {
                    goalReached -> languageMode.pick("Goal reached!", "تم تحقيق الهدف!")
                    totalLiters > 0 -> languageMode.pick(
                        "$activeSkuCount active items",
                        "$activeSkuCount أصناف نشطة"
                    )
                    else -> languageMode.pick("Ready to log production", "جاهز لتسجيل الإنتاج")
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (goalReached) Color(0xFF9DF5BE) else Color(0xFFD6E8DD),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasHistory) {
                        Surface(
                            onClick = onLoadLastShift,
                            shape = RoundedCornerShape(10.dp),
                            color = PalmCrema.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, PalmCremaBright.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("repeat_last_shift_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Replay,
                                    contentDescription = null,
                                    tint = PalmCremaBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = languageMode.pick("Repeat Last", "تكرار السابق"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PalmCremaBright
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onEditTarget,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier.testTag("edit_target_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Edit shift target",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${formatLiters(targetLiters)} L",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductionMixChart(
    beverages: List<BeverageEntity>,
    totalLiters: Double,
    languageMode: LanguageMode,
    modifier: Modifier = Modifier
) {
    val active = beverages.filter { it.qty > 0.0 }
    val chartColors = listOf(
        ChartHotCoffee,
        ChartColdCoffee,
        ChartSpanishMilk,
        ChartTeaCooler,
        ChartCustom,
        PalmSuccess,
        PalmCrema
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (active.isEmpty() || totalLiters <= 0.0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = languageMode.pick(
                        "Log beverage liters on Produce tab to see live mix chart",
                        "سجّل كميات المشروبات في تبويب الإنتاج لعرض الرسم البياني"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(136.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                Canvas(modifier = Modifier.size(124.dp)) {
                    val strokeWidth = 22.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    var startAngle = -90f
                    active.forEachIndexed { index, item ->
                        val sweep = ((item.qty / totalLiters) * 360.0).toFloat()
                        val color = chartColors[index % chartColors.size]
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatLiters(totalLiters),
                        style = MetricLargeStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = languageMode.pick("LITERS", "لتر"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                active.forEachIndexed { index, item ->
                    val pct = ((item.qty / totalLiters) * 100).toInt()
                    val color = chartColors[index % chartColors.size]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${formatLiters(item.qty)}L ($pct%)",
                            style = MetricMediumStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddBeverageDialog(
    languageMode: LanguageMode,
    onDismiss: () -> Unit,
    onConfirm: (String, BeverageCategory) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(BeverageCategory.CUSTOM) }
    val categories = remember {
        BeverageCategory.entries.filter { it != BeverageCategory.ALL }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = languageMode.pick("Add Beverage Item", "إضافة مشروب جديد"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(languageMode.pick("Beverage Name", "اسم المشروب")) },
                    placeholder = { Text(languageMode.pick("e.g., Fresh Lemonade", "مثال: عصير ليمون طازج")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (name.isNotBlank()) onConfirm(name, selectedCategory)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_beverage_name_input")
                )

                Text(
                    text = languageMode.pick("Category", "الفئة"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = {
                                Text(
                                    text = languageMode.pick(category.labelEn, category.labelAr),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, selectedCategory) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_beverage_button")
            ) {
                Text(languageMode.pick("Add", "إضافة"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_add_beverage_button")
            ) {
                Text(languageMode.pick("Cancel", "إلغاء"))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditQuantityDialog(
    beverage: BeverageEntity,
    languageMode: LanguageMode,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var input by remember { mutableStateOf(formatLiters(beverage.qty)) }
    val quickValues = listOf(0.0, 2.5, 5.0, 10.0, 15.0, 20.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = beverage.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(languageMode.pick("Quantity (Liters)", "الكمية (لتر)")) },
                    suffix = { Text(languageMode.pick("L", "لتر")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onConfirm(input.toDoubleOrNull() ?: beverage.qty)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_qty_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickValues.forEach { preset ->
                        OutlinedButton(
                            onClick = { input = formatLiters(preset) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text("${formatLiters(preset)} L", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(input.toDoubleOrNull() ?: beverage.qty) },
                modifier = Modifier.testTag("confirm_edit_qty_button")
            ) {
                Text(languageMode.pick("Apply", "تطبيق"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(languageMode.pick("Cancel", "إلغاء"))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTargetDialog(
    currentTarget: Double,
    languageMode: LanguageMode,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var input by remember { mutableStateOf(formatLiters(currentTarget)) }
    val presets = listOf(15.0, 25.0, 40.0, 60.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = languageMode.pick("Shift Production Goal", "هدف إنتاج الوردية"),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(languageMode.pick("Target Liters", "الهدف باللتر")) },
                    suffix = { Text(languageMode.pick("L", "لتر")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_target_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        OutlinedButton(
                            onClick = { input = formatLiters(preset) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors()
                        ) {
                            Text("${formatLiters(preset)} L", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = input.toDoubleOrNull() ?: currentTarget
                    onConfirm(parsed.coerceAtLeast(1.0))
                },
                modifier = Modifier.testTag("confirm_edit_target_button")
            ) {
                Text(languageMode.pick("Save Target", "حفظ الهدف"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(languageMode.pick("Cancel", "إلغاء"))
            }
        }
    )
}
