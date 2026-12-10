package vn.pml.widget.pml_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LunarCalendarHelperTest {

    @Test
    fun tetNguyenDanConversionsMatchUtc7() {
        val tet2024 = LunarCalendarHelper.solarToLunar(10, 2, 2024)
        assertEquals(1, tet2024.day)
        assertEquals(1, tet2024.month)
        assertEquals(2024, tet2024.year)
        assertEquals("Giáp Thìn", LunarCalendarHelper.getYearCanChi(tet2024.year))

        val tet2025 = LunarCalendarHelper.solarToLunar(29, 1, 2025)
        assertEquals(1, tet2025.day)
        assertEquals(1, tet2025.month)
        assertEquals(2025, tet2025.year)
        assertEquals("Ất Tỵ", LunarCalendarHelper.getYearCanChi(tet2025.year))

        val tet2026 = LunarCalendarHelper.solarToLunar(17, 2, 2026)
        assertEquals(1, tet2026.day)
        assertEquals(1, tet2026.month)
        assertEquals(2026, tet2026.year)
        assertEquals("Bính Ngọ", LunarCalendarHelper.getYearCanChi(tet2026.year))
    }

    @Test
    fun calendarInspectProvidesValidDetailFields() {
        val cal = Calendar.getInstance().apply { set(2026, Calendar.FEBRUARY, 17) }
        val info = LunarCalendarHelper.inspect(cal)
        assertTrue(info.auspiciousHours.size == 6)
        assertEquals("Mùng 1 Tết Nguyên Đán", info.holidayName)
    }
}
