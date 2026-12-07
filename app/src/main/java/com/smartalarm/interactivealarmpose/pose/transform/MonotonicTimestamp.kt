package com.smartalarm.interactivealarmpose.pose.transform

class MonotonicTimestamp {
    private var last = Long.MIN_VALUE
    @Synchronized fun next(candidate: Long): Long {
        last = if (candidate > last) candidate else last + 1
        return last
    }
}
