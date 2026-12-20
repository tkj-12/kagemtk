package com.p35tuner

import android.app.Activity
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Flash file .img ke partisi (mirip "fastboot flash" tetapi dari dalam HP, butuh root).
 * Pengaman: daftar partisi aman (whitelist), backup otomatis, cek ukuran & sparse, verifikasi md5, rollback otomatis.
 */
class FlashTab(private val act: Activity) {
    companion object {
        const val REQ = 4712
    }

    private val box = act.vbox()
    val view = ScrollView(act).apply { addView(box) }

    private var imgPath = ""
    private var partDir = ""
    private var slot = ""
    private var battery = 100
    @Volatile private var working = false

    private val fileTv = act.label(tr("Belum ada file dipilih", "No file selected"), 13f, color = C.SUB)
    private val pathIn = act.input("/sdcard/boot.img")
    private val partBox = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL }
    private var partSp: Spinner? = null
    private val agree = act.checkbox(
        tr("Saya paham risiko flash partisi (bisa bootloop/brick)", "I understand the risks of flashing partitions (bootloop/brick)")
    )
    private val log = act.label("", 12f, mono = true, color = C.CODE).apply { setTextIsSelectable(true) }

    init {
        val w = act.card(box, tr("Flash image (root)", "Flash image (root)"))
        w.addView(act.label(tr(
            "Menulis file .img ke partisi lewat dd (seperti fastboot flash, tetapi langsung dari HP). Hanya partisi aman yang ditampilkan: boot, init_boot, vendor_boot, recovery, vbmeta*, dtbo, logo. Preloader/lk/modem tidak bisa diflash dari sini.",
            "Writes a .img file to a partition with dd (like fastboot flash, but directly from the phone). Only safe partitions are listed: boot, init_boot, vendor_boot, recovery, vbmeta*, dtbo, logo. Preloader/lk/modem cannot be flashed here."
        ), 13f))
        w.addTop(act.label(tr(
            "⚠ Image yang salah/tidak cocok bisa menyebabkan bootloop. Backup partisi dibuat otomatis ke /sdcard/KageMTK/backup, dan flash dibatalkan (rollback) jika verifikasi gagal. Image format sparse tidak didukung.",
            "⚠ A wrong/incompatible image can cause a bootloop. The partition is backed up automatically to /sdcard/KageMTK/backup, and the flash is rolled back if verification fails. Sparse images are not supported."
        ), 12f, color = C.WARN), 8)

        val f = act.card(box, tr("File image", "Image file"))
        f.addView(fileTv)
        f.addTop(act.btn(tr("Pilih file .img", "Choose .img file")) { pick() }, 10)
        f.addTop(act.sub(tr("atau tulis path manual (dibaca oleh root):", "or type a path manually (read by root):")), 10)
        f.addView(pathIn)
        f.addTop(act.btn(tr("Pakai path ini", "Use this path"), BTN_TONAL) { usePath() }, 8)

        val p = act.card(box, tr("Partisi tujuan", "Target partition"))
        p.addView(partBox)

        val a = act.card(box, tr("Eksekusi", "Execute"))
        a.addView(agree)
        a.addTop(act.hrow(
            act.btn("Flash", BTN_DANGER) { doFlash() },
            act.btn(tr("Backup partisi", "Backup partition"), BTN_TONAL) { doBackup() }
        ), 10)

        val r = act.card(box, tr("Reboot", "Reboot"))
        r.addView(act.hrow(
            act.btn("System", BTN_TONAL) { reboot("reboot") },
            act.btn("Recovery", BTN_TONAL) { reboot("reboot recovery") },
            act.btn("Bootloader", BTN_TONAL) { reboot("reboot bootloader") }
        ))

        val l = act.card(box, "Log")
        l.addView(log)
        l.addTop(act.btn(tr("Bersihkan log", "Clear log"), BTN_TONAL) { log.text = "" }, 8)
    }

    fun load() {
        act.bg {
            val out = Sh.su(act.asset("parts.sh")).out
            val secs = parseSections(out).toMap()
            val kv = HashMap<String, String>()
            secs["INFO"].orEmpty().lines().forEach { if (it.contains("=")) kv[it.substringBefore("=")] = it.substringAfter("=").trim() }
            partDir = kv["DIR"].orEmpty()
            slot = kv["SLOT"].orEmpty()
            battery = kv["BAT"]?.toIntOrNull() ?: 100
            val re = Regex("^(boot|init_boot|vendor_boot|recovery|vbmeta|vbmeta_system|vbmeta_vendor|dtbo|logo)(_[ab])?$")
            val names = secs["LIST"].orEmpty().lines().map { it.trim() }.filter { re.matches(it) }.sorted()
            act.ui { renderParts(names) }
        }
    }

    private fun renderParts(names: List<String>) {
        partBox.removeAllViews()
        partSp = null
        if (partDir.isEmpty() || names.isEmpty()) {
            partBox.addView(act.label(tr(
                "Direktori partisi (by-name) atau partisi yang aman tidak ditemukan di perangkat ini.",
                "Partition directory (by-name) or safe partitions not found on this device."
            ), 13f, color = C.DANGER))
            return
        }
        partBox.addView(act.sub(
            tr("Direktori: ", "Directory: ") + partDir + "\n" +
                tr("Slot aktif: ", "Active slot: ") + (if (slot.isBlank()) tr("(non A/B)", "(non A/B)") else slot) +
                " · " + tr("Baterai: ", "Battery: ") + battery + "%"
        ))
        val want = if (slot.isNotBlank()) "boot$slot" else "boot"
        val sp = act.spinner(names, if (want in names) want else names.first())
        partBox.addTop(sp, 8)
        partSp = sp
    }

    private fun safePath(p: String) = Regex("^/[A-Za-z0-9_./ +@()-]+$").matches(p)

    private fun stamp(): String = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    private fun pick() {
        val i = android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(android.content.Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        try {
            act.startActivityForResult(i, REQ)
        } catch (_: Throwable) {
            act.toast(tr("Pemilih file tidak tersedia", "File picker not available"))
        }
    }

    private fun usePath() {
        val p = pathIn.text.toString().trim()
        if (!safePath(p)) {
            act.toast(tr("Path tidak valid (hanya huruf, angka, / . _ - + @ spasi)", "Invalid path (letters, digits and / . _ - + @ space only)"))
            return
        }
        imgPath = p
        fileTv.text = p
        fileTv.setTextColor(C.TEXT)
    }

    private fun displayName(uri: Uri): String {
        var n = "image.img"
        try {
            act.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (i >= 0) n = c.getString(i)
                }
            }
        } catch (_: Throwable) {
        }
        return n
    }

    /** Dipanggil dari MainActivity setelah file dipilih: disalin ke cache app agar bisa dibaca root. */
    fun onFile(uri: Uri) {
        act.toast(tr("Menyalin file…", "Copying file…"))
        act.bg {
            val dst = File(act.cacheDir, "flash_input.img")
            var total = 0L
            val ins = act.contentResolver.openInputStream(uri)
            if (ins == null) {
                act.toast(tr("Gagal membaca file", "Could not read the file"))
                return@bg
            }
            ins.use { input ->
                dst.outputStream().use { os ->
                    val buf = ByteArray(1 shl 20)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        os.write(buf, 0, n)
                        total += n
                    }
                }
            }
            val name = displayName(uri)
            imgPath = dst.absolutePath
            act.ui {
                fileTv.text = "$name · ${total / 1048576} MB"
                fileTv.setTextColor(C.TEXT)
            }
        }
    }

    private fun currentPart(): String? = partSp?.selectedItem as? String

    private fun doFlash() {
        val part = currentPart()
        if (part == null) { act.toast(tr("Pilih partisi dulu", "Choose a partition first")); return }
        if (imgPath.isBlank()) { act.toast(tr("Pilih file image dulu", "Choose an image file first")); return }
        if (!agree.isChecked) { act.toast(tr("Centang pernyataan risiko dulu", "Tick the risk acknowledgement first")); return }
        if (battery < 40) { act.toast(tr("Baterai minimal 40% untuk flash", "Battery must be at least 40% to flash")); return }
        val dev = "$partDir/$part"
        val bak = "/storage/emulated/0/KageMTK/backup/${part}_${stamp()}.img"
        val otherSlot = slot.isNotBlank() && (part.endsWith("_a") || part.endsWith("_b")) && !part.endsWith(slot)
        val extra = if (otherSlot) tr("\n\n⚠ Ini BUKAN slot aktif ($slot).", "\n\n⚠ This is NOT the active slot ($slot).") else ""
        act.confirm(
            tr("Flash ke $part?", "Flash to $part?"),
            tr("File: $imgPath\nTujuan: $dev\nBackup: $bak$extra\n\nBackup dibuat dulu, lalu image ditulis dan diverifikasi.",
                "File: $imgPath\nTarget: $dev\nBackup: $bak$extra\n\nA backup is made first, then the image is written and verified.")
        ) { runFlash(part, dev, bak) }
    }

    private fun runFlash(part: String, dev: String, bak: String) {
        if (working) { act.toast(tr("Masih memproses…", "Still working…")); return }
        working = true
        log.append("▶ Flash $part …\n")
        act.bg {
            try {
                val s = act.asset("flash.sh").replace("__IMG__", imgPath).replace("__DEV__", dev).replace("__BAK__", bak)
                val r = Sh.run(s, true, 900)
                val ok = r.out.contains("FLASH OK")
                act.ui {
                    log.append(r.out + "\n[exit ${r.code}]\n\n")
                    act.dlg().setTitle(if (ok) tr("Flash berhasil", "Flash successful") else tr("Flash gagal / dibatalkan", "Flash failed / cancelled"))
                        .setMessage(r.out.takeLast(900) + (if (ok) "\n\n" + tr("Reboot sekarang?", "Reboot now?") else ""))
                        .apply {
                            if (ok) setPositiveButton("Reboot") { _, _ -> reboot("reboot", true) }
                            setNegativeButton(if (ok) tr("Nanti", "Later") else "OK", null)
                        }
                        .show()
                }
            } finally {
                working = false
            }
        }
    }

    private fun doBackup() {
        val part = currentPart()
        if (part == null) {
            act.toast(tr("Pilih partisi dulu", "Choose a partition first"))
            return
        }
        if (working) { act.toast(tr("Masih memproses…", "Still working…")); return }
        working = true
        val dev = "$partDir/$part"
        val bak = "/storage/emulated/0/KageMTK/backup/${part}_${stamp()}.img"
        log.append("▶ Backup $part …\n")
        act.bg {
            try {
                val s = act.asset("backup.sh").replace("__DEV__", dev).replace("__BAK__", bak)
                val r = Sh.run(s, true, 600)
                act.ui { log.append(r.out + "\n[exit ${r.code}]\n\n") }
            } finally {
                working = false
            }
        }
    }

    private fun reboot(cmd: String, skipConfirm: Boolean = false) {
        val go = { act.bg { Sh.run(cmd, true, 15) } }
        if (skipConfirm) go() else act.confirm(tr("Reboot", "Reboot"), cmd + "?") { go() }
    }
}
