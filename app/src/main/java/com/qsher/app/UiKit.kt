package com.qsher.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Q {
    val Bg = Color(0xFF07100D)
    val S1 = Color(0xFF0D1A15)
    val S2 = Color(0xFF12241D)
    val Gold = Color(0xFFD4AF37)
    val GoldL = Color(0xFFE8C766)
    val Em = Color(0xFF10B981)
    val EmL = Color(0xFF34D399)
    val Tx = Color(0xFFF2F5F3)
    val Mu = Color(0xFF93AB9F)
    val Red = Color(0xFFE11D48)
    val Line = Color(0x14FFFFFF)
    val Dark = Color(0xFF1A1405)
    val GoldBrush = Brush.linearGradient(
        listOf(Color(0xFFFBE9A6), Color(0xFFD4AF37), Color(0xFF9A7312)), start = Offset.Zero, end = Offset.Infinite
    )
    val RedBrush = Brush.linearGradient(
        listOf(Color(0xFFFB8197), Color(0xFFE11D48), Color(0xFF7F1226)), start = Offset.Zero, end = Offset.Infinite
    )
    val HeroBrush = Brush.linearGradient(
        listOf(Color(0xFF0F7A58), Color(0xFF075E45), Color(0xFF03251B)), start = Offset.Zero, end = Offset.Infinite
    )
}

@Composable
fun T(
    text: String,
    size: Int = 14,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Q.Tx,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    align: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = align,
        lineHeight = (size * 1.4f).sp,
    )
}

@Composable
fun VS(h: Int) = Spacer(Modifier.height(h.dp))

@Composable
fun HS(w: Int) = Spacer(Modifier.width(w.dp))

fun Modifier.panel(radius: Dp = 20.dp, bg: Color = Q.S1, border: Color = Q.Line): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(bg).border(1.dp, border, shape)
}

// ---------------------------------------------------------------- icons

val ICONS: Map<String, String> = mapOf(
    "home" to "M3 11l9-8 9 8v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z",
    "apps" to "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z",
    "share" to "M18 2a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM6 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM18 16a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM8.6 13.5l6.8 4M15.4 6.5l-6.8 4",
    "trash" to "M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14M10 11v6M14 11v6",
    "backup" to "M7 18a5 5 0 1 1 1-9.9A6 6 0 0 1 19.5 10a4 4 0 0 1-1.5 8M12 12v8M9 15l3-3 3 3",
    "storage" to "M12 3a9 9 0 1 0 9 9h-9zM15 3.6A9 9 0 0 1 20.4 9H15z",
    "settings" to "M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM9 15a2 2 0 1 0 0 4 2 2 0 0 0 0-4z",
    "search" to "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4",
    "check" to "M5 12.5l5 5 9-10",
    "back" to "M5 12h14M13 6l6 6-6 6",
    "next" to "M15 5l-7 7 7 7",
    "phone" to "M8 2h8a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V3a1 1 0 0 1 1-1zM11 18h2",
    "wifi" to "M2 9a15 15 0 0 1 20 0M5.5 12.5a10 10 0 0 1 13 0M9 16a5 5 0 0 1 6 0M12 19.5v.01",
    "info" to "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v6M12 7.5v.01",
    "download" to "M12 3v12M7 10l5 5 5-5M4 20h16",
    "shield" to "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z",
    "close" to "M6 6l12 12M18 6L6 18",
    "restore" to "M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5",
    "open" to "M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5",
    "lock" to "M6 11h12v10H6zM8 11V8a4 4 0 0 1 8 0v3",
)

@Composable
fun QIcon(name: String, size: Dp, color: Color, strokeWidth: Float = 1.9f) {
    val path = remember(name) { PathParser().parsePathString(ICONS[name] ?: ICONS.getValue("home")).toPath() }
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

enum class Tone { Emerald, Gold, Red, Dark }

@Composable
fun Tile3D(icon: String, tone: Tone, size: Dp = 56.dp) {
    val (colors, fg) = when (tone) {
        Tone.Emerald -> listOf(Color(0xFF4ADE9F), Color(0xFF0E9F6E), Color(0xFF064E3B)) to Color(0xFFF2FFF8)
        Tone.Gold -> listOf(Color(0xFFFBE9A6), Color(0xFFD4AF37), Color(0xFF8A6B14)) to Q.Dark
        Tone.Red -> listOf(Color(0xFFFB8197), Color(0xFFE11D48), Color(0xFF7F1226)) to Color.White
        Tone.Dark -> listOf(Color(0xFF2A4137), Color(0xFF15271F), Color(0xFF0A130F)) to Q.GoldL
    }
    val shape = RoundedCornerShape(size * 0.3f)
    Box(
        Modifier
            .size(size)
            .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Brush.linearGradient(colors, start = Offset.Zero, end = Offset.Infinite))
            .border(1.dp, Color(0x59E8C766), shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(size * 0.45f)
                .background(Brush.verticalGradient(listOf(Color(0x47FFFFFF), Color.Transparent)))
        )
        QIcon(icon, size * 0.5f, fg, 2f)
    }
}

// ---------------------------------------------------------------- logo and brand

@Composable
fun QLogo(size: Dp) {
    Canvas(Modifier.size(size, size * 124f / 120f)) {
        val k = this.size.width / 120f
        fun c(x: Float, y: Float) = Offset(x * k, y * k)
        // ground shadow
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0x99000000), Color.Transparent), center = c(64f, 114f), radius = 44f * k),
            topLeft = c(22f, 107f),
            size = Size(84f * k, 14f * k),
        )
        // extruded ring layers
        val depth = listOf(12f to Color(0xFF022B1E), 8f to Color(0xFF03402F), 4f to Color(0xFF065F46))
        for ((dy, col) in depth) {
            drawCircle(col, radius = 36f * k, center = c(60f, 56f + dy), style = Stroke(22f * k))
        }
        drawCircle(
            Brush.linearGradient(
                listOf(Color(0xFF7DF0BE), Color(0xFF10B981), Color(0xFF047857)),
                start = c(24f, 20f), end = c(96f, 92f),
            ),
            radius = 36f * k, center = c(60f, 56f), style = Stroke(22f * k),
        )
        drawCircle(Color(0xBFF6DE8D), radius = 47f * k, center = c(60f, 56f), style = Stroke(1.4f * k))
        drawCircle(Color(0xE6F6DE8D), radius = 25f * k, center = c(60f, 56f), style = Stroke(1.6f * k))
        drawArc(
            color = Color(0x8CFFFFFF), startAngle = 225f, sweepAngle = 40f, useCenter = false,
            topLeft = c(18f, 14f), size = Size(84f * k, 84f * k),
            style = Stroke(3.5f * k, cap = StrokeCap.Round),
        )
        // gold tail
        drawLine(Color(0xFF5C430A), c(76f, 86f), c(98f, 108f), strokeWidth = 15f * k, cap = StrokeCap.Round)
        drawLine(Color(0xFF8A6B14), c(76f, 80f), c(98f, 102f), strokeWidth = 15f * k, cap = StrokeCap.Round)
        drawLine(
            Brush.linearGradient(
                listOf(Color(0xFFFDF0B8), Color(0xFFD4AF37), Color(0xFF9A7312)),
                start = c(76f, 74f), end = c(98f, 96f),
            ),
            c(76f, 74f), c(98f, 96f), strokeWidth = 15f * k, cap = StrokeCap.Round,
        )
        drawLine(Color(0x73FFFFFF), c(72f, 70f), c(93f, 91f), strokeWidth = 2.4f * k, cap = StrokeCap.Round)
    }
}

@Composable
fun QName(size: Int) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            "Qـ sher",
            style = TextStyle(
                brush = Brush.horizontalGradient(listOf(Color(0xFFFDF0B8), Color(0xFFD4AF37))),
                fontSize = size.sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun BrandChip() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QLogo(30.dp)
            HS(3)
            QName(18)
        }
    }
}

// ---------------------------------------------------------------- shared widgets

@Composable
fun AppIconImg(pkg: String, size: Dp) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) {
            try {
                ctx.packageManager.getApplicationIcon(pkg).toBitmap(128, 128).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        Modifier
            .size(size)
            .shadow(6.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Q.S2),
    ) {
        bmp?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
fun GoldButton(
    text: String,
    icon: String?,
    modifier: Modifier = Modifier,
    red: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val fg = if (red) Color.White else Q.Dark
    Row(
        modifier
            .height(54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .shadow(10.dp, shape)
            .clip(shape)
            .background(if (red) Q.RedBrush else Q.GoldBrush)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            QIcon(icon, 22.dp, fg, 2f)
            HS(10)
        }
        T(text, 16, FontWeight.ExtraBold, fg)
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) Q.GoldBrush else SolidColor(Q.S1))
            .border(1.dp, if (selected) Q.Gold else Color(0x1AFFFFFF), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        T(label, 13, FontWeight.Bold, if (selected) Q.Dark else Color(0xFFC9DBD2))
    }
}

@Composable
fun SearchField(value: String, hint: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .height(46.dp)
            .clip(shape)
            .background(Q.S1)
            .border(1.dp, Color(0x40E8C766), shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QIcon("search", 20.dp, Q.GoldL)
        HS(10)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) T(hint, 14, color = Q.Mu)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Q.Tx, fontSize = 14.sp),
                cursorBrush = SolidColor(Q.GoldL),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun CheckBox(on: Boolean, danger: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .size(24.dp)
            .clip(shape)
            .background(if (on) (if (danger) Q.RedBrush else Q.GoldBrush) else SolidColor(Color.Transparent))
            .border(1.5.dp, if (on) (if (danger) Color(0xFFFB8197) else Q.Gold) else Color(0xFF5E786C), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (on) QIcon("check", 16.dp, if (danger) Color.White else Q.Dark, 2.6f)
    }
}

@Composable
fun AppRow(
    app: AppItem,
    sub: String,
    checked: Boolean?,
    danger: Boolean = false,
    onCheck: () -> Unit = {},
    onOpen: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val on = checked == true
    val tint = if (danger) Color(0x1FE11D48) else Color(0x2410B981)
    val bd = if (on) (if (danger) Color(0x80FB8197) else Color(0x8C34D399)) else Q.Line
    Row(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(shape)
            .background(if (on) tint else Q.S1)
            .border(1.dp, bd, shape)
            .clickable(onClick = onOpen)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (checked != null) {
            CheckBox(on, danger, onCheck)
            HS(12)
        }
        AppIconImg(app.pkg, 40.dp)
        HS(12)
        Column(Modifier.weight(1f)) {
            T(app.label, 15, FontWeight.Bold)
            T(sub, 12, color = Q.Mu)
        }
        HS(8)
        T(Fmt.ltr(Fmt.size(app.sizeBytes)), 14, FontWeight.Bold, Q.GoldL)
    }
}

@Composable
fun Header(title: String, onBack: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            val shape = RoundedCornerShape(14.dp)
            Box(
                Modifier
                    .size(44.dp)
                    .clip(shape)
                    .background(Q.S2)
                    .border(1.dp, Color(0x14FFFFFF), shape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { QIcon("back", 22.dp, Q.GoldL) }
            HS(12)
        }
        T(title, 21, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        BrandChip()
    }
}

@Composable
fun BottomNav(current: Screen, go: (Screen) -> Unit) {
    val items = listOf(
        Triple(Screen.Home, "home", "الرئيسية"),
        Triple(Screen.Apps, "apps", "التطبيقات"),
        Triple(Screen.Backup, "backup", "النسخ"),
        Triple(Screen.Storage, "storage", "التخزين"),
        Triple(Screen.Settings, "settings", "الإعدادات"),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(70.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF0C1914), Q.Bg)))
            .drawBehind { drawLine(Color(0x4DD4AF37), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) },
    ) {
        for ((s, icon, label) in items) {
            val active = s == current
            val col = if (active) Q.GoldL else Q.Mu
            Column(
                Modifier.weight(1f).fillMaxHeight().clickable { go(s) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) Q.Gold else Color.Transparent)
                )
                VS(6)
                QIcon(icon, 24.dp, col)
                VS(2)
                T(label, 11, FontWeight.Bold, col)
            }
        }
    }
}

@Composable
fun Frame(st: AppState, tab: Screen, scroll: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B2B21), Q.Bg), endY = 1100f))
    ) {
        val m = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)
        Column(if (scroll) m.verticalScroll(rememberScrollState()) else m, content = content)
        BottomNav(tab) { st.go(it, root = true) }
    }
}
