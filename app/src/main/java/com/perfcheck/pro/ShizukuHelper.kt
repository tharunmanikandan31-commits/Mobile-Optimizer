package com.perfcheck.pro

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import rikka.shizuku.Shizuku

/** Thin wrapper around the Shizuku API: state, permission, and a bound privileged UserService. */
object ShizukuHelper {
    const val REQUEST_CODE = 4242
    private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    @Volatile private var service: IUserService? = null
    private var binding = false
    private val pending = ArrayDeque<() -> Unit>()

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            val s = IUserService.Stub.asInterface(binder)
            val jobs = synchronized(this@ShizukuHelper) {
                service = s
                binding = false
                val copy = pending.toList()
                pending.clear()
                copy
            }
            jobs.forEach { it() }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            synchronized(this@ShizukuHelper) {
                service = null
                binding = false
            }
        }
    }

    private fun args(ctx: Context) =
        Shizuku.UserServiceArgs(ComponentName(ctx.packageName, UserService::class.java.name))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

    fun isInstalled(ctx: Context): Boolean = try {
        ctx.packageManager.getPackageInfo(SHIZUKU_PKG, 0); true
    } catch (e: Exception) { false }

    /** notinstalled | notrunning | needperm | ready */
    fun state(ctx: Context): String {
        return try {
            if (!Shizuku.pingBinder()) {
                if (isInstalled(ctx)) "notrunning" else "notinstalled"
            } else if (Shizuku.isPreV11()) {
                "notrunning"
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                "ready"
            } else {
                "needperm"
            }
        } catch (t: Throwable) {
            if (isInstalled(ctx)) "notrunning" else "notinstalled"
        }
    }

    fun version(): Int = try { if (Shizuku.pingBinder()) Shizuku.getVersion() else -1 } catch (t: Throwable) { -1 }
    fun uid(): Int = try { if (Shizuku.pingBinder()) Shizuku.getUid() else -1 } catch (t: Throwable) { -1 }

    /** Returns true if the system permission dialog was triggered. */
    fun requestPermission(): Boolean {
        return try {
            if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true
            if (Shizuku.shouldShowRequestPermissionRationale()) return false // user chose "deny and don't ask again"
            Shizuku.requestPermission(REQUEST_CODE)
            true
        } catch (t: Throwable) { false }
    }

    fun openShizuku(ctx: Context) {
        val launch = ctx.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
        val i = launch ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (_: Exception) {}
    }

    /** Runs [command] through the privileged service. [done] is called on a background thread. */
    fun run(ctx: Context, command: String, done: (ok: Boolean, text: String) -> Unit) {
        val job: () -> Unit = {
            Thread {
                try {
                    val s = service ?: throw IllegalStateException("Shizuku service not connected")
                    val r = s.exec(command)
                    val ok = r.endsWith("[exit 0]")
                    done(ok, r.replace(Regex("\\n?\\[exit \\d+]$"), "").ifBlank { if (ok) "Done" else "Failed" })
                } catch (t: Throwable) {
                    done(false, t.message ?: "Unknown error")
                }
            }.start()
        }
        var startBind = false
        val connected = synchronized(this) {
            val c = service?.asBinder()?.pingBinder() == true
            if (!c) {
                pending.add(job)
                if (!binding) { binding = true; startBind = true }
            }
            c
        }
        if (connected) job()
        else if (startBind) {
            try { Shizuku.bindUserService(args(ctx), connection) }
            catch (t: Throwable) {
                synchronized(this) { binding = false; pending.clear() }
                done(false, t.message ?: "Could not start the Shizuku service")
            }
        }
    }

    fun unbind(ctx: Context) {
        try { if (service != null) Shizuku.unbindUserService(args(ctx), connection, true) } catch (_: Throwable) {}
        service = null
    }
}
