package com.infinix.camhelper

data class ChecklistItem(
    val id: String,
    val category: String,
    val label: String,
    val hint: String? = null
)

data class ModePreset(
    val id: String,
    val title: String,
    val badge: String,
    val cameraMode: String,
    val proSettings: String,
    val tips: List<String>,
    val recommendedGrid: GridType
)

enum class GridType(val labelAr: String) {
    NONE("بدون"),
    THIRDS("الأثلاث"),
    GOLDEN_TRIANGLES("مثلثات"),
    PRODUCT_BOX("تناظر/منتج"),
    CINEMA_BARS("سينما 2.39:1")
}

object CameraGuideData {

    val categories = listOf(
        "الكل",
        "التجهيز قبل التصوير",
        "إعدادات الكاميرا (صور وفيديو)",
        "التكوين والإضاءة واللقطة",
        "تثبيت الفيديو",
        "بعد التصوير والمونتاج"
    )

    val checklistItems = listOf(
        // 1. التجهيز قبل التصوير
        ChecklistItem(
            id = "1",
            category = "التجهيز قبل التصوير",
            label = "تنظيف العدسات بقطعة قماش ناعمة",
            hint = "يمنع الضبابية وهالة الأضواء الليلية"
        ),
        ChecklistItem(
            id = "2",
            category = "التجهيز قبل التصوير",
            label = "تفعيل خطوط الشبكة (Grid) ووضع HDR وإطفاء التجميل والفلاتر"
        ),
        ChecklistItem(
            id = "3",
            category = "التجهيز قبل التصوير",
            label = "تفعيل الوضع الصامت أو عدم الإزعاج",
            hint = "يمنع اهتزاز الجهاز من الإشعارات بنص تسجيل الفيديو"
        ),
        ChecklistItem(
            id = "4",
            category = "التجهيز قبل التصوير",
            label = "فحص المساحة الفارغة ونسبة البطارية",
            hint = "فيديوهات 1080p/2K تستهلك مساحة وشحن بسرعة"
        ),
        ChecklistItem(
            id = "19",
            category = "التجهيز قبل التصوير",
            label = "مراقبة مصادر الضوء الخلفية والانعكاسات قبل الكادر",
            hint = "انتبه للإنارة أو الشباك اللي يضرب مباشرة بالعدسة أو بالسطح العاكس"
        ),

        // 2. إعدادات الكاميرا (صور وفيديو)
        ChecklistItem(
            id = "5",
            category = "إعدادات الكاميرا (صور وفيديو)",
            label = "وضع AI CAM للإضاءة الضعيفة، و108MP للنهار القوي فقط"
        ),
        ChecklistItem(
            id = "6",
            category = "إعدادات الكاميرا (صور وفيديو)",
            label = "تجنب الزووم الرقمي والتقريب بجسمك خطوتين"
        ),
        ChecklistItem(
            id = "7",
            category = "إعدادات الكاميرا (صور وفيديو)",
            label = "ضبط الفيديو: 1080p أو 2K بـ 30fps للسينما والليل",
            hint = "خلّ 60fps للنهار ذو الحركة السريعة أو السلو موشن فقط"
        ),
        ChecklistItem(
            id = "8",
            category = "إعدادات الكاميرا (صور وفيديو)",
            label = "ضبط البورتريه على عزل متوسط وإبعاد الهدف عن الخلفية"
        ),
        ChecklistItem(
            id = "9",
            category = "إعدادات الكاميرا (صور وفيديو)",
            label = "بوضع Pro: تثبيت توازن البياض (WB) يدوياً وإبقاء ISO منخفض",
            hint = "نهاراً ISO 100-200 وWB حوالي 5200K-5600K؛ ليلاً لا تتجاوز 800-1600"
        ),
        ChecklistItem(
            id = "20",
            category = "إعدادات الكاميرا (صور وفيديو)",
            label = "للأجسام المتحركة: سرعة غالق 1/500 أو وضع Burst (التتابع)",
            hint = "يجمد الحركة بدون غبش مثل السيارات أو المشي السريع"
        ),

        // 3. التكوين والإضاءة واللقطة
        ChecklistItem(
            id = "10",
            category = "التكوين والإضاءة واللقطة",
            label = "قفل الفوكس والتعرض (AE/AF Lock) وسحب السطوع للأسفل شوية",
            hint = "يحافظ على تفاصيل السماء والأضواء وما يخلي الصورة محروقة"
        ),
        ChecklistItem(
            id = "11",
            category = "التكوين والإضاءة واللقطة",
            label = "تطبيق قاعدة الأثلاث أو المثلثات الذهبية ومراقبة استقامة الأفق"
        ),
        ChecklistItem(
            id = "12",
            category = "التكوين والإضاءة واللقطة",
            label = "التصوير بالساعة الذهبية وجعل الإضاءة بزاوية جانبية 45 درجة"
        ),
        ChecklistItem(
            id = "13",
            category = "التكوين والإضاءة واللقطة",
            label = "تنويع الزوايا لنفس اللقطة (منخفضة، مستوى العين، ومرتفعة)",
            hint = "يعطيك خيارات أقوى ويعمل عمق بالكادر (مقدمة + هدف + خلفية)"
        ),
        ChecklistItem(
            id = "14",
            category = "التكوين والإضاءة واللقطة",
            label = "استخدام مؤقت 3 ثواني أو زر الصوت لالتقاط الصورة",
            hint = "يمنع اهتزاز اليد الخفيف اللي يصير وقت الضغط على الشاشة"
        ),

        // 4. تثبيت الفيديو
        ChecklistItem(
            id = "15",
            category = "تثبيت الفيديو",
            label = "إمساك الجهاز باليدين وتثبيت المرفقين مع قاعدة 5–7 ثواني لكل لقطة"
        ),
        ChecklistItem(
            id = "16",
            category = "تثبيت الفيديو",
            label = "المشية السينمائية الناعمة أو استخدام ترايبود/مقبض صغير",
            hint = "ضروري لأن Infinix Note 30 VIP بدون مانع اهتزاز بصري OIS"
        ),
        ChecklistItem(
            id = "17",
            category = "تثبيت الفيديو",
            label = "ترك ثانية ثبات قبل وبعد بداية ونهاية كل مقطع",
            hint = "يسهّل عليك القص والانتقال النظيف داخل المونتاج"
        ),
        ChecklistItem(
            id = "21",
            category = "تثبيت الفيديو",
            label = "تجنّب الدوران السريع بالرسغ؛ لف بجسمك كله ببطء"
        ),

        // 5. بعد التصوير والمونتاج
        ChecklistItem(
            id = "22",
            category = "بعد التصوير والمونتاج",
            label = "مراجعة آخر لقطة بالتكبير 100% قبل ما تغادر المكان",
            hint = "تأكد إن الفوكس مضبوط وماكو غبش أو عنصر مزعج بالخلفية"
        ),
        ChecklistItem(
            id = "18",
            category = "بعد التصوير والمونتاج",
            label = "تعديل ألوان خفيف وتوحيد الطابع اللوني",
            hint = "خفض Highlights ورفع Shadows وتباين بسيط في Lightroom أو CapCut"
        )
    )

    val presets = listOf(
        ModePreset(
            id = "day",
            title = "نهار",
            badge = "108MP / AI",
            cameraMode = "108MP بالشمس القوية فقط (أو AI CAM + HDR للظل)",
            proSettings = "ISO: 100-200  |  S: 1/250–1/1000  |  WB: 5200K–5600K",
            tips = listOf(
                "اضغط مطولاً لقفل AE/AF ونزّل شريط الشمس شوية حتى السماء ما تحترق.",
                "خلّ الشمس بزاوية جانبية 45°، وتجنّب الزووم الرقمي.",
                "الساعة الذهبية (قبل الغروب بساعة) تعطي أنعم إضاءة."
            ),
            recommendedGrid = GridType.THIRDS
        ),
        ModePreset(
            id = "night",
            title = "ليل",
            badge = "AI CAM",
            cameraMode = "AI CAM للصور (لا تستخدم 108MP) | الفيديو 30fps فقط",
            proSettings = "ISO: لا تتجاوز 800–1600  |  S: 1/60–1/125  |  WB: يدوي",
            tips = listOf(
                "نظف العدسة زين حتى ما تطلع خطوط وهالة من إنارة الشارع.",
                "لا تصوّر بظلام تام؛ اقترب من ضوء شارع أو LED جانبي.",
                "ثبت الموبايل على جسم ثابت أو ترايبود واستخدم مؤقت 3 ثواني."
            ),
            recommendedGrid = GridType.THIRDS
        ),
        ModePreset(
            id = "portrait",
            title = "بورتريه",
            badge = "عزل متوسط",
            cameraMode = "Portrait مع درجة عزل متوسطة وإطفاء Beauty",
            proSettings = "تجنّب أعلى رقم عزل حتى ما تنقص أطراف الشعر",
            tips = listOf(
                "أبعد الشخص عن الخلفية (شجر أو جدار) حتى يصير العزل طبيعي.",
                "خلّ عيون الشخص على الخط الأفقي العلوي بشبكة الأثلاث.",
                "التقط بزاوية مستوى العين أو أقل شوية."
            ),
            recommendedGrid = GridType.THIRDS
        ),
        ModePreset(
            id = "video",
            title = "فيديو",
            badge = "1080p/2K 30fps",
            cameraMode = "1080p أو 2K بـ 30fps (خلّ 60fps للنهار السريع أو السلو موشن)",
            proSettings = "اقفل الفوكس والتعرض قبل تسجيل كل لقطة",
            tips = listOf(
                "فعّل تثبيت الفيديو فقط بالإضاءة الممتازة؛ وبالمشي اثنِ ركبك.",
                "استخدم مؤقت الـ 5–7 ثواني: لقطة واسعة + متوسطة + قريبة.",
                "اترك ثانية ثبات قبل بداية اللقطة وبعد نهايتها للمونتاج."
            ),
            recommendedGrid = GridType.CINEMA_BARS
        ),
        ModePreset(
            id = "product",
            title = "منتج/سيارة",
            badge = "إعلاني",
            cameraMode = "108MP بالنهار أو AI CAM داخل مكان مضاء",
            proSettings = "ISO: 100-400  |  سطوع منخفض قليلاً  |  WB ثابت",
            tips = listOf(
                "استخدم زاوية منخفضة للسيارات، و45° أو مسطح للمنتجات.",
                "راقب الانعكاسات على الزجاج والهيكل قبل الضغط.",
                "وسّط العنصر بمربع التناظر أو على خطوط المثلثات الذهبية."
            ),
            recommendedGrid = GridType.PRODUCT_BOX
        ),
        ModePreset(
            id = "pro",
            title = "Pro يدوي",
            badge = "تحكم كامل",
            cameraMode = "وضع PRO من شريط أوضاع كاميرا انفنكس",
            proSettings = "نهار: ISO 100-200, S 1/250–1/1000, WB 5200K-5600K
ليل: ISO 800-1600 حد أقصى, S 1/60–1/125",
            tips = listOf(
                "تثبيت WB يمنع تغيّر لون الصور من لقطة للثانية.",
                "كلما نزلت ISO كانت الصورة أنظف وأقل تحبّب.",
                "للقطات اللي بيها خطوط معمارية جرّب شبكة المثلثات الذهبية."
            ),
            recommendedGrid = GridType.GOLDEN_TRIANGLES
        )
    )
}
