package dev.saftman.realfit

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Workout(
    @PrimaryKey val start: Long, val kind: String, val seconds: Long,
    val meters: Double?, val sensor: String?, val finished: Boolean
)

@Entity
data class Beat(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workout: Long, val time: Long, val bpm: Int, val rrMillis: String,
    val rmssd: Int?, val source: String
)

@Entity(primaryKeys = ["workout","time"])
data class Fix(val workout: Long, val time: Long, val lat: Double, val lon: Double, val accuracy: Float)

@Entity
data class Weight(@PrimaryKey val time: Long, val hundredths: Int, val received: Long,
    @ColumnInfo(defaultValue = "'S200'") val source: String = "S200")

@Entity
data class Plan(@PrimaryKey val id: Int = 1, val name: String = "Balance",
    val strength: Int = 60, val cardio: Int = 60, val focus: Int = 30,
    val stepGoal: Int? = null, val baselineSpeed: Double? = null,
    val heightCm: Double? = null, val ageYears: Int? = null,
    val ageRecorded: String? = null, val trainingDays: Int? = null) {
    fun targets() = listOf(strength,cardio,focus)
    fun profileComplete() = heightCm != null && heightCm in 30.0..280.0 &&
        ageYears != null && ageYears in 1..125 && ageRecorded != null &&
        (trainingDays == null || trainingDays in 1..7)
}

@Entity
data class Day(@PrimaryKey val date: String, val steps: Long?, val sources: String, val checked: Long)

data class Summary(
    @Embedded val workout: Workout,
    val mean: Double?, val peak: Int?, val fixes: Int
)

@Dao
interface Journal {
    @Query("SELECT * FROM Plan WHERE id=1")
    suspend fun plan(): Plan?
    @Upsert suspend fun save(plan: Plan)
    @Transaction suspend fun configure(plan: Plan, weight: Weight?) {
        require(plan.profileComplete())
        save(plan)
        if (weight != null) check(save(weight) != -1L)
    }
    @Upsert suspend fun save(day: Day)
    @Upsert suspend fun save(session: Workout)
    @Insert suspend fun save(beat: Beat)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun save(fix: Fix)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun save(weight: Weight): Long

    @Query("SELECT * FROM Day ORDER BY date DESC LIMIT 30")
    fun days(): Flow<List<Day>>
    @Query("SELECT * FROM Weight ORDER BY time DESC")
    fun weights(): Flow<List<Weight>>
    @Query("""SELECT w.*, avg(b.bpm) AS mean, max(b.bpm) AS peak,
        (SELECT count(*) FROM Fix f WHERE f.workout=w.start) AS fixes
        FROM Workout w LEFT JOIN Beat b ON b.workout=w.start
        GROUP BY w.start ORDER BY w.start DESC""")
    fun sessions(): Flow<List<Summary>>

    @Query("SELECT * FROM Beat WHERE workout=:start ORDER BY time")
    suspend fun beats(start: Long): List<Beat>

    @Query("SELECT * FROM Fix WHERE workout=:start ORDER BY time")
    suspend fun route(start: Long): List<Fix>
}

@Database(entities = [Workout::class, Beat::class, Fix::class, Weight::class, Day::class, Plan::class],
    version = 3, autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)])
abstract class Store : RoomDatabase() {
    abstract fun journal(): Journal
    companion object {
        private var db: Store? = null
        @Synchronized fun open(context: Context): Journal {
            val store = db ?: Room.databaseBuilder(context.applicationContext, Store::class.java, "journal.db")
                .build().also { db = it }
            return store.journal()
        }
    }
}
