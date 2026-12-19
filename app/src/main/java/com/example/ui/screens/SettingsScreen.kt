package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.ThemeMode
import com.example.omr.OmrThresholds
import com.example.ui.components.MaleoBrandMark
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoGoldButton
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoPrimaryGreenButton
import com.example.ui.components.MaleoSecondaryNavyButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoSkyGlow

@Composable
fun SettingsScreen(
    settings: AppSettings,
    openCvReady: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onSaveThresholds: (OmrThresholds) -> Unit,
    onExportLogoWebp: (Uri) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    var fillVal by remember(settings.thresholds) { mutableFloatStateOf(settings.thresholds.fillThreshold) }
    var doubtVal by remember(settings.thresholds) { mutableFloatStateOf(settings.thresholds.doubtfulThreshold) }
    var doubleVal by remember(settings.thresholds) { mutableFloatStateOf(settings.thresholds.doubleMarkThreshold) }

    val logoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/webp")
    ) { uri -> if (uri != null) onExportLogoWebp(uri) }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackup(uri) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Pengaturan Maleo Scan",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Tampilan gelap/terang, sensitivitas OMR, aset logo WebP, backup lokal, dan panduan APK.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Mode Gelap / Terang
        item {
            MaleoGlassCard(accentColor = MaleoGoldBright, showBottomWave = true) {
                Text(
                    text = "Tampilan Aplikasi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 2. Identitas & Unduh Logo WebP Transparan
        item {
            MaleoGlassCard(accentColor = MaleoSkyGlow, showBottomWave = true) {
                MaleoBrandMark(logoHeight = 56.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Logo resmi Maleo Scan (WebP latar transparan, resolusi tinggi).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                MaleoGoldButton(
                    text = "Unduh Logo WebP Transparan",
                    icon = MaleoIcons.Download,
                    onClick = { logoLauncher.launch("logo_maleo_scan.webp") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_logo_webp_btn")
                )
            }
        }

        // 3. Kalibrasi Sensitivitas Mesin OMR
        item {
            MaleoGlassCard(accentColor = MaleoGreenBright) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kalibrasi Mesin OMR",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusPill(
                        text = if (openCvReady) "OMR Presisi Aktif" else "Mesin Deterministik",
                        color = if (isDark) MaleoGreenBright else MaleoGreen,
                        showDot = true
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Preset Alat Tulis",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = fillVal in 0.31f..0.37f,
                        onClick = {
                            val preset = OmrThresholds(fillThreshold = 0.34f, doubtfulThreshold = 0.18f, doubleMarkThreshold = 0.28f)
                            fillVal = preset.fillThreshold
                            doubtVal = preset.doubtfulThreshold
                            doubleVal = preset.doubleMarkThreshold
                            onSaveThresholds(preset)
                        },
                        label = { Text("Pensil & Pulpen") },
                        modifier = Modifier.testTag("preset_standard_omr_chip")
                    )
                    FilterChip(
                        selected = fillVal < 0.31f,
                        onClick = {
                            val preset = OmrThresholds(fillThreshold = 0.26f, doubtfulThreshold = 0.14f, doubleMarkThreshold = 0.22f)
                            fillVal = preset.fillThreshold
                            doubtVal = preset.doubtfulThreshold
                            doubleVal = preset.doubleMarkThreshold
                            onSaveThresholds(preset)
                        },
                        label = { Text("Pensil Tipis") },
                        modifier = Modifier.testTag("preset_light_pencil_chip")
                    )
                    FilterChip(
                        selected = fillVal > 0.37f,
                        onClick = {
                            val preset = OmrThresholds(fillThreshold = 0.44f, doubtfulThreshold = 0.24f, doubleMarkThreshold = 0.36f)
                            fillVal = preset.fillThreshold
                            doubtVal = preset.doubtfulThreshold
                            doubleVal = preset.doubleMarkThreshold
                            onSaveThresholds(preset)
                        },
                        label = { Text("Pulpen") },
                        modifier = Modifier.testTag("preset_pen_only_chip")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Ambang Terisi Penuh: ${(fillVal * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                )
                Slider(value = fillVal, onValueChange = { fillVal = it.coerceAtLeast(doubtVal + 0.08f) }, valueRange = 0.22f..0.60f)

                Text(
                    text = "Batas Bawah Meragukan: ${(doubtVal * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                )
                Slider(value = doubtVal, onValueChange = { doubtVal = it.coerceAtMost(fillVal - 0.08f) }, valueRange = 0.10f..0.38f)

                Text(
                    text = "Ambang Jawaban Ganda: ${(doubleVal * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                )
                Slider(value = doubleVal, onValueChange = { doubleVal = it }, valueRange = 0.18f..0.52f)

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaleoSecondaryNavyButton(
                        text = "Reset Standar",
                        icon = Icons.Default.Refresh,
                        onClick = {
                            val def = OmrThresholds()
                            fillVal = def.fillThreshold
                            doubtVal = def.doubtfulThreshold
                            doubleVal = def.doubleMarkThreshold
                            onSaveThresholds(def)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                    MaleoPrimaryGreenButton(
                        text = "Terapkan",
                        icon = Icons.Default.Check,
                        onClick = {
                            onSaveThresholds(
                                OmrThresholds(
                                    fillThreshold = fillVal,
                                    doubtfulThreshold = doubtVal,
                                    doubleMarkThreshold = doubleVal
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                }
            }
        }

        // 4. Backup & Restore Lokal (Privasi Siswa)
        item {
            MaleoGlassCard(accentColor = MaleoSkyGlow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        MaleoIcons.Shield,
                        contentDescription = null,
                        tint = if (isDark) MaleoGreenBright else MaleoGreen
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Backup & Restore Data Lokal",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Seluruh data guru, sekolah, kelas, siswa, kunci jawaban, dan nilai tersimpan 100% offline di memori internal aplikasi. Cadangkan berkala ke berkas JSON lokal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaleoPrimaryGreenButton(
                        text = "Backup",
                        icon = MaleoIcons.Backup,
                        onClick = { backupLauncher.launch("MaleoScan_Backup_${System.currentTimeMillis() / 1000}.json") },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("backup_json_btn")
                    )
                    MaleoSecondaryNavyButton(
                        text = "Restore",
                        icon = MaleoIcons.Restore,
                        iconTint = MaleoGoldBright,
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("restore_json_btn")
                    )
                }
            }
        }

        // 5. Panduan Instalasi & Pembuatan APK Android
        item {
            MaleoGlassCard(accentColor = MaleoGoldBright) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        MaleoIcons.Android,
                        contentDescription = null,
                        tint = if (isDark) MaleoGreenBright else MaleoGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Panduan Instalasi & Pembuatan APK",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(Modifier.height(8.dp))
                val steps = listOf(
                    "1. Aplikasi Maleo Scan ini adalah aplikasi Android Native ringan (Kotlin + Jetpack Compose + Mesin OMR Presisi Offline) sehingga ukuran APK sangat hemat tanpa mengorbankan akurasi deteksi.",
                    "2. Via AI Studio: Buka menu Pengaturan proyek di pojok kanan atas lalu pilih Export / Generate APK atau AAB untuk langsung mengunduh berkas instalasi Android.",
                    "3. Via Android Studio / Gradle Lokal: Ekspor proyek sebagai ZIP, ekstrak, lalu jalankan perintah './gradlew assembleDebug' (untuk APK uji coba) atau './gradlew assembleRelease' (untuk APK rilis).",
                    "4. Lokasi hasil APK: app/build/outputs/apk/debug/app-debug.apk atau .../release/app-release.apk.",
                    "5. Instalasi di HP Guru: Salin file APK ke ponsel Android (Android 7.0+ / API 24+), aktifkan izin 'Instal aplikasi tidak dikenal' saat diminta, lalu pasang. Seluruh fitur pemindai OMR bekerja 100% offline."
                )
                steps.forEach { step ->
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
