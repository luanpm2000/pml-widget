package vn.pml.widget.pml_widget

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

data class NativeLunarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeap: Boolean,
    val julianDay: Int
) {
    fun shortLabel(): String = if (isLeap) "$day/$month N" else "$day/$month"
}

data class DayDetailInfo(
    val year: Int,
    val month: Int,
    val day: Int,
    val lunar: NativeLunarDate,
    val weekdayVi: String,
    val yearCanChi: String,
    val monthCanChi: String,
    val dayCanChi: String,
    val tyHourCanChi: String,
    val auspiciousHours: List<String>,
    val dayQuality: String,
    val starName12: String,
    val trucName: String,
    val hyThanDirection: String,
    val taiThanDirection: String,
    val holidayName: String?
) {
    val isAuspiciousDay: Boolean get() = dayQuality == "Ngày Hoàng Đạo"
}

data class UpcomingEvent(
    val title: String,
    val dateBadge: String,
    val isLunar: Boolean,
    val daysLeft: Int
)

object LunarCalendarHelper {
    private const val VN_TZ = 7

    private val thienCan = arrayOf(
        "Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"
    )
    private val diaChi = arrayOf(
        "Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"
    )
    private val hourRanges = arrayOf(
        "23-01h", "01-03h", "03-05h", "05-07h", "07-09h", "09-11h",
        "11-13h", "13-15h", "15-17h", "17-19h", "19-21h", "21-23h"
    )
    private val weekdaysVi = arrayOf(
        "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"
    )
    private val weekdaysShortVi = arrayOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")
    private val stars12 = arrayOf(
        "Thanh Long", "Minh Đường", "Thiên Hình", "Chu Tước",
        "Kim Quỹ", "Thiên Đức", "Bạch Hổ", "Ngọc Đường",
        "Thiên Lao", "Huyền Vũ", "Tư Mệnh", "Câu Trần"
    )
    private val stars12Good = booleanArrayOf(
        true, true, false, false, true, true, false, true, false, false, true, false
    )
    private val truc12 = arrayOf(
        "Kiến", "Trừ", "Mãn", "Bình", "Định", "Chấp",
        "Phá", "Nguy", "Thành", "Thu", "Khai", "Bế"
    )
    private val hyThanMap = arrayOf(
        "Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam",
        "Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam"
    )
    private val taiThanMap = arrayOf(
        "Đông Nam", "Đông Nam", "Chính Đông", "Chính Đông", "Chính Bắc",
        "Chính Nam", "Tây Nam", "Tây Nam", "Chính Tây", "Tây Bắc"
    )

    private val solarHolidays = mapOf(
        "1/1" to "Tết Dương lịch",
        "14/2" to "Lễ Tình nhân (14/2)",
        "27/2" to "Ngày Thầy thuốc Việt Nam",
        "8/3" to "Quốc tế Phụ nữ",
        "26/3" to "Ngày thành lập Đoàn TNCS HCM",
        "30/4" to "Ngày Giải phóng miền Nam",
        "1/5" to "Quốc tế Lao động",
        "19/5" to "Ngày sinh Chủ tịch Hồ Chí Minh",
        "1/6" to "Quốc tế Thiếu nhi",
        "28/6" to "Ngày Gia đình Việt Nam",
        "27/7" to "Ngày Thương binh - Liệt sĩ",
        "2/9" to "Quốc khánh Việt Nam",
        "20/10" to "Ngày Phụ nữ Việt Nam",
        "20/11" to "Ngày Nhà giáo Việt Nam",
        "22/12" to "Ngày thành lập QĐND Việt Nam",
        "25/12" to "Lễ Giáng sinh"
    )

    private val lunarHolidays = mapOf(
        "1/1" to "Mùng 1 Tết Nguyên Đán",
        "2/1" to "Mùng 2 Tết Nguyên Đán",
        "3/1" to "Mùng 3 Tết Nguyên Đán",
        "15/1" to "Rằm tháng Giêng (Tết Nguyên Tiêu)",
        "3/3" to "Tết Hàn Thực",
        "10/3" to "Giỗ Tổ Hùng Vương",
        "15/4" to "Lễ Phật Đản",
        "5/5" to "Tết Đoan Ngọ",
        "15/7" to "Lễ Vu Lan (Rằm tháng 7)",
        "15/8" to "Tết Trung Thu",
        "23/12" to "Ông Công Ông Táo chầu trời"
    )

    fun weekdayName(cal: Calendar): String = weekdaysVi[cal.get(Calendar.DAY_OF_WEEK) - 1]
    fun weekdayShort(cal: Calendar): String = weekdaysShortVi[cal.get(Calendar.DAY_OF_WEEK) - 1]

    fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + ((153 * m + 2) / 5) + 365 * y + (y / 4) - (y / 100) + (y / 400) - 32045
        if (jd < 2299161) {
            jd = dd + ((153 * m + 2) / 5) + 365 * y + (y / 4) - 32083
        }
        return jd
    }

    private fun getNewMoonDay(k: Int, timeZone: Int): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 -= 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 += 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 -= 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 -= 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 += 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltat = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        val jdNew = jd1 + c1 - deltat
        return floor(jdNew + 0.5 + timeZone / 24.0).toInt()
    }

    private fun getSunLongitude(jdn: Int, timeZone: Int): Int {
        val t = (jdn - 2451545.5 - timeZone / 24.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * floor(l / (PI * 2))
        return floor(l / PI * 6).toInt()
    }

    private fun getLunarMonth11(yy: Int, timeZone: Int): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Int): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var last: Int
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun solarToLunar(cal: Calendar): NativeLunarDate {
        return solarToLunar(
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
    }

    fun solarToLunar(dd: Int, mm: Int, yy: Int): NativeLunarDate {
        val dayNumber = jdFromDate(dd, mm, yy)
        val k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt()
        var monthStart = getNewMoonDay(k + 1, VN_TZ)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, VN_TZ)
        }
        var a11 = getLunarMonth11(yy, VN_TZ)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = getLunarMonth11(yy - 1, VN_TZ)
        } else {
            lunarYear = yy + 1
            b11 = getLunarMonth11(yy + 1, VN_TZ)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = (monthStart - a11) / 29
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, VN_TZ)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    lunarLeap = true
                }
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1
        return NativeLunarDate(lunarDay, lunarMonth, lunarYear, lunarLeap, dayNumber)
    }

    fun getYearCanChi(lunarYear: Int): String =
        "${thienCan[(lunarYear + 6) % 10]} ${diaChi[(lunarYear + 8) % 12]}"

    fun getMonthCanChi(lunarMonth: Int, lunarYear: Int): String {
        val canIndex = (lunarYear * 12 + lunarMonth + 3) % 10
        val chiIndex = (lunarMonth + 1) % 12
        return "${thienCan[canIndex]} ${diaChi[chiIndex]}"
    }

    fun getDayCanChi(julianDay: Int): String =
        "${thienCan[(julianDay + 9) % 10]} ${diaChi[(julianDay + 1) % 12]}"

    fun getTyHourCanChi(julianDay: Int): String {
        val dayCanIndex = (julianDay + 9) % 10
        val tyCanIndex = (dayCanIndex % 5) * 2
        return "${thienCan[tyCanIndex]} Tý"
    }

    fun getAuspiciousHours(julianDay: Int): List<String> {
        val dayChiIndex = (julianDay + 1) % 12
        val groups = arrayOf(
            intArrayOf(0, 1, 3, 6, 8, 9),
            intArrayOf(2, 3, 5, 8, 10, 11),
            intArrayOf(0, 1, 4, 5, 7, 10),
            intArrayOf(0, 2, 3, 6, 7, 9),
            intArrayOf(2, 4, 5, 8, 9, 11),
            intArrayOf(1, 4, 6, 7, 10, 11)
        )
        return groups[dayChiIndex % 6].map { i -> "${diaChi[i]} (${hourRanges[i]})" }
    }

    fun getDayQuality(lunarMonth: Int, julianDay: Int): String =
        getDayQualityPair(lunarMonth, julianDay).first

    fun getDayQualityPair(lunarMonth: Int, julianDay: Int): Pair<String, String> {
        val dayChiIndex = (julianDay + 1) % 12
        val startChi = ((lunarMonth - 1) % 6) * 2
        val starIdx = (dayChiIndex - startChi + 12) % 12
        val quality = if (stars12Good[starIdx]) "Ngày Hoàng Đạo" else "Ngày Hắc Đạo"
        return quality to stars12[starIdx]
    }

    fun getTruc(lunarMonth: Int, julianDay: Int): String {
        val dayChiIndex = (julianDay + 1) % 12
        val monthChiIndex = (lunarMonth + 1) % 12
        val idx = (dayChiIndex - monthChiIndex + 12) % 12
        return "Trực ${truc12[idx]}"
    }

    fun getTravelDirections(julianDay: Int): Pair<String, String> {
        val dayCanIndex = (julianDay + 9) % 10
        return hyThanMap[dayCanIndex] to taiThanMap[dayCanIndex]
    }

    fun getHolidayName(cal: Calendar, lunar: NativeLunarDate): String? {
        val parts = mutableListOf<String>()
        val dd = cal.get(Calendar.DAY_OF_MONTH)
        val mm = cal.get(Calendar.MONTH) + 1
        solarHolidays["$dd/$mm"]?.let { parts.add(it) }
        if (!lunar.isLeap) {
            val lName = lunarHolidays["${lunar.day}/${lunar.month}"]
            if (lName != null) {
                parts.add(lName)
            } else {
                val tomorrow = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
                val tomLunar = solarToLunar(tomorrow)
                if (tomLunar.day == 1 && tomLunar.month == 1 && !tomLunar.isLeap) {
                    parts.add("Giao thừa (Tất niên)")
                }
            }
        }
        return if (parts.isEmpty()) null else parts.joinToString(" • ")
    }

    fun inspect(cal: Calendar): DayDetailInfo {
        val lunar = solarToLunar(cal)
        val (quality, star) = getDayQualityPair(lunar.month, lunar.julianDay)
        val (hy, tai) = getTravelDirections(lunar.julianDay)
        return DayDetailInfo(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            lunar = lunar,
            weekdayVi = weekdayName(cal),
            yearCanChi = getYearCanChi(lunar.year),
            monthCanChi = getMonthCanChi(lunar.month, lunar.year),
            dayCanChi = getDayCanChi(lunar.julianDay),
            tyHourCanChi = getTyHourCanChi(lunar.julianDay),
            auspiciousHours = getAuspiciousHours(lunar.julianDay),
            dayQuality = quality,
            starName12 = star,
            trucName = getTruc(lunar.month, lunar.julianDay),
            hyThanDirection = hy,
            taiThanDirection = tai,
            holidayName = getHolidayName(cal, lunar)
        )
    }

    fun getGreetingAndQuote(cal: Calendar): Pair<String, String> {
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            h < 11 -> "Chào buổi sáng"
            h < 14 -> "Buổi trưa vui vẻ"
            h < 18 -> "Chào buổi chiều"
            else -> "Chúc buổi tối an lành"
        }
        val quotes = arrayOf(
            "Gốc của học vấn thì đắng, nhưng quả thì ngọt.",
            "Có công mài sắt, có ngày nên kim.",
            "Một ngày bình an là một ngày hạnh phúc.",
            "Đi một ngày đàng, học một sàng khôn.",
            "Tâm an vạn sự an, lòng tĩnh vạn điều thông.",
            "Hành trình vạn dặm bắt đầu từ một bước chân.",
            "Biết đủ là giàu, biết dừng là khôn."
        )
        val idx = cal.get(Calendar.DAY_OF_YEAR) % quotes.size
        return greeting to quotes[idx]
    }

    fun getUpcomingEvents(baseCal: Calendar, notesJson: String, maxCount: Int = 4): List<UpcomingEvent> {
        val out = mutableListOf<UpcomingEvent>()
        val seenKeys = HashSet<String>()

        // 1. User notes first
        try {
            val arr = org.json.JSONArray(notesJson)
            val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val baseDay = (baseCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val title = obj.optString("title", "").trim()
                val dateKey = obj.optString("dateKey", "")
                if (title.isEmpty() || dateKey.isEmpty()) continue
                val d = sdf.parse(dateKey) ?: continue
                val target = Calendar.getInstance().apply {
                    time = d
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val diff = ((target.timeInMillis - baseDay.timeInMillis) / 86_400_000L).toInt()
                if (diff >= 0) {
                    val badge = "${target.get(Calendar.DAY_OF_MONTH)}/${target.get(Calendar.MONTH) + 1}"
                    out.add(UpcomingEvent(title, badge, false, diff))
                    seenKeys.add("note:$title:$badge")
                }
            }
        } catch (_: Exception) {
        }

        // 2. Scan upcoming solar & major lunar holidays in next 180 days
        val check = (baseCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val majorLunar = mapOf(
            "1/1" to "Tết Nguyên Đán",
            "15/1" to "Rằm tháng Giêng",
            "10/3" to "Giỗ Tổ Hùng Vương",
            "15/4" to "Lễ Phật Đản",
            "5/5" to "Tết Đoan Ngọ",
            "15/7" to "Lễ Vu Lan",
            "15/8" to "Tết Trung Thu",
            "23/12" to "Ông Công Ông Táo"
        )
        for (offset in 0..180) {
            if (out.size >= maxCount + 6) break
            val dd = check.get(Calendar.DAY_OF_MONTH)
            val mm = check.get(Calendar.MONTH) + 1
            val sName = solarHolidays["$dd/$mm"]
            if (sName != null) {
                val badge = "$dd/$mm"
                if (seenKeys.add("s:$badge")) {
                    out.add(UpcomingEvent(sName, badge, false, offset))
                }
            }
            val lunar = solarToLunar(dd, mm, check.get(Calendar.YEAR))
            if (!lunar.isLeap) {
                val lName = majorLunar["${lunar.day}/${lunar.month}"]
                if (lName != null) {
                    val badge = "${lunar.day}/${lunar.month}"
                    if (seenKeys.add("l:$badge")) {
                        out.add(UpcomingEvent(lName, badge, true, offset))
                    }
                }
            }
            check.add(Calendar.DAY_OF_MONTH, 1)
        }

        return out.sortedBy { it.daysLeft }.take(maxCount)
    }
}
