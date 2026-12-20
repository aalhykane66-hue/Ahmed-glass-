package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.GlassCardHigh
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary

private data class DeviceImage(
    val pairUrl: String,
    val source: String
)

/**
 * Verified image pairs currently added to the first import batch.
 * Each source image shows the phone's front and rear in one product photo.
 * Additional models are added only after their exact model identity is checked.
 */
private val verifiedDeviceImages = mapOf(
    "HONOR X70" to DeviceImage(
        pairUrl = "https://hshop.honorfile.com/pimages/product/6936520873876/800_800_7DF6CE94AD0AE76BDD5931BD7CB1C56324C00282502C8532mp.png",
        source = "متجر HONOR الرسمي"
    ),
    "HONOR X9C" to DeviceImage(
        pairUrl = "https://www.honor.com/content/dam/honor/me-ar/product-list/smartphone/honor-x9c/honor-x9c-cyan.png",
        source = "موقع HONOR الرسمي"
    ),
    "HONOR GT PRO" to DeviceImage(
        pairUrl = "https://cdn.mobilecity.vn/mobilecity-vn/images/2025/04/honor-gt-pro-den.jpg",
        source = "كتالوج صور متجر MobileCity"
    )
)

@Composable
fun PhoneImageGallery(
    brand: String,
    modelName: String,
    modifier: Modifier = Modifier
) {
    val image = remember(brand, modelName) {
        val fullName = "$brand $modelName"
            .uppercase()
            .replace(Regex("\\s+"), " ")
            .trim()
        verifiedDeviceImages[fullName]
            ?: verifiedDeviceImages[modelName.uppercase().trim()]
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GlassCardHigh)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "صور الجهاز: الواجهة والظهر",
                style = MaterialTheme.typography.titleMedium,
                color = GlassTextPrimary,
                fontWeight = FontWeight.Bold
            )

            if (image != null) {
                AsyncImage(
                    model = image.pairUrl,
                    contentDescription = "الصورة الأمامية والخلفية لهاتف $brand $modelName",
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    contentScale = ContentScale.Fit
                )
                Text(
                    text = "المصدر: ${image.source}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlassTextSecondary
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().height(112.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = GlassTextSecondary
                        )
                        Text(
                            text = "صور هذا الموديل قيد التجهيز",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GlassTextSecondary
                        )
                    }
                }
            }
        }
    }
}
