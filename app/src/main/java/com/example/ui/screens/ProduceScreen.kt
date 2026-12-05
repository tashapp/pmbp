package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BeverageEntity
import com.example.data.model.BeverageCategory
import com.example.data.model.LanguageMode
import com.example.data.model.ShiftType
import com.example.data.model.formatLiters
import com.example.data.model.pick
import com.example.ui.components.AddBeverageDialog
import com.example.ui.components.EditQuantityDialog
import com.example.ui.components.EditTargetDialog
import com.example.ui.components.ShiftTargetHeroCard
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.shiftIcon
import com.example.ui.theme.MetricLargeStyle
import com.example.ui.theme.PalmWhatsAppGreen
import com.example.ui.viewmodel.PalmMetricUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProduceScreen(
    state: PalmMetricUiState,
    onSelectDate: (String) -> Unit,
    onUpdateStaffName: (String) -> Unit,
    onSelectShift: (ShiftType) -> Unit,
    onSelectCategory: (BeverageCategory) -> Unit,
    onAdjustQty: (BeverageEntity, Double) -> Unit,
    onSetExactQty: (BeverageEntity, Double) -> Unit,
    onAddBeverage: (String, BeverageCategory) -> Unit,
    onDeleteBeverage: (BeverageEntity) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateTarget: (Double) -> Unit,
    onLoadLastShift: () -> Unit,
    onSaveShift: () -> Unit,
    onSendWhatsApp: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = state.preferences.languageMode
    val haptics = LocalHapticFeedback.current

    var showDatePicker by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }
    var editingBeverage by remember { mutableStateOf<BeverageEntity?>(null) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero_card") {
                ShiftTargetHeroCard(
                    totalLiters = state.totalLiters,
                    targetLiters = state.preferences.targetLiters,
                    targetPercent = state.targetPercent,
                    activeSkuCount = state.activeSkuCount,
                    hasHistory = state.history.isNotEmpty(),
                    languageMode = lang,
                    onEditTarget = { showTargetDialog = true },
                    onLoadLastShift = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLoadLastShift()
                    }
                )
            }

            item(key = "duty_card") {
                DutySetupCard(
                    selectedDate = state.selectedDate,
                    staffName = state.preferences.staffName,
                    selectedShift = state.preferences.shift,
                    languageMode = lang,
                    onOpenDatePicker = { showDatePicker = true },
                    onStaffNameChange = onUpdateStaffName,
                    onSelectShift = onSelectShift
                )
            }

            item(key = "production_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lang.pick("Production Deck", "قائمة الإنتاج"),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = lang.pick(
                                    "Tap +1L / +2L / +5L for rapid batch entry",
                                    "استخدم أزرار الدفعات السريعة +1 / +2 / +5 لتر"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onResetAll()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reset_production_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.action_reset),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }

                            FilledTonalButton(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_beverage_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.action_add_item),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = lang.pick("Add", "إضافة"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BeverageCategory.entries.forEach { category ->
                            val selected = state.selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(category) },
                                label = {
                                    Text(
                                        text = lang.pick(category.labelEn, category.labelAr),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (state.filteredBeverages.isEmpty()) {
                item(key = "empty_category") {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = lang.pick(
                                    "No beverages in this category yet",
                                    "لا توجد مشروبات في هذه الفئة بعد"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { showAddDialog = true }) {
                                Text(lang.pick("+ Add New Beverage", "+ إضافة مشروب جديد"))
                            }
                        }
                    }
                }
            } else {
                items(
                    items = state.filteredBeverages,
                    key = { it.id }
                ) { beverage ->
                    BeverageProductionCard(
                        beverage = beverage,
                        languageMode = lang,
                        onAdjustQty = { delta ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustQty(beverage, delta)
                        },
                        onTapQuantity = { editingBeverage = beverage },
                        onDelete = { onDeleteBeverage(beverage) }
                    )
                }
            }

            item(key = "shift_notes") {
                OutlinedTextField(
                    value = state.preferences.shiftNotes,
                    onValueChange = onUpdateNotes,
                    label = {
                        Text(lang.pick("Shift Note (Optional)", "ملاحظات الوردية (اختياري)"))
                    },
                    placeholder = {
                        Text(
                            lang.pick(
                                "e.g., Extra cold brew batch for rush hour",
                                "مثال: دفعة إضافية لفترة الذروة"
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.EditNote, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shift_notes_input")
                )
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Sticky CRO Conversion Dock
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveShift()
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(0.42f)
                            .minimumInteractiveComponentSize()
                            .testTag("save_shift_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdded,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = lang.pick("Save", "حفظ"),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSendWhatsApp()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PalmWhatsAppGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(0.58f)
                            .minimumInteractiveComponentSize()
                            .testTag("send_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${lang.pick("WhatsApp", "واتساب")} • ${formatLiters(state.totalLiters)}L",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(state.selectedDate) {
            parseIsoToUtcMillis(state.selectedDate) ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onSelectDate(formatUtcMillisToIso(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(lang.pick("Select", "اختيار"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(lang.pick("Cancel", "إلغاء"))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showAddDialog) {
        AddBeverageDialog(
            languageMode = lang,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, category ->
                onAddBeverage(name, category)
                showAddDialog = false
            }
        )
    }

    if (showTargetDialog) {
        EditTargetDialog(
            currentTarget = state.preferences.targetLiters,
            languageMode = lang,
            onDismiss = { showTargetDialog = false },
            onConfirm = { target ->
                onUpdateTarget(target)
                showTargetDialog = false
            }
        )
    }

    editingBeverage?.let { item ->
        EditQuantityDialog(
            beverage = item,
            languageMode = lang,
            onDismiss = { editingBeverage = null },
            onConfirm = { exactQty ->
                onSetExactQty(item, exactQty)
                editingBeverage = null
            }
        )
    }
}

@Composable
private fun DutySetupCard(
    selectedDate: String,
    staffName: String,
    selectedShift: ShiftType,
    languageMode: LanguageMode,
    onOpenDatePicker: () -> Unit,
    onStaffNameChange: (String) -> Unit,
    onSelectShift: (ShiftType) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenDatePicker,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(0.45f)
                        .minimumInteractiveComponentSize()
                        .testTag("date_picker_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = stringResource(R.string.label_date),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = languageMode.pick("Date", "التاريخ"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedDate,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = staffName,
                    onValueChange = onStaffNameChange,
                    label = { Text(languageMode.pick("Staff", "الموظف")) },
                    placeholder = { Text(languageMode.pick("Name", "الاسم")) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(visible = staffName.isNotEmpty()) {
                            IconButton(onClick = { onStaffNameChange("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "Clear staff name",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.55f)
                        .testTag("staff_name_input")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = languageMode.pick("Shift", "الوردية"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShiftType.entries.forEach { shift ->
                        val isSelected = selectedShift == shift
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            label = "shiftChipBg"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            label = "shiftChipFg"
                        )

                        Surface(
                            onClick = { onSelectShift(shift) },
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("shift_chip_${shift.apiValue.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = shiftIcon(shift),
                                    contentDescription = shift.labelEn,
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = languageMode.pick(shift.labelEn, shift.labelAr),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = contentColor,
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
}

@Composable
private fun BeverageProductionCard(
    beverage: BeverageEntity,
    languageMode: LanguageMode,
    onAdjustQty: (Double) -> Unit,
    onTapQuantity: () -> Unit,
    onDelete: () -> Unit
) {
    val category = BeverageCategory.fromName(beverage.category)
    val accent = categoryColor(category)
    val hasQty = beverage.qty > 0.0

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (hasQty) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (hasQty) 1.5.dp else 1.dp,
            color = if (hasQty) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (hasQty) 3.dp else 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("beverage_card_${beverage.stableKey}")
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(126.dp)
                    .background(accent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = beverage.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = languageMode.pick(category.labelEn, category.labelAr),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_beverage_${beverage.stableKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { onAdjustQty(-0.5) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dec_qty_${beverage.stableKey}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Remove,
                                    contentDescription = stringResource(R.string.cd_decrease_qty),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hasQty) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onTapQuantity)
                                .minimumInteractiveComponentSize()
                                .testTag("qty_value_${beverage.stableKey}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = formatLiters(beverage.qty),
                                    style = MetricLargeStyle,
                                    color = if (hasQty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = languageMode.pick("L", "ل"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { onAdjustQty(0.5) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("inc_qty_${beverage.stableKey}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.cd_increase_qty),
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(1.0, 2.0, 5.0).forEach { batch ->
                            Surface(
                                onClick = { onAdjustQty(batch) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("batch_${batch.toInt()}_${beverage.stableKey}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${batch.toInt()}L",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseIsoToUtcMillis(iso: String): Long? {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        sdf.parse(iso)?.time
    } catch (_: Exception) {
        null
    }
}

private fun formatUtcMillisToIso(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(millis))
}
