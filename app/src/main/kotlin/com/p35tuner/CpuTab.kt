package com.p35tuner

import android.app.Activity
import android.widget.ScrollView

class CpuTab(private val act: Activity) {
    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }

    private class P(
        val path: String, val cpus: String, val freqs: List<Long>, val govs: List<String>,
        val gov: String, val min: Long, val max: Long, val cur: Long
    )

    private class Core(val name: String, val online: String, val mhz: Long)

    fun load() {
        act.bg {
            var paths = Sh.su("ls -d /sys/devices/system/cpu/cpufreq/policy* 2>/dev/null").out
                .lines().map { it.trim() }.filter { it.startsWith("/") }
            if (paths.isEmpty()) {
                paths = Sh.su("ls -d /sys/devices/system/cpu/cpu[0-9]*/cpufreq 2>/dev/null").out
                    .lines().map { it.trim() }.filter { it.startsWith("/") }
            }
            val list = paths.mapNotNull { readPolicy(it) }
            val cores = Sh.su(act.asset("cores.sh")).out.lines().mapNotNull { l ->
                val p = l.trim().split("|")
                if (p.size == 3 && p[0].startsWith("cpu")) Core(p[0], p[1], (p[2].toLongOrNull() ?: 0L) / 1000) else null
            }
            act.ui { render(list, cores) }
        }
    }

    private fun readPolicy(path: String): P? {
        val s = "P=$path\nfor f in related_cpus scaling_available_frequencies scaling_available_governors " +
            "scaling_governor scaling_min_freq scaling_max_freq scaling_cur_freq cpuinfo_min_freq cpuinfo_max_freq; " +
            "do echo \"\$f=\$(cat \$P/\$f 2>/dev/null)\"; done"
        val m = HashMap<String, String>()
        Sh.su(s).out.lines().forEach { if (it.contains("=")) m[it.substringBefore("=")] = it.substringAfter("=").trim() }
        var freqs = m["scaling_available_frequencies"].orEmpty().split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }.sorted()
        if (freqs.isEmpty()) {
            freqs = listOfNotNull(m["cpuinfo_min_freq"]?.toLongOrNull(), m["cpuinfo_max_freq"]?.toLongOrNull()).distinct().sorted()
        }
        if (freqs.isEmpty()) return null
        return P(
            path, m["related_cpus"].orEmpty(), freqs,
            m["scaling_available_governors"].orEmpty().split(Regex("\\s+")).filter { it.isNotEmpty() },
            m["scaling_governor"].orEmpty(),
            m["scaling_min_freq"]?.toLongOrNull() ?: freqs.first(),
            m["scaling_max_freq"]?.toLongOrNull() ?: freqs.last(),
            m["scaling_cur_freq"]?.toLongOrNull() ?: 0L
        )
    }

    private fun render(list: List<P>, cores: List<Core>) {
        box.removeAllViews()
        val head = act.card(box, tr("CPU · Frekuensi, Governor & Core", "CPU · Frequency, Governor & Cores"))
        head.addView(act.sub(tr(
            "Perubahan hilang saat reboot. Di MediaTek, PPM/thermal bisa menimpa batas frekuensi; jika nilai kembali sendiri, lihat tab Thermal.",
            "Changes are lost on reboot. On MediaTek, PPM/thermal may override frequency limits; if values revert, check the Thermal tab."
        )))
        if (list.isEmpty()) {
            head.addTop(act.label(tr("Node cpufreq tidak terbaca di kernel ini.", "cpufreq nodes not readable on this kernel."), 13f, color = C.DANGER), 6)
        }
        head.addTop(act.btn(tr("Muat ulang", "Reload"), BTN_TONAL) { load() }, 8)
        list.forEach { card(it) }
        if (cores.isNotEmpty()) coresCard(cores)
    }

    private fun applyPolicy(p: P, gov: String?, mn: Long, mx: Long) {
        // simpan nilai awal sekali (untuk tombol kembalikan)
        if (!Orig.m.containsKey(p.path)) Orig.m[p.path] = "${p.min}|${p.max}|${p.gov}"
        val lowest = p.freqs.first()
        act.bg {
            val s = "P=${p.path}\n" +
                "chmod 644 \$P/scaling_min_freq \$P/scaling_max_freq \$P/scaling_governor 2>/dev/null\n" +
                (if (!gov.isNullOrEmpty()) "echo $gov > \$P/scaling_governor\n" else "") +
                "echo $lowest > \$P/scaling_min_freq\n" +
                "echo $mx > \$P/scaling_max_freq\n" +
                "echo $mn > \$P/scaling_min_freq\n" +
                "echo \"\$(cat \$P/scaling_governor) \$(cat \$P/scaling_min_freq)-\$(cat \$P/scaling_max_freq)\""
            val r = Sh.su(s)
            act.toast(tr("Hasil: ", "Result: ") + r.out)
            load()
        }
    }

    private fun card(p: P) {
        val name = if (p.path.endsWith("/cpufreq")) p.path.removeSuffix("/cpufreq").substringAfterLast('/')
        else p.path.substringAfterLast('/')
        val c = act.card(box, "$name · CPU ${p.cpus}")
        c.addView(act.label("${p.cur / 1000} MHz", 24f, bold = true))
        c.addView(act.sub("governor ${p.gov} · ${tr("rentang", "range")} ${p.min / 1000}–${p.max / 1000} MHz"))

        val picker = FreqPicker(act, p.freqs, p.min, p.max, 1000L)
        c.addTop(picker.view, 10)
        val last = picker.lastIndex
        c.addTop(act.hrow(
            act.btn(tr("Hemat", "Eco"), BTN_TONAL) { picker.set(0, last / 2) },
            act.btn("Normal", BTN_TONAL) { picker.set(0, last) },
            act.btn("Max", BTN_TONAL) { picker.set(last, last) }
        ), 10)

        val govSpin = act.spinner(p.govs, p.gov)
        c.addTop(act.sub("Governor"), 10)
        c.addView(govSpin)

        c.addTop(act.btn(tr("Terapkan ke ", "Apply to ") + name) {
            applyPolicy(p, govSpin.selectedItem as? String, picker.min, picker.max)
        }, 14)

        val orig = Orig.m[p.path]
        if (orig != null) {
            c.addTop(act.btn(tr("Kembalikan nilai awal", "Restore original values"), BTN_TONAL) {
                val o = orig.split("|")
                if (o.size == 3) applyPolicy(p, o[2], o[0].toLongOrNull() ?: p.freqs.first(), o[1].toLongOrNull() ?: p.freqs.last())
            }, 8)
        }
    }

    private fun coresCard(cores: List<Core>) {
        val c = act.card(box, tr("Core CPU · online / offline", "CPU cores · online / offline"))
        c.addView(act.sub(tr(
            "Matikan core untuk hemat daya. CPU0 umumnya tidak bisa dimatikan, dan HPS/PPM MediaTek bisa menghidupkan core lagi.",
            "Turn cores off to save power. CPU0 usually cannot be turned off, and MediaTek HPS/PPM may bring cores back online."
        )))
        val onlineCount = cores.count { it.online == "1" || it.online == "na" }
        for (core in cores) {
            val state = when (core.online) {
                "1" -> "ON · ${core.mhz} MHz"
                "0" -> "OFF"
                else -> "ON " + tr("(tanpa kontrol)", "(no control)")
            }
            val sw = act.switchRow("${core.name.uppercase()}   $state", core.online != "0")
            sw.isEnabled = core.online != "na"
            sw.setOnCheckedChangeListener { _, checked ->
                if (!checked && onlineCount <= 1) {
                    act.toast(tr("Minimal satu core harus tetap aktif", "At least one core must stay online"))
                    load()
                } else {
                    toggleCore(core.name, checked)
                }
            }
            c.addTop(sw, 2)
        }
    }

    private fun toggleCore(name: String, on: Boolean) {
        act.bg {
            val f = "/sys/devices/system/cpu/$name/online"
            val s = "chmod 644 $f 2>/dev/null\necho ${if (on) 1 else 0} > $f\ncat $f"
            val r = Sh.su(s)
            val now = r.out.lines().lastOrNull()?.trim()
            val want = if (on) "1" else "0"
            if (now != want) act.toast("$name " + tr("menolak diubah oleh kernel (sekarang: ", "refused by the kernel (now: ") + (now ?: "?") + ")")
            else act.toast("$name ${if (on) "ON" else "OFF"}")
            load()
        }
    }
}
