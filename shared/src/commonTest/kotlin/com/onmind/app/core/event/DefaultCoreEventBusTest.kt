package com.onmind.app.core.event

import com.onmind.app.core.api.event.CoreEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultCoreEventBusTest {

    @Test
    fun publishingWithZeroSubscribersDoesNotSuspendOrFail() = runTest {
        val bus = DefaultCoreEventBus(extraBufferCapacity = 4)
        repeat(10) { idx ->
            bus.publish(CoreEvent.NoteCreated(noteId = idx.toLong()))
        }
    }

    @Test
    fun activeSubscribersReceivePublishedEventsInOrder() = runTest {
        val bus = DefaultCoreEventBus()
        val received = mutableListOf<CoreEvent>()

        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            bus.events.collect { received.add(it) }
        }

        val first = CoreEvent.TaskCompleted(taskId = 1L, completed = true)
        val second = CoreEvent.HabitLogged(habitId = 2L, completedToday = 2, totalToday = 3)
        bus.publish(first)
        bus.publish(second)

        assertEquals(listOf<CoreEvent>(first, second), received)
        job.cancel()
    }

    @Test
    fun lateSubscribersDoNotReceiveHistoricalEvents() = runTest {
        val bus = DefaultCoreEventBus()
        bus.publish(CoreEvent.TaskCompleted(taskId = 99L, completed = true))

        val received = mutableListOf<CoreEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            bus.events.collect { received.add(it) }
        }

        val afterSubscribe = CoreEvent.EventCreated(eventId = 5L)
        bus.publish(afterSubscribe)

        assertEquals(listOf<CoreEvent>(afterSubscribe), received)
        job.cancel()
    }
}
