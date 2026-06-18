package com.tecsup.viora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tecsup.viora.ui.theme.*

object VioraDimens {
    val screenPadding = 20.dp
    val cardRadius = 20.dp
    val cardRadiusLarge = 24.dp
    val buttonHeight = 52.dp
    val iconButtonSize = 42.dp
}

@Composable
fun vioraFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = VioraGreen,
    selectedLabelColor = VioraBlack,
    containerColor = VioraWhite,
    labelColor = VioraTextSecondary,
    selectedLeadingIconColor = VioraBlack
)

@Composable
fun VioraEmbeddedHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = VioraDimens.screenPadding, vertical = 16.dp)
    ) {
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
            color = VioraTextSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(listOf(VioraGreen, VioraGreen.copy(alpha = 0.3f)))
                )
        )
    }
}

@Composable
fun VioraElevatedCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = VioraWhite,
    elevation: Dp = 1.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(VioraDimens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioraBorder.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun VioraAccentCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(VioraDimens.cardRadiusLarge),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(VioraGreenMuted, VioraGreenSoft)
                    )
                )
                .border(1.dp, VioraGreen.copy(alpha = 0.25f), RoundedCornerShape(VioraDimens.cardRadiusLarge))
                .padding(20.dp),
            content = content
        )
    }
}

@Composable
fun VioraStatusBadge(
    text: String,
    positive: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = if (positive) VioraGreen.copy(alpha = 0.35f) else VioraDivider
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = VioraBlack
        )
    }
}

@Composable
fun VioraIconCircle(
    modifier: Modifier = Modifier,
    backgroundColor: Color = VioraGreenMuted,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(VioraDimens.iconButtonSize)
            .shadow(1.dp, CircleShape)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(1.dp, VioraBorder.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun VioraSectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = VioraBlack
        )
        action?.invoke()
    }
}
