package com.qsher.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Screen { Home, Apps, Share, Uninstall, Backup, Storage, Detail, Settings }

interface Host {
    fun share(items: List<AppItem>)
    fun backup(items: List<AppItem>)
    fun uninstall(items: List<AppItem>)
    fun restore()
    fun open(pkg: String)
    fun info(pkg: String)
}

class AppState(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("qsher", Context.MODE_PRIVATE)
    private val backStack = ArrayList<Screen>()

    var apps by mutableStateOf<List<AppItem>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    val selected = mutableStateListOf<String>()

    var screen by mutableStateOf(Screen.Home)
        private set
    var detailPkg by mutableStateOf<String?>(null)

    var showSystem by mutableStateOf(prefs.getBoolean("showSystem", false))
        private set
    var confirmDelete by mutableStateOf(prefs.getBoolean("confirmDelete", true))
        private set

    var busyText by mutableStateOf<String?>(null)
    var progress by mutableStateOf(0f)
    var history by mutableStateOf(Repo.readHistory(prefs))
        private set

    val userApps: List<AppItem> get() = apps.filter { !it.isSystem }
    fun selectedItems(): List<AppItem> = apps.filter { it.pkg in selected }

    fun go(s: Screen, root: Boolean = false) {
        if (root) backStack.clear() else backStack.add(screen)
        screen = s
    }

    fun goBack(): Boolean {
        if (backStack.isEmpty()) return false
        screen = backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun openDetail(pkg: String) {
        detailPkg = pkg
        go(Screen.Detail)
    }

    fun toggle(pkg: String) {
        if (pkg in selected) selected.remove(pkg) else selected.add(pkg)
    }

    fun updateShowSystem(v: Boolean) {
        showSystem = v
        prefs.edit().putBoolean("showSystem", v).apply()
    }

    fun updateConfirmDelete(v: Boolean) {
        confirmDelete = v
        prefs.edit().putBoolean("confirmDelete", v).apply()
    }

    fun addHistory(e: BackupEntry) {
        val list = listOf(e) + history
        history = list.take(8)
        Repo.writeHistory(prefs, history)
    }

    suspend fun refresh() {
        val list = withContext(Dispatchers.IO) { Repo.loadApps(ctx) }
        apps = list
        loading = false
        val names = list.map { it.pkg }.toSet()
        selected.retainAll(names)
    }
}
