package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PhoneModelEntity
import com.example.data.local.PhoneWithGroup
import com.example.ui.components.DemoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.GlassBgDeep
import com.example.ui.theme.GlassBlueContainer
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassCardHigh
import com.example.ui.theme.GlassCardLow
import com.example.ui.theme.GlassOutline
import com.example.ui.theme.GlassOutlineSubtle
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.UnverifiedAmber
import com.example.ui.theme.UnverifiedAmberBg
import com.example.ui.theme.VerifiedGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompatibilityDetailPane(
    detail: PhoneWithGroup?,
    compatiblePhones: List<PhoneModelEntity>,
    appearances: List<PhoneWithGroup> = emptyList(),
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditPhone: (PhoneModelEntity) -> Unit,
    onToggleVerification: (Long) -> Unit,
    onSelectCompatiblePhone: (Long) -> Unit,
    onOpenGroup: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (detail == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                icon = Icons.Default.Smartphone,
                title = "اختر هاتفاً لعرض التوافق",
                subtitle = "اضغط على أي موديل من نتائج البحث لعرض مقاس الاسكرينة وجميع الهواتف المتوافقة معه فوراً."
            )
        }
        return
    }

    val phone = detail.phone
    val group = detail.group
    val verifiedSiblings = compatiblePhones.count { it.isVerified }
    val unverifiedSiblings = compatiblePhones.size - verifiedSiblings

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            if (showBackButton) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = GlassTextPrimary
                            )
                        }
                        Text(
                            text = "نتيجة توافق الاسكرينة",
                            style = MaterialTheme.typography.titleLarge,
                            color = GlassTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { onEditPhone(phone) },
                        modifier = Modifier.testTag("detail_edit_phone")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تعديل")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = GlassCardHigh),
                border = BorderStroke(1.dp, GlassBluePrimary.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = phone.brand,
                                style = MaterialTheme.typography.labelLarge,
                                color = GlassBluePrimary
                            )
                            Text(
                                text = phone.modelName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = GlassTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!showBackButton) {
                            IconButton(
                                onClick = { onEditPhone(phone) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.cd_edit),
                                    tint = GlassBluePrimary
                                )
                            }
                        }
                    }

                    if (phone.aliases.isNotBlank()) {
                        Text(
                            text = "الأسماء البديلة: ${phone.aliases}",
                            style = MaterialTheme.typography.bodySmall,
                            color = GlassTextSecondary
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VerificationBadge(
                            hasGroup = group != null,
                            isVerified = phone.isVerified
                        )
                        if (phone.isDemo) {
                            DemoBadge()
                        }
                    }

                    if (phone.verificationNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GlassBgDeep.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "ملاحظة: ${phone.verificationNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassTextSecondary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (group != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleVerification(phone.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("toggle_verify_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (phone.isVerified) "إلغاء التأكيد" else "تأكيد التوافق")
                            }
                            Button(
                                onClick = { onOpenGroup(group.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_group_from_detail")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("صفحة المجموعة")
                            }
                        }
                    } else {
                        Button(
                            onClick = { onEditPhone(phone) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assign_group_button")
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ربط الهاتف بمجموعة توافق")
                        }
                    }
                }
            }
        }

        if (appearances.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "اختر الكارتونة لعرض توافقاتها",
                        style = MaterialTheme.typography.titleSmall,
                        color = GlassTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        appearances.forEach { appearance ->
                            val carton = appearance.group?.cartonNumber ?: 0
                            val label = if (carton > 0) "الكارتونة $carton" else "موقع غير محدد"
                            if (appearance.phone.id == phone.id) {
                                Button(onClick = { onSelectCompatiblePhone(appearance.phone.id) }) {
                                    Text(label)
                                }
                            } else {
                                OutlinedButton(onClick = { onSelectCompatiblePhone(appearance.phone.id) }) {
                                    Text(label)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (group == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = UnverifiedAmberBg,
                    border = BorderStroke(1.dp, UnverifiedAmber.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = UnverifiedAmber
                        )
                        Column {
                            Text(
                                text = "لا توجد مجموعة توافق مسجلة لهذا الهاتف",
                                style = MaterialTheme.typography.titleSmall,
                                color = UnverifiedAmber,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "لم يتم تخمين أي توافق تلقائي حفاظاً على دقة العمل. يمكنك ربطه بمجموعة موجودة أو إنشاء مجموعة جديدة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassTextPrimary
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassCardLow,
                    border = BorderStroke(1.dp, GlassOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GlassBlueContainer
                            ) {
                                Text(
                                    text = group.code,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GlassBluePrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = GlassTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val specs = listOfNotNull(
                            group.screenSizeInch.takeIf { it.isNotBlank() }?.let { "حجم الشاشة: $it بوصة" },
                            group.dimensionsMm.takeIf { it.isNotBlank() }?.let { "الأبعاد: $it" },
                            group.glassShape.takeIf { it.isNotBlank() }?.let { "الشكل: $it" }
                        )
                        specs.forEach { spec ->
                            Text(
                                text = "• $spec",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GlassTextSecondary
                            )
                        }
                        if (group.notes.isNotBlank()) {
                            Text(
                                text = group.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = UnverifiedAmber
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الهواتف المتوافقة في هذه المجموعة (${compatiblePhones.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = GlassTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "$verifiedSiblings مؤكد • $unverifiedSiblings غير مؤكد",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary
                )
            }

            items(compatiblePhones, key = { it.id }) { sibling ->
                val isCurrent = sibling.id == phone.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectCompatiblePhone(sibling.id) }
                        .testTag("compatible_phone_${sibling.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) GlassCardHigh else GlassCardLow,
                    border = BorderStroke(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) GlassBluePrimary else GlassOutlineSubtle
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${sibling.brand} — ${sibling.modelName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = GlassTextPrimary,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                            )
                            if (sibling.aliases.isNotBlank()) {
                                Text(
                                    text = sibling.aliases,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GlassTextSecondary
                                )
                            }
                            if (isCurrent) {
                                Text(
                                    text = "الهاتف المحدد حالياً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GlassBluePrimary
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            VerificationBadge(hasGroup = true, isVerified = sibling.isVerified)
                            if (sibling.isDemo) {
                                DemoBadge()
                            }
                        }
                    }
                }
            }
        }
    }
}
