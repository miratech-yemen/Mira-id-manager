package com.miratechye.miramanager.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

enum class MiraSeverity { SUCCESS, ERROR, WARNING, INFO }

/**
 * Concurrency & double-submit guard shared across screens.
 * Prevents overlapping mutations, double-clicks, and racing CRUD requests.
 */
@Stable
class ActionGuard {
    private val mutex = Mutex()
    var activeKey by mutableStateOf<String?>(null)
        private set

    val isBusy: Boolean get() = activeKey != null

    fun isRunning(key: String): Boolean = activeKey == key

    fun runExclusive(
        scope: CoroutineScope,
        key: String,
        onBlocked: (() -> Unit)? = null,
        block: suspend () -> Unit
    ) {
        if (activeKey != null) {
            onBlocked?.invoke()
            return
        }
        scope.launch {
            if (!mutex.tryLock()) {
                onBlocked?.invoke()
                return@launch
            }
            activeKey = key
            try {
                block()
            } finally {
                activeKey = null
                mutex.unlock()
            }
        }
    }
}

@Composable
fun rememberActionGuard(): ActionGuard = remember { ActionGuard() }

/**
 * Unified confirmation modal for critical/destructive CRUD actions.
 */
@Composable
fun MiraConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "تأكيد التنفيذ",
    cancelLabel: String = "إلغاء",
    destructive: Boolean = false,
    isLoading: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (destructive) CrimsonErr else GoldPrimary
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = ObsidianCard,
        icon = {
            Icon(
                imageVector = if (destructive) Icons.Default.WarningAmber else Icons.Default.Info,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = title,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = message,
                color = TextPrimary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
                shape = RoundedCornerShape(10.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = ObsidianBg,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.size(6.dp))
                }
                Text(confirmLabel, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isLoading, onClick = onDismiss) {
                Text(cancelLabel, color = TextMuted, fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Unified inline banner for success, error, warning, or informational feedback.
 */
@Composable
fun MiraStatusBanner(
    message: String,
    severity: MiraSeverity = MiraSeverity.INFO,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (color, icon) = when (severity) {
        MiraSeverity.SUCCESS -> EmeraldOk to Icons.Default.CheckCircle
        MiraSeverity.ERROR -> CrimsonErr to Icons.Default.ErrorOutline
        MiraSeverity.WARNING -> AmberWarn to Icons.Default.WarningAmber
        MiraSeverity.INFO -> GoldPrimary to Icons.Default.Info
    }
    Surface(
        color = color.copy(alpha = 0.13f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Text(
                text = message,
                color = color,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("إعادة", color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            } else if (onDismiss != null) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("إخفاء", color = color, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Unified empty state with optional call-to-action button.
 */
@Composable
fun MiraEmptyState(
    title: String,
    subtitle: String? = null,
    icon: ImageVector = Icons.Default.Info,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = GoldPrimary.copy(alpha = 0.65f), modifier = Modifier.size(38.dp))
        Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onAction,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(actionLabel, color = GoldPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Subtle global operation-in-progress indicator bar for screen headers.
 */
@Composable
fun MiraBusyProgressBar(visible: Boolean, color: Color = GoldPrimary) {
    if (visible) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(2.5.dp),
            color = color,
            trackColor = ObsidianBg
        )
    }
}
