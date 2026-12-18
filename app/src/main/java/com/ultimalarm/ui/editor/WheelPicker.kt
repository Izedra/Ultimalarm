package com.ultimalarm.ui.editor

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ultimalarm.ui.LocalUiSounds
import com.ultimalarm.ui.theme.glassColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

private const val VisibleItems = 3
private const val Loops = 2_000

/**
 * Rueda vertical que gira sin fin (después de 59 viene 0) y se detiene siempre
 * con un valor en el centro. Los valores de arriba y abajo se desvanecen.
 */
@Composable
fun WheelPicker(
    count: Int,
    value: Int,
    onValueChange: (Int) -> Unit,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 64.dp,
    width: Dp = 104.dp,
    accessibilityLabel: String,
) {
    val colors = glassColors
    val middle = Loops / 2 * count
    val state = rememberLazyListState(initialFirstVisibleItemIndex = middle + value)
    val onChange by rememberUpdatedState(onValueChange)

    val centered by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index
                ?: state.firstVisibleItemIndex
        }
    }

    val sounds = LocalUiSounds.current
    LaunchedEffect(state, count) {
        snapshotFlow { centered }
            .distinctUntilChanged()
            .collect {
                // Solo suena cuando la rueda gira por el dedo o la inercia, no al colocarse sola.
                if (state.isScrollInProgress) sounds?.tick()
                onChange(it.mod(count))
            }
    }

    // Si el valor cambia desde fuera (por ejemplo, al cargar la alarma), gira hasta él.
    LaunchedEffect(value) {
        if (!state.isScrollInProgress && centered.mod(count) != value) {
            state.scrollToItem(centered - centered.mod(count) + value)
        }
    }

    // Dos estilos fijos en vez de copiar el estilo en cada elemento de la rueda.
    // El tamaño sale de la altura de la casilla, en dp y no en sp, para que el
    // tamaño de letra del sistema no haga los números más altos que su casilla.
    // La línea mide lo mismo que la casilla y los dígitos van centrados en ella,
    // sin el hueco extra de la fuente arriba y abajo.
    val density = LocalDensity.current
    val display = MaterialTheme.typography.displayLarge
    val (selectedStyle, otherStyle) = remember(display, density, itemHeight) {
        with(density) {
            fun sized(fraction: Float) = display.copy(
                fontSize = (itemHeight * fraction).toSp(),
                lineHeight = itemHeight.toSp(),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            )
            sized(0.85f) to sized(0.55f)
        }
    }
    // El degradado que desvanece los extremos se crea una vez.
    val fade = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.35f to Color.Black,
            0.65f to Color.Black,
            1f to Color.Transparent,
        )
    }

    Box(
        modifier
            .width(width)
            .height(itemHeight * VisibleItems)
            .semantics { contentDescription = "$accessibilityLabel: ${label(value)}" },
    ) {
        LazyColumn(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center),
            contentPadding = PaddingValues(vertical = itemHeight * (VisibleItems / 2)),
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * VisibleItems)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(fade, blendMode = BlendMode.DstIn)
                },
        ) {
            items(count * Loops) { index ->
                val selected = index == centered
                Box(Modifier.fillMaxWidth().height(itemHeight), contentAlignment = Alignment.Center) {
                    Text(
                        label(index.mod(count)),
                        style = if (selected) selectedStyle else otherStyle,
                        color = if (selected) colors.content else colors.contentMuted,
                    )
                }
            }
        }
    }
}
