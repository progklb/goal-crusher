package app.myjournal2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.R

/** The journal's own palette, on top of Material's. */
@Immutable
data class Paper(
    val bg: Color,
    val dot: Color,
    val ink: Color,
    val soft: Color,
    val plum: Color,
    val bar: Color,
    val pink: Color,
    val coral: Color,
    val card: Color,
    val line: Color,
    val barText: Color,
    val barSoft: Color,
    /** Selected toggle fill: plum, lifted in dark mode so it stands out from the page. */
    val chip: Color,
    /** Starlight gold for card edges and the moon divider. */
    val edge: Color,
    val moon: Color,
)

val Coral = Color(0xFFFF6B57)
val Plum = Color(0xFF3B2346)

private val LightPaper = Paper(
    bg = Color(0xFFFFFDFB), dot = Color(0xFFE6DBE3), ink = Color(0xFF2A1D30), soft = Color(0xFF6F5F74),
    plum = Plum, bar = Plum, pink = Color(0xFFF8DCD6), coral = Coral, card = Color(0xD9FFFFFF),
    line = Color(0xFFE8DDE5), barText = Color(0xFFE9DCEF), barSoft = Color(0xFFF8C9C1), chip = Plum, edge = Color(0xFFE4CC97), moon = Color(0xFFD9A93F),
)
private val DarkPaper = Paper(
    bg = Color(0xFF17111F), dot = Color(0xFF2E2440), ink = Color(0xFFF3EAF2), soft = Color(0xFFBBA9BF),
    plum = Plum, bar = Color(0xFF2A1832), pink = Color(0xFF4A2B3D), coral = Coral, card = Color(0xD9251A2B),
    line = Color(0xFF3D2E44), barText = Color(0xFFE9DCEF), barSoft = Color(0xFFF8C9C1), chip = Color(0xFF6E4483), edge = Color(0xFF6E5A3F), moon = Gold,
)

val LocalPaper = staticCompositionLocalOf { LightPaper }

// Static weights cut from the variable fonts: Android ignores variable axes on some versions,
// and Nunito's default instance is ExtraLight.
val Caveat = FontFamily(Font(R.font.caveat_bold, FontWeight.Bold))
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
)

/** Handwritten heading styles. */
object Hand {
    val title = TextStyle(fontFamily = Caveat, fontWeight = FontWeight.Bold, fontSize = 50.sp, lineHeight = 52.sp)
    val h2 = TextStyle(fontFamily = Caveat, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp)
    val h3 = TextStyle(fontFamily = Caveat, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 30.sp)
    val prompt = TextStyle(fontFamily = Caveat, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp)
}

@Composable
fun JournalTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val p = if (dark) DarkPaper else LightPaper
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = p.coral, onPrimary = Color.White, secondary = p.plum, onSecondary = Color.White,
        background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink,
        onSurfaceVariant = p.soft, outline = p.line, outlineVariant = p.line,
        primaryContainer = p.pink, onPrimaryContainer = p.ink,
    )
    val body = TextStyle(fontFamily = Nunito, fontSize = 16.sp, lineHeight = 24.sp)
    val base = Typography()
    val type = Typography(
        bodyLarge = body, bodyMedium = body.copy(fontSize = 15.sp), bodySmall = body.copy(fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = base.labelLarge.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 15.sp),
        labelMedium = base.labelMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
        labelSmall = base.labelSmall.copy(fontFamily = Nunito),
        titleMedium = base.titleMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    )
    CompositionLocalProvider(LocalPaper provides p) {
        MaterialTheme(colorScheme = scheme, typography = type) {
            CompositionLocalProvider(LocalContentColor provides p.ink, content = content)
        }
    }
}

/** Dot-grid paper: 1.2dp dots on a 22dp grid. */
@Composable
fun DotGrid(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LocalPaper.current
    Box(
        modifier
            .background(p.bg)
            .drawWithCache {
                val step = 22.dp.toPx()
                val r = 1.2.dp.toPx()
                val area = size
                val pts = buildList {
                    var y = 0f
                    while (y < area.height) {
                        var x = 0f
                        while (x < area.width) { add(Offset(x, y)); x += step }
                        y += step
                    }
                }
                onDrawBehind { drawPoints(pts, PointMode.Points, p.dot, strokeWidth = r * 2, cap = StrokeCap.Round) }
            },
        content = content,
    )
}
