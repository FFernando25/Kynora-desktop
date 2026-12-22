package com.kynora.desktop.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

const val LOGO = "brand/kynora_logo_official.png"
const val EMBLEM = "brand/kynora_emblem.png"

private fun decode(maxSide: Int, open: () -> InputStream?): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    open()?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
}.getOrNull()

private fun load(context: Context, source: String, maxSide: Int) = decode(maxSide) {
    if (source.startsWith("brand/")) context.assets.open(source) else context.contentResolver.openInputStream(Uri.parse(source))
}

/** Carrega um asset ou URI fora da thread de interface. */
@Composable
fun rememberImage(source: String, maxSide: Int = 2048): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val image by produceState<ImageBitmap?>(null, source, maxSide) {
        value = withContext(Dispatchers.IO) { load(context, source, maxSide) }
    }
    return image
}

@Composable
fun Emblem(size: Dp, modifier: Modifier = Modifier) {
    rememberImage(EMBLEM)?.let {
        Image(it, contentDescription = "KYNORA", modifier = modifier.size(size), contentScale = ContentScale.Fit)
    }
}
