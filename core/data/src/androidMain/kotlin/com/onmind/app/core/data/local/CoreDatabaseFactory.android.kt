package com.onmind.app.core.data.local

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

/**
 * Creates the Android [RoomDatabase.Builder] for the [CoreDatabase].
 *
 * Uses the application context and the app's internal database directory together with
 * the bundled SQLite driver, so behavior does not depend on the device's SQLite version.
 *
 * @param databaseName File name inside the app's database directory. Tests pass a unique
 * name to avoid touching application data.
 */
fun coreDatabaseBuilder(
    context: Context,
    databaseName: String = CoreDatabase.DATABASE_NAME
): RoomDatabase.Builder<CoreDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(databaseName)

    return Room.databaseBuilder<CoreDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    ).setDriver(BundledSQLiteDriver())
}
