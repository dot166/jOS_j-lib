package io.github.dot166.jlib.app

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.text.format.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min

class CalendarModel(val ctx: Context, val config: Config = Config()) {

    var _events: MutableStateFlow<List<Event>> = MutableStateFlow(listOf())
    var events: StateFlow<List<Event>> = _events.asStateFlow()

    private val mHandler: Handler = Handler(Looper.getMainLooper())

    private val mCalendarPoll: Runnable = object : Runnable {
        override fun run() {
            _events.value = fetch()
            mHandler.postDelayed(this, 15 * 60 * 1000L)
        }
    }

    data class Event(val id: Long, val title: String, val start: Long, val end: Long, val allDay: Boolean)

    data class Config(val start: StartPoint = StartPoint.NOW, val end: EndPoint = EndPoint.NEXT_WEEK, val maxDays: Int = 5) {
        enum class StartPoint {
            NOW,
            START_OF_DAY
        }
        enum class EndPoint {
            NEXT_DAY,
            NEXT_WEEK,
        }
    }

    fun fetch(): List<Event> {
        val list = mutableListOf<Event>()
        val start = when (config.start) {
            Config.StartPoint.NOW -> System.currentTimeMillis()
            Config.StartPoint.START_OF_DAY -> LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        val end = start + when (config.end) {
            Config.EndPoint.NEXT_DAY -> DateUtils.DAY_IN_MILLIS
            Config.EndPoint.NEXT_WEEK -> DateUtils.WEEK_IN_MILLIS
        }
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .also { builder ->
                ContentUris.appendId(builder, start)
                ContentUris.appendId(builder, end)
            }
            .build()
        val projection = arrayOf<String?>(
            CalendarContract.Calendars._ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )
        val selection =
            CalendarContract.Instances.VISIBLE + " = 1 AND " +
                    CalendarContract.Instances.SELF_ATTENDEE_STATUS + " != " +
                    CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED + " AND " +
                    CalendarContract.Instances.STATUS + " != " +
                    CalendarContract.Events.STATUS_CANCELED
        val sortOrder = CalendarContract.Instances.BEGIN + " ASC"
        val c: Cursor? = ctx.contentResolver.query(
            uri,
            projection,
            selection,
            null,
            sortOrder
        )
        c?.use {
            for (i in 0 until min(c.count, 5)) {
                c.moveToPosition(i)
                val id = c.getLong(0)
                val title = c.getString(1)
                val start = c.getLong(2)
                val end = c.getLong(3)
                val allDay = c.getInt(4) != 0
                list.add(Event(id, title, start, end, allDay))
            }
        }
        return list
    }

    fun startPolling() {
        mHandler.post(mCalendarPoll)
    }

    fun stopPolling() {
        mHandler.removeCallbacks(mCalendarPoll)
    }
}