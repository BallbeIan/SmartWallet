package app.smartwallet.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.smartwallet.CategoryPalette

private fun toHsv(color: Long): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(color.toInt(), it) }
private fun toLong(color: Color): Long = color.toArgb().toLong() and 0xFFFFFFFFL
private fun hex(color: Long) = "%06X".format(color and 0xFFFFFF)

/** Any colour at all: ready-made swatches, hue / saturation / brightness bars, or a hex code. Colours are opaque ARGB. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPicker(color: Long, onChange: (Long) -> Unit) {
    // The bars keep their own position: converting back from RGB would lose the hue of greys and black.
    var hsv by remember { mutableStateOf(toHsv(color)) }
    var text by remember { mutableStateOf(hex(color)) }

    fun pick(c: Long) { hsv = toHsv(c); text = hex(c); onChange(c) }
    fun slide(index: Int, value: Float) {
        hsv = hsv.copyOf().also { it[index] = value }
        val c = toLong(Color.hsv(hsv[0].coerceIn(0f, 360f), hsv[1], hsv[2]))
        text = hex(c); onChange(c)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryPalette.forEach { preset ->
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color(preset))
                        .then(if (preset == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                        .clickable { pick(preset) }.semantics { contentDescription = "Color #${hex(preset)}" },
                )
            }
        }
        val (h, s, v) = hsv
        ColorBar("Hue", h / 360f, (0..6).map { Color.hsv(it * 60f, 1f, 1f) }) { slide(0, it * 360f) }
        ColorBar("Saturation", s, listOf(Color.hsv(h, 0f, v), Color.hsv(h, 1f, v))) { slide(1, it) }
        ColorBar("Brightness", v, listOf(Color.Black, Color.hsv(h, s, 1f))) { slide(2, it) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Color(color)))
            OutlinedTextField(
                text,
                { input ->
                    val clean = input.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                    text = clean
                    if (clean.length == 6) { val c = 0xFF000000L or clean.toLong(16); hsv = toHsv(c); onChange(c) }
                },
                Modifier.weight(1f), label = { Text("Hex code") }, prefix = { Text("#") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                shape = MaterialTheme.shapes.small, colors = fieldColors(),
            )
        }
    }
}

/** A gradient track with a round handle; tap or drag along it. [value] runs from 0 to 1. */
@Composable
private fun ColorBar(name: String, value: Float, colors: List<Color>, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(
            Modifier.fillMaxWidth().height(32.dp)
                .semantics {
                    contentDescription = name
                    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                    setProgress { change(it.coerceIn(0f, 1f)); true }
                }
                .pointerInput(Unit) {
                    detectTapGestures { change(fraction(it.x, size.width.toFloat(), size.height / 2f)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { event, _ -> change(fraction(event.position.x, size.width.toFloat(), size.height / 2f)) }
                },
        ) {
            val r = size.height / 2
            val track = size.height * 0.5f
            drawRoundRect(
                Brush.horizontalGradient(colors, startX = r, endX = size.width - r),
                Offset(0f, (size.height - track) / 2), size.copy(height = track), CornerRadius(track / 2),
            )
            val center = Offset(r + value.coerceIn(0f, 1f) * (size.width - 2 * r), r)
            drawCircle(Color.White, r - 2.dp.toPx(), center, style = Stroke(3.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.35f), r - 0.5.dp.toPx(), center, style = Stroke(1.dp.toPx()))
        }
    }
}

/** Where [x] falls between the two ends the handle can reach. */
private fun fraction(x: Float, width: Float, radius: Float) = ((x - radius) / (width - 2 * radius)).coerceIn(0f, 1f)
