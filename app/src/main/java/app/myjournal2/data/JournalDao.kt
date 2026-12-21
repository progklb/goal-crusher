package app.myjournal2.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {
    @Query("SELECT * FROM logs ORDER BY created") fun logs(): Flow<List<LogItem>>
    @Query("SELECT * FROM entries") fun entries(): Flow<List<Entry>>
    @Query("SELECT * FROM goals ORDER BY created") fun goals(): Flow<List<Goal>>
    @Query("SELECT * FROM habits ORDER BY created") fun habits(): Flow<List<Habit>>
    @Query("SELECT * FROM lists ORDER BY created") fun lists(): Flow<List<JournalList>>
    @Query("SELECT * FROM resets") fun resets(): Flow<List<WeekReset>>
    @Query("SELECT * FROM meta") fun meta(): Flow<List<Meta>>
    @Query("SELECT * FROM quarter_plans") fun quarterPlans(): Flow<List<QuarterPlan>>
    @Query("SELECT * FROM cycle_plans") fun cyclePlans(): Flow<List<CyclePlan>>
    @Query("SELECT * FROM repeats ORDER BY created") fun repeats(): Flow<List<Repeat>>
    @Upsert suspend fun upsert(item: Repeat)
    @Delete suspend fun delete(item: Repeat)
    @Query("SELECT * FROM then_again") fun thenAgain(): Flow<List<ThenAgain>>
    @Query("SELECT * FROM letters ORDER BY created") fun letters(): Flow<List<Letter>>
    @Query("SELECT * FROM side_quests ORDER BY year, slot") fun sideQuests(): Flow<List<SideQuest>>
    @Query("SELECT * FROM then_again WHERE year = :year") suspend fun thenAgain(year: Int): ThenAgain?
    @Query("SELECT * FROM letters WHERE id = :id") suspend fun letter(id: String): Letter?
    @Query("SELECT * FROM letters WHERE sealedAt IS NOT NULL") suspend fun sealedLetters(): List<Letter>
    @Query("SELECT * FROM side_quests WHERE year = :year ORDER BY slot") suspend fun sideQuests(year: Int): List<SideQuest>
    @Query("SELECT * FROM side_quests WHERE id = :id") suspend fun sideQuest(id: String): SideQuest?
    @Upsert suspend fun upsert(item: ThenAgain)
    @Upsert suspend fun upsert(item: Letter)
    @Upsert suspend fun upsert(item: SideQuest)
    @Delete suspend fun delete(item: Letter)
    @Delete suspend fun delete(item: SideQuest)

    @Upsert suspend fun upsert(vararg item: LogItem)
    @Upsert suspend fun upsert(item: Entry)
    @Upsert suspend fun upsert(item: Goal)
    @Upsert suspend fun upsert(item: Habit)
    @Upsert suspend fun upsert(item: JournalList)
    @Upsert suspend fun upsert(item: WeekReset)
    @Upsert suspend fun upsert(item: Meta)
    @Upsert suspend fun upsert(item: QuarterPlan)
    @Upsert suspend fun upsert(item: CyclePlan)

    @Delete suspend fun delete(item: LogItem)
    @Delete suspend fun delete(item: Goal)
    @Delete suspend fun delete(item: Habit)
    @Delete suspend fun delete(item: JournalList)
    @Query("DELETE FROM meta WHERE `key` = :key") suspend fun deleteMeta(key: String)
    @Query("SELECT value FROM meta WHERE `key` = :key") suspend fun metaValue(key: String): String?

    @Query("SELECT * FROM entries WHERE date = :date") suspend fun entry(date: String): Entry?
    @Query("SELECT * FROM resets WHERE week = :week") suspend fun reset(week: String): WeekReset?
    @Query("SELECT * FROM quarter_plans WHERE quarter = :quarter") suspend fun quarterPlan(quarter: String): QuarterPlan?
    @Query("SELECT * FROM cycle_plans WHERE `key` = :key") suspend fun cyclePlan(key: String): CyclePlan?
    @Query("SELECT * FROM goals WHERE id = :id") suspend fun goal(id: String): Goal?

    /** Mark each task migrated and copy it, open, onto [to], unless [newId] gives null. */
    @Transaction
    suspend fun migrate(tasks: List<LogItem>, to: String, newId: (LogItem) -> String?) {
        val now = System.currentTimeMillis()
        tasks.forEachIndexed { n, t ->
            upsert(t.copy(status = LogStatus.MIGRATED))
            val copy = newId(t) ?: return@forEachIndexed
            upsert(LogItem(copy, to, LogType.TASK, t.text, LogStatus.OPEN, now + n))
        }
    }
}
