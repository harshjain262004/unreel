package app.unreel.detect

import android.content.res.AssetManager
import org.json.JSONObject

data class DetectionRules(val packageName: String, val pagerViewIds: Set<String>) {
    companion object {
        private const val DIR = "rules"

        fun loadAll(assets: AssetManager): Map<String, DetectionRules> =
            assets.list(DIR).orEmpty().map { file ->
                val json = JSONObject(assets.open("$DIR/$file").bufferedReader().use { it.readText() })
                val ids = json.getJSONArray("pagerViewIds")
                DetectionRules(
                    packageName = json.getString("package"),
                    pagerViewIds = (0 until ids.length()).map(ids::getString).toSet(),
                )
            }.associateBy { it.packageName }
    }
}
