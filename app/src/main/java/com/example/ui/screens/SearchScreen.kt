package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DatabaseStats
import com.example.data.local.PhoneModelEntity
import com.example.data.local.PhoneWithGroup
import com.example.data.local.VerificationFilter
import com.example.ui.components.AhmedGlassBrandHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.PhoneResultCard
import com.example.ui.theme.DemoPurple
import com.example.ui.theme.DemoPurpleBg
import com.example.ui.theme.GlassBlueContainer
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassCardLow
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary

@Composable
fun SearchScreen(
    query: String,
    filter: VerificationFilter,
    stats: DatabaseStats,
    results: List<PhoneWithGroup>,
    selectedPhoneDetail: PhoneWithGroup?,
    compatibleSiblings: List<PhoneModelEntity>,
    onQueryChange: (String) -> Unit,
    onFilterChange: (VerificationFilter) -> Unit,
    onPhoneClick: (Long, Boolean) -> Unit,
    onQuickAddPhone: () -> Unit,
    onEditPhone: (PhoneModelEntity) -> Unit,
    onToggleVerification: (Long) -> Unit,
    onOpenGroup: (Long) -> Unit,
    onGoToDataTab: () -> Unit,
    modifier: Modifier = Modifier,
    isAdmin: Boolean = true
) {
    // Search presents one card per model identity; underlying membership rows remain intact.
    val uniqueResults = results.distinctBy { it.phone.identityKey }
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

                AhmedGlassBrandHeader(
                    totalModels = stats.totalModels,
                    totalGroups = stats.totalGroups
                )

                GlassSearchBar(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = "ابحث بالماركة أو اسم الموديل أو الاسم البديل (مثال: A54، ايفون)...",
                    testTag = "main_search_input"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filter == VerificationFilter.ALL,
                        onClick = { onFilterChange(VerificationFilter.ALL) },
                        label = { Text("الكل (${stats.totalModels})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GlassBlueContainer,
                            selectedLabelColor = GlassBluePrimary
                        ),
                        modifier = Modifier.testTag("filter_all")
                    )
                    FilterChip(
                        selected = filter == VerificationFilter.VERIFIED_ONLY,
                        onClick = { onFilterChange(VerificationFilter.VERIFIED_ONLY) },
                        label = { Text("مؤكد (${stats.verifiedModels})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GlassBlueContainer,
                            selectedLabelColor = GlassBluePrimary
                        ),
                        modifier = Modifier.testTag("filter_verified")
                    )
                    FilterChip(
                        selected = filter == VerificationFilter.UNVERIFIED_ONLY,
                        onClick = { onFilterChange(VerificationFilter.UNVERIFIED_ONLY) },
                        label = { Text("غير مؤكد (${stats.unverifiedModels})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GlassBlueContainer,
                            selectedLabelColor = GlassBluePrimary
                        ),
                        modifier = Modifier.testTag("filter_unverified")
                    )
                    FilterChip(
                        selected = filter == VerificationFilter.UNASSIGNED_ONLY,
                        onClick = { onFilterChange(VerificationFilter.UNASSIGNED_ONLY) },
                        label = { Text("بدون مجموعة (${stats.unassignedModels})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GlassBlueContainer,
                            selectedLabelColor = GlassBluePrimary
                        ),
                        modifier = Modifier.testTag("filter_unassigned")
                    )
                }

                if (stats.demoModels > 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DemoPurpleBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, DemoPurple.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    tint = DemoPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "تحتوي القاعدة على ${stats.demoModels} أمثلة تجريبية للتوضيح فقط.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GlassTextPrimary
                                )
                            }
                            if (isAdmin) {
                                TextButton(onClick = onGoToDataTab) {
                                    Text("إدارة", color = DemoPurple)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (query.isBlank()) "نتائج قاعدة البيانات (${uniqueResults.size})"
                        else "النتائج المطابقة (${uniqueResults.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = GlassTextSecondary
                    )
                    if (isAdmin) {
                        TextButton(
                            onClick = onQuickAddPhone,
                            modifier = Modifier.testTag("search_quick_add_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة موديل")
                        }
                    }
                }

                if (results.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.SearchOff,
                        title = "لا توجد موديلات مطابقة",
                        subtitle = if (query.isNotBlank()) {
                            "لم نعثر على نتائج لـ «$query». تأكد من الاسم أو أضف الموديل الجديد مباشرة."
                        } else {
                            "قاعدة البيانات فارغة حالياً. أضف موديلات المحل يدوياً أو استورد ملف CSV / JSON."
                        },
                        action = {
                            if (isAdmin) {
                                Button(onClick = onQuickAddPhone) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("إضافة هذا الموديل الآن")
                                }
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uniqueResults, key = { it.phone.identityKey }) { item ->
                            val cartonNumbers = results
                                .asSequence()
                                .filter { it.phone.identityKey == item.phone.identityKey }
                                .mapNotNull { it.group?.cartonNumber?.takeIf { number -> number > 0 } }
                                .distinct()
                                .sorted()
                                .toList()
                            PhoneResultCard(
                                item = item,
                                isSelected = isTwoPane && selectedPhoneDetail?.phone?.identityKey == item.phone.identityKey,
                                cartonNumbers = cartonNumbers,
                                onClick = { onPhoneClick(item.phone.id, isTwoPane) }
                            )
                        }
                    }
                }
            }
        }

        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                listColumn(Modifier.weight(0.48f))
                Surface(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .padding(top = 8.dp, end = 16.dp, bottom = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = GlassCardLow.copy(alpha = 0.6f)
                ) {
                    CompatibilityDetailPane(
                        detail = selectedPhoneDetail,
                        compatiblePhones = compatibleSiblings,
                        appearances = results.filter { it.phone.identityKey == selectedPhoneDetail?.phone?.identityKey },
                        showBackButton = false,
                        onBack = {},
                        onEditPhone = onEditPhone,
                        onToggleVerification = onToggleVerification,
                        onSelectCompatiblePhone = { id -> onPhoneClick(id, true) },
                        onOpenGroup = onOpenGroup
                    )
                }
            }
        } else {
            listColumn(Modifier.fillMaxSize())
        }
    }
}
