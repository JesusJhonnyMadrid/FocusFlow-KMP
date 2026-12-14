package com.app.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val appDir = File(System.getProperty("user.home"), ".focusflow")
        if (!appDir.exists()) appDir.mkdirs()
        val dbFile = File(appDir, "focusflow.db")
        val isNew = !dbFile.exists()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        if (isNew) {
            FocusFlowDatabase.Schema.create(driver)
        } else {
            driver.execute(
                identifier = null,
                sql = "CREATE TABLE IF NOT EXISTS app_settings_table (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL);",
                parameters = 0,
            )
        }
        return driver
    }
}
