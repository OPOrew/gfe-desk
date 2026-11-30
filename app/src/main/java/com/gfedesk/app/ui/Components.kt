package com.gfedesk.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector

// Palette from styles.css
object Gfe {
    val Paper = Color(0xFFE4E0D6)
    val Sheet = Color(0xFFF7F5EF)
    val Ink = Color(0xFF1C211C)
    val Muted = Color(0xFF5E655C)
    val Line = Color(0xFFD3CFC3)
    val Mark = Color(0xFFC45012)
    val OnMark = Color(0xFFFFF7F2)
    val MarkSoft = Color(0xFFF6E4D6)
    val Good = Color(0xFF1C6B45)
    val GoodSoft = Color(0xFFE3F2E9)
    val Bad = Color(0xFF9D2F2C)
    val BadSoft = Color(0xFFF8E6E4)

    /** Display face. The web app uses Fraunces; swap in a bundled font here if you add one. */
    val Display: FontFamily = FontFamily.Serif
}

private val scheme = lightColorScheme(
    primary = Gfe.Mark,
    onPrimary = Gfe.OnMark,
    background = Gfe.Paper,
    onBackground = Gfe.Ink,
    surface = Gfe.Sheet,
    onSurface = Gfe.Ink,
    outline = Gfe.Line,
)

@Composable
fun GfeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}

// ---------- text helpers ----------

@Composable
fun Eyebrow(text: String, color: Color = Gfe.Muted, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.4.sp,
    )
}

@Composable
fun DisplayText(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Gfe.Ink,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = Gfe.Display,
        fontSize = size,
        lineHeight = size * 1.2f,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun Body(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Gfe.Ink,
    size: TextUnit = 14.sp,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size,
        lineHeight = size * 1.45f,
        fontWeight = weight,
        textAlign = align,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

// ---------- building blocks (port of ui.tsx) ----------

@Composable
fun Wordmark(onClick: () -> Unit) {
    Row(
        modifier = Modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(6.dp)).background(Gfe.Mark),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Flight, contentDescription = null, tint = Gfe.OnMark, modifier = Modifier.size(20.dp))
        }
        DisplayText("GenFam2", 20.sp)
    }
}

enum class ButtonVariant { PRIMARY, LINE, GHOST }

@Composable
fun GfeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    enabled: Boolean = true,
    leading: ImageVector? = null,
    trailing: ImageVector? = null,
) {
    val shape = RoundedCornerShape(12.dp)
    val (bg, fg) = when (variant) {
        ButtonVariant.PRIMARY -> Gfe.Mark to Gfe.OnMark
        ButtonVariant.LINE -> Gfe.Sheet to Gfe.Ink
        ButtonVariant.GHOST -> Color.Transparent to Gfe.Ink
    }
    var m = modifier
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(bg, shape)
    if (variant == ButtonVariant.LINE) m = m.border(BorderStroke(1.dp, Gfe.Line), shape)
    m = m.clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)

    Row(
        modifier = m,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        val tint = if (enabled) fg else fg.copy(alpha = 0.5f)
        if (leading != null) Icon(leading, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(text, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        if (trailing != null) Icon(trailing, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun ProgressBar(value: Float, modifier: Modifier = Modifier) {
    val fraction = (value / 100f).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(Gfe.Line),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .background(Gfe.Mark),
        )
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier, color: Color = Gfe.Ink) {
    Column(modifier) {
        Text(label, color = Gfe.Muted, fontSize = 12.sp)
        Text(value, color = color, fontFamily = Gfe.Display, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A bordered card on the "sheet" background. */
@Composable
fun SheetCard(
    modifier: Modifier = Modifier,
    border: Color = Gfe.Line,
    background: Color = Gfe.Sheet,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(background, shape)
            .border(BorderStroke(1.dp, border), shape),
    ) { content() }
}

@Composable
fun BackLink(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Gfe.Muted, modifier = Modifier.size(16.dp))
        Text(label, color = Gfe.Muted, fontSize = 14.sp)
    }
}

/** Centered column that mirrors the web app's max-w-lg frame on tablets. */
@Composable
fun FrameColumn(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth().background(Gfe.Paper), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 512.dp).fillMaxWidth().fillMaxHeight(), content = content)
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, color = Gfe.Muted, fontSize = 12.sp)
    }
}
