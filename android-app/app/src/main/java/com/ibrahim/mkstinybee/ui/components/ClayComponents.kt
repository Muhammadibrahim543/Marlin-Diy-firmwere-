package com.ibrahim.mkstinybee.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibrahim.mkstinybee.data.TempPoint
import com.ibrahim.mkstinybee.ui.theme.LocalClay
import java.util.Locale

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val clay = LocalClay.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (clay.isDark) 8.dp else 6.dp,
                shape = shape,
                ambientColor = clay.shadowAmbient,
                spotColor = clay.shadowAmbient
            )
            .clip(shape)
            .background(clay.surface)
            .border(1.dp, clay.hairline, shape)
            .drawBehind {
                drawLine(
                    color = clay.highlightTop,
                    start = Offset(20.dp.toPx(), 1f),
                    end = Offset(size.width - 20.dp.toPx(), 1f),
                    strokeWidth = 1.5f
                )
            }
            .padding(padding),
        content = content
    )
}

@Composable
fun ClayWell(
    modifier: Modifier = Modifier,
    radius: Dp = 12.dp,
    padding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val clay = LocalClay.current
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(clay.well)
            .border(1.dp, clay.hairline, shape)
            .drawBehind {
                drawRoundRect(
                    color = if (clay.isDark) Color(0x55000000) else Color(0x1623201C),
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, 4.dp.toPx()),
                    cornerRadius = CornerRadius(radius.toPx(), radius.toPx())
                )
            }
            .padding(padding),
        content = content
    )
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val clay = LocalClay.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = clay.ink2, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                color = clay.ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }
        trailing?.invoke()
    }
}

enum class ClayTone { NEUTRAL, PRIMARY, SAGE, CRIMSON }

@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ClayTone = ClayTone.NEUTRAL,
    enabled: Boolean = true,
    compact: Boolean = false,
    icon: ImageVector? = null
) {
    val clay = LocalClay.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "clayPress"
    )

    val container = when (tone) {
        ClayTone.PRIMARY -> clay.primary
        ClayTone.SAGE -> clay.sageSoft
        ClayTone.CRIMSON -> clay.crimsonSoft
        ClayTone.NEUTRAL -> clay.raised
    }
    val contentCol = when (tone) {
        ClayTone.PRIMARY -> Color.White
        ClayTone.SAGE -> clay.sage
        ClayTone.CRIMSON -> clay.crimson
        ClayTone.NEUTRAL -> clay.ink
    }
    val borderCol = when (tone) {
        ClayTone.PRIMARY -> Color.Transparent
        ClayTone.SAGE -> clay.sage.copy(alpha = 0.25f)
        ClayTone.CRIMSON -> clay.crimson.copy(alpha = 0.25f)
        ClayTone.NEUTRAL -> clay.hairline
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = contentCol,
            disabledContainerColor = clay.well,
            disabledContentColor = clay.muted
        ),
        border = if (borderCol != Color.Transparent) BorderStroke(1.dp, borderCol) else null,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (tone == ClayTone.PRIMARY) 3.dp else 2.dp, pressedElevation = 0.dp),
        contentPadding = if (compact) PaddingValues(horizontal = 12.dp, vertical = 7.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(if (compact) 36.dp else 42.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, fontSize = if (compact) 12.5.sp else 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun ClayTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true
) {
    val clay = LocalClay.current
    ClayWell(modifier = modifier, radius = 12.dp, padding = 10.dp) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            cursorBrush = SolidColor(clay.primary),
            textStyle = TextStyle(
                color = clay.ink,
                fontSize = 13.5.sp,
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif
            ),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = clay.muted, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                inner()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun StatusPill(label: String, dotColor: Color, modifier: Modifier = Modifier) {
    val clay = LocalClay.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(clay.well)
            .border(1.dp, clay.hairline, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Text(label, color = clay.ink2, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SegmentedChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalClay.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) clay.raised else Color.Transparent)
            .border(1.dp, if (selected) clay.hairline else Color.Transparent, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) clay.ink else clay.ink2
        )
    }
}

@Composable
fun ThermalCurveCanvas(
    history: List<TempPoint>,
    modifier: Modifier = Modifier
) {
    val clay = LocalClay.current
    ClayWell(modifier = modifier.fillMaxWidth(), radius = 14.dp, padding = 10.dp) {
        Column {
            Canvas(modifier = Modifier.fillMaxWidth().height(148.dp)) {
                val padLeft = 28.dp.toPx()
                val padBottom = 8.dp.toPx()
                val padTop = 6.dp.toPx()
                val gw = (size.width - padLeft - 6.dp.toPx()).coerceAtLeast(10f)
                val gh = (size.height - padTop - padBottom).coerceAtLeast(10f)
                val maxT = 260f

                listOf(0f, 60f, 120f, 180f, 240f).forEach { v ->
                    val y = padTop + gh - (v / maxT) * gh
                    drawLine(
                        color = clay.hairline,
                        start = Offset(padLeft, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (history.size >= 2) {
                    fun drawSeries(selector: (TempPoint) -> Float, color: Color, dashed: Boolean) {
                        val path = Path()
                        history.forEachIndexed { idx, pt ->
                            val x = padLeft + (idx.toFloat() / 71f) * gw
                            val y = padTop + gh - (selector(pt).coerceIn(0f, maxT) / maxT) * gh
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = if (dashed) 1.3.dp.toPx() else 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                            )
                        )
                    }
                    drawSeries({ it.hotendTarget }, clay.primary.copy(alpha = 0.55f), true)
                    drawSeries({ it.bedTarget }, clay.bedBlue.copy(alpha = 0.55f), true)
                    drawSeries({ it.hotend }, clay.primary, false)
                    drawSeries({ it.bed }, clay.bedBlue, false)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(clay.primary))
                        Text("Hotend", fontSize = 12.sp, color = clay.ink2)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(clay.bedBlue))
                        Text("Bed", fontSize = 12.sp, color = clay.ink2)
                    }
                }
                Text("Dashed = target", fontSize = 11.5.sp, color = clay.muted)
            }
        }
    }
}

@Composable
fun BedMeshHeatmap(
    mesh: List<List<Float>>?,
    modifier: Modifier = Modifier
) {
    val clay = LocalClay.current
    val grid = mesh ?: List(4) { List(4) { 0f } }
    val flat = grid.flatten()
    val mn = flat.minOrNull() ?: 0f
    val mx = flat.maxOrNull() ?: 0f

    ClayWell(modifier = modifier.fillMaxWidth(), radius = 14.dp, padding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            grid.reversed().forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { z ->
                        val t = (z / 0.25f).coerceIn(-1f, 1f)
                        val cellColor = if (t < 0f) {
                            lerp(clay.surface, clay.bedBlue.copy(alpha = 0.55f), -t)
                        } else {
                            lerp(clay.surface, clay.primary.copy(alpha = 0.58f), t)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cellColor)
                                .border(1.dp, clay.hairline, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%+.2f", z),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = clay.ink
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (mesh == null) "Run M420 V to load mesh" else String.format(Locale.US, "Min %+.3f  Max %+.3f  Range %.3f", mn, mx, mx - mn),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    color = clay.ink2
                )
                Text("${grid.size}x${grid.firstOrNull()?.size ?: 4}", fontSize = 11.5.sp, color = clay.muted)
            }
        }
    }
}
