package chess.openings.ui.study

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import chess.openings.R
import chess.openings.data.offline.DownloadStatus
import chess.openings.data.offline.SavedOpening

@Composable
fun SaveOpeningButton(savedOpening: SavedOpening?, onSave: () -> Unit, onRemove: () -> Unit) {
    var isMenuOpen by rememberSaveable { mutableStateOf(value = false) }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val saveAndAskForNotifications = {
        onSave()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box {
        IconButton(onClick = { if (savedOpening == null) saveAndAskForNotifications() else isMenuOpen = true }) {
            SaveStatusIcon(savedOpening)
        }
        savedOpening?.let {
            SavedOpeningMenu(
                savedOpening = it,
                isOpen = isMenuOpen,
                onClose = { isMenuOpen = false },
                onRetry = onSave,
                onRemove = onRemove,
            )
        }
    }
}

@Composable
private fun SavedOpeningMenu(
    savedOpening: SavedOpening,
    isOpen: Boolean,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    DropdownMenu(expanded = isOpen, onDismissRequest = onClose) {
        DropdownMenuItem(text = { Text(savedOpening.description()) }, onClick = {}, enabled = false)
        if (savedOpening.status == DownloadStatus.FAILED) {
            DropdownMenuItem(text = { Text("Try again") }, onClick = { onClose(); onRetry() })
        }
        DropdownMenuItem(
            text = { Text(if (savedOpening.status == DownloadStatus.DOWNLOADING) "Cancel saving" else "Remove from saved") },
            onClick = { onClose(); onRemove() },
        )
    }
}

@Composable
private fun SaveStatusIcon(savedOpening: SavedOpening?) {
    when (savedOpening?.status) {
        null -> Icon(painterResource(R.drawable.ic_download), contentDescription = "Save for offline")
        DownloadStatus.DOWNLOADING -> CircularProgressIndicator(
            progress = { savedOpening.downloadedPositions.toFloat() / savedOpening.totalPositions },
            modifier = Modifier.size(24.dp).semantics { contentDescription = savedOpening.description() },
            strokeWidth = 3.dp,
        )
        DownloadStatus.READY -> Icon(
            painterResource(R.drawable.ic_download_done),
            contentDescription = "Saved for offline",
            tint = MaterialTheme.colorScheme.primary,
        )
        DownloadStatus.FAILED -> Icon(
            Icons.Filled.Warning,
            contentDescription = "Saving failed",
            tint = MaterialTheme.colorScheme.error,
        )
    }
}

private fun SavedOpening.description(): String = when (status) {
    DownloadStatus.DOWNLOADING -> "Saving: $downloadedPositions of $totalPositions positions"
    DownloadStatus.READY -> "Saved for offline"
    DownloadStatus.FAILED -> "Only $downloadedPositions of $totalPositions positions were saved"
}
