package vn.edu.uit.nearby.ui.area

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.core.common.VerificationGuidance
import vn.edu.uit.nearby.core.location.GpsVerificationProvider
import vn.edu.uit.nearby.data.repository.FakeAreaRepository
import vn.edu.uit.nearby.data.repository.FakeUserAccountRepository
import vn.edu.uit.nearby.domain.model.DeviceSignals
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import vn.edu.uit.nearby.domain.model.LocationConsent
import vn.edu.uit.nearby.domain.usecase.account.GetLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.GrantLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.area.RenameAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.RenewAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.VerifyAreaUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class VerifyAreaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var accountRepo: FakeUserAccountRepository
    private lateinit var areaRepo: FakeAreaRepository
    private var keyCounter = 0

    private val fakeGps = object : GpsVerificationProvider {
        override suspend fun captureFix(): GpsFixSnapshot = GpsFixSnapshot(
            latitude = 10.87,
            longitude = 106.8031,
            accuracyMeters = 12.0,
            fixTimeIso = "2026-12-21T14:00:00Z",
            fixEpochMillis = 1766325600000L,
            mockLocation = false
        )

        override fun collectDeviceSignals(): DeviceSignals = DeviceSignals(
            emulator = false,
            rooted = false,
            developerOptions = false,
            mockLocationApp = null
        )
    }

    private val keyGen = object : IdempotencyKeyGenerator {
        override fun generate(): String = "key-${++keyCounter}"
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        accountRepo = FakeUserAccountRepository().apply {
            locationConsentResult = AppResult.Success(
                LocationConsent(true, "1.0", "2026-12-01T00:00:00Z", null, "1.0")
            )
        }
        areaRepo = FakeAreaRepository()
        keyCounter = 0
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = VerifyAreaViewModel(
        getLocationConsentUseCase = GetLocationConsentUseCase(accountRepo),
        grantLocationConsentUseCase = GrantLocationConsentUseCase(accountRepo),
        verifyAreaUseCase = VerifyAreaUseCase(areaRepo),
        renewAreaUseCase = RenewAreaUseCase(areaRepo),
        renameAreaUseCase = RenameAreaUseCase(areaRepo),
        gpsProvider = fakeGps,
        idempotencyKeyGenerator = keyGen
    )

    @Test
    fun `reuses exact same Idempotency-Key when retrying after network error`() = runTest {
        areaRepo.verifyResult = AppResult.Error(DomainError.Network)
        val vm = createViewModel()
        vm.initialize(VerifyAreaMode.NEW, null, null)
        advanceUntilIdle()

        vm.captureFreshFix()
        advanceUntilIdle()

        vm.submitVerification()
        advanceUntilIdle()

        areaRepo.verifyResult = AppResult.Success(
            vn.edu.uit.nearby.domain.model.AreaVerificationResult(
                FakeAreaRepository.defaultArea(),
                renewal = false
            )
        )
        vm.submitVerification()
        advanceUntilIdle()

        assertEquals(listOf("key-1", "key-1"), areaRepo.verifyIdempotencyKeys)
        assertNotNull(vm.uiState.value.verifiedArea)
    }

    @Test
    fun `displays guidance messages on AREA_VERIFICATION_REJECTED`() = runTest {
        areaRepo.verifyResult = AppResult.Error(
            DomainError.AreaVerificationRejected(
                reasons = listOf("LOW_ACCURACY"),
                guidance = listOf(VerificationGuidance("LOW_ACCURACY", "Hãy ra ngoài trời rồi thử lại.")),
                attemptId = "att-1"
            )
        )
        val vm = createViewModel()
        vm.initialize(VerifyAreaMode.NEW, null, null)
        advanceUntilIdle()

        vm.captureFreshFix()
        advanceUntilIdle()
        vm.submitVerification()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.guidanceMessages.size)
        assertEquals("Hãy ra ngoài trời rồi thử lại.", vm.uiState.value.guidanceMessages.first().message)
    }

    @Test
    fun `exposes outOfRenewRadiusMeters on OUT_OF_RENEW_RADIUS`() = runTest {
        areaRepo.renewResult = AppResult.Error(
            DomainError.OutOfRenewRadius(distanceMeters = 2400L, guidance = emptyList(), attemptId = "att-2")
        )
        val vm = createViewModel()
        vm.initialize(VerifyAreaMode.RENEW, "area-1", "Nhà")
        advanceUntilIdle()

        vm.captureFreshFix()
        advanceUntilIdle()
        vm.submitVerification()
        advanceUntilIdle()

        assertEquals(2400L, vm.uiState.value.outOfRenewRadiusMeters)
        assertTrue(vm.uiState.value.verifiedArea == null)
    }
}

