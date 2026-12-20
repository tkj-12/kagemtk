package com.p35tuner

import android.app.Activity
import android.widget.ScrollView

class GpuTab(private val act: Activity) {
    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }

    fun load() {
        act.bg {
            val out = Sh.su(act.asset("gpu.sh")).out
            act.ui { render(out) }
        }
    }

    private fun render(out: String) {
        box.removeAllViews()

        val kv = HashMap<String, String>()
        val opp = mutableListOf<String>()
        val v2 = mutableListOf<String>()
        val ls = mutableListOf<String>()
        var sect = ""
        for (line in out.lines()) {
            when {
                line == "OPPDUMP_BEGIN" -> sect = "opp"
                line == "V2_BEGIN" -> sect = "v2"
                line == "LS_BEGIN" -> sect = "ls"
                line == "OPPDUMP_END" || line == "LS_END" || line == "V2_END" -> sect = ""
                sect == "opp" -> opp.add(line)
                sect == "v2" -> v2.add(line)
                sect == "ls" -> ls.add(line)
                line.contains("=") -> kv[line.substringBefore("=")] = line.substringAfter("=").trim()
            }
        }

        val dev = kv["DEVFREQ"].orEmpty()
        val freqs = kv["available_frequencies"].orEmpty().split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }.sorted()
        val oppF = opp.mapNotNull { Regex("freq\\s*=\\s*(\\d+)").find(it)?.groupValues?.get(1)?.toLongOrNull() }
            .distinct().sorted()

        val v2opp = v2.mapNotNull {
            val m = Regex("\\[\\s*(\\d+)\\s*\\].*?freq\\s*[:=]\\s*(\\d+)").find(it)
            if (m == null) null else Pair(m.groupValues[1].toInt(), m.groupValues[2].toLong())
        }
        when {
            dev.isNotEmpty() && freqs.isNotEmpty() -> devfreqUi(dev, kv, freqs)
            oppF.isNotEmpty() -> procUi(oppF, kv["CURPROC"].orEmpty())
            v2opp.isNotEmpty() -> v2Ui(v2opp, kv["V2CUR"].orEmpty())
            else -> {
                val c = act.card(box, "GPU")
                c.addView(act.label(tr(
                    "Node kontrol GPU standar tidak ditemukan di kernel ini. Node yang ada:",
                    "No standard GPU control node on this kernel. Existing nodes:"
                ), 13f))
                c.addTop(act.label(ls.joinToString("\n"), 11f, mono = true, color = C.SUB), 6)
            }
        }
        val c2 = act.card(box, null)
        c2.addView(act.btn(tr("Muat ulang", "Reload"), BTN_TONAL) { load() })
    }

    private fun applyDev(dev: String, freqs: List<Long>, g: String?, mn: Long, mx: Long, curMin: Long, curMax: Long, curGov: String) {
        if (!Orig.m.containsKey(dev)) Orig.m[dev] = "$curMin|$curMax|$curGov"
        val lowest = freqs.first()
        act.bg {
            val s = "D=$dev\n" +
                "chmod 644 \$D/min_freq \$D/max_freq \$D/governor 2>/dev/null\n" +
                (if (!g.isNullOrEmpty()) "echo $g > \$D/governor\n" else "") +
                "echo $lowest > \$D/min_freq\n" +
                "echo $mx > \$D/max_freq\n" +
                "echo $mn > \$D/min_freq\n" +
                "echo \"\$(cat \$D/governor) \$(cat \$D/min_freq)-\$(cat \$D/max_freq)\""
            act.toast(tr("Hasil: ", "Result: ") + Sh.su(s).out)
            load()
        }
    }

    private fun devfreqUi(dev: String, kv: Map<String, String>, freqs: List<Long>) {
        val cur = kv["cur_freq"]?.toLongOrNull() ?: 0L
        val gov = kv["governor"].orEmpty()
        val curMin = kv["min_freq"]?.toLongOrNull() ?: freqs.first()
        val curMax = kv["max_freq"]?.toLongOrNull() ?: freqs.last()
        val c = act.card(box, tr("GPU · Frekuensi & Governor", "GPU · Frequency & Governor"))
        c.addView(act.label("${cur / 1_000_000} MHz", 24f, bold = true))
        c.addView(act.sub("$dev · governor $gov"))
        val picker = FreqPicker(act, freqs, curMin, curMax, 1_000_000L)
        c.addTop(picker.view, 10)
        val last = picker.lastIndex
        c.addTop(act.hrow(
            act.btn(tr("Hemat", "Eco"), BTN_TONAL) { picker.set(0, last / 2) },
            act.btn("Normal", BTN_TONAL) { picker.set(0, last) },
            act.btn("Max", BTN_TONAL) { picker.set(last, last) }
        ), 10)
        val govs = kv["available_governors"].orEmpty().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val govSpin = act.spinner(govs, gov)
        if (govs.isNotEmpty()) {
            c.addTop(act.sub("Governor"), 10)
            c.addView(govSpin)
        }
        c.addTop(act.btn(tr("Terapkan GPU", "Apply GPU")) {
            applyDev(dev, freqs, govSpin.selectedItem as? String, picker.min, picker.max, curMin, curMax, gov)
        }, 14)
        val orig = Orig.m[dev]
        if (orig != null) {
            c.addTop(act.btn(tr("Kembalikan nilai awal", "Restore original values"), BTN_TONAL) {
                val o = orig.split("|")
                if (o.size == 3) applyDev(dev, freqs, o[2], o[0].toLongOrNull() ?: freqs.first(), o[1].toLongOrNull() ?: freqs.last(), curMin, curMax, gov)
            }, 8)
        }
    }

    private fun procUi(freqs: List<Long>, cur: String) {
        val node = "/proc/gpufreq/gpufreq_opp_freq"
        val c = act.card(box, "GPU · MediaTek gpufreq")
        c.addView(act.sub("Status: $cur"))
        val items = freqs.map { "${it / 1000} MHz  ($it)" }
        val sp = act.spinner(items, null)
        c.addTop(act.sub(tr("Kunci frekuensi GPU", "Lock GPU frequency")), 10)
        c.addView(sp)
        c.addTop(act.hrow(
            act.btn(tr("Kunci", "Lock")) {
                val f = freqs[sp.selectedItemPosition]
                act.bg { act.toast(tr("Hasil: ", "Result: ") + Sh.su("echo $f > $node; cat $node").out); load() }
            },
            act.btn(tr("Lepas kunci", "Unlock"), BTN_TONAL) {
                act.bg { act.toast(tr("Hasil: ", "Result: ") + Sh.su("echo 0 > $node; cat $node").out); load() }
            }
        ), 14)
    }

    /** Dimensity / gpufreq v2 (eksperimental): kunci OPP via index. */
    private fun v2Ui(opps: List<Pair<Int, Long>>, cur: String) {
        val node = "/proc/gpufreqv2/fix_target_opp_index"
        val c = act.card(box, "GPU · MediaTek gpufreq v2")
        c.addView(act.sub(tr("Eksperimental. Index terkunci: ", "Experimental. Locked index: ") + cur.ifBlank { "-" }))
        val items = opps.map { "OPP ${it.first} · ${it.second / 1000} MHz" }
        val sp = act.spinner(items, null)
        c.addTop(act.sub(tr("Kunci ke OPP", "Lock to OPP")), 10)
        c.addView(sp)
        c.addTop(act.hrow(
            act.btn(tr("Kunci", "Lock")) {
                val idx = opps[sp.selectedItemPosition].first
                act.bg { act.toast(tr("Hasil: ", "Result: ") + Sh.su("echo $idx > $node; cat $node").out); load() }
            },
            act.btn(tr("Lepas kunci", "Unlock"), BTN_TONAL) {
                act.bg { act.toast(tr("Hasil: ", "Result: ") + Sh.su("echo -1 > $node; cat $node").out); load() }
            }
        ), 14)
    }
}
