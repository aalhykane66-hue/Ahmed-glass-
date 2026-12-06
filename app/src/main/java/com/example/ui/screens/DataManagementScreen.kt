package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DatabaseStats
import com.example.ui.components.StatTile
import com.example.ui.theme.DemoPurple
import com.example.ui.theme.DemoPurpleBg
import com.example.ui.theme.GlassBgSurface
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassCardLow
import com.example.ui.theme.GlassCyanGlow
import com.example.ui.theme.GlassOutline
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.theme.UnassignedRed
import com.example.ui.theme.UnverifiedAmber
import com.example.ui.theme.VerifiedGreen

@Composable
fun DataManagementScreen(
    stats: DatabaseStats,
    isBusy: Boolean,
    onImportCsv: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearDemoData: () -> Unit,
    onRestoreDemoData: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "الإحصائيات وإدارة البيانات",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GlassTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "مراقبة قاعدة البيانات المحلية، الاستيراد والتصدير، والنسخ الاحتياطي الكامل",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary
                )
            }
        }

        if (isBusy) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = GlassBluePrimary
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        title = "إجمالي الموديلات",
                        value = stats.totalModels.toString(),
                        icon = Icons.Default.Smartphone,
                        accent = GlassBluePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "مجموعات التوافق",
                        value = stats.totalGroups.toString(),
                        icon = Icons.Default.Layers,
                        accent = GlassCyanGlow,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        title = "السجلات المؤكدة",
                        value = stats.verifiedModels.toString(),
                        icon = Icons.Default.CheckCircle,
                        accent = VerifiedGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "السجلات غير المؤكدة",
                        value = stats.unverifiedModels.toString(),
                        icon = Icons.Default.WarningAmber,
                        accent = UnverifiedAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "استيراد البيانات (مع فحص التكرار والتحقق قبل الحفظ)",
                        style = MaterialTheme.typography.titleMedium,
                        color = GlassTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "يدعم ملفات CSV (أعمدة: brand, model_name, aliases, group_code, verified) أو ملفات JSON.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onImportCsv,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_csv_button")
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استيراد CSV")
                        }
                        Button(
                            onClick = onImportJson,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_json_button")
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استيراد JSON")
                        }
                    }
                }
            }
        }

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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "تصدير قاعدة البيانات",
                        style = MaterialTheme.typography.titleMedium,
                        color = GlassTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "صدّر جميع الموديلات ومجموعات التوافق لمشاركتها أو تعديلها على الكمبيوتر.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير CSV")
                        }
                        OutlinedButton(
                            onClick = onExportJson,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير JSON")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = GlassCardLow,
                border = BorderStroke(1.dp, GlassBluePrimary.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "النسخ الاحتياطي والاستعادة الكاملة",
                        style = MaterialTheme.typography.titleMedium,
                        color = GlassBluePrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "احفظ نسخة احتياطية كاملة من قاعدة البيانات على هاتفك أو استعدها في أي وقت بدون إنترنت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreateBackup,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_backup_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ نسخة")
                        }
                        OutlinedButton(
                            onClick = onRestoreBackup,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استعادة نسخة")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DemoPurpleBg.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, DemoPurple.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = DemoPurple)
                        Text(
                            text = "البيانات التجريبية التوضيحية",
                            style = MaterialTheme.typography.titleMedium,
                            color = GlassTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "يوجد حالياً ${stats.demoModels} موديل تجريبي و ${stats.demoGroups} مجموعة تجريبية. هذه السجلات للتوضيح فقط ولا تمثل توافقاً فعلياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextSecondary
                    )
                    if (stats.demoModels > 0 || stats.demoGroups > 0) {
                        Button(
                            onClick = onClearDemoData,
                            colors = ButtonDefaults.buttonColors(containerColor = UnassignedRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_demo_data_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = GlassBgSurface)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "حذف البيانات التجريبية والبدء بقاعدة المحل",
                                color = GlassBgSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRestoreDemoData,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_demo_data_button")
                        ) {
                            Text("إضافة الأمثلة التجريبية للتجربة")
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
