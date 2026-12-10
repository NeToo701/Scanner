package com.skanui.scanner.ui.scanner

import android.Manifest
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.ZoomState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.skanui.scanner.R
import com.skanui.scanner.skanui
import com.skanui.scanner.ui.components.StatusBarIcons
import com.skanui.scanner.ui.result.ResultSheet
import com.skanui.scanner.ui.theme.GlassFill
import com.skanui.scanner.ui.theme.GlassFillStrong
import com.skanui.scanner.ui.theme.GlassStroke
import com.skanui.scanner.ui.theme.Ink
import com.skanui.scanner.ui.theme.Mint
import com.skanui.scanner.ui.theme.MintDeep
import com.skanui.scanner.util.findActivity
import com.skanui.scanner.util.hasCameraPermission
import com.skanui.scanner.util.openAppSettings
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ScannerScreen(
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    vm: ScanViewModel = viewModel(),
) {
    StatusBarIcons(darkIcons = false)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.skanui
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val history by app.history.items.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()

    // ---------- Дозвіл на камеру ----------
    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            val activity = context.findActivity()
            permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = context.hasCameraPermission()
    }
    LaunchedEffect(Unit) {
        if (!hasPermission && !askedOnce) {
            askedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // ---------- Відгук на сканування ----------
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }.getOrNull() }
    DisposableEffect(tone) { onDispose { tone?.release() } }

    val handleCode: (String, Int, Boolean) -> Unit = { raw, format, fromGallery ->
        if (vm.onDetected(raw, format, fromGallery)) {
            if (settings.vibrate) context.vibrateScan()
            if (settings.sound) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
        }
    }

    // ---------- Сканування з галереї ----------
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noCodeMessage = stringResource(R.string.gallery_no_code)
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scanImageUri(context, uri) { found ->
                if (found != null) {
                    handleCode(found.first, found.second, true)
                } else {
                    scope.launch { snackbarHostState.showSnackbar(noCodeMessage) }
                }
            }
        }
    }

    // ---------- Камера: ліхтарик і масштаб ----------
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(camera, torchOn) {
        val cam = camera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) cam.cameraControl.enableTorch(torchOn)
    }
    DisposableEffect(camera, lifecycleOwner) {
        val cam = camera
        val observer = Observer<ZoomState> { zoom = it.zoomRatio }
        cam?.cameraInfo?.zoomState?.observe(lifecycleOwner, observer)
        onDispose { cam?.cameraInfo?.zoomState?.removeObserver(observer) }
    }
    val hasFlash = camera?.cameraInfo?.hasFlashUnit() == true
    val maxZoom = camera?.cameraInfo?.zoomState?.value?.maxZoomRatio ?: 1f

    // ---------- Розмітка ----------
    Box(
        Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        if (hasPermission) {
            CameraPreview(
                analysisEnabled = result == null,
                onCameraChanged = { camera = it },
                onCode = { raw, format -> handleCode(raw, format, false) },
                modifier = Modifier.fillMaxSize(),
            )
            ScannerOverlay(highlight = result != null, modifier = Modifier.fillMaxSize())
        } else {
            PermissionContent(
                permanentlyDenied = permanentlyDenied,
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = { context.openAppSettings() },
            )
        }

        // Верхня панель
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandChip()
            Spacer(Modifier.weight(1f))
            if (hasPermission && hasFlash) {
                GlassIconButton(
                    icon = if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = stringResource(R.string.cd_flash),
                    active = torchOn,
                    onClick = { torchOn = !torchOn },
                )
            }
        }

        // Нижня частина
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SnackbarHost(snackbarHostState)
            if (hasPermission) {
                Crossfade(targetState = result != null, label = "hint") { found ->
                    HintPill(
                        text = stringResource(if (found) R.string.scan_found else R.string.scan_hint),
                        highlighted = found,
                    )
                }
                Spacer(Modifier.height(14.dp))
                if (maxZoom > 1.05f) {
                    ZoomChip(zoom = zoom) {
                        camera?.cameraControl?.setZoomRatio(if (zoom < 1.9f) minOf(2f, maxZoom) else 1f)
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
            ScannerBottomBar(
                historyCount = history.size,
                onGallery = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onHistory = onOpenHistory,
                onSettings = onOpenSettings,
            )
        }
    }

    // ---------- Картка результату ----------
    result?.let { record ->
        val stored = history.firstOrNull { it.id == record.id }
        val savedToHistory = record.id > 0 // id < 0 — історію вимкнено в налаштуваннях
        ResultSheet(
            record = stored ?: record,
            onDismiss = vm::dismiss,
            onToggleFavorite = if (savedToHistory) {
                { app.history.toggleFavorite(record.id) }
            } else {
                null
            },
        )
    }
}

// ---------- Елементи інтерфейсу поверх камери ----------

@Composable
private fun BrandChip() {
    val pulse by rememberInfiniteTransition(label = "brand").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "dot",
    )
    Row(
        Modifier
            .clip(CircleShape)
            .background(GlassFill)
            .border(1.dp, GlassStroke, CircleShape)
            .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .graphicsLayer { alpha = pulse }
                .clip(CircleShape)
                .background(Mint),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.app_name),
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    size: Dp = 48.dp,
) {
    val background by animateColorAsState(if (active) Mint else GlassFill, label = "glassBg")
    val foreground by animateColorAsState(if (active) Ink else Color.White, label = "glassFg")
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, if (active) Color.Transparent else GlassStroke, CircleShape)
            .clickable(onClickLabel = contentDescription, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = foreground, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun HintPill(text: String, highlighted: Boolean) {
    Text(
        text = text,
        color = if (highlighted) Ink else Color.White.copy(alpha = 0.92f),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 32.dp)
            .clip(CircleShape)
            .background(if (highlighted) Mint else GlassFill)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@Composable
private fun ZoomChip(zoom: Float, onClick: () -> Unit) {
    val label = if (abs(zoom - zoom.roundToInt()) < 0.05f) {
        "${zoom.roundToInt()}×"
    } else {
        String.format(Locale.US, "%.1f×", zoom)
    }
    val description = stringResource(R.string.cd_zoom)
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(GlassFill)
            .border(1.dp, GlassStroke, CircleShape)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ScannerBottomBar(
    historyCount: Int,
    onGallery: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    val barShape = RoundedCornerShape(40.dp)
    Row(
        Modifier
            .clip(barShape)
            .background(GlassFillStrong)
            .border(1.dp, GlassStroke, barShape)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GlassIconButton(
            icon = Icons.Rounded.PhotoLibrary,
            contentDescription = stringResource(R.string.cd_gallery),
            active = false,
            onClick = onGallery,
            size = 56.dp,
        )

        Row(
            Modifier
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Mint, MintDeep)))
                .clickable(role = Role.Button, onClick = onHistory)
                .padding(start = 20.dp, end = if (historyCount > 0) 12.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.history),
                color = Ink,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            if (historyCount > 0) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (historyCount > 99) "99+" else historyCount.toString(),
                    color = Mint,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Ink)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        GlassIconButton(
            icon = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.settings),
            active = false,
            onClick = onSettings,
            size = 56.dp,
        )
    }
}

@Composable
private fun PermissionContent(
    permanentlyDenied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink, Color(0xFF0C2A29), Ink))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(136.dp)
                    .clip(CircleShape)
                    .background(Mint.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Mint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Mint, modifier = Modifier.size(42.dp))
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.permission_title),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(if (permanentlyDenied) R.string.permission_denied_body else R.string.permission_body),
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = if (permanentlyDenied) onOpenSettings else onRequest,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
            ) {
                Text(
                    text = stringResource(if (permanentlyDenied) R.string.permission_open_settings else R.string.permission_grant),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Spacer(Modifier.height(120.dp)) // місце під нижню панель
        }
    }
}
