package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [WebProjectEntity::class], version = 5, exportSchema = false)
abstract class WebNestDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile
        private var INSTANCE: WebNestDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_projects ADD COLUMN serverSlug TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN isTemporary INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_projects ADD COLUMN permCamera TEXT NOT NULL DEFAULT 'OFF'")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN permMicrophone TEXT NOT NULL DEFAULT 'OFF'")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN permLocation TEXT NOT NULL DEFAULT 'OFF'")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN permNotifications TEXT NOT NULL DEFAULT 'OFF'")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN permClipboard TEXT NOT NULL DEFAULT 'OFF'")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN externalLinkPolicy TEXT NOT NULL DEFAULT 'ASK'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE web_projects ADD COLUMN collections TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE web_projects ADD COLUMN customOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): WebNestDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WebNestDatabase::class.java,
                    "webnest_offline.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
