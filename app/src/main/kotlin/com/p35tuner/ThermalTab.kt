package com.p35tuner

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.widget.ScrollView

/** Kontrol thermal khusus MediaTek: PPM thermal policy + service thermal userspace. */
class ThermalTab(private val act: Activity) {
    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }
    private val handler = Handler(Looper.getMainLooper())

    private val stateTv = act.label(tr("Status: memuat…", "Status: loading…"), 15f, bold = true)
    private val tempTv = act.label("", 12f, mono = true)
    private val ppmTv = act.label("", 11f, mono = true, color = C.SUB)
    private val svcTv = act.label("", 12f, mono = true)
    private val limitSpin = act.spinner(listOf("70", "75", "80", "85", "90"), "80")

    @Volatile private var thermalOff = false
    @Volatile private var limit = 80
    @Volatile private var busy = false
    private var active = false

    private val loop: Runnable = object : Runnable {
        override fun run() {
            if (!active && !thermalOff) return
            tick()
            handler.postDelayed(this, 3000)
        }
    }

    init {
        val st = act.card(box, tr("Status thermal", "Thermal status"))
        st.addView(stateTv)
        st.addTop(act.btn("Refresh", BTN_TONAL) { tick() }, 8)

        val ctl = act.card(box, tr("Kontrol thermal MediaTek", "MediaTek thermal control"))
        ctl.addView(act.label(tr(
            "⚠ Mematikan thermal membuat CPU/GPU bisa sangat panas dan merusak baterai/layar. Proteksi hardware (shutdown darurat) tetap ada. Efek hilang saat reboot. App akan memulihkan thermal otomatis jika suhu mencapai batas di bawah, tetapi hanya selama proses app masih hidup.",
            "⚠ Turning thermal control off can make the CPU/GPU extremely hot and damage the battery/screen. Hardware protection (emergency shutdown) stays. The effect is lost on reboot. The app restores thermal automatically when the temperature reaches the limit below, but only while the app process is alive."
        ), 12f, color = C.WARN))
        ctl.addTop(act.sub(tr("Batas suhu auto-pulihkan (°C)", "Auto-restore temperature limit (°C)")), 8)
        ctl.addView(limitSpin)
        ctl.addTop(act.hrow(
            act.btn(tr("Nonaktifkan", "Disable"), BTN_DANGER) { confirmDisable() },
            act.btn(tr("Pulihkan", "Restore")) { restore() }
        ), 12)

        val t = act.card(box, tr("Suhu (°C)", "Temperature (°C)"))
        t.addView(tempTv)
        val p = act.card(box, "PPM policy")
        p.addView(ppmTv)
        val s = act.card(box, tr("Service thermal", "Thermal services"))
        s.addView(svcTv)
    }

    fun onShow() {
        active = true
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    fun onHide() {
        active = false
    }

    private fun confirmDisable() {
        act.dlg()
            .setTitle(tr("Nonaktifkan thermal?", "Disable thermal?"))
            .setMessage(tr(
                "Suhu bisa naik tinggi. Auto-pulihkan di ${limitSpin.selectedItem}°C. Lanjutkan?",
                "Temperature may rise a lot. Auto-restore at ${limitSpin.selectedItem}°C. Continue?"
            ))
            .setPositiveButton(tr("Nonaktifkan", "Disable")) { _, _ ->
                limit = (limitSpin.selectedItem as String).toInt()
                act.bg {
                    val r = Sh.su(act.asset("thermal_off.sh"))
                    thermalOff = true
                    act.toast(r.out.ifBlank { tr("Selesai", "Done") })
                    act.ui { handler.removeCallbacks(loop); handler.post(loop) }
                }
            }
            .setNegativeButton(tr("Batal", "Cancel"), null)
            .show()
    }

    private fun restore() {
        act.bg {
            val r = Sh.su(act.asset("thermal_on.sh"))
            thermalOff = false
            act.toast(r.out.ifBlank { tr("Thermal dipulihkan", "Thermal restored") })
            tick()
        }
    }

    private fun tick() {
        if (busy) return
        busy = true
        act.bg {
            try {
                val out = Sh.su(act.asset("thermal_status.sh")).out
                val secs = parseSections(out).toMap()
                val temps = secs["SUHU"].orEmpty()
                val ppm = secs["PPM"].orEmpty()
                val svc = secs["SERVICE"].orEmpty()
                val zones = secs["ZONES"].orEmpty()
                val re = Regex(":\\s*(-?\\d+)\\s*$")
                val maxT = temps.lines().mapNotNull { re.find(it)?.groupValues?.get(1)?.toIntOrNull() }
                    .filter { it in 10..150 }.maxOrNull() ?: 0
                val ppmOff = Regex("(?i)thermal[^\\n]*disabled").containsMatchIn(ppm)
                val svcOff = svc.lines().any { it.contains(": stopped") }
                val zonesOff = zones.lines().any { it.trim().endsWith("|disabled") }
                val off = ppmOff || svcOff || zonesOff
                thermalOff = off
                act.ui {
                    stateTv.text = if (off) tr("Thermal: DINONAKTIFKAN ⚠   (maks ${maxT}°C)", "Thermal: DISABLED ⚠   (max ${maxT}°C)")
                    else tr("Thermal: aktif (normal)   (maks ${maxT}°C)", "Thermal: active (normal)   (max ${maxT}°C)")
                    stateTv.setTextColor(if (off) C.WARN else C.OK)
                    tempTv.text = temps.ifBlank { tr("(tidak terbaca, perlu root)", "(unreadable, needs root)") }
                    ppmTv.text = ppm.ifBlank { "-" }
                    svcTv.text = svc.ifBlank { tr("(tidak ada service thermal terdeteksi)", "(no thermal service detected)") }
                }
                if (off && maxT >= limit) {
                    val r = Sh.su(act.asset("thermal_on.sh"))
                    thermalOff = false
                    act.toast(tr("Suhu ${maxT}°C ≥ batas ${limit}°C: thermal dipulihkan otomatis.\n", "Temp ${maxT}°C ≥ limit ${limit}°C: thermal restored automatically.\n") + r.out)
                }
            } finally {
                busy = false
            }
        }
    }
}
