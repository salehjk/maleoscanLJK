package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Dao
interface MaleoDao {
    // Schools
    @Query("SELECT * FROM schools ORDER BY name ASC")
    fun observeSchools(): Flow<List<SchoolEntity>>

    @Query("SELECT * FROM schools ORDER BY name ASC")
    suspend fun getAllSchoolsOnce(): List<SchoolEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchool(school: SchoolEntity): Long

    @Delete
    suspend fun deleteSchool(school: SchoolEntity)

    // Teachers
    @Query("SELECT * FROM teachers ORDER BY name ASC")
    fun observeTeachers(): Flow<List<TeacherEntity>>

    @Query("SELECT * FROM teachers ORDER BY name ASC")
    suspend fun getAllTeachersOnce(): List<TeacherEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeacher(teacher: TeacherEntity): Long

    @Delete
    suspend fun deleteTeacher(teacher: TeacherEntity)

    // Classrooms
    @Query("SELECT * FROM classrooms ORDER BY name ASC")
    fun observeClassrooms(): Flow<List<ClassroomEntity>>

    @Query("SELECT * FROM classrooms ORDER BY name ASC")
    suspend fun getAllClassroomsOnce(): List<ClassroomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClassroom(classroom: ClassroomEntity): Long

    @Delete
    suspend fun deleteClassroom(classroom: ClassroomEntity)

    // Students
    @Query("SELECT * FROM students ORDER BY name ASC")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE classroomId = :classroomId ORDER BY name ASC")
    fun observeStudentsByClass(classroomId: Long): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY name ASC")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(students: List<StudentEntity>)

    @Delete
    suspend fun deleteStudent(student: StudentEntity)

    // LJS Templates
    @Query("SELECT * FROM ljs_templates ORDER BY isBuiltIn DESC, questionCount ASC, optionCount DESC")
    fun observeTemplates(): Flow<List<LjsTemplateEntity>>

    @Query("SELECT * FROM ljs_templates")
    suspend fun getAllTemplatesOnce(): List<LjsTemplateEntity>

    @Query("SELECT * FROM ljs_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplateById(id: Long): LjsTemplateEntity?

    @Query("SELECT * FROM ljs_templates WHERE code = :code LIMIT 1")
    suspend fun getTemplateByCode(code: String): LjsTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: LjsTemplateEntity): Long

    @Delete
    suspend fun deleteTemplate(template: LjsTemplateEntity)

    // Exams
    @Query("SELECT * FROM exams ORDER BY createdAt DESC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams ORDER BY createdAt DESC")
    suspend fun getAllExamsOnce(): List<ExamEntity>

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getExamById(id: Long): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(exam: ExamEntity): Long

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Delete
    suspend fun deleteExam(exam: ExamEntity)

    // Scan Results
    @Query("SELECT * FROM scan_results ORDER BY scannedAt DESC")
    fun observeAllScanResults(): Flow<List<ScanResultEntity>>

    @Query("SELECT * FROM scan_results WHERE examId = :examId ORDER BY score DESC, studentName ASC")
    fun observeScanResultsByExam(examId: Long): Flow<List<ScanResultEntity>>

    @Query("SELECT * FROM scan_results WHERE examId = :examId")
    suspend fun getScanResultsByExamOnce(examId: Long): List<ScanResultEntity>

    @Query("SELECT * FROM scan_results")
    suspend fun getAllScanResultsOnce(): List<ScanResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScanResult(result: ScanResultEntity): Long

    @Update
    suspend fun updateScanResults(results: List<ScanResultEntity>)

    @Delete
    suspend fun deleteScanResult(result: ScanResultEntity)

    @Query("DELETE FROM scan_results WHERE examId = :examId")
    suspend fun deleteScanResultsByExam(examId: Long)

    // Clear all for restore
    @Query("DELETE FROM scan_results")
    suspend fun clearScanResults()

    @Query("DELETE FROM exams")
    suspend fun clearExams()

    @Query("DELETE FROM students")
    suspend fun clearStudents()

    @Query("DELETE FROM classrooms")
    suspend fun clearClassrooms()

    @Query("DELETE FROM teachers")
    suspend fun clearTeachers()

    @Query("DELETE FROM schools")
    suspend fun clearSchools()

    @Query("DELETE FROM ljs_templates WHERE isBuiltIn = 0")
    suspend fun clearCustomTemplates()
}

@Database(
    entities = [
        SchoolEntity::class,
        TeacherEntity::class,
        ClassroomEntity::class,
        StudentEntity::class,
        LjsTemplateEntity::class,
        ExamEntity::class,
        ScanResultEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MaleoDatabase : RoomDatabase() {
    abstract fun maleoDao(): MaleoDao

    companion object {
        @Volatile
        private var INSTANCE: MaleoDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exams ADD COLUMN templateCapacity INTEGER NOT NULL DEFAULT 50")
                db.execSQL("UPDATE exams SET templateCapacity = questionCount")
            }
        }

        fun getInstance(context: Context): MaleoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaleoDatabase::class.java,
                    "maleo_scan_local.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
