package com.devekene.lexicount.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [DocumentEntity::class, SnapshotEntity::class, WritingActivityEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class LexiDatabase : RoomDatabase() {
  abstract fun lexiDao(): LexiDao

  companion object {
    @Volatile
    private var instance: LexiDatabase? = null

    fun getInstance(context: Context): LexiDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          LexiDatabase::class.java,
          "lexicount_studio.db",
        ).build().also { instance = it }
      }
    }
  }
}
