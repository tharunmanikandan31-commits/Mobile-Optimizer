package com.perfcheck.pro

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import org.json.JSONObject

/** Exposed to the web app as `window.Android`. Only data and whitelisted actions go through here. */
class NativeBridge(private val ctx: Context, private val web: WebView) {

    private fun js(code: String) = web.post { web.evaluateJavascript(code, null) }

    /** Called by MainActivity when the Shizuku state changes. */
    fun notifyShizukuChanged() = js("window.__shzState&&window.__shzState()")

    @JavascriptInterface
    fun info(): String {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val st = StatFs(Environment.getDataDirectory().path)
        val dm = ctx.resources.displayMetrics
        @Suppress("DEPRECATION")
        val hz = (ctx.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.refreshRate
        return JSONObject().apply {
            put("model", Build.MODEL)
            put("manufacturer", Build.MANUFACTURER)
            put("brand", Build.BRAND)
            put("device", Build.DEVICE)
            put("hardware", Build.HARDWARE)
            put("board", Build.BOARD)
            if (Build.VERSION.SDK_INT >= 31) put("soc", "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}")
            put("android", Build.VERSION.RELEASE)
            put("sdk", Build.VERSION.SDK_INT)
            put("securityPatch", Build.VERSION.SECURITY_PATCH)
            put("abis", Build.SUPPORTED_ABIS.joinToString(","))
            put("cores", Runtime.getRuntime().availableProcessors())
            put("ramTotalMb", mi.totalMem / 1048576)
            put("ramFreeMb", mi.availMem / 1048576)
            put("lowMemory", mi.lowMemory)
            put("storageTotalGb", Math.round(st.totalBytes / 1.0e9 * 10) / 10.0)
            put("storageFreeGb", Math.round(st.availableBytes / 1.0e9 * 10) / 10.0)
            put("widthPx", dm.widthPixels)
            put("heightPx", dm.heightPixels)
            put("densityDpi", dm.densityDpi)
            put("refreshHz", Math.round(hz))
            put("appVersion", BuildConfig.VERSION_NAME)
        }.toString()
    }

    @JavascriptInterface
    fun battery(): String {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        return JSONObject().apply {
            put("level", if (level >= 0) level.toDouble() / scale else JSONObject.NULL)
            put("charging", status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
            put("tempC", (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0)
            put("voltageMv", i?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0)
            put("health", i?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0) ?: 0)
        }.toString()
    }

    @JavascriptInterface
    fun shizuku(): String = JSONObject().apply {
        put("state", ShizukuHelper.state(ctx))
        put("version", ShizukuHelper.version())
        put("uid", ShizukuHelper.uid())
    }.toString()

    @JavascriptInterface
    fun shizukuRequest() {
        web.post {
            if (!ShizukuHelper.requestPermission()) {
                Toast.makeText(ctx, "Open Shizuku → Authorized apps → allow PerfCheck Pro", Toast.LENGTH_LONG).show()
                ShizukuHelper.openShizuku(ctx)
            }
        }
    }

    @JavascriptInterface
    fun shizukuOpen() = web.post { ShizukuHelper.openShizuku(ctx) }

    /** Runs one of the whitelisted actions; the answer comes back through window.__shz(id, ok, text). */
    @JavascriptInterface
    fun run(id: String) {
        val cmd = Commands.map[id]
        fun reply(ok: Boolean, text: String) =
            js("window.__shz&&window.__shz(${JSONObject.quote(id)},$ok,${JSONObject.quote(text)})")
        if (cmd == null) { reply(false, "Unknown action"); return }
        if (ShizukuHelper.state(ctx) != "ready") { reply(false, "Shizuku is not ready (start it and grant permission)"); return }
        ShizukuHelper.run(ctx, cmd) { ok, text -> reply(ok, text) }
    }

    @JavascriptInterface
    fun share(text: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        web.post { ctx.startActivity(Intent.createChooser(i, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    @JavascriptInterface fun backendUrl(): String = BuildConfig.BACKEND_URL
    @JavascriptInterface fun siteUrl(): String = BuildConfig.SITE_URL
    @JavascriptInterface fun version(): String = BuildConfig.VERSION_NAME
}
