package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.DownloadItem
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    
    // Bind view model state variables
    val videoUrl by viewModel.videoUrlInput.collectAsState()
    val selectedInstance by viewModel.selectedInstance.collectAsState()
    val selectedQuality by viewModel.selectedQuality.collectAsState()
    val audioOnly by viewModel.audioOnly.collectAsState()
    val autoDownloadOnPaste by viewModel.autoDownloadOnPaste.collectAsState()
    val isDownloading by viewModel.isDownloading.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val downloadSpeed by viewModel.downloadSpeed.collectAsState()
    val currentDownloadTitle by viewModel.currentDownloadTitle.collectAsState()
    val activeDownloadStep by viewModel.activeDownloadStep.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val downloadHistory by viewModel.downloadHistory.collectAsState()

    // Host expanded toggles for custom servers
    var showInstancesSelector by remember { mutableStateOf(false) }

    // Observe state updates for showing platform toasts
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearStatusMessage()
        }
    }

    // Gradient background definitions (Elegant Dark subtle color scheme)
    val mainGradient = Brush.verticalGradient(
        colors = listOf(DarkBackground, DarkBackground, SurfaceTile)
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mainGradient)
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
            ) {
                // Header block
                item {
                    HeaderBlock()
                }

                // Core downloader workspace panel
                item {
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("downloader_panel"),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = SurfaceDark
                        ),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, MutedSlate)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Extract Video Elements",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonCyan
                            )

                            // Paste input text box
                            OutlinedTextField(
                                value = videoUrl,
                                onValueChange = { viewModel.onUrlInputChange(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("url_input_field"),
                                placeholder = {
                                    Text(
                                        "Paste TikTok or YouTube video link here...",
                                        color = SlateGray,
                                        fontSize = 14.sp
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = MutedSlate,
                                    focusedContainerColor = SurfaceTile,
                                    unfocusedContainerColor = SurfaceTile,
                                    focusedTextColor = IceWhite,
                                    unfocusedTextColor = IceWhite
                                ),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Link,
                                        contentDescription = "Video link",
                                        tint = NeonCyan
                                    )
                                },
                                trailingIcon = {
                                    if (videoUrl.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onUrlInputChange("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear input",
                                                tint = SlateGray
                                            )
                                        }
                                    }
                                }
                            )

                            // Clipboard Quick Paste and Auto options Row
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Paste Clipboard trigger button
                                Button(
                                    onClick = {
                                        try {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val primaryClip = clipboard.primaryClip
                                            val clipText = if (primaryClip != null && primaryClip.itemCount > 0) {
                                                primaryClip.getItemAt(0)?.text?.toString() ?: ""
                                            } else {
                                                ""
                                            }
                                            viewModel.triggerPaste(clipText, context)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Could not access clipboard: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SurfaceTile
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, MutedSlate),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("quick_paste_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Clipboard paste",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Quick Paste", fontSize = 12.sp, color = IceWhite)
                                }

                                // Auto download on Paste Switch
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = SurfaceTile),
                                    border = BorderStroke(1.5.dp, MutedSlate),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 1.dp)
                                            .height(38.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Auto Download", fontSize = 12.sp, color = SlateGray)
                                        Switch(
                                            checked = autoDownloadOnPaste,
                                            onCheckedChange = { viewModel.onAutoDownloadChange(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = NeonCyan,
                                                checkedTrackColor = PurpleOrchid,
                                                uncheckedThumbColor = SlateGray,
                                                uncheckedTrackColor = SurfaceTile
                                            ),
                                            modifier = Modifier
                                                .scale(0.7f)
                                                .testTag("auto_download_switch")
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MutedSlate, thickness = 1.dp)

                            // Media preferences selector
                            Text(
                                text = "Output Preferences",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = SlateGray
                            )

                            // Selector buttons for quality profiles (1080p, 720p, 480p, MP3)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceTile),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val qualityLevels = listOf("1080", "720", "480", "360")
                                qualityLevels.forEach { q ->
                                    val isSelected = selectedQuality == q && !audioOnly
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = !isDownloading) {
                                                viewModel.onAudioOnlyChange(false)
                                                viewModel.onQualityChange(q)
                                            }
                                            .background(if (isSelected) NeonCyan else Color.Transparent)
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${q}p",
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) PurpleOrchid else IceWhite
                                        )
                                    }
                                }
                            }

                            // MP3 / Audio conversion switch
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = SurfaceTile),
                                border = BorderStroke(1.5.dp, MutedSlate)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = "Audio track",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                "Extract MP3 Audio Only",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = IceWhite
                                            )
                                            Text(
                                                "Strip video track and record as MP3",
                                                fontSize = 11.sp,
                                                color = SlateGray
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = audioOnly,
                                        onCheckedChange = { viewModel.onAudioOnlyChange(it) },
                                        enabled = !isDownloading,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NeonCyan,
                                            checkedTrackColor = PurpleOrchid,
                                            uncheckedThumbColor = SlateGray,
                                            uncheckedTrackColor = SurfaceTile
                                        ),
                                        modifier = Modifier.testTag("audio_only_switch")
                                    )
                                }
                            }

                            // Instance selector collapsible header
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showInstancesSelector = !showInstancesSelector }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Server Settings",
                                            tint = SlateGray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Active Server Proxy Engine",
                                            fontSize = 12.sp,
                                            color = SlateGray
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = when(selectedInstance) {
                                                "https://api.cobalt.tools/" -> "Official Server"
                                                else -> "Proxy Server"
                                            },
                                            fontSize = 11.sp,
                                            color = NeonCyan,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = if (showInstancesSelector) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Expand",
                                            tint = SlateGray,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = showInstancesSelector,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SurfaceTile)
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val servers = listOf(
                                            "https://api.cobalt.tools/" to "Official (api.cobalt.tools)",
                                            "https://cobalt.colb.co/" to "Proxy (cobalt.colb.co)",
                                            "https://cobalt-api.kwi7.dev/" to "Proxy (kwi7.dev)",
                                            "https://cobalt.hyper.lol/" to "Proxy (hyper.lol)"
                                        )
                                        servers.forEach { (url, label) ->
                                            val isAct = selectedInstance == url
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { 
                                                        viewModel.onInstanceChange(url) 
                                                        showInstancesSelector = false
                                                    }
                                                    .background(if (isAct) MutedSlate.copy(alpha = 0.4f) else Color.Transparent)
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(label, fontSize = 11.sp, color = if (isAct) NeonCyan else IceWhite)
                                                if (isAct) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = NeonCyan,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Giant Download Button
                            val buttonGradient = Brush.horizontalGradient(
                                colors = listOf(NeonCyan, VibrantAqua)
                            )
                            
                            Button(
                                onClick = { viewModel.startDownload(context) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("extract_download_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(),
                                enabled = !isDownloading
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(if (isDownloading) Brush.horizontalGradient(listOf(SurfaceTile, SurfaceTile)) else buttonGradient),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isDownloading) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = NeonCyan,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Extracting Stream...",
                                                fontWeight = FontWeight.Bold,
                                                color = SlateGray,
                                                fontSize = 15.sp
                                            )
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Download,
                                                contentDescription = "Download link",
                                                tint = PurpleOrchid,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (audioOnly) "Download MP3 Audio" else "Download HD Video",
                                                fontWeight = FontWeight.Bold,
                                                color = PurpleOrchid,
                                                fontSize = 15.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Downloading Progress Card
                item {
                    AnimatedVisibility(
                        visible = isDownloading,
                        enter = slideInVertically { -40 } + fadeIn(),
                        exit = slideOutVertically { -40 } + fadeOut()
                    ) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_progress_panel")
                                .shadow(8.dp, RoundedCornerShape(16.dp)),
                            colors = CardDefaults.outlinedCardColors(containerColor = SurfaceTile),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val infiniteTransition = rememberInfiniteTransition(label = "downloading_rotation")
                                        val angle by infiniteTransition.animateFloat(
                                            initialValue = 0f,
                                            targetValue = 360f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(1500, easing = LinearEasing),
                                                repeatMode = RepeatMode.Restart
                                            ), label = "rotation"
                                        )

                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Syncing",
                                            tint = NeonCyan,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .rotate(angle)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = activeDownloadStep,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IceWhite
                                        )
                                    }

                                    // Display live download speed
                                    if (downloadSpeed > 0) {
                                        Text(
                                            text = String.format("%.1f MB/s", downloadSpeed / 1024.0),
                                            fontSize = 12.sp,
                                            color = VibrantAqua,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Text(
                                    text = currentDownloadTitle,
                                    fontSize = 12.sp,
                                    color = SlateGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Linear percentage bar
                                if (downloadProgress >= 0f) {
                                    // Determinate progression
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        LinearProgressIndicator(
                                            progress = { downloadProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = NeonCyan,
                                            trackColor = SurfaceTile
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${(downloadProgress * 100).toInt()}% extracted",
                                                fontSize = 11.sp,
                                                color = SlateGray
                                            )
                                            Text(
                                                text = "Direct Saving to Gallery",
                                                fontSize = 11.sp,
                                                color = NeonCyan
                                            )
                                        }
                                    }
                                } else {
                                    // Indeterminate streams
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = NeonCyan,
                                        trackColor = SurfaceTile
                                    )
                                    Text(
                                        text = "Connecting stream buffer size...",
                                        fontSize = 11.sp,
                                        color = SlateGray
                                    )
                                }
                            }
                        }
                    }
                }

                // Elegant Dark success status indicator banner
                item {
                    Surface(
                        color = PurpleOrchid.copy(alpha = 0.3f), // #381E72 bg opacity 30%
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.2f)), // border border opacity 20%
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Success tick",
                                    tint = PurpleOrchid,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Saved directly to device gallery movies folder instantly.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = NeonCyan
                            )
                        }
                    }
                }

                // History Section header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Device Gallery Saves",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IceWhite
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SurfaceTile,
                                border = BorderStroke(1.dp, MutedSlate)
                            ) {
                                Text(
                                    text = "${downloadHistory.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // If nothing in download catalog, render custom empty states
                if (downloadHistory.isEmpty()) {
                    item {
                        EmptyHistoryState()
                    }
                } else {
                    items(downloadHistory, key = { it.id }) { item ->
                        HistoryCardItem(
                            item = item,
                            onPlay = { playMedia(context, item) },
                            onShare = { shareMedia(context, item) },
                            onDelete = { viewModel.deleteItem(item, context) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderBlock() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Visual Logo Icon (Elegant Dark #D0BCFF background and #381E72 icon tint)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeonCyan),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Brand logo",
                    tint = PurpleOrchid,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "MediaSave",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = IceWhite,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "TikTok & YouTube Instant Grabber",
                    fontSize = 11.sp,
                    color = SlateGray
                )
            }
        }
    }
}

@Composable
fun EmptyHistoryState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_history_view")
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(SurfaceTile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = "Empty Folder",
                tint = MutedSlate,
                modifier = Modifier.size(36.dp)
            )
        }
        Text(
            text = "Your Gallery of Saves is Empty",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = IceWhite,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Paste references from YouTube or TikTok. Processed items are recorded directly to Android's movie folder automatically.",
            fontSize = 12.sp,
            color = SlateGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp),
            lineHeight = 16.sp
        )
    }
}

@Composable
fun HistoryCardItem(
    item: DownloadItem,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, MutedSlate)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // First Row: Badge platforms and dates
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Determine badges based on keyword parsing
                val urlLower = item.url.lowercase()
                val (badgeColor, label) = when {
                    urlLower.contains("youtube") || urlLower.contains("youtu.be") -> YoutubeRed to "YouTube"
                    urlLower.contains("tiktok") -> TiktokCyan to "TikTok"
                    else -> NeonCyan to "Web Video"
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (label == "TikTok") IceWhite else badgeColor, // High contrast
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = formatDate(item.timestamp),
                    fontSize = 11.sp,
                    color = MutedSlate
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Second row: Icon and text information
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Render custom media types placeholders
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceTile),
                    contentAlignment = Alignment.Center
                ) {
                    val mediaIcon = when (item.type) {
                        "audio" -> Icons.Default.MusicNote
                        "image" -> Icons.Default.Image
                        else -> Icons.Default.VideoLibrary
                    }
                    val itemTint = when (item.type) {
                        "audio" -> PurpleOrchid
                        "image" -> VibrantAqua
                        else -> NeonCyan
                    }
                    Icon(
                        imageVector = mediaIcon,
                        contentDescription = "Media type indicator",
                        tint = itemTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (item.status == "Completed") "In Gallery" else item.status,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = when (item.status) {
                                "Completed" -> NeonCyan
                                "Failed" -> YoutubeRed
                                else -> SlateGray
                            }
                        )
                        if (item.fileSize > 0) {
                            Text(
                                text = "•",
                                fontSize = 11.sp,
                                color = MutedSlate
                            )
                            Text(
                                text = formatSize(item.fileSize),
                                fontSize = 11.sp,
                                color = SlateGray
                            )
                        }
                    }
                }
            }

            // Expanded elements for failed downloads
            if (item.status == "Failed" && !item.errorMessage.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0x11FF0033),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Error: ${item.errorMessage}",
                        fontSize = 11.sp,
                        color = YoutubeRed,
                        modifier = Modifier.padding(8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            @Suppress("ControlFlowWithEmptyBody")
            if (item.status == "Completed" && item.filePath.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MutedSlate, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                // Bottom actions row (Play, Share, Delete)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left action: Play icon
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceTile),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MutedSlate),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(32.dp).testTag("play_item_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play media file",
                            tint = NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play", fontSize = 11.sp, color = IceWhite, fontWeight = FontWeight.Medium)
                    }

                    // Right actions: Share and Delete
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(BorderStroke(1.dp, MutedSlate), RoundedCornerShape(8.dp))
                                .background(SurfaceTile)
                                .testTag("share_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = SlateGray,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(BorderStroke(1.dp, Color(0xFF7F1D1D)), RoundedCornerShape(8.dp))
                                .background(Color(0xFF450A0A))
                                .testTag("delete_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = YoutubeRed,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun playMedia(context: Context, item: DownloadItem) {
    if (item.filePath.isEmpty()) return
    try {
        val uri = Uri.parse(item.filePath)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, if (item.type == "audio") "audio/*" else "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No app found to open this media.", Toast.LENGTH_LONG).show()
    }
}

fun shareMedia(context: Context, item: DownloadItem) {
    if (item.filePath.isEmpty()) return
    try {
        val uri = Uri.parse(item.filePath)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (item.type == "audio") "audio/*" else "video/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Gallery Save"))
    } catch (e: Exception) {
        Toast.makeText(context, "Error sharing file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

// Helpers
fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else if (kb >= 1.0) {
        String.format(Locale.US, "%.1f KB", kb)
    } else {
        "$bytes B"
    }
}

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd · hh:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
