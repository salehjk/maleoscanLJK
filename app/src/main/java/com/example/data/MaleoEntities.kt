package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.omr.BubbleStatus
import com.example.omr.QuestionDetection
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "schools")
data class SchoolEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val npsn: String = "",
    val address: String = "",
    val academicYear: String = "2025/2026"
)

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nip: String = "",
    val subject: String = "",
    val schoolId: Long? = null
)

@Entity(tableName = "classrooms")
data class ClassroomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gradeLevel: String = "",
    val schoolId: Long? = null,
    val homeroomTeacher: String = ""
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nis: String,
    val name: String,
    val classroomId: Long
)

@Entity(tableName = "ljs_templates")
data class LjsTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val questionCount: Int,
    val optionCount: Int,
    val isBuiltIn: Boolean,
    val specJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val examDate: String,
    val schoolId: Long? = null,
    val teacherId: Long? = null,
    val classroomId: Long? = null,
    val templateId: Long,
    val templateCapacity: Int = 50,
    val questionCount: Int, // Jumlah Soal Aktif (1..templateCapacity)
    val optionCount: Int,
    val kkm: Double = 75.0,
    val answerKeysJson: String = "{}",
    val weightsJson: String = "{}",
    val createdAt: Long = System.currentTimeMillis()
) {
    val effectiveTemplateCapacity: Int get() = templateCapacity.coerceAtLeast(questionCount)
    val activeRangeText: String get() = "1–$questionCount"
    val ignoredRangeText: String?
        get() = if (questionCount < effectiveTemplateCapacity) {
            "${questionCount + 1}–$effectiveTemplateCapacity"
        } else {
            null
        }
}

@Entity(tableName = "scan_results")
data class ScanResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val studentId: Long? = null,
    val studentName: String,
    val studentNis: String = "",
    val studentClass: String = "",
    val scannedAt: Long = System.currentTimeMillis(),
    val warpedImagePath: String = "",
    val overlayImagePath: String = "",
    val correctCount: Int,
    val wrongCount: Int,
    val emptyCount: Int,
    val doubleCount: Int,
    val doubtfulCount: Int,
    val score: Double,
    val passed: Boolean,
    val detailsJson: String,
    val engineName: String = "OpenCV"
)

object MaleoJsonCodecs {

    fun encodeAnswerKeys(keys: Map<Int, String>): String {
        val obj = JSONObject()
        keys.forEach { (k, v) -> if (v.isNotBlank()) obj.put(k.toString(), v.uppercase()) }
        return obj.toString()
    }

    fun decodeAnswerKeys(json: String): Map<Int, String> {
        if (json.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val map = mutableMapOf<Int, String>()
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                val q = k.toIntOrNull()
                val v = obj.optString(k, "")
                if (q != null && v.isNotBlank()) map[q] = v.uppercase()
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeWeights(weights: Map<Int, Double>): String {
        val obj = JSONObject()
        weights.forEach { (k, v) -> obj.put(k.toString(), v) }
        return obj.toString()
    }

    fun decodeWeights(json: String): Map<Int, Double> {
        if (json.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val map = mutableMapOf<Int, Double>()
            val it = obj.keys()
            while (it.hasNext()) {
                val k = it.next()
                val q = k.toIntOrNull()
                if (q != null) map[q] = obj.optDouble(k, 1.0)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun encodeDetections(detections: List<QuestionDetection>): String {
        val arr = JSONArray()
        for (d in detections) {
            val obj = JSONObject()
            obj.put("q", d.questionNumber)
            obj.put("opt", d.detectedOption ?: JSONObject.NULL)
            obj.put("marked", JSONArray(d.markedOptions))
            val ratiosArr = JSONArray()
            d.fillRatios.forEach { ratiosArr.put(it.toDouble()) }
            obj.put("ratios", ratiosArr)
            obj.put("status", d.status.name)
            obj.put("conf", d.confidence.toDouble())
            obj.put("manual", d.isManualOverride)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeDetections(json: String): List<QuestionDetection> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val list = ArrayList<QuestionDetection>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val optVal = if (obj.isNull("opt")) null else obj.optString("opt", "").ifBlank { null }
                val markedArr = obj.optJSONArray("marked")
                val marked = mutableListOf<String>()
                if (markedArr != null) {
                    for (j in 0 until markedArr.length()) marked.add(markedArr.getString(j))
                }
                val ratiosArr = obj.optJSONArray("ratios")
                val ratios = mutableListOf<Float>()
                if (ratiosArr != null) {
                    for (j in 0 until ratiosArr.length()) ratios.add(ratiosArr.getDouble(j).toFloat())
                }
                val statusName = obj.optString("status", BubbleStatus.KOSONG.name)
                val status = runCatching { BubbleStatus.valueOf(statusName) }.getOrDefault(BubbleStatus.KOSONG)
                list.add(
                    QuestionDetection(
                        questionNumber = obj.getInt("q"),
                        detectedOption = optVal,
                        markedOptions = marked,
                        fillRatios = ratios,
                        status = status,
                        confidence = obj.optDouble("conf", 0.0).toFloat(),
                        isManualOverride = obj.optBoolean("manual", false)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
