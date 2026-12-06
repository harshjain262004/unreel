package app.unreel

import android.app.Application
import app.unreel.data.UnreelDatabase
import app.unreel.plan.PlanRepository

class UnreelApp : Application() {
    val db by lazy { UnreelDatabase.create(this) }
    val plan by lazy { PlanRepository(this, db.reels()) }
}
