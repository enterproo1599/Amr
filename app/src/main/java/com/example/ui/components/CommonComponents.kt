package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.StationUtils
import com.example.domain.WirOutcome
import com.example.domain.WirStatus
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.LocalAlRifVisualConfig
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusRejectedBg

@Composable
fun CreditFooterCard(language: AppLanguage) {
    val visualConfig = LocalAlRifVisualConfig.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = visualConfig.cardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("credit_footer_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (language == AppLanguage.AR) {
                    "${AppCredits.CLIENT_NAME_AR}  •  ${AppCredits.CONSULTANT_NAME_AR}"
                } else {
                    "${AppCredits.CLIENT_NAME_EN}  •  ${AppCredits.CONSULTANT_NAME_EN}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (language == AppLanguage.AR) {
                    "إنشاء: ${AppCredits.CREATOR_AR}"
                } else {
                    "Created by: ${AppCredits.CREATOR_EN}"
                },
                fontFamily = ArefRuqaaFontFamily,
                fontSize = 18.sp,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = StationUtils.bidiIsolate(AppCredits.CREATOR_PHONE),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun WirOutcomeBadge(outcome: WirOutcome, status: WirStatus, language: AppLanguage) {
    val (bg, fg, label) = when {
        status == WirStatus.WITHDRAWN -> Triple(Color(0xFFE2E8F0), Color(0xFF334155), if (language == AppLanguage.AR) "مسحوب" else "Withdrawn")
        outcome == WirOutcome.APPROVED -> Triple(StatusApprovedBg, StatusApproved, if (language == AppLanguage.AR) outcome.arName else outcome.enName)
        outcome == WirOutcome.PARTIALLY_APPROVED -> Triple(StatusPartialBg, StatusPartial, if (language == AppLanguage.AR) outcome.arName else outcome.enName)
        outcome == WirOutcome.NOT_APPROVED -> Triple(StatusRejectedBg, StatusRejected, if (language == AppLanguage.AR) outcome.arName else outcome.enName)
        else -> Triple(StatusPendingBg, StatusPending, if (language == AppLanguage.AR) status.arName else status.enName)
    }
    Surface(
        color = bg,
        shape = CircleShape,
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun LayerProgressRow(
    label: String,
    percent: Double,
    detail: String,
    barColor: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "$detail  (${StationUtils.bidiIsolate(String.format("%.1f%%", percent))})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (percent.toFloat() / 100f).coerceIn(0f, 1f) },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
        )
    }
}
