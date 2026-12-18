package com.ultimalarm.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ultimalarm.ui.theme.glassColors

/** Forma por defecto de las tarjetas de cristal. */
val GlassShape = RoundedCornerShape(28.dp)

/**
 * Fondo de la app: degradado oscuro con tres manchas de luz muy difuminadas,
 * que son lo que da sensación de cristal a las superficies que van encima.
 */
@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = glassColors
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom))),
    ) {
        Canvas(Modifier.fillMaxSize().blur(90.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(colors.glow1.copy(alpha = 0.55f), radius = w * 0.55f, center = Offset(w * 0.05f, h * 0.12f))
            drawCircle(colors.glow2.copy(alpha = 0.45f), radius = w * 0.50f, center = Offset(w * 1.0f, h * 0.45f))
            drawCircle(colors.glow3.copy(alpha = 0.40f), radius = w * 0.60f, center = Offset(w * 0.2f, h * 0.95f))
        }
        content()
    }
}

/**
 * Convierte cualquier elemento en una superficie de cristal: relleno
 * translúcido con un brillo arriba y un borde fino que se apaga hacia abajo.
 */
fun Modifier.glass(
    shape: Shape = GlassShape,
    fill: Color,
    border: Color,
): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(fill.copy(alpha = fill.alpha * 1.6f), fill)), shape)
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(listOf(border, border.copy(alpha = border.alpha * 0.25f))),
        shape = shape,
    )

/** [glass] con los colores del tema. */
@Composable
fun Modifier.glass(shape: Shape = GlassShape, strong: Boolean = false): Modifier {
    val colors = glassColors
    return glass(shape, if (strong) colors.surfaceStrong else colors.surface, colors.border)
}

/** Tarjeta de cristal. Si tiene [onClick], se puede pulsar. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .glass()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/** Interruptor con pista de cristal que se llena con el color de acento al activarse. */
@Composable
fun GlassSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = glassColors
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "thumb",
    )
    val track by animateColorAsState(if (checked) colors.accent.copy(alpha = 0.85f) else colors.surface, label = "track")
    Box(
        modifier
            .size(width = 54.dp, height = 32.dp)
            .glass(CircleShape, track, colors.border)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(28.dp)
                .background(if (checked) Color.White else Color.White.copy(alpha = 0.75f), CircleShape),
        )
    }
}

/** Botón redondo de cristal con un icono. */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    accent: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = glassColors
    val fill = if (accent) colors.accent.copy(alpha = if (enabled) 0.9f else 0.3f) else colors.surface
    Box(
        modifier
            .size(size)
            .glass(CircleShape, fill, colors.border)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> colors.contentMuted
                accent -> colors.onAccent
                else -> colors.content
            },
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/** Botón alargado de cristal con texto (y un icono opcional). */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Boolean = false,
    enabled: Boolean = true,
    contentColor: Color? = null,
) {
    val colors = glassColors
    val fill = if (accent) colors.accent.copy(alpha = if (enabled) 0.9f else 0.25f) else colors.surface
    val tint = contentColor ?: when {
        !enabled -> colors.contentMuted
        accent -> colors.onAccent
        else -> colors.content
    }
    Row(
        modifier
            .glass(CircleShape, fill, colors.border)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Box(Modifier.width(8.dp))
        }
        Text(text, color = tint, style = MaterialTheme.typography.labelLarge)
    }
}

/** Pastilla de cristal que se ilumina al marcarse. */
@Composable
fun GlassChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = glassColors
    val fill by animateColorAsState(if (selected) colors.accent.copy(alpha = 0.85f) else colors.surface, label = "chip")
    val tint = if (selected) colors.onAccent else colors.content
    Row(
        modifier
            .glass(CircleShape, fill, colors.border)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Box(Modifier.width(6.dp))
        }
        Text(text, color = tint, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * Selector segmentado de cristal: una pastilla con una opción iluminada que se
 * desliza a la opción elegida.
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = glassColors
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .glass(CircleShape, colors.surface, colors.border)
            .padding(4.dp),
    ) {
        val segment = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segment * selectedIndex,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "segment",
        )
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                    .width(segment)
                    .fillMaxHeight()
                    .glass(CircleShape, colors.accent.copy(alpha = 0.85f), Color.White.copy(alpha = 0.35f)),
            )
        }
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (selected) colors.onAccent else colors.content,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
