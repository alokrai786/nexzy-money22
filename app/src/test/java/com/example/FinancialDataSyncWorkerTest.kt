package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.worker.FinancialDataSyncScheduler
import com.example.worker.FinancialDataSyncWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinancialDataSyncWorkerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
    }

    @Test
    fun `test FinancialDataSyncWorker doWork executes and returns success`() = runBlocking {
        val worker = TestListenableWorkerBuilder<FinancialDataSyncWorker>(context).build()
        val result = worker.doWork()

        assertTrue("Worker should return success", result is ListenableWorker.Result.Success)
        val outputData = (result as ListenableWorker.Result.Success).outputData
        val status = outputData.getString(FinancialDataSyncWorker.KEY_SYNC_STATUS)
        assertNotNull(status)
        assertTrue(status == "SUCCESS" || status == "ALREADY_UP_TO_DATE")
    }

    @Test
    fun `test second sync run detects unchanged manifest and skips redundant download`() = runBlocking {
        // Run 1: seeds / syncs data and saves manifest hash
        val worker1 = TestListenableWorkerBuilder<FinancialDataSyncWorker>(context).build()
        val result1 = worker1.doWork()
        assertTrue(result1 is ListenableWorker.Result.Success)

        // Run 2: immediately runs again; should detect local manifest matches and return ALREADY_UP_TO_DATE
        val worker2 = TestListenableWorkerBuilder<FinancialDataSyncWorker>(context).build()
        val result2 = worker2.doWork()
        assertTrue(result2 is ListenableWorker.Result.Success)

        val outputData2 = (result2 as ListenableWorker.Result.Success).outputData
        val status2 = outputData2.getString(FinancialDataSyncWorker.KEY_SYNC_STATUS)
        assertEquals("ALREADY_UP_TO_DATE", status2)
        assertEquals(0, outputData2.getInt(FinancialDataSyncWorker.KEY_SYNCED_COUNT, 0))
    }

    @Test
    fun `test sync constraints enforce battery not low and connected network`() {
        val constraints = FinancialDataSyncScheduler.createSyncConstraints(requireUnmetered = false)
        assertTrue("Must require battery not low", constraints.requiresBatteryNotLow())
        assertTrue("Must require storage not low", constraints.requiresStorageNotLow())
        assertEquals(NetworkType.CONNECTED, constraints.requiredNetworkType)

        val unmeteredConstraints = FinancialDataSyncScheduler.createSyncConstraints(requireUnmetered = true)
        assertEquals(NetworkType.UNMETERED, unmeteredConstraints.requiredNetworkType)
    }
}
