package com.tripwallet.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripwallet.app.engine.IndianCurrencyFormatter
import com.tripwallet.app.ui.theme.BalanceNegative
import com.tripwallet.app.ui.theme.BalancePositive
import com.tripwallet.app.ui.theme.BalanceZero
import com.tripwallet.app.ui.theme.GlassBorder
import com.tripwallet.app.ui.theme.GlassSurface
import com.tripwallet.app.ui.theme.GlassSurfaceElevated
import com.tripwallet.app.ui.theme.TextPrimary
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = GlassSurface,
    borderColor: Color = GlassBorder,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var cardModifier = modifier
        .clip(shape)

    if (hazeState != null) {
        cardModifier = cardModifier.hazeChild(
            state = hazeState,
            style = HazeStyle(backgroundColor = backgroundColor, tint = null, blurRadius = 20.dp)
        )
    }

    cardModifier = cardModifier
        .background(backgroundColor)
        .border(
            border = BorderStroke(
                borderWidth,
                Brush.verticalGradient(
                    listOf(
                        borderColor.copy(alpha = 0.35f),
                        borderColor.copy(alpha = 0.10f)
                    )
                )
            ),
            shape = shape
        )

    if (onClick != null) {
        cardModifier = cardModifier.clickable(onClick = onClick)
    }

    Box(
        modifier = cardModifier,
        content = content
    )
}

@Composable
fun BalanceBadge(
    amountPaise: Long,
    modifier: Modifier = Modifier,
    fontSize: Int = 13,
    showBackground: Boolean = true,
    explicitAction: Boolean = true
) {
    val color = when {
        amountPaise > 0L -> BalancePositive
        amountPaise < 0L -> BalanceNegative
        else -> BalanceZero
    }

    val amountText = when {
        amountPaise > 0L -> "+${IndianCurrencyFormatter.format(amountPaise)}"
        amountPaise < 0L -> "−${IndianCurrencyFormatter.format(-amountPaise)}"
        else -> "Settled"
    }

    val actionText = when {
        amountPaise > 0L && explicitAction -> "Receive"
        amountPaise < 0L && explicitAction -> "Pay"
        else -> null
    }

    val contentModifier = if (showBackground) {
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    } else {
        modifier
    }

    Box(
        modifier = contentModifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = amountText,
                color = color,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            if (actionText != null) {
                Text(
                    text = "($actionText)",
                    color = color.copy(alpha = 0.85f),
                    fontSize = (fontSize - 2).coerceAtLeast(10).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

