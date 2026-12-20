package com.p35tuner

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Locale

/** Pengaturan global (bahasa, tema, gaya warna, animasi, mode aman). */
object Cfg {
    @Volatile var en = false
    @Volatile var dark = true
    @Volatile var style = "red"
    @Volatile var anim = true
    @Volatile var confirmRisky = true
    @Volatile var safe = false

    fun prefs(ctx: Context) = ctx.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun load(ctx: Context) {
        val p = prefs(ctx)
        val l = Locale.getDefault().language
        val defLang = if (l == "id" || l == "in") "id" else "en"
        en = p.getString("lang", defLang) == "en"
        val sysDark = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        dark = when (p.getString("theme", "system")) {
            "dark" -> true
            "light" -> false
            else -> sysDark
        }
        style = p.getString("style", if (Build.VERSION.SDK_INT >= 31) "dynamic" else "red") ?: "red"
        anim = p.getBoolean("anim", true)
        confirmRisky = p.getBoolean("confirm_risky", true)
        safe = p.getInt("crash_count", 0) >= 2
        if (safe) anim = false
        C.apply(ctx, dark, style)
    }
}

/** Terjemahan: tr("Indonesia", "English"). */
fun tr(id: String, en: String): String = if (Cfg.en) en else id

/** Nilai awal CPU/GPU sebelum diubah (untuk tombol kembalikan), hanya selama sesi. */
object Orig {
    val m = HashMap<String, String>()
}

/** Menyimpan laporan crash; 2x crash berturut-turut -> mode aman di peluncuran berikutnya. */
object Crash {
    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                val p = Cfg.prefs(app)
                p.edit().putString("last_crash", sw.toString().take(6000))
                    .putInt("crash_count", p.getInt("crash_count", 0) + 1).commit()
            } catch (_: Throwable) {
            }
            prev?.uncaughtException(t, e)
        }
    }
}

/** Deteksi perintah berbahaya untuk dikonfirmasi dulu. */
object Safety {
    private val pats = listOf(
        Regex("""rm\s+(-\S+\s+)*(/|/\*|/system|/system/\*|/vendor|/vendor/\*|/data|/data/\*|/sdcard|/sdcard/\*)(\s|\z)"""),
        Regex("""dd\s+.*of=/dev/(block|mmcblk|sd)"""),
        Regex("""\bmkfs"""),
        Regex(""">\s*/dev/(block|mmcblk|sd)"""),
        Regex("""\b(wipe|format)\s+(/data|/system|userdata)"""),
        Regex("""fastboot|reboot\s+(bootloader|recovery|edl)""")
    )

    fun risky(cmd: String): Boolean = pats.any { it.containsMatchIn(cmd) }
}
