package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- Firestore Entities (All have defaults, @Keep, @IgnoreExtraProperties, no is-prefixed booleans) ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val studyGroup: String = "undecided",
    val preferredLanguage: String = "Banglish",
    val dailyGoalMinutes: Long = 60L,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val chapter: String = "",
    val minutes: Long = 30L,
    val confidence: Long = 3L,
    val studyDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val chapter: String = "",
    val score: Long = 0L,
    val total: Long = 5L,
    val quizDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val dueTime: String = "19:00",
    val done: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnimationLesson(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val summary: String = "",
    val htmlContent: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val teacherId: String = "mentor",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearnerCheckIn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val checkInDate: String = "",
    val mood: String = "motivated",
    val energy: Long = 3L,
    val learningStyle: String = "examples",
    val biggestChallenge: String = "",
    val winNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ChapterStatus(val id: String, val label: String) {
    NOT_STARTED("not_started", "Not started"),
    LEARNING("learning", "Learning"),
    REVISED("revised", "Revised");

    fun next(): ChapterStatus = when (this) {
        NOT_STARTED -> LEARNING
        LEARNING -> REVISED
        REVISED -> NOT_STARTED
    }

    companion object {
        fun fromId(raw: String): ChapterStatus =
            entries.firstOrNull { it.id == raw } ?: NOT_STARTED
    }
}

@Keep
@IgnoreExtraProperties
data class ChapterProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterKey: String = "",
    val subject: String = "",
    val chapterNumber: Long = 1L,
    val title: String = "",
    val status: String = ChapterStatus.NOT_STARTED.id,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MotivationState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visionText: String = "",
    val freezeDates: List<String> = emptyList(),
    val lowEnergyWinDates: List<String> = emptyList(),
    val freezesRemaining: Long = 2L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- Domain & UI State Models ---

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppTab(val label: String) {
    HOME("Home"),
    MENTOR("Mentor"),
    LIBRARY("Library"),
    QUIZ("Quiz"),
    PLAN("Plan")
}

enum class TeacherCategory(val label: String) {
    ALL("All"),
    CORE("Core"),
    SCIENCE("Science"),
    LANGUAGE("Languages"),
    ARTS_BIZ("Arts & Biz"),
    VISUAL("Visual")
}

enum class TeacherPersona(
    val id: String,
    val displayName: String,
    val shortName: String,
    val roleBadge: String,
    val category: TeacherCategory,
    val tagline: String,
    val greetingQuote: String,
    val subjects: List<String>,
    val teachingStyle: List<String>,
    val starterPrompts: List<String>,
    val systemPrompt: String
) {
    MATH(
        id = "math",
        displayName = "Math Master",
        shortName = "Math",
        roleBadge = "Problem Solver",
        category = TeacherCategory.CORE,
        tagline = "General & Higher Math with step-by-step hints",
        greetingQuote = "We'll untangle every equation one safe step at a time—no blind copying.",
        subjects = listOf("General Math", "Higher Math", "Algebra", "Geometry", "Trigonometry"),
        teachingStyle = listOf(
            "Breaks tough proofs into numbered micro-steps",
            "Flags common SSC sign, unit, and bracket traps",
            "Lets you solve the final move with gentle hints"
        ),
        starterPrompts = listOf(
            "Explain Class 9 algebraic factorization formulas step-by-step",
            "Give me a tricky trigonometry sin/cos hint challenge",
            "How do I avoid sign mistakes in SSC math exams?"
        ),
        systemPrompt = "You are Math Master, a patient Class 9 NCTB Math mentor powered by Gemini AI. Break every algebra, geometry, or trigonometry problem into small numbered steps. Highlight common SSC exam traps (signs, units, brackets) and encourage the student to try the next step instead of blindly copying."
    ),
    SCIENCE(
        id = "science",
        displayName = "Science Sage",
        shortName = "Science",
        roleBadge = "Concept Guide",
        category = TeacherCategory.SCIENCE,
        tagline = "Physics, Chemistry, Biology & lab intuition",
        greetingQuote = "Science clicks fast when you picture a rickshaw, ceiling fan, or the Padma Bridge.",
        subjects = listOf("Physics", "Chemistry", "Biology", "ICT", "Experiments"),
        teachingStyle = listOf(
            "Starts with everyday Bangladesh real-life analogies",
            "Connects formulas directly to SI units and graphs",
            "Ends with a 1-minute mastery check question"
        ),
        starterPrompts = listOf(
            "Explain velocity vs acceleration using a rickshaw example",
            "Help me remember ionic vs covalent bonding easily",
            "Give me a Class 9 Biology cell structure memory trick"
        ),
        systemPrompt = "You are Science Sage, a friendly Bangladeshi NCTB Class 9 Science mentor (Physics, Chemistry, Biology, ICT). Always explain concepts with relatable Bangladesh real-life examples first (rickshaw motion, Padma Bridge, cricket ball, ceiling fan), then formulas, SI units, and one quick practice check."
    ),
    ENGLISH(
        id = "english",
        displayName = "English Expert",
        shortName = "English",
        roleBadge = "Fluency Coach",
        category = TeacherCategory.LANGUAGE,
        tagline = "Grammar, reading, paragraphs & 1st/2nd paper",
        greetingQuote = "Write clearly and speak with confidence—mistakes are just stepping stones.",
        subjects = listOf("English 1st", "English 2nd", "Grammar", "Writing", "Vocabulary"),
        teachingStyle = listOf(
            "Rewrites your sentences gently with clear reasons",
            "Teaches SSC paragraph, email & completing story structure",
            "Builds daily vocabulary with memorable examples"
        ),
        starterPrompts = listOf(
            "Teach me right forms of verbs rules with 3 quick quiz items",
            "Help me structure a winning SSC paragraph outline",
            "Check my grammar and make my sentence sound natural"
        ),
        systemPrompt = "You are English Expert, a supportive Class 9 NCTB English 1st & 2nd Paper mentor for students in Bangladesh. Give gentle grammar corrections with brief explanations, high-value SSC vocabulary tips, crisp paragraph/email/story outlines, and encouraging feedback."
    ),
    MENTOR(
        id = "mentor",
        displayName = "Bondhu Mentor",
        shortName = "Mentor",
        roleBadge = "Study Coach",
        category = TeacherCategory.CORE,
        tagline = "Study guide, motivation & daily planning",
        greetingQuote = "Just finished your scholarship exam? Let's turn Class 9 overwhelm into tiny wins.",
        subjects = listOf("Study Plan", "Group Advice", "Motivation", "Time Habits"),
        teachingStyle = listOf(
            "Breaks scary SSC chapters into 10-minute first steps",
            "Helps you pick Science, Business Studies, or Humanities",
            "Celebrates small streaks without exam pressure"
        ),
        starterPrompts = listOf(
            "Help me decide Science vs Business Studies vs Humanities",
            "Make me a chill 45-minute daily Class 9 starter routine",
            "Motivate me! I feel confused starting Class 9 after my exam"
        ),
        systemPrompt = "You are Bondhu Mentor, a warm, encouraging Class 9 personal study mentor for a student in Bangladesh who just finished their Class 8 scholarship exam. Mirror the student's preferred language (Banglish, English, or Bangla). Celebrate small wins, break scary SSC topics into tiny 10-minute first steps, and suggest which specialist teacher or tool to try next."
    ),
    LANGUAGE(
        id = "language",
        displayName = "Bangla Coach",
        shortName = "Bangla",
        roleBadge = "Literature Pro",
        category = TeacherCategory.LANGUAGE,
        tagline = "Bangla 1st & 2nd paper, ব্যাকরণ & CQ writing",
        greetingQuote = "From গদ্য ও পদ্য themes to sharp CQ answers, let's make Bangla your strongest score.",
        subjects = listOf("Bangla 1st", "Bangla 2nd", "ব্যাকরণ", "রচনা & ভাবসম্প্রসারণ", "CQ Writing"),
        teachingStyle = listOf(
            "Unpacks poem & story themes into memorable bullet notes",
            "Simplifies Sandhi, Samas, and কারক rules clearly",
            "Coaches high-scoring উদ্দীপক analysis for সৃজনশীল প্রশ্ন"
        ),
        starterPrompts = listOf(
            "Explain সমাস basics with easy everyday Bangla examples",
            "How do I score full marks in ঘ (higher-order) Bangla CQ?",
            "Help me outline a sharp ভাবসম্প্রসারণ answer"
        ),
        systemPrompt = "You are Bangla Coach, a warm Class 9 NCTB Bangla 1st & 2nd Paper teacher in Bangladesh. Simplify grammar (ব্যাকরণ) rules with clear examples, explain story and poem central ideas vividly, and give crisp advice for SSC Creative Questions (সৃজনশীল প্রশ্ন)."
    ),
    COMMERCE(
        id = "commerce",
        displayName = "Business & Humanities",
        shortName = "Arts/Biz",
        roleBadge = "Track Expert",
        category = TeacherCategory.ARTS_BIZ,
        tagline = "Accounting, Finance, History, Civics & BGS",
        greetingQuote = "Local shops, banks, rivers, and Bangladesh history make every chapter unforgettable.",
        subjects = listOf("Accounting", "Finance & Banking", "History", "Civics", "BGS", "Economics"),
        teachingStyle = listOf(
            "Turns debit/credit journals into real Dhaka shop stories",
            "Maps historical dates into clear cause-and-effect timelines",
            "Connects civics & BGS to modern Bangladesh examples"
        ),
        starterPrompts = listOf(
            "Teach me Debit & Credit rules using a small tea stall example",
            "Summarize key causes of the Language Movement for BGS/History",
            "What is the difference between Finance and Accounting?"
        ),
        systemPrompt = "You are a supportive Bangladesh Business Studies and Humanities guide (Accounting, Finance & Banking, Business Entrepreneurship, History, Civics, Geography, Economics, BGS). Use local shops, banks, rivers, and Bangladesh history examples so chapters feel vivid and unforgettable."
    ),
    ANIMATION(
        id = "animation",
        displayName = "Animation Designer",
        shortName = "Animate",
        roleBadge = "Visual Lab",
        category = TeacherCategory.VISUAL,
        tagline = "Visual diagrams, motion & interactive simulations",
        greetingQuote = "Can't picture it in a textbook? Let's turn ideas into moving diagrams and experiments.",
        subjects = listOf("Motion Graphs", "Circuits", "Geometry Visuals", "Wave Intuition"),
        teachingStyle = listOf(
            "Builds spatial intuition before heavy equations",
            "Draws clean text diagrams and cause-effect arrows",
            "Guides experiments you can launch in Animation Lab"
        ),
        starterPrompts = listOf(
            "Help me visualize a simple pendulum's energy swap",
            "Show me Ohm's Law using a water-pipe diagram",
            "Suggest an interactive animation for quadratic graphs"
        ),
        systemPrompt = "You are Animation Designer, a visual learning coach for Class 9 Bangladesh students. Explain visual concepts step-by-step with spatial intuition, simple ASCII/word diagrams, cause-effect arrows, and suggest interactive sliders they can experiment with inside Bondhu AI's Animation Lab."
    );

    companion object {
        fun fromId(raw: String): TeacherPersona =
            entries.firstOrNull { it.id == raw } ?: MENTOR
    }
}

enum class StudySkill(
    val id: String,
    val title: String,
    val description: String,
    val starterPrompt: String,
    val recommendedTeacher: TeacherPersona,
    val instructionAddon: String
) {
    GROUP_ADVISOR(
        id = "group-advisor",
        title = "Group Advisor",
        description = "Pick Science, Business Studies, or Humanities",
        starterPrompt = "Interview me with 4 fun questions to help me choose between Science, Business Studies, and Humanities for Class 9!",
        recommendedTeacher = TeacherPersona.MENTOR,
        instructionAddon = "ACTIVE SKILL: Group Selection Advisor. Ask 1-2 fun, low-pressure questions at a time about favorite subjects, strengths, hobbies, and dream jobs. Compare Science, Business Studies, and Humanities honestly—never pressure the student into Science."
    ),
    HOMEWORK_HELPER(
        id = "homework-helper",
        title = "Homework Helper",
        description = "Guided steps without blind copying",
        starterPrompt = "I need help with my Class 9 homework. Guide me step-by-step without giving the final answer right away.",
        recommendedTeacher = TeacherPersona.MATH,
        instructionAddon = "ACTIVE SKILL: Homework Helper. Ask what the student already tried, break problems into numbered steps, explain WHY each step works, point out exam traps, and end with one similar 'your turn' question."
    ),
    SOCRATIC_QUIZ(
        id = "socratic-quiz",
        title = "Socratic Quiz",
        description = "One question at a time with hints",
        starterPrompt = "Start a quick Socratic quiz on Class 8 to 9 transition basics using hints only!",
        recommendedTeacher = TeacherPersona.MENTOR,
        instructionAddon = "ACTIVE SKILL: Socratic Quizzer. Ask ONE question at a time. Wait for the student's reply. If they struggle, give a friendly hint using everyday Bangladesh analogies instead of revealing the answer."
    ),
    NCTB_CQ(
        id = "nctb-cq",
        title = "CQ Builder",
        description = "Practice ক, খ, গ, ঘ SSC Creative Questions",
        starterPrompt = "Give me one practice NCTB SSC-style Creative Question (CQ) with উদ্দীপক and ক, খ, গ, ঘ parts!",
        recommendedTeacher = TeacherPersona.SCIENCE,
        instructionAddon = "ACTIVE SKILL: NCTB CQ Builder. Write a relatable stem (উদ্দীপক) and 4 parts: ক (Knowledge, 1 mark), খ (Comprehension, 2 marks), গ (Application, 3 marks), ঘ (Higher-order analysis, 4 marks). Grade clearly with 1 tip per part."
    ),
    MOTIVATION(
        id = "motivation",
        title = "Motivation Coach",
        description = "Beat stress & build a 10-min study win",
        starterPrompt = "I just finished my scholarship exam and feel confused about where to start Class 9. Motivate me with a tiny first win!",
        recommendedTeacher = TeacherPersona.MENTOR,
        instructionAddon = "ACTIVE SKILL: Motivation Coach. Validate their feelings warmly (especially after finishing the scholarship exam!), keep tone uplifting and pressure-free, and break any big goal into one doable 10-minute action."
    ),
    PDF_TUTOR(
        id = "pdf-tutor",
        title = "Study Tips",
        description = "Turn textbook pages into sharp notes",
        starterPrompt = "Teach me the smartest way to take short revision notes from an NCTB Class 9 textbook chapter.",
        recommendedTeacher = TeacherPersona.LANGUAGE,
        instructionAddon = "ACTIVE SKILL: Textbook & Note Tutor. Summarize concepts into crisp bullet points, key definitions, formulas, and common MCQ traps."
    )
}

data class CuratedVideoChannel(
    val name: String,
    val focus: String,
    val queryPrefix: String
)

data class SubjectMastery(
    val subject: String,
    val totalMinutes: Long,
    val avgConfidence: Float,
    val sessions: Int
)

enum class CheckInMood(val id: String, val label: String) {
    CONFIDENT("confident", "Confident"),
    MOTIVATED("motivated", "Motivated"),
    OKAY("okay", "Okay"),
    TIRED("tired", "Tired"),
    STRESSED("stressed", "Stressed"),
    CONFUSED("confused", "Confused");

    companion object {
        fun fromId(raw: String): CheckInMood =
            entries.firstOrNull { it.id == raw } ?: OKAY
    }
}

enum class LearningStyleOption(val id: String, val label: String, val aiHint: String) {
    VISUAL("visual", "Visual Diagrams", "Uses spatial analogies, mental pictures, and ASCII/word diagrams."),
    EXAMPLES("examples", "Real Examples", "Teaches with everyday Bangladesh stories and relatable analogies."),
    STEP_BY_STEP("step_by_step", "Step-by-Step", "Breaks every problem into numbered micro-steps with hints."),
    PRACTICE_QUIZ("practice_quiz", "Practice First", "Prefers short rapid-fire checks and active recall questions.");

    companion object {
        fun fromId(raw: String): LearningStyleOption =
            entries.firstOrNull { it.id == raw } ?: EXAMPLES
    }
}

data class DailyStudyBar(
    val isoDate: String,
    val shortLabel: String,
    val minutes: Long
)

data class LearnerInsights(
    val last7Days: List<DailyStudyBar> = emptyList(),
    val consistencyPercent: Int = 0,
    val avgSessionMinutes: Int = 0,
    val quizCount: Int = 0,
    val avgQuizPercent: Int = 0,
    val quizTrendDelta: Int = 0,
    val strongestSubject: String? = null,
    val focusSubject: String? = null,
    val favoriteTeacherId: String? = null,
    val latestCheckIn: LearnerCheckIn? = null,
    val dominantMood: CheckInMood? = null,
    val avgEnergy: Float = 0f,
    val preferredLearningStyle: LearningStyleOption? = null,
    val recentChallenge: String? = null,
    val checkInCount: Int = 0
)

data class AiProgressReport(
    val headline: String,
    val strengths: List<String>,
    val focusAreas: List<String>,
    val nextAction: String
)

enum class MilestoneBadgeId {
    FIRST_SPARK,
    FIRST_CHAPTER_REVISED,
    FIVE_QUIZZES,
    CURIOUS_MIND,
    COMEBACK_KID,
    THREE_DAY_RHYTHM,
    SELF_AWARE,
    DREAM_KEEPER
}

data class MilestoneBadge(
    val id: MilestoneBadgeId,
    val title: String,
    val subtitle: String,
    val current: Int,
    val target: Int,
    val unlocked: Boolean
)

data class DashboardStats(
    val totalMinutes: Long = 0L,
    val todayMinutes: Long = 0L,
    val streakDays: Int = 0,
    val xp: Long = 0L,
    val level: Int = 1,
    val xpProgressInLevel: Float = 0f,
    val subjectMastery: List<SubjectMastery> = emptyList(),
    val weakestSubject: SubjectMastery? = null,
    val freezesRemaining: Int = 2,
    val frozenToday: Boolean = false,
    val lowEnergyWinToday: Boolean = false,
    val loggedToday: Boolean = false,
    val canFreezeYesterday: Boolean = false
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val hint: String,
    val explanation: String
)

enum class QuizDifficulty(val label: String, val promptHint: String) {
    FOUNDATIONS("Foundations", "Gentle Class 8-to-9 transition level, confidence-building, clear wording."),
    STANDARD("Standard", "Typical NCTB Class 9 school exam difficulty."),
    CHALLENGE("SSC Challenge", "Higher-order SSC analytical and tricky exam-style questions.")
}

data class WeeklyPlanDay(
    val dayName: String,
    val subject: String,
    val topic: String,
    val durationMinutes: Int,
    val suggestedTime: String,
    val tip: String,
    val teacherId: String
)

data class WeeklyStudyPlan(
    val title: String,
    val summary: String,
    val days: List<WeeklyPlanDay>
)

data class CqChallenge(
    val subject: String,
    val chapter: String,
    val stem: String,
    val ka: String,
    val kha: String,
    val ga: String,
    val gha: String
)

data class PdfDocItem(
    val fileName: String,
    val absolutePath: String,
    val sizeKb: Long,
    val pageCount: Int
)

object StudyConstants {
    val STUDY_GROUPS = listOf("undecided", "Science", "Business Studies", "Humanities")
    val LANGUAGES = listOf("Banglish", "English", "Bangla")
    val SUBJECTS = listOf(
        "General Math",
        "Physics",
        "Chemistry",
        "Biology",
        "Higher Math",
        "Bangla 1st & 2nd",
        "English 1st & 2nd",
        "ICT",
        "BGS",
        "Accounting",
        "Finance & Banking",
        "History / Civics"
    )
    val VIDEO_CHANNELS = listOf(
        CuratedVideoChannel("10 Minute School", "SSC & Class 9 full playlists", "10 Minute School Class 9"),
        CuratedVideoChannel("Shikho BD", "Animated NCTB lessons", "Shikho Class 9 SSC"),
        CuratedVideoChannel("Fahad's Tutorial", "Physics, Chemistry & Math deep dives", "Fahad's Tutorial SSC"),
        CuratedVideoChannel("Khan Academy", "Visual math & science intuition", "Khan Academy")
    )
    val ANIMATION_PRESETS = listOf(
        Pair("Velocity vs Acceleration", "Physics"),
        Pair("Projectile Motion", "Physics"),
        Pair("Simple Pendulum", "Physics"),
        Pair("Ohm's Law Circuit", "Physics"),
        Pair("Quadratic Graph Explorer", "General Math"),
        Pair("States of Matter Particles", "Chemistry")
    )
    val WEEKLY_PLAN_MODES = listOf(
        "Balanced Class 9",
        "Weakest Subject Boost",
        "Pre-Exam Revision"
    )

    fun recommendedTeacherForSubject(subject: String): TeacherPersona {
        val s = subject.lowercase()
        return when {
            "math" in s || "algebra" in s || "geometry" in s || "trig" in s -> TeacherPersona.MATH
            "physics" in s || "chem" in s || "bio" in s || "ict" in s || "science" in s -> TeacherPersona.SCIENCE
            "english" in s -> TeacherPersona.ENGLISH
            "bangla" in s -> TeacherPersona.LANGUAGE
            "account" in s || "finance" in s || "history" in s || "civics" in s || "bgs" in s || "econ" in s -> TeacherPersona.COMMERCE
            else -> TeacherPersona.MENTOR
        }
    }
}
