package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.PurpleAccent
import java.io.ByteArrayOutputStream
import kotlin.math.min

@Composable
fun OfferLogoBadge(
    iconUrl: String,
    category: String,
    title: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    accentColor: Color = PurpleAccent
) {
    val shape = RoundedCornerShape(cornerRadius)
    val cleanUrl = iconUrl.trim()

    val decodedBitmap = remember(cleanUrl) {
        if (cleanUrl.startsWith("data:image", ignoreCase = true)) {
            try {
                val base64Part = cleanUrl.substringAfter("base64,", "")
                if (base64Part.isNotBlank()) {
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                } else null
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    val isRemoteUrl = cleanUrl.startsWith("http://", ignoreCase = true) ||
        cleanUrl.startsWith("https://", ignoreCase = true)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(accentColor.copy(alpha = 0.18f))
            .border(1.dp, DarkSurfaceBorder.copy(alpha = 0.6f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (category == "SURVEY") Icons.Default.Poll else Icons.Default.InstallMobile,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(size * 0.52f)
        )

        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap,
                contentDescription = "$title logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.04f))
            )
        } else if (isRemoteUrl) {
            AsyncImage(
                model = cleanUrl,
                contentDescription = "$title logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

fun encodeImageUriToDataUrl(
    context: Context,
    uri: Uri,
    targetSizePx: Int = 160
): String? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while ((boundsOpts.outWidth / sampleSize) > targetSizePx * 2 &&
            (boundsOpts.outHeight / sampleSize) > targetSizePx * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val side = min(decoded.width, decoded.height)
        val x = (decoded.width - side) / 2
        val y = (decoded.height - side) / 2
        val squared = Bitmap.createBitmap(decoded, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(squared, targetSizePx, targetSizePx, true)

        val pngStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 100, pngStream)
        val pngBytes = pngStream.toByteArray()

        val result = if (pngBytes.size <= 36_000) {
            "data:image/png;base64," + Base64.encodeToString(pngBytes, Base64.NO_WRAP)
        } else {
            val jpgStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, jpgStream)
            "data:image/jpeg;base64," + Base64.encodeToString(jpgStream.toByteArray(), Base64.NO_WRAP)
        }

        if (scaled !== decoded) scaled.recycle()
        if (squared !== decoded && squared !== scaled) squared.recycle()
        decoded.recycle()

        result
    } catch (_: Exception) {
        null
    }
}
