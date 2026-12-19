// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 Creative Workshop config store and resolver.

/*
 * 创意工坊（全局样式 Mod）的本地配置存储与元数据解析。
 *
 * 设计沿用 docs/CREATIVE-WORKSHOP-DRAFT.md：
 *  - 导入配置是全局 Mod；导入内容优先，缺失字段逐项回退内置 Android 17 默认值。
 *  - 当前已把解析结果接入 A17AppTheme、A17VolumeColors、VolumeCapsule、
 *    FullPanel 与模糊半径：颜色角色、surfaceEffect0/fallback、胶囊宽度/圆角、
 *    滑块宽度/高度、面板圆角、blur.enabled/radiusDp；缺失字段逐项回退 A17 默认。
 *  - 只在音量面板/预览的 Compose 组合时读取；设置壳仍由自身的主题设置控制。
 */

package io.github.vol17a17

import android.content.Context
import androidx.compose.ui.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Metadata of one imported workshop style config. Name and description are separate fields. */
data class WorkshopConfig(
    val id: String,
    val name: String,
    val description: String,
    val fileName: String,
    val importedAt: Long,
    val acceptedFields: Int,
    val rejectedFields: Int,
)

data class WorkshopImportResult(
    val imported: List<WorkshopConfig>,
    val failedFileNames: List<String>,
)

object WorkshopStore {
    private const val PREFS = "workshop"
    private const val KEY_INDEX = "index"
    private const val KEY_ACTIVE = "active"
    private const val DIR = "workshop"
    private const val MAX_BYTES = 512 * 1024

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun dir(context: Context): File =
        File(context.applicationContext.filesDir, DIR).apply { mkdirs() }

    private fun contentFile(context: Context, id: String): File = File(dir(context), "$id.json")

    fun load(context: Context): List<WorkshopConfig> {
        val raw = prefs(context).getString(KEY_INDEX, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    add(
                        WorkshopConfig(
                            id = id,
                            name = obj.optString("name").ifBlank { id },
                            description = obj.optString("description"),
                            fileName = obj.optString("fileName"),
                            importedAt = obj.optLong("importedAt"),
                            acceptedFields = obj.optInt("acceptedFields"),
                            rejectedFields = obj.optInt("rejectedFields"),
                        ),
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }


    /**
     * Create a fresh editable default config matching the app's built-in Android 17 defaults.
     * Colors are intentionally omitted so they keep following A17 dynamic color; blur is omitted
     * so the capsule keeps 23dp and the full panel keeps 30dp. Shape values equal the defaults.
     */
    fun createDefault(context: Context): WorkshopConfig {
        val obj = JSONObject()
            .put("id", "vol17-default-${UUID.randomUUID().toString().take(8)}")
            .put("name", "Android 17 默认")
            .put(
                "description",
                "与内置 A17 默认行为一致的默认配置：颜色跟随动态取色，形状使用默认值，模糊保持各面板默认半径。",
            )
            .put(
                "shape",
                JSONObject()
                    .put("capsuleWidthDp", 60)
                    .put("capsuleCornerRadiusDp", 30)
                    .put("sliderWidthDp", 40)
                    .put("sliderHeightDp", 254)
                    .put("panelCornerRadiusDp", 28),
            )
        return importText(context, "vol17-default.json", obj.toString(2))
    }

    fun activeId(context: Context): String = prefs(context).getString(KEY_ACTIVE, "") ?: ""

    fun setActive(context: Context, id: String?) {
        val file = id?.takeIf { it.isNotBlank() }?.let { contentFile(context, it) }
        val effective = if (file != null && file.isFile) id else ""
        prefs(context).edit().putString(KEY_ACTIVE, effective).apply()
    }


    /**
     * Save edits to an existing imported config while keeping its id, file name and import time.
     * Returns false when the JSON is invalid or the entry no longer exists. Invalid/unknown
     * token values are still preserved as-is and counted as rejected fields, matching import.
     */
    fun update(
        context: Context,
        id: String,
        name: String,
        description: String,
        jsonText: String,
    ): Boolean {
        if (jsonText.toByteArray().size > MAX_BYTES) return false
        val obj = try {
            JSONObject(jsonText)
        } catch (_: Throwable) {
            return false
        }
        val existing = load(context).firstOrNull { it.id == id } ?: return false
        obj.put("id", id)
        obj.put("name", name)
        obj.put("description", description)
        val analysis = WorkshopStyleResolver.analyze(obj)
        val updated = existing.copy(
            name = name.ifBlank { existing.name },
            description = description,
            acceptedFields = analysis.accepted,
            rejectedFields = analysis.rejected,
        )
        contentFile(context, id).writeText(obj.toString(2))
        saveIndex(context, load(context).map { if (it.id == id) updated else it })
        return true
    }

    fun delete(context: Context, id: String) {
        contentFile(context, id).delete()
        val remaining = load(context).filterNot { it.id == id }
        saveIndex(context, remaining)
        if (activeId(context) == id) setActive(context, null)
    }

    fun readConfigText(context: Context, id: String): String? {
        val file = contentFile(context, id)
        return if (file.isFile) runCatching { file.readText() }.getOrNull() else null
    }

    private fun saveIndex(context: Context, configs: List<WorkshopConfig>) {
        val array = JSONArray()
        configs.forEach { c ->
            array.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("description", c.description)
                    .put("fileName", c.fileName)
                    .put("importedAt", c.importedAt)
                    .put("acceptedFields", c.acceptedFields)
                    .put("rejectedFields", c.rejectedFields),
            )
        }
        prefs(context).edit().putString(KEY_INDEX, array.toString()).apply()
    }

    /** Parse one JSON style config and store it (replacing an entry with the same id). */
    private fun importText(context: Context, fileName: String, text: String): WorkshopConfig {
        require(text.toByteArray().size <= MAX_BYTES) { "config too large" }
        val obj = try {
            JSONObject(text)
        } catch (e: Throwable) {
            throw IllegalArgumentException("invalid json", e)
        }
        val baseName = fileName.substringBeforeLast('.', fileName).ifBlank { "style" }
        val rawId = obj.optString("id").trim().ifBlank { baseName }
        val id = rawId.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank {
            UUID.randomUUID().toString()
        }
        val name = obj.optString("name").trim().ifBlank { baseName }
        val description = obj.optString("description").trim()
        val analysis = WorkshopStyleResolver.analyze(obj)
        val config = WorkshopConfig(
            id = id,
            name = name,
            description = description,
            fileName = fileName,
            importedAt = System.currentTimeMillis(),
            acceptedFields = analysis.accepted,
            rejectedFields = analysis.rejected,
        )
        contentFile(context, id).writeText(text)
        val remaining = load(context).filterNot { it.id == id }
        saveIndex(context, remaining + config)
        return config
    }

    private fun displayName(context: Context, uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) {
                            val value = cursor.getString(index)
                            if (!value.isNullOrBlank()) return value
                        }
                    }
                }
        } catch (_: Throwable) {
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "style.json"
    }

    /**
     * Import every selected document. A bad file does not abort the rest of the batch,
     * matching the workshop rule "never discard a whole package because of one bad field".
     * Blocking file I/O: call from a background thread.
     */
    fun importUris(context: Context, uris: List<Uri>): WorkshopImportResult {
        val imported = mutableListOf<WorkshopConfig>()
        val failed = mutableListOf<String>()
        uris.forEach { uri ->
            val fileName = displayName(context, uri)
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(MAX_BYTES + 1)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer, total, buffer.size - total)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_BYTES) throw IllegalArgumentException("config too large")
                    }
                    buffer.copyOf(total)
                } ?: throw IllegalArgumentException("cannot open file")
                val text = bytes.toString(Charsets.UTF_8)
                imported += importText(context, fileName, text)
            } catch (_: Throwable) {
                failed += fileName
            }
        }
        return WorkshopImportResult(imported, failed)
    }
}


/** Parsed active workshop overrides, ready for theme/render code. */
data class ActiveWorkshopStyle(
    val lightColors: Map<String, Color>,
    val darkColors: Map<String, Color>,
    val shapes: Map<String, Float>,
    val blurEnabled: Boolean?,
    val blurRadiusDp: Float?,
) {
    fun color(dark: Boolean, role: String): Color? =
        (if (dark) darkColors else lightColors)[role]
}

/**
 * Validates and resolves workshop style overrides against a whitelist.
 *
 * Recognised tokens:
 *  - light / dark: Material and A17 color roles as "#RRGGBB" or "#AARRGGBB"
 *  - shape: capsuleWidthDp, capsuleCornerRadiusDp, sliderWidthDp, sliderHeightDp,
 *    panelCornerRadiusDp
 *  - blur: enabled (bool), radiusDp (0..64)
 *
 * Missing or invalid fields are reported as fallback to the built-in Android 17 defaults.
 */
object WorkshopStyleResolver {
    data class Analysis(
        val accepted: Int,
        val rejected: Int,
        val overrides: Map<String, String>,
    )

    private val colorRoles = setOf(
        "primary", "onPrimary", "primaryContainer", "onPrimaryContainer",
        "inversePrimary", "secondary", "onSecondary", "secondaryContainer",
        "onSecondaryContainer", "tertiary", "onTertiary", "tertiaryContainer",
        "onTertiaryContainer", "background", "onBackground", "surface", "onSurface",
        "surfaceVariant", "onSurfaceVariant", "surfaceTint", "inverseSurface",
        "inverseOnSurface", "error", "onError", "errorContainer", "onErrorContainer",
        "outline", "outlineVariant", "scrim", "surfaceBright", "surfaceDim",
        "surfaceContainer", "surfaceContainerHigh", "surfaceContainerHighest",
        "surfaceContainerLow", "surfaceContainerLowest",
        "surfaceEffect0", "surfaceEffect0Fallback",
    )

    private val shapeRanges = mapOf(
        "capsuleWidthDp" to 24f..160f,
        "capsuleCornerRadiusDp" to 0f..64f,
        "sliderWidthDp" to 16f..160f,
        "sliderHeightDp" to 80f..640f,
        "panelCornerRadiusDp" to 0f..64f,
    )

    private val hexColor = Regex("^#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

    fun analyze(obj: JSONObject): Analysis {
        var accepted = 0
        var rejected = 0
        val overrides = linkedMapOf<String, String>()

        for (mode in listOf("light", "dark")) {
            val section = obj.optJSONObject(mode) ?: continue
            val keys = section.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key !in colorRoles) continue
                val value = section.opt(key)
                val text = when (value) {
                    is String -> value.trim()
                    is Number -> "#%08X".format(value.toLong() and 0xFFFFFFFFL)
                    else -> null
                }
                if (text != null && hexColor.matches(text)) {
                    accepted++
                    overrides["$mode.$key"] = text
                } else {
                    rejected++
                }
            }
        }

        obj.optJSONObject("shape")?.let { section ->
            val keys = section.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val range = shapeRanges[key] ?: continue
                val number = (section.opt(key) as? Number)?.toFloat()
                if (number != null && number in range) {
                    accepted++
                    overrides["shape.$key"] = number.toString()
                } else {
                    rejected++
                }
            }
        }

        obj.optJSONObject("blur")?.let { section ->
            val keys = section.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                when (key) {
                    "enabled" -> {
                        val value = section.opt(key)
                        if (value is Boolean) {
                            accepted++
                            overrides["blur.enabled"] = value.toString()
                        } else {
                            rejected++
                        }
                    }
                    "radiusDp" -> {
                        val number = (section.opt(key) as? Number)?.toFloat()
                        if (number != null && number in 0f..64f) {
                            accepted++
                            overrides["blur.radiusDp"] = number.toString()
                        } else {
                            rejected++
                        }
                    }
                }
            }
        }

        return Analysis(accepted = accepted, rejected = rejected, overrides = overrides)
    }

    /**
     * Resolve the active imported config. Returns null when there is no readable config,
     * in which case the built-in Android 17 defaults apply to every token.
     */
    fun resolve(context: Context, activeId: String): Analysis? {
        if (activeId.isBlank()) return null
        val text = WorkshopStore.readConfigText(context, activeId) ?: return null
        return runCatching { analyze(JSONObject(text)) }.getOrNull()
    }
    /**
     * Parse the currently active config into renderable values. No active or unreadable config
     * returns null, so callers keep every built-in Android 17 default.
     */
    fun activeStyle(context: Context): ActiveWorkshopStyle? {
        val analysis = resolve(context, WorkshopStore.activeId(context)) ?: return null
        val light = linkedMapOf<String, Color>()
        val dark = linkedMapOf<String, Color>()
        val shapes = linkedMapOf<String, Float>()
        var blurEnabled: Boolean? = null
        var blurRadiusDp: Float? = null
        for ((key, value) in analysis.overrides) {
            when {
                key.startsWith("light.") -> parseWorkshopColor(value)?.let {
                    light[key.removePrefix("light.")] = it
                }
                key.startsWith("dark.") -> parseWorkshopColor(value)?.let {
                    dark[key.removePrefix("dark.")] = it
                }
                key.startsWith("shape.") -> value.toFloatOrNull()?.let {
                    shapes[key.removePrefix("shape.")] = it
                }
                key == "blur.enabled" -> blurEnabled = value.toBooleanStrictOrNull()
                key == "blur.radiusDp" -> blurRadiusDp = value.toFloatOrNull()
            }
        }
        return ActiveWorkshopStyle(light, dark, shapes, blurEnabled, blurRadiusDp)
    }

    private fun parseWorkshopColor(value: String): Color? = try {
        Color(android.graphics.Color.parseColor(value))
    } catch (_: Throwable) {
        null
    }

}
