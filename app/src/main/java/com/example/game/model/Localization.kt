package com.example.game.model

object Localization {
    fun chapterTitle(chapter: ChapterId, lang: AppLanguage): String = when (chapter) {
        ChapterId.CHAPTER_1_ARRIVAL -> if (lang == AppLanguage.ARABIC)
            "الفصل الأول: الوصول إلى المنزل" else "Chapter 1: Arrival at the House"
        ChapterId.CHAPTER_2_SECRETS -> if (lang == AppLanguage.ARABIC)
            "الفصل الثاني: اكتشاف الأسرار" else "Chapter 2: Discovering the Secrets"
        ChapterId.CHAPTER_3_JINN_CHASE -> if (lang == AppLanguage.ARABIC)
            "الفصل الثالث: ظهور الجن والمطاردة" else "Chapter 3: The Jinn & The Chase"
        ChapterId.CHAPTER_4_CEMETERY_BASEMENT -> if (lang == AppLanguage.ARABIC)
            "الفصل الرابع: استكشاف المقبرة والقبو" else "Chapter 4: Cemetery & Basement"
        ChapterId.CHAPTER_5_TRUTH_ESCAPE -> if (lang == AppLanguage.ARABIC)
            "الفصل الخامس: اكتشاف الحقيقة ومحاولة الهروب" else "Chapter 5: The Truth & Escape"
    }

    fun ui(key: String, lang: AppLanguage): String {
        val ar = lang == AppLanguage.ARABIC
        return when (key) {
            "game_title_ar" -> "الدار المهجورة"
            "game_title_en" -> "THE ABANDONED HOUSE"
            "new_game" -> if (ar) "ابدأ اللعبة" else "New Game"
            "continue_game" -> if (ar) "متابعة اللعبة" else "Continue"
            "settings" -> if (ar) "الإعدادات" else "Settings"
            "language" -> if (ar) "اللغة: العربية (الجزائرية)" else "Language: English"
            "exit" -> if (ar) "الخروج" else "Exit"
            "skip" -> if (ar) "تخطي" else "Skip"
            "loading" -> if (ar) "جاري تحميل العالم ثلاثي الأبعاد..." else "Loading 3D World..."
            "headphones_hint" -> if (ar)
                "يُفضّل وضع سماعات الرأس لتجربة الصوت المكاني ثلاثي الأبعاد"
            else "Headphones recommended for 3D Spatial Audio"
            "headphones_active" -> if (ar) "سماعات الرأس متصلة • صوت مكاني" else "Headphones Active • Spatial 3D"
            "autosaved" -> if (ar) "تم الحفظ التلقائي" else "Auto-saved"
            "pause" -> if (ar) "إيقاف مؤقت" else "Paused"
            "resume" -> if (ar) "استئناف اللعب" else "Resume"
            "save_quit" -> if (ar) "حفظ والعودة للقائمة" else "Save & Exit to Title"
            "inventory_title" -> if (ar) "الحقيبة والأدلة" else "Inventory & Evidence"
            "close" -> if (ar) "إغلاق" else "Close"
            "use_battery" -> if (ar) "شحن المصباح بالبطارية" else "Use Battery"
            "empty_bag" -> if (ar) "الحقيبة فارغة الآن. استكشف المنزل لجمع الأدلة والأغراض." else "Your bag is empty. Search drawers, rooms, and the cemetery."
            "fear" -> if (ar) "الخوف" else "Fear"
            "battery" -> if (ar) "البطارية" else "Battery"
            "health" -> if (ar) "الثبات" else "Sanity"
            "sprint" -> if (ar) "جري" else "Sprint"
            "crouch" -> if (ar) "انحناء" else "Crouch"
            "hide_exit" -> if (ar) "خروج من المخبأ" else "Exit Hiding"
            "hiding_msg" -> if (ar) "مختبئ — أطفئ المصباح وابقَ صامتاً" else "Hiding — Turn off light & stay quiet"
            "interact" -> if (ar) "تفاعل" else "Interact"
            "flashlight" -> if (ar) "مصباح" else "Light"
            "bag" -> if (ar) "حقيبة" else "Bag"
            "sfx_vol" -> if (ar) "مستوى المؤثرات الصوتية" else "Sound Effects Volume"
            "music_vol" -> if (ar) "مستوى الموسيقى الرعب" else "Horror Music Volume"
            "quality" -> if (ar) "جودة الرسومات 3D" else "3D Graphics Quality"
            "cam_sens" -> if (ar) "حساسية الكاميرا" else "Camera Sensitivity"
            "gyro_toggle" -> if (ar) "تفعيل الجيروسكوب (تحريك الهاتف)" else "Enable Gyroscope Aim"
            "gyro_sens" -> if (ar) "حساسية الجيروسكوب" else "Gyroscope Sensitivity"
            "vibration" -> if (ar) "اهتزاز الهاتف عند الخوف والأحداث" else "Haptic Vibration"
            "subtitles" -> if (ar) "إظهار الترجمة النصية للحوار" else "Show Dialogue Subtitles"
            "voice_pack_note" -> if (ar)
                "ملاحظة الصوت: تتضمن اللعبة صوتاً مكانياً مُولّداً بالكامل مع دعم إضافة تسجيلات بشرية بالدارجة الجزائرية داخل مجلد darija_voices/ في ملفات التطبيق."
            else
                "Audio Note: Procedural 3D audio + Arabic TTS fallback active. Drop custom Darija .ogg/.wav files into filesDir/darija_voices/ anytime."
            else -> key
        }
    }

    val allItems: Map<String, InventoryItem> = listOf(
        InventoryItem(
            id = "flashlight",
            nameAr = "مصباح يدوي قديم",
            nameEn = "Old Flashlight",
            descAr = "مصباح معدني وجدته في السيارة قبل تعطلها. يضيء الظلام لكن بطاريته تنفد مع الوقت.",
            descEn = "A metal flashlight salvaged from your broken car. Drains battery over time.",
            category = ItemCategory.TOOL
        ),
        InventoryItem(
            id = "key_bedroom",
            nameAr = "مفتاح غرفة النوم النحاسي",
            nameEn = "Brass Bedroom Key",
            descAr = "مفتاح صدئ مخفي داخل درج المطبخ القديم. يفتح باب غرفة النوم الأولى.",
            descEn = "Rusty brass key hidden in the old kitchen drawer. Unlocks Bedroom 1.",
            category = ItemCategory.KEY
        ),
        InventoryItem(
            id = "battery_1",
            nameAr = "بطارية إضافية",
            nameEn = "Spare Battery",
            descAr = "بطارية جافة صالحة لإعادة شحن المصباح اليدوي (+45%).",
            descEn = "Dry-cell battery to recharge your flashlight (+45%).",
            category = ItemCategory.POWER
        ),
        InventoryItem(
            id = "battery_2",
            nameAr = "بطارية احتياطية",
            nameEn = "Reserve Battery",
            descAr = "بطارية وجدتها في كوخ حارس المقبرة (+45%).",
            descEn = "Spare battery found inside the cemetery hut (+45%).",
            category = ItemCategory.POWER
        ),
        InventoryItem(
            id = "letter_code",
            nameAr = "رسالة قديمة ممزقة",
            nameEn = "Torn Old Letter",
            descAr = "رسالة مكتوبة بخط مرتعش تكشف سنة الحادثة المشؤومة التي أغلقوا بها الغرفة الثالثة.",
            descEn = "A trembling letter revealing the cursed year used for the third bedroom's padlock.",
            category = ItemCategory.CLUE,
            readableContentAr = "«ليلة الخامس عشر من شتاء 1994... سمعنا الطرق في القبو والساعة توقفت عند الرابعة. أقفلنا الغرفة الثالثة برقم تلك السنة المشؤومة: 1994. لا تدعوا أحداً يفتح القبو دون إنارة المولد.»",
            readableContentEn = "\"Winter night of 1994... The knocking from the basement stopped the clock. We locked Bedroom 3 with that cursed year: 1994. Never open the basement without powering the generator.\""
        ),
        InventoryItem(
            id = "crowbar",
            nameAr = "عتلة حديدية (أداة فتح الأقفال)",
            nameEn = "Iron Crowbar & Lockpick",
            descAr = "أداة قوية لفتح الألواح الخشبية المسمرة وكسر الأقفال المتصدئة.",
            descEn = "Sturdy iron bar for prying loose wall panels and rusty locks.",
            category = ItemCategory.TOOL
        ),
        InventoryItem(
            id = "diary_symbols",
            nameAr = "دفتر العائلة القديم",
            nameEn = "Old Family Diary",
            descAr = "دفتر فيه رسومات لرموز الحماية الأربعة وترتيبها الصحيح.",
            descEn = "A dusty diary sketching the four protective symbols and their exact sequence.",
            category = ItemCategory.CLUE,
            readableContentAr = "«ترتيب النقوش لكسر الربط في القبو: أولاً القمر (☽)، ثانياً العين (◉)، ثالثاً المفتاح (⚷)، رابعاً الشمس (☀). وخلف الخزانة في الصالة يوجد الجدار الخشبي المجوّف المؤدي للقبو.»",
            readableContentEn = "\"Sequence to break the basement binding: 1. Crescent (☽), 2. Eye (◉), 3. Key (⚷), 4. Sun (☀). Behind the salon cabinet lies the hollow panel leading to the basement.\""
        ),
        InventoryItem(
            id = "generator_fuse",
            nameAr = "فيوز ووقود المولد",
            nameEn = "Generator Fuse & Fuel",
            descAr = "فيوز كهربائي وزجاجة وقود لتشغيل مولد الكهرباء في القبو.",
            descEn = "Electrical fuse and fuel bottle needed to restart the basement generator.",
            category = ItemCategory.POWER
        ),
        InventoryItem(
            id = "key_basement",
            nameAr = "مفتاح القبو الحديدي",
            nameEn = "Iron Basement Key",
            descAr = "مفتاح ثقيل بارد الملمس يفتح باب القبو السري.",
            descEn = "Heavy cold iron key for the secret basement door.",
            category = ItemCategory.KEY
        ),
        InventoryItem(
            id = "shovel",
            nameAr = "مجرفة حارس المقبرة",
            nameEn = "Gravedigger's Trowel",
            descAr = "مجرفة صدئة تُستخدم للحفر عند القبر المعلّم في المقبرة.",
            descEn = "Rusty iron trowel used to dig at the marked grave in the cemetery.",
            category = ItemCategory.TOOL
        ),
        InventoryItem(
            id = "map_house",
            nameAr = "خريطة الدار والمقبرة",
            nameEn = "House & Cemetery Map",
            descAr = "رسم تخطيطي قديم يوضح الطوابق، المقبرة، وباب القبو السري.",
            descEn = "Aged hand-drawn blueprint showing house floors, cemetery hut, and secret basement.",
            category = ItemCategory.CLUE,
            readableContentAr = "الخريطة: الصالة في الوسط، المطبخ شرقاً، الغرف والدرج غرباً. السطح فوق الطابق الثاني. الممر الخلفي يفتح على المقبرة والكوخ الحجري.",
            readableContentEn = "Blueprint: Central Salon, East Kitchen, West Bedrooms & Stairs. Rooftop above 2nd floor. Rear gate leads to Cemetery & Stone Hut."
        ),
        InventoryItem(
            id = "photo_1",
            nameAr = "قطعة صورة عائلية (1/4)",
            nameEn = "Family Photo Piece (1/4)",
            descAr = "الزاوية العليا اليسرى من صورة العائلة.",
            descEn = "Top-left fragment of the torn family photograph.",
            category = ItemCategory.ARTIFACT
        ),
        InventoryItem(
            id = "photo_2",
            nameAr = "قطعة صورة عائلية (2/4)",
            nameEn = "Family Photo Piece (2/4)",
            descAr = "الزاوية العليا اليمنى من صورة العائلة.",
            descEn = "Top-right fragment of the torn family photograph.",
            category = ItemCategory.ARTIFACT
        ),
        InventoryItem(
            id = "photo_3",
            nameAr = "قطعة صورة عائلية (3/4)",
            nameEn = "Family Photo Piece (3/4)",
            descAr = "الزاوية السفلى اليسرى من صورة العائلة.",
            descEn = "Bottom-left fragment of the torn family photograph.",
            category = ItemCategory.ARTIFACT
        ),
        InventoryItem(
            id = "photo_4",
            nameAr = "قطعة صورة عائلية (4/4)",
            nameEn = "Family Photo Piece (4/4)",
            descAr = "الزاوية السفلى اليمنى من صورة العائلة.",
            descEn = "Bottom-right fragment of the torn family photograph.",
            category = ItemCategory.ARTIFACT
        ),
        InventoryItem(
            id = "silver_medallion",
            nameAr = "قلادة الحقيقة الفضية",
            nameEn = "Silver Medallion of Truth",
            descAr = "قلادة مدفونة في المقبرة تحمل اسم صاحب البيت الذي حبس الكيان لإنقاذ عائلته.",
            descEn = "Buried medallion bearing the name of the father who sealed the entity to save his family.",
            category = ItemCategory.ARTIFACT
        )
    ).associateBy { it.id }
}
