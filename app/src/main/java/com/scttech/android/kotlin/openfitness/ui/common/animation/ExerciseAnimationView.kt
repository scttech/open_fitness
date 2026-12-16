package com.scttech.android.kotlin.openfitness.ui.common.animation

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.view.MotionEvent
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlinx.coroutines.CoroutineDispatcher

private const val TAG = "ExerciseAnimation"
internal const val EXERCISE_ANIMATION_ASSET = "exercises/exercise_animations.glb"
internal const val EXERCISE_ANIMATION_ASSET_FEMALE = "exercises/exercise_animations_female.glb"

/** Each body is a self-contained GLB (mesh, skeleton, props and every clip): Filament plays a clip only on its own asset. */
internal val ModelGender.animationAsset: String
    get() = when (this) {
        ModelGender.MALE -> EXERCISE_ANIMATION_ASSET
        ModelGender.FEMALE -> EXERCISE_ANIMATION_ASSET_FEMALE
    }

/**
 * A looping 3D demonstration of one exercise. The caller decides the size (the figure is framed to
 * fit any shape from wide to square, so it only needs a bounded width and height). Drag sideways to look around the figure, tap to pause,
 * and tap the speed chip in the corner to play it slower or faster.
 * Switching [animationName] reuses the loaded model, so a timer can change clips without a reload; changing
 * the body in settings loads the other model.
 * Draws nothing if the clip is missing from the bundled file.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun ExerciseAnimationView(
    animationName: String,
    modifier: Modifier,
    contentDescription: String = stringResource(R.string.animated_demonstration),
) {
    val context = LocalContext.current
    val appearance: FigureAppearanceViewModel = hiltViewModel()
    val gender by appearance.modelGender.collectAsStateWithLifecycle()
    val skinTone by appearance.skinTone.collectAsStateWithLifecycle()
    val model by produceState<ByteBuffer?>(initialValue = null, gender) {
        value = null // drop the old body's player before reading the new file
        value = gender?.let { loadModel(context, it.animationAsset) }
    }
    var failed by remember { mutableStateOf(false) }
    val current = rememberPlayer(model, onFailure = { failed = true })
    LaunchedEffect(current, skinTone) { current?.setSkinTone(skinTone) }
    val speed by appearance.speed.collectAsStateWithLifecycle()
    val speedDescription = stringResource(R.string.playback_speed, speed.label)
    LaunchedEffect(current, speed) { current?.setSpeed(speed.multiplier) }
    var clipFound by remember { mutableStateOf(true) }
    var rendered by remember(current) { mutableStateOf(false) }
    DisposableEffect(current) {
        current?.onFirstFrame = { rendered = true }
        onDispose { current?.onFirstFrame = null }
    }
    LaunchedEffect(current, animationName) {
        if (current != null) clipFound = current.play(animationName)
    }

    PlayWhileStarted(current)

    if (failed || !clipFound) return

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        // Keyed so switching bodies builds a fresh TextureView for the new player instead of reusing the old one.
        if (current != null) key(current) {
            AndroidView(
                modifier = Modifier.matchParentSize(),
                factory = { ctx ->
                    TextureView(ctx).also { textureView ->
                        current.attachTo(textureView)
                        textureView.setOnTouchListener(OrbitTouchListener(current))
                    }
                },
                onRelease = { current.detach() },
            )
        }
        if (!rendered) {
            CircularProgressIndicator()
        } else {
            SpeedChip(speed.label, speedDescription, appearance::cycleSpeed, Modifier.align(Alignment.BottomEnd))
        }
    }
}

/** A player for [model], destroyed when the model changes; null until there is one. */
@Composable
private fun rememberPlayer(model: ByteBuffer?, onFailure: () -> Unit): ExerciseAnimationPlayer? {
    var player by remember { mutableStateOf<ExerciseAnimationPlayer?>(null) }
    DisposableEffect(model) {
        val created = model?.let { buffer ->
            runCatching { ExerciseAnimationPlayer(buffer.duplicate()) }
                .onFailure {
                    Log.e(TAG, "Could not start the exercise animation player", it)
                    onFailure()
                }
                .getOrNull()
        }
        player = created
        onDispose {
            created?.destroy()
            player = null
        }
    }
    return player
}

/** Runs [player] only while the screen is started. */
@Composable
private fun PlayWhileStarted(player: ExerciseAnimationPlayer?) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(player, lifecycleOwner) {
        if (player == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> player.resume()
                Lifecycle.Event.ON_STOP -> player.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) player.resume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.pause()
        }
    }
}

@Composable
private fun SpeedChip(label: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier
            .padding(8.dp)
            .semantics { this.contentDescription = description },
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** Horizontal drags orbit the figure and claim the gesture from a scrolling parent; a tap with no drag pauses. */
private class OrbitTouchListener(private val player: ExerciseAnimationPlayer) : android.view.View.OnTouchListener {
    private var lastX = 0f
    private var downX = 0f
    private var downY = 0f
    private var dragged = false

    override fun onTouch(v: android.view.View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                downX = event.x
                downY = event.y
                dragged = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragged && abs(event.x - downX) > v.touchSlop() && abs(event.x - downX) > abs(event.y - downY)) {
                    dragged = true
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                }
                if (dragged) {
                    player.orbitBy(-(event.x - lastX) * DEGREES_PER_PIXEL)
                    lastX = event.x
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!dragged) {
                    player.togglePaused()
                    v.performClick()
                }
            }
        }
        return true
    }

    private fun android.view.View.touchSlop() = android.view.ViewConfiguration.get(context).scaledTouchSlop

    private companion object {
        const val DEGREES_PER_PIXEL = 0.4f
    }
}

/** Reads the bundled GLB into a direct buffer, which is what Filament's parser needs. */
private suspend fun loadModel(
    context: Context,
    assetPath: String,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
): ByteBuffer? = withContext(dispatcher) {
    runCatching {
        val bytes = context.assets.open(assetPath).use { it.readBytes() }
        ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            rewind()
        }
    }.getOrNull()
}
