package com.p35tuner

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.widget.ScrollView

/** Paket Google yang bisa dinonaktifkan / dihidupkan kembali. */
val GMS_PKGS = listOf(
    "com.google.android.gms" to "Google Play Services (GMS)",
    "com.google.android.gsf" to "Google Services Framework",
    "com.android.vending" to "Google Play Store"
)

/** Alat: nonaktifkan/aktifkan GMS dan ubah resolusi layar (dengan auto-revert). */
class ToolsTab(private val act: Activity) {
    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }
    private val handler = Handler(Looper.getMainLooper())

    fun load() {
        act.bg {
            val out = Sh.su(act.asset("tools_status.sh")).out
            act.ui { render(out) }
        }
    }

    private fun render(out: String) {
        box.removeAllViews()
        val secs = parseSections(out).toMap()
        val disabled = secs["DISABLED"].orEmpty().lines().map { it.removePrefix("package:").trim() }.toSet()
        val all = secs["ALL"].orEmpty().lines().map { it.removePrefix("package:").trim() }.toSet()
        gmsCard(disabled, all)
        displayCard(secs["SIZE"].orEmpty(), secs["DENSITY"].orEmpty())
    }

    // ---------------- GMS ----------------
    private fun setPkg(pkg: String, enable: Boolean) {
        act.bg {
            val cmd = if (enable) "pm enable $pkg" else "pm disable-user --user 0 $pkg"
            val r = Sh.su(cmd)
            act.toast("$pkg: " + r.out.lines().joinToString(" ").take(100))
            load()
        }
    }

    private fun gmsCard(disabled: Set<String>, all: Set<String>) {
        val c = act.card(box, tr("Google Mobile Services (GMS)", "Google Mobile Services (GMS)"))
        c.addView(act.sub(tr(
            "Mematikan GMS menghemat baterai/RAM, tetapi notifikasi push, login Google, Play Store, dan banyak app bisa berhenti bekerja. Bisa dihidupkan lagi kapan saja.",
            "Disabling GMS saves battery/RAM, but push notifications, Google sign-in, Play Store and many apps may stop working. You can enable it again anytime."
        )))
        for ((pkg, name) in GMS_PKGS) {
            if (pkg !in all && pkg !in disabled) {
                c.addTop(act.label("$name — " + tr("tidak terpasang", "not installed"), 13f, color = C.SUB), 6)
                continue
            }
            val sw = act.switchRow(name, pkg !in disabled)
            sw.setOnCheckedChangeListener { _, checked ->
                if (checked) {
                    setPkg(pkg, true)
                } else {
                    act.confirm(tr("Nonaktifkan $name?", "Disable $name?"),
                        tr("Fitur yang bergantung pada Google bisa berhenti bekerja. Lanjutkan?", "Google-dependent features may stop working. Continue?")) {
                        setPkg(pkg, false)
                    }
                    load() // kembalikan posisi saklar bila dibatalkan
                }
            }
            c.addTop(sw, 2)
        }
        c.addTop(act.hrow(
            act.btn(tr("Nonaktifkan semua", "Disable all"), BTN_DANGER) {
                act.confirm(tr("Nonaktifkan semua GMS?", "Disable all GMS?"),
                    tr("Play Services, GSF, dan Play Store akan dinonaktifkan.", "Play Services, GSF and Play Store will be disabled.")) {
                    act.bg {
                        GMS_PKGS.forEach { Sh.su("pm disable-user --user 0 ${it.first}") }
                        act.toast(tr("GMS dinonaktifkan", "GMS disabled"))
                        load()
                    }
                }
            },
            act.btn(tr("Aktifkan semua", "Enable all")) {
                act.bg {
                    GMS_PKGS.forEach { Sh.su("pm enable ${it.first}") }
                    act.toast(tr("GMS diaktifkan", "GMS enabled"))
                    load()
                }
            }
        ), 12)
    }

    // ---------------- Resolusi ----------------
    private fun displayCard(sizeTxt: String, densTxt: String) {
        val c = act.card(box, tr("Resolusi layar", "Screen resolution"))
        val phys = Regex("Physical size:\\s*(\\d+)x(\\d+)").find(sizeTxt)
        if (phys == null) {
            c.addView(act.sub(tr("Perintah wm tidak tersedia di perangkat ini.", "The wm command is not available on this device.")))
            return
        }
        val pw = phys.groupValues[1].toInt()
        val ph = phys.groupValues[2].toInt()
        val ovr = Regex("Override size:\\s*(\\d+)x(\\d+)").find(sizeTxt)
        val ow = ovr?.groupValues?.get(1)?.toInt() ?: pw
        val oh = ovr?.groupValues?.get(2)?.toInt() ?: ph
        val pd = Regex("Physical density:\\s*(\\d+)").find(densTxt)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val od = Regex("Override density:\\s*(\\d+)").find(densTxt)?.groupValues?.get(1)?.toIntOrNull() ?: pd

        c.addView(act.label("${ow}×${oh}" + (if (od > 0) " @ ${od}dpi" else ""), 22f, bold = true))
        c.addView(act.sub(tr("Fisik layar: ", "Panel: ") + "${pw}×${ph}" + (if (pd > 0) " @ ${pd}dpi" else "")))
        c.addView(act.sub(tr(
            "Pilihan dihitung dari resolusi asli layar HP ini. Makin kecil, makin buram tetapi GPU lebih ringan.",
            "Options are computed from this phone's native panel resolution. Smaller = blurrier but lighter on the GPU."
        )))

        val pcts = listOf(100, 90, 80, 75, 70, 60).filter { minOf(pw, ph) * it / 100 >= 480 }
        fun dims(pct: Int): Pair<Int, Int> = Pair((pw * pct / 100) / 2 * 2, (ph * pct / 100) / 2 * 2)
        val labels = pcts.map { pct ->
            val (w, h) = dims(pct)
            val note = when {
                pct == 100 -> tr(" (asli)", " (native)")
                pct <= 70 -> tr(" (buram)", " (blurry)")
                else -> ""
            }
            "${w}×${h} · $pct%$note"
        }
        val sp = act.spinner(labels, null)
        val curIdx = pcts.indexOfFirst { dims(it).first == ow }
        sp.setSelection(if (curIdx < 0) 0 else curIdx)
        c.addTop(act.sub(tr("Resolusi baru", "New resolution")), 10)
        c.addView(sp)
        val dpiCb = act.checkbox(tr("Sesuaikan DPI otomatis (ukuran UI tetap proporsional)", "Auto-adjust DPI (keeps UI size proportional)"), true)
        c.addTop(dpiCb, 6)
        c.addView(act.sub(tr(
            "Pengaman: setelah diterapkan ada hitung mundur 15 detik. Jika tidak dikonfirmasi, resolusi dikembalikan otomatis.",
            "Safety: after applying there is a 15 s countdown. If you don't confirm, the resolution is reverted automatically."
        )))

        c.addTop(act.hrow(
            act.btn(tr("Terapkan", "Apply")) {
                val pct = pcts[sp.selectedItemPosition]
                if (pct == 100) {
                    resetDisplay()
                } else {
                    val (w, h) = dims(pct)
                    val d = if (dpiCb.isChecked && pd > 0) pd * pct / 100 else 0
                    act.confirm(
                        tr("Ubah resolusi?", "Change resolution?"),
                        tr("Resolusi akan diubah ke ${w}×${h}. Konfirmasi dalam 15 detik atau akan dikembalikan.",
                            "Resolution will change to ${w}×${h}. Confirm within 15 s or it will revert.")
                    ) { applyDisplay(w, h, d) }
                }
            },
            act.btn(tr("Reset ke asli", "Reset to native"), BTN_TONAL) { resetDisplay() }
        ), 12)
    }

    private fun resetDisplay() {
        act.bg {
            Sh.su("wm size reset\nwm density reset")
            act.toast(tr("Resolusi dikembalikan", "Resolution restored"))
            load()
        }
    }

    private fun applyDisplay(w: Int, h: Int, d: Int) {
        act.bg {
            val s = act.asset("display_apply.sh")
                .replace("__W__", w.toString()).replace("__H__", h.toString()).replace("__D__", d.toString())
            val pid = Sh.run(s, true, 30).out.lines().lastOrNull()?.trim()?.toIntOrNull()
            if (pid == null) {
                // tanpa jaminan auto-revert -> batalkan demi keamanan
                Sh.su("wm size reset\nwm density reset")
                act.toast(tr("Pengaman auto-revert tidak bisa dipasang; perubahan dibatalkan.", "Could not set up the auto-revert safety; change cancelled."))
                load()
            } else {
                act.ui { keepDialog(pid) }
            }
        }
    }

    private fun keepDialog(pid: Int) {
        var left = 15
        fun msg() = tr("Pertahankan resolusi ini? Dikembalikan otomatis dalam $left detik.", "Keep this resolution? Reverting automatically in $left s.")
        val d = act.dlg()
            .setTitle(tr("Pertahankan resolusi?", "Keep resolution?"))
            .setMessage(msg())
            .setCancelable(false)
            .setPositiveButton(tr("Pertahankan", "Keep")) { _, _ ->
                act.bg { Sh.su("kill $pid 2>/dev/null"); load() }
            }
            .setNegativeButton(tr("Kembalikan", "Revert")) { _, _ -> revert(pid) }
            .create()
        d.show()
        val tick = object : Runnable {
            override fun run() {
                if (!d.isShowing) return
                left--
                if (left <= 0) {
                    d.dismiss()
                    revert(pid)
                } else {
                    d.setMessage(msg())
                    handler.postDelayed(this, 1000)
                }
            }
        }
        handler.postDelayed(tick, 1000)
    }

    private fun revert(pid: Int) {
        act.bg {
            Sh.su("kill $pid 2>/dev/null\nwm size reset\nwm density reset")
            act.toast(tr("Resolusi dikembalikan", "Resolution restored"))
            load()
        }
    }
}
