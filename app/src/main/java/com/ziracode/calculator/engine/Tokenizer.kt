package com.ziracode.calculator.engine

internal enum class BinOp { ADD, SUB, MUL, DIV, POW, ROOT, NCR, NPR }

internal enum class PostfixOp { FACTORIAL, SQUARE, CUBE, RECIPROCAL, PERCENT }

internal enum class ConstKind { PI, E, ANS, MEMORY, RANDOM }

internal sealed class Token {
    data class Num(val value: Double) : Token()
    data class Const(val kind: ConstKind) : Token()
    data class Func(val name: String) : Token()
    data class Op(val op: BinOp) : Token()
    data class Post(val op: PostfixOp) : Token()
    object Open : Token()
    object Close : Token()
}

/** Text -> tokens. Multi-character tokens are tried first, longest first. */
internal object Tokenizer {

    private val multiChar: List<Pair<String, Token>> = (
        Symbols.FUNCTIONS.map { it to Token.Func(it) as Token } + listOf(
            Symbols.ANS to Token.Const(ConstKind.ANS),
            Symbols.RANDOM to Token.Const(ConstKind.RANDOM),
            Symbols.RECIPROCAL to Token.Post(PostfixOp.RECIPROCAL),
            Symbols.ROOT to Token.Op(BinOp.ROOT)
        )
        ).sortedByDescending { it.first.length }

    fun tokenize(text: String): List<Token> {
        val tokens = ArrayList<Token>()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (isDigit(c) || c == Symbols.DECIMAL_POINT) {
                i = readNumber(text, i, tokens)
                continue
            }
            val match = multiChar.firstOrNull { text.startsWith(it.first, i) }
            if (match != null) {
                tokens.add(match.second)
                i += match.first.length
                continue
            }
            tokens.add(singleChar(c))
            i++
        }
        return tokens
    }

    private fun singleChar(c: Char): Token = when (c) {
        Symbols.PLUS -> Token.Op(BinOp.ADD)
        Symbols.MINUS -> Token.Op(BinOp.SUB)
        Symbols.TIMES -> Token.Op(BinOp.MUL)
        Symbols.DIVIDE -> Token.Op(BinOp.DIV)
        Symbols.POWER -> Token.Op(BinOp.POW)
        Symbols.COMBINATIONS -> Token.Op(BinOp.NCR)
        Symbols.PERMUTATIONS -> Token.Op(BinOp.NPR)
        Symbols.FACTORIAL -> Token.Post(PostfixOp.FACTORIAL)
        Symbols.PERCENT -> Token.Post(PostfixOp.PERCENT)
        Symbols.SQUARE -> Token.Post(PostfixOp.SQUARE)
        Symbols.CUBE -> Token.Post(PostfixOp.CUBE)
        Symbols.OPEN_PAREN -> Token.Open
        Symbols.CLOSE_PAREN -> Token.Close
        Symbols.PI -> Token.Const(ConstKind.PI)
        Symbols.EULER -> Token.Const(ConstKind.E)
        Symbols.MEMORY[0] -> Token.Const(ConstKind.MEMORY)
        else -> throw CalcException(CalcError.SYNTAX)
    }

    /** number := digits [ . digits ] [ E [-|+] digits ]; "5." and ".5" are valid. */
    private fun readNumber(text: String, start: Int, out: MutableList<Token>): Int {
        var i = start
        var intDigits = 0
        var fracDigits = 0
        while (i < text.length && isDigit(text[i])) { i++; intDigits++ }
        if (i < text.length && text[i] == Symbols.DECIMAL_POINT) {
            i++
            while (i < text.length && isDigit(text[i])) { i++; fracDigits++ }
        }
        if (intDigits == 0 && fracDigits == 0) throw CalcException(CalcError.SYNTAX)
        if (i < text.length && text[i] == Symbols.DECIMAL_POINT) throw CalcException(CalcError.SYNTAX)
        if (i < text.length && text[i] == Symbols.EXPONENT) {
            i++
            if (i < text.length && (text[i] == Symbols.MINUS || text[i] == Symbols.PLUS)) i++
            var expDigits = 0
            while (i < text.length && isDigit(text[i])) { i++; expDigits++ }
            if (expDigits == 0) throw CalcException(CalcError.SYNTAX)
            if (i < text.length && (text[i] == Symbols.EXPONENT || text[i] == Symbols.DECIMAL_POINT)) {
                throw CalcException(CalcError.SYNTAX)
            }
        }
        val value = text.substring(start, i).replace(Symbols.MINUS, '-').toDouble()
        out.add(Token.Num(value))
        return i
    }

    private fun isDigit(c: Char) = c in '0'..'9'
}
