package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.LocalStrings
import com.example.ui.theme.LocalHakimColors
import com.example.utils.PhotoStorageHelper
import kotlinx.coroutines.launch

/**
 * Reusable zero-permission photo picker supporting both Android Gallery (Photo Picker)
 * and Files (SAF OpenDocument). Copies chosen image into permanent internal app storage.
 */
@Composable
fun PhotoPickerControls(
    currentUri: String?,
    storagePrefix: String,
    label: String,
    onPhotoSelected: (String?) -> Unit,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val isBn = strings.langCode == "bn"
    val hakimColors = LocalHakimColors.current

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val saved = PhotoStorageHelper.copyUriToInternalStorage(context, uri, storagePrefix)
            if (saved != null) {
                onPhotoSelected(saved)
            } else {
                onError(if (isBn) "ছবি সংরক্ষণ করা যায়নি, অন্য ছবি চেষ্টা করুন" else "Could not save photo, try another image")
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = ::handlePickedUri,
    )
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = ::handlePickedUri,
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!currentUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(currentUri),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }.onFailure {
                        runCatching { filePicker.launch(arrayOf("image/*")) }
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "গ্যালারি" else "Gallery", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    runCatching { filePicker.launch(arrayOf("image/*")) }
                        .onFailure {
                            onError(if (isBn) "ফাইল পিকার খোলা যায়নি" else "Could not open file picker")
                        }
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "ফাইল" else "Files", maxLines = 1)
            }
            if (!currentUri.isNullOrBlank()) {
                IconButton(onClick = { onPhotoSelected(null) }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = strings.delete,
                        tint = hakimColors.royalRed,
                    )
                }
            }
        }
    }
}
