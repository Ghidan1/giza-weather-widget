package com.ahmed.gizaweather.data

/** One weather snapshot for the selected city. */
data class WeatherSnapshot(
    val cityName: String,
    val temperature: Double,
    val weatherCode: Int,
    val windSpeed: Double,
    val high: Double,
    val low: Double,
    val rainChance: Int,
    /** Epoch millis of the successful fetch. */
    val fetchedAt: Long,
)

/** WMO weather code -> Arabic description. */
fun weatherDescription(code: Int): String = when (code) {
    0 -> "صافٍ"
    1 -> "صافٍ غالبًا"
    2 -> "غائم جزئيًا"
    3 -> "غائم"
    45, 48 -> "ضباب"
    51, 53, 55 -> "رذاذ خفيف"
    56, 57 -> "رذاذ متجمد"
    61 -> "مطر خفيف"
    63 -> "مطر"
    65 -> "مطر غزير"
    66, 67 -> "مطر متجمد"
    71, 73, 75, 77 -> "ثلج"
    80 -> "زخات مطر خفيفة"
    81 -> "زخات مطر"
    82 -> "زخات مطر غزيرة"
    85, 86 -> "زخات ثلج"
    95 -> "عاصفة رعدية"
    96, 99 -> "عاصفة رعدية مع بَرَد"
    else -> "غير معروف"
}

/** Condition group used to pick an icon. */
enum class ConditionKind { SUNNY, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM }

fun conditionKind(code: Int): ConditionKind = when (code) {
    0, 1 -> ConditionKind.SUNNY
    2 -> ConditionKind.PARTLY
    3 -> ConditionKind.CLOUDY
    45, 48 -> ConditionKind.FOG
    51, 53, 55, 56, 57 -> ConditionKind.DRIZZLE
    61, 63, 65, 66, 67, 80, 81, 82 -> ConditionKind.RAIN
    71, 73, 75, 77, 85, 86 -> ConditionKind.SNOW
    95, 96, 99 -> ConditionKind.STORM
    else -> ConditionKind.CLOUDY
}

/** One-line outfit suggestion from temperature, rain chance and wind. */
fun outfitSuggestion(temp: Double, rainChance: Int, windSpeed: Double): String {
    val base = when {
        temp >= 30 -> "الجو حر — لبس خفيف وقطعة قطنية، واشرب مية كتير"
        temp >= 24 -> "جو معتدل — تيشيرت خفيف يكفي"
        temp >= 18 -> "الجو لطيف — ممكن جاكيت خفيف بالليل"
        temp >= 12 -> "الجو بارد — سويتر تحت جاكيت"
        else -> "الجو بارد جدًا — جاكيت تقيل وطبقات"
    }
    val extras = buildList {
        if (rainChance >= 40) add("وفيه احتمال مطر — خد معاك جاكيت أو شمسية")
        else if (rainChance >= 20) add("واحتمال مطر خفيف — جاكيت مقاوم للمية احتياطي")
        if (windSpeed >= 30) add("والهوا قوي — اقفل الجاكيت")
    }
    return base + if (extras.isEmpty()) "" else "، " + extras.joinToString("، ")
}
