package com.ultimalarm.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ultimalarm.R
import com.ultimalarm.core.AlarmDate
import com.ultimalarm.core.nextTrigger
import com.ultimalarm.ui.AppLocale
import com.ultimalarm.ui.glass.GlassBackground
import com.ultimalarm.ui.glass.GlassButton
import com.ultimalarm.ui.glass.GlassCard
import com.ultimalarm.ui.glass.GlassChip
import com.ultimalarm.ui.glass.GlassIconButton
import com.ultimalarm.ui.glass.GlassIcons
import com.ultimalarm.ui.glass.GlassSegmentedControl
import com.ultimalarm.ui.glass.GlassSwitch
import com.ultimalarm.ui.glass.glass
import com.ultimalarm.ui.list.rememberNow
import com.ultimalarm.ui.longDate
import com.ultimalarm.ui.nextRingText
import com.ultimalarm.ui.sortedDates
import com.ultimalarm.ui.theme.UltimalarmTheme
import com.ultimalarm.ui.theme.glassColors
import com.ultimalarm.ui.weekdayInitials
import com.ultimalarm.ui.withTap
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.YearMonth
import java.time.ZonedDateTime

/**
 * Editor de una alarma. [alarmId] es 0 para crear una nueva. [onDone] se llama
 * al cerrar, después de guardar o borrar si se ha hecho.
 */
@Composable
fun AlarmEditorScreen(
    alarmId: Long,
    onDone: () -> Unit,
    viewModel: AlarmEditorViewModel = viewModel(factory = AlarmEditorViewModel.factory(alarmId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onDone)
    if (!state.loaded) {
        GlassBackground {}
        return
    }
    AlarmEditorContent(
        state = state,
        actions = EditorActions(
            onClose = onDone,
            onSave = { viewModel.save(onDone) },
            onDelete = { viewModel.delete(onDone) },
            onTime = viewModel::setTime,
            onLabel = viewModel::setLabel,
            onRingtone = viewModel::setRingtone,
            onMode = viewModel::setMode,
            onOnceDate = viewModel::setOnceDate,
            onToggleWeekDay = viewModel::toggleWeekDay,
            onWeekDays = viewModel::setWeekDays,
            onToggleDate = viewModel::toggleDate,
            onToggleYearly = viewModel::toggleYearly,
            onAllYearly = viewModel::setAllYearly,
            onRemoveDate = viewModel::removeDate,
        ),
    )
}

/** Lo que el editor puede pedir, agrupado para no pasar doce parámetros sueltos. */
class EditorActions(
    val onClose: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onTime: (LocalTime) -> Unit = {},
    val onLabel: (String) -> Unit = {},
    val onRingtone: (String?) -> Unit = {},
    val onMode: (EditorMode) -> Unit = {},
    val onOnceDate: (LocalDate) -> Unit = {},
    val onToggleWeekDay: (DayOfWeek) -> Unit = {},
    val onWeekDays: (Set<DayOfWeek>) -> Unit = {},
    val onToggleDate: (LocalDate) -> Unit = {},
    val onToggleYearly: (AlarmDate) -> Unit = {},
    val onAllYearly: (Boolean) -> Unit = {},
    val onRemoveDate: (AlarmDate) -> Unit = {},
)

@Composable
fun AlarmEditorContent(state: EditorState, actions: EditorActions, now: ZonedDateTime = rememberNow()) {
    val colors = glassColors
    val alarm = state.toAlarm()
    val next = alarm?.let { nextTrigger(it, now) }
    val today = now.toLocalDate()

    GlassBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TopRow(
                title = stringResource(if (state.isNew) R.string.new_alarm else R.string.edit_alarm),
                canSave = next != null,
                onClose = actions.onClose,
                onSave = actions.onSave,
            )

            GlassCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                TimeWheels(state.time, actions.onTime)
            }

            GlassSegmentedControl(
                options = listOf(
                    stringResource(R.string.mode_once),
                    stringResource(R.string.mode_weekly),
                    stringResource(R.string.mode_dates),
                ),
                selectedIndex = state.mode.ordinal,
                onSelect = { actions.onMode(EditorMode.entries[it]) },
            )

            GlassCard(Modifier.fillMaxWidth().animateContentSize()) {
                AnimatedContent(
                    targetState = state.mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "mode",
                ) { mode ->
                    when (mode) {
                        EditorMode.ONCE -> OnceSection(state, today, actions)
                        EditorMode.WEEKLY -> WeeklySection(state, actions)
                        EditorMode.DATES -> DatesSection(state, today, actions)
                    }
                }
            }

            LabelField(state.label, actions.onLabel)

            SoundField(state.ringtone, actions.onRingtone)

            Summary(state, next, now)

            if (!state.isNew) {
                GlassButton(
                    text = stringResource(R.string.delete_alarm),
                    onClick = actions.onDelete,
                    icon = GlassIcons.Delete,
                    contentColor = colors.warning,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TopRow(title: String, canSave: Boolean, onClose: () -> Unit, onSave: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlassIconButton(GlassIcons.Close, stringResource(R.string.close), onClose)
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = glassColors.content,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
        )
        GlassButton(
            text = stringResource(R.string.save),
            onClick = onSave,
            icon = GlassIcons.Check,
            accent = true,
            enabled = canSave,
        )
    }
}

@Composable
private fun TimeWheels(time: LocalTime, onTime: (LocalTime) -> Unit) {
    val colors = glassColors
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Banda de cristal que marca la fila elegida.
        Box(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 24.dp)
                .glass(RoundedCornerShape(20.dp)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            WheelPicker(
                count = 24,
                value = time.hour,
                onValueChange = { onTime(time.withHour(it)) },
                label = { "%02d".format(it) },
                accessibilityLabel = stringResource(R.string.hour),
            )
            Text(":", style = MaterialTheme.typography.displayMedium, color = colors.content)
            WheelPicker(
                count = 60,
                value = time.minute,
                onValueChange = { onTime(time.withMinute(it)) },
                label = { "%02d".format(it) },
                accessibilityLabel = stringResource(R.string.minute),
            )
        }
    }
}

@Composable
private fun OnceSection(state: EditorState, today: LocalDate, actions: EditorActions) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(state.onceDate)) }
    Column {
        SectionTitle(
            when (state.onceDate) {
                today -> stringResource(R.string.today_date, longDate(state.onceDate))
                today.plusDays(1) -> stringResource(R.string.tomorrow_date, longDate(state.onceDate))
                else -> longDate(state.onceDate).replaceFirstChar { it.titlecase(AppLocale) }
            },
        )
        Spacer(Modifier.height(12.dp))
        GlassCalendar(
            month = month,
            onMonthChange = { month = it },
            isSelected = { it == state.onceDate },
            isEnabled = { !it.isBefore(today) },
            onDayClick = actions.onOnceDate,
            today = today,
        )
    }
}

private val Weekdays = DayOfWeek.entries.take(5).toSet()
private val Weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeeklySection(state: EditorState, actions: EditorActions) {
    val colors = glassColors
    val initials = weekdayInitials()
    val toggleDay = withTap(actions.onToggleWeekDay)
    val names = remember { DayOfWeek.entries.map { it.getDisplayName(java.time.format.TextStyle.FULL, AppLocale) } }
    Column {
        SectionTitle(stringResource(R.string.weekly_title))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DayOfWeek.entries.forEach { day ->
                val selected = day in state.weekDays
                val fill = animateColorAsState(
                    if (selected) colors.accent.copy(alpha = 0.9f) else colors.surface,
                    label = "weekday",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .glass(CircleShape, { fill.value }, colors.border)
                        .toggleable(value = selected, role = Role.Checkbox, onValueChange = { toggleDay(day) })
                        .semantics { contentDescription = names[day.value - 1] },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        initials[day.value - 1],
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) colors.onAccent else colors.content,
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassChip(stringResource(R.string.weekdays), state.weekDays == Weekdays, { actions.onWeekDays(Weekdays) })
            GlassChip(stringResource(R.string.weekend), state.weekDays == Weekend, { actions.onWeekDays(Weekend) })
            GlassChip(
                stringResource(R.string.every_day),
                state.weekDays == DayOfWeek.entries.toSet(),
                { actions.onWeekDays(DayOfWeek.entries.toSet()) },
            )
        }
    }
}

@Composable
private fun DatesSection(state: EditorState, today: LocalDate, actions: EditorActions) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
    Column {
        SectionTitle(stringResource(R.string.dates_title))
        Spacer(Modifier.height(12.dp))
        YearlySwitch(state.allYearly, actions.onAllYearly)
        Spacer(Modifier.height(16.dp))
        GlassCalendar(
            month = month,
            onMonthChange = { month = it },
            isSelected = state::isDateSelected,
            isYearly = state::isYearly,
            // Los días pasados no se pueden marcar, pero sí desmarcar.
            isEnabled = { !it.isBefore(today) || state.isDateSelected(it) },
            onDayClick = actions.onToggleDate,
            today = today,
        )
        if (state.dates.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                sortedDates(state.dates, today).forEach { date ->
                    DateRow(date, today, actions)
                }
            }
        }
    }
}

/**
 * Interruptor «Repetir cada año», encima del calendario: con él activado, las
 * fechas se repiten todos los años (cumpleaños, aniversarios…). Cada fecha de la
 * lista se puede cambiar luego por separado.
 */
@Composable
private fun YearlySwitch(yearly: Boolean, onYearly: (Boolean) -> Unit) {
    val colors = glassColors
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(GlassIcons.Repeat, contentDescription = null, tint = colors.content, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.repeat_every_year), style = MaterialTheme.typography.titleSmall, color = colors.content)
            Text(
                stringResource(if (yearly) R.string.repeat_every_year_on else R.string.repeat_every_year_off),
                style = MaterialTheme.typography.bodySmall,
                color = colors.contentMuted,
            )
        }
        Spacer(Modifier.width(12.dp))
        GlassSwitch(checked = yearly, onCheckedChange = onYearly)
    }
}

@Composable
private fun DateRow(date: AlarmDate, today: LocalDate, actions: EditorActions) {
    val colors = glassColors
    val past = date is AlarmDate.Fixed && date.date.isBefore(today)
    Row(
        Modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // La pastilla «Cada año» va debajo de la fecha para que no se apriete en pantallas estrechas.
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(longDate(date), style = MaterialTheme.typography.bodyLarge, color = colors.content)
            if (past) {
                Text(stringResource(R.string.date_past), style = MaterialTheme.typography.bodySmall, color = colors.warning)
            }
            GlassChip(
                text = stringResource(R.string.every_year),
                selected = date is AlarmDate.Yearly,
                onClick = { actions.onToggleYearly(date) },
                icon = GlassIcons.Repeat,
            )
        }
        Spacer(Modifier.width(4.dp))
        GlassIconButton(
            icon = GlassIcons.Close,
            contentDescription = stringResource(R.string.remove_date, longDate(date)),
            onClick = { actions.onRemoveDate(date) },
            size = 36.dp,
        )
    }
}

@Composable
private fun LabelField(label: String, onLabel: (String) -> Unit) {
    val colors = glassColors
    BasicTextField(
        value = label,
        onValueChange = onLabel,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.content),
        cursorBrush = SolidColor(colors.content),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .glass(CircleShape)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                if (label.isEmpty()) {
                    Text(stringResource(R.string.label_hint), style = MaterialTheme.typography.bodyLarge, color = colors.contentMuted)
                }
                inner()
            }
        },
    )
}

@Composable
private fun Summary(state: EditorState, next: ZonedDateTime?, now: ZonedDateTime) {
    val colors = glassColors
    val message = when {
        state.mode == EditorMode.WEEKLY && state.weekDays.isEmpty() -> stringResource(R.string.pick_weekday)
        state.mode == EditorMode.DATES && state.dates.isEmpty() -> stringResource(R.string.pick_dates)
        next == null && state.mode == EditorMode.ONCE -> stringResource(R.string.once_in_past)
        next == null -> stringResource(R.string.dates_in_past)
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            GlassIcons.Alarm,
            contentDescription = null,
            tint = if (message == null) colors.content else colors.warning,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            message ?: nextRingText(next, now),
            style = MaterialTheme.typography.bodyMedium,
            color = if (message == null) colors.content else colors.warning,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = glassColors.content)
}

@Preview(widthDp = 400, heightDp = 1200)
@Composable
private fun EditorDatesPreview() {
    val today = LocalDate.now()
    UltimalarmTheme {
        AlarmEditorContent(
            state = EditorState(
                loaded = true,
                id = 1,
                time = LocalTime.of(7, 30),
                mode = EditorMode.DATES,
                dates = setOf(
                    AlarmDate.Fixed(today.plusDays(4)),
                    AlarmDate.Yearly(MonthDay.from(today.plusDays(9))),
                    AlarmDate.Fixed(today.plusDays(15)),
                ),
                label = "Cumpleaños",
            ),
            actions = EditorActions(),
        )
    }
}

@Preview(widthDp = 400, heightDp = 900)
@Composable
private fun EditorWeeklyPreview() {
    UltimalarmTheme {
        AlarmEditorContent(
            state = EditorState(loaded = true, time = LocalTime.of(6, 45), mode = EditorMode.WEEKLY, weekDays = Weekdays),
            actions = EditorActions(),
        )
    }
}
