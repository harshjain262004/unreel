package app.unreel

import android.app.Application
import app.unreel.data.UnreelDatabase

class UnreelApp : Application() {
    val db by lazy { UnreelDatabase.create(this) }
}
