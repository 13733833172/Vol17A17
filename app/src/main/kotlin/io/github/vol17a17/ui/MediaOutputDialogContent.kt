package io.github.vol17a17.ui

import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaRoute2Info
import android.media.MediaRouter2
import android.media.RouteDiscoveryPreference
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.mediarouter.app.SystemOutputSwitcherDialogController
import io.github.vol17a17.MediaPlaybackMonitor
import io.github.vol17a17.R
import io.github.vol17a17.Prefs
import kotlin.math.roundToInt

/**
 * A17 volume-panel media-output subpage. The current AOSP volume-panel entry
 * uses the system Material colors (useSystemColors=true); the album cover is
 * displayed in the header but does not seed the color scheme. Dimensions follow
 * media_output_dialog.xml / media_output_list_item_device.xml.
 */
@Composable
fun MediaOutputDialogContent(
    state: FullPanelState,
    onValueChange: (PanelSliderRow, Int) -> Unit,
    onConnectDevice: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    DisposableEffect(context) {
        val router = MediaRouter2.getInstance(context)
        val callback = object : MediaRouter2.RouteCallback() {}
        val preference = RouteDiscoveryPreference.Builder(emptyList(), false).build()
        try {
            router.registerRouteCallback(context.mainExecutor, callback, preference)
        } catch (_: Throwable) {
        }
        onDispose {
            try {
                router.unregisterRouteCallback(callback)
            } catch (_: Throwable) {
            }
        }
    }
    val mediaRow = state.rows.firstOrNull { it.stream == AudioManager.STREAM_MUSIC } ?: return
    val sliderColors = SliderDefaults.colors(
        thumbColor = cs.primary,
        activeTrackColor = cs.primary,
        inactiveTrackColor = cs.secondaryContainer,
        activeTickColor = cs.onPrimary,
        inactiveTickColor = cs.onSurface,
        disabledActiveTickColor = cs.onSurface.copy(alpha = 0.38f),
        disabledInactiveTickColor = cs.onSurface.copy(alpha = 0.38f),
    )
    val thisPhone = stringResource(R.string.this_phone)
    val deviceList = state.outputDevices.ifEmpty {
        listOf(PanelOutputDevice(0, thisPhone, isBluetooth = false, isPhone = true))
    }
    val currentDeviceIndex = deviceList.indexOfFirst {
        it.name == state.deviceName.ifBlank { thisPhone }
    }.let { if (it >= 0) it else 0 }
    val showHeader = state.mediaAlbumArt != null ||
        state.mediaAppIcon != null ||
        state.mediaTitle.isNotBlank() ||
        state.mediaAppName.isNotBlank()
    val multiDevice = deviceList.size > 1
    val useSystemSwitcher = Prefs.devDeviceSwitcher(context)
    val connectAction: () -> Unit = {
        if (useSystemSwitcher && openSystemOutputSwitcher(context)) {
            onDone()
        } else {
            onConnectDevice()
        }
    }
    val launchIntent = remember(state.mediaAppPackage) {
        state.mediaAppPackage
            ?.takeIf { it.isNotBlank() }
            ?.let { packageName ->
                try {
                    context.packageManager.getLaunchIntentForPackage(packageName)
                } catch (_: Throwable) {
                    null
                }
            }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (showHeader) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (launchIntent != null) {
                                Modifier.clickable {
                                    onDone()
                                    try {
                                        context.startActivity(
                                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (_: Throwable) {
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                        .padding(16.dp),
                ) {
                    state.mediaAlbumArt?.let { art ->
                        AlbumArt(bitmap = art, modifier = Modifier.size(72.dp))
                        Spacer(Modifier.width(16.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        state.mediaAppIcon?.let { icon ->
                            Image(
                                bitmap = icon.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.height(11.dp))
                        }
                        Text(
                            text = state.mediaTitle.ifBlank {
                                stringResource(R.string.media_title_fallback)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.mediaArtist.isNotBlank()) {
                            Text(
                                text = state.mediaArtist,
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                // AOSP keeps the media-metadata section's padding when there is
                // no cover/session, leaving the Connect-device row lower.
                Spacer(Modifier.height(38.dp))
            }
            if (multiDevice) {
                MultiDeviceContent(
                    state = state,
                    deviceList = deviceList,
                    onConnectDevice = onConnectDevice,
                    onDone = onDone,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    OutlinedButton(
                        onClick = connectAction,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = cs.onSurfaceVariant,
                        ),
                        contentPadding = PaddingValues(
                            start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.connect_device))
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 355.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                deviceList.forEachIndexed { index, device ->
                    val current = index == currentDeviceIndex
                    Column(Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (current) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(50.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VolumeSlider(
                                    value = mediaRow.value.toFloat(),
                                    valueRange = mediaRow.min.toFloat()..mediaRow.max.toFloat(),
                                    isEnabled = mediaRow.enabled,
                                    isVertical = false,
                                    colors = sliderColors,
                                    iconRes = state.deviceIconRes,
                                    iconSize = 20.dp,
                                    trackSize = 32.dp,
                                    thumbSize = DpSize(4.dp, 44.dp),
                                    contentDescription = stringResource(R.string.volume_media),
                                    onValueChanged = { value ->
                                        onValueChange(
                                            mediaRow,
                                            value.roundToInt().coerceIn(mediaRow.min, mediaRow.max),
                                        )
                                    },
                                    onValueChangeFinished = {},
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                )
                            }
                        }
                    }
                }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(percent = 50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(stringResource(R.string.volume_panel_done))
                }
            }
        }
    }
}

/**
 * Approximation of the multi-device output sheet: a selected device group
 * (Bluetooth group when present), a "音箱和显示屏" section, and large
 * device/add-device rows. Public Android APIs cannot create a real multi-device
 * routing group, so this is a visual approximation using connected outputs.
 */
@Composable
private fun MultiDeviceContent(
    state: FullPanelState,
    deviceList: List<PanelOutputDevice>,
    onConnectDevice: () -> Unit,
    onDone: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val useSystemSwitcher = Prefs.devDeviceSwitcher(context)
    val groupDevice = deviceList.firstOrNull { it.isBluetooth }
    val groupName = groupDevice?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.multi_device_playback)
    Column(Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = cs.secondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(56.dp)
                .clickable {
                    val switched = if (groupDevice != null) {
                        switchOutputTo(context, groupDevice, useSystemSwitcher)
                    } else {
                        openSystemOutputSwitcher(context)
                    }
                    if (switched) onDone()
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speaker,
                    contentDescription = null,
                    tint = cs.onSecondaryContainer,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = groupName,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.primary,
                )
            }
        }
        Text(
            text = stringResource(R.string.speakers_and_displays),
            style = MaterialTheme.typography.titleSmall,
            color = cs.onSurface,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 355.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            deviceList.forEach { device ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(64.dp)
                        .clickable {
                            if (switchOutputTo(context, device, useSystemSwitcher)) {
                                onDone()
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = when {
                                device.isPhone -> Icons.Rounded.Smartphone
                                device.isBluetooth -> Icons.Rounded.BluetoothAudio
                                else -> Icons.Rounded.Headphones
                            },
                            contentDescription = null,
                            tint = cs.onSecondaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = if (device.isPhone) {
                                stringResource(R.string.this_phone_device)
                            } else {
                                device.name
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(64.dp)
                    .clickable {
                        if (useSystemSwitcher) {
                            if (openSystemOutputSwitcher(context)) onDone()
                            else onConnectDevice()
                        } else {
                            onConnectDevice()
                        }
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = cs.onSecondaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        text = stringResource(R.string.connect_device),
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

internal fun openSystemOutputSwitcher(context: android.content.Context): Boolean {
    // The official SystemUI MediaOutputDialog builds its media header from the
    // MediaSession of the package in the package_name extra. AndroidX's
    // SystemOutputSwitcherDialogController always sends the caller's own
    // package, so a helper app has no media session and the header/cover are
    // empty. Send the same official broadcast with the active playback app's
    // package instead, and fall back to AndroidX when nothing is playing.
    val mediaPackage = MediaPlaybackMonitor.info.value.appPackage
    if (!mediaPackage.isNullOrBlank() && mediaPackage != context.packageName) {
        try {
            val intent = Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG")
                .setPackage("com.android.systemui")
                .putExtra("package_name", mediaPackage)
            val receivers = context.packageManager.queryBroadcastReceivers(intent, 0)
            if (receivers.any { it.activityInfo?.applicationInfo?.let { info ->
                    (info.flags and (android.content.pm.ApplicationInfo.FLAG_SYSTEM or
                        android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
                } == true
            }) {
                context.sendBroadcast(intent)
                return true
            }
        } catch (_: Throwable) {
        }
    }
    // Official AndroidX entry point. It resolves to SystemUI's
    // MediaOutputDialogReceiver with the package_name extra on Android 12+.
    try {
        if (SystemOutputSwitcherDialogController.showDialog(context)) return true
    } catch (_: Throwable) {
    }
    if (openMiPlayDetail(context)) return true
    return try {
        MediaRouter2.getInstance(context).showSystemOutputSwitcher()
    } catch (_: Throwable) {
        false
    }
}

/**
 * HyperOS exposes its multi-device output sheet as the exported
 * miui.systemui.plugin activity MiPlayDetailActivity. Launch it explicitly;
 * MediaRouter2.showSystemOutputSwitcher() alone does not open it on this ROM.
 */
private fun openMiPlayDetail(context: android.content.Context): Boolean {
    val intent = Intent("miui.intent.action.ACTIVITY_MIPLAY_DETAIL")
        .setPackage("miui.systemui.plugin")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        if (context.packageManager.resolveActivity(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY,
            ) == null
        ) {
            false
        } else {
            context.startActivity(intent)
            android.util.Log.d("Vol17Router", "launched MiPlayDetailActivity")
            true
        }
    } catch (t: Throwable) {
        android.util.Log.w("Vol17Router", "MiPlay launch failed", t)
        false
    }
}

/**
 * Maps the AudioManager device row to a public MediaRouter2 system route and
 * transfers media output. If the system route is unavailable, falls back to
 * the system/Xiaomi output switcher.
 */
private fun switchOutputTo(
    context: android.content.Context,
    device: PanelOutputDevice,
    useSystemSwitcher: Boolean,
): Boolean {
    if (useSystemSwitcher) return openSystemOutputSwitcher(context)
    return try {
        val router = MediaRouter2.getInstance(context)
        val routes = router.routes
        val byName = routes.firstOrNull {
            it.name?.toString()?.equals(device.name, ignoreCase = true) == true
        }
        val byType = routes.firstOrNull { route ->
            when {
                device.isPhone -> route.type == MediaRoute2Info.TYPE_BUILTIN_SPEAKER
                device.isBluetooth -> route.type == MediaRoute2Info.TYPE_BLUETOOTH_A2DP ||
                    route.type == MediaRoute2Info.TYPE_BLE_HEADSET
                else -> route.type == MediaRoute2Info.TYPE_WIRED_HEADPHONES ||
                    route.type == MediaRoute2Info.TYPE_WIRED_HEADSET
            }
        }
        val target = byName ?: byType
        if (target != null) {
            router.transferTo(target)
            android.util.Log.d(
                "Vol17Router",
                "transfer ${device.name} -> ${target.id} (${target.name})",
            )
            true
        } else {
            android.util.Log.w("Vol17Router", "no route for ${device.name}")
            openSystemOutputSwitcher(context)
        }
    } catch (_: Throwable) {
        android.util.Log.w("Vol17Router", "transfer failed for ${device.name}")
        openSystemOutputSwitcher(context)
    }
}

@Composable
private fun AlbumArt(bitmap: Bitmap, modifier: Modifier = Modifier) {
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        // Measured from the A17 media-output screenshot: the 72dp cover uses
        // an approximately 6dp corner radius (the 20dp card corner is separate).
        modifier = modifier.clip(RoundedCornerShape(6.dp)),
    )
}
