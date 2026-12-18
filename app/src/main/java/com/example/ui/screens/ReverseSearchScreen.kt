package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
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
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.GroupWithCounts
import com.example.data.local.PhoneModelEntity
import com.example.ui.components.DemoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GroupItemCard
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.GlassBlueContainer
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassCardHigh
import com.example.ui.theme.GlassCardLow
import com.example.ui.theme.GlassOutline
import com.example.ui.theme.GlassOutlineSubtle
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary

@Composable
fun ReverseSearchScreen(
    query: String,
    groups: List<GroupWithCounts>,
    selectedGroup: CompatibilityGroupEntity?,
    groupPhones: List<PhoneModelEntity>,
    onQueryChange: (String) -> Unit,
    onSelectGroup: (Long, Boolean) -> Unit,
    onCreateGroup: () -> Unit,
    onEditGroup: (CompatibilityGroupEntity) -> Unit,
    onAddPhoneToGroup: (Long) -> Unit,
    onSelectPhone: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 780.dp

        val listColumn: @Composable (Modifier) -> Unit = { colModifier ->
            Column(
                modifier = colModifier
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.padding(top = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "البحث العكسي عن المجموعات",
                            style = MaterialTheme.typography.headlineSmall,
                            color = GlassTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ابحث برقم أو اسم الاسكرينة لعرض كل الهواتف المتوافقة معها",
                            style = MaterialTheme.typography.bodySmall,
                            color = GlassTextSecondary
                        )
                    }
                    Button(
                        onClick = onCreateGroup,
                        modifier = Modifier.testTag("reverse_add_group_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مجموعة")
                    }
                }

                GlassSearchBar(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = "ابحث بكود المجموعة، الاسم، المقاس، أو الشكل...",
                    testTag = "reverse_group_search_input"
                )

                if (groups.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Layers,
                        title = "لا توجد مجموعات مطابقة",
                        subtitle = "أنشئ مجموعة توافق جديدة تمثل مقاس وشكل اسكرينة واحدة ثم اربط بها الهواتف.",
                        action = {
                            Button(onClick = onCreateGroup) {
                                Text("إنشاء مجموعة جديدة")
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(groups, key = { it.group.id }) { item ->
                            GroupItemCard(
                                item = item,
                                isSelected = isTwoPane && selectedGroup?.id == item.group.id,
                                onClick = { onSelectGroup(item.group.id, isTwoPane) }
                            )
                        }
                    }
                }
            }
        }

        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                listColumn(Modifier.weight(0.46f))
                Surface(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .padding(top = 12.dp, end = 16.dp, bottom = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = GlassCardLow.copy(alpha = 0.6f)
                ) {
                    GroupPhonesDetailPane(
                        group = selectedGroup,
                        phones = groupPhones,
                        showBackButton = false,
                        onBack = {},
                        onEditGroup = onEditGroup,
                        onAddPhoneToGroup = onAddPhoneToGroup,
                        onSelectPhone = onSelectPhone
                    )
                }
            }
        } else {
            listColumn(Modifier.fillMaxSize())
        }
    }
}

@Composable
fun GroupPhonesDetailPane(
    group: CompatibilityGroupEntity?,
    phones: List<PhoneModelEntity>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onEditGroup: (CompatibilityGroupEntity) -> Unit,
    onAddPhoneToGroup: (Long) -> Unit,
    onSelectPhone: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (group == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                icon = Icons.Default.Layers,
                title = "اختر مجموعة توافق",
                subtitle = "اضغط على أي مجموعة لعرض جميع الهواتف الذكية المرتبطة بنفس مقاس وشكل الاسكرينة."
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showBackButton) {
            item {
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
                                .testTag("group_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = GlassTextPrimary
                            )
                        }
                        Text(
                            text = "هواتف المجموعة",
                            style = MaterialTheme.typography.titleLarge,
                            color = GlassTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(onClick = { onEditGroup(group) }) {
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
                border = BorderStroke(1.dp, GlassBluePrimary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GlassBlueContainer
                        ) {
                            Text(
                                text = if (group.cartonNumber > 0) "الكارتونة رقم ${group.cartonNumber}" else "مجموعة توافق",
                                style = MaterialTheme.typography.labelLarge,
                                color = GlassBluePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (group.isDemo) DemoBadge()
                            if (!showBackButton) {
                                IconButton(
                                    onClick = { onEditGroup(group) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit), tint = GlassBluePrimary)
                                }
                            }
                        }
                    }

                    Text(
                        text = "مجموعة توافق",
                        style = MaterialTheme.typography.titleLarge,
                        color = GlassTextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    val details = listOfNotNull(
                        group.screenSizeInch.takeIf { it.isNotBlank() }?.let { "حجم الشاشة: $it بوصة" },
                        group.dimensionsMm.takeIf { it.isNotBlank() }?.let { "الأبعاد: $it" },
                        group.glassShape.takeIf { it.isNotBlank() }?.let { "الشكل: $it" }
                    )
                    details.forEach { line ->
                        Text(text = "• $line", style = MaterialTheme.typography.bodyMedium, color = GlassTextSecondary)
                    }
                    if (group.notes.isNotBlank()) {
                        Text(text = group.notes, style = MaterialTheme.typography.bodySmall, color = GlassTextSecondary)
                    }

                    Button(
                        onClick = { onAddPhoneToGroup(group.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("add_phone_to_group_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ربط / إضافة هاتف لهذه المجموعة")
                    }
                }
            }
        }

        item {
            Text(
                text = "الموديلات المرتبطة (${phones.size})",
                style = MaterialTheme.typography.titleMedium,
                color = GlassTextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        if (phones.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Smartphone,
                    title = "لا توجد هواتف مرتبطة بعد",
                    subtitle = "اضغط على زر الإضافة أعلاه لربط أول هاتف بهذه المجموعة."
                )
            }
        } else {
            items(phones, key = { it.id }) { phone ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectPhone(phone.id) }
                        .testTag("group_member_phone_${phone.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = GlassCardLow,
                    border = BorderStroke(1.dp, GlassOutlineSubtle)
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
                                text = phone.brand,
                                style = MaterialTheme.typography.labelMedium,
                                color = GlassBluePrimary
                            )
                            Text(
                                text = phone.modelName,
                                style = MaterialTheme.typography.titleSmall,
                                color = GlassTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (phone.aliases.isNotBlank()) {
                                Text(
                                    text = phone.aliases,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GlassTextSecondary
                                )
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            VerificationBadge(hasGroup = true, isVerified = phone.isVerified)
                            if (phone.isDemo) DemoBadge()
                        }
                    }
                }
            }
        }
    }
}
