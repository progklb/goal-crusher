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

/** The journal's own palette, on top of Material's. Currently "Lunar Silver": moonstone grey, silver and rose gold. */
@Immutable
data class Paper(
    val bg: Color,
    val dot: Color,
    val ink: Color,
    val soft: Color,
    /** Outline for today's cell in the habit grid and year calendar. */
    val today: Color,
    /** The night-sky bars (side rail, phone header and tab bar). */
    val bar: Color,
    /** Soft fill: "logged something", progress track, banners. */
    val pink: Color,
    /** Rose-gold accent and the text that sits on it. */
    val coral: Color,
    val onAccent: Color,
    /** Deeper rose for accent-coloured text and outlines on the paper (meets 4.5:1). */
    val accentText: Color,
    val card: Color,
    val line: Color,
    val barText: Color,
    /** Selected toggle fill and its text. */
    val chip: Color,
    val onChip: Color,
    /** Silver card edges and the small bottom-left sparkle. */
    val edge: Color,
    /** Moon phases under page titles. */
    val moon: Color,
    /** Stars, moon and constellations on the bars. */
    val star: Color,
)

private val Sky = Color(0xFF2B2D38)
private val RoseGold = Color(0xFFD98E8E)
val Starlight = Color(0xFFC9CED8)

private val LightPaper = Paper(
    bg = Color(0xFFFCFCFD), dot = Color(0xFFE3E4E9), ink = Color(0xFF22242C), soft = Color(0xFF5E6270),
    today = Sky, bar = Sky, pink = Color(0xFFF1E4E4), coral = RoseGold, onAccent = Color(0xFF22242C), accentText = Color(0xFFA85C5C),
    card = Color(0xD9FFFFFF), line = Color(0xFFE3E4E9), barText = Color(0xFFDADDE4),
    chip = RoseGold, onChip = Color(0xFF22242C), edge = Color(0xFFA9B0BE), moon = Color(0xFF9AA1AF), star = Starlight,
)
private val DarkPaper = Paper(
    bg = Color(0xFF16171D), dot = Color(0x1AFFFFFF), ink = Color(0xFFECEDF1), soft = Color(0xFFA3A8B5),
    today = Starlight, bar = Color(0xFF1F2029), pink = Color(0xFF2A2B33), coral = Color(0xFFE0A3A3), onAccent = Color(0xFF16171D), accentText = Color(0xFFE0A3A3),
    card = Color(0xD91D1E26), line = Color(0xFF30323C), barText = Color(0xFFDADDE4),
    chip = Color(0xFFE0A3A3), onChip = Color(0xFF16171D), edge = Starlight, moon = Starlight, star = Starlight,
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
        primary = p.coral, onPrimary = p.onAccent, secondary = p.bar, onSecondary = Color.White,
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
