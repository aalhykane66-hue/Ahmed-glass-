package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.DuplicateStrategy
import com.example.data.local.GroupWithCounts
import com.example.data.local.PhoneModelEntity
import com.example.data.transfer.BackupPreview
import com.example.data.transfer.ImportFormat
import com.example.data.transfer.ImportPreview
import com.example.ui.theme.GlassBgSurface
import com.example.ui.theme.GlassBlueContainer
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassCardHigh
import com.example.ui.theme.GlassCardLow
import com.example.ui.theme.GlassOutline
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.UnassignedRed
import com.example.ui.theme.UnverifiedAmber
import com.example.ui.theme.UnverifiedAmberBg
import com.example.ui.theme.VerifiedGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhoneEditorDialog(
    initialPhone: PhoneModelEntity?,
    initialGroupId: Long? = initialPhone?.groupId,
    existingBrands: List<String>,
    availableGroups: List<GroupWithCounts>,
    onCheckDuplicatePhone: suspend (brand: String, model: String, excludeId: Long?) -> PhoneModelEntity?,
    onCheckDuplicateGroup: suspend (code: String, excludeId: Long?) -> CompatibilityGroupEntity?,
    onCreateInlineGroup: (
        code: String,
        name: String,
        screenSizeInch: String,
        dimensionsMm: String,
        glassShape: String,
        notes: String,
        onCreated: (Long) -> Unit
    ) -> Unit,
    onSave: (
        brand: String,
        modelName: String,
        aliases: String,
        groupId: Long?,
        isVerified: Boolean,
        verificationNote: String
    ) -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit = {}
) {
    var brand by remember(initialPhone) { mutableStateOf(initialPhone?.brand.orEmpty()) }
    var modelName by remember(initialPhone) { mutableStateOf(initialPhone?.modelName.orEmpty()) }
    var aliases by remember(initialPhone) { mutableStateOf(initialPhone?.aliases.orEmpty()) }
    var selectedGroupId by remember(initialPhone, initialGroupId) { mutableStateOf(initialGroupId) }
    var isVerified by remember(initialPhone) { mutableStateOf(initialPhone?.isVerified ?: false) }
    var verificationNote by remember(initialPhone) { mutableStateOf(initialPhone?.verificationNote.orEmpty()) }
    var duplicateMatch by remember { mutableStateOf<PhoneModelEntity?>(null) }
    var showGroupPicker by remember { mutableStateOf(false) }
    var showInlineGroupCreator by remember { mutableStateOf(false) }

    LaunchedEffect(brand, modelName) {
        duplicateMatch = if (brand.isNotBlank() && modelName.isNotBlank()) {
            onCheckDuplicatePhone(brand, modelName, initialPhone?.id)
        } else {
            null
        }
    }

    val selectedGroup = remember(selectedGroupId, availableGroups) {
        availableGroups.firstOrNull { it.group.id == selectedGroupId }?.group
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = GlassBgSurface,
            border = BorderStroke(1.dp, GlassOutline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialPhone == null) "إضافة موديل هاتف جديد" else "تعديل بيانات الهاتف",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GlassTextPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("الشركة المصنعة (مثال: Samsung أو سامسونج)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_phone_brand")
                )

                if (existingBrands.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingBrands.take(8).forEach { b ->
                            FilterChip(
                                selected = brand.equals(b, ignoreCase = true),
                                onClick = { brand = b },
                                label = { Text(b, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("اسم الموديل (مثال: Galaxy A54 5G)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_phone_model")
                )

                if (duplicateMatch != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = UnverifiedAmberBg,
                        border = BorderStroke(1.dp, UnverifiedAmber.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = UnverifiedAmber
                            )
                            Text(
                                text = "تنبيه تكرار: هذا الموديل مسجل مسبقاً (${duplicateMatch?.brand} ${duplicateMatch?.modelName}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = UnverifiedAmber
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = aliases,
                    onValueChange = { aliases = it },
                    label = { Text("أسماء بديلة / كود الموديل (اختياري، مفصولة بفاصلة)") },
                    placeholder = { Text("مثال: A54, SM-A546B, جالاكسي ايه 54") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_phone_aliases")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GlassCardLow,
                    border = BorderStroke(1.dp, GlassOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "مجموعة التوافق (شكل ومقاس الاسكرينة)",
                            style = MaterialTheme.typography.labelLarge,
                            color = GlassBluePrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showGroupPicker = true }
                                .padding(vertical = 6.dp)
                                .testTag("pick_group_button"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedGroup?.let { "${it.code} — ${it.name}" }
                                        ?: "غير مربوط بمجموعة توافق",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GlassTextPrimary
                                )
                                if (selectedGroup != null && selectedGroup.dimensionsMm.isNotBlank()) {
                                    Text(
                                        text = selectedGroup.dimensionsMm,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GlassTextSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = GlassBluePrimary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showInlineGroupCreator = true },
                                modifier = Modifier.testTag("inline_create_group_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("مجموعة جديدة")
                            }
                            if (selectedGroupId != null) {
                                TextButton(onClick = {
                                    selectedGroupId = null
                                    isVerified = false
                                }) {
                                    Text("فك الربط", color = UnassignedRed)
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GlassCardLow,
                    border = BorderStroke(1.dp, GlassOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "توافق مؤكد ومجرب",
                                style = MaterialTheme.typography.titleSmall,
                                color = GlassTextPrimary
                            )
                            Text(
                                text = if (selectedGroupId == null) {
                                    "اربط الهاتف بمجموعة أولاً لتفعيل التأكيد"
                                } else {
                                    "فعّل هذا الخيار فقط بعد التأكد الفعلي من تطابق الاسكرينة"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassTextSecondary
                            )
                        }
                        Switch(
                            checked = selectedGroupId != null && isVerified,
                            onCheckedChange = { if (selectedGroupId != null) isVerified = it },
                            enabled = selectedGroupId != null,
                            modifier = Modifier.testTag("switch_phone_verified")
                        )
                    }
                }

                OutlinedTextField(
                    value = verificationNote,
                    onValueChange = { verificationNote = it },
                    label = { Text("ملاحظة التحقق أو الحواف (اختياري)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_phone_note")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (initialPhone != null) {
                        TextButton(onClick = onDelete) {
                            Text("حذف السجل", color = UnassignedRed)
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                brand,
                                modelName,
                                aliases,
                                selectedGroupId,
                                selectedGroupId != null && isVerified,
                                verificationNote
                            )
                        },
                        enabled = brand.isNotBlank() && modelName.isNotBlank() && duplicateMatch == null,
                        modifier = Modifier.testTag("save_phone_button")
                    ) {
                        Text(if (initialPhone == null) "حفظ الموديل" else "حفظ التعديلات")
                    }
                    }
                }
            }
        }
    }

    if (showGroupPicker) {
        GroupPickerDialog(
            groups = availableGroups,
            selectedGroupId = selectedGroupId,
            onSelect = { groupId ->
                selectedGroupId = groupId
                showGroupPicker = false
            },
            onDismiss = { showGroupPicker = false }
        )
    }

    if (showInlineGroupCreator) {
        GroupEditorDialog(
            initialGroup = null,
            onCheckDuplicateCode = onCheckDuplicateGroup,
            onSave = { code, name, size, dim, shape, notes ->
                onCreateInlineGroup(code, name, size, dim, shape, notes) { newId ->
                    selectedGroupId = newId
                    showInlineGroupCreator = false
                }
            },
            onDismiss = { showInlineGroupCreator = false }
        )
    }
}

@Composable
fun GroupPickerDialog(
    groups: List<GroupWithCounts>,
    selectedGroupId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(groups, filter) {
        if (filter.isBlank()) groups
        else groups.filter {
            it.group.code.contains(filter, ignoreCase = true) ||
                it.group.name.contains(filter, ignoreCase = true) ||
                it.group.dimensionsMm.contains(filter, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
            shape = RoundedCornerShape(22.dp),
            color = GlassBgSurface,
            border = BorderStroke(1.dp, GlassOutline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "اختر مجموعة التوافق",
                    style = MaterialTheme.typography.titleLarge,
                    color = GlassTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                GlassSearchBar(
                    query = filter,
                    onQueryChange = { filter = it },
                    placeholder = "ابحث بكود أو اسم المجموعة...",
                    testTag = "group_picker_search"
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(null) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedGroupId == null) GlassCardHigh else GlassCardLow
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selectedGroupId == null, onClick = { onSelect(null) })
                                Text("بدون مجموعة توافق", color = GlassTextPrimary)
                            }
                        }
                    }
                    items(filtered, key = { it.group.id }) { item ->
                        val g = item.group
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(g.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedGroupId == g.id) GlassCardHigh else GlassCardLow
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedGroupId == g.id,
                                    onClick = { onSelect(g.id) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${g.code} — ${g.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = GlassTextPrimary
                                    )
                                    Text(
                                        text = "${item.totalPhones} موديل مرتبط",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GlassTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
            }
        }
    }
}

@Composable
fun GroupEditorDialog(
    initialGroup: CompatibilityGroupEntity?,
    onCheckDuplicateCode: suspend (code: String, excludeId: Long?) -> CompatibilityGroupEntity?,
    onSave: (
        code: String,
        name: String,
        screenSizeInch: String,
        dimensionsMm: String,
        glassShape: String,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember(initialGroup) { mutableStateOf(initialGroup?.code.orEmpty()) }
    var name by remember(initialGroup) { mutableStateOf(initialGroup?.name.orEmpty()) }
    var screenSize by remember(initialGroup) { mutableStateOf(initialGroup?.screenSizeInch.orEmpty()) }
    var dimensions by remember(initialGroup) { mutableStateOf(initialGroup?.dimensionsMm.orEmpty()) }
    var glassShape by remember(initialGroup) { mutableStateOf(initialGroup?.glassShape.orEmpty()) }
    var notes by remember(initialGroup) { mutableStateOf(initialGroup?.notes.orEmpty()) }
    var duplicateCodeGroup by remember { mutableStateOf<CompatibilityGroupEntity?>(null) }

    LaunchedEffect(code) {
        duplicateCodeGroup = if (code.isNotBlank()) {
            onCheckDuplicateCode(code, initialGroup?.id)
        } else {
            null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = GlassBgSurface,
            border = BorderStroke(1.dp, GlassOutline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialGroup == null) "إنشاء مجموعة توافق جديدة" else "تعديل مجموعة التوافق",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GlassTextPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("كود المجموعة / الاسكرينة (مثال: G-667-P)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_group_code")
                )

                if (duplicateCodeGroup != null) {
                    Text(
                        text = "تنبيه: الكود «${duplicateCodeGroup?.code}» مستخدم لمجموعة أخرى.",
                        style = MaterialTheme.typography.bodySmall,
                        color = UnverifiedAmber
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المجموعة / الوصف") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_group_name")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = screenSize,
                        onValueChange = { screenSize = it },
                        label = { Text("المقاس (بوصة)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dimensions,
                        onValueChange = { dimensions = it },
                        label = { Text("الأبعاد (مم)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = glassShape,
                    onValueChange = { glassShape = it },
                    label = { Text("شكل القصة (مسطح، منحني، ثقب علوي، نوتش)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات فنية إضافية") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(code, name, screenSize, dimensions, glassShape, notes) },
                        enabled = code.isNotBlank() && name.isNotBlank() && duplicateCodeGroup == null,
                        modifier = Modifier.testTag("save_group_button")
                    ) {
                        Text(if (initialGroup == null) "إنشاء المجموعة" else "حفظ التعديلات")
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmText: String = "حذف",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = UnassignedRed)
            ) {
                Text(confirmText, color = GlassBgSurface, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun ImportPreviewDialog(
    preview: ImportPreview,
    onConfirm: (DuplicateStrategy) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "مراجعة قبل حفظ الاستيراد (${if (preview.format == ImportFormat.CSV) "CSV" else "JSON"})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("إجمالي السجلات المقروءة: ${preview.totalRowsRead}")
                Text("• موديلات جديدة صالحة: ${preview.newModels.size}", color = VerifiedGreen)
                if (preview.standaloneGroups.isNotEmpty()) {
                    Text("• مجموعات توافق في الملف: ${preview.standaloneGroups.size}", color = GlassBluePrimary)
                }
                Text(
                    "• موديلات مكررة موجودة بقاعدة البيانات: ${preview.duplicateExistingModels.size}",
                    color = if (preview.duplicateExistingModels.isNotEmpty()) UnverifiedAmber else GlassTextSecondary
                )
                if (preview.duplicateInFileCount > 0) {
                    Text(
                        "• تكرارات داخل نفس الملف (سيتم تخطيها): ${preview.duplicateInFileCount}",
                        color = UnverifiedAmber
                    )
                }
                if (preview.invalidRows.isNotEmpty()) {
                    Text(
                        "• سجلات غير صالحة تم استبعادها: ${preview.invalidRows.size}",
                        color = UnassignedRed
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = GlassCardLow
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            preview.invalidRows.take(20).forEach { err ->
                                Text(
                                    text = "سطر ${err.rowNumber}: ${err.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UnassignedRed
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { onConfirm(DuplicateStrategy.SKIP) },
                    enabled = preview.hasValidRecords,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ الجديد وتخطي المكرر")
                }
                if (preview.duplicateExistingModels.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { onConfirm(DuplicateStrategy.UPDATE) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("حفظ الجديد وتحديث المكرر")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun BackupPreviewDialog(
    preview: BackupPreview,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateStr = remember(preview.createdAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale("ar")).format(Date(preview.createdAt))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأكيد استعادة النسخة الاحتياطية", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VerifiedGreen)
                    Text("تم التحقق من سلامة ملف النسخة الاحتياطية")
                }
                Text("تاريخ النسخة: $dateStr")
                Text("عدد المجموعات: ${preview.groupCount}")
                Text("عدد الموديلات: ${preview.modelCount}")
                Text("السجلات المؤكدة: ${preview.verifiedCount}")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "تنبيه: ستقوم الاستعادة باستبدال قاعدة البيانات الحالية بالكامل بمحتوى هذه النسخة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = UnverifiedAmber
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirmRestore) {
                Text("استعادة الآن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
