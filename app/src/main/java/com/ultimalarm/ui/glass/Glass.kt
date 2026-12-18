package com.ultimalarm.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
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
import com.ultimalarm.ui.withTap

/** Forma por defecto de las tarjetas de cristal. */
val GlassShape = RoundedCornerShape(28.dp)

/**
 * Fondo de la app: degradado oscuro con tres manchas de luz suaves, que son lo
 * que da sensación de cristal a las superficies que van encima.
 *
 * Las manchas son degradados radiales y no círculos con desenfoque: se ven
 * igual, pero un desenfoque de pantalla completa obliga a la GPU a recalcularlo
 * en cada fotograma (al desplazar la lista o durante las transiciones) y un
 * degradado no cuesta casi nada. Los pinceles se crean una vez por tamaño.
 */
@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = glassColors
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val base = Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom))
                val glows = listOf(
                    glow(colors.glow1.copy(alpha = 0.55f), Offset(w * 0.05f, h * 0.12f), w * 0.55f),
                    glow(colors.glow2.copy(alpha = 0.45f), Offset(w * 1.0f, h * 0.45f), w * 0.50f),
                    glow(colors.glow3.copy(alpha = 0.40f), Offset(w * 0.2f, h * 0.95f), w * 0.60f),
                )
                onDrawBehind {
                    drawRect(base)
                    glows.forEach { (brush, center, radius) -> drawCircle(brush, radius, center) }
                }
            },
    ) {
        content()
    }
}

/**
 * Mancha de luz: el color lleno en el centro que se apaga hacia fuera. El radio
 * crece un 35 % para imitar cómo el desenfoque extendía el círculo original.
 */
private fun glow(color: Color, center: Offset, radius: Float): Triple<Brush, Offset, Float> {
    val r = radius * 1.35f
    val brush = Brush.radialGradient(
        0f to color,
        0.45f to color.copy(alpha = color.alpha * 0.7f),
        1f to color.copy(alpha = 0f),
        center = center,
        radius = r,
    )
    return Triple(brush, center, r)
}

/**
 * Convierte cualquier elemento en una superficie de cristal: relleno
 * translúcido con un brillo arriba y un borde fino que se apaga hacia abajo.
 */
fun Modifier.glass(
    shape: Shape = GlassShape,
    fill: Color,
    border: Color,
): Modifier = glass(shape, { fill }, border)

/**
 * Como [glass], pero el relleno se lee al dibujar. Si [fill] lee un color
 * animado, la animación solo redibuja la superficie y no vuelve a componer
 * el elemento en cada fotograma.
 *
 * Todo se dibuja en un solo nodo que guarda la forma y el pincel del borde
 * mientras no cambie el tamaño.
 */
fun Modifier.glass(
    shape: Shape = GlassShape,
    fill: () -> Color,
    border: Color,
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val strokeBrush = Brush.verticalGradient(listOf(border, border.copy(alpha = border.alpha * 0.25f)))
        // El recorte deja ver solo la mitad interior del trazo: queda un borde de 1 dp.
        val stroke = Stroke(width = 2.dp.toPx())
        onDrawBehind {
            val color = fill()
            drawOutline(outline, Brush.verticalGradient(listOf(color.copy(alpha = color.alpha * 1.6f), color)))
            drawOutline(outline, strokeBrush, style = stroke)
        }
    }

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
            .then(if (onClick != null) Modifier.clickable(onClick = withTap(onClick)) else Modifier)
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
    val track = animateColorAsState(if (checked) colors.accent.copy(alpha = 0.85f) else colors.surface, label = "track")
    Box(
        modifier
            .size(width = 54.dp, height = 32.dp)
            .glass(CircleShape, { track.value }, colors.border)
            .toggleable(value = checked, role = Role.Switch, onValueChange = withTap(onCheckedChange)),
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
            .clickable(enabled = enabled, role = Role.Button, onClick = withTap(onClick)),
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
            .clickable(enabled = enabled, role = Role.Button, onClick = withTap(onClick))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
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
    val fill = animateColorAsState(if (selected) colors.accent.copy(alpha = 0.85f) else colors.surface, label = "chip")
    val tint = if (selected) colors.onAccent else colors.content
    val tap = withTap(onClick)
    Row(
        modifier
            .glass(CircleShape, { fill.value }, colors.border)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { tap() })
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
    val select = withTap(onSelect)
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
                        .selectable(selected = selected, role = Role.Tab, onClick = { select(index) })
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
