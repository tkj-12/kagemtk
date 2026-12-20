package com.p35tuner

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private class Tab(
        val title: String,
        val view: View,
        val need: Sh.Level?,
        val onShow: (() -> Unit)? = null,
        val onHide: (() -> Unit)? = null
    )

    private lateinit var info: InfoTab
    private lateinit var script: ScriptTab
    private lateinit var flash: FlashTab
    private lateinit var tabs: List<Tab>
    private lateinit var modeBtn: Button
    private lateinit var subTv: TextView
    private lateinit var nav: LinearLayout
    private lateinit var navScroll: HorizontalScrollView
    private val navItems = HashMap<Int, TextView>()
    private var current = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cfg.load(this)
        Crash.install(this)
        val prefs = Cfg.prefs(this)

        window.setBackgroundDrawable(ColorDrawable(C.BG))
        window.statusBarColor = C.BG
        window.navigationBarColor = C.CARD
        if (!Cfg.dark) {
            window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }

        Sh.mode = if (prefs.getString("mode", "root") == "shizuku") Sh.Mode.SHIZUKU else Sh.Mode.ROOT

        info = InfoTab(this)
        val cpu = CpuTab(this)
        val gpu = GpuTab(this)
        val thermal = ThermalTab(this)
        val mem = MemoryTab(this)
        val tools = ToolsTab(this)
        flash = FlashTab(this)
        val term = TerminalTab(this)
        script = ScriptTab(this)
        val deb = DebloatTab(this)
        val settings = SettingsTab(this)

        tabs = listOf(
            Tab("Home", info.view, null, { info.onShow() }, { info.onHide() }),
            Tab("CPU", cpu.view, Sh.Level.ROOT, { cpu.load() }),
            Tab("GPU", gpu.view, Sh.Level.ROOT, { gpu.load() }),
            Tab("Thermal", thermal.view, Sh.Level.ROOT, { thermal.onShow() }, { thermal.onHide() }),
            Tab(tr("Memori", "Memory"), mem.view, Sh.Level.SHELL, { mem.load() }),
            Tab(tr("Alat", "Tools"), tools.view, Sh.Level.SHELL, { tools.load() }),
            Tab("Flash", flash.view, Sh.Level.ROOT, { flash.load() }),
            Tab("Shell", term.view, Sh.Level.SHELL),
            Tab("Script", script.view, Sh.Level.SHELL),
            Tab("Debloat", deb.view, Sh.Level.SHELL, { deb.load() }),
            Tab(tr("Setelan", "Settings"), settings.view, null)
        )

        // Top app bar M3
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.kage_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = roundRect(C.CARD, 100, this@MainActivity)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        subTv = sub("MediaTek Kernel Manager")
        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(label("Kage MTK", 22f))
            addView(subTv)
        }
        modeBtn = btn(modeText(), BTN_TONAL) { pickMode() }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(C.BG)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addView(logo, LinearLayout.LayoutParams(dp(48), dp(48)))
            val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            tlp.leftMargin = dp(12)
            addView(titleBox, tlp)
            addView(modeBtn)
        }

        val frame = FrameLayout(this)
        tabs.forEach {
            frame.addView(it.view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        navScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(C.CARD)
            addView(nav)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(C.BG)
            addView(toolbar)
            addView(frame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(navScroll)
        }
        setContentView(root)
        rebuildNav()
        show(0)
        probe()
        detectSoc()

        // Pengaman: reset penghitung crash jika app hidup stabil 30 detik.
        Handler(Looper.getMainLooper()).postDelayed({ prefs.edit().putInt("crash_count", 0).apply() }, 30000)
        if (Cfg.safe) toast(tr("Mode aman aktif (app sempat crash berulang): animasi & auto-refresh dimatikan.", "Safe mode on (repeated crashes): animations & auto-refresh disabled."))
        Handler(Looper.getMainLooper()).post { showLastCrash() }
    }

    /** Deteksi chipset MediaTek (universal) lewat getprop tanpa root. */
    private fun detectSoc() {
        bg {
            val r = Sh.run(
                "getprop ro.board.platform\ngetprop ro.mediatek.platform\ngetprop ro.hardware\ngetprop ro.hardware.chipname\ngetprop ro.soc.model",
                false, 10
            )
            val s = Soc.detect(r.out)
            ui { subTv.text = s.title() }
        }
    }

    private fun showLastCrash() {
        val p = Cfg.prefs(this)
        val last = p.getString("last_crash", null) ?: return
        dlg().setTitle(tr("App sempat crash", "App crashed earlier"))
            .setMessage(last.take(1200))
            .setPositiveButton("OK") { _, _ -> p.edit().remove("last_crash").apply() }
            .setNeutralButton(tr("Salin", "Copy")) { _, _ ->
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("crash", last))
                p.edit().remove("last_crash").apply()
            }
            .show()
    }

    private fun modeText() = if (Sh.mode == Sh.Mode.SHIZUKU) "SHIZUKU" else "ROOT"

    /** Fitur hanya muncul jika aksesnya benar-benar ada. */
    private fun allowed(t: Tab): Boolean = when (t.need) {
        null -> true
        Sh.Level.SHELL -> Sh.level != Sh.Level.NONE
        Sh.Level.ROOT -> Sh.level == Sh.Level.ROOT
        else -> true
    }

    private fun probe() {
        bg {
            Sh.probe()
            ui {
                rebuildNav()
                show(if (allowed(tabs[current])) current else 0)
            }
        }
    }

    private fun rebuildNav() {
        nav.removeAllViews()
        navItems.clear()
        tabs.forEachIndexed { i, t ->
            if (!allowed(t)) return@forEachIndexed
            val tv = TextView(this).apply {
                text = t.title
                textSize = 12f
                gravity = Gravity.CENTER
                minWidth = dp(72)
                setPadding(dp(16), dp(10), dp(16), dp(10))
                setOnClickListener { show(i) }
            }
            navItems[i] = tv
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.setMargins(dp(3), 0, dp(3), 0)
            nav.addView(tv, lp)
        }
        info.updateHint()
    }

    private fun show(i0: Int) {
        val i = if (i0 in tabs.indices && allowed(tabs[i0])) i0 else 0
        val prev = current
        tabs[prev].onHide?.invoke()
        current = i
        tabs.forEachIndexed { idx, t -> t.view.visibility = if (idx == i) View.VISIBLE else View.GONE }
        for ((idx, t) in navItems) {
            val sel = idx == i
            t.setTextColor(if (sel) C.ON_SCONT else C.SUB)
            t.setTypeface(null, if (sel) Typeface.BOLD else Typeface.NORMAL)
            t.background = if (sel) roundRect(C.SCONT, 100, this) else null
        }
        navItems[i]?.let { tv -> navScroll.post { navScroll.smoothScrollTo(tv.left - dp(80), 0) } }
        if (i != prev) tabs[i].view.enter(0, if (i > prev) dp(24) else -dp(24))
        tabs[i].onShow?.invoke()
    }

    private fun pickMode() {
        val items = arrayOf("Root (su)", "Shizuku")
        dlg()
            .setTitle(tr("Mode eksekusi", "Execution mode"))
            .setSingleChoiceItems(items, if (Sh.mode == Sh.Mode.ROOT) 0 else 1) { d, which ->
                d.dismiss()
                if (which == 0) {
                    applyMode(Sh.Mode.ROOT)
                } else {
                    val st = Sh.shizukuState()
                    if (st == "OK") {
                        applyMode(Sh.Mode.SHIZUKU)
                    } else if (st == "NOPERM") {
                        try { Shizuku.requestPermission(100) } catch (_: Throwable) {}
                        toast(tr("Izinkan di dialog Shizuku, lalu pilih mode Shizuku lagi", "Allow in the Shizuku dialog, then pick Shizuku mode again"))
                    } else {
                        toast(st)
                    }
                }
            }
            .setNegativeButton(tr("Batal", "Cancel"), null)
            .show()
    }

    private fun applyMode(m: Sh.Mode) {
        Sh.mode = m
        Cfg.prefs(this).edit().putString("mode", if (m == Sh.Mode.SHIZUKU) "shizuku" else "root").apply()
        modeBtn.text = modeText()
        probe()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            ScriptTab.REQ -> script.onFile(uri)
            FlashTab.REQ -> flash.onFile(uri)
        }
    }

    override fun onPause() {
        super.onPause()
        info.onHide()
    }

    override fun onResume() {
        super.onResume()
        if (current == 0) info.onShow()
    }
}
