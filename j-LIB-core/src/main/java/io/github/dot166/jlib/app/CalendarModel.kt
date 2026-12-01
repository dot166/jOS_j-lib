package io.github.dot166.jlib.app

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.text.format.DateUtils
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import io.github.dot166.jlib.utils.TimeUtils
import io.github.dot166.jlib.utils.TimeUtils.isAllDay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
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

    data class Event(val id: Long, val title: String, val start: Instant, val end: Instant, val location: String?, val allDay: Boolean)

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
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.DTSTART,
            CalendarContract.Instances.DTEND,
            CalendarContract.Instances.DURATION,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.LAST_DATE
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
                val startTime = Instant.ofEpochMilli(c.getLong(2))
                var endTime = c.getLongOrNull(3)?.let { end ->
                    Instant.ofEpochMilli(end)
                }
                //Duration is used for events which are recurring rather than one off, in RFC format
                val duration = c.getStringOrNull(4)?.let {
                    TimeUtils.RFC2245Duration().apply { parse(it) }.millis
                }
                if (duration != null && endTime == null) {
                    endTime = startTime.plusMillis(duration)
                }
                //If the duration is still not set, fall back to the unreliable LAST_DATE field
                val lastDate = c.getLongOrNull(7)
                if (lastDate != null && endTime == null) {
                    endTime = Instant.ofEpochMilli(lastDate)
                }
                if (endTime == null) continue
                //All day flag isn't always accurate, so we need to check the times too
                val isAllDay = c.getInt(6) == 1 || isAllDay(startTime, endTime)
                // All-day events are stored as midnight UTC, but should be midnight local
                val finalStartTime = if (isAllDay) {
                    startTime.atZone(ZoneOffset.UTC).toLocalDate()
                        .atStartOfDay(ZoneId.systemDefault()).toInstant()
                } else startTime
                val finalEndTime = if (isAllDay) {
                    endTime.atZone(ZoneOffset.UTC).toLocalDate()
                        .atStartOfDay(ZoneId.systemDefault()).toInstant()
                } else endTime
                list.add(Event(id, title, finalStartTime, finalEndTime, c.getStringOrNull(5), isAllDay))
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