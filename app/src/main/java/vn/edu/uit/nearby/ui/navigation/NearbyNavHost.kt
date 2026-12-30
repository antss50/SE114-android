package vn.edu.uit.nearby.ui.navigation

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import vn.edu.uit.nearby.core.network.SessionEvent
import vn.edu.uit.nearby.domain.model.DisputeType
import vn.edu.uit.nearby.domain.model.ReportTarget
import vn.edu.uit.nearby.fcm.EXTRA_DEEP_LINK
import vn.edu.uit.nearby.ui.area.BrowseAreaPickerRoute
import vn.edu.uit.nearby.ui.area.ManageAreasRoute
import vn.edu.uit.nearby.ui.area.VerifyAreaMode
import vn.edu.uit.nearby.ui.area.VerifyAreaRoute
import vn.edu.uit.nearby.ui.auth.forgot.ForgotPasswordOtpRoute
import vn.edu.uit.nearby.ui.auth.forgot.ForgotPasswordRoute
import vn.edu.uit.nearby.ui.auth.forgot.ResetPasswordRoute
import vn.edu.uit.nearby.ui.auth.login.LoginRoute
import vn.edu.uit.nearby.ui.auth.onboarding.LocationIntroRoute
import vn.edu.uit.nearby.ui.auth.register.RegisterCompleteRoute
import vn.edu.uit.nearby.ui.auth.register.RegisterPhoneRoute
import vn.edu.uit.nearby.ui.auth.sanction.SanctionNoticeRoute
import vn.edu.uit.nearby.ui.auth.splash.SplashRoute
import vn.edu.uit.nearby.ui.chat.detail.ChatRoute
import vn.edu.uit.nearby.ui.chat.list.ConversationListRoute
import vn.edu.uit.nearby.ui.home.HomeRoute
import vn.edu.uit.nearby.ui.listing.detail.ListingDetailRoute
import vn.edu.uit.nearby.ui.listing.editor.ListingEditorRoute
import vn.edu.uit.nearby.ui.listing.favorites.FavoritesRoute
import vn.edu.uit.nearby.ui.listing.manage.MyListingsRoute
import vn.edu.uit.nearby.ui.listing.map.MapDiscoveryRoute
import vn.edu.uit.nearby.ui.moderation.DisputeDetailRoute
import vn.edu.uit.nearby.ui.moderation.DisputeFormRoute
import vn.edu.uit.nearby.ui.moderation.DisputeListRoute
import vn.edu.uit.nearby.ui.moderation.MyReportsRoute
import vn.edu.uit.nearby.ui.moderation.ReportRoute
import vn.edu.uit.nearby.ui.moderation.SanctionListRoute
import vn.edu.uit.nearby.ui.notification.NotificationListRoute
import vn.edu.uit.nearby.ui.notification.NotificationSettingsRoute
import vn.edu.uit.nearby.ui.payment.PaymentHistoryRoute
import vn.edu.uit.nearby.ui.payment.PaymentReceiptRoute
import vn.edu.uit.nearby.ui.payment.PaymentRoute
import vn.edu.uit.nearby.ui.payment.PayoutAccountRoute
import vn.edu.uit.nearby.ui.profile.ProfileRoute
import vn.edu.uit.nearby.ui.profile.edit.EditProfileRoute
import vn.edu.uit.nearby.ui.profile.publicprofile.PublicProfileRoute
import vn.edu.uit.nearby.ui.profile.settings.BlockedUsersRoute
import vn.edu.uit.nearby.ui.profile.settings.SettingsRoute
import vn.edu.uit.nearby.ui.transaction.TransactionDetailRoute
import vn.edu.uit.nearby.ui.transaction.TransactionListRoute

@Serializable
data object SplashDestination

@Serializable
data class LoginDestination(
    val prefillIdentifier: String? = null,
    val infoMessage: String? = null
)

@Serializable
data class RegisterPhoneDestination(
    val bannerMessage: String? = null
)

@Serializable
data class RegisterCompleteDestination(
    val phone: String,
    val challengeId: String,
    val resendAfterSeconds: Long,
    val termsVersion: String,
    val privacyVersion: String,
    val pushMarketing: Boolean
)

@Serializable
data class ForgotPasswordDestination(
    val prefillIdentifier: String? = null,
    val bannerMessage: String? = null
)

@Serializable
data class ForgotPasswordOtpDestination(
    val phone: String,
    val challengeId: String,
    val resendAfterSeconds: Long
)

@Serializable
data class ResetPasswordDestination(
    val token: String = ""
)

@Serializable
data object LocationIntroDestination

@Serializable
data object HomeDestination

@Serializable
data object ProfileDestination

@Serializable
data object EditProfileDestination

@Serializable
data class SettingsDestination(
    val verifyEmailToken: String? = null
)

@Serializable
data object BlockedUsersDestination

@Serializable
data class PublicProfileDestination(
    val userId: String
)

@Serializable
data object ManageAreasDestination

@Serializable
data class VerifyAreaDestination(
    val mode: String = "NEW",
    val targetAreaId: String? = null,
    val targetAreaLabel: String? = null
)

@Serializable
data class ListingEditorDestination(
    val listingId: String? = null
)

@Serializable
data object MyListingsDestination

@Serializable
data object FavoritesDestination

@Serializable
data object MapDiscoveryDestination

@Serializable
data object BrowseAreaPickerDestination

@Serializable
data class SanctionNoticeDestination(
    val reason: String? = null,
    val suspendedUntil: String? = null,
    val isBanned: Boolean = false
)

@Serializable
data class ListingDetailDestination(
    val listingId: String,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data object TransactionListDestination

@Serializable
data class TransactionDetailDestination(val transactionId: String)

@Serializable
data object ConversationListDestination

@Serializable
data class ChatDestination(val conversationId: String)

@Serializable
data object NotificationListDestination

@Serializable
data class ReportDestination(val target: String, val targetId: String)

@Serializable
data object MyReportsDestination

@Serializable
data class DisputeFormDestination(val type: String, val targetId: String)

@Serializable
data object DisputeListDestination

@Serializable
data class DisputeDetailDestination(val disputeId: String)

@Serializable
data object SanctionListDestination

@Serializable
data object NotificationSettingsDestination

@Serializable
data class PaymentDestination(val transactionId: String)

@Serializable
data object PayoutAccountDestination

@Serializable
data object PaymentHistoryDestination

@Serializable
data class PaymentReceiptDestination(val paymentId: String)

@Composable
fun NearbyNavHost(
    sessionEvents: SharedFlow<SessionEvent>,
    deepLinkIntent: Intent? = null,
    onDeepLinkConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    val openTab: (MainTab) -> Unit = { tab ->
        if (tab == MainTab.EXPLORE) {
            navController.popBackStack<HomeDestination>(inclusive = false)
        } else {
            val destination: Any = when (tab) {
                MainTab.CHAT -> ConversationListDestination
                MainTab.NOTIFICATIONS -> NotificationListDestination
                else -> ProfileDestination
            }
            navController.navigate(destination) {
                popUpTo<HomeDestination> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val openLogin: () -> Unit = { navController.navigate(LoginDestination()) { launchSingleTop = true } }
    val openReport: (ReportTarget, String) -> Unit = { target, id ->
        navController.navigate(ReportDestination(target.name, id)) { launchSingleTop = true }
    }
    val openDisputeForm: (DisputeType, String) -> Unit = { type, id ->
        navController.navigate(DisputeFormDestination(type.name, id)) { launchSingleTop = true }
    }
    val openDeepLink: (String) -> Boolean = { link ->
        val destination = destinationFor(link)
        if (destination == HomeDestination) {
            navController.popBackStack<HomeDestination>(inclusive = false)
        } else if (destination != null) {
            navController.navigate(destination) { launchSingleTop = true }
        }
        destination != null
    }

    LaunchedEffect(sessionEvents) {
        sessionEvents.collect { event ->
            when (event) {
                is SessionEvent.SessionExpired -> {
                    navController.navigate(
                        LoginDestination(infoMessage = event.message)
                    ) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                is SessionEvent.AccountSanctioned -> {
                    navController.navigate(
                        SanctionNoticeDestination(
                            reason = event.reason,
                            suspendedUntil = event.suspendedUntil,
                            isBanned = event.isBanned
                        )
                    ) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    LaunchedEffect(deepLinkIntent) {
        val intent = deepLinkIntent ?: return@LaunchedEffect
        val data = intent.data
        if (data?.scheme == "nearby" && data.host == "reset-password") {
            val token = data.getQueryParameter("token").orEmpty()
            navController.navigate(ResetPasswordDestination(token = token)) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        } else if (data?.scheme == "nearby" && data.host == "verify-email") {
            val token = data.getQueryParameter("token").orEmpty()
            navController.navigate(SettingsDestination(verifyEmailToken = token)) {
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        } else {
            val link = intent.getStringExtra(EXTRA_DEEP_LINK) ?: return@LaunchedEffect
            // After a cold start, wait until the session is restored and Home is under the opened screen.
            navController.currentBackStackEntryFlow.first {
                runCatching { navController.getBackStackEntry<HomeDestination>() }.isSuccess
            }
            if (!openDeepLink(link)) openTab(MainTab.NOTIFICATIONS)
            onDeepLinkConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = SplashDestination,
        modifier = modifier
    ) {
        composable<SplashDestination> {
            SplashRoute(
                onNavigateHome = {
                    navController.navigate(HomeDestination) {
                        popUpTo<SplashDestination> { inclusive = true }
                    }
                },
                onNavigateLogin = {
                    navController.navigate(LoginDestination()) {
                        popUpTo<SplashDestination> { inclusive = true }
                    }
                },
                onNavigateSanction = { reason, suspendedUntil, isBanned ->
                    navController.navigate(
                        SanctionNoticeDestination(
                            reason = reason,
                            suspendedUntil = suspendedUntil,
                            isBanned = isBanned
                        )
                    ) {
                        popUpTo<SplashDestination> { inclusive = true }
                    }
                }
            )
        }

        composable<LoginDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<LoginDestination>()
            LoginRoute(
                prefillIdentifier = args.prefillIdentifier,
                infoMessage = args.infoMessage,
                onNavigateHome = {
                    navController.navigate(HomeDestination) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateRegister = {
                    navController.navigate(RegisterPhoneDestination()) {
                        popUpTo<LoginDestination> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateForgotPassword = {
                    navController.navigate(ForgotPasswordDestination())
                },
                onNavigateSanction = { reason, suspendedUntil, isBanned ->
                    navController.navigate(
                        SanctionNoticeDestination(
                            reason = reason,
                            suspendedUntil = suspendedUntil,
                            isBanned = isBanned
                        )
                    )
                },
                onContinueAsGuest = {
                    navController.navigate(HomeDestination) {
                        popUpTo<LoginDestination> { inclusive = true }
                    }
                }
            )
        }

        composable<RegisterPhoneDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<RegisterPhoneDestination>()
            RegisterPhoneRoute(
                initialBannerMessage = args.bannerMessage,
                onBack = { navController.popBackStack() },
                onNavigateToLogin = {
                    navController.navigate(LoginDestination()) {
                        popUpTo<RegisterPhoneDestination> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToOtp = { event ->
                    navController.navigate(
                        RegisterCompleteDestination(
                            phone = event.phone,
                            challengeId = event.challengeId,
                            resendAfterSeconds = event.resendAfterSeconds,
                            termsVersion = event.termsVersion,
                            privacyVersion = event.privacyVersion,
                            pushMarketing = event.pushMarketing
                        )
                    )
                }
            )
        }

        composable<RegisterCompleteDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<RegisterCompleteDestination>()
            RegisterCompleteRoute(
                phone = args.phone,
                challengeId = args.challengeId,
                resendAfterSeconds = args.resendAfterSeconds,
                termsVersion = args.termsVersion,
                privacyVersion = args.privacyVersion,
                pushMarketing = args.pushMarketing,
                onBack = { navController.popBackStack() },
                onBackToPhoneWithMessage = { message ->
                    navController.navigate(RegisterPhoneDestination(bannerMessage = message)) {
                        popUpTo<RegisterPhoneDestination> { inclusive = true }
                    }
                },
                onNavigateToLocationIntro = {
                    navController.navigate(LocationIntroDestination) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToLogin = { phone ->
                    navController.navigate(LoginDestination(prefillIdentifier = phone)) {
                        popUpTo<LoginDestination> { inclusive = true }
                    }
                },
                onNavigateToForgotPassword = { phone ->
                    navController.navigate(ForgotPasswordDestination(prefillIdentifier = phone)) {
                        popUpTo<RegisterPhoneDestination> { inclusive = true }
                    }
                }
            )
        }

        composable<ForgotPasswordDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ForgotPasswordDestination>()
            ForgotPasswordRoute(
                prefillIdentifier = args.prefillIdentifier,
                bannerMessage = args.bannerMessage,
                onBack = { navController.popBackStack() },
                onNavigateToOtp = { phone, challengeId, resendAfterSeconds ->
                    navController.navigate(
                        ForgotPasswordOtpDestination(
                            phone = phone,
                            challengeId = challengeId,
                            resendAfterSeconds = resendAfterSeconds
                        )
                    )
                }
            )
        }

        composable<ForgotPasswordOtpDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ForgotPasswordOtpDestination>()
            ForgotPasswordOtpRoute(
                phone = args.phone,
                challengeId = args.challengeId,
                resendAfterSeconds = args.resendAfterSeconds,
                onBack = { navController.popBackStack() },
                onBackWithMessage = { message ->
                    navController.navigate(ForgotPasswordDestination(bannerMessage = message)) {
                        popUpTo<ForgotPasswordDestination> { inclusive = true }
                    }
                },
                onNavigateToResetPassword = { resetToken ->
                    navController.navigate(ResetPasswordDestination(token = resetToken))
                }
            )
        }

        composable<ResetPasswordDestination>(
            deepLinks = listOf(
                navDeepLink<ResetPasswordDestination>(basePath = "nearby://reset-password")
            )
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<ResetPasswordDestination>()
            ResetPasswordRoute(
                resetToken = args.token,
                onBack = { navController.popBackStack() },
                onResetSuccessToLogin = { message ->
                    navController.navigate(LoginDestination(infoMessage = message)) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onTokenInvalidToForgot = { message ->
                    navController.navigate(ForgotPasswordDestination(bannerMessage = message)) {
                        popUpTo<ForgotPasswordDestination> { inclusive = true }
                    }
                }
            )
        }

        composable<LocationIntroDestination> {
            LocationIntroRoute(
                onContinueToHome = {
                    navController.navigate(HomeDestination) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable<HomeDestination> {
            HomeRoute(
                bottomBar = { MainBottomBar(MainTab.EXPLORE, onSelect = openTab, onLogin = openLogin) },
                onOpenManageAreas = {
                    navController.navigate(ManageAreasDestination)
                },
                onOpenCreateListing = {
                    navController.navigate(ListingEditorDestination(listingId = null))
                },
                onOpenMapDiscovery = {
                    navController.navigate(MapDiscoveryDestination)
                },
                onOpenAreaPicker = {
                    navController.navigate(BrowseAreaPickerDestination) { launchSingleTop = true }
                },
                onOpenListing = { listingId, latitude, longitude ->
                    navController.navigate(
                        ListingDetailDestination(
                            listingId = listingId,
                            latitude = latitude,
                            longitude = longitude
                        )
                    )
                },
                onOpenLogin = {
                    navController.navigate(LoginDestination()) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<ProfileDestination> {
            ProfileRoute(
                bottomBar = { MainBottomBar(MainTab.PROFILE, onSelect = openTab, onLogin = openLogin) },
                onBack = { navController.popBackStack() },
                onLoggedOutToLogin = {
                    navController.navigate(LoginDestination()) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onOpenEditProfile = {
                    navController.navigate(EditProfileDestination)
                },
                onOpenSettings = {
                    navController.navigate(SettingsDestination())
                },
                onOpenManageAreas = {
                    navController.navigate(ManageAreasDestination)
                },
                onOpenMyListings = {
                    navController.navigate(MyListingsDestination)
                },
                onOpenFavorites = {
                    navController.navigate(FavoritesDestination)
                },
                onOpenTransactions = {
                    navController.navigate(TransactionListDestination)
                },
                onOpenPublicProfile = { id -> navController.navigate(PublicProfileDestination(userId = id)) },
                onOpenReports = { navController.navigate(MyReportsDestination) },
                onOpenDisputes = { navController.navigate(DisputeListDestination) },
                onOpenSanctions = { navController.navigate(SanctionListDestination) },
                onOpenPayments = { navController.navigate(PaymentHistoryDestination) },
                onOpenPayoutAccount = { navController.navigate(PayoutAccountDestination) }
            )
        }

        composable<ListingEditorDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ListingEditorDestination>()
            ListingEditorRoute(
                listingId = args.listingId,
                onBack = { navController.popBackStack() },
                onListingSaved = { savedId ->
                    navController.navigate(ListingDetailDestination(listingId = savedId)) {
                        popUpTo<ListingEditorDestination> { inclusive = true }
                    }
                },
                onOpenManageAreas = { navController.navigate(ManageAreasDestination) },
                onOpenSettings = { navController.navigate(SettingsDestination()) }
            )
        }

        composable<MyListingsDestination> {
            MyListingsRoute(
                onBack = { navController.popBackStack() },
                onCreateListing = { navController.navigate(ListingEditorDestination(listingId = null)) },
                onEditListing = { id -> navController.navigate(ListingEditorDestination(listingId = id)) },
                onOpenListing = { id -> navController.navigate(ListingDetailDestination(listingId = id)) }
            )
        }

        composable<FavoritesDestination> {
            FavoritesRoute(
                onBack = { navController.popBackStack() },
                onOpenListing = { id -> navController.navigate(ListingDetailDestination(listingId = id)) }
            )
        }

        composable<MapDiscoveryDestination> {
            MapDiscoveryRoute(
                onBack = { navController.popBackStack() },
                onOpenListing = { id -> navController.navigate(ListingDetailDestination(listingId = id)) }
            )
        }

        composable<BrowseAreaPickerDestination> {
            BrowseAreaPickerRoute(onDone = { navController.popBackStack() })
        }

        composable<ManageAreasDestination> {
            ManageAreasRoute(
                onBack = { navController.popBackStack() },
                onAddNewArea = {
                    navController.navigate(VerifyAreaDestination(mode = VerifyAreaMode.NEW.name))
                },
                onRenewArea = { areaId, areaLabel ->
                    navController.navigate(
                        VerifyAreaDestination(
                            mode = VerifyAreaMode.RENEW.name,
                            targetAreaId = areaId,
                            targetAreaLabel = areaLabel
                        )
                    )
                },
                onReplaceArea = { replaceAreaId, replaceAreaLabel ->
                    navController.navigate(
                        VerifyAreaDestination(
                            mode = VerifyAreaMode.REPLACE.name,
                            targetAreaId = replaceAreaId,
                            targetAreaLabel = replaceAreaLabel
                        )
                    )
                }
            )
        }

        composable<VerifyAreaDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<VerifyAreaDestination>()
            val mode = runCatching { VerifyAreaMode.valueOf(args.mode) }.getOrDefault(VerifyAreaMode.NEW)
            VerifyAreaRoute(
                mode = mode,
                targetAreaId = args.targetAreaId,
                targetAreaLabel = args.targetAreaLabel,
                onBack = { navController.popBackStack() },
                onFinished = { navController.popBackStack() }
            )
        }

        composable<EditProfileDestination> {
            EditProfileRoute(
                onBack = { navController.popBackStack() },
                onOpenPayoutAccount = { navController.navigate(PayoutAccountDestination) },
                onOpenManageAreas = { navController.navigate(ManageAreasDestination) },
                onOpenSettings = { navController.navigate(SettingsDestination()) }
            )
        }

        composable<SettingsDestination>(
            deepLinks = listOf(
                navDeepLink<SettingsDestination>(basePath = "nearby://verify-email")
            )
        ) { backStackEntry ->
            val args = backStackEntry.toRoute<SettingsDestination>()
            SettingsRoute(
                verifyEmailToken = args.verifyEmailToken,
                onBack = { navController.popBackStack() },
                onOpenBlockedUsers = {
                    navController.navigate(BlockedUsersDestination)
                },
                onOpenNotificationSettings = { navController.navigate(NotificationSettingsDestination) },
                onAccountDeletedToLogin = { message ->
                    navController.navigate(LoginDestination(infoMessage = message)) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable<BlockedUsersDestination> {
            BlockedUsersRoute(
                onBack = { navController.popBackStack() }
            )
        }

        composable<PublicProfileDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<PublicProfileDestination>()
            PublicProfileRoute(
                userId = args.userId,
                onBack = { navController.popBackStack() },
                onOpenListing = { listingId ->
                    navController.navigate(ListingDetailDestination(listingId = listingId))
                },
                onReportUser = { openReport(ReportTarget.USER, args.userId) },
                onReportReview = { id -> openReport(ReportTarget.REVIEW, id) },
                onDisputeReview = { id -> openDisputeForm(DisputeType.REVIEW, id) }
            )
        }

        composable<SanctionNoticeDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<SanctionNoticeDestination>()
            SanctionNoticeRoute(
                reason = args.reason,
                suspendedUntil = args.suspendedUntil,
                isBanned = args.isBanned,
                onBackToLogin = {
                    navController.navigate(LoginDestination()) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable<ListingDetailDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ListingDetailDestination>()
            ListingDetailRoute(
                listingId = args.listingId,
                latitude = args.latitude,
                longitude = args.longitude,
                onBack = { navController.popBackStack() },
                onOpenSellerProfile = { sellerId ->
                    navController.navigate(PublicProfileDestination(userId = sellerId))
                },
                onEditListing = { id ->
                    navController.navigate(ListingEditorDestination(listingId = id))
                },
                onOpenTransaction = { transactionId ->
                    navController.navigate(TransactionDetailDestination(transactionId))
                },
                onOpenTransactions = {
                    navController.navigate(TransactionListDestination)
                },
                onOpenConversation = { id -> navController.navigate(ChatDestination(id)) { launchSingleTop = true } },
                onOpenConversations = { openTab(MainTab.CHAT) },
                onOpenLogin = openLogin,
                onOpenManageAreas = { navController.navigate(ManageAreasDestination) },
                onOpenSettings = { navController.navigate(SettingsDestination()) },
                onReport = { id -> openReport(ReportTarget.LISTING, id) }
            )
        }

        composable<ConversationListDestination> {
            ConversationListRoute(
                onOpenConversation = { id -> navController.navigate(ChatDestination(id)) { launchSingleTop = true } },
                bottomBar = { MainBottomBar(MainTab.CHAT, onSelect = openTab, onLogin = openLogin) }
            )
        }

        composable<ChatDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ChatDestination>()
            ChatRoute(
                conversationId = args.conversationId,
                onBack = { navController.popBackStack() },
                onOpenListing = { id ->
                    navController.navigate(ListingDetailDestination(listingId = id)) { launchSingleTop = true }
                },
                onOpenProfile = { id -> navController.navigate(PublicProfileDestination(userId = id)) },
                onOpenTransaction = { id -> navController.navigate(TransactionDetailDestination(id)) },
                onReportMessage = { id -> openReport(ReportTarget.MESSAGE, id.toString()) }
            )
        }

        composable<NotificationListDestination> {
            NotificationListRoute(
                onOpenDeepLink = openDeepLink,
                onOpenSettings = { navController.navigate(NotificationSettingsDestination) },
                bottomBar = { MainBottomBar(MainTab.NOTIFICATIONS, onSelect = openTab, onLogin = openLogin) }
            )
        }

        composable<NotificationSettingsDestination> {
            NotificationSettingsRoute(onBack = { navController.popBackStack() })
        }

        composable<TransactionListDestination> {
            TransactionListRoute(
                onBack = { navController.popBackStack() },
                onOpenTransaction = { transactionId ->
                    navController.navigate(TransactionDetailDestination(transactionId))
                }
            )
        }

        composable<TransactionDetailDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<TransactionDetailDestination>()
            TransactionDetailRoute(
                transactionId = args.transactionId,
                onBack = { navController.popBackStack() },
                onOpenListing = { listingId ->
                    navController.navigate(ListingDetailDestination(listingId = listingId))
                },
                onReportProblem = { openDisputeForm(DisputeType.TRANSACTION, args.transactionId) },
                onContestNoShow = { id -> openDisputeForm(DisputeType.NO_SHOW, id) },
                onOpenDisputes = { navController.navigate(DisputeListDestination) },
                onOpenRefund = { id -> navController.navigate(DisputeDetailDestination(id)) },
                onOpenPayment = {
                    navController.navigate(PaymentDestination(args.transactionId)) { launchSingleTop = true }
                }
            )
        }

        composable<PaymentDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<PaymentDestination>()
            PaymentRoute(
                transactionId = args.transactionId,
                onBack = { navController.popBackStack() },
                onOpenPayoutAccount = { navController.navigate(PayoutAccountDestination) }
            )
        }

        composable<PayoutAccountDestination> {
            PayoutAccountRoute(onBack = { navController.popBackStack() })
        }

        composable<PaymentHistoryDestination> {
            PaymentHistoryRoute(
                onBack = { navController.popBackStack() },
                onOpenPayment = { id -> navController.navigate(PaymentReceiptDestination(id)) }
            )
        }

        composable<PaymentReceiptDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<PaymentReceiptDestination>()
            PaymentReceiptRoute(
                paymentId = args.paymentId,
                onBack = { navController.popBackStack() },
                onOpenTransaction = { id ->
                    navController.navigate(TransactionDetailDestination(id)) { launchSingleTop = true }
                }
            )
        }

        composable<ReportDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ReportDestination>()
            ReportRoute(
                target = ReportTarget.valueOf(args.target),
                targetId = args.targetId,
                onBack = { navController.popBackStack() }
            )
        }

        composable<MyReportsDestination> {
            MyReportsRoute(onBack = { navController.popBackStack() })
        }

        composable<DisputeFormDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<DisputeFormDestination>()
            DisputeFormRoute(
                type = DisputeType.valueOf(args.type),
                targetId = args.targetId,
                onBack = { navController.popBackStack() },
                onOpened = { id ->
                    navController.navigate(DisputeDetailDestination(id)) {
                        popUpTo<DisputeFormDestination> { inclusive = true }
                    }
                }
            )
        }

        composable<DisputeListDestination> {
            DisputeListRoute(
                onBack = { navController.popBackStack() },
                onOpenDispute = { id -> navController.navigate(DisputeDetailDestination(id)) }
            )
        }

        composable<DisputeDetailDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<DisputeDetailDestination>()
            DisputeDetailRoute(
                disputeId = args.disputeId,
                onBack = { navController.popBackStack() },
                onOpenPayoutAccount = { navController.navigate(PayoutAccountDestination) },
                onOpenTransaction = { id ->
                    navController.navigate(TransactionDetailDestination(id)) { launchSingleTop = true }
                }
            )
        }

        composable<SanctionListDestination> {
            SanctionListRoute(onBack = { navController.popBackStack() })
        }
    }
}
