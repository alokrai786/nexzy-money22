package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.data.local.AppDatabase
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType
import com.example.utils.ReminderDateCalculator
import com.example.worker.ReminderDailyWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderWorkManagerTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = AppDatabase.getInstance(context)
    }

    @Test
    fun testReminderDailyWorkerExecution() = runBlocking {
        val reminderDao = database.reminderDao()
        reminderDao.deleteAll()

        val today = LocalDate.now(ReminderDateCalculator.ZONE_IST)
        val testReminder = ReminderEntity(
            id = "worker_test_rem_1",
            type = ReminderType.EMI,
            title = "Axis Car Loan EMI",
            amount = "16500",
            frequency = ReminderFrequency.MONTHLY,
            dueDay = today.dayOfMonth,
            nextDueDate = ReminderDateCalculator.toEpochMillisIst(today),
            leadDays = listOf(3, 1, 0),
            status = ReminderStatus.PENDING
        )
        reminderDao.insert(testReminder)

        // Instantiate worker via TestListenableWorkerBuilder
        val worker = TestListenableWorkerBuilder<ReminderDailyWorker>(context).build()
        val result = worker.doWork()

        assertNotNull(result)
        assertEquals(ListenableWorker.Result.success(), result)

        val retrieved = reminderDao.getReminderById("worker_test_rem_1")
        assertNotNull(retrieved)
        assertEquals("Axis Car Loan EMI", retrieved?.title)
    }
}
