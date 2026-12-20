package com.p35tuner

/** Pengenal chipset MediaTek (universal): kode platform -> nama pemasaran. */
object Soc {
    private val names = mapOf(
        "mt6580" to "MT6580", "mt6582" to "MT6582", "mt6592" to "MT6592",
        "mt6735" to "MT6735", "mt6737" to "MT6737", "mt6739" to "MT6739",
        "mt6750" to "MT6750", "mt6753" to "MT6753", "mt6755" to "Helio P10",
        "mt6757" to "Helio P20 / P25", "mt6758" to "Helio P30", "mt6761" to "Helio A22",
        "mt6762" to "Helio P22 / G25", "mt6763" to "Helio P23", "mt6765" to "Helio P35 / G35",
        "mt6768" to "Helio G70 / G80 / G85", "mt6769" to "Helio G70 / G80 / G85 / G88",
        "mt6771" to "Helio P60 / P70", "mt6779" to "Helio P90", "mt6781" to "Helio G96",
        "mt6785" to "Helio G90 / G95", "mt6789" to "Helio G99",
        "mt6833" to "Dimensity 700", "mt6853" to "Dimensity 720", "mt6873" to "Dimensity 800",
        "mt6875" to "Dimensity 820", "mt6877" to "Dimensity 900 / 1080",
        "mt6883" to "Dimensity 1000C", "mt6885" to "Dimensity 1000 / 1000L",
        "mt6889" to "Dimensity 1000+", "mt6891" to "Dimensity 1100",
        "mt6893" to "Dimensity 1200",
        "mt6983" to "Dimensity 9000 / 9000+", "mt6985" to "Dimensity 9200",
        "mt6895" to "Dimensity 8100 / 8000", "mt6897" to "Dimensity 8300",
        "mt6989" to "Dimensity 9300"
    )

    class Info(val code: String?, val name: String?) {
        val isMtk: Boolean get() = code != null
        fun title(): String = when {
            code == null -> tr("Bukan MediaTek (mode generik)", "Not MediaTek (generic mode)")
            name != null -> "MediaTek $name"
            else -> "MediaTek ${code.uppercase()}"
        }
    }

    /** Cari kode mtXXXX dari teks (getprop / info). */
    fun detect(text: String): Info {
        val m = Regex("(?i)\\bmt\\d{4}\\b").find(text)
        val code = m?.value?.lowercase()
        return Info(code, if (code != null) names[code] else null)
    }
}
