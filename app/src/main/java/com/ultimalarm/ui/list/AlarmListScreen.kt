package com.ultimalarm.ui.list

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ultimalarm.R
import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmDate
import com.ultimalarm.core.AlarmSchedule
import com.ultimalarm.core.nextTrigger
import com.ultimalarm.ui.PermissionBanners
import com.ultimalarm.ui.UpdateBanner
import com.ultimalarm.ui.rememberUpdatePrompt
import com.ultimalarm.update.UpdateChecker
import com.ultimalarm.ui.TimeFormat
import com.ultimalarm.ui.glass.GlassBackground
import com.ultimalarm.ui.glass.GlassCard
import com.ultimalarm.ui.glass.GlassIconButton
import com.ultimalarm.ui.glass.GlassIcons
import com.ultimalarm.ui.glass.GlassSwitch
import com.ultimalarm.ui.glass.glass
import com.ultimalarm.ui.modeName
import com.ultimalarm.ui.nextRingText
import com.ultimalarm.ui.scheduleSummary
import com.ultimalarm.ui.theme.UltimalarmTheme
import com.ultimalarm.ui.theme.glassColors
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Pantalla principal: la lista de alarmas sobre el fondo de cristal. */
@Composable
fun AlarmListScreen(
    onAdd: () -> Unit,
    onEdit: (Alarm) -> Unit,
    viewModel: AlarmListViewModel = viewModel(factory = AlarmListViewModel.Factory),
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val updates = rememberUpdatePrompt()
    AlarmListContent(
        alarms,
        onAdd,
        onEdit,
        onToggle = viewModel::setEnabled,
        onCheckUpdates = if (UpdateChecker.enabled) updates::checkNow else null,
        checkingUpdates = updates.checking,
        banners = {
            UpdateBanner(updates)
            PermissionBanners()
        },
    )
}

/** Hora actual, que se actualiza al empezar cada minuto. */
@Composable
fun rememberNow(): ZonedDateTime {
    val now by produceState(ZonedDateTime.now()) {
        while (true) {
            val current = ZonedDateTime.now()
            value = current
            delay(ChronoUnit.MILLIS.between(current, current.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)) + 50)
        }
    }
    return now
}

@Composable
fun AlarmListContent(
    alarms: List<Alarm>,
    onAdd: () -> Unit,
    onEdit: (Alarm) -> Unit,
    onToggle: (Alarm, Boolean) -> Unit,
    now: ZonedDateTime = rememberNow(),
    /** Botón de buscar actualizaciones; null lo oculta (APK compilada fuera de GitHub). */
    onCheckUpdates: (() -> Unit)? = null,
    checkingUpdates: Boolean = false,
    /** Avisos que van entre la cabecera y las alarmas (los permisos que faltan). */
    banners: @Composable () -> Unit = {},
) {
    val colors = glassColors
    val bars = WindowInsets.systemBars.asPaddingValues()
    // La próxima vez de cada alarma se calcula una vez por minuto, no en cada recomposición.
    val triggers = remember(alarms, now) { alarms.associate { it.id to nextTrigger(it, now) } }
    val soonest = remember(triggers) { triggers.values.filterNotNull().minOrNull() }

    GlassBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = bars.calculateTopPadding() + 12.dp,
                bottom = bars.calculateBottomPadding() + 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                // Sin título: solo la próxima alarma, para dejar más sitio a la lista.
                Row(
                    Modifier.padding(start = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (soonest == null) stringResource(R.string.no_upcoming)
                        else nextRingText(soonest, now),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.contentMuted,
                        modifier = Modifier.weight(1f),
                    )
                    if (onCheckUpdates != null) {
                        GlassIconButton(
                            icon = GlassIcons.Refresh,
                            contentDescription = stringResource(R.string.update_check),
                            onClick = onCheckUpdates,
                            size = 40.dp,
                            enabled = !checkingUpdates,
                        )
                    }
                }
            }
            item(key = "banners") { banners() }
            if (alarms.isEmpty()) {
                item(key = "empty") { EmptyState(onAdd) }
            }
            items(alarms, key = { it.id }) { alarm ->
                AlarmCard(
                    alarm = alarm,
                    next = triggers[alarm.id],
                    now = now,
                    onClick = { onEdit(alarm) },
                    onToggle = { onToggle(alarm, it) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        GlassIconButton(
            icon = GlassIcons.Add,
            contentDescription = stringResource(R.string.add_alarm),
            onClick = onAdd,
            accent = true,
            size = 68.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(24.dp),
        )
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    val colors = glassColors
    GlassCard(Modifier.fillMaxWidth().padding(top = 40.dp), onClick = onAdd, contentPadding = 32.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(72.dp).glass(CircleShape), contentAlignment = Alignment.Center) {
                Icon(GlassIcons.Alarm, contentDescription = null, tint = colors.content, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.no_alarms), style = MaterialTheme.typography.titleLarge, color = colors.content)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.no_alarms_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.contentMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: Alarm,
    next: ZonedDateTime?,
    now: ZonedDateTime,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = glassColors
    GlassCard(modifier.fillMaxWidth().animateContentSize(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).alpha(if (alarm.enabled) 1f else 0.5f)) {
                if (alarm.label.isNotBlank()) {
                    Text(
                        alarm.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    alarm.time.format(TimeFormat),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.content,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        modeName(alarm.schedule),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.content,
                        modifier = Modifier.glass(CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        scheduleSummary(alarm.schedule),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.contentMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (alarm.enabled) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        nextRingText(next, now),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (next == null) colors.warning else colors.contentMuted,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            GlassSwitch(checked = alarm.enabled, onCheckedChange = onToggle)
        }
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun AlarmListPreview() {
    val today = LocalDate.now()
    UltimalarmTheme {
        AlarmListContent(
            alarms = listOf(
                Alarm(1, LocalTime.of(6, 45), AlarmSchedule.Weekly(DayOfWeek.entries.take(5).toSet()), "Trabajo"),
                Alarm(2, LocalTime.of(9, 30), AlarmSchedule.Once(today.plusDays(3))),
                Alarm(
                    3,
                    LocalTime.of(8, 0),
                    AlarmSchedule.SpecificDates(
                        setOf(AlarmDate.Yearly(MonthDay.of(3, 10)), AlarmDate.Fixed(LocalDate.of(today.year + 1, 8, 27))),
                    ),
                    "Cumpleaños",
                ),
                Alarm(4, LocalTime.of(22, 15), AlarmSchedule.Weekly(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)), enabled = false),
            ),
            onAdd = {},
            onEdit = {},
            onToggle = { _, _ -> },
        )
    }
}
