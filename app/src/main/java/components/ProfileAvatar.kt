package com.batstate.triketrack.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Danger
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

/** Small in-memory cache so photos don't re-download on every screen. */
private val avatarCache = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

private suspend fun loadAvatar(url: String): ImageBitmap? {
    avatarCache.get(url)?.let { return it }
    return withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
            }
            try {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            } finally {
                conn.disconnect()
            }
        }.getOrNull()?.also { avatarCache.put(url, it) }
    }
}

/** Reads a picked image, shrinks it to max 512 px and returns JPEG bytes (about 50–150 KB). */
private suspend fun prepareAvatarJpeg(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val source: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val longest = max(info.size.width, info.size.height)
            if (longest > 1024) {
                val scale = 1024f / longest
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
    // Center-crop to a square, then scale to 512 x 512
    val side = minOf(source.width, source.height)
    val square = Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
    val target = if (side > 512) Bitmap.createScaledBitmap(square, 512, 512, true) else square
    ByteArrayOutputStream().use { out ->
        target.compress(Bitmap.CompressFormat.JPEG, 85, out)
        out.toByteArray()
    }
}

/** Round profile photo, or initials when there's no photo. */
@Composable
fun AvatarImage(
    avatarUrl: String?,
    initials: String,
    size: Dp,
    background: Color,
    initialsColor: Color,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = avatarUrl?.let { avatarCache.get(it) }, avatarUrl) {
        value = avatarUrl?.let { loadAvatar(it) }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        val img = bitmap
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(initials, color = initialsColor, fontFamily = PaytoneOne, fontSize = (size.value * 0.34f).sp)
        }
    }
}

/**
 * Profile photo with a small camera badge. Tapping opens a menu to choose a new photo from
 * the gallery or remove the current one. Uses Android's photo picker (no storage permission).
 *
 * [onUpload] receives ready-to-upload JPEG bytes; [onRemove] removes the photo.
 * Both should return null on success or an error message.
 */
@Composable
fun EditableAvatar(
    avatarUrl: String?,
    initials: String,
    background: Color,
    initialsColor: Color,
    badgeColor: Color,
    badgeIconTint: Color,
    onUpload: suspend (ByteArray) -> String?,
    onRemove: suspend () -> String?,
    onError: (String) -> Unit,
    size: Dp = 64.dp
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val error = runCatching { prepareAvatarJpeg(context, uri) }
                .fold(
                    onSuccess = { bytes -> onUpload(bytes) },
                    onFailure = { "Couldn't read that photo. Try another one." }
                )
            if (error != null) onError(error)
            busy = false
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clickable(enabled = !busy) { showMenu = true }
    ) {
        AvatarImage(avatarUrl, initials, size, background, initialsColor)
        if (busy) {
            Box(
                Modifier
                    .size(size)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
                .size(24.dp)
                .background(badgeColor, CircleShape)
                .border(2.dp, Tk.card, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.Edit, "Change photo", tint = badgeIconTint, modifier = Modifier.size(12.dp))
        }
    }

    if (showMenu) {
        Dialog(onDismissRequest = { showMenu = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Tk.card, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Profile photo", color = Tk.ink, fontFamily = PaytoneOne, fontSize = 18.sp)
                Text(
                    "Use a clear photo of your face so riders and passengers can recognize you.",
                    color = Tk.muted,
                    fontFamily = Nunito,
                    fontSize = 13.sp
                )
                MenuButton("Choose from gallery", Teal, White) {
                    showMenu = false
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                if (avatarUrl != null) {
                    MenuButton("Remove photo", Tk.soft, Danger) {
                        showMenu = false
                        busy = true
                        scope.launch {
                            onRemove()?.let(onError)
                            busy = false
                        }
                    }
                }
                MenuButton("Cancel", Tk.soft, Tk.ink) { showMenu = false }
            }
        }
    }
}

@Composable
private fun MenuButton(text: String, background: Color, textColor: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(background, RoundedCornerShape(24.dp))
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(text, color = textColor, fontFamily = PaytoneOne, fontSize = 14.sp)
    }
}
