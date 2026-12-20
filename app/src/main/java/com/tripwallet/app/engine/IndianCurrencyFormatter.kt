package com.tripwallet.app.engine

import kotlin.math.abs

object IndianCurrencyFormatter {

    /**
     * Formats an amount in paise to Indian rupee representation with currency symbol ₹.
     * Decimals are shown only when paise is non-zero (e.g. ₹1,234.50, never ₹1,234.00).
     * Negative values are prefixed with unicode minus − (e.g. −₹400).
     */
    fun format(amountPaise: Long): String {
        if (amountPaise == 0L) return "₹0"

        val isNegative = amountPaise < 0
        val absPaise = abs(amountPaise)
        val formattedPositive = formatPositivePaise(absPaise)

        return if (isNegative) "−₹$formattedPositive" else "₹$formattedPositive"
    }

    /**
     * Formats an amount in paise with explicit sign:
     * Positive: +₹1,600
     * Negative: −₹400 (using unicode minus −)
     * Zero: ₹0
     */
    fun formatWithSign(amountPaise: Long): String {
        return when {
            amountPaise > 0L -> "+₹${formatPositivePaise(amountPaise)}"
            amountPaise < 0L -> "−₹${formatPositivePaise(abs(amountPaise))}"
            else -> "₹0"
        }
    }

    /**
     * Returns the formatted number part without currency symbol or sign.
     */
    private fun formatPositivePaise(paise: Long): String {
        val rupees = paise / 100
        val remainingPaise = (paise % 100).toInt()

        val groupedRupees = formatIndianGrouping(rupees)

        return if (remainingPaise == 0) {
            groupedRupees
        } else {
            val paiseStr = if (remainingPaise < 10) "0$remainingPaise" else remainingPaise.toString()
            "$groupedRupees.$paiseStr"
        }
    }

    /**
     * Formats an integer using Indian numbering grouping:
     * Last 3 digits grouped together, then subsequent groups of 2.
     * e.g. 100000 -> "1,00,000", 1234567 -> "12,34,567"
     */
    fun formatIndianGrouping(value: Long): String {
        val s = value.toString()
        val n = s.length
        if (n <= 3) return s

        val lastThree = s.substring(n - 3)
        val rest = s.substring(0, n - 3)

        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count % 2 == 0 && i > 0) {
                sb.append(',')
            }
        }

        val groupedRest = sb.reverse().toString()
        return "$groupedRest,$lastThree"
    }
}
