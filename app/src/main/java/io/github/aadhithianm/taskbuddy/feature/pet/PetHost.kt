package io.github.aadhithianm.taskbuddy.feature.pet

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.rive.runtime.kotlin.RiveAnimationView
import app.rive.runtime.kotlin.core.Fit
import io.github.aadhithianm.taskbuddy.R
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddySpacing
import io.github.aadhithianm.taskbuddy.core.designsystem.TaskBuddyThemeTokens
import io.github.aadhithianm.taskbuddy.engine.PetEmotion
import java.io.IOException

enum class PetReactionType(val riveTriggerName: String) {
    TAP("tap"),
    LONG_PRESS("longPress"),
    CELEBRATE("celebrate"),
}

data class PetReactionSignal(
    val type: PetReactionType,
    val id: Long,
)

@Immutable
data class PetHostState(
    val petName: String,
    val species: String,
    val emotion: PetEmotion,
    val rivAssetPath: String?,
    val reactionSignal: PetReactionSignal? = null,
    val isTalking: Boolean = false,
)

private object RiveContract {
    const val ARTBOARD_PET = "Pet"
    const val STATE_MACHINE_MAIN = "Main"
    const val INPUT_MOOD = "mood"
    const val INPUT_TALKING = "talking"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PetHost(
    state: PetHostState,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = TaskBuddyThemeTokens.reduceMotion
    val emotionLabel = stringResource(state.emotion.labelRes())
    val a11yDescription = stringResource(R.string.a11y_pet_host, state.petName, emotionLabel)
    val rivBytes = remember(context, state.rivAssetPath) {
        loadRiveAssetBytes(context, state.rivAssetPath)
    }
    val isLifecycleActive = rememberLifecycleActive()

    Box(
        modifier = modifier
            .sizeIn(minWidth = TaskBuddySpacing.TouchTargetMin, minHeight = TaskBuddySpacing.TouchTargetMin)
            .size(size)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.a11y_pet_tap_action),
                onLongClickLabel = stringResource(R.string.a11y_pet_long_press_action),
                onClick = onTap,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                },
            )
            .semantics {
                contentDescription = a11yDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (rivBytes != null) {
            RivePetCanvas(
                bytes = rivBytes,
                state = state,
                shouldAnimate = isLifecycleActive && !reduceMotion,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            PlushFallbackPet(
                state = state,
                shouldAnimate = isLifecycleActive && !reduceMotion,
                reduceMotion = reduceMotion,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun rememberLifecycleActive(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleActive by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isLifecycleActive = true
                Lifecycle.Event.ON_STOP -> isLifecycleActive = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return isLifecycleActive
}

@Composable
private fun RivePetCanvas(
    bytes: ByteArray,
    state: PetHostState,
    shouldAnimate: Boolean,
    modifier: Modifier = Modifier,
) {
    var lastFiredReactionId by remember { mutableStateOf<Long?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            RiveAnimationView(viewContext).apply {
                setRiveBytes(
                    bytes = bytes,
                    artboardName = RiveContract.ARTBOARD_PET,
                    stateMachineName = RiveContract.STATE_MACHINE_MAIN,
                    autoplay = shouldAnimate,
                    fit = Fit.CONTAIN,
                )
            }
        },
        update = { view ->
            if (shouldAnimate) view.play() else view.pause()
            runCatching {
                view.setNumberState(
                    stateMachineName = RiveContract.STATE_MACHINE_MAIN,
                    inputName = RiveContract.INPUT_MOOD,
                    value = state.emotion.riveIndex.toFloat(),
                )
                view.setBooleanState(
                    stateMachineName = RiveContract.STATE_MACHINE_MAIN,
                    inputName = RiveContract.INPUT_TALKING,
                    value = state.isTalking,
                )
                val reaction = state.reactionSignal
                if (reaction != null && reaction.id != lastFiredReactionId) {
                    lastFiredReactionId = reaction.id
                    view.fireState(
                        stateMachineName = RiveContract.STATE_MACHINE_MAIN,
                        inputName = reaction.type.riveTriggerName,
                    )
                }
            }
        },
    )
}

private fun loadRiveAssetBytes(context: Context, rivAssetPath: String?): ByteArray? {
    if (rivAssetPath.isNullOrBlank()) return null
    return try {
        context.assets.open(rivAssetPath).use { it.readBytes() }
    } catch (_: IOException) {
        null
    }
}

@StringRes
fun PetEmotion.labelRes(): Int = when (this) {
    PetEmotion.IDLE -> R.string.pet_emotion_idle
    PetEmotion.HAPPY -> R.string.pet_emotion_happy
    PetEmotion.EXCITED -> R.string.pet_emotion_excited
    PetEmotion.PROUD -> R.string.pet_emotion_proud
    PetEmotion.SLEEPY -> R.string.pet_emotion_sleepy
    PetEmotion.WORRIED -> R.string.pet_emotion_worried
    PetEmotion.SAD -> R.string.pet_emotion_sad
    PetEmotion.CHEERING_ON -> R.string.pet_emotion_cheering_on
}
