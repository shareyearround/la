package com.sa2010sl.maxvo.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sa2010sl.maxvo.R
import com.sa2010sl.maxvo.engine.BoostPrefs
import com.sa2010sl.maxvo.engine.BoostService
import com.sa2010sl.maxvo.engine.OutputMonitor
import kotlin.math.roundToInt

private const val LINKS = "https://wa.me/6285711882963"
private val Warm = Color(0xFFE5734B)

@Composable
fun BoostScreen() {
    val context = LocalContext.current
    val prefs = remember { BoostPrefs(context) }
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }

    val running by BoostService.running.collectAsState()
    val status by BoostService.status.collectAsState()
    val power = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var keepsRunning by remember { mutableStateOf(power.isIgnoringBatteryOptimizations(context.packageName)) }
    val batteryPrompt = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { keepsRunning = power.isIgnoringBatteryOptimizations(context.packageName) }

    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    remember { OutputMonitor.start(context) }
    val output by OutputMonitor.current.collectAsState()
    var perOutput by remember { mutableStateOf(prefs.perOutput) }
    var limit by remember { mutableStateOf(prefs.headphoneLimit) }
    // Each output has its own level, so reload it when headphones/Bluetooth come and go.
    var boost by remember(output, perOutput) { mutableIntStateOf(prefs.percentFor(output)) }
    var high by remember { mutableStateOf(prefs.highBoost) }
    var askHigh by remember { mutableStateOf(false) }
    var askLimitOff by remember { mutableStateOf(false) }
    var showSafety by remember { mutableStateOf(!prefs.safetyNoticeSeen) }

    // Keep the volume slider in step with the phone's volume buttons.
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { BoostService.start(context) }

    fun toggle() {
        if (running) {
            BoostService.stop(context)
            return
        }
        val needsAsk = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsAsk) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else BoostService.start(context)
    }

    val limited = limit && output.isHeadphones
    val maxMb = when {
        limited -> BoostPrefs.HEADPHONE_MAX_MB
        high -> BoostPrefs.HIGH_MAX_MB
        else -> BoostPrefs.NORMAL_MAX_MB
    }
    val db = boost * maxMb / 100 / 100f
    val accent = sa2010slYellow

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(sa2010slBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(android.R.drawable.ic_lock_silent_mode_off),
                contentDescription = null,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text("maXvo", color = sa2010slText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("by SA2010SL", color = accent, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        // Status pill
        StatusPill(running = running, globalActive = status.globalActive,
            globalBlocked = status.globalBlocked, apps = status.appSessions, accent = accent)

        Text(
            output.label + when {
                limited -> " · headphone limit +6 dB"
                perOutput -> " · own level"
                else -> ""
            },
            color = if (limited) Warm else sa2010slMuted,
            fontSize = 12.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center
        )

        BoostDial(
            percent = boost,
            on = running,
            dbText = "+${"%.1f".format(db)}",
            accent = accent,
            onPercentChange = {
                boost = it
                prefs.setPercent(output, it)
            },
            onToggle = { toggle() }
        )

        Text(
        if (running) "Seret cincin untuk boost · ketuk tengah untuk berhenti"
else "Seret cincin untuk atur boost · ketuk tengah untuk mulai",
            color = sa2010slMuted, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 0.dp)
        )

        // Phone volume
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Volume Handphone", color = sa2010slText, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(
                    "${if (maxVol > 0) volume * 100 / maxVol else 0}%",
                    color = sa2010slMuted, fontSize = 13.sp, fontFamily = FontFamily.Monospace
                )
            }
            Slider(
                value = volume.toFloat(),
                onValueChange = {
                    volume = it.roundToInt()
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
                },
                valueRange = 0f..maxVol.toFloat(),
                steps = (maxVol - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = sa2010slText,
                    activeTrackColor = sa2010slText,
                    inactiveTrackColor = sa2010slKey,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                )
            )
        }

        // Normal / Higher
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ModeButton("Normal", if (limited) "+6 dB on headphones" else "Hingga +12 dB", selected = !high, sub = accent, enabled = !limited) {
                high = false
                prefs.highBoost = false
            }
            ModeButton("Tinggi", if (limited) "+6 dB on headphones" else "Hingga +24 dB", selected = high, sub = Warm, enabled = !limited) {
                if (!high) askHigh = true
            }
        }

        // Output settings
        Card {
            SettingSwitch(
                title = "Level terpisah untuk setiap keluaran",
                body = "Speaker ponsel, headphone berkabel, dan Bluetooth masing-masing mengingat pengaturan boost-nya sendiri.",
                checked = perOutput,
                accent = accent
            ) {
                perOutput = it
                prefs.perOutput = it
            }
            SettingSwitch(
title = "Batas Headphone",
body = "Menjaga boost tetap di +6 dB atau kurang saat pakai headphone dan Bluetooth, untuk melindungi " +
    "telingamu. Android tidak bisa membedakan speaker Bluetooth dengan earbud, jadi berlaku untuk keduanya.",
                checked = limit,
                accent = accent
            ) {
                if (it) {
                    limit = true
                    prefs.headphoneLimit = true
                } else {
                    askLimitOff = true
                }
            }
        }

        if (!keepsRunning) {
            Card(onClick = {
                try {
                    batteryPrompt.launch(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                } catch (_: Exception) {
                    batteryPrompt.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Jaga maXvo tetap berjalan", color = sa2010slText, fontSize = 16.sp)
                        Text(
                            "Beberapa HP menghentikan mXvo di latar belakang untuk menghemat baterai. Ketuk untuk mengizinkannya.",
                            color = sa2010slMuted, fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Allow", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("Suara keras dapat merusak speaker dan pendengaran. Turunkan boost jika kamu mendengar suara kresek, " +
                "dan jaga tetap rendah saat memakai headphone.",
            color = sa2010slMuted, fontSize = 12.sp, textAlign = TextAlign.Center
        )

        // Footer
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OfficialWordmark(dark = true, modifier = Modifier.padding(bottom = 6.dp).height(22.dp))
            Text(
                "HALO BISA DUKUNG SA2010SL?",
                color = Color(0xFF7A7A7A), fontSize = 11.sp, fontFamily = FontFamily.Monospace
            )
            Text(
                "Support",
                color = accent,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LINKS)))
                        } catch (_: Exception) {
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            Text("Didukung oleh Google🔍", color = sa2010slMuted, fontSize = 12.sp)
        }
    }

    if (showSafety) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = sa2010slCard,
title = { Text("Sebelum kamu boost", color = sa2010slText) },
text = {
    Text(
        "maXvo membuat suara lebih keras dari yang biasanya diizinkan HP-mu.\n\n" +
            "• Suara keras dalam waktu lama dapat merusak pendengaranmu, terutama saat memakai " +
            "headphone.\n" +
            "• Boost yang terlalu besar dapat membuat speaker kresek atau rusak.\n\n" +
            "Mulai dari rendah dan naikkan perlahan. Jika kamu mendengar suara kresek, turunkan.",
                    color = sa2010slMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    prefs.safetyNoticeSeen = true
                    showSafety = false
                }) { Text("Saya paham", color = sa2010slYellow) }
            }
        )
    }

    if (askLimitOff) {
        AlertDialog(
            onDismissRequest = { askLimitOff = false },
            containerColor = sa2010slCard,
 title = { Text("Matikan batas headphone?", color = sa2010slText) },
text = {
    Text(
        "Headphone dan Bluetooth jadi bisa naik sampai +12 dB, atau +24 dB dengan Higher. " +
            "Kalau boost-nya sudah tinggi, suaranya akan langsung melonjak. " +
            "Turunkan dulu boost-nya kalau kamu sedang memakai earbud.",
                    color = sa2010slMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    limit = false
                    prefs.headphoneLimit = false
                    askLimitOff = false
                }) { Text("Matikan", color = sa2010slRed) }
            },
            dismissButton = {
                TextButton(onClick = { askLimitOff = false }) { Text("Batal", color = sa2010slText) }
            }
        )
    }

    if (askHigh) {
        AlertDialog(
            onDismissRequest = { askHigh = false },
            containerColor = sa2010slCard,
title = { Text("Nyalakan boost lebih tinggi?", color = sa2010slText) },
text = {
    Text(
        "Ini melipatgandakan boost maksimal. Speaker HP kecil bisa pecah atau rusak, " +
            "dan bisa melukai telingamu kalau pakai headphone. Gunakan untuk video " +
            "dan panggilan yang pelan, bukan untuk musik keras.",
                    color = sa2010slMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    high = true
                    prefs.highBoost = true
                    askHigh = false
                }) { Text("Nyalakan", color = sa2010slRed) }
            },
            dismissButton = {
                TextButton(onClick = { askHigh = false }) { Text("Batal", color = sa2010slText) }
            }
        )
    }
}

@Composable
private fun StatusPill(running: Boolean, globalActive: Boolean, globalBlocked: Boolean, apps: Int, accent: Color) {
    val (text, warn) = when {
!running -> "Boost mati" to false
globalActive -> "Menge-boost semua aplikasi" to false
globalBlocked ->
    "Aplikasi lain mengontrol efek suara · menge-boost $apps pemutar" to true
else -> "HP memblokir boost global · menge-boost $apps pemutar" to true
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (running) Color(0xFF17150D) else sa2010slCard)
            .border(1.dp, if (running) Color(0xFF3A3214) else Color(0xFF262626), RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (!running) Color(0xFF3A3A3A) else if (warn) Warm else accent)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            color = if (running) Color(0xFFE8D9A8) else sa2010slMuted,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RowScope.ModeButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    sub: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // Greyed out while the headphone limit decides the maximum.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .height(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color(0xFF1C1808) else sa2010slCard)
            .border(1.dp, if (selected) sa2010slYellow else Color(0xFF262626), RoundedCornerShape(18.dp))
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(title, color = if (selected) sa2010slText else Color(0xFFBDBDBD), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = sub, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SettingSwitch(title: String, body: String, checked: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = sa2010slText, fontSize = 16.sp)
            Text(body, color = sa2010slMuted, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1A1400),
                checkedTrackColor = accent,
                uncheckedThumbColor = sa2010slMuted,
                uncheckedTrackColor = sa2010slKey,
                uncheckedBorderColor = Color(0xFF333333)
            )
        )
    }
}

@Composable
private fun Card(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(sa2010slCard)
            .border(1.dp, Color(0xFF222222), RoundedCornerShape(22.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) { content() }
}
