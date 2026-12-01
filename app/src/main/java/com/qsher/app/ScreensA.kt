package com.qsher.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MUTED_ON_GREEN = Color(0xFFD5F2E4)

fun fmtDate(ts: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ar-u-nu-latn")).format(Date(ts))

// ============================================================ 1. Home

@Composable
fun HomeScreen(st: AppState, host: Host) {
    val stor = remember(st.apps) { Repo.storage() }
    val user = remember(st.apps) { st.apps.filter { !it.isSystem } }
    val top = remember(user) { user.sortedByDescending { it.sizeBytes }.take(3) }
    var query by remember { mutableStateOf("") }
    val shown = remember(user, query) {
        if (query.isBlank()) user.take(6)
        else user.filter { it.label.contains(query, true) || it.pkg.contains(query, true) }.take(40)
    }
    val frac = if (stor.total > 0) stor.used.toFloat() / stor.total else 0f

    Frame(st, Screen.Home) {
        VS(14)
        Row(verticalAlignment = Alignment.CenterVertically) {
            QLogo(48.dp)
            HS(10)
            Column {
                QName(26)
                T("مركز إدارة تطبيقات هاتفك", 12, color = Q.Mu)
            }
        }
        VS(16)

        val heroShape = RoundedCornerShape(24.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(14.dp, heroShape)
                .clip(heroShape)
                .background(Q.HeroBrush)
                .border(1.dp, Color(0x66E8C766), heroShape)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                T("التطبيقات المثبتة", 13, color = MUTED_ON_GREEN)
                T(if (st.loading) "…" else user.size.toString(), 44, FontWeight.ExtraBold, Color.White)
                VS(6)
                T("مساحة التخزين المستخدمة", 12, color = MUTED_ON_GREEN)
                T(Fmt.ltr(Fmt.size(stor.used) + " / " + Fmt.size(stor.total)), 15, FontWeight.Bold, Color(0xFFF6DE8D))
            }
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(104.dp)) {
                    val sw = 12.dp.toPx()
                    val d = this.size.width - sw
                    val tl = Offset(sw / 2, sw / 2)
                    drawArc(Color(0x59000000), 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
                    drawArc(Q.GoldL, -90f, 360f * frac, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T("${(frac * 100).toInt()}%", 24, FontWeight.ExtraBold, Color.White)
                    T("ممتلئ", 11, color = MUTED_ON_GREEN)
                }
            }
        }
        VS(16)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickAction("مشاركة التطبيقات", "share", Tone.Emerald, Modifier.weight(1f)) { st.go(Screen.Share) }
            QuickAction("حذف جماعي", "trash", Tone.Red, Modifier.weight(1f)) { st.go(Screen.Uninstall) }
            QuickAction("نسخ احتياطي", "backup", Tone.Gold, Modifier.weight(1f)) { st.go(Screen.Backup, root = true) }
            QuickAction("إدارة التطبيقات", "apps", Tone.Dark, Modifier.weight(1f)) { st.go(Screen.Apps, root = true) }
        }
        VS(16)

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            T("التطبيقات الأكثر حجماً", 16, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            T("عرض الكل", 13, FontWeight.Bold, Q.GoldL, Modifier.clickable { st.go(Screen.Storage, root = true) })
        }
        VS(10)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val maxSize = (top.firstOrNull()?.sizeBytes ?: 1L).coerceAtLeast(1L)
            for (a in top) {
                Column(
                    Modifier
                        .weight(1f)
                        .panel(18.dp)
                        .clickable { st.openDetail(a.pkg) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIconImg(a.pkg, 44.dp)
                    VS(6)
                    T(a.label, 12, FontWeight.SemiBold, align = TextAlign.Center)
                    T(Fmt.ltr(Fmt.size(a.sizeBytes)), 15, FontWeight.ExtraBold, Q.GoldL)
                    VS(6)
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF1B2D25))) {
                        Box(
                            Modifier
                                .fillMaxWidth(a.sizeBytes.toFloat() / maxSize)
                                .height(5.dp)
                                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Q.EmL, Q.Gold)))
                        )
                    }
                }
            }
            // keep the three-column grid even when there are fewer apps
            for (i in top.size until 3) Box(Modifier.weight(1f))
        }
        VS(16)

        T("قائمة التطبيقات", 16, FontWeight.ExtraBold)
        VS(10)
        SearchField(query, "ابحث في ${user.size} تطبيقاً", { query = it }, Modifier.fillMaxWidth())
        VS(8)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (a in shown) {
                AppRow(a, "الإصدار ${a.version}", checked = null, onOpen = { st.openDetail(a.pkg) })
            }
        }
        if (query.isBlank() && user.size > 6) {
            VS(8)
            T(
                "عرض كل التطبيقات (${user.size})", 14, FontWeight.Bold, Q.GoldL,
                Modifier.fillMaxWidth().clickable { st.go(Screen.Apps, root = true) }.padding(vertical = 10.dp),
                align = TextAlign.Center,
            )
        }
        VS(16)
    }
}

@Composable
private fun QuickAction(label: String, icon: String, tone: Tone, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Tile3D(icon, tone, 58.dp)
        VS(7)
        T(label, 12, FontWeight.Bold, align = TextAlign.Center, maxLines = 2)
    }
}

// ============================================================ 2. All apps

@Composable
fun AppsScreen(st: AppState, host: Host) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    val chips = listOf("الكل", "المثبتة", "الأكبر حجماً", "الأحدث", "النظام")
    val list = remember(st.apps, query, filter, st.showSystem) {
        var l = st.apps
        if (filter == 4) l = l.filter { it.isSystem }
        else if (!st.showSystem || filter != 0) l = l.filter { !it.isSystem }
        if (query.isNotBlank()) l = l.filter { it.label.contains(query, true) || it.pkg.contains(query, true) }
        when (filter) {
            2 -> l.sortedByDescending { it.sizeBytes }
            3 -> l.sortedByDescending { it.installTime }
            else -> l
        }
    }
    val sel = st.selectedItems()

    Frame(st, Screen.Apps, scroll = false) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            T("جميع التطبيقات", 22, FontWeight.ExtraBold)
            HS(8)
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Q.GoldBrush).padding(horizontal = 9.dp, vertical = 2.dp)) {
                T(list.size.toString(), 12, FontWeight.Bold, Q.Dark)
            }
            HS(10)
            val targets = list.filter { !it.isSystem }
            val allOn = targets.isNotEmpty() && targets.all { it.pkg in st.selected }
            T(
                if (allOn) "إلغاء التحديد" else "تحديد الكل", 12, FontWeight.Bold, Q.GoldL,
                Modifier.weight(1f).clickable {
                    if (allOn) targets.forEach { st.selected.remove(it.pkg) }
                    else targets.forEach { if (it.pkg !in st.selected) st.selected.add(it.pkg) }
                },
            )
            BrandChip()
        }
        VS(12)
        SearchField(query, "ابحث باسم التطبيق", { query = it }, Modifier.fillMaxWidth())
        VS(10)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips.forEachIndexed { i, c -> Chip(c, filter == i) { filter = i } }
        }
        VS(10)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = if (sel.isEmpty()) 12.dp else 96.dp),
            ) {
                items(list, key = { it.pkg }) { a ->
                    AppRow(
                        a,
                        sub = if (a.isSystem) "تطبيق نظام" else "الإصدار ${a.version}",
                        checked = if (a.isSystem) null else a.pkg in st.selected,
                        onCheck = { st.toggle(a.pkg) },
                        onOpen = { st.openDetail(a.pkg) },
                    )
                }
            }
            if (sel.isNotEmpty()) {
                val shape = RoundedCornerShape(22.dp)
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .shadow(14.dp, shape)
                        .clip(shape)
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF103B2D), Color(0xFF08241B)), start = Offset.Zero, end = Offset.Infinite))
                        .border(1.dp, Color(0x73E8C766), shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(Modifier.weight(1.1f)) {
                        T("${sel.size} محددة", 15, FontWeight.ExtraBold, Q.GoldL)
                        T(Fmt.ltr(Fmt.size(sel.sumOf { it.sizeBytes })), 11, color = Color(0xFFBFE3D2))
                    }
                    BarAction("مشاركة", "share", Tone.Emerald, Modifier.weight(1f)) { st.go(Screen.Share) }
                    BarAction("نسخ", "backup", Tone.Gold, Modifier.weight(1f)) { host.backup(sel) }
                    BarAction("حذف", "trash", Tone.Red, Modifier.weight(1f)) { st.go(Screen.Uninstall) }
                    BarAction("إلغاء", "close", Tone.Dark, Modifier.weight(1f)) { st.selected.clear() }
                }
            }
        }
    }
}

@Composable
private fun BarAction(label: String, icon: String, tone: Tone, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Tile3D(icon, tone, 40.dp)
        VS(3)
        T(label, 11, FontWeight.Bold)
    }
}

// ============================================================ 3. Share (also covers "transfer to another device")

@Composable
fun ShareScreen(st: AppState, host: Host) {
    val sel = st.selectedItems()
    Frame(st, Screen.Apps) {
        Header("مشاركة التطبيقات") { if (!st.goBack()) st.go(Screen.Apps, root = true) }
        VS(14)

        Row(
            Modifier.fillMaxWidth().panel(20.dp, Q.S1, Color(0x4DD4AF37)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                for (a in sel.take(4)) AppIconImg(a.pkg, 46.dp)
            }
            HS(if (sel.isEmpty()) 0 else 22)
            Column(Modifier.weight(1f)) {
                T(if (sel.isEmpty()) "لم تحدد أي تطبيق" else "${sel.size} تطبيقات محددة", 16, FontWeight.ExtraBold)
                T(
                    if (sel.isEmpty()) "اختر التطبيقات من القائمة أولاً" else "الحجم الإجمالي " + Fmt.ltr(Fmt.size(sel.sumOf { it.sizeBytes })),
                    12, color = Q.Mu,
                )
            }
            T("تعديل", 13, FontWeight.Bold, Q.GoldL, Modifier.clickable { st.go(Screen.Apps, root = true) }.padding(8.dp))
        }
        VS(14)

        T("اختر طريقة المشاركة", 16, FontWeight.ExtraBold)
        VS(10)
        MethodCard("المشاركة السريعة", "Quick Share، بلوتوث، واتساب وغيرها", "wifi", Tone.Emerald, true) { host.share(sel) }
        VS(8)
        MethodCard("حفظ كملفات APK", "في مجلد التنزيلات / Qsher", "download", Tone.Dark, false) { host.backup(sel) }
        VS(14)

        Row(
            Modifier.fillMaxWidth().panel(14.dp, Color(0x1A10B981), Color(0x4034D399)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            QIcon("info", 20.dp, Q.EmL)
            HS(10)
            Text(
                "لنقل التطبيقات إلى جهاز آخر: اختر المشاركة السريعة وفعّل الاستقبال على الجهاز الآخر. تُرسَل ملفات التثبيت فقط، والتطبيقات المقسّمة تُرسَل بكل أجزائها دون أي تغيير على تطبيقاتك الحالية.",
                color = Color(0xFFCFE8DB),
                fontSize = 12.sp,
                lineHeight = 19.sp,
            )
        }
        VS(16)
        GoldButton(
            if (sel.isEmpty()) "اختيار تطبيقات" else "إرسال ${sel.size} تطبيقات",
            if (sel.isEmpty()) "apps" else "share",
            Modifier.fillMaxWidth(),
        ) { if (sel.isEmpty()) st.go(Screen.Apps, root = true) else host.share(sel) }
        VS(16)
    }
}

@Composable
private fun MethodCard(title: String, sub: String, icon: String, tone: Tone, primary: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .panel(18.dp, if (primary) Color(0xFF0E2F25) else Q.S1, if (primary) Q.Gold else Q.Line)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile3D(icon, tone, 46.dp)
        HS(12)
        Column(Modifier.weight(1f)) {
            T(title, 15, FontWeight.ExtraBold)
            T(sub, 12, color = Q.Mu)
        }
        QIcon("next", 18.dp, Q.Mu)
    }
}

// ============================================================ 5. Bulk uninstall

@Composable
fun UninstallScreen(st: AppState, host: Host) {
    var order by remember { mutableStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    val candidates = remember(st.apps, order) {
        val u = st.apps.filter { !it.isSystem }
        when (order) {
            0 -> u.sortedByDescending { it.sizeBytes }
            1 -> u.sortedBy { it.updateTime }
            else -> u
        }
    }
    val sel = st.selectedItems().filter { !it.isSystem }
    val freed = sel.sumOf { it.sizeBytes }

    Frame(st, Screen.Apps, scroll = false) {
        Header("إدارة إلغاء التثبيت") { if (!st.goBack()) st.go(Screen.Apps, root = true) }
        VS(12)
        Row(
            Modifier
                .fillMaxWidth()
                .panel(22.dp, Color(0xFF2A0B14), Color(0x66FB8197))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tile3D("trash", Tone.Red, 56.dp)
            HS(14)
            Column(Modifier.weight(1f)) {
                T("ستحرّر مساحة تقارب", 13, color = Color(0xFFF5C6CF))
                T(Fmt.ltr(Fmt.size(freed)), 28, FontWeight.ExtraBold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T(sel.size.toString(), 26, FontWeight.ExtraBold, Color(0xFFF6DE8D))
                T("تطبيقات", 11, color = Color(0xFFF5C6CF))
            }
        }
        VS(10)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("الأكبر حجماً", order == 0) { order = 0 }
            Chip("الأقدم تحديثاً", order == 1) { order = 1 }
            Chip("الأبجدي", order == 2) { order = 2 }
        }
        VS(10)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(candidates, key = { it.pkg }) { a ->
                AppRow(
                    a,
                    sub = "آخر تحديث: " + fmtDate(a.updateTime),
                    checked = a.pkg in st.selected,
                    danger = true,
                    onCheck = { st.toggle(a.pkg) },
                    onOpen = { st.openDetail(a.pkg) },
                )
            }
        }
        VS(8)
        Row(
            Modifier.fillMaxWidth().panel(14.dp, Color(0x14E8C766), Color(0x4DE8C766)).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QIcon("shield", 18.dp, Q.GoldL)
            HS(10)
            T("تطبيقات النظام لا تظهر هنا. سيطلب Android تأكيدك على كل تطبيق.", 12, color = Color(0xFFE9DFB8), maxLines = 2)
        }
        VS(8)
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .size(54.dp)
                    .panel(18.dp, Q.S2, Color(0x66E8C766))
                    .clickable { if (sel.isNotEmpty()) host.backup(sel) },
                contentAlignment = Alignment.Center,
            ) { QIcon("backup", 24.dp, Q.GoldL) }
            GoldButton(
                if (sel.isEmpty()) "حدد تطبيقات للحذف" else "إلغاء تثبيت ${sel.size} تطبيقات",
                "trash", Modifier.weight(1f), red = true, enabled = sel.isNotEmpty(),
            ) { if (st.confirmDelete) confirm = true else host.uninstall(sel) }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = Q.S1,
            titleContentColor = Q.Tx,
            textContentColor = Q.Mu,
            title = { Text("إلغاء تثبيت ${sel.size} تطبيقات؟", fontWeight = FontWeight.ExtraBold) },
            text = { Text("سيعرض Android نافذة تأكيد لكل تطبيق على حدة. يمكنك أخذ نسخة احتياطية أولاً من الزر المجاور.") },
            confirmButton = {
                Text(
                    "متابعة", color = Color(0xFFFB8197), fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clickable { confirm = false; host.uninstall(sel) }.padding(12.dp),
                )
            },
            dismissButton = {
                Text("إلغاء", color = Q.GoldL, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { confirm = false }.padding(12.dp))
            },
        )
    }
}
