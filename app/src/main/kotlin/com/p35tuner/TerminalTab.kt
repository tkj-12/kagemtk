package com.p35tuner

import android.app.Activity
import android.graphics.Typeface
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.ScrollView

class TerminalTab(private val act: Activity) {
    val view = act.vbox(12)
    private val out = act.label(
        tr("Terminal siap. Contoh: cat /proc/cpuinfo\nHindari perintah interaktif (pakai: top -n 1).\n\n",
            "Terminal ready. Example: cat /proc/cpuinfo\nAvoid interactive commands (use: top -n 1).\n\n"),
        12f, mono = true, color = C.CODE
    ).apply { setTextIsSelectable(true) }
    private val scroll = ScrollView(act).apply {
        addView(out)
        background = roundRect(C.TERM, 12, act, C.STROKE)
        setPadding(act.dp(12), act.dp(10), act.dp(12), act.dp(10))
    }
    private val input = act.input(tr("perintah shell…", "shell command…")).apply {
        typeface = Typeface.MONOSPACE
        imeOptions = EditorInfo.IME_ACTION_SEND
    }
    private val rootCb = act.checkbox(tr("Mode istimewa (Root/Shizuku)", "Privileged mode (Root/Shizuku)"), true)

    init {
        view.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val run = act.btn(tr("Jalankan", "Run")) { execute() }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.leftMargin = act.dp(8)
        row.addView(run, lp)
        view.addTop(row, 10)
        view.addTop(act.hrow(rootCb, act.btn(tr("Bersihkan", "Clear"), BTN_TONAL) { out.text = "" }), 6)
        input.setOnEditorActionListener { _, _, _ -> execute(); true }
    }

    private fun append(s: String) {
        out.append(s)
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun execute() {
        val cmd = input.text.toString()
        if (cmd.isBlank()) return
        act.guardRisky(cmd) {
            input.setText("")
            append("$ $cmd\n")
            val priv = rootCb.isChecked
            act.bg {
                val r = Sh.run(cmd, priv, 120)
                act.ui { append(r.out + "\n[exit ${r.code}]\n\n") }
            }
        }
    }
}
