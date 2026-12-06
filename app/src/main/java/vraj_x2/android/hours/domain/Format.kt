package vraj_x2.android.hours.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

private val currency: NumberFormat = NumberFormat.getCurrencyInstance(Locale.CANADA)

/** 8.0 -> "8", 8.50 -> "8.5", 7.25 -> "7.25" */
fun Double.formatHours(): String = BigDecimal.valueOf(this).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

fun Double.formatMoney(): String = currency.format(this)
