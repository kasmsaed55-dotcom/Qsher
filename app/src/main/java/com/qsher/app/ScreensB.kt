package com.qsher.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// ============================================================ 6. Backup

@Composable
fun BackupScreen(st: AppState, host: Host) {
    val user = st.userApps
    val sel = st.selectedItems().filter { !it.isSystem }
    var onlySelected by remember { mutableStateOf(true) }
    val target = if (onlySelected && sel.isNotEmpty()) sel else user
    val last = st.history.firstOrNull()

    Frame(st, Screen.Backup) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            T("النسخ الاحتياطي", 22, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            BrandChip()
        }
        VS(14)

        val shape = RoundedCornerShape(24.dp)
        Row(
            Modifier.fillMaxWidth().clip(shape).background(Q.HeroBrush).border(1.dp, Color(0x66E8C766), shape).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tile3D("backup", Tone.Gold, 76.dp)
            HS(16)
            Column(Modifier.weight(1f)) {
                T("آخر نسخة احتياطية", 13, color = Color(0xFFD5F2E4))
                T(if (last == null) "لا توجد بعد" else fmtDate(last.ts), 20, FontWeight.ExtraBold, Color.White)
                if (last != null) T("${last.count} تطبيقاً · " + Fmt.ltr(Fmt.size(last.bytes)), 12, color = Color(0xFFD5F2E4))
            }
        }
        VS(12)
        GoldButton(
            "نسخ احتياطي لـ ${target.size} تطبيقاً", "backup", Modifier.fillMaxWidth(),
            enabled = target.isNotEmpty(),
        ) { host.backup(target) }
        VS(14)

        T("ماذا تريد أن تحفظ؟", 16, FontWeight.ExtraBold)
        VS(8)
        Column(Modifier.fillMaxWidth().panel(18.dp)) {
            SwitchRow(
                "التطبيقات المحددة فقط",
                if (sel.isEmpty()) "لم تحدد شيئاً، سيُحفظ كل ما ثبّتَّه" else "${sel.size} تطبيقات محددة في القائمة",
                onlySelected,
            ) { onlySelected = it }
        }
        VS(14)

        T("مكان الحفظ", 16, FontWeight.ExtraBold)
        VS(8)
        Row(Modifier.fillMaxWidth().panel(18.dp, Color(0xFF0E2F25), Q.Gold).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile3D("phone", Tone.Emerald, 40.dp)
            HS(12)
            Column(Modifier.weight(1f)) {
                T("التخزين الداخلي", 14, FontWeight.Bold)
                T(Fmt.ltr("Download/Qsher/"), 12, color = Q.Mu)
            }
            QIcon("check", 20.dp, Q.GoldL, 2.4f)
        }
        VS(14)

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            T("النسخ السابقة", 16, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Q.S2).border(1.dp, Color(0x66E8C766), RoundedCornerShape(12.dp))
                    .clickable { host.restore() }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QIcon("restore", 16.dp, Q.GoldL)
                HS(6)
                T("استعادة من ملف APK", 12, FontWeight.Bold, Q.GoldL)
            }
        }
        VS(8)
        if (st.history.isEmpty()) {
            T("ستظهر هنا النسخ التي تحفظها.", 13, color = Q.Mu)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (h in st.history) {
                Row(
                    Modifier.fillMaxWidth().height(52.dp).panel(16.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        T("نسخة " + fmtDate(h.ts), 14, FontWeight.Bold)
                        T("${h.count} تطبيقاً · " + Fmt.ltr(Fmt.size(h.bytes)), 12, color = Q.Mu)
                    }
                }
            }
        }
        VS(16)
    }
}

@Composable
fun SwitchRow(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            T(title, 14, FontWeight.Bold)
            T(sub, 12, color = Q.Mu, maxLines = 2)
        }
        HS(10)
        val shape = RoundedCornerShape(15.dp)
        Box(
            Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(shape)
                .background(if (on) Brush.linearGradient(listOf(Q.EmL, Color(0xFF047857)), start = Offset.Zero, end = Offset.Infinite) else Brush.linearGradient(listOf(Color(0xFF1B2D25), Color(0xFF1B2D25))))
                .border(1.dp, if (on) Q.Gold else Color(0xFF3B5247), shape),
        ) {
            Box(
                Modifier
                    .align(if (on) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 3.dp)
                    .size(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) Q.GoldBrush else Brush.linearGradient(listOf(Q.Mu, Q.Mu)))
            )
        }
    }
}

// ============================================================ 7. Storage analysis

@Composable
fun StorageScreen(st: AppState, host: Host) {
    val stor = remember(st.apps) { Repo.storage() }
    val user = remember(st.apps) { st.apps.filter { !it.isSystem } }
    val apps = user.sumOf { it.sizeBytes }
    val other = (stor.used - apps).coerceAtLeast(0L)
    val total = stor.total.coerceAtLeast(1L)
    val top = remember(user) { user.sortedByDescending { it.sizeBytes }.take(5) }
    val maxSize = (top.firstOrNull()?.sizeBytes ?: 1L).coerceAtLeast(1L)
    val top5 = top.sumOf { it.sizeBytes }

    Frame(st, Screen.Storage) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            T("تحليل التخزين", 22, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            BrandChip()
        }
        VS(14)

        Row(Modifier.fillMaxWidth().panel(24.dp, Q.S1, Color(0x47E8C766)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(140.dp)) {
                    val sw = 20.dp.toPx()
                    val d = this.size.width - sw
                    val tl = Offset(sw / 2, sw / 2)
                    val sz = Size(d, d)
                    drawArc(Color(0xFF1B2D25), 0f, 360f, false, tl, sz, style = Stroke(sw))
                    val a = 360f * apps / total
                    val o = 360f * other / total
                    drawArc(Q.Em, -90f, a, false, tl, sz, style = Stroke(sw))
                    drawArc(Q.Gold, -90f + a, o, false, tl, sz, style = Stroke(sw))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T(Fmt.ltr(Fmt.size(stor.used)), 20, FontWeight.ExtraBold)
                    T(Fmt.ltr("من " + Fmt.size(stor.total)), 11, color = Q.Mu)
                }
            }
            HS(14)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Legend("التطبيقات", Fmt.size(apps), Q.Em)
                Legend("ملفات وأخرى", Fmt.size(other), Q.Gold)
                Legend("المساحة الحرة", Fmt.size(stor.free), Color(0xFF3B5247))
            }
        }
        VS(6)
        T("حجم التطبيقات هنا هو حجم ملفات التثبيت، ولا يشمل بياناتها.", 11, color = Q.Mu, maxLines = 2)
        VS(12)

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            T("الأكثر استهلاكاً للمساحة", 16, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            T("كل التطبيقات", 13, FontWeight.Bold, Q.GoldL, Modifier.clickable { st.go(Screen.Apps, root = true) })
        }
        VS(10)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (a in top) {
                Row(Modifier.fillMaxWidth().clickable { st.openDetail(a.pkg) }, verticalAlignment = Alignment.CenterVertically) {
                    AppIconImg(a.pkg, 38.dp)
                    HS(12)
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth()) {
                            T(a.label, 13, FontWeight.Bold, modifier = Modifier.weight(1f))
                            T(Fmt.ltr(Fmt.size(a.sizeBytes)), 13, FontWeight.Bold, Q.GoldL)
                        }
                        VS(5)
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1B2D25))) {
                            Box(
                                Modifier
                                    .fillMaxWidth(a.sizeBytes.toFloat() / maxSize)
                                    .height(8.dp)
                                    .background(Brush.horizontalGradient(listOf(Q.EmL, Q.Gold)))
                            )
                        }
                    }
                }
            }
        }
        VS(14)

        Row(
            Modifier.fillMaxWidth().panel(18.dp, Color(0xFF0E2F25), Color(0x66E8C766)).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tile3D("storage", Tone.Gold, 46.dp)
            HS(12)
            Column(Modifier.weight(1f)) {
                T("أكبر 5 تطبيقات: " + Fmt.ltr(Fmt.size(top5)), 14, FontWeight.ExtraBold)
                T("راجعها وأزل ما لا تحتاجه", 12, color = Color(0xFFBFE3D2))
            }
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Q.GoldBrush).clickable { st.go(Screen.Uninstall) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) { T("مراجعة", 13, FontWeight.ExtraBold, Q.Dark) }
        }
        VS(16)
    }
}

@Composable
private fun Legend(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(color))
        HS(8)
        T(label, 13, FontWeight.SemiBold, modifier = Modifier.weight(1f))
        T(Fmt.ltr(value), 13, FontWeight.ExtraBold, Q.GoldL)
    }
}

// ============================================================ 8. App details

@Composable
fun DetailScreen(st: AppState, host: Host) {
    val ctx = LocalContext.current
    val app = st.apps.firstOrNull { it.pkg == st.detailPkg }
    val perms = remember(st.detailPkg) { st.detailPkg?.let { Repo.permissionCount(ctx, it) } ?: 0 }

    Frame(st, Screen.Apps) {
        Header("تفاصيل التطبيق") { if (!st.goBack()) st.go(Screen.Apps, root = true) }
        VS(14)
        if (app == null) {
            T("التطبيق غير موجود (ربما أُزيل).", 14, color = Q.Mu)
            return@Frame
        }
        Column(
            Modifier.fillMaxWidth().panel(24.dp, Color(0xFF0E1F18), Color(0x4DE8C766)).padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIconImg(app.pkg, 84.dp)
            VS(10)
            T(app.label, 22, FontWeight.ExtraBold, align = TextAlign.Center)
            T(Fmt.ltr(app.pkg + " · v" + app.version), 12, color = Q.Mu, align = TextAlign.Center)
        }
        VS(12)

        Column(Modifier.fillMaxWidth().panel(20.dp).padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                T("حجم التثبيت", 14, FontWeight.Bold, modifier = Modifier.weight(1f))
                T(Fmt.ltr(Fmt.size(app.sizeBytes)), 22, FontWeight.ExtraBold, Q.GoldL)
            }
            if (app.apkPaths.size > 1) {
                VS(4)
                T("${app.apkPaths.size} ملفات (أجزاء مقسّمة)", 12, color = Q.Mu)
            }
        }
        VS(12)

        Column(Modifier.fillMaxWidth().panel(20.dp)) {
            InfoRow("تاريخ التثبيت", fmtDate(app.installTime), false)
            InfoRow("آخر تحديث", fmtDate(app.updateTime), true)
            InfoRow("المصدر", Repo.installerName(app.installer), true)
            InfoRow("الأذونات المطلوبة", perms.toString(), true)
            InfoRow("النوع", if (app.isSystem) "تطبيق نظام" else "تطبيق مثبّت", true)
        }
        VS(14)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailAction("مشاركة", "share", Tone.Emerald, Modifier.weight(1f)) { host.share(listOf(app)) }
            DetailAction("نسخ", "backup", Tone.Gold, Modifier.weight(1f)) { host.backup(listOf(app)) }
            DetailAction(if (app.canLaunch) "فتح" else "معلومات", if (app.canLaunch) "open" else "info", Tone.Dark, Modifier.weight(1f)) {
                if (app.canLaunch) host.open(app.pkg) else host.info(app.pkg)
            }
            if (!app.isSystem) {
                DetailAction("حذف", "trash", Tone.Red, Modifier.weight(1f)) { host.uninstall(listOf(app)) }
            } else {
                Box(Modifier.weight(1f))
            }
        }
        VS(16)
    }
}

@Composable
private fun InfoRow(k: String, v: String, divider: Boolean) {
    Column {
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x0FFFFFFF)))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            T(k, 14, color = Q.Mu)
            HS(10)
            T(v, 14, FontWeight.Bold, modifier = Modifier.weight(1f), align = TextAlign.End)
        }
    }
}

@Composable
private fun DetailAction(label: String, icon: String, tone: Tone, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Tile3D(icon, tone, 52.dp)
        VS(6)
        T(label, 12, FontWeight.Bold)
    }
}

// ============================================================ 9. Settings

@Composable
fun SettingsScreen(st: AppState, host: Host) {
    Frame(st, Screen.Settings) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            T("الإعدادات", 22, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            BrandChip()
        }
        VS(14)

        T("العرض", 13, FontWeight.Bold, Q.GoldL)
        VS(6)
        Column(Modifier.fillMaxWidth().panel(20.dp)) {
            SwitchRow("إظهار تطبيقات النظام", "ضمن قائمة «الكل» في شاشة التطبيقات", st.showSystem) { st.updateShowSystem(it) }
        }
        VS(14)

        T("الأمان", 13, FontWeight.Bold, Q.GoldL)
        VS(6)
        Column(Modifier.fillMaxWidth().panel(20.dp)) {
            SwitchRow("تأكيد قبل إلغاء التثبيت", "نافذة تأكيد من Qـ sher قبل أي حذف جماعي", st.confirmDelete) { st.updateConfirmDelete(it) }
        }
        VS(14)

        T("عن التطبيق", 13, FontWeight.Bold, Q.GoldL)
        VS(6)
        Column(Modifier.fillMaxWidth().panel(20.dp).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QIcon("shield", 20.dp, Q.GoldL)
                HS(10)
                T("لا يجمع Qـ sher أي بيانات ولا يتصل بالإنترنت.", 13, maxLines = 2)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                QIcon("lock", 20.dp, Q.GoldL)
                HS(10)
                T("الحذف يمر دائماً عبر نافذة التأكيد الرسمية في Android.", 13, maxLines = 2)
            }
        }
        VS(16)

        Row(
            Modifier.fillMaxWidth().panel(20.dp, Color(0xFF0B2F24), Color(0x66E8C766)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QLogo(52.dp)
            HS(12)
            Column {
                QName(20)
                T("الإصدار 1.0 · مركز إدارة التطبيقات", 12, color = Color(0xFFBFE3D2))
            }
        }
        VS(16)
    }
}
