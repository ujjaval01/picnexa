package com.uv.picnexa.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VaultSettingsEntity::class,
        VaultFolderEntity::class,
        VaultMediaEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(VaultConverters::class)
abstract class PicnexaDatabase : RoomDatabase() {

    abstract fun vaultDao(): VaultDao

    companion object {
        const val DATABASE_NAME = "picnexa_vault.db"

        /**
         * Explicit migration registry so future schema upgrades preserve encrypted vault metadata
         * and never recreate or duplicate default Photos/Videos folders.
         */
        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        /**
         * Sample forward-safe migration template (1 -> 2) if future metadata columns are added:
         * ensures no destructive fallback and no duplication of default folders.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Intentionally preserves all existing vault_settings, vault_folders, and vault_media rows.
            }
        }
    }
}
