package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun VocaCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.primary,
    borderWidth: Dp = 3.dp,
    cornerRadius: Dp = 20.dp,
    shadowOffset: Dp = 6.dp,
    shadowColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .padding(bottom = shadowOffset, end = shadowOffset)
    ) {
        // Shadow Background Shape
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(
                    color = shadowColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
        )

        // Main Foreground Card
        Column(
            modifier = Modifier
                .background(
                    color = backgroundColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .border(
                    width = borderWidth,
                    color = borderColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .padding(16.dp)
        ) {
            // ÇÖZÜM BURADA: Kartın içine yazılan tüm yazılar (Text),
            // temandaki onSurface rengini (Açık modda siyah, koyu modda beyaz) otomatik miras alacak.
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface
            ) {
                content()
            }
        }
    }
}

@Composable
fun VocaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.primary,
    borderWidth: Dp = 3.dp,
    cornerRadius: Dp = 18.dp,
    shadowOffset: Dp = 5.dp,
    shadowColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = interactionSource.collectIsPressedAsState()

    val animatedOffset = animateDpAsState(
        targetValue = if (isPressed.value) shadowOffset else 0.dp,
        label = "button_click_press_offset"
    )

    Box(
        modifier = modifier
            .padding(bottom = shadowOffset, end = shadowOffset)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Shadow shape which remains stationary
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(
                    color = if (enabled) shadowColor else shadowColor.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(cornerRadius)
                )
        )

        // Foreground button that moves on press
        Row(
            modifier = Modifier
                .offset(x = animatedOffset.value, y = animatedOffset.value)
                .background(
                    color = if (enabled) backgroundColor else backgroundColor.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(cornerRadius)
                )
                .border(
                    width = borderWidth,
                    color = if (enabled) borderColor else borderColor.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(cornerRadius)
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ÇÖZÜM BURADA: Butonun içine yazılan textler de
            // artık temadaki onSurface rengini doğru şekilde takip edecek.
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurface
            ) {
                content()
            }
        }
    }
}