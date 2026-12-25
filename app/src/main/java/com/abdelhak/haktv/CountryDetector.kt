package com.abdelhak.haktv

object CountryDetector {
    private val COUNTRY_RULES = listOf(
        "🇩🇿 الجزائر" to listOf(
            "algeria", "algerie", "algérie", "alger", "dz ", " dz", "(dz)", "[dz]", "dza",
            "entv", "echorouk", "echourouk", "chourouk", "ennahar", "el bilad", "elbilad",
            "samira tv", "samira", "bahia", "al24", "al 24", "canal algerie", "canal algérie",
            "el heddaf", "el hedaf", "heddaf", "numidia", "dzair", "kbc", "cna",
            "storychannel", "story channel", "berbere", "berbère", "beur tv", "beurtv",
            "essalam", "el djazairia", "djazairia", "al magharibia", "tamazight",
            "tv1 (algeria)", "tv2 (algeria)", "tv3 (algeria)", "tv4 (algeria)",
            "tv5 (algeria)", "tv6 (algeria)", "tv7 (algeria)", "tv8 (algeria)", "tv9 (algeria)",
            "programme national", "a3 algerie", "algerie 3", "coran algerie",
            "الجزائر", "الجزائرية", "الشروق", "النهار", "البلاد", "سميرة", "الهداف", "نوميديا", "السلام", "الأمازيغية"
        ),
        "🇲🇦 المغرب" to listOf(
            "morocco", "maroc", "2m ", "2m(", "2m maroc", "al aoula", "arryadia", "arriyadia",
            "medi1", "medi 1", "chada", "assadissa", "tamazight maroc", "laayoune", "al maghribia",
            "المغرب", "المغربية", "الأولى", "الرياضية المغربية", "السادسة"
        ),
        "🇹🇳 تونس" to listOf(
            "tunisia", "tunisie", "watania", "hannibal", "nessma", "attessia", "el hiwar",
            "carthage", "zitouna", "telvza", "تونس", "الوطنية", "حنبعل", "نسمة", "الحوار"
        ),
        "🇪🇬 مصر" to listOf(
            "egypt", "nile", "dmc", "cbc", "ontime", "on tv", "al kahera", "sada el balad",
            "rotana cinema", "masr", "al nahar", "al hayat", "mehwar", "ten tv", "maspero",
            "مصر", "المصرية", "النيل", "القاهرة", "صدى البلد", "الحياة", "المحور"
        ),
        "🇸🇦 السعودية" to listOf(
            "saudi", "ksa", "al arabiya", "mbc", "sbc", "al ekhbariya", "makkah", "quran",
            "sunnah", "ssc", "rotana", "al majid", "almajd", "al resalah", "iqraa", "asharq",
            "السعودية", "العربية", "الإخبارية", "مكة", "القرآن", "السنة", "المجد", "اقرأ", "روتانا"
        ),
        "🇦🇪 الإمارات" to listOf(
            "uae", "dubai", "abu dhabi", "abudhabi", "sharjah", "sky news arabia", "ad sport",
            "al aan", "cnbc arabia", "ajman", "fujairah", "emirates",
            "إمارات", "الإمارات", "دبي", "أبوظبي", "الشارقة", "سكاي نيوز", "عجمان"
        ),
        "🇶🇦 قطر" to listOf(
            "qatar", "al jazeera", "aljazeera", "bein", "alkass", "al kass", "al rayyan", "alaraby",
            "قطر", "الجزيرة", "الكأس", "بين سبورت", "الريان", "العربي"
        ),
        "🇯🇴 الأردن" to listOf("jordan", "roya", "al mamlaka", "الأردن", "الاردن", "رؤيا", "المملكة"),
        "🇮🇶 العراق" to listOf("iraq", "al sumaria", "rudaw", "al sharqiya", "al hadath", "al rasheed", "dijlah", "العراق", "السومرية", "الشرقية", "الرشيد", "دجلة"),
        "🇱🇧 لبنان" to listOf("lebanon", "lbci", "mtv lebanon", "al jadeed", "al manar", "otv", "nbn", "al mayadeen", "لبنان", "الجديد", "المنار", "الميادين"),
        "🇵🇸 فلسطين" to listOf("palestine", "aqsa", "al aqsa", "فلسطين", "الأقصى"),
        "🇸🇾 سوريا" to listOf("syria", "syrian", "sama tv", "سوريا", "سورية", "سما"),
        "🇰🇼 الكويت" to listOf("kuwait", "ktv", "alrai", "الكويت", "الراي"),
        "🇧🇭 البحرين" to listOf("bahrain", "البحرين"),
        "🇴🇲 عُمان" to listOf("oman", "عمان", "عُمان"),
        "🇾🇪 اليمن" to listOf("yemen", "suhail", "اليمن", "سهيل"),
        "🇱🇾 ليبيا" to listOf("libya", "libyan", "ليبيا"),
        "🇸🇩 السودان" to listOf("sudan", "sudanese", "السودان"),
        "🇲🇷 موريتانيا" to listOf("mauritania", "el mouritaniya", "موريتانيا"),
        "🇹🇷 تركيا" to listOf("turkey", "trt", "turk", "تركيا"),
        "🇫🇷 فرنسا" to listOf("france", "tf1", "bfm", "fr24", "france24", "tv5monde", "فرنسا"),
        "🇬🇧 بريطانيا" to listOf("bbc", "uk ", "sky news", "gb ", "euronews"),
        "🇺🇸 أمريكا" to listOf("usa", "cnn", "fox ", "cnbc", "bloomberg", "nbc", "cbs")
    )

    val DEFAULT_ORDER = listOf(
        "الكل",
        "🇩🇿 الجزائر", "🇲🇦 المغرب", "🇹🇳 تونس", "🇪🇬 مصر",
        "🇸🇦 السعودية", "🇦🇪 الإمارات", "🇶🇦 قطر", "🇯🇴 الأردن",
        "🇮🇶 العراق", "🇱🇧 لبنان", "🇵🇸 فلسطين", "🇸🇾 سوريا",
        "🇰🇼 الكويت", "🇧🇭 البحرين", "🇴🇲 عُمان", "🇾🇪 اليمن",
        "🇱🇾 ليبيا", "🇸🇩 السودان", "🇲🇷 موريتانيا", "🇹🇷 تركيا",
        "🇫🇷 فرنسا", "🇬🇧 بريطانيا", "🇺🇸 أمريكا", "🌍 دول أخرى"
    )

    private val ISO_COUNTRY_MAP = mapOf(
        "dz" to "🇩🇿 الجزائر", "dza" to "🇩🇿 الجزائر", "algeria" to "🇩🇿 الجزائر",
        "ma" to "🇲🇦 المغرب", "mar" to "🇲🇦 المغرب", "morocco" to "🇲🇦 المغرب",
        "tn" to "🇹🇳 تونس", "tun" to "🇹🇳 تونس", "tunisia" to "🇹🇳 تونس",
        "eg" to "🇪🇬 مصر", "egy" to "🇪🇬 مصر", "egypt" to "🇪🇬 مصر",
        "sa" to "🇸🇦 السعودية", "sau" to "🇸🇦 السعودية", "saudi arabia" to "🇸🇦 السعودية",
        "ae" to "🇦🇪 الإمارات", "are" to "🇦🇪 الإمارات", "uae" to "🇦🇪 الإمارات",
        "qa" to "🇶🇦 قطر", "qat" to "🇶🇦 قطر", "qatar" to "🇶🇦 قطر",
        "jo" to "🇯🇴 الأردن", "jor" to "🇯🇴 الأردن", "jordan" to "🇯🇴 الأردن",
        "iq" to "🇮🇶 العراق", "irq" to "🇮🇶 العراق", "iraq" to "🇮🇶 العراق",
        "lb" to "🇱🇧 لبنان", "lbn" to "🇱🇧 لبنان", "lebanon" to "🇱🇧 لبنان",
        "ps" to "🇵🇸 فلسطين", "pse" to "🇵🇸 فلسطين", "palestine" to "🇵🇸 فلسطين",
        "sy" to "🇸🇾 سوريا", "syr" to "🇸🇾 سوريا", "syria" to "🇸🇾 سوريا",
        "kw" to "🇰🇼 الكويت", "kwt" to "🇰🇼 الكويت", "kuwait" to "🇰🇼 الكويت",
        "bh" to "🇧🇭 البحرين", "bhr" to "🇧🇭 البحرين", "bahrain" to "🇧🇭 البحرين",
        "om" to "🇴🇲 عُمان", "omn" to "🇴🇲 عُمان", "oman" to "🇴🇲 عُمان",
        "ye" to "🇾🇪 اليمن", "yem" to "🇾🇪 اليمن", "yemen" to "🇾🇪 اليمن",
        "ly" to "🇱🇾 ليبيا", "lby" to "🇱🇾 ليبيا", "libya" to "🇱🇾 ليبيا",
        "sd" to "🇸🇩 السودان", "sdn" to "🇸🇩 السودان", "sudan" to "🇸🇩 السودان",
        "mr" to "🇲🇷 موريتانيا", "mrt" to "🇲🇷 موريتانيا", "mauritania" to "🇲🇷 موريتانيا",
        "tr" to "🇹🇷 تركيا", "tur" to "🇹🇷 تركيا", "turkey" to "🇹🇷 تركيا",
        "fr" to "🇫🇷 فرنسا", "fra" to "🇫🇷 فرنسا", "france" to "🇫🇷 فرنسا",
        "gb" to "🇬🇧 بريطانيا", "uk" to "🇬🇧 بريطانيا", "gbr" to "🇬🇧 بريطانيا",
        "us" to "🇺🇸 أمريكا", "usa" to "🇺🇸 أمريكا"
    )

    fun detect(name: String, group: String, explicitCountry: String = ""): String {
        val expKey = explicitCountry.trim().lowercase()
        if (expKey.isNotBlank()) {
            ISO_COUNTRY_MAP[expKey]?.let { return it }
            if (explicitCountry.any { it.code > 127 }) return explicitCountry.trim()
        }
        val hay = "$name $group".lowercase()
        for ((label, keys) in COUNTRY_RULES) {
            if (keys.any { hay.contains(it) }) return label
        }
        if (expKey.isNotBlank()) return explicitCountry.trim().uppercase()
        return "🌍 دول أخرى"
    }
}
