package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.local.GroupWithCounts
import com.example.data.local.PhoneModelEntity
import com.example.data.local.PhoneWithGroup
import com.example.data.local.VerificationFilter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GroupItemCard
import com.example.ui.components.PhoneResultCard
import com.example.ui.theme.GlassBgSurface
import com.example.ui.theme.GlassBlueContainer
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.UnassignedRed

@Composable
fun ManagementScreen(
    manageQuery: String,
    brandFilter: String?,
    verificationFilter: VerificationFilter,
    brands: List<String>,
    phones: List<PhoneWithGroup>,
    groupQuery: String,
    groups: List<GroupWithCounts>,
    onManageQueryChange: (String) -> Unit,
    onBrandFilterChange: (String?) -> Unit,
    onVerificationFilterChange: (VerificationFilter) -> Unit,
    onGroupQueryChange: (String) -> Unit,
    onAddPhone: () -> Unit,
    onEditPhone: (PhoneModelEntity) -> Unit,
    onDeletePhone: (PhoneModelEntity) -> Unit,
    onOpenPhoneDetail: (Long) -> Unit,
    onAddGroup: () -> Unit,
    onEditGroup: (CompatibilityGroupEntity) -> Unit,
    onDeleteGroup: (CompatibilityGroupEntity) -> Unit,
    onOpenGroupDetail: (Long) -> Unit,
    onDeleteAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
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
                    text = "لوحة إدارة الهواتف والمجموعات",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GlassTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "إضافة، تعديل، ربط الموديلات، وتنظيم مجموعات التوافق",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
            Button(
                onClick = { if (selectedTab == 0) onAddPhone() else onAddGroup() },
                modifier = Modifier.testTag("manage_primary_add_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (selectedTab == 0) "موديل جديد" else "مجموعة جديدة")
            }
            TextButton(onClick = onDeleteAllData) {
                Text("حذف كل البيانات", color = UnassignedRed)
            }
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = GlassBgSurface,
            contentColor = GlassBluePrimary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("موديلات الهواتف") },
                modifier = Modifier.testTag("manage_tab_models")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("مجموعات التوافق") },
                modifier = Modifier.testTag("manage_tab_groups")
            )
        }

        if (selectedTab == 0) {
            GlassSearchBar(
                query = manageQuery,
                onQueryChange = onManageQueryChange,
                placeholder = "فلترة الموديلات بالاسم أو الماركة أو الاسم البديل...",
                testTag = "manage_phone_search"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = brandFilter == null,
                    onClick = { onBrandFilterChange(null) },
                    label = { Text("كل الشركات") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GlassBlueContainer,
                        selectedLabelColor = GlassBluePrimary
                    )
                )
                brands.forEach { brand ->
                    FilterChip(
                        selected = brandFilter == brand,
                        onClick = { onBrandFilterChange(if (brandFilter == brand) null else brand) },
                        label = { Text(brand) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GlassBlueContainer,
                            selectedLabelColor = GlassBluePrimary
                        )
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    VerificationFilter.ALL to "كل الحالات",
                    VerificationFilter.VERIFIED_ONLY to "مؤكد",
                    VerificationFilter.UNVERIFIED_ONLY to "غير مؤكد",
                    VerificationFilter.UNASSIGNED_ONLY to "بدون مجموعة"
                ).forEach { (filterValue, label) ->
                    FilterChip(
                        selected = verificationFilter == filterValue,
                        onClick = { onVerificationFilterChange(filterValue) },
                        label = { Text(label) }
                    )
                }
            }

            if (phones.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Smartphone,
                    title = "لا توجد موديلات مطابقة",
                    subtitle = "أضف موديل هاتف جديد أو غيّر فلاتر البحث.",
                    action = {
                        Button(onClick = onAddPhone) {
                            Text("إضافة موديل جديد")
                        }
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(phones, key = { it.phone.id }) { item ->
                        PhoneResultCard(
                            item = item,
                            onClick = { onOpenPhoneDetail(item.phone.id) },
                            onEdit = { onEditPhone(item.phone) },
                            onDelete = { onDeletePhone(item.phone) }
                        )
                    }
                }
            }
        } else {
            GlassSearchBar(
                query = groupQuery,
                onQueryChange = onGroupQueryChange,
                placeholder = "فلترة مجموعات التوافق...",
                testTag = "manage_group_search"
            )

            if (groups.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Layers,
                    title = "لا توجد مجموعات توافق",
                    subtitle = "أنشئ أول مجموعة توافق لربط الموديلات المتطابقة بها.",
                    action = {
                        Button(onClick = onAddGroup) {
                            Text("إنشاء مجموعة")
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
                            onClick = { onOpenGroupDetail(item.group.id) },
                            onEdit = { onEditGroup(item.group) },
                            onDelete = { onDeleteGroup(item.group) }
                        )
                    }
                }
            }
        }
    }
}
