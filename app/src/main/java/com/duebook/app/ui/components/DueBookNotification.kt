package com.duebook.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duebook.app.ui.theme.DarkBrandPrimary
import com.duebook.app.ui.theme.DarkErrorCoral
import com.duebook.app.ui.theme.DarkPaidGreen
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.DueBookMotion
import com.duebook.app.ui.theme.GoldHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

enum class NotificationTone {
    Success,
    Info,
    Warning,
    Error
}

data class DueBookNotification(
    val id: Long,
    val message: String,
    val tone: NotificationTone = NotificationTone.Info,
    val durationMillis: Long = DEFAULT_DURATION_MILLIS
) {
    companion object {
        const val DEFAULT_DURATION_MILLIS = 2600L
        const val ERROR_DURATION_MILLIS = 3600L
    }
}

/**
 * Single app-wide notification bus rendered above navigation so messages survive
 * screen transitions (e.g. creating an account and navigating straight into it).
 */
class DueBookNotifier {
    private val idCounter = AtomicLong(0L)
    private val _current = MutableStateFlow<DueBookNotification?>(null)
    val current: StateFlow<DueBookNotification?> = _current.asStateFlow()

    fun show(
        message: String,
        tone: NotificationTone = NotificationTone.Info,
        durationMillis: Long = if (tone == NotificationTone.Error) {
            DueBookNotification.ERROR_DURATION_MILLIS
        } else {
            DueBookNotification.DEFAULT_DURATION_MILLIS
        }
    ) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        _current.value = DueBookNotification(
            id = idCounter.incrementAndGet(),
            message = clean,
            tone = tone,
            durationMillis = durationMillis
        )
    }

    fun success(message: String) = show(message, NotificationTone.Success)
    fun info(message: String) = show(message, NotificationTone.Info)
    fun warning(message: String) = show(message, NotificationTone.Warning)
    fun error(message: String) = show(message, NotificationTone.Error)

    fun dismiss(id: Long? = null) {
        val active = _current.value ?: return
        if (id == null || active.id == id) {
            _current.value = null
        }
    }

    companion object {
        val shared: DueBookNotifier = DueBookNotifier()
    }
}

/**
 * Top-aligned Dynamic Pill Bubble notification host.
 * Expands smoothly from the top center, auto-shrinks after its duration,
 * and supports swipe-up or tap to dismiss immediately.
 */
@Composable
fun DueBookNotificationHost(
    modifier: Modifier = Modifier,
    notifier: DueBookNotifier = DueBookNotifier.shared
) {
    val active by notifier.current.collectAsStateWithLifecycle()
    var lastShown by remember { mutableStateOf<DueBookNotification?>(null) }

    LaunchedEffect(active) {
        if (active != null) {
            lastShown = active
        }
    }

    val dragOffsetY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(LocalDensity.current) { 28.dp.toPx() }
    val maxDownRubberPx = with(LocalDensity.current) { 10.dp.toPx() }

    LaunchedEffect(active?.id) {
        dragOffsetY.snapTo(0f)
        val item = active ?: return@LaunchedEffect
        delay(item.durationMillis)
        notifier.dismiss(item.id)
    }

    val scheme = MaterialTheme.colorScheme
    val displayItem = active ?: lastShown

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
    ) {
        AnimatedVisibility(
            visible = active != null && displayItem != null,
            enter = fadeIn(
                tween(
                    durationMillis = DueBookMotion.NOTIF_ENTER_FADE_MS,
                    easing = FastOutSlowInEasing
                )
            ) +
                scaleIn(
                    initialScale = 0.70f,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessLow
                    )
                ) +
                expandHorizontally(
                    expandFrom = Alignment.CenterHorizontally,
                    animationSpec = tween(
                        durationMillis = DueBookMotion.NOTIF_ENTER_DURATION_MS,
                        easing = FastOutSlowInEasing
                    )
                ) +
                slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = tween(
                        durationMillis = DueBookMotion.NOTIF_ENTER_DURATION_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
            exit = fadeOut(
                tween(
                    durationMillis = DueBookMotion.NOTIF_EXIT_FADE_MS,
                    delayMillis = DueBookMotion.NOTIF_EXIT_FADE_DELAY_MS,
                    easing = FastOutLinearInEasing
                )
            ) +
                scaleOut(
                    targetScale = 0.72f,
                    animationSpec = tween(
                        durationMillis = DueBookMotion.NOTIF_EXIT_DURATION_MS,
                        easing = FastOutLinearInEasing
                    )
                ) +
                shrinkHorizontally(
                    shrinkTowards = Alignment.CenterHorizontally,
                    animationSpec = tween(
                        durationMillis = DueBookMotion.NOTIF_EXIT_DURATION_MS,
                        easing = FastOutLinearInEasing
                    )
                ) +
                slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = tween(
                        durationMillis = DueBookMotion.NOTIF_EXIT_DURATION_MS,
                        easing = FastOutLinearInEasing
                    )
                )
        ) {
            val item = displayItem ?: return@AnimatedVisibility
            val (icon, accentColor) = notificationVisuals(item.tone)
            val bubbleShape = RoundedCornerShape(DueBookDimens.RadiusSheet)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                    .widthIn(max = 360.dp)
                    .shadow(12.dp, bubbleShape)
                    .clip(bubbleShape)
                    .background(scheme.inverseSurface)
                    .border(1.dp, accentColor.copy(alpha = 0.34f), bubbleShape)
                    .pointerInput(item.id) {
                        var currentDragY = 0f
                        detectVerticalDragGestures(
                            onDragStart = { currentDragY = dragOffsetY.value },
                            onDragEnd = {
                                if (currentDragY <= -dismissThresholdPx) {
                                    notifier.dismiss(item.id)
                                } else {
                                    currentDragY = 0f
                                    scope.launch {
                                        dragOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.72f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                currentDragY = 0f
                                scope.launch {
                                    dragOffsetY.animateTo(0f)
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                currentDragY = (currentDragY + dragAmount)
                                    .coerceAtMost(maxDownRubberPx)
                                val target = currentDragY
                                scope.launch { dragOffsetY.snapTo(target) }
                            }
                        )
                    }
                    .pressBounceClickable(scaleDown = 0.96f) {
                        notifier.dismiss(item.id)
                    }
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(DueBookDimens.IconSmall)
                    )
                }

                AnimatedContent(
                    targetState = item.message,
                    transitionSpec = {
                        fadeIn(tween(DueBookMotion.NOTIF_TEXT_ENTER_MS)) togetherWith
                            fadeOut(tween(DueBookMotion.NOTIF_TEXT_EXIT_MS))
                    },
                    label = "bubble_message"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = scheme.inverseOnSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }
    }
}

private fun notificationVisuals(tone: NotificationTone): Pair<ImageVector, androidx.compose.ui.graphics.Color> =
    when (tone) {
        NotificationTone.Success -> AppIcons.CheckCircle to DarkPaidGreen
        NotificationTone.Info -> AppIcons.Check to DarkBrandPrimary
        NotificationTone.Warning -> AppIcons.Clock to GoldHighlight
        NotificationTone.Error -> AppIcons.Close to DarkErrorCoral
    }
