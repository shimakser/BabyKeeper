package by.shimakser.babykeeper.ui.nightlight

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperDefaults
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightOnBackground

private val hueSweepStops: Array<Pair<Float, Color>> = Array(13) { index ->
    val hue = index * 30f
    (hue / 360f) to Color.hsv(hue % 360f, 1f, 1f)
}

@Composable
fun NightLightRoute(
    repository: BabyKeeperRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: NightLightViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                NightLightViewModel(repository)
            }
        },
    )
    if (viewModel.lit) {
        val color = Color(argbFromHue(viewModel.hue))
        KeepNightLight(color = color, brightness = viewModel.brightness)
        BackHandler(onBack = viewModel::turnOff)
        NightLightLamp(
            color = color,
            onTurnOff = viewModel::turnOff,
            modifier = modifier,
        )
    } else {
        NightLightMenu(
            hue = viewModel.hue,
            brightness = viewModel.brightness,
            ready = viewModel.ready,
            onHue = viewModel::onHue,
            onBrightness = viewModel::onBrightness,
            onStart = viewModel::start,
            onBack = onBack,
            modifier = modifier,
        )
    }
}

@Composable
private fun KeepNightLight(color: Color, brightness: Float) {
    val view = LocalView.current
    DisposableEffect(color, brightness) {
        val window = view.context.findActivity().window
        val previousBrightness = window.attributes.screenBrightness
        val previousStatus = window.statusBarColor
        val previousNavigation = window.navigationBarColor
        val controller = WindowInsetsControllerCompat(window, view)
        val previousLightStatus = controller.isAppearanceLightStatusBars
        val previousLightNavigation = controller.isAppearanceLightNavigationBars
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val params = window.attributes
        params.screenBrightness = brightness
        window.attributes = params
        val argb = color.toArgb()
        window.statusBarColor = argb
        window.navigationBarColor = argb
        val lightIcons = color.luminance() > 0.5f
        controller.isAppearanceLightStatusBars = lightIcons
        controller.isAppearanceLightNavigationBars = lightIcons
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val restored = window.attributes
            restored.screenBrightness = previousBrightness
            window.attributes = restored
            window.statusBarColor = previousStatus
            window.navigationBarColor = previousNavigation
            controller.isAppearanceLightStatusBars = previousLightStatus
            controller.isAppearanceLightNavigationBars = previousLightNavigation
        }
    }
}

@Composable
internal fun NightLightMenu(
    hue: Float,
    brightness: Float,
    ready: Boolean,
    onHue: (Float) -> Unit,
    onBrightness: (Float) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = NightBackground,
        contentColor = NightOnBackground,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.screen_night_light),
                    modifier = Modifier.padding(start = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val side = minOf(maxWidth, maxHeight)
                HueRing(
                    hue = hue,
                    onHue = onHue,
                    enabled = ready,
                    modifier = Modifier.size(side),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.night_light_brightness),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${brightnessPercent(brightness)}%",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Slider(
                value = brightness,
                onValueChange = onBrightness,
                enabled = ready,
                valueRange = BabyKeeperDefaults.minNightBrightness..1f,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onStart,
                enabled = ready,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BottleMint,
                    contentColor = BottleOnMint,
                ),
            ) {
                Text(stringResource(R.string.night_light_start))
            }
        }
    }
}

@Composable
private fun HueRing(
    hue: Float,
    onHue: (Float) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorLabel = stringResource(R.string.night_light_color)
    val onHueUpdated by rememberUpdatedState(onHue)
    val stroke = 42.dp
    Canvas(
        modifier = modifier
            .semantics { contentDescription = colorLabel }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onHueUpdated(hueAt(offset, size.width, size.height))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        onHueUpdated(hueAt(offset, size.width, size.height))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        onHueUpdated(hueAt(change.position, size.width, size.height))
                    },
                )
            },
    ) {
        val strokePx = stroke.toPx()
        val radius = size.minDimension / 2f - strokePx / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            brush = Brush.sweepGradient(colorStops = hueSweepStops, center = center),
            radius = radius,
            center = center,
            style = Stroke(width = strokePx),
        )
        val previewRadius = (radius - strokePx / 2f - 18.dp.toPx()).coerceAtLeast(0f)
        val selected = Color.hsv(hue, 1f, 1f)
        if (previewRadius > 0f) {
            drawCircle(color = selected, radius = previewRadius, center = center)
        }
        val (dx, dy) = thumbOffset(hue, radius)
        val thumb = center + Offset(dx, dy)
        drawCircle(color = Color.White, radius = 16.dp.toPx(), center = thumb)
        drawCircle(color = selected, radius = 12.dp.toPx(), center = thumb)
    }
}

@Composable
private fun NightLightLamp(
    color: Color,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.night_light_turn_off)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(color)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onTurnOff,
            )
            .semantics { contentDescription = label },
    )
}

private fun hueAt(position: Offset, width: Int, height: Int): Float {
    val dx = position.x - width / 2f
    val dy = position.y - height / 2f
    return hueFromOffset(dx, dy)
}

private tailrec fun Context.findActivity(): Activity = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> error("Night light requires an activity window")
}

private fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255f).toInt().coerceIn(0, 255),
    (red * 255f).toInt().coerceIn(0, 255),
    (green * 255f).toInt().coerceIn(0, 255),
    (blue * 255f).toInt().coerceIn(0, 255),
)

@Preview(showBackground = true)
@Composable
private fun NightLightMenuPreview() {
    BabyKeeperTheme {
        NightLightMenu(
            hue = 36f,
            brightness = 0.2f,
            ready = true,
            onHue = {},
            onBrightness = {},
            onStart = {},
            onBack = {},
        )
    }
}
