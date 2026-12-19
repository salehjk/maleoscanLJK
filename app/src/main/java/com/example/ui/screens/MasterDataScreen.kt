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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClassroomEntity
import com.example.data.SchoolEntity
import com.example.data.StudentEntity
import com.example.data.TeacherEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoSecondaryNavyButton
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoNavyDarkSurface
import com.example.ui.theme.MaleoSkyGlow

@Composable
fun MasterDataScreen(
    schools: List<SchoolEntity>,
    teachers: List<TeacherEntity>,
    classrooms: List<ClassroomEntity>,
    students: List<StudentEntity>,
    onSaveSchool: (SchoolEntity) -> Unit,
    onDeleteSchool: (SchoolEntity) -> Unit,
    onSaveTeacher: (TeacherEntity) -> Unit,
    onDeleteTeacher: (TeacherEntity) -> Unit,
    onSaveClassroom: (ClassroomEntity) -> Unit,
    onDeleteClassroom: (ClassroomEntity) -> Unit,
    onSaveStudent: (StudentEntity) -> Unit,
    onDeleteStudent: (StudentEntity) -> Unit,
    onImportStudentsExcel: (Uri, Long) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Siswa", "Kelas", "Guru", "Sekolah")

    var searchQuery by remember { mutableStateOf("") }
    var filterClassId by remember { mutableStateOf<Long?>(null) }

    var showStudentDialog by remember { mutableStateOf(false) }
    var showClassDialog by remember { mutableStateOf(false) }
    var showTeacherDialog by remember { mutableStateOf(false) }
    var showSchoolDialog by remember { mutableStateOf(false) }

    val importExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val defaultClsId = filterClassId ?: classrooms.firstOrNull()?.id ?: 0L
            onImportStudentsExcel(uri, defaultClsId)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> showStudentDialog = true
                        1 -> showClassDialog = true
                        2 -> showTeacherDialog = true
                        3 -> showSchoolDialog = true
                    }
                },
                containerColor = MaleoGreen,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("fab_add_master_data")
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_tambah))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Data Siswa & Institusi",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(8.dp))
                MaleoGlassCard(
                    accentColor = MaleoGreenBright,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            MaleoIcons.Shield,
                            contentDescription = null,
                            tint = if (isDark) MaleoGreenBright else MaleoGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Privasi Terlindungi: seluruh data siswa tersimpan lokal offline di perangkat ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = if (isDark) MaleoGoldBright else MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = if (isDark) MaleoGoldBright else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    val filteredStudents = remember(students, searchQuery, filterClassId) {
                        students.filter { st ->
                            (filterClassId == null || st.classroomId == filterClassId) &&
                                (searchQuery.isBlank() ||
                                    st.name.contains(searchQuery, ignoreCase = true) ||
                                    st.nis.contains(searchQuery, ignoreCase = true))
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Cari nama atau NIS...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                MaleoSecondaryNavyButton(
                                    text = "Excel",
                                    icon = MaleoIcons.UploadFile,
                                    iconTint = MaleoGoldBright,
                                    onClick = {
                                        importExcelLauncher.launch(
                                            arrayOf(
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "*/*"
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .width(106.dp)
                                        .height(54.dp)
                                        .testTag("import_students_excel_btn")
                                )
                            }
                        }

                        if (classrooms.isNotEmpty()) {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(
                                            selected = filterClassId == null,
                                            onClick = { filterClassId = null },
                                            label = { Text("Semua (${students.size})") }
                                        )
                                    }
                                    items(classrooms, key = { it.id }) { cls ->
                                        FilterChip(
                                            selected = filterClassId == cls.id,
                                            onClick = { filterClassId = cls.id },
                                            label = { Text(cls.name) }
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredStudents.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = MaleoIcons.Groups,
                                    title = "Belum Ada Data Siswa",
                                    description = "Tambahkan siswa secara manual dengan tombol + atau impor daftar siswa dari file Excel (.xlsx / .csv) berkolom NIS, Nama, Kelas."
                                )
                            }
                        } else {
                            items(filteredStudents, key = { it.id }) { st ->
                                val clsName = classrooms.firstOrNull { it.id == st.classroomId }?.name ?: "-"
                                MaleoGlassCard(
                                    accentColor = MaleoGreenBright,
                                    cornerRadius = 16.dp,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(
                                                text = "NIS: ${st.nis.ifBlank { "-" }} • Kelas $clsName",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteStudent(st) }) {
                                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_hapus), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (classrooms.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = MaleoIcons.Groups,
                                    title = "Belum Ada Kelas",
                                    description = "Tambahkan kelas (mis. IX-A, VII-B) untuk mengelompokkan siswa dan rekap nilai ujian."
                                )
                            }
                        } else {
                            items(classrooms, key = { it.id }) { cls ->
                                val stCount = students.count { it.classroomId == cls.id }
                                MaleoGlassCard(
                                    accentColor = MaleoSkyGlow,
                                    cornerRadius = 16.dp,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cls.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(
                                                text = "${if (cls.gradeLevel.isNotBlank()) "Tingkat ${cls.gradeLevel} • " else ""}$stCount siswa" +
                                                    if (cls.homeroomTeacher.isNotBlank()) " • Wali: ${cls.homeroomTeacher}" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteClassroom(cls) }) {
                                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_hapus), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (teachers.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Default.Person,
                                    title = "Belum Ada Data Guru",
                                    description = "Tambahkan profil guru pengampu untuk dicantumkan pada ujian dan laporan nilai."
                                )
                            }
                        } else {
                            items(teachers, key = { it.id }) { t ->
                                MaleoGlassCard(
                                    accentColor = MaleoGoldBright,
                                    cornerRadius = 16.dp,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(
                                                text = listOfNotNull(
                                                    t.subject.takeIf { it.isNotBlank() },
                                                    t.nip.takeIf { it.isNotBlank() }?.let { "NIP $it" }
                                                ).joinToString(" • ").ifBlank { "Guru Pengampu" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteTeacher(t) }) {
                                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_hapus), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }

                3 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (schools.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = MaleoIcons.School,
                                    title = "Belum Ada Data Sekolah",
                                    description = "Tambahkan profil sekolah untuk mengisi kop LJS PDF dan header laporan nilai otomatis."
                                )
                            }
                        } else {
                            items(schools, key = { it.id }) { s ->
                                MaleoGlassCard(
                                    accentColor = MaleoSkyGlow,
                                    cornerRadius = 16.dp,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(
                                                text = listOfNotNull(
                                                    s.npsn.takeIf { it.isNotBlank() }?.let { "NPSN $it" },
                                                    "TA ${s.academicYear}",
                                                    s.address.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSchool(s) }) {
                                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_hapus), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    val dialogBg = if (isDark) MaleoNavyDarkSurface else MaterialTheme.colorScheme.surface

    if (showStudentDialog) {
        var name by remember { mutableStateOf("") }
        var nis by remember { mutableStateOf("") }
        var selectedClsId by remember { mutableStateOf(filterClassId ?: classrooms.firstOrNull()?.id ?: 0L) }
        AlertDialog(
            onDismissRequest = { showStudentDialog = false },
            containerColor = dialogBg,
            title = { Text("Tambah Siswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nis, onValueChange = { nis = it }, label = { Text("NIS / Nomor Peserta") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap Siswa") }, singleLine = true)
                    if (classrooms.isNotEmpty()) {
                        Text("Pilih Kelas", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(classrooms, key = { it.id }) { cls ->
                                FilterChip(selected = selectedClsId == cls.id, onClick = { selectedClsId = cls.id }, label = { Text(cls.name) })
                            }
                        }
                    } else {
                        Text("Tips: Tambahkan Kelas terlebih dahulu di tab Kelas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaleoGreen, contentColor = Color.White),
                    onClick = {
                        onSaveStudent(StudentEntity(nis = nis.trim(), name = name.trim(), classroomId = selectedClsId))
                        showStudentDialog = false
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showStudentDialog = false }) { Text("Batal") } }
        )
    }

    if (showClassDialog) {
        var name by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf("") }
        var homeroom by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showClassDialog = false },
            containerColor = dialogBg,
            title = { Text("Tambah Kelas") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Kelas (mis. IX-A)") }, singleLine = true)
                    OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Tingkat (mis. IX)") }, singleLine = true)
                    OutlinedTextField(value = homeroom, onValueChange = { homeroom = it }, label = { Text("Wali Kelas (opsional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaleoGreen, contentColor = Color.White),
                    onClick = {
                        onSaveClassroom(ClassroomEntity(name = name.trim(), gradeLevel = grade.trim(), homeroomTeacher = homeroom.trim(), schoolId = schools.firstOrNull()?.id))
                        showClassDialog = false
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showClassDialog = false }) { Text("Batal") } }
        )
    }

    if (showTeacherDialog) {
        var name by remember { mutableStateOf("") }
        var nip by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTeacherDialog = false },
            containerColor = dialogBg,
            title = { Text("Tambah Guru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Guru") }, singleLine = true)
                    OutlinedTextField(value = nip, onValueChange = { nip = it }, label = { Text("NIP / NUPTK") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Mata Pelajaran") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaleoGreen, contentColor = Color.White),
                    onClick = {
                        onSaveTeacher(TeacherEntity(name = name.trim(), nip = nip.trim(), subject = subject.trim(), schoolId = schools.firstOrNull()?.id))
                        showTeacherDialog = false
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showTeacherDialog = false }) { Text("Batal") } }
        )
    }

    if (showSchoolDialog) {
        var name by remember { mutableStateOf("") }
        var npsn by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var year by remember { mutableStateOf("2025/2026") }
        AlertDialog(
            onDismissRequest = { showSchoolDialog = false },
            containerColor = dialogBg,
            title = { Text("Tambah Sekolah") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Sekolah") }, singleLine = true)
                    OutlinedTextField(value = npsn, onValueChange = { npsn = it }, label = { Text("NPSN") }, singleLine = true)
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Tahun Ajaran") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Alamat") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaleoGreen, contentColor = Color.White),
                    onClick = {
                        onSaveSchool(SchoolEntity(name = name.trim(), npsn = npsn.trim(), address = address.trim(), academicYear = year.trim()))
                        showSchoolDialog = false
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showSchoolDialog = false }) { Text("Batal") } }
        )
    }
}
