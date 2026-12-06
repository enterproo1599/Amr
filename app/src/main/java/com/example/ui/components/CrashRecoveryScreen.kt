package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.CrashGuard
import com.example.CrashReport
import com.example.domain.AppLanguage
import com.example.domain.StationUtils

@Composable
fun CrashRecoveryScreen(
    report: CrashReport,
    language: AppLanguage,
    onRetry: () -> Unit,
    onEnterGuestMode: () -> Unit,
) {
    val isAr = language == AppLanguage.AR
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth().testTag("crash_recovery_card"),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = if (isAr) "تنبيه عطل" else "Crash Alert",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(14.dp).size(36.dp),
                        )
                    }

                    Text(
                        text = if (isAr) {
                            if (report.isBootLoop) "تم تفعيل وضع الاسترداد الآمن" else "تم اكتشاف إغلاق غير متوقع"
                        } else {
                            if (report.isBootLoop) "Safe Recovery Mode Active" else "Unexpected Shutdown Detected"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = if (isAr) {
                            "تم حفظ بياناتك المحلية بأمان دون أي فقد. يمكنك إعادة المحاولة أو الدخول السريع بوضع الضيف بدون إنترنت."
                        } else {
                            "Your local records are safe. Retry startup or enter offline Read-Only Guest Mode."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = StationUtils.bidiIsolate(report.exceptionClass),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = StationUtils.bidiIsolate(report.summary.ifBlank { "Runtime recovery checkpoint" }),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Button(
                        onClick = onRetry,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("crash_retry_btn"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "إعادة المحاولة" else "Retry")
                    }

                    OutlinedButton(
                        onClick = onEnterGuestMode,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("crash_guest_btn"),
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "الدخول كضيف (عرض فقط)" else "Enter as Guest (Read-Only)")
                    }

                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(CrashGuard.formatShareableReport(report)))
                            copiedNotice = true
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("crash_copy_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (copiedNotice) {
                                if (isAr) "✓ تم نسخ تقرير الخطأ الآمن" else "✓ Sanitized report copied"
                            } else {
                                if (isAr) "نسخ تقرير الخطأ (بدون بيانات شخصية)" else "Copy Sanitized Error Report"
                            },
                        )
                    }
                }
            }
            CreditFooterCard(language = language)
        }
    }
}

@Composable
fun ExitConfirmationDialog(
    language: AppLanguage,
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isAr = language == AppLanguage.AR
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isAr) "تأكيد الخروج" else "Confirm Exit",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(if (isAr) "هل تريد الخروج من التطبيق؟" else "Do you want to exit Al-Rif Al-Masry?")
        },
        confirmButton = {
            Button(
                onClick = onConfirmExit,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp).testTag("exit_confirm_yes_btn"),
            ) {
                Text(if (isAr) "خروج" else "Exit")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("exit_confirm_cancel_btn"),
            ) {
                Text(if (isAr) "بقاء" else "Stay")
            }
        },
        modifier = Modifier.testTag("exit_confirm_dialog"),
    )
}
