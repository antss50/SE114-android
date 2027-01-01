package vn.edu.uit.nearby.ui.transaction

import androidx.lifecycle.viewModelScope
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.location.LocationTracker
import vn.edu.uit.nearby.core.storage.CheckInLocationMemory
import vn.edu.uit.nearby.data.repository.FakeCheckInReceiptStorage
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.data.repository.FakeModerationRepository
import vn.edu.uit.nearby.data.repository.FakeTransactionRepository
import vn.edu.uit.nearby.data.repository.FakeTransactionRepository.Companion.appointment
import vn.edu.uit.nearby.data.repository.FakeTransactionRepository.Companion.detail
import vn.edu.uit.nearby.domain.model.Appointment
import vn.edu.uit.nearby.domain.model.CheckInProgress
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import vn.edu.uit.nearby.domain.model.MyReview
import vn.edu.uit.nearby.domain.model.ReviewContext
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewSummary
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionStatus
import java.time.Duration
import java.time.Instant

/** The view model polls until it is cleared, so these tests use runCurrent and never advanceUntilIdle. */
@OptIn(ExperimentalCoroutinesApi::class)
class TransactionDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repo = FakeTransactionRepository()
    private val tracker = mockk<LocationTracker>()
    private val receipts = FakeCheckInReceiptStorage()
    private val locations = CheckInLocationMemory()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private val started = mutableListOf<TransactionDetailViewModel>()

    /** runTest drains the scheduler when it ends, which never finishes while a view model is polling. */
    private fun viewModelTest(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            started.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun started(): TransactionDetailViewModel {
        val viewModel = TransactionDetailViewModel(repo, FakeListingRepository(), tracker, receipts, locations, FakeModerationRepository())
        started += viewModel
        viewModel.start("tx-1")
        dispatcher.scheduler.runCurrent()
        return viewModel
    }

    private val TransactionDetailViewModel.state get() = uiState.value

    private fun meeting(vararg appointments: Appointment) {
        repo.detailResult = AppResult.Success(detail(appointments = appointments.toList()))
    }

    private fun gps(accuracy: Double?) {
        coEvery { tracker.getFreshGpsFix() } returns accuracy?.let {
            GpsFixSnapshot(10.87, 106.8, it, "2026-12-27T03:00:00Z", 0L, false)
        }
    }

    // --- Loading and refreshing

    @Test
    fun `loads the transaction and the partner name`() = viewModelTest {
        val viewModel = started()

        assertFalse(viewModel.state.loading)
        assertEquals("tx-1", viewModel.state.detail?.summary?.id)
        assertEquals("Minh Trần", viewModel.state.counterpartName)
        assertNull(viewModel.state.message)
    }

    @Test
    fun `a failed first load shows the error`() = viewModelTest {
        repo.detailResult = AppResult.Error(DomainError.NotFound("TRANSACTION_NOT_FOUND", null))

        val viewModel = started()

        assertEquals("Không tìm thấy giao dịch.", viewModel.state.loadError)
        assertNull(viewModel.state.detail)
    }

    @Test
    fun `a change made on the other phone is announced by the next poll`() = viewModelTest {
        val viewModel = started()
        meeting(appointment("PROPOSED"))

        advanceTimeBy(8_001)
        runCurrent()

        assertTrue(viewModel.state.message.orEmpty().startsWith("Có lịch hẹn mới: Cổng UIT"))
    }

    @Test
    fun `a no-show report from the other phone is not announced as a cancelled meeting`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        val viewModel = started()
        meeting(appointment("NO_SHOW_REPORTED"))

        viewModel.reload()
        runCurrent()

        assertEquals("Có báo vắng mặt cho lịch hẹn", viewModel.state.message)
        assertEquals("ap-1", viewModel.state.detail?.noShowAppointment?.id)
    }

    // --- Commands

    @ParameterizedTest
    @CsvSource(
        "accept, accept tx-1 v3", "reject, reject tx-1 v3", "withdraw, withdraw tx-1 v3",
        "handover, handover tx-1 v3", "receipt, receipt tx-1 v3", "cancel, cancel tx-1 v3 OTHER",
        "markSold, markSold l1 partner", "denySale, denySale tx-1 v3"
    )
    fun `a command sends the version on screen and shows the new state`(command: String, expected: String) =
        viewModelTest {
            val viewModel = started()
            repo.commandResult = AppResult.Success(detail(version = 4))

            viewModel.run(command)
            assertTrue(viewModel.state.busy)
            runCurrent()

            assertEquals(listOf(expected), repo.calls)
            assertEquals(4, viewModel.state.detail?.version)
            assertNotNull(viewModel.state.message)
            assertFalse(viewModel.state.busy)
        }

    private fun TransactionDetailViewModel.run(command: String) = when (command) {
        "accept" -> accept()
        "reject" -> reject()
        "withdraw" -> withdraw()
        "handover" -> confirmHandover()
        "receipt" -> confirmReceipt()
        "cancel" -> cancel("OTHER")
        "markSold" -> markSold()
        "denySale" -> denySale()
        else -> error(command)
    }

    @Test
    fun `a double tap sends one command`() = viewModelTest {
        val viewModel = started()

        viewModel.accept()
        viewModel.accept()
        runCurrent()

        assertEquals(1, repo.calls.size)
    }

    @Test
    fun `a version conflict reloads and keeps the explanation`() = viewModelTest {
        val viewModel = started()
        repo.commandResult = AppResult.Error(DomainError.ConcurrentModification(5))
        repo.detailResult = AppResult.Success(detail(status = TransactionStatus.CANCELLED, version = 5))

        viewModel.confirmReceipt()
        runCurrent()

        assertEquals(5, viewModel.state.detail?.version)
        assertTrue(viewModel.state.message.orEmpty().startsWith("Giao dịch vừa thay đổi"))
    }

    @ParameterizedTest
    @CsvSource(
        "TRANSACTION_NOT_OFFERED, Đề nghị đã hết hạn hoặc đã được trả lời.",
        "TRANSACTION_NOT_ACCEPTED, Trạng thái giao dịch không cho phép thao tác này.",
        "CONFIRMATION_RECORDED, Đã có bên xác nhận giao nhận nên không thể hủy.",
        "SALE_DENY_WINDOW_CLOSED, Đã quá 72 giờ nên không thể từ chối giao dịch này nữa."
    )
    fun `a refused command explains why`(code: String, message: String) = viewModelTest {
        val viewModel = started()
        repo.commandResult = AppResult.Error(DomainError.Conflict(code, null))

        viewModel.denySale()
        runCurrent()

        assertEquals(message, viewModel.state.message)
        assertFalse(viewModel.state.busy)
    }

    @Test
    fun `completing opens the review`() = viewModelTest {
        val viewModel = started()
        repo.commandResult = AppResult.Success(detail(status = TransactionStatus.COMPLETED))

        viewModel.confirmReceipt()
        runCurrent()

        assertTrue(viewModel.state.review.context?.canReview == true)
    }

    // --- Meeting

    @ParameterizedTest
    @CsvSource(
        "confirm, confirmMeeting ap-1, Đã chốt lịch hẹn.",
        "decline, declineMeeting ap-1, Đã từ chối lịch hẹn.",
        "cancel, cancelMeeting ap-1, Đã hủy lịch hẹn. Giao dịch vẫn giữ nguyên.",
        "noShow, noShow ap-1, Đã báo vắng mặt. Bên kia có 48 giờ để khiếu nại."
    )
    fun `a meeting command keeps its own message after the reload`(command: String, call: String, message: String) =
        viewModelTest {
            meeting(appointment("CONFIRMED"))
            val viewModel = started()
            meeting(appointment(if (command == "noShow") "NO_SHOW_REPORTED" else "CANCELLED"))

            when (command) {
                "confirm" -> viewModel.confirmMeeting()
                "decline" -> viewModel.declineMeeting()
                "cancel" -> viewModel.cancelMeeting()
                else -> viewModel.reportNoShow()
            }
            runCurrent()

            assertEquals(listOf(call), repo.calls)
            assertEquals(message, viewModel.state.message)
            assertNull(viewModel.state.detail?.currentAppointment)
        }

    @Test
    fun `a no-show report refused by the server reloads the meeting`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        val viewModel = started()
        repo.meetingResult = AppResult.Error(DomainError.Conflict("INVALID_APPOINTMENT_STATE", null))

        viewModel.reportNoShow()
        runCurrent()

        assertEquals("Lịch hẹn không cho phép thao tác này lúc này. Đã tải lại.", viewModel.state.message)
        assertFalse(viewModel.state.busy)
    }

    @ParameterizedTest
    @CsvSource("CONFIRMED, 31, false, true", "CONFIRMED, 29, false, false", "PROPOSED, 31, false, false", "CONFIRMED, 31, true, false")
    fun `no-show can be reported 30 minutes after a confirmed meeting`(
        status: String,
        minutesAgo: Long,
        onHold: Boolean,
        expected: Boolean
    ) = viewModelTest {
        val meetAt = Instant.now().minus(Duration.ofMinutes(minutesAgo)).toString()
        repo.detailResult = AppResult.Success(
            detail(appointments = listOf(appointment(status, meetAt)), onHold = onHold)
        )

        assertEquals(expected, started().state.canReportNoShow)
    }

    @Test
    fun `a no-show against me stays contestable after a new proposal`() {
        val reported = appointment("NO_SHOW_REPORTED").copy(id = "ap-old")
        val newer = appointment("PROPOSED")
        fun contestable(by: String) = detail().let {
            it.copy(
                appointments = listOf(
                    newer,
                    reported.copy(noShowReportedBy = if (by == "partner") it.summary.counterpartId else "me")
                )
            ).contestableNoShow?.id
        }

        assertEquals("ap-old", contestable(by = "partner"))
        assertEquals(null, contestable(by = "me"))
    }

    @Test
    fun `a new proposal replaces an old no-show report on screen`() = viewModelTest {
        meeting(appointment("PROPOSED", id = "ap-2"), appointment("NO_SHOW_REPORTED"))

        val shown = started().state.detail

        assertNull(shown?.noShowAppointment)
        assertEquals("ap-2", shown?.currentAppointment?.id)
    }

    @Test
    fun `a meeting needs a place name`() = viewModelTest {
        val viewModel = started()

        viewModel.proposeMeeting(30, " ", "", useMyLocation = false)
        runCurrent()

        assertTrue(repo.calls.isEmpty())
        assertEquals("Nhập tên địa điểm hẹn.", viewModel.state.message)
    }

    @Test
    fun `a meeting at my location uses the fresh fix`() = viewModelTest {
        gps(accuracy = 10.0)
        val viewModel = started()

        viewModel.proposeMeeting(30, "Cổng UIT", "", useMyLocation = true)
        runCurrent()

        assertEquals(listOf("propose tx-1 Cổng UIT 10.87"), repo.calls)
    }

    @Test
    fun `a meeting at my location is not sent without a fix`() = viewModelTest {
        gps(accuracy = null)
        val viewModel = started()

        viewModel.proposeMeeting(30, "Cổng UIT", "", useMyLocation = true)
        runCurrent()

        assertTrue(repo.calls.isEmpty())
        assertTrue(viewModel.state.message.orEmpty().startsWith("Chưa lấy được vị trí"))
        assertFalse(viewModel.state.busy)
    }

    // --- Check-in

    @Test
    fun `checking in stores the receipt and reads the combined state`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        gps(accuracy = 10.0)
        val viewModel = started()
        repo.checkInStateResult = AppResult.Success(CheckInProgress(CheckInState.BOTH_NEAR_MEETING))

        viewModel.checkIn()
        runCurrent()

        assertEquals("2026-12-27T03:00:00Z", viewModel.state.checkIn.myCheckInAt)
        assertEquals(CheckInState.BOTH_NEAR_MEETING, viewModel.state.checkIn.state)
        assertFalse(viewModel.state.checkIn.running)
    }

    @Test
    fun `my check-in is still shown after the app is reopened`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        gps(accuracy = 10.0)
        started().checkIn()
        runCurrent()

        val reopened = started()

        assertEquals(CheckInState.WAITING, reopened.state.checkIn.state)
        assertEquals("2026-12-27T03:00:00Z", reopened.state.checkIn.myCheckInAt)
        assertTrue(reopened.state.checkIn.checkedIn)
    }

    @Test
    fun `where I checked in is still shown after leaving the screen`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        gps(accuracy = 10.0)
        val viewModel = started()
        assertNull(viewModel.state.checkIn.myLocation)

        viewModel.checkIn()
        runCurrent()

        assertEquals(Coordinates(10.87, 106.8), viewModel.state.checkIn.myLocation)
        assertEquals(Coordinates(10.87, 106.8), started().state.checkIn.myLocation)
    }

    @Test
    fun `a refused check-in puts nothing on the map`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        gps(accuracy = 10.0)
        val viewModel = started()
        repo.checkInResult = AppResult.Error(DomainError.CheckInWindowClosed(null, null))

        viewModel.checkIn()
        runCurrent()

        assertNull(viewModel.state.checkIn.myLocation)
    }

    @Test
    fun `my receipt comes from the server with a fresh install`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        val receipt = "2026-12-29T09:53:00Z"
        repo.checkInStateResult = AppResult.Success(CheckInProgress(CheckInState.WAITING, receipt))

        val viewModel = started()

        assertEquals(receipt, viewModel.state.checkIn.myCheckInAt)
        assertEquals(CheckInState.WAITING, viewModel.state.checkIn.state)
        assertTrue(viewModel.state.checkIn.checkedIn)
    }

    @Test
    fun `the receipt of the other account or of another meeting is not mine`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        val myRole = started().state.detail!!.summary.role
        receipts.save("ap-1", TradeRole.entries.first { it != myRole }, "2026-12-27T03:00:00Z")
        receipts.save("ap-0", myRole, "2026-12-27T03:00:00Z")

        assertFalse(started().state.checkIn.checkedIn)
    }

    @ParameterizedTest
    @CsvSource("BOTH_NEAR_MEETING, true", "OUTSIDE_RANGE, true", "WAITING, false", "NO_MEETING_POINT, false")
    fun `without a receipt the combined state tells whether I checked in`(state: CheckInState, checkedIn: Boolean) =
        viewModelTest {
            meeting(appointment("CONFIRMED"))
            repo.checkInStateResult = AppResult.Success(CheckInProgress(state))

            val viewModel = started()

            assertNull(viewModel.state.checkIn.myCheckInAt)
            assertEquals(checkedIn, viewModel.state.checkIn.checkedIn)
        }

    @ParameterizedTest
    @ValueSource(doubles = [150.0, -1.0])
    fun `no fix or a weak fix is not sent`(accuracy: Double) = viewModelTest {
        meeting(appointment("CONFIRMED"))
        gps(accuracy.takeIf { it > 0 })
        val viewModel = started()

        viewModel.checkIn()
        runCurrent()

        assertTrue(repo.calls.isEmpty())
        assertTrue(viewModel.state.checkIn.gpsProblem)
        assertFalse(viewModel.state.checkIn.running)
    }

    @Test
    fun `check-in errors stay on the card`() = viewModelTest {
        meeting(appointment("CONFIRMED"))
        gps(accuracy = 10.0)
        val viewModel = started()
        val errors = listOf(
            DomainError.CheckInWindowClosed(null, null),
            DomainError.CheckInNonceInvalid,
            DomainError.CheckInFixStale,
            DomainError.LocationConsentRequired,
            DomainError.Network
        )

        errors.forEach { error ->
            repo.checkInResult = AppResult.Error(error)
            viewModel.checkIn()
            runCurrent()

            assertEquals(formatTransactionError(error), viewModel.state.checkIn.error)
            assertEquals(error == DomainError.CheckInFixStale, viewModel.state.checkIn.gpsProblem)
            assertFalse(viewModel.state.checkIn.running)
        }
    }

    // --- Review

    private val input = ReviewInput(4, emptyList(), true, null)

    private fun completedWith(myReview: MyReview?) {
        repo.detailResult = AppResult.Success(detail(status = TransactionStatus.COMPLETED))
        repo.reviewContextResult = AppResult.Success(
            ReviewContext("COMPLETED", TradeRole.BUYER, "Minh", 10, myReview == null, myReview, null)
        )
    }

    private fun pendingReview(status: String = "PENDING") =
        MyReview("rv-1", 2, true, ReviewSummary(5, emptyList(), null, status))

    @Test
    fun `a first review is submitted`() = viewModelTest {
        completedWith(null)
        val viewModel = started()

        viewModel.submitReview(input)
        runCurrent()

        assertEquals(listOf("review tx-1 4"), repo.calls)
        assertFalse(viewModel.state.review.submitting)
    }

    @Test
    fun `a pending review is edited with its version`() = viewModelTest {
        completedWith(pendingReview())
        val viewModel = started()

        viewModel.startEditingReview()
        viewModel.submitReview(input)
        runCurrent()

        assertEquals(listOf("editReview rv-1 v2 4"), repo.calls)
        assertEquals("Đã cập nhật đánh giá.", viewModel.state.message)
        assertFalse(viewModel.state.review.editing)
    }

    @Test
    fun `editing a review published meanwhile closes the form and reloads`() = viewModelTest {
        completedWith(pendingReview())
        val viewModel = started()
        viewModel.startEditingReview()
        completedWith(pendingReview(status = "PUBLISHED"))
        repo.reviewResult = AppResult.Error(DomainError.Conflict("INVALID_REVIEW_STATE", null))

        viewModel.submitReview(input)
        runCurrent()

        assertEquals("Đánh giá đã được công bố nên không sửa được nữa.", viewModel.state.message)
        assertFalse(viewModel.state.review.editing)
        assertEquals(false, viewModel.state.review.context?.myReview?.isPending)
    }

    @Test
    fun `a lost connection keeps the edit form open`() = viewModelTest {
        completedWith(pendingReview())
        val viewModel = started()
        repo.reviewResult = AppResult.Error(DomainError.Network)

        viewModel.startEditingReview()
        viewModel.submitReview(input)
        runCurrent()

        assertTrue(viewModel.state.review.editing)
        assertFalse(viewModel.state.review.submitting)
    }

    @Test
    fun `tags are limited to the partner role`() = viewModelTest {
        completedWith(null)
        repo.tagsResult = AppResult.Success(
            listOf("SELLER", "BUYER", "BOTH").map { ReviewTag(it, it, positive = true, appliesTo = it) }
        )

        assertEquals(listOf("SELLER", "BOTH"), started().tagsForPartner().map { it.code })
    }
}
