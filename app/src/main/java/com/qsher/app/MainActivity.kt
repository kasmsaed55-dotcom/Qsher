package com.qsher.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), Host {

    private lateinit var st: AppState
    private val scope = MainScope()
    private val queue = ArrayDeque<Intent>()

    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        scope.launch {
            st.refresh()
            pump()
        }
    }

    private val picker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            queue.clear()
            uris.forEach { queue.add(Actions.installIntent(it)) }
            pump()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        st = AppState(applicationContext)
        setContent { QApp(st, this) }
    }

    override fun onResume() {
        super.onResume()
        scope.launch { st.refresh() }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun pump() {
        val next = queue.removeFirstOrNull() ?: return
        try {
            launcher.launch(next)
        } catch (e: Exception) {
            toast("تعذّر فتح نافذة النظام لهذا العنصر")
            pump()
        }
    }

    // ------------------------------------------------------------ Host

    override fun share(items: List<AppItem>) {
        if (items.isEmpty()) { toast("حدد تطبيقاً واحداً على الأقل"); return }
        scope.launch {
            st.progress = 0f
            st.busyText = "جارٍ تجهيز الملفات للمشاركة…"
            try {
                val uris = Actions.prepareShare(this@MainActivity, items)
                st.busyText = null
                Actions.share(this@MainActivity, uris)
            } catch (e: Exception) {
                st.busyText = null
                toast("تعذّرت المشاركة: " + (e.message ?: ""))
            }
        }
    }

    override fun backup(items: List<AppItem>) {
        if (items.isEmpty()) { toast("لا توجد تطبيقات للنسخ"); return }
        scope.launch {
            st.progress = 0f
            st.busyText = "جارٍ النسخ الاحتياطي لـ ${items.size} تطبيقاً…"
            try {
                val entry = Actions.backup(this@MainActivity, items) { st.progress = it }
                st.addHistory(entry)
                toast("تم الحفظ في: " + entry.folder)
            } catch (e: Exception) {
                toast("تعذّر النسخ الاحتياطي: " + (e.message ?: ""))
            } finally {
                st.busyText = null
            }
        }
    }

    override fun uninstall(items: List<AppItem>) {
        val targets = items.filter { !it.isSystem && it.pkg != packageName }
        if (targets.isEmpty()) { toast("لا توجد تطبيقات قابلة للحذف"); return }
        queue.clear()
        targets.forEach { queue.add(Actions.deleteIntent(it.pkg)) }
        pump()
    }

    override fun restore() {
        picker.launch(arrayOf(Actions.APK_MIME, "application/octet-stream"))
    }

    override fun open(pkg: String) {
        val i = packageManager.getLaunchIntentForPackage(pkg)
        if (i != null) startActivity(i) else toast("لا يمكن فتح هذا التطبيق")
    }

    override fun info(pkg: String) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    }
}

@Composable
fun QApp(st: AppState, host: Host) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Q.Gold, background = Q.Bg, surface = Q.S1)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BackHandler(enabled = st.screen != Screen.Home) {
                if (!st.goBack()) st.go(Screen.Home, root = true)
            }
            Box(Modifier.fillMaxSize().background(Q.Bg)) {
                when (st.screen) {
                    Screen.Home -> HomeScreen(st, host)
                    Screen.Apps -> AppsScreen(st, host)
                    Screen.Share -> ShareScreen(st, host)
                    Screen.Uninstall -> UninstallScreen(st, host)
                    Screen.Backup -> BackupScreen(st, host)
                    Screen.Storage -> StorageScreen(st, host)
                    Screen.Detail -> DetailScreen(st, host)
                    Screen.Settings -> SettingsScreen(st, host)
                }
                val busy = st.busyText
                if (busy != null) {
                    Box(
                        Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(enabled = true, onClick = {}),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            Modifier.padding(32.dp).panel(22.dp, Q.S1, Color(0x66E8C766)).padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            T(busy, 15, FontWeight.Bold, maxLines = 2)
                            VS(14)
                            if (st.progress > 0f) {
                                LinearProgressIndicator(
                                    progress = { st.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = Q.Gold,
                                    trackColor = Color(0xFF1B2D25),
                                )
                            } else {
                                LinearProgressIndicator(Modifier.fillMaxWidth(), color = Q.Gold, trackColor = Color(0xFF1B2D25))
                            }
                        }
                    }
                }
            }
        }
    }
}
