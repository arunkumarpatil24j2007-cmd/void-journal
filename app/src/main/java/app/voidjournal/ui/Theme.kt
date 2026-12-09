package app.voidjournal.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Exactly three colours. Every grey you see is white at reduced opacity on true black. */
object VoidColors {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Red = Color(0xFFD71921)
    val Dim = White.copy(alpha = 0.45f)
    val Faint = White.copy(alpha = 0.22f)
    val Line = White.copy(alpha = 0.10f)
}

object VoidType {
    val label = TextStyle(
        fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 2.sp, color = VoidColors.Dim,
    )
    val title = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Light, color = VoidColors.White)
    val body = TextStyle(fontSize = 17.sp, lineHeight = 28.sp, color = VoidColors.White)
}

@Composable
fun VoidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = VoidColors.Red, onPrimary = VoidColors.White,
            secondary = VoidColors.White, onSecondary = VoidColors.Black,
            background = VoidColors.Black, onBackground = VoidColors.White,
            surface = VoidColors.Black, onSurface = VoidColors.White,
            surfaceVariant = VoidColors.Black, onSurfaceVariant = VoidColors.Dim,
            outline = VoidColors.Faint, error = VoidColors.Red,
        )
    ) {
        CompositionLocalProvider(
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = VoidColors.Red, backgroundColor = VoidColors.Red.copy(alpha = 0.35f)
            ),
            content = content,
        )
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = VoidColors.Dim) =
    Text(text.uppercase(), modifier = modifier, style = VoidType.label.copy(color = color), maxLines = 1)

@Composable
fun Hairline(modifier: Modifier = Modifier) =
    Box(modifier.fillMaxWidth().height(1.dp).background(VoidColors.Line))

@Composable
fun RedDot(size: Dp = 6.dp, modifier: Modifier = Modifier) =
    Box(modifier.size(size).clip(CircleShape).background(VoidColors.Red))

/** Text-only, monospace, uppercase button. */
@Composable
fun MonoButton(text: String, modifier: Modifier = Modifier, color: Color = VoidColors.White, onClick: () -> Unit) =
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Label(text, color = color) }

/** Outlined pill used for mode filters and theme chips. */
@Composable
fun Pill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) Modifier.background(VoidColors.White)
                else Modifier.border(1.dp, VoidColors.Faint, RoundedCornerShape(50))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) { Label(text, color = if (selected) VoidColors.Black else VoidColors.Dim) }

@Composable
fun VoidSwitch(on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(RoundedCornerShape(50))
            .border(1.dp, if (on) VoidColors.Red else VoidColors.Faint, RoundedCornerShape(50))
            .background(if (on) VoidColors.Red else VoidColors.Black)
            .clickable(onClick = onClick)
            .padding(4.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) { Box(Modifier.size(18.dp).clip(CircleShape).background(if (on) VoidColors.White else VoidColors.Dim)) }
}

/** Big red circular action button with a dot-matrix plus. */
@Composable
fun RedFab(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.size(64.dp).clip(CircleShape).background(VoidColors.Red).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val step = size.width / 4f
            val r = step * 0.36f
            for (i in 0..4) {
                drawCircle(VoidColors.White, r, Offset(i * step, 2 * step))
                if (i != 2) drawCircle(VoidColors.White, r, Offset(2 * step, i * step))
            }
        }
    }
}

fun Modifier.noRippleClick(onClick: () -> Unit) = composed {
    clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
}

/** Crisp haptics: the S25's linear motor renders these as short, clean ticks. */
object Haptics {
    var enabled = true
    fun tick(v: View) { if (enabled) v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun confirm(v: View) { if (enabled) v.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
    fun heavy(v: View) { if (enabled) v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
    fun reject(v: View) { if (enabled) v.performHapticFeedback(HapticFeedbackConstants.REJECT) }
}
