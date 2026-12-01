package com.qsher.app

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File
import java.util.Locale

data class AppItem(
    val pkg: String,
    val label: String,
    val version: String,
    val sizeBytes: Long,
    val isSystem: Boolean,
    val installTime: Long,
    val updateTime: Long,
    val apkPaths: List<String>,
    val installer: String?,
    val canLaunch: Boolean,
)

data class StorageInfo(val total: Long, val free: Long) {
    val used: Long get() = total - free
}

data class BackupEntry(val ts: Long, val count: Int, val bytes: Long, val folder: String)

object Fmt {
    fun size(b: Long): String = when {
        b >= (1L shl 30) -> String.format(Locale.US, "%.1f GB", b / 1073741824.0)
        b >= (1L shl 20) -> String.format(Locale.US, "%d MB", b / 1048576L)
        else -> String.format(Locale.US, "%d KB", b / 1024L)
    }

    /** Wrap mixed Latin/Arabic text so numbers and units keep left-to-right order inside RTL text. */
    fun ltr(s: String): String = "‪" + s + "‬"
}

object Repo {
    @Suppress("DEPRECATION")
    fun loadApps(ctx: Context): List<AppItem> {
        val pm = ctx.packageManager
        val out = ArrayList<AppItem>()
        for (pi in pm.getInstalledPackages(0)) {
            val ai = pi.applicationInfo ?: continue
            val sys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            val paths = ArrayList<String>()
            ai.sourceDir?.let { paths.add(it) }
            ai.splitSourceDirs?.let { paths.addAll(it) }
            val size = paths.sumOf { File(it).length() }
            val installer: String? = try {
                if (Build.VERSION.SDK_INT >= 30) {
                    pm.getInstallSourceInfo(pi.packageName).installingPackageName
                } else {
                    pm.getInstallerPackageName(pi.packageName)
                }
            } catch (e: Exception) {
                null
            }
            out.add(
                AppItem(
                    pkg = pi.packageName,
                    label = ai.loadLabel(pm).toString(),
                    version = pi.versionName ?: "",
                    sizeBytes = size,
                    isSystem = sys,
                    installTime = pi.firstInstallTime,
                    updateTime = pi.lastUpdateTime,
                    apkPaths = paths,
                    installer = installer,
                    canLaunch = pm.getLaunchIntentForPackage(pi.packageName) != null,
                )
            )
        }
        return out.sortedBy { it.label.lowercase() }
    }

    @Suppress("DEPRECATION")
    fun permissionCount(ctx: Context, pkg: String): Int = try {
        ctx.packageManager.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS).requestedPermissions?.size ?: 0
    } catch (e: Exception) {
        0
    }

    fun storage(): StorageInfo {
        val s = StatFs(Environment.getDataDirectory().path)
        return StorageInfo(s.totalBytes, s.availableBytes)
    }

    fun installerName(pkg: String?): String = when {
        pkg == null -> "تثبيت يدوي (ملف APK)"
        pkg == "com.android.vending" -> "متجر Google Play"
        pkg.contains("packageinstaller") -> "تثبيت يدوي (ملف APK)"
        else -> pkg
    }

    fun readHistory(p: SharedPreferences): List<BackupEntry> {
        val raw = p.getString("history", "") ?: ""
        val out = ArrayList<BackupEntry>()
        for (line in raw.lines()) {
            val f = line.split("|")
            if (f.size != 4) continue
            val ts = f[0].toLongOrNull() ?: continue
            out.add(BackupEntry(ts, f[1].toIntOrNull() ?: 0, f[2].toLongOrNull() ?: 0L, f[3]))
        }
        return out
    }

    fun writeHistory(p: SharedPreferences, list: List<BackupEntry>) {
        val raw = list.take(8).joinToString("\n") { "${it.ts}|${it.count}|${it.bytes}|${it.folder}" }
        p.edit().putString("history", raw).apply()
    }
}
