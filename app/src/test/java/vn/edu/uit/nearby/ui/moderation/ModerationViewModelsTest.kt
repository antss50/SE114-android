package vn.edu.uit.nearby.ui.moderation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.data.repository.FakeModerationRepository
import vn.edu.uit.nearby.data.repository.dispute
import vn.edu.uit.nearby.data.repository.sanction
import vn.edu.uit.nearby.domain.model.DisputeInput
import vn.edu.uit.nearby.domain.model.DisputeType
import vn.edu.uit.nearby.domain.model.MyReport
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.ReportInput
import vn.edu.uit.nearby.domain.model.ReportTarget
import vn.edu.uit.nearby.domain.model.SellerRefund
import vn.edu.uit.nearby.domain.model.SellerRefundMethod
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ModerationViewModelsTest {

    private val dispatcher = StandardTestDispatcher()
    private val repo = FakeModerationRepository()
    private val auth = FakeAuthRepository()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun detailViewModel() = DisputeDetailViewModel(repo, ObserveCachedProfileUseCase(auth))

    @Test
    fun `seller refund requires separate proof of repayment`() = runTest(dispatcher) {
        repo.current = AppResult.Success(dispute(status = "RESOLVED_UPHELD").copy(
            sellerRefund = SellerRefund("d1", "WAITING_ACCOUNT", 50_000, "SELLER", "Hoàn tiền")
        ))
        val viewModel = detailViewModel()
        viewModel.load("d1")
        viewModel.photos.add("content://old", "image/png", ByteArray(1))
        runCurrent()

        viewModel.sendRefund(SellerRefundMethod.CASH)
        runCurrent()
        assertTrue(repo.refundProofs.isEmpty())

        repo.uploadResult = AppResult.Success("repayment-photo")
        viewModel.refundPhotos.add("content://repayment", "image/png", ByteArray(1))
        runCurrent()
        viewModel.sendRefund(SellerRefundMethod.CASH)
        runCurrent()

        assertEquals(listOf(SellerRefundMethod.CASH to listOf("repayment-photo")), repo.refundProofs)
    }

    @Test
    fun `sends a report with its photo`() = runTest(dispatcher) {
        val viewModel = ReportViewModel(repo)
        viewModel.start(ReportTarget.LISTING, "l1")
        assertTrue(viewModel.uiState.value.loading)
        runCurrent()
        viewModel.select(viewModel.uiState.value.reasons.single())
        viewModel.describe("  ")
        viewModel.photos.add("content://1", "image/png", ByteArray(1))
        runCurrent()

        viewModel.send()
        viewModel.send()
        runCurrent()

        assertTrue(viewModel.uiState.value.sent)
        assertEquals(listOf(ReportInput(ReportTarget.LISTING, "l1", 1, null, listOf("photo-1"))), repo.reports)
    }

    @Test
    fun `a failed photo blocks sending until it is retried or removed`() = runTest(dispatcher) {
        repo.uploadResult = AppResult.Error(DomainError.Network)
        val viewModel = ReportViewModel(repo)
        viewModel.start(ReportTarget.USER, "u1")
        runCurrent()
        viewModel.select(viewModel.uiState.value.reasons.single())
        viewModel.photos.add("content://1", "image/png", ByteArray(1))
        runCurrent()
        assertFalse(viewModel.uiState.value.canSend)

        repo.uploadResult = AppResult.Success("photo-2")
        viewModel.photos.retry(viewModel.uiState.value.photos.single().localId)
        runCurrent()
        assertTrue(viewModel.uiState.value.canSend)

        viewModel.photos.add("content://2", null, null)
        runCurrent()
        assertFalse(viewModel.uiState.value.canSend)
        viewModel.photos.remove(viewModel.uiState.value.photos.last().localId)
        runCurrent()
        assertTrue(viewModel.uiState.value.canSend)
    }

    @Test
    fun `never takes more photos than the limit`() = runTest(dispatcher) {
        val viewModel = ReportViewModel(repo)
        repeat(5) { viewModel.photos.add("content://$it", "image/png", ByteArray(1)) }
        runCurrent()
        assertEquals(3, viewModel.uiState.value.photos.size)
    }

    @Test
    fun `reasons can be loaded again after a failure`() = runTest(dispatcher) {
        val loaded = repo.reasons
        repo.reasons = AppResult.Error(DomainError.Network)
        val viewModel = ReportViewModel(repo)
        viewModel.start(ReportTarget.REVIEW, "r1")
        runCurrent()
        assertEquals("Không có kết nối mạng. Vui lòng thử lại.", viewModel.uiState.value.error)

        repo.reasons = loaded
        viewModel.loadReasons()
        runCurrent()
        assertNull(viewModel.uiState.value.error)
        assertEquals(1, viewModel.uiState.value.reasons.size)
    }

    @Test
    fun `my reports load page by page`() = runTest(dispatcher) {
        fun report(id: String) = MyReport(id, "USER", "OPEN", "2026-12-27T03:00:00Z", null)
        repo.reportPages = { cursor ->
            AppResult.Success(if (cursor == null) Page(listOf(report("a")), "c1") else Page(listOf(report("b")), null))
        }
        val pager = MyReportsViewModel(repo).pager
        pager.refresh()
        runCurrent()
        pager.loadMore()
        runCurrent()
        assertEquals(listOf("a", "b"), pager.uiState.value.items.map { it.id })
        assertNull(pager.uiState.value.nextCursor)

        pager.refresh()
        runCurrent()
        assertEquals(listOf("a"), pager.uiState.value.items.map { it.id })
    }

    @Test
    fun `opens a dispute`() = runTest(dispatcher) {
        val viewModel = DisputeFormViewModel(repo)
        viewModel.start(DisputeType.NO_SHOW, "a1")
        viewModel.select(disputeReasons(DisputeType.NO_SHOW).first())
        assertFalse(viewModel.uiState.value.canSend)
        viewModel.describe(" Tôi có mặt ")

        viewModel.send()
        runCurrent()

        assertEquals("d1", viewModel.uiState.value.openedId)
        assertEquals(
            listOf(DisputeInput(DisputeType.NO_SHOW, "a1", "WAS_PRESENT", "Tôi có mặt", emptyList())),
            repo.opened
        )
    }

    @Test
    fun `keeps the form when the dispute is refused`() = runTest(dispatcher) {
        repo.openResult = AppResult.Error(DomainError.Conflict("DISPUTE_WINDOW_CLOSED", null))
        val viewModel = DisputeFormViewModel(repo)
        viewModel.start(DisputeType.REVIEW, "r1")
        viewModel.select(disputeReasons(DisputeType.REVIEW).first())
        viewModel.describe("Sai")
        viewModel.send()
        runCurrent()

        assertEquals("Đã quá hạn khiếu nại.", viewModel.uiState.value.error)
        assertEquals("Sai", viewModel.uiState.value.description)
        assertNull(viewModel.uiState.value.openedId)
    }

    @ParameterizedTest
    @EnumSource(DisputeType::class)
    fun `reason codes fit the server limit`(type: DisputeType) {
        disputeReasons(type).forEach { assertTrue(it.code.length <= 30) }
    }

    @Test
    fun `only the raiser can withdraw, and only while open`() = runTest(dispatcher) {
        val me = FakeAuthRepository.defaultProfile()
        auth.cachedProfileFlow.value = me
        repo.current = AppResult.Success(dispute(raisedBy = "someone"))
        val viewModel = detailViewModel()
        viewModel.load("d1")
        runCurrent()
        assertFalse(viewModel.uiState.value.canWithdraw)

        repo.current = AppResult.Success(dispute(raisedBy = me.id))
        repo.withdrawResult = AppResult.Success(dispute(raisedBy = me.id, status = "WITHDRAWN"))
        viewModel.load("d1")
        runCurrent()
        assertTrue(viewModel.uiState.value.canWithdraw)

        viewModel.withdraw()
        runCurrent()
        assertFalse(viewModel.uiState.value.canWithdraw)
        assertEquals("WITHDRAWN", viewModel.uiState.value.dispute?.status)
    }

    @Test
    fun `added evidence clears the draft, a failure keeps it`() = runTest(dispatcher) {
        val viewModel = detailViewModel()
        viewModel.load("d1")
        runCurrent()
        assertFalse(viewModel.uiState.value.canAddEvidence)
        viewModel.describe("Ảnh chụp")
        repo.evidenceResult = AppResult.Error(DomainError.Conflict("DISPUTE_STATUS_CONFLICT", null))
        viewModel.addEvidence()
        runCurrent()
        assertEquals("Ảnh chụp", viewModel.uiState.value.evidenceText)
        assertFalse(viewModel.uiState.value.busy)

        repo.evidenceResult = AppResult.Success(Unit)
        viewModel.addEvidence()
        runCurrent()
        assertEquals("", viewModel.uiState.value.evidenceText)
        assertEquals("Đã thêm bằng chứng.", viewModel.uiState.value.message)
    }

    @Test
    fun `an unknown dispute shows an error`() = runTest(dispatcher) {
        repo.current = AppResult.Error(DomainError.NotFound("DISPUTE_NOT_FOUND", null))
        val viewModel = detailViewModel()
        viewModel.load("d9")
        runCurrent()
        assertEquals("Không tìm thấy khiếu nại này.", viewModel.uiState.value.loadError)
    }

    @Test
    fun `a locked-out user reads the sanction and appeals once`() = runTest(dispatcher) {
        repo.refusedSanctionId = "s1"
        val viewModel = SanctionViewModel(repo)
        viewModel.loadRefusedSignIn()
        runCurrent()

        viewModel.appeal("s1", " ")
        viewModel.appeal("s1", " Nhầm người ")
        runCurrent()

        assertEquals(listOf("s1" to "Nhầm người"), repo.appeals)
        assertFalse(viewModel.uiState.value.items.single().canAppeal(Instant.now()))
    }

    @Test
    fun `without an appeal token nothing is requested`() = runTest(dispatcher) {
        val viewModel = SanctionViewModel(repo)
        viewModel.loadRefusedSignIn()
        runCurrent()
        assertEquals(SanctionUiState(), viewModel.uiState.value)
    }

    @Test
    fun `a refused appeal keeps the sanction`() = runTest(dispatcher) {
        repo.appealResult = AppResult.Error(DomainError.Conflict("APPEAL_WINDOW_CLOSED", null))
        val viewModel = SanctionViewModel(repo)
        viewModel.loadMine()
        runCurrent()
        viewModel.appeal("s1", "Nhầm")
        runCurrent()
        assertEquals("Đã quá hạn kháng nghị.", viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.items.single().appealStatus)
    }

    @Test
    fun `a sanction can be appealed only while active, in time and once`() {
        val now = Instant.parse("2026-12-27T00:00:00Z")
        assertTrue(sanction().canAppeal(now))
        assertFalse(sanction(status = "LIFTED").canAppeal(now))
        assertFalse(sanction(appealStatus = "SUBMITTED").canAppeal(now))
        assertFalse(sanction(deadline = "2026-12-26T00:00:00Z").canAppeal(now))
        assertFalse(sanction(deadline = null).canAppeal(now))
    }

    @ParameterizedTest
    @MethodSource("errors")
    fun `explains each refusal`(error: DomainError, expected: String) {
        assertEquals(expected, formatModerationError(error))
    }

    companion object {
        @JvmStatic
        fun errors(): List<Array<Any>> = listOf(
            arrayOf(DomainError.Conflict("REPORT_DUPLICATE", null), "Bạn đã báo cáo nội dung này trong 24 giờ qua."),
            arrayOf(
                DomainError.Unknown("SELF_REPORT_NOT_ALLOWED", null),
                "Bạn không thể báo cáo nội dung của chính mình."
            ),
            arrayOf(DomainError.NotFound("REVIEW_NOT_FOUND", null), "Nội dung không còn tồn tại."),
            arrayOf(DomainError.Conflict("APPEAL_EXISTS", null), "Bạn đã kháng nghị quyết định này rồi."),
            arrayOf(
                DomainError.DisputeOpen,
                "Đã có khiếu nại đang mở về việc này. Xem ở Hồ sơ, mục Khiếu nại của tôi."
            )
        )
    }
}
