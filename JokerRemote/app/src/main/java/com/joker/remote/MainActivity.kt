package com.joker.remote

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Bg = Color(0xFF0E0B14)
private val Panel = Color(0xFF1A1526)
private val Key = Color(0xFF2A2338)
private val Gold = Color(0xFFF5B800)
private val Red = Color(0xFFE53935)
private val Ok = Color(0xFF2ECC71)
private val Dim = Color(0xFF9A93A8)

class RemoteState(ctx: Context) {
    val store = Store(ctx)
    var profile by mutableStateOf(store.current)
    var profiles by mutableStateOf(store.profileNames())
    var codes by mutableStateOf(store.codes(store.current))
    var learnMode by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var learning by mutableStateOf<String?>(null)
    var scanning by mutableStateOf(false)
    var useBuiltIn by mutableStateOf(store.useBuiltIn)
    val found = mutableStateListOf<Broadlink>()
    var hubLabel by mutableStateOf("")

    private var hub: Broadlink? = null
    private var learnJob: Job? = null
    private val lock = Mutex()
    private val ir: ConsumerIrManager? =
        ctx.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    val hasBuiltIn: Boolean get() = try { ir?.hasIrEmitter() == true } catch (_: Exception) { false }

    init {
        store.ensureProfile(store.current)
        if (store.hubIp.isNotEmpty() && store.hubMac.length == 12) {
            hub = Broadlink(store.hubIp, store.hubType, Ir.unhex(store.hubMac))
            hubLabel = store.hubIp
        }
    }

    fun refresh() {
        profiles = store.profileNames()
        codes = store.codes(profile)
    }

    fun selectProfile(name: String) {
        store.current = name
        store.ensureProfile(name)
        profile = name
        refresh()
    }

    fun addProfile(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        selectProfile(n)
    }

    fun deleteProfile() {
        store.deleteProfile(profile)
        val rest = store.profileNames().filter { it != profile }
        selectProfile(rest.firstOrNull() ?: "رسيفر 1")
    }

    fun setBuiltIn(v: Boolean) {
        useBuiltIn = v
        store.useBuiltIn = v
    }

    fun pick(b: Broadlink) {
        store.hubIp = b.ip
        store.hubType = b.devType
        store.hubMac = Ir.hex(b.mac)
        hub = b
        hubLabel = b.ip
        setBuiltIn(false)
        message = "تم اختيار الجهاز ${b.ip}"
    }

    suspend fun scan() {
        scanning = true
        found.clear()
        val l = withContext(Dispatchers.IO) {
            try { Broadlink.discover() } catch (_: Exception) { emptyList() }
        }
        found.addAll(l)
        scanning = false
        if (l.isEmpty()) message = "لم يُعثر على جهاز. تأكد أن الهاتف والجهاز على نفس شبكة الواي فاي"
    }

    suspend fun send(id: String) {
        val hex = codes[id]
        if (hex == null) {
            message = "هذا الزر غير مبرمج. فعّل «تعلّم» ثم اضغطه"
            return
        }
        val data = Ir.unhex(hex)
        withContext(Dispatchers.IO) {
            lock.withLock {
                try {
                    if (useBuiltIn && hasBuiltIn) {
                        val d = Ir.toDurations(data)
                        if (d == null) message = "إشارة غير صالحة" else ir!!.transmit(38000, d)
                    } else {
                        val h = hub
                        if (h == null) message = "اختر جهاز Broadlink من الإعدادات أولاً"
                        else if (!h.sendIr(data)) message = "الجهاز رفض الأمر"
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    message = "تعذّر الإرسال. تحقق من اتصال الواي فاي"
                }
            }
        }
    }

    fun startLearn(scope: CoroutineScope, id: String) {
        learnJob?.cancel()
        learnJob = scope.launch { learn(id) }
    }

    fun cancelLearn() {
        learnJob?.cancel()
        learning = null
    }

    private suspend fun learn(id: String) {
        val h = hub
        if (h == null) {
            message = "التعلّم يحتاج جهاز Broadlink. اخترْه من الإعدادات"
            return
        }
        learning = id
        try {
            val entered = withContext(Dispatchers.IO) { lock.withLock { h.enterLearning() } }
            if (!entered) {
                message = "تعذّر تشغيل وضع التعلّم في الجهاز"
                return
            }
            val deadline = System.currentTimeMillis() + 25000
            while (System.currentTimeMillis() < deadline) {
                delay(600)
                val d = withContext(Dispatchers.IO) { lock.withLock { h.checkData() } }
                if (d != null) {
                    store.putCode(profile, id, Ir.hex(d))
                    codes = store.codes(profile)
                    message = "تم حفظ الزر ✓"
                    return
                }
            }
            message = "انتهى الوقت دون التقاط إشارة. حاول مرة أخرى"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message = "فشل التعلّم. تحقق من الاتصال بالجهاز"
        } finally {
            learning = null
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val st = RemoteState(applicationContext)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                App(st)
            }
        }
    }
}

@Composable
fun App(st: RemoteState) {
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(false) }

    LaunchedEffect(st.message) {
        if (st.message != null) {
            delay(2800)
            st.message = null
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1230), Bg)))
            .statusBarsPadding().navigationBarsPadding()
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ريموت جوكر", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.weight(1f))
                Text("تعلّم", color = if (st.learnMode) Gold else Dim, fontSize = 14.sp)
                Spacer(Modifier.size(6.dp))
                Switch(
                    checked = st.learnMode,
                    onCheckedChange = { st.learnMode = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Gold, checkedThumbColor = Bg)
                )
                Spacer(Modifier.size(10.dp))
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Key)
                        .clickable { settings = true },
                    contentAlignment = Alignment.Center
                ) { Text("⚙", color = Color.White, fontSize = 20.sp) }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (p in st.profiles) {
                    val sel = p == st.profile
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(if (sel) Gold else Key)
                            .clickable { st.selectProfile(p) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) { Text(p, color = if (sel) Bg else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                }
            }

            val status = when {
                st.useBuiltIn && st.hasBuiltIn -> "المرسل: IR الهاتف"
                st.hubLabel.isNotEmpty() -> "الجهاز: ${st.hubLabel}"
                else -> "لم يُحدد جهاز. افتح ⚙ الإعدادات"
            }
            Text(
                if (st.learnMode) "وضع التعلّم: اضغط أي زر ثم وجّه الريموت الأصلي نحو الجهاز" else status,
                color = if (st.learnMode) Gold else Dim,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                RemoteBody(st, scope)
            }
        }

        st.message?.let {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp, start = 20.dp, end = 20.dp)
                    .clip(RoundedCornerShape(14.dp)).background(Color(0xFF2E2742))
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) { Text(it, color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center) }
        }
    }

    st.learning?.let { id ->
        AlertDialog(
            onDismissRequest = { st.cancelLearn() },
            containerColor = Panel,
            title = { Text("جارٍ التعلّم…", color = Gold) },
            text = {
                Text(
                    "وجّه الريموت الأصلي نحو جهاز Broadlink (من مسافة قريبة) واضغط الزر المطلوب مرة واحدة.\nالزر: ${labelOf(id)}",
                    color = Color.White
                )
            },
            confirmButton = { TextButton(onClick = { st.cancelLearn() }) { Text("إلغاء", color = Gold) } }
        )
    }

    if (settings) SettingsDialog(st, scope) { settings = false }
}

private fun labelOf(id: String): String = when (id) {
    "power" -> "تشغيل"; "mute" -> "كتم"; "menu" -> "قائمة"
    "vol_up" -> "صوت +"; "vol_down" -> "صوت −"
    "ch_up" -> "قناة +"; "ch_down" -> "قناة −"
    "up" -> "▲"; "down" -> "▼"; "left" -> "◀"; "right" -> "▶"; "ok" -> "OK"
    "back" -> "رجوع"; "exit" -> "خروج"; "info" -> "معلومات"; "fav" -> "مفضلة"
    "red" -> "أحمر"; "green" -> "أخضر"; "yellow" -> "أصفر"; "blue" -> "أزرق"
    else -> id.removePrefix("n")
}

@Composable
private fun RemoteBody(st: RemoteState, scope: CoroutineScope) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .clip(RoundedCornerShape(28.dp)).background(Panel).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RBtn(st, scope, "power", Modifier.weight(1f), bg = Red)
            RBtn(st, scope, "mute", Modifier.weight(1f))
            RBtn(st, scope, "menu", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RBtn(st, scope, "vol_up", Modifier, tall = true, repeat = true)
                RBtn(st, scope, "vol_down", Modifier, tall = true, repeat = true)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RBtn(st, scope, "ch_up", Modifier, tall = true, repeat = true)
                RBtn(st, scope, "ch_down", Modifier, tall = true, repeat = true)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {}
            RBtn(st, scope, "up", Modifier.weight(1f), repeat = true)
            Box(Modifier.weight(1f)) {}
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RBtn(st, scope, "left", Modifier.weight(1f), repeat = true)
            RBtn(st, scope, "ok", Modifier.weight(1f), bg = Color(0xFF3B3150))
            RBtn(st, scope, "right", Modifier.weight(1f), repeat = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {}
            RBtn(st, scope, "down", Modifier.weight(1f), repeat = true)
            Box(Modifier.weight(1f)) {}
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RBtn(st, scope, "back", Modifier.weight(1f))
            RBtn(st, scope, "exit", Modifier.weight(1f))
            RBtn(st, scope, "info", Modifier.weight(1f))
            RBtn(st, scope, "fav", Modifier.weight(1f))
        }
        for (row in listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (n in row) RBtn(st, scope, "n$n", Modifier.weight(1f))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {}
            RBtn(st, scope, "n0", Modifier.weight(1f))
            Box(Modifier.weight(1f)) {}
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RBtn(st, scope, "red", Modifier.weight(1f), bg = Color(0xFFB71C1C))
            RBtn(st, scope, "green", Modifier.weight(1f), bg = Color(0xFF1B7F3A))
            RBtn(st, scope, "yellow", Modifier.weight(1f), bg = Color(0xFFB8900B))
            RBtn(st, scope, "blue", Modifier.weight(1f), bg = Color(0xFF1E4FA8))
        }
    }
}

@Composable
private fun RBtn(
    st: RemoteState,
    scope: CoroutineScope,
    id: String,
    modifier: Modifier,
    bg: Color = Key,
    tall: Boolean = false,
    repeat: Boolean = false
) {
    val learned = st.codes.containsKey(id)
    var down by remember { mutableStateOf(false) }
    val learnMode = st.learnMode
    Box(
        modifier
            .height(if (tall) 66.dp else 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (down) Gold.copy(alpha = 0.45f) else bg)
            .border(
                BorderStroke(if (learnMode) 1.5.dp else 0.dp, if (learnMode) Gold else Color.Transparent),
                RoundedCornerShape(16.dp)
            )
            .pointerInput(id, learnMode) {
                detectTapGestures(
                    onPress = {
                        down = true
                        var job: Job? = null
                        if (!learnMode) {
                            job = scope.launch {
                                st.send(id)
                                if (repeat) {
                                    delay(450)
                                    while (true) {
                                        st.send(id)
                                        delay(180)
                                    }
                                }
                            }
                        }
                        tryAwaitRelease()
                        job?.cancel()
                        down = false
                    },
                    onTap = { if (learnMode) st.startLearn(scope, id) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            labelOf(id),
            color = Color.White,
            fontSize = if (id.startsWith("n") && id.length == 2) 22.sp else 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (learned) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(7.dp).size(7.dp)
                    .clip(CircleShape).background(Ok)
            )
        }
    }
}

@Composable
private fun SettingsDialog(st: RemoteState, scope: CoroutineScope, onClose: () -> Unit) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Panel,
        title = { Text("الإعدادات", color = Gold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1) جهاز الإرسال", color = Gold, fontWeight = FontWeight.Bold)
                Text(
                    "الرسيفرات تعمل بالأشعة تحت الحمراء. بما أن هاتفك لا يحتوي مرسل IR، استخدم جهاز Broadlink (RM mini / RM4) على نفس شبكة الواي فاي.",
                    color = Dim, fontSize = 13.sp
                )
                TextButton(onClick = { scope.launch { st.scan() } }) {
                    Text(if (st.scanning) "جارٍ البحث…" else "ابحث عن جهاز Broadlink", color = Gold)
                }
                for (b in st.found) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Key)
                            .clickable { st.pick(b) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("جهاز Broadlink  ${b.ip}", color = Color.White, fontSize = 14.sp)
                    }
                }
                if (st.hasBuiltIn) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = st.useBuiltIn, onClick = { st.setBuiltIn(true) })
                        Text("استخدم مرسل IR المدمج بالهاتف", color = Color.White, fontSize = 14.sp)
                    }
                }

                Text("2) الرسيفرات", color = Gold, fontWeight = FontWeight.Bold)
                Text("كل رسيفر له صفحة أزرار خاصة به. الحالي: ${st.profile}", color = Dim, fontSize = 13.sp)
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم رسيفر جديد") },
                    singleLine = true
                )
                Row {
                    TextButton(onClick = { st.addProfile(newName); newName = "" }) { Text("إضافة", color = Gold) }
                    TextButton(onClick = { st.deleteProfile() }) { Text("حذف الحالي", color = Red) }
                }

                Text("3) طريقة التعلّم", color = Gold, fontWeight = FontWeight.Bold)
                Text(
                    "فعّل مفتاح «تعلّم» في الشاشة الرئيسية، اضغط الزر في التطبيق، ثم وجّه الريموت الأصلي للرسيفر نحو جهاز Broadlink واضغط الزر المقابل. النقطة الخضراء تعني أن الزر محفوظ. هذه الطريقة تعمل مع أي رسيفر (ميديا ستار وغيره).",
                    color = Dim, fontSize = 13.sp
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("تم", color = Gold) } }
    )
}
