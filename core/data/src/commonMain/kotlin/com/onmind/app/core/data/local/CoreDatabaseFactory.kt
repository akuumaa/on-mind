package com.onmind.app.core.data.local

import androidx.room3.RoomDatabase

/**
 * Builds the [CoreDatabase] from a platform-specific [RoomDatabase.Builder].
 *
 * Platform source sets provide the builder (location + SQLite driver); this shared function
 * applies common configuration. The resulting instance is created once in the composition
 * root (`AppContainer`) and passed to repositories, instead of being held in a global singleton.
 */
fun buildCoreDatabase(builder: RoomDatabase.Builder<CoreDatabase>): CoreDatabase =
    builder.build()
