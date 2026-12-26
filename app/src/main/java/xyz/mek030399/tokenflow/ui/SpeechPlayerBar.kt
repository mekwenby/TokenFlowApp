package xyz.mek030399.tokenflow.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToLong
import xyz.mek030399.tokenflow.R

private val speeds = listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

private fun speedLabel(speed: Float) = speed.toString().removeSuffix(".0") + "×"

private fun speechTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1_000
    val minutes = seconds / 60
    val hour = if (minutes >= 60) "${minutes / 60}:" else ""
    return hour + (minutes % 60).toString().padStart(if (hour.isEmpty()) 1 else 2, '0') +
        ":" + (seconds % 60).toString().padStart(2, '0')
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpeechPlayerBar(
    state: SpeechSessionState,
    actions: SpeechActions,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    if (compact) {
        CompactPlayerBar(state, actions, modifier)
        return
    }
    var showSegments by remember(state.messageId) { mutableStateOf(false) }
    val failed = state.phase == SpeechPhase.FAILED
    var scrub by remember(state.messageId, state.index, failed) { mutableStateOf<Float?>(null) }
    val segment = state.segments.getOrNull(state.index)
    val duration = segment?.durationMs ?: 0L
    val position = scrub?.let { (it * duration).roundToLong() } ?: state.positionMs
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag(UiTestTags.SPEECH_CONTROLS),
            color = colors.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            BoxWithConstraints(Modifier.padding(horizontal = 8.dp, vertical = 6.dp).animateContentSize(tween(220))) {
                val wide = maxWidth >= 530.dp
                val progress: @Composable (Modifier) -> Unit = { bounds ->
                    if (failed) {
                        FlowRow(bounds, horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                            TextButton(onClick = actions::retry, modifier = Modifier.heightIn(min = 48.dp).testTag("speech_retry")) {
                                Text(stringResource(R.string.retry))
                            }
                            if (state.index < state.segments.lastIndex) {
                                TextButton(onClick = actions::skip, modifier = Modifier.heightIn(min = 48.dp).testTag("speech_skip")) {
                                    Text(stringResource(R.string.speech_skip))
                                }
                            }
                        }
                    } else key(state.messageId, state.index) {
                        val seekLabel = stringResource(R.string.speech_seek)
                        val partTime = stringResource(R.string.speech_time_segment, speechTime(position), speechTime(duration))
                        val interactions = remember { MutableInteractionSource() }
                        Slider(
                            value = scrub ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                            onValueChange = { scrub = it },
                            onValueChangeFinished = {
                                val fraction = scrub
                                scrub = null
                                if (fraction != null && duration > 0) actions.seek((fraction * duration).roundToLong())
                            },
                            enabled = duration > 0,
                            interactionSource = interactions,
                            // Material3 measures its pointer input against the thumb/track, inside the outer modifier.
                            thumb = {
                                Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                                    SliderDefaults.Thumb(interactionSource = interactions, enabled = duration > 0)
                                }
                            },
                            modifier = bounds.height(48.dp).testTag("speech_seek").semantics {
                                contentDescription = seekLabel
                                if (duration > 0) stateDescription = partTime
                            },
                        )
                    }
                }
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (wide) SegmentButton(state) { showSegments = true }
                        ReadingStatus(state, position, Modifier.weight(1f).padding(horizontal = 6.dp))
                    }
                    if (failed) state.error?.let {
                        Text(it.resolve(), Modifier.padding(horizontal = 6.dp), color = colors.error,
                            style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!wide) SegmentButton(state) { showSegments = true }
                        progress(Modifier.weight(1f).padding(horizontal = 6.dp))
                        if (wide) TransportControls(state, actions, Modifier.width(288.dp))
                    }
                    if (!wide) TransportControls(state, actions, Modifier.fillMaxWidth())
                }
            }
        }
    }
    if (showSegments && state.segments.isNotEmpty()) {
        SegmentPanel(state, onDismiss = { showSegments = false }) { index ->
            showSegments = false
            actions.jump(index)
        }
    }
}

@Composable
private fun ReadingStatus(state: SpeechSessionState, position: Long, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val segments = state.segments
    val partDuration = segments.getOrNull(state.index)?.durationMs ?: 0L
    val total = remember(segments) {
        if (segments.all { it.durationMs > 0 }) segments.sumOf { it.durationMs } else 0L
    }
    val elapsedBefore = remember(segments, state.index, total) {
        if (total > 0) segments.take(state.index.coerceAtLeast(0)).sumOf { it.durationMs } else 0L
    }
    val stamp = when {
        total > 0 -> stringResource(R.string.speech_time_total, speechTime((elapsedBefore + position).coerceAtMost(total)), speechTime(total))
        partDuration > 0 -> stringResource(R.string.speech_time_segment, speechTime(position), speechTime(partDuration))
        segments.isNotEmpty() -> stringResource(R.string.speech_ready_count, segments.count { it.status == SpeechSegmentStatus.READY }, segments.size)
        else -> null
    }
    val failed = state.phase == SpeechPhase.FAILED
    val tint by animateColorAsState(if (failed) colors.error else colors.primary, tween(160), label = "speechStatus")
    FlowRow(
        modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (state.phase == SpeechPhase.PREPARING || state.phase == SpeechPhase.BUFFERING) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(if (failed) Icons.Outlined.ErrorOutline else Icons.Outlined.GraphicEq, null, Modifier.size(18.dp), tint = tint)
            }
            val label = when (state.phase) {
                SpeechPhase.IDLE, SpeechPhase.PREPARING -> stringResource(R.string.speech_loading_first)
                SpeechPhase.BUFFERING -> stringResource(R.string.speech_waiting)
                SpeechPhase.PLAYING -> stringResource(R.string.playing_speech)
                SpeechPhase.PAUSED -> stringResource(R.string.speech_paused)
                SpeechPhase.ENDED -> stringResource(R.string.speech_ended)
                SpeechPhase.FAILED -> if (segments.isEmpty()) stringResource(R.string.speech_unavailable)
                    else stringResource(R.string.speech_failed, state.index + 1)
            }
            Text(label, color = tint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        if (stamp != null) Text(
            stamp, Modifier.testTag("speech_time"), color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun SegmentButton(state: SpeechSessionState, onClick: () -> Unit) {
    val count = state.segments.size
    val current = (state.index + 1).coerceIn(0, count)
    val label = stringResource(R.string.speech_segments)
    val part = stringResource(R.string.speech_segment_number, current, count)
    TextButton(
        onClick = onClick,
        enabled = count > 0,
        modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp, max = 132.dp)
            .testTag("speech_segments").semantics { contentDescription = label; stateDescription = part },
        contentPadding = PaddingValues(horizontal = 6.dp),
    ) {
        Icon(Icons.AutoMirrored.Outlined.List, null, Modifier.size(20.dp))
        if (count > 0) {
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.speech_segment_label, current, count),
                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TransportControls(state: SpeechSessionState, actions: SpeechActions, modifier: Modifier) {
    var speedMenu by remember(state.messageId) { mutableStateOf(false) }
    val speed = speedLabel(state.speed)
    val speedDescription = stringResource(R.string.speech_speed, speed)
    val button = Modifier.size(48.dp)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            TextButton(
                onClick = { speedMenu = true },
                modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                    .testTag("speech_speed").semantics { contentDescription = speedDescription },
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) { Text(speed, maxLines = 1, style = MaterialTheme.typography.labelLarge) }
            DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                speeds.forEach { rate ->
                    DropdownMenuItem(
                        text = { Text(speedLabel(rate)) },
                        leadingIcon = if (state.speed == rate) {
                            { Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary) }
                        } else null,
                        modifier = Modifier.testTag("speech_speed_$rate"),
                        onClick = { speedMenu = false; actions.setSpeed(rate) },
                    )
                }
            }
        }
        IconButton(onClick = { actions.jump(state.index - 1) }, enabled = state.index > 0,
            modifier = button.testTag("speech_previous")) {
            Icon(Icons.Outlined.SkipPrevious, stringResource(R.string.speech_previous))
        }
        SpeechToggle(state, actions)
        IconButton(onClick = { actions.jump(state.index + 1) }, enabled = state.index < state.segments.lastIndex,
            modifier = button.testTag("speech_next")) {
            Icon(Icons.Outlined.SkipNext, stringResource(R.string.speech_next))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            IconButton(onClick = actions::stop, modifier = button.testTag("speech_stop")) {
                Icon(Icons.Outlined.Stop, stringResource(R.string.speech_stop))
            }
        }
    }
}

@Composable
private fun SpeechToggle(state: SpeechSessionState, actions: SpeechActions) {
    val toggle = when {
        state.phase == SpeechPhase.ENDED -> R.string.speech_replay
        state.wantsPlay -> R.string.pause_speech
        else -> R.string.play_speech
    }
    val description = stringResource(toggle)
    FilledIconButton(
        onClick = actions::toggle, enabled = state.phase != SpeechPhase.FAILED,
        modifier = Modifier.size(48.dp).testTag("speech_toggle").semantics { contentDescription = description },
    ) {
        Crossfade(toggle, animationSpec = tween(160), label = "speechToggle") {
            Icon(when (it) {
                R.string.speech_replay -> Icons.Outlined.Replay
                R.string.pause_speech -> Icons.Outlined.Pause
                else -> Icons.Outlined.PlayArrow
            }, null)
        }
    }
}

@Composable
private fun CompactPlayerBar(state: SpeechSessionState, actions: SpeechActions, modifier: Modifier) {
    var details by remember(state.messageId) { mutableStateOf(false) }
    var segments by remember(state.messageId) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().testTag(UiTestTags.SPEECH_CONTROLS),
            color = colors.surfaceContainerLow, shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp)) {
                val button = Modifier.size(48.dp)
                val showDetails = maxWidth >= 144.dp
                val showSegments = maxWidth >= 192.dp
                val showNavigation = maxWidth >= 288.dp
                val showLabel = maxWidth >= 388.dp
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    if (showDetails) {
                        val expand = stringResource(R.string.speech_expand_controls)
                        TextButton(
                            onClick = { details = true },
                            modifier = Modifier.height(48.dp).width(if (showLabel) 124.dp else 48.dp).testTag("speech_expand")
                                .semantics { contentDescription = expand },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Icon(Icons.Outlined.ExpandLess, null)
                            if (showLabel) Text(speedLabel(state.speed), Modifier.widthIn(max = 84.dp),
                                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (showSegments) {
                        val part = stringResource(R.string.speech_segment_number, state.index + 1, state.segments.size)
                        IconButton(onClick = { segments = true }, enabled = state.segments.isNotEmpty(),
                            modifier = button.testTag("speech_segments").semantics { stateDescription = part }) {
                            Icon(Icons.AutoMirrored.Outlined.List, stringResource(R.string.speech_segments))
                        }
                    }
                    if (showNavigation) IconButton(
                        onClick = { actions.jump(state.index - 1) }, enabled = state.index > 0,
                        modifier = button.testTag("speech_previous"),
                    ) { Icon(Icons.Outlined.SkipPrevious, stringResource(R.string.speech_previous)) }
                    if (state.phase == SpeechPhase.FAILED) {
                        FilledIconButton(onClick = actions::retry, modifier = button.testTag("speech_retry")) {
                            Icon(Icons.Outlined.Replay, stringResource(R.string.retry))
                        }
                    } else SpeechToggle(state, actions)
                    if (showNavigation) IconButton(
                        onClick = { actions.jump(state.index + 1) }, enabled = state.index < state.segments.lastIndex,
                        modifier = button.testTag("speech_next"),
                    ) { Icon(Icons.Outlined.SkipNext, stringResource(R.string.speech_next)) }
                    IconButton(onClick = actions::stop, modifier = button.testTag("speech_stop")) {
                        Icon(Icons.Outlined.Stop, stringResource(R.string.speech_stop))
                    }
                }
            }
        }
    }
    if (details) Dialog(
        onDismissRequest = { details = false }, properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.padding(8.dp).widthIn(max = 760.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.speech_controls_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { details = false }, modifier = Modifier.size(48.dp).testTag("speech_collapse")) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.close))
                    }
                }
                SpeechPlayerBar(state, actions)
            }
        }
    }
    if (segments && state.segments.isNotEmpty()) SegmentPanel(state, { segments = false }) { index ->
        segments = false
        actions.jump(index)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SegmentPanel(state: SpeechSessionState, onDismiss: () -> Unit, onJump: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    // A sheet has its own window. Resolve its strings with the locale of the initiating chat.
    val strings = LocalResources.current
    val list = rememberLazyListState(state.index.coerceIn(state.segments.indices))
    LaunchedEffect(state.index) {
        if (state.index in state.segments.indices && list.layoutInfo.visibleItemsInfo.none { it.index == state.index }) {
            list.scrollToItem(state.index)
        }
    }
    val panel: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().heightIn(max = 640.dp).padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.getString(R.string.speech_segments), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onDismiss, Modifier.size(48.dp)) { Icon(Icons.Outlined.Close, strings.getString(R.string.close)) }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).selectableGroup().testTag("speech_segment_list"),
                state = list, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(state.segments, key = { index, _ -> index }) { index, segment ->
                    val selected = index == state.index
                    val fill by animateColorAsState(
                        if (selected) colors.primaryContainer else colors.surfaceContainerLow, tween(160), label = "speechRow",
                    )
                    val textColor = if (selected) colors.onPrimaryContainer else colors.onSurface
                    Surface(shape = MaterialTheme.shapes.medium, color = fill) {
                        Column(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("speech_segment_$index")
                                .selectable(selected, role = Role.RadioButton) { onJump(index) }.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (selected) Icon(Icons.Outlined.GraphicEq, null, Modifier.size(18.dp), tint = textColor)
                                Text(strings.getString(R.string.speech_segment_label, index + 1, state.segments.size),
                                    color = textColor, style = MaterialTheme.typography.labelMedium)
                                val statusLabel = when (segment.status) {
                                    SpeechSegmentStatus.PENDING -> R.string.speech_pending
                                    SpeechSegmentStatus.LOADING -> R.string.speech_synthesizing
                                    SpeechSegmentStatus.READY -> R.string.speech_cached
                                    SpeechSegmentStatus.FAILED -> R.string.speech_unavailable
                                }
                                Text(strings.getString(statusLabel), style = MaterialTheme.typography.labelMedium,
                                    color = if (segment.status == SpeechSegmentStatus.FAILED) colors.error else textColor)
                                if (segment.durationMs > 0) Text(speechTime(segment.durationMs), color = textColor,
                                    style = MaterialTheme.typography.labelMedium)
                            }
                            Text(segment.text, color = textColor, style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
    if (LocalWindowInfo.current.containerSize.width < with(LocalDensity.current) { 600.dp.roundToPx() }) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surfaceContainerLowest,
        ) { panel() }
    } else {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                Modifier.padding(24.dp).widthIn(max = 520.dp), shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerLowest,
            ) { panel() }
        }
    }
}
