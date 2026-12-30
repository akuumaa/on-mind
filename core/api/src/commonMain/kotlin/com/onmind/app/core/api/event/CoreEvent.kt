package com.onmind.app.core.api.event

/**
 * Domain events published through [CoreEventBus] so add-on modules (e.g. Kiri) can react
 * to core activity without directly depending on core module internals (NF05, NF10).
 */
sealed interface CoreEvent {
    /** Identifier of the module that emitted this event. */
    val sourceModuleId: String

    /** Event creation time in epoch milliseconds (0 if unspecified). */
    val timestampEpochMillis: Long

    /** Emitted when a task is marked complete or incomplete (US-05). */
    data class TaskCompleted(
        val taskId: Long,
        val completed: Boolean,
        override val sourceModuleId: String = "tasks",
        override val timestampEpochMillis: Long = 0L
    ) : CoreEvent

    /** Emitted when a daily habit completion state changes (US-07). */
    data class HabitLogged(
        val habitId: Long,
        val completedToday: Int,
        val totalToday: Int,
        override val sourceModuleId: String = "habits",
        override val timestampEpochMillis: Long = 0L
    ) : CoreEvent

    /** Emitted when a new note is created (US-06). */
    data class NoteCreated(
        val noteId: Long,
        override val sourceModuleId: String = "notes",
        override val timestampEpochMillis: Long = 0L
    ) : CoreEvent

    /** Emitted when a new calendar event is created (US-08). */
    data class EventCreated(
        val eventId: Long,
        override val sourceModuleId: String = "calendar",
        override val timestampEpochMillis: Long = 0L
    ) : CoreEvent
}
