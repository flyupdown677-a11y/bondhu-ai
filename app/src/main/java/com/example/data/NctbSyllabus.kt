package com.example.data

data class SyllabusChapter(
    val chapterKey: String,
    val subject: String,
    val chapterNumber: Int,
    val title: String,
    val quickTip: String
)

object NctbSyllabus {

    private fun ch(
        prefix: String,
        subject: String,
        num: Int,
        title: String,
        tip: String
    ) = SyllabusChapter(
        chapterKey = "${prefix}_ch${num.toString().padStart(2, '0')}",
        subject = subject,
        chapterNumber = num,
        title = title,
        quickTip = tip
    )

    val ALL_CHAPTERS: List<SyllabusChapter> = listOf(
        // General Math
        ch("math", "General Math", 1, "Real Numbers", "Rational vs irrational numbers & recurring decimals"),
        ch("math", "General Math", 2, "Sets and Functions", "Union, intersection, Venn diagrams & domain/range"),
        ch("math", "General Math", 3, "Algebraic Expressions", "Square/cube formulas, factorization & remainders"),
        ch("math", "General Math", 4, "Exponents and Logarithms", "Index laws and log simplification shortcuts"),
        ch("math", "General Math", 5, "Equations in One Variable", "Translating word problems into linear equations"),
        ch("math", "General Math", 6, "Lines, Angles and Triangles", "Parallel line angles & congruence proofs"),
        ch("math", "General Math", 7, "Practical Geometry", "Compass & ruler triangle constructions"),
        ch("math", "General Math", 8, "Circles", "Chords, arcs, tangent & central/inscribed angles"),
        ch("math", "General Math", 9, "Trigonometric Ratio", "sin, cos, tan values & basic identities"),
        ch("math", "General Math", 10, "Distance and Elevation", "Angles of elevation/depression word problems"),
        ch("math", "General Math", 11, "Ratio and Proportion", "Algebraic ratios & continued proportions"),
        ch("math", "General Math", 12, "Simultaneous Equations", "Substitution, elimination & graph solving"),
        ch("math", "General Math", 13, "Finite Series", "Arithmetic & geometric series nth term and sum"),
        ch("math", "General Math", 14, "Ratio, Similarity & Symmetry", "Similar triangles & rotational symmetry"),
        ch("math", "General Math", 15, "Area Related Theorems", "Triangle & parallelogram equal-area theorems"),
        ch("math", "General Math", 16, "Mensuration", "Areas & volumes of prisms, cylinders & cones"),
        ch("math", "General Math", 17, "Statistics", "Mean, median, mode, histogram & ogive curve"),

        // Physics
        ch("phys", "Physics", 1, "Physical Quantities & Measurement", "SI units, dimensions & vernier calipers"),
        ch("phys", "Physics", 2, "Motion", "Distance, displacement, velocity, acceleration & graphs"),
        ch("phys", "Physics", 3, "Force", "Newton's 3 laws, momentum & friction"),
        ch("phys", "Physics", 4, "Work, Power and Energy", "Kinetic/potential energy & efficiency"),
        ch("phys", "Physics", 5, "Pressure and States of Matter", "Density, Pascal's law & Archimedes' principle"),
        ch("phys", "Physics", 6, "Effect of Heat on Matter", "Expansion, latent heat & specific heat capacity"),
        ch("phys", "Physics", 7, "Waves and Sound", "v = fλ, echo timing & pitch vs loudness"),
        ch("phys", "Physics", 8, "Reflection of Light", "Plane/spherical mirrors & ray diagrams"),
        ch("phys", "Physics", 9, "Refraction of Light", "Snell's law, lenses & power of a lens"),
        ch("phys", "Physics", 10, "Static Electricity", "Coulomb's law, electric field & potential"),
        ch("phys", "Physics", 11, "Current Electricity", "Ohm's law, series/parallel circuits & power"),
        ch("phys", "Physics", 12, "Magnetic Effects of Current", "Electromagnets, motors & induction"),
        ch("phys", "Physics", 13, "Modern Physics & Electronics", "Radioactivity, diodes & digital signals"),

        // Chemistry
        ch("chem", "Chemistry", 1, "Concept of Chemistry", "Lab safety symbols & chemistry in daily life"),
        ch("chem", "Chemistry", 2, "States of Matter", "Diffusion, effusion & heating/cooling curves"),
        ch("chem", "Chemistry", 3, "Structure of Matter", "Atomic models, electron shells & isotopes"),
        ch("chem", "Chemistry", 4, "Periodic Table", "Groups, periods, atomic radius & reactivity trends"),
        ch("chem", "Chemistry", 5, "Chemical Bond", "Octet rule, ionic, covalent & metallic bonds"),
        ch("chem", "Chemistry", 6, "Concept of Mole & Calculations", "Molar mass, Avogadro number & stoichiometry"),
        ch("chem", "Chemistry", 7, "Chemical Reactions", "Balancing, redox & reaction rate factors"),
        ch("chem", "Chemistry", 8, "Chemistry and Energy", "Exothermic/endothermic & electrochemical cells"),
        ch("chem", "Chemistry", 9, "Acid-Base Balance", "pH scale, indicators & neutralization"),
        ch("chem", "Chemistry", 10, "Mineral Resources", "Extraction of metals & alloys"),
        ch("chem", "Chemistry", 11, "Fossil Fuels & Organic", "Alkanes, alkenes, alcohols & polymers"),
        ch("chem", "Chemistry", 12, "Chemistry in Our Life", "Soaps, bleaching powder & food chemistry"),

        // Biology
        ch("bio", "Biology", 1, "Lessons on Life", "Five kingdoms & binomial nomenclature"),
        ch("bio", "Biology", 2, "Cells and Tissues", "Plant vs animal cell organelles & tissue types"),
        ch("bio", "Biology", 3, "Cell Division", "Mitosis & meiosis stages and importance"),
        ch("bio", "Biology", 4, "Bioenergetics", "Photosynthesis, respiration & ATP"),
        ch("bio", "Biology", 5, "Food, Nutrition & Digestion", "Nutrients, BMI & human digestive system"),
        ch("bio", "Biology", 6, "Transport in Organisms", "Heart chambers, blood groups & xylem/phloem"),
        ch("bio", "Biology", 7, "Gas Exchange", "Alveoli, breathing mechanics & plant stomata"),
        ch("bio", "Biology", 8, "Excretion in Human", "Nephrons, kidney function & osmoregulation"),
        ch("bio", "Biology", 9, "Firmness and Locomotion", "Bones, joints & antagonistic muscles"),
        ch("bio", "Biology", 10, "Coordination", "Nervous system, hormones & plant tropisms"),
        ch("bio", "Biology", 11, "Reproduction in Organisms", "Pollination, fertilization & human growth"),
        ch("bio", "Biology", 12, "Heredity and Evolution", "DNA, chromosomes & Mendel's laws"),
        ch("bio", "Biology", 13, "Environment of Life", "Food webs, ecosystems & biodiversity"),

        // Higher Math
        ch("hmath", "Higher Math", 1, "Sets and Functions", "One-to-one, onto & inverse functions"),
        ch("hmath", "Higher Math", 2, "Algebraic Expressions", "Cyclic expressions & partial fractions"),
        ch("hmath", "Higher Math", 3, "Geometry", "Pythagoras extensions & Apollonius theorem"),
        ch("hmath", "Higher Math", 4, "Geometric Constructions", "Advanced circle & tangent constructions"),
        ch("hmath", "Higher Math", 5, "Equations", "Quadratic formula & simultaneous systems"),
        ch("hmath", "Higher Math", 6, "Inequalities", "Linear inequalities & number-line graphs"),
        ch("hmath", "Higher Math", 7, "Infinite Series", "Convergence condition & sum to infinity"),
        ch("hmath", "Higher Math", 8, "Trigonometry", "Radians, quadrants & trig equations"),
        ch("hmath", "Higher Math", 9, "Exponential & Log Functions", "Domains, ranges & function graphs"),
        ch("hmath", "Higher Math", 10, "Binomial Expansion", "Pascal's triangle & general term"),
        ch("hmath", "Higher Math", 11, "Coordinate Geometry", "Distance, slope, straight line & area"),
        ch("hmath", "Higher Math", 12, "Planar Vectors", "Addition, subtraction & geometry proofs"),
        ch("hmath", "Higher Math", 13, "Solid Geometry", "Sphere, pyramid & prism volumes"),
        ch("hmath", "Higher Math", 14, "Probability", "Sample spaces, coins, dice & tree diagrams"),

        // English 1st & 2nd
        ch("eng", "English 1st & 2nd", 1, "Seen Passage & Comprehension", "Main ideas, true/false & short answers"),
        ch("eng", "English 1st & 2nd", 2, "Unseen Passage & Summary", "Information transfer & tight 5-line summaries"),
        ch("eng", "English 1st & 2nd", 3, "Right Forms of Verbs", "Tense agreement, modals & passive clues"),
        ch("eng", "English 1st & 2nd", 4, "Narration (Direct & Indirect)", "Reporting verbs, pronoun & tense shifts"),
        ch("eng", "English 1st & 2nd", 5, "Voice Change", "Active to passive across key tenses"),
        ch("eng", "English 1st & 2nd", 6, "Prepositions & Articles", "Fixed phrases & contextual usage"),
        ch("eng", "English 1st & 2nd", 7, "Punctuation & Capitalization", "Dialogue quotes, commas & apostrophes"),
        ch("eng", "English 1st & 2nd", 8, "Tag Questions & Connectors", "Positive/negative tags & flow words"),
        ch("eng", "English 1st & 2nd", 9, "Paragraphs & Composition", "Topic sentence, examples & conclusion"),
        ch("eng", "English 1st & 2nd", 10, "Emails, Letters & Stories", "Proper format & creative endings"),

        // Bangla 1st & 2nd
        ch("ban", "Bangla 1st & 2nd", 1, "গদ্য: নির্বাচিত পাঠ", "মূলভাব, চরিত্র ও উদ্দীপক বিশ্লেষণ"),
        ch("ban", "Bangla 1st & 2nd", 2, "পদ্য: নির্বাচিত কবিতা", "কবির দৃষ্টিভঙ্গি ও কবিতার তাৎপর্য"),
        ch("ban", "Bangla 1st & 2nd", 3, "সহপাঠ: উপন্যাস ও নাটক", "কাহিনি সংক্ষেপ ও গুরুত্বপূর্ণ সংলাপ"),
        ch("ban", "Bangla 1st & 2nd", 4, "ধ্বনি ও বর্ণ প্রকরণ", "স্বরধ্বনি, ব্যঞ্জনধ্বনি ও উচ্চারণ স্থান"),
        ch("ban", "Bangla 1st & 2nd", 5, "সন্ধি", "স্বরসন্ধি ও ব্যঞ্জনসন্ধির সহজ নিয়ম"),
        ch("ban", "Bangla 1st & 2nd", 6, "সমাস", "দ্বন্দ্ব, কর্মধারয়, তৎপুরুষ ও বহুব্রীহি"),
        ch("ban", "Bangla 1st & 2nd", 7, "কারক ও বিভক্তি", "ক্রিয়াপদকে প্রশ্ন করে কারক নির্ণয়"),
        ch("ban", "Bangla 1st & 2nd", 8, "বাক্য প্রকরণ", "সরল, জটিল ও যৌগিক বাক্য রূপান্তর"),
        ch("ban", "Bangla 1st & 2nd", 9, "বাগধারা ও সমার্থক শব্দ", "গুরুত্বপূর্ণ MCQ শব্দভান্ডার চর্চা"),
        ch("ban", "Bangla 1st & 2nd", 10, "ভাবসম্প্রসারণ, চিঠি ও প্রবন্ধ", "গোছানো CQ ও রচনামূলক উত্তর কাঠামো"),

        // ICT
        ch("ict", "ICT", 1, "ICT & Our Bangladesh", "Digital Bangladesh, e-governance & e-learning"),
        ch("ict", "ICT", 2, "Computer & User Safety", "Maintenance, antivirus, backups & troubleshooting"),
        ch("ict", "ICT", 3, "Internet in My Education", "Digital content, ebooks & safe searching"),
        ch("ict", "ICT", 4, "My Writing and Accounts", "Word processing & spreadsheet formulas"),
        ch("ict", "ICT", 5, "Multimedia and Graphics", "Presentations, slides & basic photo editing"),
        ch("ict", "ICT", 6, "Database and Its Usage", "Tables, records, queries & reports"),

        // BGS
        ch("bgs", "BGS", 1, "East Bengal Movement", "1952 Language Movement & rising nationalism"),
        ch("bgs", "BGS", 2, "Independent Bangladesh", "1971 Liberation War & nation rebuilding"),
        ch("bgs", "BGS", 3, "The Solar System & Earth", "Rotation, revolution, seasons & time zones"),
        ch("bgs", "BGS", 4, "Land & Climate of Bangladesh", "Hills, floodplains, monsoon & disasters"),
        ch("bgs", "BGS", 5, "Rivers of Bangladesh", "Padma, Jamuna, Meghna & water resources"),
        ch("bgs", "BGS", 6, "State, Citizenship & Law", "Rights, duties & rule of law"),
        ch("bgs", "BGS", 7, "Organs of Government", "Executive, legislative & judiciary roles"),
        ch("bgs", "BGS", 8, "Democracy & Elections", "Political parties & Election Commission"),
        ch("bgs", "BGS", 9, "Financial & Banking Basics", "Role of Bangladesh Bank & savings"),
        ch("bgs", "BGS", 10, "Sustainable Development", "SDGs, poverty reduction & climate care"),

        // Accounting
        ch("acc", "Accounting", 1, "Introduction to Accounting", "Purpose, users & basic terminology"),
        ch("acc", "Accounting", 2, "Transactions & Equation", "A = L + E effect on every event"),
        ch("acc", "Accounting", 3, "Double Entry System", "Debit & credit rules with shop examples"),
        ch("acc", "Accounting", 4, "Capital & Revenue Items", "Separating long-term assets vs expenses"),
        ch("acc", "Accounting", 5, "Accounts and Ledger", "Journalizing & T-account posting"),
        ch("acc", "Accounting", 6, "Cash Book", "Single, double & triple column cash books"),
        ch("acc", "Accounting", 7, "Trial Balance", "Checking debit/credit totals & errors"),
        ch("acc", "Accounting", 8, "Financial Statements", "Income statement & balance sheet"),

        // Finance & Banking
        ch("fin", "Finance & Banking", 1, "Finance & Business Finance", "Importance & principles of finance"),
        ch("fin", "Finance & Banking", 2, "Sources of Finance", "Short, medium & long-term funding"),
        ch("fin", "Finance & Banking", 3, "Time Value of Money", "Compounding, discounting & FV/PV"),
        ch("fin", "Finance & Banking", 4, "Risk and Uncertainty", "Standard deviation & minimizing risk"),
        ch("fin", "Finance & Banking", 5, "Capital Budgeting", "Payback period & investment decisions"),
        ch("fin", "Finance & Banking", 6, "Central Bank & Banking", "Bangladesh Bank functions & policy"),
        ch("fin", "Finance & Banking", 7, "Commercial Banks", "Savings, current & FDR accounts"),

        // History / Civics
        ch("hist", "History / Civics", 1, "Introduction to History", "Sources, types & importance of history"),
        ch("hist", "History / Civics", 2, "World Civilizations", "Egyptian, Indus, Greek & Roman highlights"),
        ch("hist", "History / Civics", 3, "Ancient Bengal", "Janapadas, Mauryan & Pala dynasties"),
        ch("hist", "History / Civics", 4, "Medieval Bengal", "Sultanate, Mughal rule & culture"),
        ch("hist", "History / Civics", 5, "British Rule in Bengal", "Plassey, resistance & 1905 partition"),
        ch("hist", "History / Civics", 6, "1952 to 1971 Struggle", "Six-Point movement & independence"),
        ch("hist", "History / Civics", 7, "Civics & Citizenship", "Good governance & civic duties"),
        ch("hist", "History / Civics", 8, "Constitution & Rights", "Fundamental rights in Bangladesh")
    )

    fun subjectsForGroup(studyGroup: String): List<String> {
        val core = listOf("General Math", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT")
        return when (studyGroup) {
            "Science" -> listOf("General Math", "Physics", "Chemistry", "Biology", "Higher Math", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT", "BGS", "Accounting", "Finance & Banking", "History / Civics")
            "Business Studies" -> listOf("General Math", "Accounting", "Finance & Banking", "BGS", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT", "Physics", "Chemistry", "Biology", "Higher Math", "History / Civics")
            "Humanities" -> listOf("History / Civics", "BGS", "General Math", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT", "Physics", "Chemistry", "Biology", "Higher Math", "Accounting", "Finance & Banking")
            else -> core + listOf("Physics", "Chemistry", "Biology", "BGS", "Accounting", "Finance & Banking", "History / Civics", "Higher Math")
        }
    }

    fun chaptersForGroup(studyGroup: String): List<SyllabusChapter> {
        val groupSubjects = when (studyGroup) {
            "Science" -> setOf("General Math", "Physics", "Chemistry", "Biology", "Higher Math", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT", "BGS")
            "Business Studies" -> setOf("General Math", "Accounting", "Finance & Banking", "BGS", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT")
            "Humanities" -> setOf("General Math", "History / Civics", "BGS", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT")
            else -> setOf("General Math", "Physics", "Chemistry", "Biology", "English 1st & 2nd", "Bangla 1st & 2nd", "ICT", "BGS")
        }
        return ALL_CHAPTERS.filter { it.subject in groupSubjects }
    }
}
