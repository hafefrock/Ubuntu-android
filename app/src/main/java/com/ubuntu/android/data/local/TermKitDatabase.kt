package com.ubuntu.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TermuxPackageEntity::class,
        CommandHistoryEntity::class,
        TermuxReleaseEntity::class,
        QuickSnippetEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TermKitDatabase : RoomDatabase() {
    abstract fun packageDao(): TermuxPackageDao
    abstract fun historyDao(): CommandHistoryDao
    abstract fun releaseDao(): TermuxReleaseDao
    abstract fun snippetDao(): QuickSnippetDao

    companion object {
        @Volatile
        private var INSTANCE: TermKitDatabase? = null

        fun getInstance(context: Context): TermKitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): TermKitDatabase {
            lateinit var db: TermKitDatabase
            db = Room.databaseBuilder(
                context,
                TermKitDatabase::class.java,
                "termkit_database.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(database: SupportSQLiteDatabase) {
                        super.onCreate(database)
                        CoroutineScope(Dispatchers.IO).launch {
                            db.snippetDao().insertAll(defaultSnippets())
                        }
                    }
                })
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
            return db
        }

        private fun defaultSnippets(): List<QuickSnippetEntity> = listOf(
            QuickSnippetEntity(
                title = "Update Sistem Ubuntu",
                command = "apt update && apt upgrade -y",
                category = "Ubuntu"
            ),
            QuickSnippetEntity(
                title = "Masuk Shell Ubuntu",
                command = "ubuntu",
                category = "Ubuntu"
            ),
            QuickSnippetEntity(
                title = "Pasang Python 3",
                command = "apt install -y python3 python3-pip",
                category = "Dev"
            ),
            QuickSnippetEntity(
                title = "Pasang Node.js & npm",
                command = "apt install -y nodejs npm",
                category = "Dev"
            ),
            QuickSnippetEntity(
                title = "Mulai Desktop VNC",
                command = "vncserver :1 -geometry 1280x720",
                category = "Desktop"
            ),
            QuickSnippetEntity(
                title = "Monitor Sistem (htop)",
                command = "htop",
                category = "Sistem"
            ),
            QuickSnippetEntity(
                title = "Lihat Isi Direktori",
                command = "ls -la",
                category = "Shell"
            ),
            QuickSnippetEntity(
                title = "Cek Kernel & Sistem",
                command = "uname -a",
                category = "Sistem"
            )
        )
    }
}
