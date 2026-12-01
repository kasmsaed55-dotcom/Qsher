package com.qsher.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Actions {
    const val APK_MIME = "application/vnd.android.package-archive"

    private fun safe(s: String): String = s.replace(Regex("[^\\p{L}\\p{N}._-]"), "_")

    private fun fileName(app: AppItem, index: Int): String {
        val base = safe(app.label) + "_" + app.pkg
        return if (index == 0) "$base.apk" else "${base}_split$index.apk"
    }

    /** Copies the APK files of the given apps into the app cache and returns shareable content URIs. */
    suspend fun prepareShare(ctx: Context, items: List<AppItem>): ArrayList<Uri> = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "share")
        dir.deleteRecursively()
        dir.mkdirs()
        val uris = ArrayList<Uri>()
        for (app in items) {
            for ((i, path) in app.apkPaths.withIndex()) {
                val out = File(dir, fileName(app, i))
                File(path).inputStream().use { input -> out.outputStream().use { input.copyTo(it) } }
                uris.add(FileProvider.getUriForFile(ctx, ctx.packageName + ".files", out))
            }
        }
        uris
    }

    fun share(ctx: Context, uris: ArrayList<Uri>) {
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = APK_MIME
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, "مشاركة التطبيقات"))
    }

    /** Saves the APK files of the given apps to Downloads/Qsher/<timestamp>/ using MediaStore. */
    suspend fun backup(ctx: Context, items: List<AppItem>, onProgress: (Float) -> Unit): BackupEntry =
        withContext(Dispatchers.IO) {
            val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
            val rel = "Download/Qsher/$stamp"
            val files = ArrayList<Triple<AppItem, Int, String>>()
            for (app in items) for ((i, p) in app.apkPaths.withIndex()) files.add(Triple(app, i, p))
            var total = 0L
            var done = 0
            for ((app, i, path) in files) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName(app, i))
                    put(MediaStore.MediaColumns.MIME_TYPE, APK_MIME)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, rel)
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    ctx.contentResolver.openOutputStream(uri)?.use { out ->
                        File(path).inputStream().use { it.copyTo(out) }
                    }
                    total += File(path).length()
                }
                done++
                onProgress(done.toFloat() / files.size)
            }
            BackupEntry(System.currentTimeMillis(), items.size, total, rel)
        }

    fun installIntent(uri: Uri): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, APK_MIME)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun deleteIntent(pkg: String): Intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:$pkg")
        putExtra(Intent.EXTRA_RETURN_RESULT, true)
    }
}
