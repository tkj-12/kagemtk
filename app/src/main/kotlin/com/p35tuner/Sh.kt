package com.p35tuner

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

/** Menjalankan skrip shell lewat Root (su) atau Shizuku. Skrip dikirim lewat stdin. */
object Sh {
    enum class Mode { ROOT, SHIZUKU }

    enum class Level { NONE, SHELL, ROOT }

    @Volatile var mode = Mode.ROOT
    @Volatile var level = Level.NONE

    /** Cek tingkat akses nyata (uid) pada mode aktif. */
    fun probe(): Level {
        val r = run("id", true, 30)
        val uid = Regex("uid=(\\d+)").find(r.out)?.groupValues?.get(1)?.toIntOrNull()
        level = when (uid) {
            0 -> Level.ROOT
            2000 -> Level.SHELL
            else -> Level.NONE
        }
        return level
    }

    data class Result(val out: String, val code: Int)

    /** "OK", "NOPERM", atau pesan error. */
    fun shizukuState(): String = try {
        if (!Shizuku.pingBinder()) "Shizuku belum berjalan. Buka app Shizuku dan start dulu."
        else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) "NOPERM"
        else "OK"
    } catch (e: Throwable) {
        "Shizuku tidak tersedia: ${e.message}"
    }

    private fun shizukuProcess(): Process {
        val m = Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
        )
        m.isAccessible = true
        return m.invoke(null, arrayOf("sh"), null, null) as Process
    }

    /** privileged=true: pakai mode aktif (Root/Shizuku). false: shell biasa milik app. */
    fun run(script: String, privileged: Boolean = true, timeoutSec: Long = 60): Result {
        return try {
            val useShizuku = privileged && mode == Mode.SHIZUKU
            val p: Process = when {
                useShizuku -> shizukuProcess()
                privileged -> ProcessBuilder("su").redirectErrorStream(true).start()
                else -> ProcessBuilder("sh").redirectErrorStream(true).start()
            }
            val body = if (useShizuku) "exec 2>&1\n$script" else script
            val sb = StringBuilder()
            val reader = Thread {
                try {
                    p.inputStream.bufferedReader().forEachLine { l ->
                        synchronized(sb) { sb.append(l).append('\n') }
                    }
                } catch (_: Exception) {
                }
            }
            reader.start()
            p.outputStream.bufferedWriter().use { it.write(body); it.write("\nexit\n") }
            val done = p.waitFor(timeoutSec, TimeUnit.SECONDS)
            if (!done) p.destroy()
            reader.join(1500)
            val code = if (done) p.exitValue() else -2
            val text = synchronized(sb) { sb.toString().trimEnd() }
            Result(if (done) text else "$text\n[timeout ${timeoutSec}s]", code)
        } catch (e: Throwable) {
            Result("ERR: ${e.message ?: e.cause?.message}", -1)
        }
    }

    fun su(script: String): Result = run(script, true)
}
