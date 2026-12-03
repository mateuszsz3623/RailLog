package pl.raillog.app.core.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

fun createShareCardIntent(context: Context, imageFile: File): Intent {
    require(imageFile.isFile && imageFile.extension.equals("png", ignoreCase = true)) {
        "Plik udostępniania PNG nie istnieje."
    }
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        imageFile
    )
    return Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, "RailLog", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

fun shareCardChooserIntent(context: Context, imageFile: File): Intent =
    Intent.createChooser(createShareCardIntent(context, imageFile), "Udostępnij kartę RailLog")
