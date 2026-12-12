package com.example.data.seed

import com.example.data.model.CefrLevel
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import com.example.data.model.LessonInfo
import com.example.data.model.PlacementQuestion
import com.example.data.model.PronunciationDrill
import com.example.data.model.UnitInfo
import com.example.data.model.VocabItem

object SeedHigherLevelsAndExtras {
    val extraVocab: List<VocabItem> = listOf(
        VocabItem("v_a2_station", "Station", "/ˈsteɪʃən/", "محطة", "Go straight, then turn left at the station.", "امشِ طوالي ثم اتجه يساراً عند المحطة.", "مقطع tion ينطق دائماً (شَن).", "🚉", "A2", "a2_u1"),
        VocabItem("v_a2_headache", "Headache", "/ˈhedeɪk/", "صداع", "I have a bad headache today.", "عندي صداع شديد اليوم.", "مقطع ch في ache ينطق K.", "🤕", "A2", "a2_u2"),
        VocabItem("v_b1_deadline", "Deadline", "/ˈdedlaɪn/", "آخر موعد للتسليم", "Our project deadline is next Thursday.", "آخر موعد لمشروعنا الخميس القادم.", "كلمة أساسية جداً في الجامعة والعمل.", "⏳", "B1", "b1_u1"),
        VocabItem("v_b1_resume", "Resume / CV", "/ˈrezəmeɪ/", "السيرة الذاتية", "I updated my CV for the internship.", "حدّثت سيرتي الذاتية للتدريب.", "CV اختصار شائع جداً في مصر وأوروبا.", "📄", "B1", "b1_u2"),
        VocabItem("v_b2_research", "Research", "/rɪˈsɜːrtʃ/", "بحث علمي", "This research supports our hypothesis.", "هذا البحث يدعم فرضيتنا.", "نطق ea هنا مثل حرف مد عميق.", "🔬", "B2", "b2_u1"),
        VocabItem("v_b2_persuade", "Persuade", "/pərˈsweɪd/", "يقنع", "She tried to persuade the committee.", "حاولت إقناع اللجنة.", "u بعد s تنطق هنا كـ W.", "🗣️", "B2", "b2_u2"),
    )

    val higherUnits: List<UnitInfo> = listOf(
        UnitInfo(
            id = "a2_u1",
            levelId = "A2",
            titleEn = "Directions, Travel & Past Events",
            titleAr = "الاتجاهات والسفر والماضي",
            topicTag = "السفر والماضي",
            orderIndex = 1,
            lessons = listOf(
                LessonInfo(
                    id = "a2_u1_l1",
                    unitId = "a2_u1",
                    levelId = "A2",
                    titleEn = "Asking for Directions",
                    titleAr = "وصف الاتجاهات في المدينة",
                    subtitleAr = "Turn left, go straight، وحكاية مشوار أمس",
                    estimatedMinutes = 5,
                    xpReward = 35,
                    exercises = listOf(
                        ExerciseItem("a2_u1_l1_e1", ExerciseType.VOCAB_CARD, "وصف المكان في المدينة:", vocabRef = extraVocab[0]),
                        ExerciseItem(
                            id = "a2_u1_l1_e2",
                            type = ExerciseType.FILL_BLANK,
                            promptAr = "اختر الماضي البسيط الصحيح (ذهبت إلى المحطة أمس):",
                            promptEn = "Yesterday I ____ to the train station.",
                            options = listOf("went", "go", "going", "goes"),
                            correctAnswer = "went",
                            grammarTipAr = "الفعل go ماضيه شاذ وهو went.",
                        ),
                        ExerciseItem(
                            id = "a2_u1_l1_e3",
                            type = ExerciseType.SPEAK_SENTENCE,
                            promptAr = "انطق وصف الطريق:",
                            promptEn = "Go straight and turn left at the station",
                            audioText = "Go straight and turn left at the station",
                            correctAnswer = "Go straight and turn left at the station",
                            grammarTipAr = "straight الـ gh فيها صامتة!",
                        ),
                    ),
                ),
            ),
        ),
        UnitInfo(
            id = "b1_u1",
            levelId = "B1",
            titleEn = "University, Work & Phone Calls",
            titleAr = "الجامعة وسوق العمل والمكالمات",
            topicTag = "العمل والجامعة",
            orderIndex = 1,
            lessons = listOf(
                LessonInfo(
                    id = "b1_u1_l1",
                    unitId = "b1_u1",
                    levelId = "B1",
                    titleEn = "Deadlines & Internship Calls",
                    titleAr = "التواصل في المشاريع والتدريب",
                    subtitleAr = "المستقبل والأفعال الناقصة (should / could)",
                    estimatedMinutes = 6,
                    xpReward = 40,
                    exercises = listOf(
                        ExerciseItem("b1_u1_l1_e1", ExerciseType.VOCAB_CARD, "مفردات أساسية للجامعة:", vocabRef = extraVocab[2]),
                        ExerciseItem("b1_u1_l1_e2", ExerciseType.VOCAB_CARD, "السيرة الذاتية:", vocabRef = extraVocab[3]),
                        ExerciseItem(
                            id = "b1_u1_l1_e3",
                            type = ExerciseType.SPEAK_SENTENCE,
                            promptAr = "درّب صوتك على جملة مكالمة احترافية:",
                            promptEn = "Could we move the deadline to Thursday?",
                            audioText = "Could we move the deadline to Thursday?",
                            correctAnswer = "Could we move the deadline to Thursday",
                            grammarTipAr = "Could we...? أرقى وأكثر احترافية من Can we...?",
                        ),
                    ),
                ),
            ),
        ),
        UnitInfo(
            id = "b2_u1",
            levelId = "B2",
            titleEn = "Academic English & IELTS/TOEFL Basics",
            titleAr = "مسار الجامعة الأكاديمي و IELTS/TOEFL",
            topicTag = "مسار أكاديمي",
            orderIndex = 1,
            trackName = "Academic & IELTS Track",
            lessons = listOf(
                LessonInfo(
                    id = "b2_u1_l1",
                    unitId = "b2_u1",
                    levelId = "B2",
                    titleEn = "Expressing Opinions & Evidence",
                    titleAr = "عرض الرأي والحجج الأكاديمية",
                    subtitleAr = "تراكيب الشرط (Conditionals) والمناقشة المتقدمة",
                    estimatedMinutes = 6,
                    xpReward = 50,
                    exercises = listOf(
                        ExerciseItem("b2_u1_l1_e1", ExerciseType.VOCAB_CARD, "البحث العلمي:", vocabRef = extraVocab[4]),
                        ExerciseItem("b2_u1_l1_e2", ExerciseType.VOCAB_CARD, "الإقناع الأكاديمي:", vocabRef = vPersuade()),
                        ExerciseItem(
                            id = "b2_u1_l1_e3",
                            type = ExerciseType.FILL_BLANK,
                            promptAr = "أكمل جملة الشرط الثانية (If + past, would + verb):",
                            promptEn = "If students practiced speaking daily, they ____ gain confidence fast.",
                            options = listOf("would", "will", "are", "have"),
                            correctAnswer = "would",
                            grammarTipAr = "الحالة الشرطية الثانية تعبّر عن نتيجة تخيلية أو مرجوة.",
                        ),
                        ExerciseItem(
                            id = "b2_u1_l1_e4",
                            type = ExerciseType.SPEAK_SENTENCE,
                            promptAr = "انطق عبارة نقاش أكاديمي:",
                            promptEn = "In my opinion, consistent practice outweighs memorization",
                            audioText = "In my opinion, consistent practice outweighs memorization",
                            correctAnswer = "In my opinion consistent practice outweighs memorization",
                            grammarTipAr = "عبارات مثل In my opinion ترفع درجتك في محادثة IELTS.",
                        ),
                    ),
                ),
            ),
        ),
    )

    private fun vPersuade() = extraVocab[5]

    val placementQuestions: List<PlacementQuestion> = listOf(
        PlacementQuestion(
            id = "pq_1",
            targetLevel = CefrLevel.A0,
            promptAr = "اسمع الكلمة الإنجليزية: ما معناها بالعربية؟",
            promptEn = "Listen and choose the Arabic meaning",
            audioText = "Book",
            options = listOf("كتاب", "قلم", "جامعة", "قهوة"),
            correctOption = "كتاب",
        ),
        PlacementQuestion(
            id = "pq_2",
            targetLevel = CefrLevel.A0,
            promptAr = "أكمل الجملة: (أنا أدرس الهندسة)",
            promptEn = "I ____ engineering at university.",
            options = listOf("study", "studies", "studying", "am study"),
            correctOption = "study",
        ),
        PlacementQuestion(
            id = "pq_3",
            targetLevel = CefrLevel.A1,
            promptAr = "اختر الجملة الصحيحة للسؤال عن السعر:",
            promptEn = "Choose the correct question:",
            options = listOf("How much is this coffee?", "How many is this coffee?", "What price you coffee?", "Where much coffee?"),
            correctOption = "How much is this coffee?",
        ),
        PlacementQuestion(
            id = "pq_4",
            targetLevel = CefrLevel.A1,
            promptAr = "اختر حرف الجر المناسب: My lecture is ____ 9 o'clock ____ Monday.",
            promptEn = "My lecture is ____ 9 o'clock ____ Monday.",
            options = listOf("at / on", "in / at", "on / in", "to / at"),
            correctOption = "at / on",
        ),
        PlacementQuestion(
            id = "pq_5",
            targetLevel = CefrLevel.A2,
            promptAr = "أكمل الجملة في الماضي: Yesterday, we ____ to Alexandria.",
            promptEn = "Yesterday, we ____ to Alexandria.",
            options = listOf("went", "go", "gone", "going"),
            correctOption = "went",
        ),
        PlacementQuestion(
            id = "pq_6",
            targetLevel = CefrLevel.B1,
            promptAr = "اختر الصياغة الأنسب لرسالة رسمية أو تدريب جامعي:",
            promptEn = "Which sentence is most polite and natural?",
            options = listOf(
                "Could you please clarify the project deadline?",
                "Tell me the deadline right now.",
                "You must give deadline to me.",
                "Deadline where is it?",
            ),
            correctOption = "Could you please clarify the project deadline?",
        ),
        PlacementQuestion(
            id = "pq_7",
            targetLevel = CefrLevel.B2,
            promptAr = "أكمل الجملة الشرطية: If I had known about the scholarship, I ____ applied earlier.",
            promptEn = "If I had known about the scholarship, I ____ applied earlier.",
            options = listOf("would have", "will have", "am having", "had"),
            correctOption = "would have",
        ),
        PlacementQuestion(
            id = "pq_8_speak",
            targetLevel = CefrLevel.A1,
            promptAr = "اختبار نطق سريع: اضغط على المايك واقرأ الجملة بصوتك (أو تخطَّ إذا كنت في مكان هادئ):",
            promptEn = "Hello, I am a university student and I want to speak English fluently.",
            audioText = "Hello, I am a university student and I want to speak English fluently.",
            speakingTarget = "Hello I am a university student and I want to speak English fluently",
        ),
    )

    val pronunciationDrills: List<PronunciationDrill> = listOf(
        PronunciationDrill(
            id = "drill_p_b",
            soundTitle = "P vs B (الهواء مقابل الاهتزاز)",
            ipaSymbol = "/p/ vs /b/",
            contrastHintAr = "في الإنجليزية حرف P يخرج معه نفس هواء قوي (مثل نفخ شمعة خفيف)، بينما B بدون هواء مع اهتزاز الشفتين.",
            mouthTipAr = "أغلق شفتيك تماماً، احبس الهواء لحظة ثم أطلقه بقوة في P (Pen, Paper) وبرفق في B (Book, Bag).",
            practiceWords = listOf("Pen" to "قلم", "Ben" to "اسم بين", "Paper" to "ورقة", "Bag" to "شنطة"),
            practiceSentence = "Please put the blue pen in the paper bag.",
            practiceSentenceAr = "من فضلك ضع القلم الأزرق في الشنطة الورقية.",
        ),
        PronunciationDrill(
            id = "drill_v_f",
            soundTitle = "V vs F (الشفة والاهتزاز)",
            ipaSymbol = "/v/ vs /f/",
            contrastHintAr = "كلاهما بنفس شكل الفم، لكن V تهتز فيها الأحبال الصوتية (ضع يدك على حلقك للتأكد).",
            mouthTipAr = "لامس برفق باطن الشفة السفلى بطرف الأسنان العليا وأخرج صوتاً مهتزاً في Very و Five.",
            practiceWords = listOf("Very" to "جداً", "Ferry" to "عبارة", "Five" to "خمسة", "Coffee" to "قهوة"),
            practiceSentence = "Five very good friends drank coffee.",
            practiceSentenceAr = "خمسة أصدقاء رائعين شربوا القهوة.",
        ),
        PronunciationDrill(
            id = "drill_th",
            soundTitle = "TH (/θ/ الثاء و /ð/ الذال)",
            ipaSymbol = "/θ/ & /ð/",
            contrastHintAr = "لا تنطقها S أو Z أو T! استخدم مخرج الثاء والذال العربيين بالضبط.",
            mouthTipAr = "أخرج طرف لسانك ١ مم فقط بين الأسنان العليا والسفلى. بدون اهتزاز = Think، باهتزاز = This.",
            practiceWords = listOf("Think" to "يفكر", "Three" to "ثلاثة", "This" to "هذا", "Brother" to "أخ"),
            practiceSentence = "I think this is my brother's third book.",
            practiceSentenceAr = "أعتقد أن هذا ثالث كتاب لأخي.",
        ),
        PronunciationDrill(
            id = "drill_r",
            soundTitle = "English R (الراء الناعمة)",
            ipaSymbol = "/r/",
            contrastHintAr = "الراء العربية تضرب سقف الحلق (تكرير)، أما الإنجليزية فتكون ناعمة ومستمرة دون لمس سقف الحلق.",
            mouthTipAr = "اثنِ طرف لسانك للخلف قليلاً في منتصف الفم دون أن يلمس السقف، وضم شفتيك قليلاً.",
            practiceWords = listOf("Red" to "أحمر", "Read" to "يقرأ", "Right" to "صحيح / يمين", "Research" to "بحث"),
            practiceSentence = "Read the red report right now.",
            practiceSentenceAr = "اقرأ التقرير الأحمر حالاً.",
        ),
    )
}
