/*
 * Copyright (C) 2022-2025 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.dot166.jlib.utils

import android.icu.text.SimpleDateFormat
import dev.patrickgold.jetpref.datastore.model.LocalTime
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// This is originally from florisboard, its license should be preserved
object TimeUtils {
    private val ISO_INSTANT = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.ENGLISH)

    fun currentUtcTimestamp(): CharSequence {
        return DateTimeFormatter.ISO_INSTANT.format(Instant.now())
    }

    val LocalTime.javaLocalTime: java.time.LocalTime
        get() = java.time.LocalTime.of(hour, minute)

    /**
     * According to RFC2445, durations are like this:
     * WEEKS
     * | DAYS [ HOURS [ MINUTES [ SECONDS ] ] ]
     * | HOURS [ MINUTES [ SECONDS ] ]
     * it doesn't specifically, say, but this sort of implies that you can't have
     * 70 seconds.
     */
    class RFC2245Duration {
        private var sign // 1 or -1
                = 1
        private var weeks = 0
        private var days = 0
        private var hours = 0
        private var minutes = 0
        private var seconds = 0

        /**
         * Parse according to RFC2445 ss4.3.6.  (It's actually a little loose with
         * its parsing, for better or for worse)
         */
        @Throws(RuntimeException::class)
        fun parse(str: String) {
            sign = 1
            weeks = 0
            days = 0
            hours = 0
            minutes = 0
            seconds = 0
            val len = str.length
            var index = 0
            var c: Char
            if (len < 1) {
                return
            }
            c = str[0]
            if (c == '-') {
                sign = -1
                index++
            } else if (c == '+') {
                index++
            }
            if (len < index) {
                return
            }
            c = str[index]
            if (c != 'P') {
                throw RuntimeException(
                    "Duration.parse(str='" + str + "') expected 'P' at index="
                            + index
                )
            }
            index++
            c = str[index]
            if (c == 'T') {
                index++
            }
            var n = 0
            while (index < len) {
                c = str[index]
                if (c >= '0' && c <= '9') {
                    n *= 10
                    n += (c.code - '0'.code)
                } else if (c == 'W') {
                    weeks = n
                    n = 0
                } else if (c == 'H') {
                    hours = n
                    n = 0
                } else if (c == 'M') {
                    minutes = n
                    n = 0
                } else if (c == 'S') {
                    seconds = n
                    n = 0
                } else if (c == 'D') {
                    days = n
                    n = 0
                } else if (c == 'T') {
                } else {
                    throw RuntimeException(
                        "Duration.parse(str='" + str + "') unexpected char '"
                                + c + "' at index=" + index
                    )
                }
                index++
            }
        }

        val millis: Long
            get() {
                val factor = (1000 * sign).toLong()
                return factor * (7 * 24 * 60 * 60 * weeks + 24 * 60 * 60 * days + 60 * 60 * hours + 60 * minutes
                        + seconds)
            }
    }

    fun isAllDay(startTime: Instant, endTime: Instant): Boolean {
        val utcStartTime = startTime.atZone(ZoneOffset.UTC)
        val utcEndTime = endTime.atZone(ZoneOffset.UTC)
        val isMidnight =
            utcStartTime.hour == 0 && utcStartTime.minute == 0 && utcStartTime.second == 0 &&
                    utcEndTime.hour == 0 && utcEndTime.minute == 0 && utcEndTime.second == 0
        val isFullDay = Duration.between(startTime, endTime).toHours() % 24 == 0L
        return isMidnight && isFullDay && !startTime.isAfter(endTime) && startTime != endTime
    }
}