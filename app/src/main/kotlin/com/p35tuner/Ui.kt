package com.p35tuner

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.*
import kotlin.math.roundToInt

/** Palet Material 3: Material You (warna wallpaper, Android 12+) atau palet berbasis warna seed. */
object C {
    var BG = 0
    var CARD = 0
    var CARD2 = 0
    var STROKE = 0
    var OUTLINE = 0
    var ACCENT = 0
    var ON_ACCENT = Color.WHITE
    var PCONT = 0
    var ON_PCONT = 0
    var SCONT = 0
    var ON_SCONT = 0
    var ERR_CONT = 0
    var ON_ERR_CONT = 0
    var ACCENT_DIM = 0
    var TEXT = 0
    var SUB = 0
    var DANGER = 0
    var WARN = 0
    var OK = 0
    var CODE = 0
    var TERM = 0

    fun alpha(c: Int, a: Float): Int = Color.argb((a * 255).toInt(), Color.red(c), Color.green(c), Color.blue(c))

    private fun hsl(h: Float, s: Float, l: Float): Int {
        val c = (1f - Math.abs(2f * l - 1f)) * s
        val hp = (h % 360f) / 60f
        val x = c * (1f - Math.abs(hp % 2f - 1f))
        var r = 0f
        var g = 0f
        var b = 0f
        when (hp.toInt()) {
            0 -> { r = c; g = x }
            1 -> { r = x; g = c }
            2 -> { g = c; b = x }
            3 -> { g = x; b = c }
            4 -> { r = x; b = c }
            else -> { r = c; b = x }
        }
        val m = l - c / 2f
        return Color.rgb(((r + m) * 255).roundToInt(), ((g + m) * 255).roundToInt(), ((b + m) * 255).roundToInt())
    }

    fun apply(ctx: Context, dark: Boolean, style: String) {
        if (style == "dynamic" && Build.VERSION.SDK_INT >= 31) dynamic(ctx, dark)
        else seeded(dark, when (style) { "blue" -> 220f; "green" -> 140f; "purple" -> 275f; else -> 355f })
        ACCENT_DIM = alpha(ACCENT, 0.18f)
        if (dark) {
            ERR_CONT = Color.parseColor("#8C1D18"); ON_ERR_CONT = Color.parseColor("#F9DEDC")
            DANGER = Color.parseColor("#F2B8B5"); WARN = Color.parseColor("#FFB95C"); OK = Color.parseColor("#7FDA9B")
        } else {
            ERR_CONT = Color.parseColor("#F9DEDC"); ON_ERR_CONT = Color.parseColor("#410E0B")
            DANGER = Color.parseColor("#B3261E"); WARN = Color.parseColor("#8A5100"); OK = Color.parseColor("#1B6B3A")
        }
        CODE = TEXT
        TERM = if (dark) blend(CARD, Color.BLACK, 0.45f) else blend(CARD, Color.BLACK, 0.04f)
    }

    private fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) * (1 - t) + Color.red(b) * t).toInt(),
        (Color.green(a) * (1 - t) + Color.green(b) * t).toInt(),
        (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
    )

    private fun seeded(dark: Boolean, h: Float) {
        if (dark) {
            ACCENT = hsl(h, .85f, .80f); ON_ACCENT = hsl(h, .80f, .20f)
            PCONT = hsl(h, .55f, .30f); ON_PCONT = hsl(h, .85f, .90f)
            SCONT = hsl(h, .20f, .26f); ON_SCONT = hsl(h, .30f, .88f)
            BG = hsl(h, .12f, .075f); CARD = hsl(h, .12f, .125f); CARD2 = hsl(h, .11f, .18f)
            TEXT = hsl(h, .10f, .90f); SUB = hsl(h, .08f, .72f)
            OUTLINE = hsl(h, .08f, .60f); STROKE = hsl(h, .10f, .28f)
        } else {
            ACCENT = hsl(h, .62f, .42f); ON_ACCENT = Color.WHITE
            PCONT = hsl(h, .85f, .90f); ON_PCONT = hsl(h, .80f, .12f)
            SCONT = hsl(h, .28f, .89f); ON_SCONT = hsl(h, .25f, .14f)
            BG = hsl(h, .30f, .98f); CARD = hsl(h, .20f, .945f); CARD2 = hsl(h, .16f, .90f)
            TEXT = hsl(h, .10f, .10f); SUB = hsl(h, .08f, .36f)
            OUTLINE = hsl(h, .10f, .52f); STROKE = hsl(h, .14f, .82f)
        }
    }

    @SuppressLint("NewApi")
    private fun dynamic(ctx: Context, dark: Boolean) {
        fun c(id: Int) = ctx.getColor(id)
        if (dark) {
            ACCENT = c(android.R.color.system_accent1_200); ON_ACCENT = c(android.R.color.system_accent1_800)
            PCONT = c(android.R.color.system_accent1_700); ON_PCONT = c(android.R.color.system_accent1_100)
            SCONT = c(android.R.color.system_accent2_700); ON_SCONT = c(android.R.color.system_accent2_100)
            BG = c(android.R.color.system_neutral1_900); CARD = c(android.R.color.system_neutral1_800)
            CARD2 = c(android.R.color.system_neutral1_700)
            TEXT = c(android.R.color.system_neutral1_100); SUB = c(android.R.color.system_neutral2_200)
            OUTLINE = c(android.R.color.system_neutral2_400); STROKE = c(android.R.color.system_neutral2_700)
        } else {
            ACCENT = c(android.R.color.system_accent1_600); ON_ACCENT = c(android.R.color.system_accent1_0)
            PCONT = c(android.R.color.system_accent1_100); ON_PCONT = c(android.R.color.system_accent1_900)
            SCONT = c(android.R.color.system_accent2_100); ON_SCONT = c(android.R.color.system_accent2_900)
            BG = c(android.R.color.system_neutral1_10); CARD = c(android.R.color.system_neutral1_50)
            CARD2 = c(android.R.color.system_neutral1_100)
            TEXT = c(android.R.color.system_neutral1_900); SUB = c(android.R.color.system_neutral2_700)
            OUTLINE = c(android.R.color.system_neutral2_500); STROKE = c(android.R.color.system_neutral2_200)
        }
    }
}

const val BTN_FILL = 0
const val BTN_TONAL = 1
const val BTN_DANGER = 2

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

fun roundRect(color: Int, radiusDp: Int, ctx: Context, stroke: Int? = null): GradientDrawable =
    GradientDrawable().apply {
        setColor(color)
        cornerRadius = ctx.dp(radiusDp).toFloat()
        if (stroke != null) setStroke(ctx.dp(1), stroke)
    }

// ---------- thread helper (anti-crash: semua error ditangkap) ----------
fun Activity.bg(block: () -> Unit) {
    Thread {
        try {
            block()
        } catch (e: Throwable) {
            toast("Error: " + (e.message ?: e.javaClass.simpleName))
        }
    }.start()
}

fun Activity.ui(block: () -> Unit) = runOnUiThread {
    try {
        block()
    } catch (e: Throwable) {
        Toast.makeText(this, "UI: " + (e.message ?: e.javaClass.simpleName), Toast.LENGTH_SHORT).show()
    }
}

fun Activity.toast(msg: String) = runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }

fun Activity.asset(name: String): String = assets.open(name).bufferedReader().use { it.readText() }

/** Dialog mengikuti tema gelap/terang agar teks selalu terbaca. */
fun Activity.dlg(): AlertDialog.Builder =
    AlertDialog.Builder(
        this,
        if (Cfg.dark) AlertDialog.THEME_DEVICE_DEFAULT_DARK else AlertDialog.THEME_DEVICE_DEFAULT_LIGHT
    )

fun Activity.confirm(title: String, msg: String, ok: () -> Unit) {
    dlg().setTitle(title).setMessage(msg)
        .setPositiveButton(tr("Lanjut", "Continue")) { _, _ -> ok() }
        .setNegativeButton(tr("Batal", "Cancel"), null).show()
}

/** Konfirmasi tambahan bila perintah tampak berbahaya. */
fun Activity.guardRisky(cmd: String, go: () -> Unit) {
    if (Cfg.confirmRisky && Safety.risky(cmd)) {
        dlg().setTitle(tr("Perintah berisiko", "Risky command"))
            .setMessage(
                tr("Perintah ini bisa merusak sistem atau menghapus data:\n\n", "This command may damage the system or wipe data:\n\n") +
                    cmd.take(400)
            )
            .setPositiveButton(tr("Tetap jalankan", "Run anyway")) { _, _ -> go() }
            .setNegativeButton(tr("Batal", "Cancel"), null).show()
    } else {
        go()
    }
}

// ---------- animasi ----------
fun View.enter(delayMs: Long = 0, dx: Int = 0) {
    if (!Cfg.anim) return
    alpha = 0f
    translationY = 14f * resources.displayMetrics.density
    translationX = dx.toFloat()
    animate().alpha(1f).translationY(0f).translationX(0f)
        .setStartDelay(delayMs).setDuration(260).setInterpolator(DecelerateInterpolator(1.6f)).start()
}

// ---------- komponen Material 3 ----------
fun Context.label(
    t: String, size: Float = 14f, bold: Boolean = false, mono: Boolean = false, color: Int = C.TEXT
): TextView =
    TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        setTypeface(if (mono) Typeface.MONOSPACE else Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        setPadding(0, dp(2), 0, dp(2))
    }

fun Context.sub(t: String): TextView = label(t, 12f, color = C.SUB)

/** Tombol pill M3: filled / tonal / error-container. */
fun Context.btn(t: String, style: Int = BTN_FILL, onClick: () -> Unit): Button =
    Button(this).apply {
        text = t
        isAllCaps = false
        textSize = 13f
        val bgc: Int
        val fg: Int
        when (style) {
            BTN_DANGER -> { bgc = C.ERR_CONT; fg = C.ON_ERR_CONT }
            BTN_TONAL -> { bgc = C.SCONT; fg = C.ON_SCONT }
            else -> { bgc = C.ACCENT; fg = C.ON_ACCENT }
        }
        setTextColor(fg)
        background = RippleDrawable(
            ColorStateList.valueOf(C.alpha(fg, 0.18f)),
            roundRect(bgc, 100, this@btn),
            roundRect(Color.WHITE, 100, this@btn)
        )
        stateListAnimator = null
        minHeight = dp(44)
        minimumHeight = dp(44)
        setPadding(dp(18), dp(6), dp(18), dp(6))
        setOnTouchListener { v, e ->
            if (Cfg.anim) {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
                }
            }
            false
        }
        setOnClickListener { onClick() }
    }

fun Context.checkbox(t: String, checked: Boolean = false): CheckBox =
    CheckBox(this).apply {
        text = t
        isChecked = checked
        setTextColor(C.TEXT)
        buttonTintList = ColorStateList.valueOf(C.ACCENT)
    }

fun Context.switchRow(t: String, checked: Boolean): Switch =
    Switch(this).apply {
        text = t
        isChecked = checked
        setTextColor(C.TEXT)
        textSize = 14f
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(C.ON_ACCENT, C.OUTLINE))
        trackTintList = ColorStateList(states, intArrayOf(C.ACCENT, C.CARD2))
        setPadding(0, dp(6), 0, dp(6))
    }

/** Kolom teks "filled" M3. */
fun Context.input(h: String, multiline: Boolean = false): EditText =
    EditText(this).apply {
        hint = h
        setHintTextColor(C.SUB)
        setTextColor(C.TEXT)
        if (multiline) {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            isSingleLine = false
            minLines = 8
            gravity = Gravity.TOP or Gravity.START
            typeface = Typeface.MONOSPACE
            textSize = 12f
        } else {
            isSingleLine = true
        }
        background = roundRect(C.CARD2, 16, this@input)
        setPadding(dp(16), dp(12), dp(16), dp(12))
    }

fun Context.vbox(pad: Int = 12): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
    }

fun Context.hrow(vararg v: View): LinearLayout =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        v.forEachIndexed { i, x ->
            val lp = LinearLayout.LayoutParams(0, WRAP, 1f)
            if (i > 0) lp.leftMargin = dp(8)
            addView(x, lp)
        }
    }

/** Adapter dropdown dengan warna teks eksplisit (teks selalu terlihat di semua ROM/tema). */
private class DropAdapter(ctx: Context, items: List<String>) :
    ArrayAdapter<String>(ctx, android.R.layout.simple_spinner_item, items) {

    init {
        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
    }

    private fun styled(v: View, drop: Boolean): View {
        (v as? TextView)?.apply {
            setTextColor(C.TEXT)
            textSize = 14f
            setPadding(context.dp(16), context.dp(12), context.dp(16), context.dp(12))
            if (drop) setBackgroundColor(C.CARD2)
        }
        return v
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
        styled(super.getView(position, convertView, parent), false)

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
        styled(super.getDropDownView(position, convertView, parent), true)
}

/** Dropdown bergaya "exposed dropdown" M3 (pilihan, bukan slider). */
fun Context.spinner(items: List<String>, selected: String?): Spinner =
    Spinner(this).apply {
        adapter = DropAdapter(this@spinner, items)
        val layers = mutableListOf<Drawable>(roundRect(C.CARD2, 16, this@spinner))
        val arrow = getDrawable(android.R.drawable.arrow_down_float)?.mutate()
        if (arrow != null) {
            arrow.setTint(C.SUB)
            layers.add(arrow)
        }
        val ld = LayerDrawable(layers.toTypedArray())
        if (layers.size > 1) {
            ld.setLayerGravity(1, Gravity.END or Gravity.CENTER_VERTICAL)
            ld.setLayerInsetRight(1, dp(12))
        }
        background = ld
        setPopupBackgroundDrawable(roundRect(C.CARD2, 12, this@spinner))
        setPadding(0, 0, dp(34), 0)
        minimumHeight = dp(48)
        val i = items.indexOf(selected)
        if (i >= 0) setSelection(i)
    }

fun onPick(f: () -> Unit) = object : AdapterView.OnItemSelectedListener {
    override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { f() }
    override fun onNothingSelected(p: AdapterView<*>?) {}
}

/** Kartu M3 (filled, sudut besar) dengan animasi masuk. */
fun Context.card(parent: LinearLayout, title: String? = null): LinearLayout {
    val c = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundRect(C.CARD, 22, this@card)
        setPadding(dp(18), dp(16), dp(18), dp(16))
    }
    if (title != null) c.addView(label(title, 13f, bold = true, color = C.ACCENT))
    val lp = LinearLayout.LayoutParams(MATCH, WRAP)
    lp.bottomMargin = dp(12)
    parent.addView(c, lp)
    c.enter(minOf(parent.childCount, 8) * 35L)
    return c
}

fun LinearLayout.addTop(v: View, topDp: Int = 8) {
    val lp = LinearLayout.LayoutParams(MATCH, WRAP)
    lp.topMargin = (topDp * resources.displayMetrics.density + 0.5f).toInt()
    addView(v, lp)
}

/** Memecah teks berformat "=== JUDUL ===" menjadi daftar (judul, isi). */
fun parseSections(text: String): List<Pair<String, String>> {
    val res = mutableListOf<Pair<String, StringBuilder>>()
    val re = Regex("^=== (.+) ===$")
    for (line in text.lines()) {
        val m = re.find(line.trim())
        if (m != null) res.add(Pair(m.groupValues[1], StringBuilder()))
        else if (res.isNotEmpty()) res.last().second.append(line).append('\n')
    }
    return res.map { Pair(it.first, it.second.toString().trim()) }
}

/** Pilihan frekuensi min & max lewat dropdown. div: 1000 untuk kHz, 1_000_000 untuk Hz -> MHz. */
class FreqPicker(ctx: Context, private val freqs: List<Long>, curMin: Long, curMax: Long, div: Long) {
    val view = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    private val items = freqs.map { "${it / div} MHz" }
    private val minSp = ctx.spinner(items, null)
    private val maxSp = ctx.spinner(items, null)

    val min: Long get() = minOf(freqs[minSp.selectedItemPosition], freqs[maxSp.selectedItemPosition])
    val max: Long get() = maxOf(freqs[minSp.selectedItemPosition], freqs[maxSp.selectedItemPosition])
    val lastIndex: Int get() = freqs.size - 1

    private fun idx(v: Long): Int = freqs.indices.minByOrNull { Math.abs(freqs[it] - v) } ?: 0

    init {
        minSp.setSelection(idx(curMin))
        maxSp.setSelection(idx(curMax))
        minSp.onItemSelectedListener = onPick {
            if (minSp.selectedItemPosition > maxSp.selectedItemPosition) maxSp.setSelection(minSp.selectedItemPosition)
        }
        maxSp.onItemSelectedListener = onPick {
            if (maxSp.selectedItemPosition < minSp.selectedItemPosition) minSp.setSelection(maxSp.selectedItemPosition)
        }
        view.addView(ctx.sub(tr("Frekuensi minimum", "Minimum frequency")))
        view.addView(minSp)
        view.addTop(ctx.sub(tr("Frekuensi maksimum", "Maximum frequency")), 10)
        view.addView(maxSp)
    }

    fun set(minIdx: Int, maxIdx: Int) {
        minSp.setSelection(minIdx)
        maxSp.setSelection(maxIdx)
    }
}
