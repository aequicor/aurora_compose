package ru.aequicor.uikit.pages.ai_chat.work_history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import ru.aequicor.getPlatform
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.chat.ChatIcon
import ru.aequicor.uikit.components.AuroraTooltip
import ru.aequicor.uikit.icons.AuroraIcons
import ru.aequicor.uikit.motion.streamReduced
import ru.aequicor.uikit.primitives.auroraClickable
import ru.aequicor.uikit.theme.Aurora
import ru.aequicor.uikit.tokens.AuroraStrings as S

/** The clock belongs only to the sandbox. Playback never dispatches a recorded command. */
internal class NotesPlayback(val total: Int) {
    var position by mutableIntStateOf(0)
        private set
    var elapsed by mutableIntStateOf(0)
        private set
    var playing by mutableStateOf(false)
        private set
    var speed by mutableIntStateOf(1)
        private set
    var finished by mutableStateOf(false)
        private set
    private var showWhole by mutableStateOf(false)
    var epoch by mutableIntStateOf(0)
        private set

    fun toggle() {
        if (finished) restart() else playing = !playing
    }

    fun pause() { playing = false }

    fun restart() {
        showWhole = false
        position = 0
        elapsed = 0
        finished = false
        epoch++
        playing = true
    }

    fun next() {
        if (position == total) finish() else {
            showWhole = !playing
            position++
            elapsed = 0
        }
    }

    fun finish() {
        position = total
        elapsed = 0
        playing = false
        finished = true
    }

    fun cycleSpeed() { speed = if (speed >= 4) 1 else speed * 2 }

    internal fun advance(milliseconds: Int, duration: Int) {
        if (!playing) return
        elapsed += milliseconds
        if (elapsed >= duration) next()
    }

    fun frame(run: NotesRun, reduced: Boolean): NotesFrame {
        val visible = when {
            finished || reduced || showWhole || position == 0 -> 1f
            else -> (elapsed / (run.duration(position) * .83f)).coerceIn(.04f, 1f)
        }
        return run.frame(position, visible)
    }
}

@Composable
internal fun rememberNotesPlayback(run: NotesRun): NotesPlayback {
    val player = remember(run.total) { NotesPlayback(run.total) }
    val latest by rememberUpdatedState(run)
    val reduced = streamReduced()
    LaunchedEffect(player, player.playing, player.epoch, player.speed, reduced) {
        while (player.playing) {
            val at = player.position
            val duration = latest.duration(at)
            // Only text-bearing events need intermediate revisions.
            val quantum = if (reduced || !latest.streams(at)) duration else 90
            val tick = minOf(quantum, duration - player.elapsed).coerceAtLeast(1)
            delay((tick / player.speed).coerceAtLeast(1).toLong())
            if (at == player.position) player.advance(tick, duration)
        }
    }
    return player
}

private fun controlIcon(name: String, path: String) =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(PathParser().parsePathString(path).toNodes(), fill = SolidColor(androidx.compose.ui.graphics.Color.Black))
        .build()

private val pauseIcon by lazy { controlIcon("Pause", "M6 5h4v14H6z M14 5h4v14h-4z") }
private val finishIcon by lazy { controlIcon("Finish", "M5 5l10 7-10 7z M16 5h3v14h-3z") }

/** Fixed-size controls allow pausing mid-call without chasing a moving target. */
@Composable
internal fun NotesControls(
    player: NotesPlayback,
    run: NotesRun,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    canSeek: Boolean = enabled,
    onStart: () -> Unit = player::toggle,
) {
    val colors = Aurora.colors
    val space = Aurora.spacing
    val label = when {
        player.finished -> S.NotesRestart.text
        player.playing -> S.NotesPause.text
        player.position > 0 || player.elapsed > 0 -> S.NotesContinue.text
        else -> S.NotesPlay.text
    }
    val icon = when {
        player.finished -> AuroraIcons.Replay
        player.playing -> pauseIcon
        else -> AuroraIcons.Play
    }
    val speed = "${player.speed}×"
    val speedLabel = S.NotesSpeed.text
    val stage = run.heading(player.position)
    val target = if (getPlatform().usesTouchLayout) 44.dp else 36.dp
    Row(modifier.fillMaxWidth().testTag("notes-controls")
        .clip(Aurora.shapes.medium)
        .background(colors.surfaceContainer)
        .drawBehind {
            val end = if (player.finished) size.width else size.width * player.position / player.total
            val y = size.height - 1.dp.toPx()
            drawLine(colors.primary, Offset(0f, y), Offset(end, y), strokeWidth = 2.dp.toPx())
        }
        .padding(horizontal = space.extraSmall, vertical = space.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.extraSmall)) {
        AuroraTooltip(label) {
            ChatIcon(icon, label, Modifier.testTag("notes-play"), size = target, primary = true,
                enabled = enabled, onClick = onStart)
        }
        val next = S.NotesNext.text
        AuroraTooltip(next) {
            ChatIcon(AuroraIcons.ChevronRight, next, Modifier.testTag("notes-next"),
                enabled = canSeek && !player.finished, size = target, onClick = player::next)
        }
        val finish = S.NotesFinish.text
        AuroraTooltip(finish) {
            ChatIcon(finishIcon, finish, Modifier.testTag("notes-finish"),
                enabled = canSeek && !player.finished, size = target, onClick = player::finish)
        }
        val shape = Aurora.shapes.small
        Box(Modifier.width(maxOf(42.dp, target)).height(target).clip(shape).testTag("notes-speed")
            .semantics { contentDescription = speedLabel; stateDescription = speed }
            .auroraClickable(shape, enabled = enabled) { player.cycleSpeed() },
            contentAlignment = Alignment.Center) {
            Text(speed, color = colors.textPrimary, style = Aurora.typography.label)
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            if (maxWidth >= 132.dp) {
                Text(stage, Modifier.padding(horizontal = space.small), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, color = colors.textPrimary, style = Aurora.typography.label)
            }
        }
        Text("${minOf(player.position + 1, player.total)} / ${player.total}",
            Modifier.testTag("notes-progress").semantics { stateDescription = stage }.padding(end = space.extraSmall),
            color = colors.textSecondary, style = Aurora.typography.caption)
    }
}
