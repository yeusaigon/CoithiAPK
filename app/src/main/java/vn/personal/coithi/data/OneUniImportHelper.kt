package vn.personal.coithi.data

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.util.Calendar

data class OneUniParsedExam(
    val subject: String,
    val examDateMillis: Long,
    val startPeriod: Int,
    val endPeriod: Int,
    val room: String,
    val detailNote: String
)

data class OneUniParseReport(
    val exams: List<OneUniParsedExam>,
    val missingDateHeaderCount: Int = 0,
    val skippedTeachingOnlyCount: Int = 0
)

data class OneUniScanResult(
    val candidates: List<OneUniSyncCandidate>,
    val missingDateHeaderCount: Int = 0,
    val skippedTeachingOnlyCount: Int = 0
)

data class OneUniSyncCandidate(
    val key: String,
    val targetScheduleId: String?,
    val existingNote: String,
    val subject: String,
    val examDateMillis: Long,
    val startPeriod: Int,
    val endPeriod: Int,
    val proposedNote: String,
    val sourceLabel: String,
    val selected: Boolean = true
) {
    val isRoomUpdate: Boolean get() = targetScheduleId != null
}

object OneUniImportHelper {

    private val yearHintRegex = Regex("""\b\d{1,2}/\d{1,2}/(20\d{2})\b""")
    private val crossYearWeekRegex = Regex("""\b\d{1,2}/12\s*[-–~]\s*\d{1,2}/0?1/(20\d{2})\b""")
    private val dayHeaderRegex = Regex(
        """(?:th\s*[2-7]|thu\s*[2-7]|cn|chu\s*nhat)?\s*,?\s*(\d{1,2})/(\d{1,2})(?:/(20\d{2}))?"""
    )
    private val periodRegex = Regex("""\btiet\s*(\d{1,2})\s*[-–~]\s*(\d{1,2})\b""")
    private val roomTokenRegex = Regex(
        """^(?:phong\s+|p\.?\s*)?([A-Za-z]{1,2}\d{1,2}\.\d{1,3}|[A-Za-z]{1,2}\d{2,4})$"""
    )
    private val roomInlineRegex = Regex(
        """\b([A-Za-z]{1,2}\d{1,2}\.\d{1,3}|[A-Za-z]\d{3,4})\b"""
    )

    suspend fun scanImagesFromUris(
        context: Context,
        uris: List<Uri>,
        existingSchedules: List<ScheduleItem>,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<OneUniScanResult> = runCatching {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val allParsed = mutableListOf<OneUniParsedExam>()
            var missingDateCount = 0
            var teachingOnlyCount = 0
            val defaultYear = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.YEAR)
            for (uri in uris) {
                val image = InputImage.fromFilePath(context, uri)
                val result = recognizer.process(image).await()
                val report = parseOneUniOcrTextDetailed(result.text, defaultYear = defaultYear)
                allParsed += report.exams
                missingDateCount += report.missingDateHeaderCount
                teachingOnlyCount += report.skippedTeachingOnlyCount
            }
            val deduplicated = allParsed.distinctBy {
                "${it.examDateMillis}|${it.startPeriod}|${it.endPeriod}|${ScheduleCalculator.normalizeVietnamese(it.subject)}|${it.room}"
            }
            OneUniScanResult(
                candidates = matchParsedExamsWithSchedules(
                    parsedExams = deduplicated,
                    existing = existingSchedules,
                    sourceLabel = "Ảnh OneUni"
                ),
                missingDateHeaderCount = missingDateCount,
                skippedTeachingOnlyCount = teachingOnlyCount
            )
        } finally {
            recognizer.close()
        }
    }

    internal fun parseOneUniOcrText(
        rawText: String,
        defaultYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): List<OneUniParsedExam> = parseOneUniOcrTextDetailed(rawText, defaultYear).exams

    internal fun parseOneUniOcrTextDetailed(
        rawText: String,
        defaultYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): OneUniParseReport {
        if (rawText.isBlank()) return OneUniParseReport(emptyList())

        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val crossYearTarget = lines.firstNotNullOfOrNull { line ->
            crossYearWeekRegex.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
        val detectedYear = crossYearTarget ?: lines.firstNotNullOfOrNull { line ->
            yearHintRegex.find(line)?.groupValues?.getOrNull(1)?.toIntOrNull()
        } ?: defaultYear

        var currentDateMillis: Long? = null
        val results = mutableListOf<OneUniParsedExam>()
        var missingDateHeaderCount = 0
        var skippedTeachingOnlyCount = 0

        var inCard = false
        var isTeachingOnly = false
        var startPeriod: Int? = null
        var endPeriod: Int? = null
        var room = ""
        var duration = ""
        var examForm = ""
        var groupNum = ""
        val subjectLines = mutableListOf<String>()

        fun flushCard() {
            val sP = startPeriod
            val eP = endPeriod
            val dateMs = currentDateMillis
            val subject = subjectLines.joinToString(" ").replace(Regex("""\s+"""), " ").trim()
            val looksLikeExam = !isTeachingOnly || duration.isNotEmpty() || examForm.isNotEmpty()
            if (!looksLikeExam && sP != null && subject.isNotEmpty()) {
                skippedTeachingOnlyCount++
            } else if (looksLikeExam && sP != null && eP != null && subject.isNotEmpty()) {
                if (dateMs == null) {
                    missingDateHeaderCount++
                } else {
                    val noteParts = buildList {
                        if (room.isNotEmpty()) add("Phòng $room")
                        val extra = buildList {
                            if (examForm.isNotEmpty()) add(examForm)
                            if (duration.isNotEmpty()) add("${duration}p")
                            if (groupNum.isNotEmpty()) add("Nhóm $groupNum")
                        }.joinToString(", ")
                        if (extra.isNotEmpty()) add(extra)
                    }
                    results += OneUniParsedExam(
                        subject = subject,
                        examDateMillis = dateMs,
                        startPeriod = sP.coerceIn(1, 16),
                        endPeriod = eP.coerceIn(1, 16),
                        room = room,
                        detailNote = noteParts.joinToString(" • ")
                    )
                }
            }
            inCard = false
            isTeachingOnly = false
            startPeriod = null
            endPeriod = null
            room = ""
            duration = ""
            examForm = ""
            groupNum = ""
            subjectLines.clear()
        }

        for (rawLine in lines) {
            val norm = ScheduleCalculator.normalizeVietnamese(rawLine)

            if (!rawLine.contains(" - ") && norm.contains("/")) {
                val headerMatch = dayHeaderRegex.matchEntire(norm)
                if (headerMatch != null) {
                    val d = headerMatch.groupValues[1].toIntOrNull()
                    val m = headerMatch.groupValues[2].toIntOrNull()
                    val explicitYear = headerMatch.groupValues[3].toIntOrNull()
                    val y = when {
                        explicitYear != null -> explicitYear
                        crossYearTarget != null && m == 12 -> crossYearTarget - 1
                        else -> detectedYear
                    }
                    if (d != null && m != null && d in 1..31 && m in 1..12) {
                        flushCard()
                        currentDateMillis = Calendar.getInstance().apply {
                            set(y, m - 1, d, 0, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        continue
                    }
                }
            }

            if (norm.contains("lich coi thi")) {
                if (inCard && (startPeriod != null || subjectLines.isNotEmpty())) {
                    flushCard()
                }
                inCard = true
                isTeachingOnly = false
                continue
            }

            if (norm.contains("lich giang day") && !norm.contains("/")) {
                flushCard()
                inCard = true
                isTeachingOnly = true
                continue
            }

            if (norm.startsWith("tuan ") ||
                norm.endsWith("ca hoc") ||
                norm == "ngay" ||
                norm == "tuan" ||
                norm.startsWith("lich giang day/ coi thi")
            ) {
                continue
            }

            val pMatch = periodRegex.find(norm)
            if (pMatch != null) {
                val s = pMatch.groupValues[1].toIntOrNull()
                val e = pMatch.groupValues[2].toIntOrNull()
                if (s != null && e != null) {
                    if (startPeriod != null) {
                        flushCard()
                        inCard = true
                    }
                    startPeriod = s
                    endPeriod = maxOf(s, e)
                    inCard = true
                    val inlineRoom = extractRoomCandidate(rawLine.replace(pMatch.value, "", ignoreCase = true))
                    if (inlineRoom != null && room.isEmpty()) room = inlineRoom
                    continue
                }
            }

            if (!inCard) continue

            if (norm.startsWith("thoi gian thi")) {
                duration = rawLine.substringAfter(":").trim().filter(Char::isDigit)
                inCard = true
                continue
            }
            if (norm.startsWith("hinh thuc thi")) {
                examForm = rawLine.substringAfter(":").trim()
                inCard = true
                continue
            }
            if (norm.startsWith("nhom")) {
                groupNum = rawLine.substringAfter(":").trim()
                inCard = true
                continue
            }

            val roomCand = extractRoomCandidate(rawLine)
            if (roomCand != null && room.isEmpty()) {
                room = roomCand
                inCard = true
                continue
            }

            if (inCard && startPeriod == null && duration.isEmpty() && examForm.isEmpty()) {
                if (rawLine.any { it.isLetter() } && rawLine.length >= 3) {
                    subjectLines += rawLine
                }
            }
        }
        flushCard()
        return OneUniParseReport(
            exams = results,
            missingDateHeaderCount = missingDateHeaderCount,
            skippedTeachingOnlyCount = skippedTeachingOnlyCount
        )
    }

    internal fun extractRoomCandidate(rawLine: String): String? {
        val cleaned = rawLine
            .replace(Regex("""^[•\-*📍📌🏫\s]+"""), "")
            .trim()
        if (cleaned.isEmpty() || cleaned.length > 24) return null
        val norm = ScheduleCalculator.normalizeVietnamese(cleaned)
        if (norm.startsWith("tiet ") || norm.startsWith("nhom") || norm.startsWith("th ")) return null
        roomTokenRegex.matchEntire(norm)?.let { m ->
            return m.groupValues[1].uppercase()
        }
        roomInlineRegex.find(cleaned)?.let { m ->
            if (!norm.contains("chuyen doi") && cleaned.split(" ").size <= 3) {
                return m.groupValues[1].uppercase()
            }
        }
        return null
    }

    fun matchParsedExamsWithSchedules(
        parsedExams: List<OneUniParsedExam>,
        existing: List<ScheduleItem>,
        sourceLabel: String
    ): List<OneUniSyncCandidate> {
        return parsedExams.mapIndexed { idx, exam ->
            val examDay = ScheduleCalculator.normalizeDateToLocalMidnight(exam.examDateMillis)
            val normParsedSubj = ScheduleCalculator.normalizeVietnamese(exam.subject)

            val sameDayCandidates = existing.filter { item ->
                ScheduleCalculator.normalizeDateToLocalMidnight(item.examDateMillis) == examDay &&
                    item.startPeriod <= exam.endPeriod &&
                    exam.startPeriod <= item.endPeriod
            }
            val bestMatch = sameDayCandidates.firstOrNull { item ->
                val normItemSubj = ScheduleCalculator.normalizeVietnamese(item.subject)
                normItemSubj == normParsedSubj ||
                    normItemSubj.contains(normParsedSubj) ||
                    normParsedSubj.contains(normItemSubj)
            } ?: sameDayCandidates.firstOrNull()

            val mergedNote = if (bestMatch != null && bestMatch.note.isNotBlank() && exam.room.isNotEmpty()) {
                if (bestMatch.note.contains(exam.room, ignoreCase = true)) {
                    bestMatch.note
                } else {
                    "${exam.detailNote} • ${bestMatch.note}"
                }
            } else {
                exam.detailNote
            }

            OneUniSyncCandidate(
                key = "ocr_${idx}_${examDay}_${exam.startPeriod}",
                targetScheduleId = bestMatch?.id,
                existingNote = bestMatch?.note.orEmpty(),
                subject = bestMatch?.subject ?: exam.subject,
                examDateMillis = examDay,
                startPeriod = bestMatch?.startPeriod ?: exam.startPeriod,
                endPeriod = bestMatch?.endPeriod ?: exam.endPeriod,
                proposedNote = mergedNote,
                sourceLabel = sourceLabel,
                selected = true
            )
        }
    }
}
