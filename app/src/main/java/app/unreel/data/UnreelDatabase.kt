package app.unreel.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ReelView::class], version = 1, exportSchema = false)
abstract class UnreelDatabase : RoomDatabase() {
    abstract fun reels(): ReelDao

    companion object {
        fun create(context: Context): UnreelDatabase =
            Room.databaseBuilder(context, UnreelDatabase::class.java, "unreel.db").build()
    }
}
