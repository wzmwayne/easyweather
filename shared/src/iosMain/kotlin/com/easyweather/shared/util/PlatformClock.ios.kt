package com.easyweather.shared.util

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

actual object PlatformClock {
    actual fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

    actual fun today(): String {
        val formatter = NSDateFormatter()
        formatter.dateFormat = "yyyyMMdd"
        formatter.timeZone = NSTimeZone.localTimeZone
        return formatter.stringFromDate(NSDate())
    }

    actual fun localHm(millis: Long): String {
        val formatter = NSDateFormatter()
        formatter.dateFormat = "HH:mm"
        formatter.timeZone = NSTimeZone.localTimeZone
        val referenceSeconds = millis / 1000.0 - 978307200.0
        return formatter.stringFromDate(NSDate(timeIntervalSinceReferenceDate = referenceSeconds))
    }
}
