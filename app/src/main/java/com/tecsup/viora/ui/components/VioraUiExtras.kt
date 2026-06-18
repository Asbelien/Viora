package com.tecsup.viora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecsup.viora.ui.theme.VioraBlack
import com.tecsup.viora.ui.theme.VioraBorder
import com.tecsup.viora.ui.theme.VioraGreen
import com.tecsup.viora.ui.theme.VioraGreenDark
import com.tecsup.viora.ui.theme.VioraGreenMuted
import com.tecsup.viora.ui.theme.VioraGreenSoft
import com.tecsup.viora.ui.theme.VioraTextGray
import com.tecsup.viora.ui.theme.VioraTextMuted
import com.tecsup.viora.ui.theme.VioraWhite

@Composable
fun VioraStepIndicator(
    currentStep: Int,
    totalSteps: Int,
    stepLabels: List<String>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalSteps) { index ->
                val isCompleted = index < currentStep
                val isCurrent = index == currentStep
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            brush = when {
                                isCompleted -> Brush.horizontalGradient(
                                    listOf(VioraGreenDark, VioraGreenDark)
                                )
                                isCurrent -> Brush.horizontalGradient(
                                    listOf(VioraGreen, VioraGreenDark)
                                )
                                else -> Brush.horizontalGradient(
                                    listOf(VioraGreenMuted, VioraGreenMuted)
                                )
                            },
                            shape = RoundedCornerShape(3.dp)
                        )
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Paso ${currentStep + 1} de $totalSteps",
            style = MaterialTheme.typography.labelMedium,
            color = VioraTextMuted
        )
        Text(
            text = stepLabels.getOrElse(currentStep) { "" },
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = VioraBlack
        )
    }
}

@Composable
fun VioraOptionCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (selected) 2.dp else 0.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) VioraGreenSoft else VioraWhite)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) VioraGreen else VioraBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (selected) VioraGreen else VioraGreenMuted, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = VioraBlack, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = VioraBlack
            )
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = VioraTextGray)
            }
        }
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = null, tint = VioraBlack)
        }
    }
}

@Composable
fun VioraScreenHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = VioraBlack
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = VioraTextGray
        )
    }
}
