package app.unreel.detect

import android.content.res.AssetManager
import org.json.JSONArray
import org.json.JSONObject

data class DetectionRules(
    val packageName: String,
    val pagerViewIds: Set<String>,
    val reelsTabViewIds: Set<String>,
    val reelsTabDescriptions: Set<String>,
    val feedListViewIds: Set<String>,
    val feedReelViewIds: Set<String>,
) {
    companion object {
        private const val DIR = "rules"

        fun loadAll(assets: AssetManager): Map<String, DetectionRules> =
            assets.list(DIR).orEmpty().map { file ->
                val json = JSONObject(assets.open("$DIR/$file").bufferedReader().use { it.readText() })
                DetectionRules(
                    packageName = json.getString("package"),
                    pagerViewIds = json.strings("pagerViewIds"),
                    reelsTabViewIds = json.strings("reelsTabViewIds"),
                    reelsTabDescriptions = json.strings("reelsTabDescriptions"),
                    feedListViewIds = json.strings("feedListViewIds"),
                    feedReelViewIds = json.strings("feedReelViewIds"),
                )
            }.associateBy { it.packageName }

        private fun JSONObject.strings(key: String): Set<String> {
            val array = optJSONArray(key) ?: JSONArray()
            return (0 until array.length()).map(array::getString).toSet()
        }
    }
}
