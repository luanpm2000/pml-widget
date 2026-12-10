package vn.pml.widget.pml_widget

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

class CalendarTabView(context: Context) : ScrollView(context) {

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val h = UiHelper.dp(context, 16f)
        setPadding(h, UiHelper.dp(context, 8f), h, UiHelper.dp(context, 24f))
    }

    private var viewMonthCal: Calendar = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    private var selectedCal: Calendar = Calendar.getInstance()

    init {
        isVerticalScrollBarEnabled = false
        addView(content)
        refreshUi()
    }

    private fun dateKey(cal: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    private fun loadNotes(): JSONArray {
        val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
        val raw = prefs.getString("saved_notes_json", "[]") ?: "[]"
        return try {
            JSONArray(raw)
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun saveNotes(arr: JSONArray) {
        ReminderReceiver.syncRemindersFromJson(context, arr.toString())
        PmlAppWidgetProvider.updateAllWidgets(context)
    }

    fun refreshUi() {
        content.removeAllViews()
        val pal = UiHelper.palette(context)
        val notes = loadNotes()
        val noteDates = HashSet<String>()
        for (i in 0 until notes.length()) {
            noteDates.add(notes.getJSONObject(i).optString("dateKey", ""))
        }

        // Month Header
        val navRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiHelper.dp(context, 2f), 0, UiHelper.dp(context, 8f))
        }
        val btnPrev = navBtn("‹", pal) {
            viewMonthCal.add(Calendar.MONTH, -1)
            refreshUi()
        }
        val tvMonth = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            gravity = Gravity.CENTER
            text = "Tháng ${viewMonthCal.get(Calendar.MONTH) + 1}/${viewMonthCal.get(Calendar.YEAR)}"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f)
            setTypeface(typeface, Typeface.BOLD)
        }
        val btnNext = navBtn("›", pal) {
            viewMonthCal.add(Calendar.MONTH, 1)
            refreshUi()
        }
        val btnToday = TextView(context).apply {
            text = "Hôm nay"
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 6f), UiHelper.dp(context, 10f), UiHelper.dp(context, 6f))
            background = UiHelper.roundedBox(pal.selectedBg, UiHelper.dp(context, 10f))
            setOnClickListener {
                selectedCal = Calendar.getInstance()
                viewMonthCal = (selectedCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                refreshUi()
            }
        }
        navRow.addView(btnPrev)
        navRow.addView(tvMonth)
        navRow.addView(btnNext)
        navRow.addView(btnToday)
        content.addView(navRow)

        // Calendar Grid Card
        val gridCard = UiHelper.cardContainer(context, pal, 10f)
        val weekdayHdr = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, UiHelper.dp(context, 6f))
        }
        for ((idx, label) in listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").withIndex()) {
            weekdayHdr.addView(TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                gravity = Gravity.CENTER
                text = label
                setTextColor(if (idx == 6) Color.parseColor("#EF4444") else pal.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTypeface(typeface, Typeface.BOLD)
            })
        }
        gridCard.addView(weekdayHdr)

        val today = Calendar.getInstance()
        val firstDow = viewMonthCal.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = if (firstDow == Calendar.SUNDAY) 6 else (firstDow - Calendar.MONDAY)
        val daysInMonth = viewMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7

        var rowLayout: LinearLayout? = null
        for (cell in 0 until totalCells) {
            if (cell % 7 == 0) {
                rowLayout = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = UiHelper.dp(context, 4f) }
                }
                gridCard.addView(rowLayout)
            }
            val dayNum = cell - leadingEmpty + 1
            if (dayNum < 1 || dayNum > daysInMonth) {
                rowLayout!!.addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, UiHelper.dp(context, 46f), 1f)
                })
                continue
            }

            val cellCal = (viewMonthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
            val lunar = LunarCalendarHelper.solarToLunar(cellCal)
            val isToday = cellCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                cellCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
            val isSelected = cellCal.get(Calendar.YEAR) == selectedCal.get(Calendar.YEAR) &&
                cellCal.get(Calendar.DAY_OF_YEAR) == selectedCal.get(Calendar.DAY_OF_YEAR)
            val hasNote = noteDates.contains(dateKey(cellCal))
            val isHoliday = LunarCalendarHelper.getHolidayName(cellCal, lunar) != null || lunar.day == 1 || lunar.day == 15

            val cellBox = LinearLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, UiHelper.dp(context, 46f), 1f).apply {
                    marginStart = UiHelper.dp(context, 1.5f)
                    marginEnd = UiHelper.dp(context, 1.5f)
                }
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = when {
                    isToday -> UiHelper.roundedBox(Color.parseColor("#2563EB"), UiHelper.dp(context, 11f))
                    isSelected -> UiHelper.roundedBox(pal.selectedBg, UiHelper.dp(context, 11f), pal.selectedBorder, UiHelper.dp(context, 1.5f))
                    else -> null
                }
                setOnClickListener {
                    selectedCal = cellCal
                    refreshUi()
                }
            }
            cellBox.addView(TextView(context).apply {
                gravity = Gravity.CENTER
                text = "$dayNum"
                setTextColor(
                    when {
                        isToday -> Color.WHITE
                        cell % 7 == 6 -> Color.parseColor("#EF4444")
                        else -> pal.textPrimary
                    }
                )
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTypeface(typeface, if (isToday || isSelected) Typeface.BOLD else Typeface.NORMAL)
                includeFontPadding = false
            })
            val lunarStr = if (lunar.day == 1) "${lunar.day}/${lunar.month}" else "${lunar.day}"
            cellBox.addView(TextView(context).apply {
                gravity = Gravity.CENTER
                text = if (hasNote) "$lunarStr•" else lunarStr
                setTextColor(
                    when {
                        isToday -> Color.parseColor("#DBEAFE")
                        hasNote || isHoliday -> pal.accent
                        else -> pal.textSecondary
                    }
                )
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                includeFontPadding = false
            })
            rowLayout!!.addView(cellBox)
        }
        content.addView(gridCard)

        // Selected Day Detail Card
        val info = LunarCalendarHelper.inspect(selectedCal)
        content.addView(UiHelper.sectionTitle(context, "Chi tiết ngày ${info.day}/${info.month}/${info.year}", pal))

        val detailCard = UiHelper.cardContainer(context, pal, 14f)
        detailCard.addView(TextView(context).apply {
            text = "${info.weekdayVi}, ${info.day} tháng ${info.month} năm ${info.year}"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(typeface, Typeface.BOLD)
        })
        detailCard.addView(TextView(context).apply {
            val leapTxt = if (info.lunar.isLeap) " (nhuận)" else ""
            text = "Âm lịch: ${info.lunar.day}/${info.lunar.month}/${info.lunar.year}$leapTxt · Năm ${info.yearCanChi}"
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, UiHelper.dp(context, 4f), 0, UiHelper.dp(context, 6f))
        })

        if (!info.holidayName.isNullOrEmpty()) {
            detailCard.addView(TextView(context).apply {
                text = "★ ${info.holidayName}"
                setTextColor(Color.parseColor("#D97706"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 6f), UiHelper.dp(context, 10f), UiHelper.dp(context, 6f))
                background = UiHelper.roundedBox(Color.parseColor("#22F59E0B"), UiHelper.dp(context, 10f))
            })
        }

        val sepPad = UiHelper.dp(context, 6f)
        detailCard.addView(infoLine("Can Chi:", "Ngày ${info.dayCanChi} · Tháng ${info.monthCanChi} · Giờ ${info.tyHourCanChi}", pal, sepPad))
        detailCard.addView(infoLine("Đánh giá:", "${info.dayQuality} (${info.starName12}) · ${info.trucName}", pal, sepPad))
        detailCard.addView(infoLine("Xuất hành:", "Hỷ Thần: ${info.hyThanDirection} · Tài Thần: ${info.taiThanDirection}", pal, sepPad))
        detailCard.addView(infoLine("Giờ Hoàng Đạo:", info.auspiciousHours.joinToString(", "), pal, sepPad))
        content.addView(detailCard)

        // Notes & Reminders Section
        val noteHdr = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiHelper.dp(context, 14f), 0, UiHelper.dp(context, 8f))
        }
        noteHdr.addView(TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = "Ghi chú & Nhắc lịch"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(typeface, Typeface.BOLD)
        })
        noteHdr.addView(TextView(context).apply {
            text = "+ Thêm ghi chú"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 12f), UiHelper.dp(context, 7f), UiHelper.dp(context, 12f), UiHelper.dp(context, 7f))
            background = UiHelper.gradientBox(
                intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#6366F1")),
                UiHelper.dp(context, 12f)
            )
            setOnClickListener { openAddNoteDialog(dateKey(selectedCal)) }
        })
        content.addView(noteHdr)

        val targetKey = dateKey(selectedCal)
        val dayNotes = mutableListOf<Pair<Int, JSONObject>>()
        for (i in 0 until notes.length()) {
            val obj = notes.getJSONObject(i)
            if (obj.optString("dateKey") == targetKey) {
                dayNotes.add(i to obj)
            }
        }

        if (dayNotes.isEmpty()) {
            val emptyCard = UiHelper.cardContainer(context, pal, 14f)
            emptyCard.addView(TextView(context).apply {
                text = "Chưa có ghi chú cho ngày ${info.day}/${info.month}/${info.year}."
                setTextColor(pal.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            })
            content.addView(emptyCard)
        } else {
            val notesCard = UiHelper.cardContainer(context, pal, 8f)
            for ((idx, pair) in dayNotes.withIndex()) {
                if (idx > 0) notesCard.addView(UiHelper.hairlineDivider(context, pal))
                val (arrIdx, obj) = pair
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(UiHelper.dp(context, 8f), UiHelper.dp(context, 8f), UiHelper.dp(context, 8f), UiHelper.dp(context, 8f))
                }
                val col = LinearLayout(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    orientation = LinearLayout.VERTICAL
                }
                col.addView(TextView(context).apply {
                    val rem = if (obj.optBoolean("reminderEnabled", false)) {
                        String.format(Locale.US, " · ⏰ %02d:%02d", obj.optInt("reminderHour", 7), obj.optInt("reminderMinute", 30))
                    } else ""
                    text = obj.optString("title", "") + rem
                    setTextColor(pal.textPrimary)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTypeface(typeface, Typeface.BOLD)
                })
                val det = obj.optString("detail", "")
                if (det.isNotEmpty()) {
                    col.addView(TextView(context).apply {
                        text = det
                        setTextColor(pal.textSecondary)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    })
                }
                val delBtn = TextView(context).apply {
                    text = "Xoá"
                    setTextColor(Color.parseColor("#EF4444"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    setTypeface(typeface, Typeface.BOLD)
                    setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 6f), UiHelper.dp(context, 6f), UiHelper.dp(context, 6f))
                    setOnClickListener {
                        val updated = JSONArray()
                        for (k in 0 until notes.length()) {
                            if (k != arrIdx) updated.put(notes.getJSONObject(k))
                        }
                        saveNotes(updated)
                        refreshUi()
                    }
                }
                row.addView(col)
                row.addView(delBtn)
                notesCard.addView(row)
            }
            content.addView(notesCard)
        }

        // Upcoming Events Countdown Card
        val upcoming = LunarCalendarHelper.getUpcomingEvents(Calendar.getInstance(), notes.toString(), maxCount = 4)
        if (upcoming.isNotEmpty()) {
            content.addView(UiHelper.sectionTitle(context, "Đếm ngược sự kiện sắp tới", pal))
            val cdCard = UiHelper.cardContainer(context, pal, 8f)
            for ((i, ev) in upcoming.withIndex()) {
                if (i > 0) cdCard.addView(UiHelper.hairlineDivider(context, pal))
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(UiHelper.dp(context, 8f), UiHelper.dp(context, 9f), UiHelper.dp(context, 8f), UiHelper.dp(context, 9f))
                }
                val tagBadge = TextView(context).apply {
                    text = if (ev.isLunar) "ÂL" else "DL"
                    setTextColor(if (ev.isLunar) Color.parseColor("#B45309") else pal.accent)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    setTypeface(typeface, Typeface.BOLD)
                    setPadding(UiHelper.dp(context, 7f), UiHelper.dp(context, 3f), UiHelper.dp(context, 7f), UiHelper.dp(context, 3f))
                    background = UiHelper.roundedBox(
                        if (ev.isLunar) Color.parseColor("#26F59E0B") else pal.selectedBg,
                        UiHelper.dp(context, 7f)
                    )
                }
                val infoCol = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = UiHelper.dp(context, 10f)
                        marginEnd = UiHelper.dp(context, 8f)
                    }
                }
                infoCol.addView(TextView(context).apply {
                    text = ev.title
                    setTextColor(pal.textPrimary)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTypeface(typeface, Typeface.BOLD)
                })
                infoCol.addView(TextView(context).apply {
                    text = "${if (ev.isLunar) "Âm lịch" else "Dương lịch"} ${ev.dateBadge}"
                    setTextColor(pal.textSecondary)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                })
                val rightDays = TextView(context).apply {
                    text = if (ev.daysLeft == 0) "Hôm nay" else "${ev.daysLeft} ngày"
                    setTextColor(if (ev.daysLeft <= 7) Color.parseColor("#EF4444") else pal.accent)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    setTypeface(typeface, Typeface.BOLD)
                }
                row.addView(tagBadge)
                row.addView(infoCol)
                row.addView(rightDays)
                cdCard.addView(row)
            }
            content.addView(cdCard)
        }
    }

    private fun openAddNoteDialog(dKey: String) {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val p = UiHelper.dp(context, 18f)
            setPadding(p, UiHelper.dp(context, 10f), p, UiHelper.dp(context, 6f))
        }
        val titleEt = EditText(context).apply { hint = "Tiêu đề ghi chú (vd: Giỗ ông, Họp...)" }
        val detailEt = EditText(context).apply { hint = "Nội dung chi tiết (tuỳ chọn)" }
        var remHour = 7
        var remMin = 30
        val cbRem = CheckBox(context).apply {
            text = "Nhắc thông báo lúc 07:30"
            isChecked = true
        }
        val btnTime = TextView(context).apply {
            text = "Đổi giờ nhắc (07:30)"
            setTextColor(UiHelper.palette(context).accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 4f), UiHelper.dp(context, 8f), UiHelper.dp(context, 4f), UiHelper.dp(context, 8f))
            setOnClickListener {
                TimePickerDialog(context, { _, h, m ->
                    remHour = h
                    remMin = m
                    val tStr = String.format(Locale.US, "%02d:%02d", h, m)
                    cbRem.text = "Nhắc thông báo lúc $tStr"
                    text = "Đổi giờ nhắc ($tStr)"
                }, remHour, remMin, true).show()
            }
        }
        box.addView(titleEt)
        box.addView(detailEt)
        box.addView(cbRem)
        box.addView(btnTime)

        AlertDialog.Builder(context)
            .setTitle("Thêm ghi chú ($dKey)")
            .setView(box)
            .setNegativeButton("Huỷ", null)
            .setPositiveButton("Lưu") { _, _ ->
                val title = titleEt.text.toString().trim()
                if (title.isEmpty()) return@setPositiveButton
                val arr = loadNotes()
                arr.put(
                    JSONObject().apply {
                        put("id", "${dKey}_${System.currentTimeMillis()}")
                        put("dateKey", dKey)
                        put("title", title)
                        put("detail", detailEt.text.toString().trim())
                        put("reminderEnabled", cbRem.isChecked)
                        put("reminderHour", remHour)
                        put("reminderMinute", remMin)
                    }
                )
                saveNotes(arr)
                refreshUi()
            }
            .show()
    }

    private fun navBtn(label: String, pal: AppPalette, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 14f), UiHelper.dp(context, 4f), UiHelper.dp(context, 14f), UiHelper.dp(context, 4f))
            setOnClickListener { onClick() }
        }
    }

    private fun infoLine(label: String, valStr: String, pal: AppPalette, topPad: Int): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, topPad, 0, 0)
            addView(TextView(context).apply {
                text = label
                setTextColor(pal.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(context).apply {
                text = valStr
                setTextColor(pal.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            })
        }
    }
}
