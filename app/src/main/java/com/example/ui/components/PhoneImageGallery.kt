package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ui.theme.GlassCardHigh
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import org.json.JSONObject

private data class DeviceImage(
    val pairUrl: String,
    val source: String,
    val needsReview: Boolean
)

private fun loadDeviceImages(context: Context): Map<String, DeviceImage> {
    val json = context.assets.open("device_images.json")
        .bufferedReader(Charsets.UTF_8)
        .use { it.readText() }
    val models = JSONObject(json).getJSONArray("models")
    val images = mutableMapOf<String, DeviceImage>()

    for (index in 0 until models.length()) {
        val item = models.getJSONObject(index)
        val status = item.optString("status")
        if (status != "verified" && status != "needs_review") continue

        val model = item.optString("model")
            .uppercase()
            .replace(Regex("\\s+"), " ")
            .trim()
        val url = item.optString("image_url")
            .takeIf { it.startsWith("https://") }
            ?: continue

        images[model] = DeviceImage(
            pairUrl = url,
            source = item.optString("source_name", "مصدر الصورة"),
            needsReview = status == "needs_review"
        )
    }
    return images
}

@Composable
fun PhoneImageGallery(
    brand: String,
    modelName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val images = remember(context) {
        runCatching { loadDeviceImages(context) }.getOrDefault(emptyMap())
    }
    val image = remember(brand, modelName, images) {
        val fullName = "$brand $modelName"
            .uppercase()
            .replace(Regex("\\s+"), " ")
            .trim()
        images[fullName] ?: images[modelName.uppercase().trim()]
    }
    var showZoom by remember(image) { mutableStateOf(false) }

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clickable { showZoom = true },
                    contentScale = ContentScale.Fit
                )
                Text(
                    text = "المصدر: ${image.source} • اضغط على الصورة للتكبير",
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

    if (image != null && showZoom) {
        Dialog(onDismissRequest = { showZoom = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black, RoundedCornerShape(18.dp))
                    .padding(8.dp)
            ) {
                AsyncImage(
                    model = image.pairUrl,
                    contentDescription = "صورة مكبرة للواجهة والظهر لهاتف $brand $modelName",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = { showZoom = false },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق الصورة المكبرة",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
