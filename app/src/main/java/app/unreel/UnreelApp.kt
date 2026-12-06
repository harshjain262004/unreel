package app.unreel

import android.app.Application
import app.unreel.data.UnreelDatabase
import app.unreel.plan.PlanRepository
import app.unreel.protect.Protection

class UnreelApp : Application() {
    val db by lazy { UnreelDatabase.create(this) }
    val plan by lazy { PlanRepository(this, db.reels()) }
    val protection by lazy { Protection(this) }
}
