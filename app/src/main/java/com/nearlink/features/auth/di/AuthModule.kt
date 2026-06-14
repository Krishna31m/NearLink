package com.nearlink.features.auth.di

import com.google.firebase.auth.FirebaseAuth
import com.nearlink.features.auth.data.datasource.FirebaseAuthDataSource
import com.nearlink.features.auth.data.repository.FirebaseAuthRepositoryImpl
import com.nearlink.features.auth.domain.repository.AuthRepository
import com.nearlink.features.auth.domain.usecase.ForgotPasswordUseCase
import com.nearlink.features.auth.domain.usecase.GetCurrentUserUseCase
import com.nearlink.features.auth.domain.usecase.GoogleSignInUseCase
import com.nearlink.features.auth.domain.usecase.LoginUseCase
import com.nearlink.features.auth.domain.usecase.LogoutUseCase
import com.nearlink.features.auth.domain.usecase.ObserveAuthStateUseCase
import com.nearlink.features.auth.domain.usecase.ReloadUserUseCase
import com.nearlink.features.auth.domain.usecase.SendEmailVerificationUseCase
import com.nearlink.features.auth.domain.usecase.SignupUseCase
import com.nearlink.core.domain.validator.ValidateEmail
import com.nearlink.core.domain.validator.ValidateFullName
import com.nearlink.core.domain.validator.ValidatePassword
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
abstract class AuthRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: FirebaseAuthRepositoryImpl
    ): AuthRepository
}

@Module
@InstallIn(SingletonComponent::class)
object AuthUseCaseModule {

    @Provides
    fun provideLoginUseCase(repository: AuthRepository) = LoginUseCase(repository)

    @Provides
    fun provideSignupUseCase(repository: AuthRepository) = SignupUseCase(repository)

    @Provides
    fun provideGoogleSignInUseCase(repository: AuthRepository) = GoogleSignInUseCase(repository)

    @Provides
    fun provideForgotPasswordUseCase(repository: AuthRepository) = ForgotPasswordUseCase(repository)

    @Provides
    fun provideLogoutUseCase(repository: AuthRepository) = LogoutUseCase(repository)

    @Provides
    fun provideSendEmailVerificationUseCase(repository: AuthRepository) =
        SendEmailVerificationUseCase(repository)

    @Provides
    fun provideReloadUserUseCase(repository: AuthRepository) = ReloadUserUseCase(repository)

    @Provides
    fun provideObserveAuthStateUseCase(repository: AuthRepository) =
        ObserveAuthStateUseCase(repository)

    @Provides
    fun provideGetCurrentUserUseCase(repository: AuthRepository) = GetCurrentUserUseCase(repository)
}

@Module
@InstallIn(SingletonComponent::class)
object ValidatorModule {

    @Provides
    fun provideValidateEmail(): ValidateEmail = ValidateEmail()

    @Provides
    fun provideValidatePassword(): ValidatePassword = ValidatePassword()

    @Provides
    fun provideValidateFullName(): ValidateFullName = ValidateFullName()
}
