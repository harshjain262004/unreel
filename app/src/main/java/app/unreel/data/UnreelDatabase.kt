package app.unreel.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ReelView::class, DailyUsage::class], version = 3, exportSchema = false)
abstract class UnreelDatabase : RoomDatabase() {
    abstract fun reels(): ReelDao
    abstract fun usage(): UsageDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS daily_usage (day INTEGER NOT NULL, packageName TEXT NOT NULL, " +
                        "millis INTEGER NOT NULL, PRIMARY KEY(day, packageName))"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_usage ADD COLUMN opens INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): UnreelDatabase =
            Room.databaseBuilder(context, UnreelDatabase::class.java, "unreel.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
