package com.p35tuner

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.ScrollView

class SettingsTab(private val act: Activity) {
    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }
    private val prefs = Cfg.prefs(act)

    init {
        // Bahasa
        val lc = act.card(box, tr("Bahasa", "Language"))
        val langSp = act.spinner(listOf("Bahasa Indonesia", "English"), if (Cfg.en) "English" else "Bahasa Indonesia")
        lc.addView(langSp)
        langSp.onItemSelectedListener = onPick {
            val en = langSp.selectedItemPosition == 1
            if (en != Cfg.en) {
                prefs.edit().putString("lang", if (en) "en" else "id").apply()
                act.recreate()
            }
        }

        // Tampilan: mode + gaya warna (Material You)
        val tc = act.card(box, tr("Tampilan", "Appearance"))
        tc.addView(act.sub(tr("Mode tema", "Theme mode")))
        val modes = listOf("system" to tr("Ikuti sistem", "Follow system"), "dark" to tr("Gelap", "Dark"), "light" to tr("Terang", "Light"))
        val curMode = prefs.getString("theme", "system") ?: "system"
        val modeSp = act.spinner(modes.map { it.second }, modes.firstOrNull { it.first == curMode }?.second)
        tc.addView(modeSp)
        modeSp.onItemSelectedListener = onPick {
            val k = modes[modeSp.selectedItemPosition].first
            if (k != curMode) {
                prefs.edit().putString("theme", k).apply()
                act.recreate()
            }
        }

        tc.addTop(act.sub(tr("Warna", "Color")), 12)
        val styles = listOf(
            "dynamic" to tr("Material You (warna wallpaper)", "Material You (wallpaper colors)"),
            "red" to tr("Merah Kage", "Kage red"),
            "blue" to tr("Biru", "Blue"),
            "green" to tr("Hijau", "Green"),
            "purple" to tr("Ungu", "Purple")
        )
        val curStyle = Cfg.style
        val styleSp = act.spinner(styles.map { it.second }, styles.firstOrNull { it.first == curStyle }?.second)
        tc.addView(styleSp)
        if (Build.VERSION.SDK_INT < 31) {
            tc.addTop(act.sub(tr(
                "Android < 12: warna dinamis wallpaper belum tersedia, Material You memakai Merah Kage.",
                "Android < 12: dynamic wallpaper colors are unavailable, Material You falls back to Kage red."
            )), 4)
        }
        styleSp.onItemSelectedListener = onPick {
            val k = styles[styleSp.selectedItemPosition].first
            if (k != curStyle) {
                prefs.edit().putString("style", k).apply()
                act.recreate()
            }
        }

        val animSw = act.switchRow(tr("Animasi", "Animations"), Cfg.anim && !Cfg.safe)
        animSw.setOnCheckedChangeListener { _, c ->
            Cfg.anim = c
            prefs.edit().putBoolean("anim", c).apply()
        }
        tc.addTop(animSw, 12)

        // Keamanan
        val sc = act.card(box, tr("Keamanan", "Safety"))
        val riskSw = act.switchRow(tr("Konfirmasi perintah berbahaya", "Confirm dangerous commands"), Cfg.confirmRisky)
        riskSw.setOnCheckedChangeListener { _, c ->
            Cfg.confirmRisky = c
            prefs.edit().putBoolean("confirm_risky", c).apply()
        }
        sc.addView(riskSw)
        sc.addTop(act.sub(tr(
            "Tombol di bawah mengembalikan pengaturan berisiko: thermal diaktifkan lagi (root), resolusi & DPI asli, dan GMS diaktifkan.",
            "The button below reverts risky settings: thermal re-enabled (root), native resolution & DPI, and GMS enabled."
        )), 6)
        sc.addTop(act.btn(tr("Pulihkan semua pengaturan berisiko", "Restore all risky settings")) { panicRestore() }, 8)

        val cc = act.card(box, tr("Laporan crash", "Crash report"))
        cc.addView(act.sub(tr(
            "Jika app crash berulang, mode aman aktif otomatis (animasi & auto-refresh dimatikan).",
            "If the app crashes repeatedly, safe mode turns on automatically (animations & auto-refresh off)."
        )))
        cc.addTop(act.hrow(
            act.btn(tr("Lihat", "View"), BTN_TONAL) { showCrash() },
            act.btn(tr("Hapus", "Clear"), BTN_TONAL) {
                prefs.edit().remove("last_crash").putInt("crash_count", 0).apply()
                act.toast(tr("Laporan dihapus", "Report cleared"))
            }
        ), 8)

        val ab = act.card(box, tr("Tentang", "About"))
        ab.addView(act.label("Kage MTK Kernel Manager", 15f, bold = true))
        ab.addView(act.sub("v4.0 · MediaTek (Helio / Dimensity)"))
        ab.addView(act.sub(tr("Perubahan frekuensi, core, thermal, ZRAM, dan swap hilang saat reboot.", "Frequency, core, thermal, ZRAM and swap changes are lost on reboot.")))
    }

    private fun showCrash() {
        val last = prefs.getString("last_crash", null)
        if (last == null) {
            act.toast(tr("Tidak ada laporan crash", "No crash report"))
            return
        }
        act.dlg().setTitle(tr("Laporan crash terakhir", "Last crash report"))
            .setMessage(last.take(1500))
            .setPositiveButton("OK", null)
            .setNeutralButton(tr("Salin", "Copy")) { _, _ ->
                val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("crash", last))
            }
            .show()
    }

    private fun panicRestore() {
        act.confirm(
            tr("Pulihkan semua?", "Restore everything?"),
            tr("Thermal diaktifkan lagi (jika root), resolusi/DPI dikembalikan, dan paket GMS diaktifkan.",
                "Thermal will be re-enabled (if root), resolution/DPI restored, and GMS packages enabled.")
        ) {
            act.bg {
                val s = StringBuilder()
                if (Sh.level == Sh.Level.ROOT) s.append(act.asset("thermal_on.sh")).append('\n')
                s.append("wm size reset\nwm density reset\n")
                for ((pkg, _) in GMS_PKGS) s.append("pm enable ").append(pkg).append('\n')
                val r = Sh.su(s.toString())
                act.toast(tr("Pemulihan selesai\n", "Restore done\n") + r.out.take(300))
            }
        }
    }
}
