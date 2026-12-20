package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GroupWithCounts
import com.example.data.local.PhoneWithGroup
import com.example.ui.theme.DemoPurple
import com.example.ui.theme.DemoPurpleBg
import com.example.ui.theme.GlassBgDeep
import com.example.ui.theme.GlassBlueContainer
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassCardHigh
import com.example.ui.theme.GlassCardLow
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassOutline
import com.example.ui.theme.GlassOutlineSubtle
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.UnassignedRed
import com.example.ui.theme.UnassignedRedBg
import com.example.ui.theme.UnverifiedAmber
import com.example.ui.theme.UnverifiedAmberBg
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenBg

@Composable
fun AhmedGlassBrandHeader(
    totalModels: Int,
    totalGroups: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = GlassCardLow,
        border = BorderStroke(1.dp, GlassOutlineSubtle)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            GlassCardHigh.copy(alpha = 0.7f),
                            GlassBgDeep.copy(alpha = 0.95f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ahmed_glass_logo_1796572557811),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, GlassBluePrimary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    )
                    Column {
                        Text(
                            text = "أحمد جلاس",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = GlassBluePrimary
                        )
                        Text(
                            text = "دليل توافق اسكرينات الهواتف",
                            style = MaterialTheme.typography.bodySmall,
                            color = GlassTextSecondary
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GlassBlueContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, GlassBluePrimary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OfflinePin,
                                contentDescription = null,
                                tint = GlassBluePrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "أوفلاين 100%",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextPrimary
                            )
                        }
                    }
                    Text(
                        text = "$totalModels موديل • $totalGroups مجموعة",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = GlassTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = GlassBluePrimary
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTag}_clear")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = GlassTextSecondary
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GlassBluePrimary,
            unfocusedBorderColor = GlassOutline,
            focusedContainerColor = GlassCardLow,
            unfocusedContainerColor = GlassCardLow,
            cursorColor = GlassBluePrimary,
            focusedTextColor = GlassTextPrimary,
            unfocusedTextColor = GlassTextPrimary
        )
    )
}

@Composable
fun VerificationBadge(
    hasGroup: Boolean,
    isVerified: Boolean,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon, label) = when {
        !hasGroup -> Quadruple(
            UnassignedRedBg,
            UnassignedRed,
            Icons.Default.LinkOff,
            "بدون مجموعة"
        )
        isVerified -> Quadruple(
            VerifiedGreenBg,
            VerifiedGreen,
            Icons.Default.CheckCircle,
            "توافق مؤكد"
        )
        else -> Quadruple(
            UnverifiedAmberBg,
            UnverifiedAmber,
            Icons.Default.WarningAmber,
            "غير مؤكد"
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun DemoBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = DemoPurpleBg,
        border = BorderStroke(1.dp, DemoPurple.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Science,
                contentDescription = "بيانات تجريبية",
                tint = DemoPurple,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "تجريبي للتوضيح",
                style = MaterialTheme.typography.labelSmall,
                color = DemoPurple
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneResultCard(
    item: PhoneWithGroup,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onViewImages: () -> Unit = {},
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val phone = item.phone
    val group = item.group
    val borderColor = when {
        isSelected -> GlassBluePrimary
        group != null && phone.isVerified -> GlassOutline
        group != null -> UnverifiedAmber.copy(alpha = 0.35f)
        else -> GlassOutlineSubtle
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("phone_card_${phone.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) GlassCardHigh else GlassCardLow
        ),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassBlueContainer.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Smartphone,
                            contentDescription = null,
                            tint = GlassBluePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = phone.brand,
                            style = MaterialTheme.typography.labelMedium,
                            color = GlassBluePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = phone.modelName,
                            style = MaterialTheme.typography.titleMedium,
                            color = GlassTextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onEdit != null || onDelete != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_phone_${phone.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.cd_edit),
                                    tint = GlassBluePrimary
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_phone_${phone.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = UnassignedRed
                                )
                            }
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = GlassTextSecondary
                    )
                }
            }

            if (phone.aliases.isNotBlank()) {
                Text(
                    text = "أسماء بديلة: ${phone.aliases}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                if (group != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GlassElectricBlue.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, GlassBluePrimary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = GlassBluePrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "مجموعة: ${group.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlassTextPrimary
                            )
                        }
                    }
                }
                if (phone.isDemo) {
                    DemoBadge()
                }
            }

            TextButton(
                onClick = onViewImages,
                modifier = Modifier.testTag("view_phone_images_${phone.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.ImageSearch,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("عرض صور الهاتف من الإنترنت")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupItemCard(
    item: GroupWithCounts,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val group = item.group
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("group_card_${group.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) GlassCardHigh else GlassCardLow
        ),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) GlassBluePrimary else GlassOutline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GlassBlueContainer,
                        border = BorderStroke(1.dp, GlassBluePrimary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = group.code,
                            style = MaterialTheme.typography.labelLarge,
                            color = GlassBluePrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = GlassTextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val specs = listOfNotNull(
                            group.screenSizeInch.takeIf { it.isNotBlank() }?.let { "$it بوصة" },
                            group.dimensionsMm.takeIf { it.isNotBlank() },
                            group.glassShape.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (specs.isNotBlank()) {
                            Text(
                                text = specs,
                                style = MaterialTheme.typography.bodySmall,
                                color = GlassTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (onEdit != null || onDelete != null) {
                    Row {
                        if (onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_group_${group.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.cd_edit),
                                    tint = GlassBluePrimary
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_group_${group.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = UnassignedRed
                                )
                            }
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = GlassTextSecondary
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GlassBgDeep,
                    border = BorderStroke(1.dp, GlassOutlineSubtle)
                ) {
                    Text(
                        text = "${item.totalPhones} هاتف مرتبط",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassTextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (item.verifiedPhones > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VerifiedGreenBg
                    ) {
                        Text(
                            text = "${item.verifiedPhones} مؤكد",
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (item.unverifiedPhones > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = UnverifiedAmberBg
                    ) {
                        Text(
                            text = "${item.unverifiedPhones} غير مؤكد",
                            style = MaterialTheme.typography.labelSmall,
                            color = UnverifiedAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (group.isDemo) {
                    DemoBadge()
                }
            }
        }
    }
}

@Composable
fun StatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = GlassCardLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = GlassTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = GlassTextSecondary,
                maxLines = 2
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = GlassCardLow,
        border = BorderStroke(1.dp, GlassOutlineSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(GlassBlueContainer.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GlassBluePrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GlassTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = GlassTextSecondary
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(4.dp))
                action()
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
