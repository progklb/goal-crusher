package app.myjournal2.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [LogItem::class, Entry::class, Goal::class, Habit::class, JournalList::class, WeekReset::class, Meta::class],
    version = 1,
)
@TypeConverters(Converters::class)
abstract class JournalDatabase : RoomDatabase() {
    abstract fun dao(): JournalDao

    companion object {
        @Volatile private var instance: JournalDatabase? = null
        fun get(context: Context): JournalDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, JournalDatabase::class.java, "journal.db")
                .build().also { instance = it }
        }
    }
}
