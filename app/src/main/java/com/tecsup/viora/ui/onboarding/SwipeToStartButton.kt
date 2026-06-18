package com.tecsup.viora.ui.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tecsup.viora.ui.theme.VioraBlack
import com.tecsup.viora.ui.theme.VioraGreen
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SwipeToStartButton(
    text: String,
    onSwipeComplete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val scope = rememberCoroutineScope()
    val thumbSize = 48.dp
    val trackHeight = 64.dp
    val horizontalPadding = 8.dp
    val density = LocalDensity.current

    val thumbSizePx = with(density) { thumbSize.toPx() }
    val paddingPx = with(density) { horizontalPadding.toPx() }
    val offsetAnim = remember { Animatable(0f) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        val maxOffset = remember(maxWidth) {
            with(density) {
                (maxWidth - thumbSize - horizontalPadding * 2).toPx().coerceAtLeast(0f)
            }
        }
        val threshold = maxOffset * 0.82f
        val currentOffset = when {
            isLocked -> maxOffset
            isDragging -> dragOffset
            else -> offsetAnim.value
        }
        val progress = if (maxOffset > 0f) (currentOffset / maxOffset).coerceIn(0f, 1f) else 0f

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .shadow(12.dp, RoundedCornerShape(32.dp)),
            shape = RoundedCornerShape(32.dp),
            color = Color.White
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(with(density) { (currentOffset + thumbSizePx + paddingPx).toDp() })
                        .clip(RoundedCornerShape(32.dp))
                        .background(VioraGreen.copy(alpha = 0.25f + progress * 0.35f))
                )

                Text(
                    text = if (progress > 0.55f) "¡Listo!" else text,
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VioraBlack.copy(alpha = 1f - progress * 0.6f)
                )

                Box(
                    modifier = Modifier
                        .padding(horizontalPadding)
                        .offset { IntOffset(currentOffset.roundToInt(), 0) }
                        .size(thumbSize)
                        .then(
                            if (enabled && !isLocked) {
                                Modifier.pointerInput(maxOffset) {
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            isDragging = true
                                            dragOffset = offsetAnim.value
                                        },
                                        onDragEnd = {
                                            isDragging = false
                                            scope.launch {
                                                if (dragOffset >= threshold) {
                                                    isLocked = true
                                                    offsetAnim.snapTo(maxOffset)
                                                    dragOffset = maxOffset
                                                    onSwipeComplete()
                                                } else {
                                                    offsetAnim.snapTo(dragOffset)
                                                    offsetAnim.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessLow
                                                        )
                                                    )
                                                    dragOffset = 0f
                                                }
                                            }
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            dragOffset = (dragOffset + dragAmount).coerceIn(0f, maxOffset)
                                        }
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .clip(CircleShape)
                        .background(VioraGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(
                        targetState = progress >= 0.95f,
                        label = "thumb_icon"
                    ) { completed ->
                        Icon(
                            imageVector = if (completed) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = VioraBlack
                        )
                    }
                }
            }
        }
    }
}
