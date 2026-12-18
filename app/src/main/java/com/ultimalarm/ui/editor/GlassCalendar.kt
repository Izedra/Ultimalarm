package com.ultimalarm.ui.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ultimalarm.R
import com.ultimalarm.ui.AppLocale
import com.ultimalarm.ui.glass.GlassIconButton
import com.ultimalarm.ui.glass.GlassIcons
import com.ultimalarm.ui.longDate
import com.ultimalarm.ui.theme.glassColors
import com.ultimalarm.ui.weekdayInitials
import com.ultimalarm.ui.withTap
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val MonthTitle = DateTimeFormatter.ofPattern("LLLL yyyy", AppLocale)

/**
 * Calendario de un mes, con la semana empezando en lunes. Sirve tanto para
 * elegir un solo día como para marcar varios: quien lo usa decide qué está
 * marcado ([isSelected]) y qué pasa al pulsar un día ([onDayClick]).
 *
 * Los días marcados por [isYearly] llevan un anillo, para distinguir las fechas
 * que se repiten cada año.
 */
@Composable
fun GlassCalendar(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    isSelected: (LocalDate) -> Boolean,
    isEnabled: (LocalDate) -> Boolean,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    isYearly: (LocalDate) -> Boolean = { false },
    today: LocalDate = LocalDate.now(),
) {
    val colors = glassColors
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = GlassIcons.ChevronLeft,
                contentDescription = stringResource(R.string.previous_month),
                onClick = { onMonthChange(month.minusMonths(1)) },
                size = 40.dp,
                enabled = month > YearMonth.from(today),
            )
            Text(
                MonthTitle.format(month).replaceFirstChar { it.titlecase(AppLocale) },
                style = MaterialTheme.typography.titleMedium,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            GlassIconButton(
                icon = GlassIcons.ChevronRight,
                contentDescription = stringResource(R.string.next_month),
                onClick = { onMonthChange(month.plusMonths(1)) },
                size = 40.dp,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            weekdayInitials().forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.contentMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn())
                    .togetherWith(slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
            },
            label = "month",
        ) { shown ->
            MonthGrid(shown, isSelected, isEnabled, isYearly, onDayClick, today)
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    isSelected: (LocalDate) -> Boolean,
    isEnabled: (LocalDate) -> Boolean,
    isYearly: (LocalDate) -> Boolean,
    onDayClick: (LocalDate) -> Unit,
    today: LocalDate,
) {
    val leading = month.atDay(1).dayOfWeek.value - 1
    val cells = leading + month.lengthOfMonth()
    val rows = (cells + 6) / 7
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 7) {
                    val dayNumber = row * 7 + column - leading + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (dayNumber in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNumber)
                            DayCell(
                                date = date,
                                selected = isSelected(date),
                                yearly = isYearly(date),
                                enabled = isEnabled(date),
                                isToday = date == today,
                                onClick = { onDayClick(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    selected: Boolean,
    yearly: Boolean,
    enabled: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    val colors = glassColors
    // El color animado se lee al dibujar: marcar un día no vuelve a componer el mes.
    val fill = animateColorAsState(
        if (selected) colors.accent.copy(alpha = 0.9f) else Color.Transparent,
        label = "day",
    )
    val tap = withTap(onClick)
    val description = longDate(date) + if (yearly) ", " + stringResource(R.string.every_year) else ""
    Box(
        Modifier
            .padding(3.dp)
            .size(40.dp)
            .clip(CircleShape)
            .drawBehind { drawRect(fill.value) }
            .then(
                when {
                    yearly -> Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                    isToday && !selected -> Modifier.border(1.dp, colors.border, CircleShape)
                    else -> Modifier
                },
            )
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { tap() })
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected || isToday) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                selected -> colors.onAccent
                !enabled -> colors.content.copy(alpha = 0.25f)
                else -> colors.content
            },
        )
    }
}
