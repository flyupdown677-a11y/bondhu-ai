package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiProgressReport
import com.example.data.ChatMessage
import com.example.data.CqChallenge
import com.example.data.QuizDifficulty
import com.example.data.QuizQuestion
import com.example.data.StudySkill
import com.example.data.TeacherPersona
import com.example.data.UserProfile
import com.example.data.WeeklyPlanDay
import com.example.data.WeeklyStudyPlan
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BondhuAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedAnimation(
    val title: String,
    val subject: String,
    val summary: String,
    val htmlContent: String
)

class BondhuAiService {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun textModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemText) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val quizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "Clear Class 9 NCTB-aligned MCQ question"),
                            "options" to Schema.array(items = Schema.string(), description = "Exactly 4 answer choices"),
                            "correctIndex" to Schema.integer(description = "Zero-based index 0..3 of the correct option"),
                            "hint" to Schema.string(description = "Helpful Bangladesh real-life hint without giving away the answer"),
                            "explanation" to Schema.string(description = "Short friendly explanation of why the answer is right")
                        )
                    ),
                    description = "Interactive MCQ quiz questions matching the requested count"
                )
            )
        )
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 12288
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 12288
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val weeklyPlanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Catchy short title for this 7-day plan"),
                "summary" to Schema.string(description = "Encouraging 1-2 line overview of how this plan builds momentum"),
                "days" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "dayName" to Schema.string(description = "Day name, e.g. Saturday, Sunday... Friday"),
                            "subject" to Schema.string(description = "Class 9 NCTB subject"),
                            "topic" to Schema.string(description = "Specific bite-sized chapter or skill focus"),
                            "durationMinutes" to Schema.integer(description = "Study duration in minutes (15..120)"),
                            "suggestedTime" to Schema.string(description = "24-hour HH:MM suggested study time, e.g. 19:00"),
                            "tip" to Schema.string(description = "One actionable tip to finish easily"),
                            "teacherId" to Schema.string(description = "Best specialist teacher id: math, science, english, language, commerce, animation, or mentor")
                        )
                    ),
                    description = "Exactly 7 days starting Saturday through Friday (Bangladesh school week)"
                )
            )
        )
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyPlanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyPlanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val progressReportSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(description = "Warm 1-line summary capturing the student's current momentum"),
                "strengths" to Schema.array(
                    items = Schema.string(),
                    description = "2-3 specific things the student is doing well based on their real data"
                ),
                "focusAreas" to Schema.array(
                    items = Schema.string(),
                    description = "2-3 gentle, actionable blind spots or subjects needing attention"
                ),
                "nextAction" to Schema.string(description = "Exact single 15-minute next study action tailored to their mood, energy, and learning style")
            )
        )
    }

    private val primaryReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = progressReportSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackReportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = progressReportSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val cqSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "subject" to Schema.string(),
                "chapter" to Schema.string(),
                "stem" to Schema.string(description = "Short relatable উদ্দীপক scenario for Bangladesh Class 9"),
                "ka" to Schema.string(description = "Part ক (Knowledge, 1 mark)"),
                "kha" to Schema.string(description = "Part খ (Comprehension, 2 marks)"),
                "ga" to Schema.string(description = "Part গ (Application, 3 marks)"),
                "gha" to Schema.string(description = "Part ঘ (Higher-order analysis, 4 marks)")
            )
        )
    }

    private val primaryCqModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = cqSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackCqModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = cqSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val animationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Short title of the visual lesson"),
                "subject" to Schema.string(description = "Class 9 subject name"),
                "summary" to Schema.string(description = "Two-line takeaway summary under 220 characters"),
                "htmlContent" to Schema.string(
                    description = "Complete self-contained single-file HTML5 + inline CSS + inline JS Canvas or SVG interactive educational animation with NO external URLs or CDNs. Dark emerald background (#0E1715), bright emerald (#7AD8BF) and amber (#F5B841) accents, mobile viewport meta tag, Play/Pause/Reset buttons, at least one interactive range slider, and live formula readout."
                )
            )
        )
    }

    private val primaryAnimModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = animationSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackAnimModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = animationSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val primaryVisionModel by lazy {
        textModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemText = "You are Bondhu AI, a helpful Class 9 Bangladesh PDF & homework tutor. Inspect the textbook/homework page image carefully, extract key formulas/ideas, explain difficult parts clearly, and offer step-by-step hints."
        )
    }

    private val fallbackVisionModel by lazy {
        textModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemText = "You are Bondhu AI, a helpful Class 9 Bangladesh PDF & homework tutor. Inspect the textbook/homework page image carefully, extract key formulas/ideas, explain difficult parts clearly, and offer step-by-step hints."
        )
    }

    suspend fun streamTeacherChat(
        teacher: TeacherPersona,
        activeSkill: StudySkill?,
        profile: UserProfile?,
        statsSummary: String,
        history: List<ChatMessage>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String {
        val sys = buildString {
            appendLine(teacher.systemPrompt)
            appendLine()
            if (profile != null) {
                appendLine("Student context: Name=${profile.displayName}, Group=${profile.studyGroup}, Preferred language=${profile.preferredLanguage}, Daily goal=${profile.dailyGoalMinutes} min.")
            }
            if (statsSummary.isNotBlank()) {
                appendLine("Live learner profile & progress signals: $statsSummary")
                appendLine("Subtly adapt your tone, pacing, examples, and energy level to match these signals (for example, keep steps extra gentle if tired/stressed, and use their preferred learning style).")
            }
            if (activeSkill != null) {
                appendLine()
                appendLine(activeSkill.instructionAddon)
            }
            appendLine("Keep responses crisp, well-structured, and easy to read on an Android phone screen.")
        }

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val primary = textModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateQuiz(
        subject: String,
        topic: String,
        language: String,
        questionCount: Int = 5,
        difficulty: QuizDifficulty = QuizDifficulty.STANDARD,
        learningStyleHint: String = ""
    ): List<QuizQuestion> {
        val safeCount = if (questionCount >= 10) 10 else 5
        val styleLine = if (learningStyleHint.isNotBlank()) "\nLearning style preference for hints & explanations: $learningStyleHint" else ""
        val prompt = """
            Create exactly $safeCount interactive NCTB Bangladesh Class 9 multiple-choice quiz questions.
            Subject: $subject
            Topic: $topic
            Difficulty: ${difficulty.label} — ${difficulty.promptHint}
            Language style: $language (clear, friendly, student-ready).$styleLine
            Each question must have exactly 4 short options, a zero-based correctIndex (0..3), a gentle hint without spoiling the answer, and a concise explanation.
        """.trimIndent()

        val jsonText = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("questions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val options = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
            QuizQuestion(
                question = obj.getString("question"),
                options = options,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                hint = obj.optString("hint", "Break the problem down carefully!"),
                explanation = obj.optString("explanation", "")
            )
        }
    }

    suspend fun generateWeeklyPlan(
        profile: UserProfile?,
        statsSummary: String,
        focusGoal: String
    ): WeeklyStudyPlan {
        val name = profile?.displayName?.ifBlank { "Student" } ?: "Student"
        val group = profile?.studyGroup ?: "undecided"
        val lang = profile?.preferredLanguage ?: "Banglish"
        val dailyGoal = profile?.dailyGoalMinutes ?: 60L

        val prompt = """
            Build a realistic, motivating 7-day Class 9 NCTB Bangladesh study schedule (Saturday to Friday).
            Student: $name
            Group Track: $group
            Preferred Language: $lang
            Daily Target: $dailyGoal minutes/day
            Focus Mode: $focusGoal
            Progress Snapshot: $statsSummary

            Rules:
            - Make Friday slightly lighter for revision or confidence review.
            - Keep each day's topic specific and doable within the daily target.
            - Assign realistic suggestedTime values in 24-hour HH:MM format (e.g., 18:30, 19:00, 19:30).
            - Pick the best matching teacherId from: math, science, english, language, commerce, animation, mentor.
        """.trimIndent()

        val jsonText = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("days")
        val timeRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
        val days = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val rawTime = obj.optString("suggestedTime", "19:00").trim()
            val safeTime = if (timeRegex.matches(rawTime)) rawTime else "19:00"
            WeeklyPlanDay(
                dayName = obj.optString("dayName", "Day ${i + 1}").take(20),
                subject = obj.optString("subject", "General Math").take(60),
                topic = obj.optString("topic", "Chapter Review").take(100),
                durationMinutes = obj.optInt("durationMinutes", dailyGoal.toInt()).coerceIn(15, 180),
                suggestedTime = safeTime,
                tip = obj.optString("tip", "Start with 10 focused minutes first.").take(180),
                teacherId = TeacherPersona.fromId(obj.optString("teacherId", "mentor")).id
            )
        }
        return WeeklyStudyPlan(
            title = root.optString("title", "Your 7-Day Class 9 Plan").take(80),
            summary = root.optString("summary", "Steady daily steps tailored to your pace.").take(260),
            days = days
        )
    }

    suspend fun generateProgressInsight(
        profile: UserProfile?,
        learnerSummary: String
    ): AiProgressReport {
        val name = profile?.displayName?.ifBlank { "Student" } ?: "Student"
        val lang = profile?.preferredLanguage ?: "Banglish"
        val prompt = """
            Analyze this Class 9 Bangladesh student's real study data and write an encouraging, honest personal progress insight.
            Student: $name
            Preferred language style: $lang
            Real Collected Data:
            $learnerSummary

            Return a concise, warm headline, 2-3 specific strengths grounded in the numbers, 2-3 realistic focus areas, and 1 tiny concrete next 15-minute action matched to their current mood, energy, and learning style.
        """.trimIndent()

        val jsonText = runWithFallback(primaryReportModel, fallbackReportModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val obj = JSONObject(jsonText)
        val strengthsArr = obj.optJSONArray("strengths")
        val focusArr = obj.optJSONArray("focusAreas")
        return AiProgressReport(
            headline = obj.optString("headline", "You're building strong Class 9 momentum!").take(140),
            strengths = if (strengthsArr != null) (0 until strengthsArr.length()).map { strengthsArr.getString(it) } else emptyList(),
            focusAreas = if (focusArr != null) (0 until focusArr.length()).map { focusArr.getString(it) } else emptyList(),
            nextAction = obj.optString("nextAction", "Pick one 15-minute chapter review today to keep your streak growing.").take(220)
        )
    }

    suspend fun generateCq(
        subject: String,
        chapter: String,
        language: String
    ): CqChallenge {
        val prompt = """
            Create ONE Bangladesh NCTB SSC-style Creative Question (সৃজনশীল প্রশ্ন / CQ) for Class 9.
            Subject: $subject
            Chapter/Topic: $chapter
            Language style: $language.
            Include a relatable Bangladesh stem (উদ্দীপক) and 4 parts: ক (Knowledge, 1 mark), খ (Comprehension, 2 marks), গ (Application, 3 marks), ঘ (Higher-order analysis, 4 marks).
        """.trimIndent()

        val jsonText = runWithFallback(primaryCqModel, fallbackCqModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val obj = JSONObject(jsonText)
        return CqChallenge(
            subject = obj.optString("subject", subject),
            chapter = obj.optString("chapter", chapter),
            stem = obj.getString("stem"),
            ka = obj.getString("ka"),
            kha = obj.getString("kha"),
            ga = obj.getString("ga"),
            gha = obj.getString("gha")
        )
    }

    suspend fun gradeCqAnswer(
        cq: CqChallenge,
        studentAnswer: String,
        language: String,
        onChunk: (String) -> Unit
    ): String {
        val sys = "You are a fair, encouraging Bangladesh NCTB SSC examiner. Grade the student's CQ attempt out of 10 (ক=1, খ=2, গ=3, ঘ=4), praise what they got right, and give 1 crisp tip to gain full marks on each weak part. Language style: $language."
        val primary = textModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys)
        val fallback = textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys)
        val prompt = """
            CQ (${cq.subject} - ${cq.chapter}):
            Stem: ${cq.stem}
            ক: ${cq.ka}
            খ: ${cq.kha}
            গ: ${cq.ga}
            ঘ: ${cq.gha}

            Student's Answer:
            $studentAnswer
        """.trimIndent()

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateAnimation(
        topic: String,
        subject: String,
        language: String
    ): GeneratedAnimation {
        val prompt = """
            Design a gorgeous, compact, mobile-friendly interactive educational animation for Class 9 Bangladesh students.
            Subject: $subject
            Topic: $topic
            Explanation language: $language.
            Requirements for htmlContent:
            - Complete standalone <!doctype html> document with inline <style> and <script> ONLY (zero external fonts, images, or CDN scripts).
            - Fit neatly on a phone screen (width: 100%, box-sizing: border-box, responsive <canvas> resized cleanly to container width).
            - Dark emerald theme: background #0E1715, card #162420, accent emerald #7AD8BF, accent amber #F5B841, text #E8F1ED.
            - Smooth 60fps requestAnimationFrame simulation.
            - Interactive controls: Play/Pause button, Reset button, and 1-2 range sliders with live numeric value labels.
            - Live formula/readout box and a short 2-line takeaway at the bottom.
            - Keep total HTML well under 20KB so it loads instantly.
        """.trimIndent()

        val jsonText = runWithFallback(primaryAnimModel, fallbackAnimModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val obj = JSONObject(jsonText)
        return GeneratedAnimation(
            title = obj.optString("title", topic).take(100),
            subject = obj.optString("subject", subject).take(60),
            summary = obj.optString("summary", "Interactive Class 9 simulation").take(300),
            htmlContent = obj.getString("htmlContent").take(99_000)
        )
    }

    suspend fun analyzePdfPage(
        bitmap: Bitmap,
        question: String,
        language: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = content {
            image(bitmap)
            text(
                "Language style: $language. " +
                    question.ifBlank {
                        "Summarize this Class 9 textbook/homework page in crisp bullet points, list key formulas or definitions, and give 1 practice question."
                    }
            )
        }
        return runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
