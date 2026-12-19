package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.MaleoBrandMark
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoScreenBackground
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamsAndKeysScreen
import com.example.ui.screens.MasterDataScreen
import com.example.ui.screens.RecapAndAnalysisScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoElectricBlue
import com.example.ui.theme.MaleoGold
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGoldWarm
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoNavy
import com.example.ui.theme.MaleoSkyGlow

object MaleoRoutes {
    const val DASHBOARD = "dashboard"
    const val EXAMS = "exams"
    const val SCANNER = "scanner"
    const val RECAP = "recap"
    const val MORE = "more"
    const val TEMPLATES = "templates"
    const val STUDENTS = "students"
    const val SETTINGS = "settings"
}

private data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun MaleoApp(viewModel: MaleoViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MaleoRoutes.DASHBOARD

    val schools by viewModel.schools.collectAsStateWithLifecycle()
    val teachers by viewModel.teachers.collectAsStateWithLifecycle()
    val classrooms by viewModel.classrooms.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val scanResults by viewModel.allScanResults.collectAsStateWithLifecycle()
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val scanSession by viewModel.scanSession.collectAsStateWithLifecycle()
    val openCvReady by viewModel.openCvStatus.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingKeyExamId by remember { mutableStateOf<Long?>(null) }
    var recapInitialTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val navItems = remember {
        listOf(
            NavItem(MaleoRoutes.DASHBOARD, "Beranda", MaleoIcons.Dashboard, "nav_beranda"),
            NavItem(MaleoRoutes.EXAMS, "Ujian", MaleoIcons.Assignment, "nav_ujian"),
            NavItem(MaleoRoutes.SCANNER, "Scan", MaleoIcons.DocumentScanner, "nav_scan"),
            NavItem(MaleoRoutes.RECAP, "Rekap", MaleoIcons.Assessment, "nav_rekap"),
            NavItem(MaleoRoutes.MORE, "Lainnya", Icons.Default.Menu, "nav_lainnya")
        )
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(MaleoRoutes.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val selectedTabRoute = when (currentRoute) {
        MaleoRoutes.TEMPLATES, MaleoRoutes.STUDENTS, MaleoRoutes.SETTINGS -> MaleoRoutes.MORE
        else -> currentRoute
    }

    MaleoScreenBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        MaleoGlassBottomBar(
                            items = navItems,
                            selectedRoute = selectedTabRoute,
                            onSelect = { item ->
                                if (item.route == MaleoRoutes.RECAP) recapInitialTab = 0
                                navigateTop(item.route)
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        MaleoGlassNavRail(
                            items = navItems,
                            selectedRoute = selectedTabRoute,
                            onSelect = { item ->
                                if (item.route == MaleoRoutes.RECAP) recapInitialTab = 0
                                navigateTop(item.route)
                            }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = MaleoRoutes.DASHBOARD
                        ) {
                            composable(MaleoRoutes.DASHBOARD) {
                                DashboardScreen(
                                    exams = exams,
                                    scanResults = scanResults,
                                    classrooms = classrooms,
                                    studentCount = students.size,
                                    openCvReady = openCvReady,
                                    onNavigateToScan = { examId ->
                                        viewModel.prepareScanSession(examId, ScanTargetMode.STUDENT_SHEET)
                                        navigateTop(MaleoRoutes.SCANNER)
                                    },
                                    onNavigateToExams = { navigateTop(MaleoRoutes.EXAMS) },
                                    onNavigateToTemplates = { navController.navigate(MaleoRoutes.TEMPLATES) },
                                    onNavigateToStudents = { navController.navigate(MaleoRoutes.STUDENTS) },
                                    onNavigateToAnalysis = {
                                        recapInitialTab = 1
                                        navigateTop(MaleoRoutes.RECAP)
                                    },
                                    onNavigateToSettings = { navController.navigate(MaleoRoutes.SETTINGS) },
                                    onOpenExamKeys = { examId ->
                                        pendingKeyExamId = examId
                                        navigateTop(MaleoRoutes.EXAMS)
                                    }
                                )
                            }

                            composable(MaleoRoutes.EXAMS) {
                                ExamsAndKeysScreen(
                                    exams = exams,
                                    templates = templates,
                                    schools = schools,
                                    teachers = teachers,
                                    classrooms = classrooms,
                                    scanResults = scanResults,
                                    initialKeyExamId = pendingKeyExamId,
                                    onSaveExam = { viewModel.saveExam(it) },
                                    onDeleteExam = { viewModel.deleteExam(it) },
                                    onSaveKeysAndRegrade = { ex, keys, weights, kkm ->
                                        viewModel.updateExamAnswerKeysAndRegrade(ex, keys, weights, kkm)
                                    },
                                    onImportKeysUri = { ex, uri -> viewModel.importAnswerKeysFromUri(ex, uri) },
                                    onScanAnswerKey = { examId ->
                                        viewModel.prepareScanSession(examId, ScanTargetMode.ANSWER_KEY_SHEET)
                                        navigateTop(MaleoRoutes.SCANNER)
                                    },
                                    onScanStudentForExam = { examId ->
                                        viewModel.prepareScanSession(examId, ScanTargetMode.STUDENT_SHEET)
                                        navigateTop(MaleoRoutes.SCANNER)
                                    },
                                    onClearInitialExamId = { pendingKeyExamId = null }
                                )
                            }

                            composable(MaleoRoutes.SCANNER) {
                                ScannerScreen(
                                    exams = exams,
                                    students = students,
                                    session = scanSession,
                                    onSelectExam = { viewModel.prepareScanSession(it, scanSession.mode) },
                                    onChangeMode = { viewModel.prepareScanSession(scanSession.selectedExamId, it) },
                                    onCapturedBitmap = { bmp, exId, mode -> viewModel.scanBitmap(bmp, exId, mode) },
                                    onPickGalleryUri = { uri, exId, mode -> viewModel.scanImageFromUri(uri, exId, mode) },
                                    onPickPdfUri = { uri, exId, mode -> viewModel.scanPdfFromUri(uri, exId, mode) },
                                    onSelectStudent = { viewModel.updateScanStudentSelection(it) },
                                    onManualStudentChange = { n, nis, cls -> viewModel.updateScanStudentManualFields(n, nis, cls) },
                                    onOverrideQuestion = { q, opt -> viewModel.overrideScannedQuestion(q, opt) },
                                    onCommitScan = { cont -> viewModel.commitActiveScan(cont) },
                                    onDiscardScan = { viewModel.clearActiveScanPreview() },
                                    onNavigateToExams = { navigateTop(MaleoRoutes.EXAMS) }
                                )
                            }

                            composable(MaleoRoutes.RECAP) {
                                RecapAndAnalysisScreen(
                                    exams = exams,
                                    allScanResults = scanResults,
                                    initialTab = recapInitialTab,
                                    onExportExcel = { ex, uri -> viewModel.exportExamExcel(ex, uri) },
                                    onExportCsv = { ex, uri -> viewModel.exportExamCsv(ex, uri) },
                                    onExportPdf = { ex, uri -> viewModel.exportExamPdf(ex, uri) },
                                    onDeleteScanResult = { viewModel.deleteScanResult(it) },
                                    onUpdateSavedScan = { scan, ex, dets, stId, name, nis, cls ->
                                        viewModel.updateSavedScanManual(scan, ex, dets, stId, name, nis, cls)
                                    }
                                )
                            }

                            composable(MaleoRoutes.MORE) {
                                MoreHubScreen(
                                    templateCount = templates.size,
                                    studentCount = students.size,
                                    onOpenTemplates = { navController.navigate(MaleoRoutes.TEMPLATES) },
                                    onOpenStudents = { navController.navigate(MaleoRoutes.STUDENTS) },
                                    onOpenAnalysis = {
                                        recapInitialTab = 1
                                        navigateTop(MaleoRoutes.RECAP)
                                    },
                                    onOpenSettings = { navController.navigate(MaleoRoutes.SETTINGS) }
                                )
                            }

                            composable(MaleoRoutes.TEMPLATES) {
                                TemplatesScreen(
                                    templates = templates,
                                    defaultSchoolName = schools.firstOrNull()?.name.orEmpty(),
                                    onExportPdf = { tpl, uri, title, sub, sch, subj ->
                                        viewModel.exportTemplatePdfToUri(tpl, uri, title, sub, sch, subj)
                                    },
                                    onSaveCustomTemplate = { viewModel.saveCustomTemplate(it) },
                                    onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) }
                                )
                            }

                            composable(MaleoRoutes.STUDENTS) {
                                MasterDataScreen(
                                    schools = schools,
                                    teachers = teachers,
                                    classrooms = classrooms,
                                    students = students,
                                    onSaveSchool = { viewModel.saveSchool(it) },
                                    onDeleteSchool = { viewModel.deleteSchool(it) },
                                    onSaveTeacher = { viewModel.saveTeacher(it) },
                                    onDeleteTeacher = { viewModel.deleteTeacher(it) },
                                    onSaveClassroom = { viewModel.saveClassroom(it) },
                                    onDeleteClassroom = { viewModel.deleteClassroom(it) },
                                    onSaveStudent = { viewModel.saveStudent(it) },
                                    onDeleteStudent = { viewModel.deleteStudent(it) },
                                    onImportStudentsExcel = { uri, clsId -> viewModel.importStudentsFromUri(uri, clsId) }
                                )
                            }

                            composable(MaleoRoutes.SETTINGS) {
                                SettingsScreen(
                                    settings = settings,
                                    openCvReady = openCvReady,
                                    onSelectTheme = { viewModel.setThemeMode(it) },
                                    onSaveThresholds = { viewModel.updateOmrThresholds(it) },
                                    onExportLogoWebp = { viewModel.exportTransparentLogoWebp(it) },
                                    onExportBackup = { viewModel.exportBackupToUri(it) },
                                    onRestoreBackup = { viewModel.restoreBackupFromUri(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom Navigation Bar bergaya kaca biru navy gelap dengan pil aktif Emas Bercahaya (persis mockup).
 */
@Composable
private fun MaleoGlassBottomBar(
    items: List<NavItem>,
    selectedRoute: String,
    onSelect: (NavItem) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF0E2556), Color(0xFF071534), Color(0xFF050E24))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFF0F5FD))
        )
    }
    val borderBrush = if (isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                MaleoSkyGlow.copy(alpha = 0.25f),
                MaleoSkyGlow.copy(alpha = 0.60f),
                MaleoSkyGlow.copy(alpha = 0.25f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFFCBD9F0), Color(0xFF93C5FD), Color(0xFFCBD9F0))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = selectedRoute == item.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(item) }
                        )
                        .testTag(item.testTag)
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(62.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .then(
                                if (selected) {
                                    Modifier
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    MaleoGoldBright.copy(alpha = if (isDark) 0.42f else 0.95f),
                                                    MaleoGoldWarm.copy(alpha = if (isDark) 0.28f else 0.85f)
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.2.dp,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFFFEF08A),
                                                    MaleoGoldWarm
                                                )
                                            ),
                                            shape = RoundedCornerShape(50)
                                        )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = when {
                                selected && isDark -> MaleoGoldBright
                                selected && !isDark -> Color(0xFF1F1300)
                                isDark -> Color(0xFF9DB8E0)
                                else -> Color(0xFF566B8E)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = when {
                            selected && isDark -> Color.White
                            selected && !isDark -> MaleoNavy
                            isDark -> Color(0xFF90ACDA)
                            else -> Color(0xFF566B8E)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * NavigationRail kaca untuk layar lebar / tablet / lipat.
 */
@Composable
private fun MaleoGlassNavRail(
    items: List<NavItem>,
    selectedRoute: String,
    onSelect: (NavItem) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(84.dp)
            .background(
                if (isDark) Color(0xFF081736).copy(alpha = 0.94f)
                else Color.White.copy(alpha = 0.94f)
            )
            .border(
                width = 1.dp,
                color = if (isDark) MaleoSkyGlow.copy(alpha = 0.25f) else Color(0xFFD4E1F5)
            )
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { item ->
            val selected = selectedRoute == item.route
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(item) }
                    .testTag(item.testTag)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 34.dp)
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (selected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                MaleoGoldBright.copy(alpha = if (isDark) 0.42f else 0.95f),
                                                MaleoGoldWarm.copy(alpha = if (isDark) 0.28f else 0.85f)
                                            )
                                        )
                                    )
                                    .border(1.2.dp, Color(0xFFFEF08A), RoundedCornerShape(50))
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = when {
                            selected && isDark -> MaleoGoldBright
                            selected && !isDark -> Color(0xFF1F1300)
                            isDark -> Color(0xFF9DB8E0)
                            else -> Color(0xFF566B8E)
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MoreHubScreen(
    templateCount: Int,
    studentCount: Int,
    onOpenTemplates: () -> Unit,
    onOpenStudents: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MaleoBrandMark(logoHeight = 44.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Akses Format LJS, Data Siswa & Sekolah, Analisis Butir Soal, dan Pengaturan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            MoreMenuCard(
                title = "Format & Template LJS",
                subtitle = "$templateCount template tersedia • Unduh PDF A4 & Kalibrasi LJS Guru",
                icon = MaleoIcons.Description,
                color = if (isDark) MaleoSkyGlow else MaleoElectricBlue,
                onClick = onOpenTemplates,
                tag = "menu_format_ljs"
            )
        }
        item {
            MoreMenuCard(
                title = "Data Siswa, Kelas, Guru & Sekolah",
                subtitle = "$studentCount siswa tersimpan lokal • Impor Excel (.xlsx / CSV)",
                icon = MaleoIcons.Groups,
                color = if (isDark) MaleoGreenBright else MaleoGreen,
                onClick = onOpenStudents,
                tag = "menu_data_siswa"
            )
        }
        item {
            MoreMenuCard(
                title = "Analisis Butir Soal",
                subtitle = "Tingkat kesukaran, daya pembeda, & sebaran jawaban A–E",
                icon = MaleoIcons.Analytics,
                color = if (isDark) MaleoGoldBright else MaleoGold,
                onClick = onOpenAnalysis,
                tag = "menu_analisis_butir"
            )
        }
        item {
            MoreMenuCard(
                title = "Pengaturan, Backup & Panduan APK",
                subtitle = "Tema Terang/Gelap, Sensitivitas OMR, Logo WebP, Backup/Restore JSON",
                icon = Icons.Default.Settings,
                color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                onClick = onOpenSettings,
                tag = "menu_pengaturan"
            )
        }
    }
}

@Composable
private fun MoreMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    tag: String
) {
    val isDark = LocalMaleoDarkTheme.current
    MaleoGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        accentColor = color,
        cornerRadius = 18.dp,
        showBottomWave = true,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = if (isDark) 0.22f else 0.14f))
                    .border(1.dp, color.copy(alpha = 0.50f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
