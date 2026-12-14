package com.app.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        val driver = AndroidSqliteDriver(FocusFlowDatabase.Schema, context, "focusflow.db")
        driver.execute(
            identifier = null,
            sql = "CREATE TABLE IF NOT EXISTS app_settings_table (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL);",
            parameters = 0,
        )
        return driver
    }
}
