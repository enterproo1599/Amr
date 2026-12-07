package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppCredits
import com.example.domain.ChecklistSeverity
import com.example.domain.CompletenessCheckItem
import com.example.domain.StationUtils
import com.example.ui.theme.LocalAlRifVisualConfig

@Composable
fun PendingActivationBannerCard(
    isAr: Boolean,
    displayName: String,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = visualConfig.cardBorder(),
        modifier = Modifier.fillMaxWidth().testTag("pending_activation_banner"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.LockClock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(30.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isAr) "حسابك في انتظار التفعيل الإداري" else "Account Pending Activation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = if (isAr) {
                        "أهلاً $displayName — حسابك الآن في وضع العرض فقط حتى يعتمد مدير النظام (${AppCredits.CREATOR_AR}) دورك الهندسي وشركتك."
                    } else {
                        "Welcome $displayName — your access is read-only until Admin (${AppCredits.CREATOR_EN}) assigns your role and company."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
fun OnboardingChecklistWizardCard(
    isAr: Boolean,
    onJumpStep: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = visualConfig.cardBorder(),
        modifier = Modifier.fillMaxWidth().testTag("onboarding_wizard_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.School, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = if (isAr) "دليل البدء السريع في الموقع" else "Field Quick-Start Guide",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("onboarding_skip_btn"),
                ) {
                    Text(if (isAr) "إخفاء" else "Dismiss", color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Text(
                text = if (isAr) {
                    "1. تفقد المحاور والمتبقي من خريطة GIS\n2. أرسل طلب فحص WIR في أقل من 60 ثانية\n3. سجّل اختبار الدمك (Sand Cone) واطبع التقرير فوراً"
                } else {
                    "1. Inspect road corridors on GIS Map\n2. Submit WIR in <60s\n3. Log Sand Cone compaction & print PDF"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onJumpStep("map") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(if (isAr) "فتح الخريطة" else "Open Map", color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("onboarding_done_btn"),
                ) {
                    Text(if (isAr) "تم الفهم ✓" else "Got It ✓")
                }
            }
        }
    }
}

@Composable
fun ProjectCompletenessChecklistCard(
    items: List<CompletenessCheckItem>,
    isAr: Boolean,
    onQuickAction: (String) -> Unit,
) {
    if (items.isEmpty()) return
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = visualConfig.cardBorder(),
        modifier = Modifier.fillMaxWidth().testTag("completeness_checklist_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val okCount = items.count { it.severity == ChecklistSeverity.OK }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isAr) "قائمة اكتمال وجودة بيانات المشروع" else "Project Completeness Checklist",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = StationUtils.bidiIsolate("$okCount/${items.size}"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            items.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val (icon, tint) = when (item.severity) {
                            ChecklistSeverity.OK -> Icons.Filled.CheckCircle to semantic.approvedFg
                            ChecklistSeverity.WARNING -> Icons.Filled.Warning to semantic.partialFg
                            ChecklistSeverity.MISSING -> Icons.Filled.ErrorOutline to semantic.rejectedFg
                        }
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isAr) item.titleAr else item.titleEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isAr) item.detailAr else item.detailEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { onQuickAction(item.targetRoute) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("checklist_jump_${item.id}"),
                    ) {
                        Text(if (isAr) "عرض" else "Open")
                    }
                }
            }
        }
    }
}
