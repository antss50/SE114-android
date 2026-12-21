package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import vn.edu.uit.nearby.data.remote.model.ForgotPasswordRequest
import vn.edu.uit.nearby.data.remote.model.LoginRequest
import vn.edu.uit.nearby.data.remote.model.LogoutRequest
import vn.edu.uit.nearby.data.remote.model.OtpChallengeResponse
import vn.edu.uit.nearby.data.remote.model.PasswordResetStartedResponse
import vn.edu.uit.nearby.data.remote.model.PasswordResetTokenResponse
import vn.edu.uit.nearby.data.remote.model.RefreshTokenRequest
import vn.edu.uit.nearby.data.remote.model.RegisterRequest
import vn.edu.uit.nearby.data.remote.model.RegistrationResponse
import vn.edu.uit.nearby.data.remote.model.ResetPasswordRequest
import vn.edu.uit.nearby.data.remote.model.SendOtpRequest
import vn.edu.uit.nearby.data.remote.model.TokenResponse
import vn.edu.uit.nearby.data.remote.model.VerifyEmailRequest
import vn.edu.uit.nearby.data.remote.model.VerifyResetCodeRequest

interface AuthApiService {

    @POST("api/v1/auth/register/otp")
    suspend fun sendRegistrationCode(
        @Body request: SendOtpRequest
    ): OtpChallengeResponse

    @POST("api/v1/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): RegistrationResponse

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): TokenResponse

    @POST("api/v1/auth/refresh")
    suspend fun refresh(
        @Body request: RefreshTokenRequest
    ): Response<TokenResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(
        @Body request: LogoutRequest
    ): Response<Unit>

    @POST("api/v1/auth/password/forgot")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequest
    ): PasswordResetStartedResponse

    @POST("api/v1/auth/password/verify-otp")
    suspend fun verifyResetCode(
        @Body request: VerifyResetCodeRequest
    ): PasswordResetTokenResponse

    @POST("api/v1/auth/password/reset")
    suspend fun resetPassword(
        @Body request: ResetPasswordRequest
    ): Response<Unit>

    @POST("api/v1/auth/email-verification")
    suspend fun verifyEmail(
        @Body request: VerifyEmailRequest
    ): Response<Unit>
}

