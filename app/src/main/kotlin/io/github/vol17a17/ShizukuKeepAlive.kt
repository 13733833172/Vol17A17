package io.github.vol17a17

import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Optional battery/background keep-alive through Shizuku. Shizuku's shell
 * identity is used for the same non-root commands a user would run with ADB:
 * add the app to the Doze whitelist and allow background app-ops.
 */
object ShizukuKeepAlive {
    const val REQUEST_CODE = 4701
    const val AUTO_ACCESSIBILITY_MAX_ATTEMPTS = 5
    const val AUTO_ACCESSIBILITY_RETRY_DELAY_MS = 200L
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (_: Throwable) {
        false
    }

    fun isRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun isAuthorized(): Boolean = try {
        isRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission() {
        if (!isRunning()) return
        try {
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (_: Throwable) {
        }
    }

    fun apply(context: Context): Boolean = applyCommands(context, enable = true)

    fun revert(context: Context): Boolean = applyCommands(context, enable = false)

    private fun applyCommands(context: Context, enable: Boolean): Boolean {
        if (!isAuthorized()) return false
        val pkg = context.packageName
        val sign = if (enable) "+" else "-"
        val mode = if (enable) "allow" else "default"
        val bucket = if (enable) "active" else "working_set"
        val commands = listOf(
            "cmd deviceidle whitelist $sign$pkg",
            "appops set $pkg RUN_IN_BACKGROUND $mode",
            "appops set $pkg RUN_ANY_IN_BACKGROUND $mode",
            "am set-standby-bucket $pkg $bucket",
        )
        return try {
            var ok = runCommand(commands.joinToString("; "))
            if (enable) {
                // Shizuku's shell identity can also enable our accessibility
                // service, sparing the user the Settings > Accessibility
                // detour. Existing enabled services are preserved.
                ok = ensureAccessibility(context) && ok
            }
            ok
        } catch (_: Throwable) {
            false
        }
    }

    private fun runCommand(command: String): Boolean {
        val (code, output) = runProcess(command)
        return code == 0 || output.isNotBlank()
    }


    fun isAccessibilityEnabled(context: Context): Boolean = try {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val full = "${context.packageName}/${VolumeAccessibilityService::class.java.name}"
        val short = "${context.packageName}/.${VolumeAccessibilityService::class.java.simpleName}"
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        var found = false
        while (splitter.hasNext()) {
            val item = splitter.next()
            if (item.equals(full, ignoreCase = true) || item.equals(short, ignoreCase = true)) {
                found = true
                break
            }
        }
        found
    } catch (_: Throwable) {
        false
    }

    /**
     * Enable our accessibility service through Shizuku when it is missing.
     * Retries at most 5 times, 200 ms apart, so slow settings-provider updates
     * can still take effect. Call from a background thread.
     */
    fun ensureAccessibility(context: Context): Boolean {
        if (!isAuthorized()) return false
        if (isAccessibilityEnabled(context)) return true
        var ok = false
        for (attempt in 0 until AUTO_ACCESSIBILITY_MAX_ATTEMPTS) {
            if (isAccessibilityEnabled(context)) return true
            ok = enableAccessibility(context) || ok
            if (attempt < AUTO_ACCESSIBILITY_MAX_ATTEMPTS - 1) {
                try {
                    Thread.sleep(AUTO_ACCESSIBILITY_RETRY_DELAY_MS)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
        return isAccessibilityEnabled(context) || ok
    }

    private fun enableAccessibility(context: Context): Boolean {
        val component =
            "${context.packageName}/${VolumeAccessibilityService::class.java.name}"
        val (_, current) = runProcess("settings get secure enabled_accessibility_services")
        val existing = current.trim()
            .takeUnless { it.isEmpty() || it == "null" }
            ?.split(':')
            ?.filter { it.isNotBlank() }
            ?.toMutableList()
            ?: mutableListOf()
        if (!existing.contains(component)) existing.add(component)
        val value = existing.joinToString(":")
        val quoted = "'" + value.replace("'", "'\\''") + "'"
        val (putCode, _) =
            runProcess("settings put secure enabled_accessibility_services $quoted")
        val (enabledCode, _) =
            runProcess("settings put secure accessibility_enabled 1")
        return putCode == 0 && enabledCode == 0
    }

    private fun runProcess(command: String): Pair<Int, String> {
        // Shizuku 13.1.5 kept newProcess private (deprecated for API 14), but
        // it remains the public shell bridge used by existing Shizuku clients.
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        )
        method.isAccessible = true
        val process = method.invoke(
            null,
            arrayOf("sh", "-c", command),
            null,
            null,
        ) as Process
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.errorStream.bufferedReader().use { it.readText() }
        val code = process.waitFor()
        return code to output
    }
}
