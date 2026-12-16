package com.git2320.JDM.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

fun fileProviderUri(context: Context, file: File): android.net.Uri =
    FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)

fun shareFile(context: Context, file: File) {
    try {
        val uri = fileProviderUri(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeForExtension(file.extension)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    } catch (_: Throwable) {
    }
}

fun openFileExternally(context: Context, file: File): Boolean {
    return try {
        val uri = fileProviderUri(context, file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeForExtension(file.extension))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Throwable) {
        false
    }
}

fun isMediaFile(file: File): Boolean {
    val type = mediaTypeForExtension(file.extension)
    return type == "video" || type == "audio"
}
