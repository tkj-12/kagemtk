package com.p35tuner

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.LinearLayout
import android.widget.ScrollView
import org.json.JSONObject

/** Menjalankan shell script (ketik / impor file / simpan) lewat Root atau Shizuku. */
class ScriptTab(private val act: Activity) {
    companion object {
        const val REQ = 4711
    }

    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }
    private val prefs = Cfg.prefs(act)

    private val editor = act.input("#!/system/bin/sh\necho hello", multiline = true)
    private val nameIn = act.input(tr("nama script", "script name"))
    private val savedBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
    private val out = act.label("", 12f, mono = true, color = C.CODE).apply { setTextIsSelectable(true) }

    init {
        val ed = act.card(box, tr("Editor script", "Script editor"))
        ed.addView(editor)
        ed.addTop(act.hrow(
            act.btn(tr("Jalankan", "Run")) { run() },
            act.btn(tr("Impor file", "Import file"), BTN_TONAL) { pickFile() },
            act.btn(tr("Bersihkan", "Clear"), BTN_TONAL) { editor.setText("") }
        ), 10)
        ed.addTop(act.sub(tr(
            "Dijalankan sebagai root/Shizuku sesuai mode di kanan atas. Maks 5 menit. Perintah berbahaya diminta konfirmasi.",
            "Runs as root/Shizuku depending on the mode at the top right. Max 5 minutes. Dangerous commands ask for confirmation."
        )), 8)

        val sv = act.card(box, tr("Script tersimpan", "Saved scripts"))
        sv.addView(nameIn)
        sv.addTop(act.btn(tr("Simpan script ini", "Save this script"), BTN_TONAL) { save() }, 8)
        sv.addTop(savedBox, 8)
        refreshSaved()

        val oc = act.card(box, "Output")
        oc.addView(out)
        oc.addTop(act.btn(tr("Bersihkan output", "Clear output"), BTN_TONAL) { out.text = "" }, 8)
    }

    private fun loadSaved(): JSONObject = try {
        JSONObject(prefs.getString("scripts", "{}") ?: "{}")
    } catch (_: Throwable) {
        JSONObject()
    }

    private fun refreshSaved() {
        savedBox.removeAllViews()
        val j = loadSaved()
        val names = mutableListOf<String>()
        val keys = j.keys()
        while (keys.hasNext()) names.add(keys.next())
        names.sort()
        if (names.isEmpty()) {
            savedBox.addView(act.sub(tr("Belum ada script tersimpan.", "No saved scripts yet.")))
            return
        }
        val sp = act.spinner(names, null)
        savedBox.addView(sp)
        savedBox.addTop(act.hrow(
            act.btn(tr("Muat", "Load"), BTN_TONAL) {
                val n = names[sp.selectedItemPosition]
                editor.setText(j.optString(n))
                nameIn.setText(n)
            },
            act.btn(tr("Hapus", "Delete"), BTN_DANGER) {
                val n = names[sp.selectedItemPosition]
                val cur = loadSaved()
                cur.remove(n)
                prefs.edit().putString("scripts", cur.toString()).apply()
                refreshSaved()
            }
        ), 8)
    }

    private fun save() {
        val n = nameIn.text.toString().trim()
        val s = editor.text.toString()
        if (n.isEmpty() || s.isBlank()) {
            act.toast(tr("Isi nama dan script dulu", "Enter a name and a script first"))
            return
        }
        val j = loadSaved()
        j.put(n, s)
        prefs.edit().putString("scripts", j.toString()).apply()
        refreshSaved()
        act.toast(tr("Tersimpan: ", "Saved: ") + n)
    }

    private fun pickFile() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        try {
            act.startActivityForResult(i, REQ)
        } catch (e: Throwable) {
            act.toast(tr("Pemilih file tidak tersedia", "File picker not available"))
        }
    }

    fun onFile(uri: Uri) {
        act.bg {
            val text = act.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text == null) {
                act.toast(tr("Gagal membaca file", "Could not read the file"))
            } else {
                act.ui { editor.setText(text.take(200_000)) }
            }
        }
    }

    private fun run() {
        val s = editor.text.toString()
        if (s.isBlank()) {
            act.toast(tr("Script kosong", "Script is empty"))
            return
        }
        act.guardRisky(s) { exec(s) }
    }

    private fun exec(s: String) {
        val modeName = if (Sh.mode == Sh.Mode.SHIZUKU) "Shizuku" else "Root"
        out.append("▶ " + tr("Menjalankan", "Running") + " ($modeName)…\n")
        act.bg {
            val r = Sh.run(s, true, 300)
            act.ui { out.append(r.out + "\n[exit ${r.code}]\n\n") }
        }
    }
}
