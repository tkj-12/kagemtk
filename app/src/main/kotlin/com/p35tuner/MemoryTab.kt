package com.p35tuner

import android.app.Activity
import android.widget.ScrollView

/** Memori virtual (ZRAM, swap file, swappiness) dan pembersihan cache / Dalvik. */
class MemoryTab(private val act: Activity) {
    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }
    @Volatile private var working = false

    fun load() {
        act.bg {
            val out = if (Sh.level == Sh.Level.ROOT) Sh.su(act.asset("mem_status.sh")).out else ""
            act.ui { render(out) }
        }
    }

    private fun kv(text: String): Map<String, String> {
        val m = HashMap<String, String>()
        text.lines().forEach { if (it.contains("=")) m[it.substringBefore("=").trim()] = it.substringAfter("=").trim() }
        return m
    }

    private fun runScript(title: String, script: String, timeout: Long = 120) {
        if (working) { act.toast(tr("Masih memproses…", "Still working…")); return }
        working = true
        act.toast(tr("Memproses: ", "Working: ") + title + " …")
        act.bg {
            try {
                val r = Sh.run(script, true, timeout)
                act.ui {
                    act.dlg().setTitle(title)
                        .setMessage(r.out.ifBlank { tr("Selesai", "Done") }.takeLast(1500))
                        .setPositiveButton("OK", null).show()
                }
            } finally {
                working = false
            }
            load()
        }
    }

    private fun render(out: String) {
        box.removeAllViews()
        val root = Sh.level == Sh.Level.ROOT
        val secs = parseSections(out).toMap()

        val head = act.card(box, tr("Memori virtual", "Virtual memory"))
        head.addView(act.sub(tr(
            "GPU MediaTek memakai RAM bersama (tidak ada VRAM terpisah). Memori virtual dibuat lewat ZRAM (kompresi di RAM) dan swap file di penyimpanan.",
            "MediaTek GPUs share system RAM (there is no separate VRAM). Virtual memory comes from ZRAM (compressed RAM) and a swap file on storage."
        )))
        head.addTop(act.btn(tr("Muat ulang", "Reload"), BTN_TONAL) { load() }, 8)

        if (root) {
            val ram = act.card(box, tr("RAM & Swap", "RAM & Swap"))
            ram.addView(act.label(secs["RAM"].orEmpty() + "\n\n" + secs["SWAP AKTIF"].orEmpty(), 12f, mono = true))
            zramCard(secs["ZRAM"].orEmpty())
            swapFileCard(secs["SWAPFILE"].orEmpty())
            vmCard(kv(secs["VM"].orEmpty()))
        }
        cacheCard(root)
    }

    private fun zramCard(text: String) {
        val z = kv(text)
        val c = act.card(box, "ZRAM")
        if (!z.containsKey("disksize")) {
            c.addView(act.sub(text.ifBlank { tr("ZRAM tidak tersedia", "ZRAM not available") }))
            return
        }
        val curMb = (z["disksize"]?.toLongOrNull() ?: 0L) / 1048576L
        val algoRaw = z["algo"].orEmpty()
        val algos = algoRaw.replace("[", "").replace("]", "").split(Regex("\\s+")).filter { it.isNotEmpty() }
        val curAlgo = Regex("\\[(.+?)\\]").find(algoRaw)?.groupValues?.get(1)
        c.addView(act.label(
            tr("Sekarang: ", "Current: ") + (if (curMb == 0L) tr("nonaktif", "off") else "$curMb MB") +
                " · " + tr("algoritma ", "algorithm ") + (curAlgo ?: "?"), 13f
        ))

        val sizes = listOf(
            tr("Nonaktif", "Off") to 0L, "512 MB" to 512L, "1 GB" to 1024L, "1.5 GB" to 1536L,
            "2 GB" to 2048L, "3 GB" to 3072L, "4 GB" to 4096L
        )
        val sizeSp = act.spinner(sizes.map { it.first }, null)
        val si = sizes.indexOfFirst { it.second == curMb }
        sizeSp.setSelection(if (si < 0) 0 else si)
        c.addTop(act.sub(tr("Ukuran ZRAM", "ZRAM size")), 10)
        c.addView(sizeSp)

        val algoSp = act.spinner(algos, curAlgo)
        if (algos.isNotEmpty()) {
            c.addTop(act.sub(tr("Algoritma kompresi", "Compression algorithm")), 10)
            c.addView(algoSp)
        }
        c.addTop(act.btn(tr("Terapkan ZRAM", "Apply ZRAM")) {
            val mb = sizes[sizeSp.selectedItemPosition].second
            val algo = if (algos.isNotEmpty()) (algoSp.selectedItem as? String).orEmpty() else ""
            act.confirm(
                tr("Terapkan ZRAM", "Apply ZRAM"),
                tr("ZRAM akan di-reset dan dibuat ulang (${sizes[sizeSp.selectedItemPosition].first}). Perubahan hilang saat reboot.",
                    "ZRAM will be reset and recreated (${sizes[sizeSp.selectedItemPosition].first}). Lost on reboot.")
            ) {
                val s = act.asset("zram_apply.sh").replace("__BYTES__", (mb * 1048576L).toString()).replace("__ALGO__", algo)
                runScript("ZRAM", s)
            }
        }, 14)
    }

    private fun swapFileCard(text: String) {
        val c = act.card(box, tr("Swap file (memori virtual)", "Swap file (virtual memory)"))
        c.addView(act.label(text, 12f, mono = true, color = C.SUB))
        val sizes = listOf("256 MB" to 256, "512 MB" to 512, "1 GB" to 1024, "2 GB" to 2048, "3 GB" to 3072, "4 GB" to 4096)
        val sp = act.spinner(sizes.map { it.first }, "1 GB")
        c.addTop(act.sub(tr("Ukuran swap file (/data/kage_swap.img)", "Swap file size (/data/kage_swap.img)")), 10)
        c.addView(sp)
        c.addTop(act.hrow(
            act.btn(tr("Buat & aktifkan", "Create & enable")) {
                val mb = sizes[sp.selectedItemPosition].second
                act.confirm(
                    tr("Buat swap file", "Create swap file"),
                    tr("Menulis $mb MB ke /data, bisa memakan waktu beberapa menit dan memperberat penyimpanan. Pastikan ruang kosong cukup.",
                        "Writes $mb MB to /data; may take several minutes and wears storage. Make sure there is enough free space.")
                ) {
                    runScript("Swap file", act.asset("swap_create.sh").replace("__MB__", mb.toString()), 900)
                }
            },
            act.btn(tr("Hapus swap", "Remove swap"), BTN_DANGER) {
                runScript(tr("Hapus swap file", "Remove swap file"), act.asset("swap_remove.sh"))
            }
        ), 14)
    }

    private fun vmCard(vm: Map<String, String>) {
        val c = act.card(box, "Swappiness")
        val cur = vm["swappiness"] ?: "?"
        c.addView(act.sub(tr(
            "Nilai sekarang: $cur (makin tinggi, makin agresif memakai swap/ZRAM)",
            "Current: $cur (higher = swaps to ZRAM/swap more aggressively)"
        )))
        val opts = listOf("0", "10", "30", "60", "80", "100")
        val sp = act.spinner(opts, cur)
        c.addTop(sp, 8)
        c.addTop(act.btn(tr("Terapkan swappiness", "Apply swappiness")) {
            val v = opts[sp.selectedItemPosition]
            runScript("Swappiness", "echo $v > /proc/sys/vm/swappiness\ncat /proc/sys/vm/swappiness")
        }, 12)
    }

    private fun cacheCard(root: Boolean) {
        val c = act.card(box, tr("Cache & Dalvik / ART", "Cache & Dalvik / ART"))
        c.addView(act.sub(tr("Bersihkan cache aplikasi dan hasil kompilasi ART.", "Clean app caches and ART compilation output.")))
        c.addTop(act.btn(tr("Trim cache semua aplikasi", "Trim all app caches"), BTN_TONAL) {
            runScript("Trim cache", "pm trim-caches 999G 2>&1; echo done")
        }, 10)
        c.addTop(act.btn(tr("Reset kompilasi ART (semua app)", "Reset ART compilation (all apps)"), BTN_TONAL) {
            act.confirm(
                tr("Reset kompilasi ART", "Reset ART compilation"),
                tr("Hasil kompilasi semua app dihapus dan dikompilasi ulang saat idle. Bisa lama dan app terasa lebih lambat sementara.",
                    "Compiled code of all apps is removed and rebuilt while idle. Can take long and apps feel slower for a while.")
            ) {
                runScript("Reset ART", "cmd package compile --reset -a 2>&1; echo done", 900)
            }
        }, 8)
        if (root) {
            c.addTop(act.btn(tr("Bersihkan cache RAM (drop_caches)", "Clear RAM cache (drop_caches)"), BTN_TONAL) {
                runScript("Drop caches", "sync\necho 3 > /proc/sys/vm/drop_caches\necho done")
            }, 8)
            c.addTop(act.btn(tr("Hapus cache semua aplikasi", "Clear cache of all apps"), BTN_TONAL) {
                act.confirm(
                    tr("Hapus cache semua app", "Clear all app caches"),
                    tr("Isi folder cache & code_cache semua aplikasi dihapus. Data aplikasi tidak disentuh.", "The cache & code_cache folders of every app are emptied. App data is untouched.")
                ) { runScript(tr("Hapus cache app", "Clear app cache"), act.asset("clear_all_cache.sh"), 300) }
            }, 8)
            c.addTop(act.btn(tr("Hapus Dalvik-cache (lalu reboot)", "Delete Dalvik-cache (then reboot)"), BTN_DANGER) { dalvik() }, 8)
        }
    }

    private fun dalvik() {
        act.confirm(
            tr("Hapus Dalvik-cache", "Delete Dalvik-cache"),
            tr("Folder /data/dalvik-cache dikosongkan. Boot berikutnya LAMA (semua app dioptimasi ulang). Pastikan baterai cukup dan reboot segera setelah ini.",
                "/data/dalvik-cache will be emptied. The next boot is SLOW (all apps are re-optimized). Make sure the battery is sufficient and reboot right after.")
        ) {
            if (working) { act.toast(tr("Masih memproses…", "Still working…")); return@confirm }
            working = true
            act.bg {
                try {
                    val r = Sh.run(act.asset("dalvik_clear.sh"), true, 120)
                    act.ui {
                        act.dlg().setTitle("Dalvik-cache")
                            .setMessage(r.out.ifBlank { tr("Selesai", "Done") } + "\n\n" + tr("Reboot sekarang?", "Reboot now?"))
                            .setPositiveButton("Reboot") { _, _ -> act.bg { Sh.run("reboot", true, 20) } }
                            .setNegativeButton(tr("Nanti", "Later"), null).show()
                    }
                } finally {
                    working = false
                }
            }
        }
    }
}
