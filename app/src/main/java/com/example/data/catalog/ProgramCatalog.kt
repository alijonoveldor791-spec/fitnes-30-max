package com.example.data.catalog

import com.example.domain.model.BandResistance
import com.example.domain.model.DayWorkout
import com.example.domain.model.MasteryStage
import com.example.domain.model.ProgramExerciseItem
import com.example.domain.model.SkillMasteryPath
import com.example.domain.model.WorkoutPhase

object ProgramCatalog {

    val bandSafetyRules: List<String> = listOf(
        "Har mashg‘ulotdan oldin rezina tasmani yirtiq, mayda tirnalish va yupqalashgan joylar bor-yo‘qligiga tekshiring.",
        "Tasmani oyoq ostida bosganda uni poyabzal yoki oyoq kaftining o‘rta qismi (arka) bilan mahkam tuting — barmoq uchidan sirpanib yuzga otilib ketmasin.",
        "Eshik yoki mebelga mahkamlashda tayanch og‘ir va sirpanmaydigan ekaniga ishonch hosil qiling; o‘tkir qirralarga tasmani qo‘ymang.",
        "Otjimaniya yoki squatda tasmani bo‘yin umurtqasiga emas, kuraklar yoki yelka mushaklari ustiga joylashtiring.",
        "Har doim yengil qarshilikdan boshlab texnikani o‘zlashtiring, so‘ngra o‘rta va kuchli tasmaga o‘ting."
    )

    fun generate30DayProgram(maxPushUpsBaseline: Int = 30): List<DayWorkout> {
        val basePushReps = (maxPushUpsBaseline * 0.50f).toInt().coerceIn(8, 22)
        val weekdayNames = listOf(
            "Dushanba", "Seshanba", "Chorshanba", "Payshanba", "Juma", "Shanba", "Yakshanba"
        )

        return (0 until 30).map { dayIdx ->
            val week = dayIdx / 7 // 0..4
            val dow = dayIdx % 7
            val repBump = week * 2
            val extraSet = if (week >= 2) 1 else 0
            val bandLevel = when (week) {
                0 -> BandResistance.LIGHT
                1, 2 -> BandResistance.MEDIUM
                else -> BandResistance.MEDIUM
            }

            if (dayIdx == 29) {
                return@map DayWorkout(
                    dayIndex = dayIdx,
                    weekdayTitleUz = "30-kun · Yakuniy nazorat",
                    focusTitleUz = "Natijalarni baholash va yengil tiklanish",
                    isRestDay = false,
                    isRecoveryDay = true,
                    estimatedMinutes = 30,
                    items = listOf(
                        item("warmup_arm_circles", 1, 40, 20, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("warmup_wrist_prep", 1, 45, 20, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("pushup_standard", 1, basePushReps + 6, 90, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("plank", 1, 50, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("brisk_walk", 1, 20, 30, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("stretch_child_pose", 2, 35, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
            }

            when (dow) {
                0 -> DayWorkout( // Dushanba — Tananing yuqori qismi
                    dayIndex = dayIdx,
                    weekdayTitleUz = weekdayNames[dow],
                    focusTitleUz = "Tananing yuqori qismi (Ko‘krak, Orqa, Yelka, Qo‘llar)",
                    isRestDay = false,
                    isRecoveryDay = false,
                    estimatedMinutes = 38,
                    items = listOf(
                        item("warmup_arm_circles", 1, 40, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("warmup_wrist_prep", 1, 45, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("warmup_scapular_pushups", 2, 12, 30, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("pushup_standard", 3 + extraSet, basePushReps + repBump, 75, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("band_bent_over_row", 3 + extraSet, 12 + repBump, 75, bandLevel, WorkoutPhase.MAIN),
                        item("band_shoulder_press", 3, 10 + repBump, 75, bandLevel, WorkoutPhase.MAIN),
                        item("band_biceps_curl", 2 + extraSet, 12 + repBump, 60, bandLevel, WorkoutPhase.MAIN),
                        item("plank", 2 + extraSet, 30 + week * 5, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("stretch_chest_wall", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN),
                        item("stretch_child_pose", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
                1 -> DayWorkout( // Seshanba — Oyoq, dumba va press
                    dayIndex = dayIdx,
                    weekdayTitleUz = weekdayNames[dow],
                    focusTitleUz = "Oyoq, dumba va press",
                    isRestDay = false,
                    isRecoveryDay = false,
                    estimatedMinutes = 38,
                    items = listOf(
                        item("warmup_cat_cow", 2, 10, 20, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("warmup_hip_openers", 2, 6, 20, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("bodyweight_squat", 3 + extraSet, 15 + repBump, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("band_romanian_deadlift", 3, 12 + repBump, 75, bandLevel, WorkoutPhase.MAIN),
                        item("reverse_lunge", 3, 10 + week, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("glute_bridge", 3, 15 + repBump, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("calf_raise_bw", 3, 16 + repBump, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("reverse_crunch", 3, 12 + repBump, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("stretch_hamstring_hinge", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN),
                        item("stretch_cobra", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
                2 -> DayWorkout( // Chorshanba — Yengil faollik va tiklanish
                    dayIndex = dayIdx,
                    weekdayTitleUz = weekdayNames[dow],
                    focusTitleUz = "Yengil faollik va tiklanish",
                    isRestDay = false,
                    isRecoveryDay = true,
                    estimatedMinutes = 30,
                    items = listOf(
                        item("warmup_cat_cow", 2, 10, 20, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("brisk_walk", 1, 25 + week * 2, 30, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("bird_dog", 2, 10, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("band_pull_apart", 2, 15, 45, BandResistance.LIGHT, WorkoutPhase.MAIN),
                        item("stretch_child_pose", 2, 35, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
                3 -> DayWorkout( // Payshanba — Ko‘krak, orqa, yelka va qo‘llar
                    dayIndex = dayIdx,
                    weekdayTitleUz = weekdayNames[dow],
                    focusTitleUz = "Ko‘krak, orqa, yelka va qo‘llar",
                    isRestDay = false,
                    isRecoveryDay = false,
                    estimatedMinutes = 42,
                    items = listOf(
                        item("warmup_arm_circles", 1, 40, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("warmup_wrist_prep", 1, 45, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("band_seated_row", 3 + extraSet, 14 + repBump, 60, bandLevel, WorkoutPhase.MAIN),
                        item(
                            if (week % 2 == 0) "pushup_eccentric" else "pushup_wide",
                            3 + extraSet,
                            (basePushReps - 3).coerceAtLeast(8) + week,
                            75,
                            BandResistance.NONE,
                            WorkoutPhase.MAIN
                        ),
                        item("band_lateral_raise", 3, 12 + repBump, 60, BandResistance.LIGHT, WorkoutPhase.MAIN),
                        item("band_face_pull", 3, 14 + repBump, 60, bandLevel, WorkoutPhase.MAIN),
                        item("pushup_close", 2 + extraSet, 8 + week, 75, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("band_hammer_curl", 3, 12 + repBump, 60, bandLevel, WorkoutPhase.MAIN),
                        item("stretch_chest_wall", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
                4 -> DayWorkout( // Juma — Yurish va harakatchanlik mashqlari
                    dayIndex = dayIdx,
                    weekdayTitleUz = weekdayNames[dow],
                    focusTitleUz = "Yurish va harakatchanlik mashqlari",
                    isRestDay = false,
                    isRecoveryDay = true,
                    estimatedMinutes = 32,
                    items = listOf(
                        item("warmup_hip_openers", 2, 6, 20, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("brisk_walk", 1, 25 + week * 2, 30, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("dead_bug", 3, 10, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("stretch_hamstring_hinge", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN),
                        item("stretch_child_pose", 2, 35, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
                5 -> DayWorkout( // Shanba — Oyoq, dumba va press
                    dayIndex = dayIdx,
                    weekdayTitleUz = weekdayNames[dow],
                    focusTitleUz = "Oyoq, dumba va press (Kuch va chidamlilik)",
                    isRestDay = false,
                    isRecoveryDay = false,
                    estimatedMinutes = 40,
                    items = listOf(
                        item("warmup_hip_openers", 2, 6, 20, BandResistance.NONE, WorkoutPhase.WARMUP),
                        item("band_squat", 3 + extraSet, 12 + repBump, 75, bandLevel, WorkoutPhase.MAIN),
                        item("band_romanian_deadlift", 3, 12 + repBump, 75, bandLevel, WorkoutPhase.MAIN),
                        item("band_glute_bridge", 3, 14 + repBump, 60, bandLevel, WorkoutPhase.MAIN),
                        item("single_leg_calf_raise", 3, 12 + week, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("bicycle_crunch", 3, 16 + repBump, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("side_plank", 2, 25 + week * 5, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                        item("stretch_hamstring_hinge", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN),
                        item("stretch_cobra", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
                else -> DayWorkout( // Yakshanba — Dam olish
                    dayIndex = dayIdx,
                    weekdayTitleUz = weekdayNames[dow],
                    focusTitleUz = "To‘liq dam olish va mushak tiklanishi",
                    isRestDay = true,
                    isRecoveryDay = true,
                    estimatedMinutes = 10,
                    items = listOf(
                        item("stretch_child_pose", 2, 35, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN),
                        item("warmup_cat_cow", 1, 10, 20, BandResistance.NONE, WorkoutPhase.COOLDOWN)
                    )
                )
            }
        }
    }

    private fun item(
        id: String,
        sets: Int,
        reps: Int,
        rest: Int,
        band: BandResistance,
        phase: WorkoutPhase
    ) = ProgramExerciseItem(
        exerciseId = id,
        sets = sets,
        reps = reps,
        restSeconds = rest,
        bandResistance = band,
        phase = phase,
        betweenExerciseRestSeconds = when (phase) {
            WorkoutPhase.WARMUP -> 30
            WorkoutPhase.MAIN -> 90
            WorkoutPhase.COOLDOWN -> 20
        }
    )

    // ==================== 7 SKILL MASTERY PATHS ====================
    val skillMasteryPaths: List<SkillMasteryPath> = listOf(
        SkillMasteryPath(
            id = "skill_one_arm_pushup",
            titleUz = "Bir qo‘lda otjimaniya",
            subtitleUz = "7 bosqichli xavfsiz texnika akademiyasi",
            targetExerciseId = "pushup_one_arm",
            safetyRuleUz = "Keyingi bosqichga o‘tish faqat kunlar soniga emas, har bir bosqichni og‘riqsiz va to‘g‘ri texnikada bajara olishingizga bog‘liq.",
            stages = listOf(
                MasteryStage(1, "Oddiy otjimaniya texnikasini mustahkamlash", "pushup_standard", 3, 20, "Tirsaklar 45°, bel tekis, 3×20 og‘riqsiz.", "Pastga tushishda 2 soniya nazorat qiling."),
                MasteryStage(2, "Og‘irlikni navbat bilan qo‘llarga o‘tkazish", "pushup_weight_shift", 3, 12, "Tosni burmay har tomonga sekin siljish.", "Kaftlarni polga mahkam bosing."),
                MasteryStage(3, "Staggered otjimaniya", "pushup_staggered", 3, 12, "Har ikki tomonda 12 tadan muvozanatli bajarish.", "Orqa qo‘l bilan yengilroq itaring."),
                MasteryStage(4, "Kamonchi otjimaniya (Archer)", "pushup_archer", 3, 8, "Bir qo‘l deyarli to‘g‘ri, 3×8 sifatli takror.", "Yelkalar yerga parallel qolsin."),
                MasteryStage(5, "Baland tayanchda bir qo‘lli otjimaniya", "pushup_one_arm_elevated", 3, 6, "Mustahkam stol/skameykada og‘riqsiz 3×6.", "Oyoqlarni yelkadan kengroq qo‘ying."),
                MasteryStage(6, "Tayanch balandligini kamaytirish (Yordamchi)", "pushup_one_arm_assisted", 3, 5, "Past tayanch yoki barmoq yordami bilan 3×5.", "Yordamchi qo‘lga minimal yuk bering."),
                MasteryStage(7, "Nazoratli bir qo‘lda otjimaniya", "pushup_one_arm", 3, 4, "Polda tosni burmay to‘liq amplitudada 3×4.", "Haftasiga ko‘pi bilan 2 marta bajaring.")
            )
        ),
        SkillMasteryPath(
            id = "skill_diamond",
            titleUz = "Olmos usulida otjimaniya",
            subtitleUz = "Triceps va ichki ko‘krak kuchi",
            targetExerciseId = "pushup_diamond",
            safetyRuleUz = "Bilak yoki tirsakda sanchiq bo‘lsa, darhol tor usulga qayting.",
            stages = listOf(
                MasteryStage(1, "Oddiy otjimaniya bazasi", "pushup_standard", 3, 18, "To‘liq amplituda bilan 3×18.", "Kuraklarni barqaror tuting."),
                MasteryStage(2, "Tor qo‘lli otjimaniya", "pushup_close", 3, 12, "Tirsaklar qovurg‘a yonida, 3×12.", "Kaftlar yelka kengligida."),
                MasteryStage(3, "Tizzada olmos otjimaniya", "pushup_knee", 3, 12, "Olmos kaftlar bilan tizzada 3×12 og‘riqsiz.", "Barmoqlar ko‘krak markazi ostida."),
                MasteryStage(4, "To‘liq Olmos otjimaniya", "pushup_diamond", 3, 10, "To‘liq plankda 3×10 nazoratli bajarish.", "Tirsaklarni yonga ochib yubormang.")
            )
        ),
        SkillMasteryPath(
            id = "skill_archer",
            titleUz = "Archer push-up (Kamonchi)",
            subtitleUz = "Bir tomonlama ko‘krak va yelka nazorati",
            targetExerciseId = "pushup_archer",
            safetyRuleUz = "Yelka oldida noqulaylik bo‘lsa, kenglikni biroz kamaytiring.",
            stages = listOf(
                MasteryStage(1, "Keng qo‘lli otjimaniya", "pushup_wide", 3, 15, "Yelka og‘rig‘isiz 3×15.", "Bilaklar pastda vertikal."),
                MasteryStage(2, "Og‘irlikni ko‘chirish", "pushup_weight_shift", 3, 14, "Har tomonga 7 tadan silliq siljish.", "Qorin mushaklari qattiq."),
                MasteryStage(3, "Staggered otjimaniya", "pushup_staggered", 3, 12, "Asimmetrik yuklamada nazorat.", "Tosni tekis saqlang."),
                MasteryStage(4, "To‘liq Kamonchi otjimaniya", "pushup_archer", 3, 8, "Har qo‘lga 8 tadan toza texnika.", "Yordamchi qo‘l tirsagi tekis.")
            )
        ),
        SkillMasteryPath(
            id = "skill_pseudo_planche",
            titleUz = "Pseudo planche push-up",
            subtitleUz = "Oldingi yelka va bilak quvvati",
            targetExerciseId = "pushup_pseudo_planche",
            safetyRuleUz = "Har mashg‘ulotdan oldin bilaklarni 2 daqiqa qizdirish majburiy.",
            stages = listOf(
                MasteryStage(1, "Bilak va barmoq tayyorlovi", "warmup_wrist_prep", 2, 45, "Bilaklarda og‘riqsiz 45 soniya egilish.", "Barmoqlarni keng yoying."),
                MasteryStage(2, "Pauzali oddiy otjimaniya", "pushup_paused", 3, 12, "Pastki nuqtada 2 soniya pauza bilan 3×12.", "Kuraklarni nazorat qiling."),
                MasteryStage(3, "Olmos otjimaniya", "pushup_diamond", 3, 10, "Triceps va oldingi yelka kuchi.", "Tirsaklar orqaga yo‘nalsin."),
                MasteryStage(4, "Pseudo planche otjimaniya", "pushup_pseudo_planche", 3, 6, "Yelka kaftlardan oldinda 3×6.", "Egilish burchagini asta oshiring.")
            )
        ),
        SkillMasteryPath(
            id = "skill_clap",
            titleUz = "Qarsakli otjimaniya",
            subtitleUz = "Portlovchi ko‘krak va tezkor kuch",
            targetExerciseId = "pushup_clap",
            safetyRuleUz = "Charchagan holatda bajarmang — qo‘nish har doim yumshoq bo‘lishi shart.",
            stages = listOf(
                MasteryStage(1, "Pauzali otjimaniya (Pastki start kuchi)", "pushup_paused", 3, 12, "Inersiyasiz tez ko‘tarilish bilan 3×12.", "Pastda 1 soniya to‘xtab tez chiqing."),
                MasteryStage(2, "Baland tayanchda portlovchi itarish", "pushup_incline", 3, 10, "Kaftlarni tayanchdan yengil uzib qo‘nish.", "Tirsaklarni yumshoq tuting."),
                MasteryStage(3, "Polda portlovchi otjimaniya", "pushup_explosive", 3, 8, "Kaftlar 5 sm ko‘tariladi, yumshoq qo‘nish.", "Yumshoq gilamchada bajaring."),
                MasteryStage(4, "Qarsakli otjimaniya", "pushup_clap", 3, 6, "Havoda toza qarsak va tirsakni qulflamay qo‘nish.", "Setlar orasida 2 daqiqa dam oling.")
            )
        ),
        SkillMasteryPath(
            id = "skill_pike",
            titleUz = "Pike push-up",
            subtitleUz = "Yelka kuchi va vertikal itarish",
            targetExerciseId = "pushup_pike",
            safetyRuleUz = "Tirsaklar yonga ochilib ketmasin — bosh kaftlardan oldinga tushadi.",
            stages = listOf(
                MasteryStage(1, "Oyoqlar balandlikda otjimaniya", "pushup_decline", 3, 12, "Yuqori ko‘krak va yelka nazorati 3×12.", "Belni cho‘ktirmang."),
                MasteryStage(2, "Pike holatida yelka itarish", "pike_shoulder_shrug", 3, 12, "Tos baland, kurak harakati 3×12.", "Tizzalar iloji boricha to‘g‘ri."),
                MasteryStage(3, "Hindu otjimaniya", "pushup_hindu", 3, 10, "Yelka harakatchanligi va kuchi 3×10.", "Silliq harakat qiling."),
                MasteryStage(4, "To‘liq Pike otjimaniya", "pushup_pike", 3, 10, "Bosh polga tegib-tegmay qaytadi, 3×10.", "Oyoq uchiga chiqib qiyinlashtiring.")
            )
        ),
        SkillMasteryPath(
            id = "skill_handstand",
            titleUz = "Devorga tayangan holda qo‘lda turish",
            subtitleUz = "Vertikal muvozanat va yelka barqarorligi",
            targetExerciseId = "wall_handstand_hold",
            safetyRuleUz = "Bosh aylanishi yoki bilakda og‘riq bo‘lsa darhol tushing.",
            stages = listOf(
                MasteryStage(1, "Bilak qizdirish va Plank", "plank", 3, 45, "45 soniya toza plank va og‘riqsiz bilak.", "Qorin va dumbani qattiq tuting."),
                MasteryStage(2, "Pike yelka itarish", "pike_shoulder_shrug", 3, 12, "Yelkalarni quloqqa itarish kuchi.", "Tirsaklarni qulflang."),
                MasteryStage(3, "Pike otjimaniya", "pushup_pike", 3, 8, "Vertikal itarish kuchi 3×8.", "Nazorat bilan tushing."),
                MasteryStage(4, "Devorga tayangan qo‘lda turish", "wall_handstand_hold", 3, 25, "Belni qayirmay 25 soniya barqaror turish.", "Barmoq uchlari bilan muvozanatni ushlang.")
            )
        )
    )
}
