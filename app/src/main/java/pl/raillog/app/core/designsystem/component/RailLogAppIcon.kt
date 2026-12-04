package pl.raillog.app.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap

@Composable
fun RailLogAppIcon(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val launcherIcon = remember(context) {
        context.applicationInfo.loadIcon(context.packageManager)
            .toBitmap(width = 192, height = 192)
            .asImageBitmap()
    }
    Image(launcherIcon, contentDescription = "Logo RailLog", modifier = modifier)
}
