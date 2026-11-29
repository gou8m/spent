package app.spent.data

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

// Money is integer minor units everywhere; these are the only conversions (same rules as the website).

private val DECIMALS = mapOf("JPY" to 0, "KRW" to 0, "VND" to 0, "CLP" to 0, "BHD" to 3, "KWD" to 3, "OMR" to 3)

fun decimalsFor(currency: String): Int = DECIMALS[currency] ?: 2

/** Each currency uses its own country's digit grouping (Indian ₹10,00,000.00, not ₹1,000,000.00). */
private val LOCALES = mapOf(
    "USD" to "en-US", "EUR" to "de-DE", "GBP" to "en-GB", "INR" to "en-IN", "JPY" to "ja-JP", "CAD" to "en-CA", "AUD" to "en-AU",
    "CHF" to "de-CH", "CNY" to "zh-CN", "SGD" to "en-SG", "AED" to "en-AE", "BRL" to "pt-BR", "MXN" to "es-MX", "ZAR" to "en-ZA", "KRW" to "ko-KR",
)

fun toMinor(major: Double, currency: String): Long = (major * 10.0.pow(decimalsFor(currency))).roundToLong()

fun toMajor(minor: Long, currency: String): Double = minor / 10.0.pow(decimalsFor(currency))

private val formatters = HashMap<String, NumberFormat>()

private fun formatter(currency: String, decimals: Int): NumberFormat = formatters.getOrPut("$currency:$decimals") {
    val locale = Locale.forLanguageTag(LOCALES[currency] ?: "en-US")
    (NumberFormat.getCurrencyInstance(locale)).apply {
        runCatching { this.currency = Currency.getInstance(currency) }
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }
}

/** "₹2,21,515.00". `decimals` overrides the cents shown (0 for big headline figures) without rounding the stored value. */
fun formatMoney(minor: Long, currency: String, decimals: Int? = null, signed: Boolean = false): String {
    val d = decimals ?: decimalsFor(currency)
    val text = if (currency == "INR") indianMoney(abs(minor), d) else formatter(currency, d).format(toMajor(abs(minor), currency)).replace(' ', ' ')
    return when {
        minor < 0 -> "-$text"
        signed && minor > 0 -> "+$text"
        else -> text
    }
}

/** Just the currency symbol ("₹", "$"), for the big amount field. */
fun currencySymbol(currency: String): String = runCatching { Currency.getInstance(currency).getSymbol(Locale.forLanguageTag(LOCALES[currency] ?: "en-US")) }.getOrDefault(currency)

// ---- dates

/** Transactions, loans and bills are dated by calendar day, stored as UTC midnight (the website does the same), so days are read and written in UTC. */
private val zone: ZoneId = java.time.ZoneOffset.UTC

fun String.toInstantOrNull(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

fun String.toLocalDate(): LocalDate = toInstantOrNull()?.atZone(zone)?.toLocalDate() ?: LocalDate.now()

fun LocalDate.toIsoStart(): String = atStartOfDay(zone).toInstant().toString()

private val mmmD = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val mmmDYyyy = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)
private val dayHeading = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)
private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

fun LocalDate.fmtShort(): String = format(mmmD)
fun LocalDate.fmtLong(): String = format(mmmDYyyy)
fun LocalDate.fmtDay(): String = format(dayHeading).uppercase(Locale.ENGLISH)
fun LocalDate.fmtMonthYear(): String = format(monthYear)

fun String.dateShort(): String = toLocalDate().fmtShort()
fun String.dateLong(): String = toLocalDate().fmtLong()

fun ZonedDateTime.iso(): String = toInstant().toString()

/** An amount as plain editable text ("1250.5"), for filling an amount box when editing. Zero becomes empty. */
fun plainAmount(minor: Long, currency: String): String {
    if (minor == 0L) return ""
    val d = decimalsFor(currency)
    val value = abs(toMajor(minor, currency))
    return if (d == 0) value.toLong().toString() else "%.${d}f".format(Locale.ENGLISH, value).trimEnd('0').trimEnd('.')
}

/** "₹2,11,410.00": rupees group the last three digits, then pairs (lakh and crore), whatever the phone's own locale says. */
private fun indianMoney(minorAbs: Long, decimals: Int): String {
    val scale = 10.0.pow(decimalsFor("INR")).toLong()
    var whole = minorAbs / scale
    var fraction = ((minorAbs % scale) * 10.0.pow(decimals) / scale).roundToLong()
    if (decimals == 0 && minorAbs % scale * 2 >= scale) whole += 1
    val digits = whole.toString()
    val grouped = if (digits.length <= 3) digits else digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed() + "," + digits.takeLast(3)
    return if (decimals > 0) "\u20B9$grouped.${fraction.toString().padStart(decimals, '0')}" else "\u20B9$grouped"
}


/** For dates the server builds as local midnight (holidays, due dates in the calendar): the day on this phone's clock. */
fun String.toDeviceDate(): LocalDate = toInstantOrNull()?.atZone(java.time.ZoneId.systemDefault())?.toLocalDate() ?: LocalDate.now()

/** "Mar 2027". */
fun LocalDate.fmtMonthShortYear(): String = format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
