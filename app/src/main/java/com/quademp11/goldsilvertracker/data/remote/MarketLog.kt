package com.quademp11.goldsilvertracker.data.remote

import android.util.Log

/** Logs market operations and still works in plain JVM tests. */
object MarketLog {
    private const val TAG = "GoldSilverMarket"

    fun d(message: String) {
        try {
            Log.d(TAG, message)
        } catch (t: Throwable) {
            println("$TAG: $message")
        }
    }

    fun w(message: String, error: Throwable? = null) {
        try {
            if (error != null) Log.w(TAG, message, error) else Log.w(TAG, message)
        } catch (t: Throwable) {
            println("$TAG: $message ${error?.message ?: ""}")
        }
    }

    fun e(message: String, error: Throwable? = null) {
        try {
            if (error != null) Log.e(TAG, message, error) else Log.e(TAG, message)
        } catch (t: Throwable) {
            println("$TAG: $message ${error?.message ?: ""}")
        }
    }
}
