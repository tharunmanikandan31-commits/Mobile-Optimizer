package com.perfcheck.pro

import kotlin.system.exitProcess

/**
 * Runs inside the Shizuku server process (uid 2000 "shell", or root).
 * Only the whitelisted commands from [Commands] are ever sent here by the app.
 */
class UserService() : IUserService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String {
        return try {
            val p = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
            val out = StringBuilder()
            p.inputStream.bufferedReader().use { r ->
                val buf = CharArray(4096)
                while (true) {
                    val n = r.read(buf)
                    if (n < 0) break
                    if (out.length < MAX_CHARS) out.append(buf, 0, n)
                }
            }
            val code = p.waitFor()
            out.toString().trim() + "\n[exit $code]"
        } catch (t: Throwable) {
            "error: ${t.message}\n[exit 255]"
        }
    }

    private companion object {
        const val MAX_CHARS = 16000
    }
}
