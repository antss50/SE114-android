package vn.edu.uit.nearby.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.core.common.UuidIdempotencyKeyGenerator
import vn.edu.uit.nearby.core.location.AndroidGpsVerificationProvider
import vn.edu.uit.nearby.core.location.GpsVerificationProvider
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.core.storage.TokenStore
import vn.edu.uit.nearby.data.repository.AreaRepositoryImpl
import vn.edu.uit.nearby.data.repository.TransactionRepositoryImpl
import vn.edu.uit.nearby.data.repository.AuthRepositoryImpl
import vn.edu.uit.nearby.data.repository.BrowseLocationRepositoryImpl
import vn.edu.uit.nearby.data.repository.ListingRepositoryImpl
import vn.edu.uit.nearby.data.repository.LocationRepositoryImpl
import vn.edu.uit.nearby.data.repository.ReputationRepositoryImpl
import vn.edu.uit.nearby.data.repository.UserAccountRepositoryImpl
import vn.edu.uit.nearby.domain.repository.AreaRepository
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import vn.edu.uit.nearby.domain.repository.AuthRepository
import vn.edu.uit.nearby.domain.repository.BrowseLocationRepository
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.repository.LocationRepository
import vn.edu.uit.nearby.domain.repository.ReputationRepository
import vn.edu.uit.nearby.domain.repository.UserAccountRepository
import vn.edu.uit.nearby.fcm.FcmTokenProvider
import vn.edu.uit.nearby.fcm.FirebaseFcmTokenProvider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLocationRepository(
        impl: LocationRepositoryImpl
    ): LocationRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindListingRepository(
        impl: ListingRepositoryImpl
    ): ListingRepository

    @Binds
    @Singleton
    abstract fun bindTokenStorage(
        impl: TokenStore
    ): TokenStorage

    @Binds
    @Singleton
    abstract fun bindFcmTokenProvider(
        impl: FirebaseFcmTokenProvider
    ): FcmTokenProvider

    @Binds
    @Singleton
    abstract fun bindIdempotencyKeyGenerator(
        impl: UuidIdempotencyKeyGenerator
    ): IdempotencyKeyGenerator

    @Binds
    @Singleton
    abstract fun bindUserAccountRepository(
        impl: UserAccountRepositoryImpl
    ): UserAccountRepository

    @Binds
    @Singleton
    abstract fun bindAreaRepository(
        impl: AreaRepositoryImpl
    ): AreaRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(
        impl: TransactionRepositoryImpl
    ): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindReputationRepository(
        impl: ReputationRepositoryImpl
    ): ReputationRepository

    @Binds
    @Singleton
    abstract fun bindBrowseLocationRepository(
        impl: BrowseLocationRepositoryImpl
    ): BrowseLocationRepository

    @Binds
    @Singleton
    abstract fun bindGpsVerificationProvider(
        impl: AndroidGpsVerificationProvider
    ): GpsVerificationProvider
}
