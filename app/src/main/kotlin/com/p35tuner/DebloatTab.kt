package com.p35tuner

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class DebloatTab(private val act: Activity) {
    private class Row(
        val pkg: String, val label: String, val system: Boolean,
        val enabled: Boolean, val installed: Boolean, val icon: Drawable?
    )

    private class VH(val root: LinearLayout, val icon: ImageView, val name: TextView, val pkg: TextView, val cb: CheckBox)

    val view = act.vbox(12)
    private var all = listOf<Row>()
    private var shown = listOf<Row>()
    private val selected = linkedSetOf<String>()
    private var home = ""

    private val search = act.input(tr("Cari nama / package…", "Search name / package…"))
    private val sysCb = act.checkbox(tr("Tampilkan app sistem", "Show system apps"), true)
    private val countLbl = act.sub(tr("0 dipilih", "0 selected"))
    private val list = ListView(act)

    // Paket inti yang TIDAK boleh dinonaktifkan/dihapus lewat app ini (risiko bootloop / sinyal / UI mati).
    private val core = setOf(
        "android", "com.android.systemui", "com.android.settings", "com.android.phone",
        "com.android.server.telecom", "com.android.shell", "com.android.packageinstaller",
        "com.google.android.packageinstaller", "com.android.bluetooth", "com.android.nfc",
        "com.android.inputdevices", "com.android.keychain", "com.android.certinstaller",
        "com.android.se", "com.android.location.fused", "com.android.webview",
        "com.google.android.webview", "com.mediatek.ims", "com.mediatek.telephony",
        "com.mediatek.mtklogger"
    )

    private fun isProtected(p: String) =
        p == act.packageName || p == home || p in core || p.startsWith("com.android.providers.")

    private fun selCount() = "${selected.size} " + tr("dipilih", "selected")

    private fun makeRow(): VH {
        val icon = ImageView(act).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        val name = act.label("", 14f, bold = true)
        val pkg = act.label("", 11f, color = C.SUB)
        val col = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            addView(name)
            addView(pkg)
        }
        val cb = act.checkbox("").apply {
            isClickable = false
            isFocusable = false
        }
        val root = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(act.dp(12), act.dp(8), act.dp(8), act.dp(8))
            addView(icon, LinearLayout.LayoutParams(act.dp(42), act.dp(42)))
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            lp.leftMargin = act.dp(12)
            addView(col, lp)
            addView(cb)
        }
        val vh = VH(root, icon, name, pkg, cb)
        root.tag = vh
        return vh
    }

    private val adapter = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val vh = (convertView?.tag as? VH) ?: makeRow()
            val r = shown[position]
            val tag = when {
                !r.installed -> tr("  [DIHAPUS]", "  [REMOVED]")
                !r.enabled -> tr("  [NONAKTIF]", "  [DISABLED]")
                else -> ""
            }
            vh.icon.setImageDrawable(r.icon)
            vh.name.text = r.label + tag
            vh.name.setTextColor(if (!r.installed || !r.enabled) C.SUB else C.TEXT)
            vh.pkg.text = r.pkg + (if (r.system) tr("  • sistem", "  • system") else "")
            vh.cb.isChecked = r.pkg in selected
            return vh.root
        }
    }

    init {
        view.addView(search)
        view.addTop(sysCb, 4)
        view.addTop(act.hrow(
            act.btn(tr("Nonaktifkan", "Disable")) { doAction("disable") },
            act.btn(tr("Aktifkan", "Enable"), BTN_TONAL) { doAction("enable") }
        ), 4)
        view.addTop(act.hrow(
            act.btn(tr("Hapus (user 0)", "Remove (user 0)"), BTN_DANGER) { doAction("remove") },
            act.btn(tr("Pulihkan", "Restore"), BTN_TONAL) { doAction("restore") }
        ), 8)
        view.addTop(act.btn(tr("Hapus cache app terpilih (root)", "Clear cache of selected apps (root)"), BTN_TONAL) { doAction("cache") }, 8)
        view.addTop(act.hrow(
            countLbl,
            act.btn(tr("Reset pilihan", "Clear selection"), BTN_TONAL) {
                selected.clear()
                countLbl.text = selCount()
                adapter.notifyDataSetChanged()
            }
        ), 6)
        list.adapter = adapter
        list.divider = ColorDrawable(C.CARD2)
        list.dividerHeight = 1
        list.background = roundRect(C.CARD, 14, act, C.STROKE)
        list.setOnItemClickListener { _, _, pos, _ ->
            val r = shown[pos]
            if (!selected.add(r.pkg)) selected.remove(r.pkg)
            countLbl.text = selCount()
            adapter.notifyDataSetChanged()
        }
        view.addTop(list, 6)
        (list.layoutParams as LinearLayout.LayoutParams).apply { height = 0; weight = 1f }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = applyFilter()
        })
        sysCb.setOnCheckedChangeListener { _, _ -> applyFilter() }
    }

    fun load() {
        act.bg {
            val pm = act.packageManager
            home = pm.resolveActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY
            )?.activityInfo?.packageName ?: ""
            val rows = pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES).map { ai ->
                // mode aman: lewati ikon agar ringan
                val ic: Drawable? = if (Cfg.safe) null else try { pm.getApplicationIcon(ai) } catch (_: Throwable) { null }
                Row(
                    ai.packageName,
                    pm.getApplicationLabel(ai).toString(),
                    (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    ai.enabled,
                    (ai.flags and ApplicationInfo.FLAG_INSTALLED) != 0,
                    ic
                )
            }.sortedWith(compareBy({ it.system }, { it.label.lowercase() }))
            act.ui { all = rows; applyFilter() }
        }
    }

    private fun applyFilter() {
        val q = search.text.toString().trim().lowercase()
        shown = all.filter {
            (sysCb.isChecked || !it.system) &&
                (q.isEmpty() || it.pkg.lowercase().contains(q) || it.label.lowercase().contains(q))
        }
        countLbl.text = selCount()
        adapter.notifyDataSetChanged()
    }

    private fun doAction(kind: String) {
        val sel = selected.toList()
        if (sel.isEmpty()) { act.toast(tr("Pilih aplikasi dulu", "Select apps first")); return }
        if (kind == "cache" && Sh.level != Sh.Level.ROOT) {
            act.toast(tr("Hapus cache per app butuh akses root.", "Clearing per-app cache needs root access."))
            return
        }
        if (kind == "disable" || kind == "remove") {
            val bad = sel.filter { isProtected(it) }
            if (bad.isNotEmpty()) {
                act.toast(tr("Dilindungi (risiko bootloop/sinyal mati): ", "Protected (bootloop/no-signal risk): ") + bad.joinToString())
                return
            }
        }
        val title = when (kind) {
            "disable" -> tr("Nonaktifkan", "Disable")
            "enable" -> tr("Aktifkan", "Enable")
            "remove" -> tr("Hapus untuk user 0 (bisa dipulihkan)", "Remove for user 0 (restorable)")
            "cache" -> tr("Hapus cache", "Clear cache")
            else -> tr("Pulihkan", "Restore")
        }
        act.dlg()
            .setTitle(title)
            .setMessage("${sel.size} " + tr("paket:\n", "packages:\n") + sel.joinToString("\n"))
            .setPositiveButton(tr("Lanjut", "Continue")) { _, _ -> execute(kind, sel) }
            .setNegativeButton(tr("Batal", "Cancel"), null)
            .show()
    }

    private fun execute(kind: String, sel: List<String>) {
        act.bg {
            val sb = StringBuilder()
            for (p in sel) {
                val cmd = when (kind) {
                    "disable" -> "pm disable-user --user 0 $p"
                    "enable" -> "pm enable --user 0 $p"
                    "remove" -> "pm uninstall -k --user 0 $p"
                    "cache" -> "rm -rf /data/data/$p/cache/* /data/data/$p/code_cache/* /data/user_de/0/$p/cache/* /data/user_de/0/$p/code_cache/* /sdcard/Android/data/$p/cache/* 2>/dev/null; echo cache cleared"
                    else -> "cmd package install-existing --user 0 $p; pm enable --user 0 $p"
                }
                val res = Sh.su(cmd).out.lines().joinToString(" ").take(120)
                sb.append(p).append(": ").append(res).append('\n')
            }
            act.ui {
                selected.clear()
                act.dlg().setTitle(tr("Hasil", "Result")).setMessage(sb.toString())
                    .setPositiveButton("OK", null).show()
            }
            load()
        }
    }
}
