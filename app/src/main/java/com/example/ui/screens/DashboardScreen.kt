package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClassroomEntity
import com.example.data.ExamEntity
import com.example.data.ScanResultEntity
import com.example.omr.ScoringEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaleoBrandMark
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoHeroBanner
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoPrimaryGreenButton
import com.example.ui.components.MaleoSecondaryNavyButton
import com.example.ui.components.MetricStatCard
import com.example.ui.components.QuickMenuTile
import com.example.ui.components.ScoreDistributionBarChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoElectricBlue
import com.example.ui.theme.MaleoGold
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoSkyGlow

@Composable
fun DashboardScreen(
    exams: List<ExamEntity>,
    scanResults: List<ScanResultEntity>,
    classrooms: List<ClassroomEntity>,
    studentCount: Int,
    openCvReady: Boolean,
    onNavigateToScan: (Long?) -> Unit,
    onNavigateToExams: () -> Unit,
    onNavigateToTemplates: () -> Unit,
    onNavigateToStudents: () -> Unit,
    onNavigateToAnalysis: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenExamKeys: (Long) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val overallStats = remember(scanResults) {
        ScoringEngine.computeExamStatistics(
            scores = scanResults.map { it.score },
            kkm = 75.0
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        // Header identitas Maleo Scan & badge status OpenCV Offline
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MaleoBrandMark(logoHeight = 46.dp)
                StatusPill(
                    text = if (openCvReady) "OMR Presisi Offline" else "OMR Offline",
                    color = if (isDark) MaleoGreenBright else MaleoGreen,
                    showDot = true
                )
            }
        }

        // Hero Banner Koreksi LJS Otomatis + 2 Tombol Utama
        item {
            MaleoHeroBanner(
                badgeText = "OMR PRESISI • 100% OFFLINE",
                title = "Koreksi LJS Otomatis",
                subtitle = "Pindai lembar jawaban via kamera, galeri, atau PDF dengan overlay hasil langsung.",
                showSheetIllustration = true
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MaleoPrimaryGreenButton(
                    text = "Mulai Scan",
                    icon = MaleoIcons.DocumentScanner,
                    onClick = { onNavigateToScan(exams.firstOrNull()?.id) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_scan_button")
                )
                MaleoSecondaryNavyButton(
                    text = "Kelola Ujian",
                    icon = MaleoIcons.Assignment,
                    onClick = onNavigateToExams,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_create_exam_button")
                )
            }
        }

        // Grid Metrik 2x2 dengan gelombang aksen bercahaya
        item {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    MetricStatCard(
                        label = "Total Ujian",
                        value = exams.size.toString(),
                        icon = MaleoIcons.Assignment,
                        accentColor = if (isDark) MaleoSkyGlow else MaleoElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "LJS Terpindai",
                        value = scanResults.size.toString(),
                        icon = MaleoIcons.DocumentScanner,
                        accentColor = if (isDark) MaleoGreenBright else MaleoGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    MetricStatCard(
                        label = "Rata-rata Nilai",
                        value = if (scanResults.isEmpty()) "-" else "%.1f".format(overallStats.averageScore),
                        icon = MaleoIcons.TrendingUp,
                        accentColor = if (isDark) MaleoGoldBright else MaleoGold,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Data Siswa",
                        value = studentCount.toString(),
                        icon = MaleoIcons.Groups,
                        accentColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF1D4ED8),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Pintasan Menu Cepat (4 Kartu Kaca Bulat)
        item {
            Text(
                text = "Menu Cepat",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                QuickMenuTile(
                    label = "Format LJS",
                    icon = MaleoIcons.Description,
                    accentColor = if (isDark) MaleoSkyGlow else MaleoElectricBlue,
                    onClick = onNavigateToTemplates,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_templates_btn")
                )
                QuickMenuTile(
                    label = "Siswa",
                    icon = MaleoIcons.Groups,
                    accentColor = if (isDark) MaleoGreenBright else MaleoGreen,
                    onClick = onNavigateToStudents,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_students_btn")
                )
                QuickMenuTile(
                    label = "Analisis",
                    icon = MaleoIcons.Analytics,
                    accentColor = if (isDark) MaleoGoldBright else MaleoGold,
                    onClick = onNavigateToAnalysis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_analysis_btn")
                )
                QuickMenuTile(
                    label = "Pengaturan",
                    icon = Icons.Default.Settings,
                    accentColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                    onClick = onNavigateToSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_settings_btn")
                )
            }
        }

        // Grafik Distribusi Nilai (hanya muncul bila ada data pindaian nyata)
        if (scanResults.isNotEmpty()) {
            item {
                MaleoGlassCard(accentColor = MaleoSkyGlow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sebaran Nilai Keseluruhan",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        StatusPill(
                            text = "Tuntas ${"%.0f".format(overallStats.passRatePercent)}%",
                            color = if (isDark) MaleoGreenBright else MaleoGreen
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    ScoreDistributionBarChart(buckets = overallStats.scoreBuckets)
                }
            }
        }

        // Daftar Ujian Terbaru
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ujian Terbaru",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (exams.isNotEmpty()) {
                    Text(
                        text = "Lihat Semua",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) MaleoGoldBright else MaleoElectricBlue,
                        modifier = Modifier
                            .clickable(onClick = onNavigateToExams)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (exams.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = MaleoIcons.Assignment,
                    title = "Belum Ada Ujian",
                    description = "Buat ujian baru, atur format LJK & jumlah soal aktif, lalu pindai lembar jawaban siswa.",
                    action = {
                        MaleoPrimaryGreenButton(
                            text = "Buat Ujian Pertama",
                            icon = MaleoIcons.Assignment,
                            onClick = onNavigateToExams,
                            modifier = Modifier.fillMaxWidth(0.75f)
                        )
                    }
                )
            }
        } else {
            items(exams.take(5), key = { it.id }) { exam ->
                val count = scanResults.count { it.examId == exam.id }
                val avg = scanResults.filter { it.examId == exam.id }
                    .takeIf { it.isNotEmpty() }
                    ?.map { it.score }
                    ?.average()
                val clsName = exam.classroomId?.let { cid -> classrooms.firstOrNull { it.id == cid }?.name }

                MaleoGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = MaleoSkyGlow,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onOpenExamKeys(exam.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    if (isDark) MaleoElectricBlue.copy(alpha = 0.24f)
                                    else MaleoElectricBlue.copy(alpha = 0.12f)
                                )
                                .border(
                                    1.dp,
                                    MaleoSkyGlow.copy(alpha = 0.45f),
                                    RoundedCornerShape(13.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isDark) MaleoSkyGlow else MaleoElectricBlue
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exam.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = listOfNotNull(
                                exam.subject.takeIf { it.isNotBlank() },
                                clsName?.let { "Kelas $it" },
                                "LJK ${exam.effectiveTemplateCapacity} • Aktif ${exam.activeRangeText}"
                            ).joinToString(" • ")
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = avg?.let { "%.1f".format(it) } ?: "-",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isDark) MaleoGreenBright else MaleoGreen
                            )
                            Text(
                                text = "$count scan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
