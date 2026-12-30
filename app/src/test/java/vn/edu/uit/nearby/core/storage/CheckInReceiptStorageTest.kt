package vn.edu.uit.nearby.core.storage

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import vn.edu.uit.nearby.domain.model.TradeRole
import java.io.File
import java.time.Duration
import java.time.Instant

class CheckInReceiptStorageTest {

    @TempDir
    lateinit var folder: File

    @Test
    fun `keeps receipts per role, drops old ones and leaves other settings alone`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder, "test.preferences_pb")
        }
        val storage = DataStoreCheckInReceiptStorage(dataStore)
        val other = stringPreferencesKey("device_id")
        dataStore.edit { it[other] = "phone" }
        val now = Instant.now().toString()

        storage.save("old", TradeRole.BUYER, Instant.now().minus(Duration.ofDays(91)).toString())
        storage.save("ap-1", TradeRole.BUYER, now)

        assertEquals(now, storage.find("ap-1", TradeRole.BUYER))
        assertNull(storage.find("ap-1", TradeRole.SELLER))
        assertNull(storage.find("old", TradeRole.BUYER))
        assertEquals("phone", dataStore.data.first()[other])
    }
}
