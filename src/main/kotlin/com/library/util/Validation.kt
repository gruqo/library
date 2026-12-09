package com.library.util

import com.library.common.ISBN_13_QUANTITY
import com.library.common.PAGES_THICKNESS_BIG
import com.library.common.PAGES_THICKNESS_STANDARD
import com.library.common.PAGES_THICKNESS_THIN
import com.library.common.PAGES_THICKNESS_VERY_BIG
import com.library.common.YEAR_END
import com.library.common.YEAR_START
import com.library.error.InvalidIsbnException

// ========== AUTHOR ==========
fun authorSplit(fullName: String): String {
    val parts = fullName.split(" ").filter { it.isNotBlank() }
    return when (parts.size) {
        0 -> "Автор не известен"
        1 -> parts[0].replaceFirstChar { it.uppercase() }
        2 -> "${parts[0].first().uppercase()}. ${parts[1].replaceFirstChar { it.uppercase() }}"
        else -> "${parts[0].first().uppercase()}. ${parts[1].first().uppercase()}. ${parts.last().replaceFirstChar { it.uppercase() }}"
    }
}

fun extractLastName(author: String): String {
    Regex("""^([^,]+),""").find(author)?.let { return it.groupValues[1].trim() }
    val tokens = author.trim().split(Regex("\\s+"))
    return tokens.last { !it.matches(Regex("""(?:[A-ZА-ЯЁ]\.?)+""")) }
}

// ========== PAGES ==========
fun pageCategorize(pages: Int): String = when {
    pages < PAGES_THICKNESS_THIN -> "Брошюра"
    pages in PAGES_THICKNESS_THIN until PAGES_THICKNESS_STANDARD -> "${PAGES_THICKNESS_THIN}..${PAGES_THICKNESS_STANDARD - 1} \"Стандартная книга\""
    pages in PAGES_THICKNESS_STANDARD until PAGES_THICKNESS_BIG -> "${PAGES_THICKNESS_STANDARD}..${PAGES_THICKNESS_BIG - 1} \"Толстая книга\""
    pages in PAGES_THICKNESS_BIG until PAGES_THICKNESS_VERY_BIG -> "${PAGES_THICKNESS_BIG}..${PAGES_THICKNESS_VERY_BIG - 1} \"Очень толстая книга\""
    pages >= PAGES_THICKNESS_VERY_BIG -> "$PAGES_THICKNESS_VERY_BIG \"Кирпич\""
    else -> "Толщина не определена"
}

// ========== ISBN ==========
fun cleanIsbn(rawIsbn: String): String = rawIsbn.replace("-", "").replace(" ", "")

fun digitsSum(n: Long): Int =
    if (n < 10L) n.toInt()
    else (n % 10L).toInt() + digitsSum(n / 10L)

fun isValidIsbn(isbn: String): Boolean {
    val cleaned = cleanIsbn(isbn)
    if (cleaned.length != ISBN_13_QUANTITY || !cleaned.all { it.isDigit() }) return false
    var sum = 0
    for (i in cleaned.indices) {
        sum += cleaned[i].digitToInt() * (if (i % 2 == 0) 1 else 3)
    }
    return sum % 10 == 0
}

fun describeIsbn(isbn: String?): String {
    if (isbn.isNullOrBlank()) return "ISBN отсутствует"
    return "Длина ${isbn.length}, GS1 префикс ${isbn.take(3)}"
}

fun safelyParseYear(input: String): Int? = try {
    input.toInt().also {
        if (it !in YEAR_START..YEAR_END) throw IllegalArgumentException("Год $it вне диапазона")
    }
} catch (_: NumberFormatException) {
    println("Не число: $input")
    null
} catch (e: IllegalArgumentException) {
    println("Логическая ошибка: ${e.message}")
    null
}

fun parseIsbn(raw: String): String {
    val cleaned = cleanIsbn(raw)
    require(cleaned.length == ISBN_13_QUANTITY) {
        throw InvalidIsbnException(raw, "ожидаемая длина $ISBN_13_QUANTITY, получено ${cleaned.length}")
    }
    require(cleaned.all { it.isDigit() }) {
        throw InvalidIsbnException(raw, "содержит нецифровые символы")
    }
    require(isValidIsbn(cleaned)) {
        throw InvalidIsbnException(raw, "контрольная сумма не сходится")
    }
    return cleaned
}

fun parseIsbnExplicit(raw: String): String {
    val cleaned = cleanIsbn(raw)
    if (cleaned.length != ISBN_13_QUANTITY) {
        throw InvalidIsbnException(raw, "длина ${cleaned.length}, нужна $ISBN_13_QUANTITY")
    }
    if (!cleaned.all { it.isDigit() }) throw InvalidIsbnException(raw, "не только цифры")
    if (!isValidIsbn(cleaned)) throw InvalidIsbnException(raw, "плохая контрольная сумма")
    return cleaned
}

fun extractIsbns(text: String): List<String> {
    val pattern = Regex("""(?:97[89])(?:[-\s]?\d){10}""")
    return pattern.findAll(text)
        .map { it.value.replace(Regex("[-\\s]"), "") } // нормализуем
        .toList()
}
