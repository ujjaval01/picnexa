package com.uv.picnexa.di

import android.content.Context
import androidx.room.Room
import com.uv.picnexa.data.database.PicnexaDatabase
import com.uv.picnexa.data.database.VaultDao
import com.uv.picnexa.data.vault.crypto.AndroidKeystoreKeyProvider
import com.uv.picnexa.data.vault.crypto.VaultCryptoManager
import com.uv.picnexa.data.vault.repository.VaultRepositoryImpl
import com.uv.picnexa.data.vault.storage.VaultStorageBackend
import com.uv.picnexa.data.vault.storage.VaultStorageManager
import com.uv.picnexa.domain.vault.repository.VaultRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object VaultModule {

    @Provides
    @Singleton
    fun providePicnexaDatabase(@ApplicationContext context: Context): PicnexaDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            PicnexaDatabase::class.java,
            PicnexaDatabase.DATABASE_NAME
        )
            .addMigrations(*PicnexaDatabase.ALL_MIGRATIONS)
            .build()
    }

    @Provides
    fun provideVaultDao(database: PicnexaDatabase): VaultDao = database.vaultDao()

    @Provides
    @Singleton
    fun provideVaultCryptoManager(): VaultCryptoManager {
        return VaultCryptoManager(AndroidKeystoreKeyProvider())
    }

    @Provides
    @Singleton
    fun provideVaultStorageBackend(
        @ApplicationContext context: Context,
        cryptoManager: VaultCryptoManager
    ): VaultStorageBackend {
        return VaultStorageManager(context.applicationContext, cryptoManager)
    }

    @Provides
    @Singleton
    fun provideVaultRepository(
        vaultDao: VaultDao,
        cryptoManager: VaultCryptoManager,
        storageBackend: VaultStorageBackend
    ): VaultRepository {
        return VaultRepositoryImpl(
            vaultDao = vaultDao,
            cryptoManager = cryptoManager,
            storageBackend = storageBackend
        )
    }
}
