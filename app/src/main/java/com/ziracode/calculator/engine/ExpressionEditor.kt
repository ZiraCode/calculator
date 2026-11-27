package com.ziracode.calculator.engine

/** Pure text utilities for editing the expression. */
object ExpressionEditor {

    /** Tokens made of several characters, longest first. */
    val MULTI_CHAR_TOKENS: List<String> = (
        Symbols.FUNCTIONS + listOf(Symbols.ANS, Symbols.RANDOM, Symbols.RECIPROCAL, Symbols.ROOT)
        ).sortedByDescending { it.length }

    /** The multi-character token that ends exactly at [index], if any (for backspace). */
    fun tokenEndingAt(text: String, index: Int): String? {
        val end = index.coerceIn(0, text.length)
        return MULTI_CHAR_TOKENS.firstOrNull { text.startsWith(it, end - it.length) && end >= it.length }
    }

    /** If [position] falls inside a multi-character token, moves it to the token's end. */
    fun snapCursor(text: String, position: Int): Int {
        val target = position.coerceIn(0, text.length)
        var i = 0
        while (i < text.length) {
            val token = MULTI_CHAR_TOKENS.firstOrNull { text.startsWith(it, i) }
            if (token == null) {
                i++
                continue
            }
            val end = i + token.length
            if (target > i && target < end) return end
            i = end
        }
        return target
    }

    /** Unclosed '(' before [upTo]; function parentheses count. */
    fun openParenCount(text: String, upTo: Int): Int {
        var open = 0
        for (i in 0 until upTo.coerceIn(0, text.length)) {
            when (text[i]) {
                Symbols.OPEN_PAREN -> open++
                Symbols.CLOSE_PAREN -> if (open > 0) open--
            }
        }
        return open
    }

    fun missingClosingParens(text: String): Int = openParenCount(text, text.length)

    /** The number (with its exponent, if any) that ends at [index]; empty if there is none. */
    fun currentNumberBefore(text: String, index: Int): String {
        val end = index.coerceIn(0, text.length)
        var j = end
        while (j > 0 && (isDigit(text[j - 1]) || text[j - 1] == Symbols.DECIMAL_POINT)) j--
        if (j > 1 && (text[j - 1] == Symbols.MINUS || text[j - 1] == Symbols.PLUS) &&
            text[j - 2] == Symbols.EXPONENT
        ) {
            j--
        }
        if (j > 0 && text[j - 1] == Symbols.EXPONENT) {
            j--
            while (j > 0 && (isDigit(text[j - 1]) || text[j - 1] == Symbols.DECIMAL_POINT)) j--
        }
        return text.substring(j, end)
    }

    private fun isDigit(c: Char) = c in '0'..'9'
}
