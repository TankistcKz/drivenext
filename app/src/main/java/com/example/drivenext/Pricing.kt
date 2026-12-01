package com.example.drivenext

/**
 * Фиксированные значения, которые не хранятся в БД, и расчёт итоговой суммы.
 */
object Pricing {

    /** Страховка — фиксированная сумма, добавляется к аренде один раз. */
    const val INSURANCE_AMOUNT = 300L

    /** Возвращаемый депозит — фиксированная сумма. */
    const val REFUNDABLE_DEPOSIT = "5000₽"

    /** Время начала и конца аренды — фиксированное. */
    const val RENTAL_TIME = "08:00"

    val insurancePerDayLabel: String
        get() = "${INSURANCE_AMOUNT}₽/день"

    fun format(value: Long): String = "${value}₽"

    fun parseAmount(value: String?): Long {
        if (value.isNullOrBlank()) return 0L
        val match = Regex("""\d[\d\s\u00A0,\.]*""").find(value) ?: return 0L
        val normalized = match.value.replace(Regex("[\\s\\u00A0]"), "").replace(",", ".")
        return normalized.toDoubleOrNull()?.toLong() ?: 0L
    }

    /** Итого = Аренда (цена за день × число дней) + Страховка. */
    fun total(rentalPrice: String?, days: Long, withInsurance: Boolean = true): Long {
        val rental = parseAmount(rentalPrice) * days.coerceAtLeast(1)
        return rental + if (withInsurance) INSURANCE_AMOUNT else 0L
    }

    /** Дата приходит из БД, время подставляется фиксированное. */
    fun formatRentalDate(raw: String?, fallback: String?): String {
        val parts = raw?.substringBefore('T')?.split('-')
        if (parts?.size == 3) {
            val day = parts[2].toIntOrNull()
            val month = parts[1].toIntOrNull()?.minus(1)?.let { MONTHS.getOrNull(it) }
            if (day != null && month != null) {
                return "$RENTAL_TIME, $day $month ${parts[0]}"
            }
        }
        return fallback?.takeIf { it.isNotBlank() }
            ?: raw?.takeIf { it.isNotBlank() }
            ?: ""
    }

    private val MONTHS = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )
}
