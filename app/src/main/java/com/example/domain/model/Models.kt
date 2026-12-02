package com.example.domain.model

enum class MuscleGroup(
    val titleUz: String,
    val roleUz: String,
    val isBodyRegion: Boolean = true
) {
    CHEST(
        titleUz = "Ko‘krak",
        roleUz = "Tana oldingi qismini itarish, qo‘llarni markazga yaqinlashtirish va elka bo‘g‘imini barqarorlashtirish."
    ),
    SHOULDERS(
        titleUz = "Yelka",
        roleUz = "Qo‘llarni oldinga, yonga va yuqoriga ko‘tarish hamda yuqori gavda kuchini muvozanatlash."
    ),
    BICEPS(
        titleUz = "Biceps",
        roleUz = "Tirsakni bukish va bilakni tashqariga aylantirish (tortish harakatlarida asosiy kuch)."
    ),
    TRICEPS(
        titleUz = "Triceps",
        roleUz = "Tirsakni yozish, barcha otjimaniya va yuqoriga press harakatlarining yakuniy kuchi."
    ),
    FOREARMS(
        titleUz = "Bilak",
        roleUz = "Tutqich kuchi, barmoq va bilak bo‘g‘imi barqarorligi (planche va bir qo‘l mashqlarida muhim)."
    ),
    BACK(
        titleUz = "Orqa",
        roleUz = "Kuraklarni yaqinlashtirish, qomatni tik tutish va tortish kuchini oshirish."
    ),
    LOWER_BACK(
        titleUz = "Bel",
        roleUz = "Umurtqa pog‘onasini himoya qilish, tana markazini tik va xavfsiz ushlash."
    ),
    ABS(
        titleUz = "Qorin pressi",
        roleUz = "Gavdani barqarorlashtirish, belga tushadigan yukni kamaytirish va umurtqani bukish."
    ),
    QUADS(
        titleUz = "Sonning old qismi",
        roleUz = "Tizzani yozish, o‘tirib-turish, sakrash va yurishda asosiy itaruvchi kuch."
    ),
    HAMSTRINGS(
        titleUz = "Sonning orqa qismi",
        roleUz = "Tizzani bukish va tosni yozish, yugurish hamda bel sog‘lig‘ini himoya qilish."
    ),
    GLUTES(
        titleUz = "Dumba",
        roleUz = "Tosni to‘liq yozish, qomat barqarorligi va pastki tana quvvatining markazi."
    ),
    CALVES(
        titleUz = "Boldir",
        roleUz = "Tovonni ko‘tarish, yurish, yugurish va portlovchi sakrashlarda zarbani yumshatish."
    ),
    FULL_BODY(
        titleUz = "Butun tana",
        roleUz = "Bir vaqtning o‘zida ko‘plab mushak guruhlari va yurak-qon tomir tizimini ishlatadi.",
        isBodyRegion = false
    ),
    WARMUP_STRETCH(
        titleUz = "Qizish va cho‘zilish",
        roleUz = "Bo‘g‘imlarni moylash, qon aylanishini tezlashtirish va mashg‘ulotdan keyingi tiklanishni tezlashtirish.",
        isBodyRegion = false
    )
}

enum class Difficulty(val labelUz: String) {
    BEGINNER("Boshlang‘ich"),
    INTERMEDIATE("O‘rta"),
    ADVANCED("Murakkab")
}

enum class BandResistance(val labelUz: String, val multiplierText: String) {
    NONE("Jihozsiz", "Tana vazni"),
    LIGHT("Yengil (5–10 kg)", "Texnika va qizish uchun"),
    MEDIUM("O‘rta (10–20 kg)", "Asosiy kuch o‘sishi uchun"),
    HEAVY("Kuchli (20–35 kg)", "Yuqori qarshilik")
}

enum class ExerciseUnit(val suffixUz: String) {
    REPS("marta"),
    SECONDS("soniya"),
    MINUTES("daqiqa"),
    REPS_PER_SIDE("marta / har tomon")
}

data class Exercise(
    val id: String,
    val nameUz: String,
    val nameEn: String,
    val category: MuscleGroup,
    val primaryMuscles: List<MuscleGroup>,
    val secondaryMuscles: List<MuscleGroup>,
    val usesBand: Boolean,
    val isPushUp: Boolean = false,
    val isAdvanced: Boolean = false,
    val difficulty: Difficulty,
    val unit: ExerciseUnit,
    val defaultSets: Int,
    val defaultReps: Int,
    val defaultRestSeconds: Int,
    val startPosition: String,
    val steps: List<String>,
    val breathing: String,
    val commonMistakes: List<String>,
    val correctVsWrong: Pair<String, String>,
    val safetyNotes: String,
    val easierId: String? = null,
    val harderId: String? = null,
    val poseId: String = id
)

data class ProgramExerciseItem(
    val exerciseId: String,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int,
    val bandResistance: BandResistance = BandResistance.NONE,
    val phase: WorkoutPhase = WorkoutPhase.MAIN,
    val betweenExerciseRestSeconds: Int = 90
)

enum class WorkoutPhase(val labelUz: String) {
    WARMUP("Qizish"),
    MAIN("Asosiy qism"),
    COOLDOWN("Cho‘zilish")
}

data class DayWorkout(
    val dayIndex: Int, // 0..29
    val weekdayTitleUz: String,
    val focusTitleUz: String,
    val isRestDay: Boolean,
    val isRecoveryDay: Boolean,
    val estimatedMinutes: Int,
    val items: List<ProgramExerciseItem>
)

data class MasteryStage(
    val stageNumber: Int,
    val titleUz: String,
    val exerciseId: String,
    val targetSets: Int,
    val targetReps: Int,
    val criteriaUz: String,
    val tipUz: String
)

data class SkillMasteryPath(
    val id: String,
    val titleUz: String,
    val subtitleUz: String,
    val targetExerciseId: String,
    val safetyRuleUz: String,
    val stages: List<MasteryStage>
)

data class ReadinessCheck(
    val energyLevel: Int = 4, // 1..5
    val muscleFatigue: Int = 2, // 1..5 (5 = very tired)
    val availableMinutes: Int = 35, // 15, 20, 30, 45
    val hasPain: Boolean = false,
    val painArea: String = ""
)

data class UserProfile(
    val weightKg: Float = 70f,
    val heightCm: Int = 178,
    val maxPushUpsBaseline: Int = 30,
    val trainingTimeLabel: String = "Kechqurun (ishdan keyin)",
    val goalLabel: String = "Qorin yog‘ini kamaytirish, pressni tiklash va umumiy mushak rivoji",
    val darkTheme: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val voiceCoachEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val currentDayIndex: Int = 0
)

data class CustomPlanItemModel(
    val exerciseId: String,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int,
    val bandResistance: BandResistance,
    val betweenExerciseRestSeconds: Int = 90
)
