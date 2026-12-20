package com.p35tuner

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ScrollView
import android.widget.TextView

class InfoTab(private val act: Activity) {
    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var busy = false
    private var active = false
    private val sections = LinkedHashMap<String, TextView>()
    private val statusTv = act.label(tr("Memuat…", "Loading…"), 14f, bold = true)
    private val auto = act.checkbox(tr("Auto refresh (2 dtk)", "Auto refresh (2 s)"))
    private val hintCard = act.card(box, tr("Fitur terkunci", "Features locked"))
    private val hintTv = act.label("", 13f, color = C.WARN)

    private val tick: Runnable = object : Runnable {
        override fun run() {
            if (active && auto.isChecked && !Cfg.safe) {
                refresh()
                handler.postDelayed(this, 2000)
            }
        }
    }

    init {
        hintCard.addView(hintTv)
        hintCard.visibility = View.GONE
        if (Cfg.safe) {
            val sc = act.card(box, tr("Mode aman", "Safe mode"))
            sc.addView(act.label(
                tr("App sempat crash berulang, jadi animasi dan auto-refresh dimatikan. Aktif kembali normal setelah app stabil 30 detik.",
                    "The app crashed repeatedly, so animations and auto-refresh are off. Back to normal once the app runs stably for 30 s."),
                13f, color = C.WARN
            ))
        }
        val st = act.card(box, "Status")
        st.addView(statusTv)
        st.addTop(auto, 4)
        st.addTop(act.btn("Refresh", BTN_TONAL) { refresh() }, 4)
        auto.setOnCheckedChangeListener { _, c ->
            handler.removeCallbacks(tick)
            if (c && active) handler.postDelayed(tick, 2000)
        }
    }

    private fun secTitle(t: String) = when (t) {
        "PERANGKAT" -> tr("PERANGKAT", "DEVICE")
        "SUHU" -> tr("SUHU", "TEMPERATURE")
        "MEMORI" -> tr("MEMORI", "MEMORY")
        "BATERAI" -> tr("BATERAI", "BATTERY")
        else -> t
    }

    /** Menjelaskan kenapa sebagian tab disembunyikan. */
    fun updateHint() {
        when (Sh.level) {
            Sh.Level.ROOT -> hintCard.visibility = View.GONE
            Sh.Level.SHELL -> {
                hintCard.visibility = View.VISIBLE
                hintTv.text = tr(
                    "Akses shell (Shizuku/ADB, uid 2000). Tab CPU, GPU, dan Thermal disembunyikan karena butuh root. Memori (sebagian), Alat, Shell, Script, dan Debloat tersedia. Start Shizuku lewat root untuk membuka semuanya.",
                    "Shell access (Shizuku/ADB, uid 2000). CPU, GPU and Thermal tabs are hidden because they need root. Memory (partly), Tools, Shell, Script and Debloat are available. Start Shizuku via root to unlock everything."
                )
            }
            Sh.Level.NONE -> {
                hintCard.visibility = View.VISIBLE
                hintTv.text = tr(
                    "Tidak ada akses Root/Shizuku, jadi fitur kernel disembunyikan. Beri izin root (Magisk/KernelSU) lalu pilih mode ROOT, atau jalankan Shizuku lalu pilih mode SHIZUKU.",
                    "No Root/Shizuku access, so kernel features are hidden. Grant root (Magisk/KernelSU) and pick ROOT mode, or start Shizuku and pick SHIZUKU mode."
                )
            }
        }
    }

    fun onShow() {
        active = true
        refresh()
        handler.removeCallbacks(tick)
        if (auto.isChecked) handler.postDelayed(tick, 2000)
    }

    fun onHide() {
        active = false
        handler.removeCallbacks(tick)
    }

    fun refresh() {
        if (busy) return
        busy = true
        act.bg {
            try {
                val script = act.asset("info.sh")
                var r = Sh.run(script, true)
                if (!r.out.contains("uid=")) r = Sh.run(script, false)
                val txt = r.out
                val uid = Regex("uid=(\\d+)").find(txt)?.groupValues?.get(1)?.toIntOrNull() ?: -1
                val soc0 = Soc.detect(txt)
                val modeName = if (Sh.mode == Sh.Mode.SHIZUKU) "Shizuku" else "Root (su)"
                val priv = when (uid) {
                    0 -> "uid=0 (root) ✔"
                    2000 -> "uid=2000 (shell)"
                    -1 -> tr("tidak ada akses ✖", "no access ✖")
                    else -> "uid=$uid " + tr("(tanpa root/Shizuku) ✖", "(no root/Shizuku) ✖")
                }
                val soc = soc0.title() + (if (soc0.code != null) " (" + soc0.code.uppercase() + ")" else "") + (if (soc0.isMtk) " ✔" else "")
                act.ui {
                    statusTv.text = tr("Mode  : ", "Mode  : ") + modeName + "\n" + tr("Akses : ", "Access: ") + priv + "\nSoC   : " + soc
                    updateHint()
                    for ((title, body) in parseSections(txt)) {
                        if (title == "ROOT") continue
                        val tv = sections.getOrPut(title) {
                            val c = act.card(box, secTitle(title))
                            val t = act.label("", 12f, mono = true)
                            c.addView(t)
                            t
                        }
                        tv.text = body
                    }
                }
            } finally {
                busy = false
            }
        }
    }
}
