package app.unreel.usage

object Opens {
    // An open is the app coming to the front from a different app; ignored packages (Unreel's own screens) do not break a session.
    fun count(resumedInOrder: List<String>, targets: Set<String>, ignored: Set<String>): Map<String, Int> {
        val counts = targets.associateWith { 0 }.toMutableMap()
        var previous: String? = null
        for (pkg in resumedInOrder) {
            if (pkg in ignored) continue
            if (pkg in targets && pkg != previous) counts[pkg] = counts.getValue(pkg) + 1
            previous = pkg
        }
        return counts
    }
}
