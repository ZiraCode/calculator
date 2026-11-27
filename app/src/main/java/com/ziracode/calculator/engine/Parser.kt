package com.ziracode.calculator.engine

internal sealed class Node {
    data class Num(val value: Double) : Node()
    data class Const(val kind: ConstKind) : Node()
    data class Neg(val child: Node) : Node()
    data class Bin(val op: BinOp, val left: Node, val right: Node) : Node()
    data class Post(val op: PostfixOp, val child: Node) : Node()
    data class Fn(val name: String, val arg: Node) : Node()
    data class Percent(val child: Node) : Node()
}

/**
 * Recursive-descent parser (lowest to highest priority):
 *
 *  sum     := product ( (+|-) product )*
 *  product := signed ( (x|/) signed | IMPLICIT signed )*
 *  signed  := (-|+) signed | combo
 *  combo   := power ( (C|P) power )*
 *  power   := postfix ( (^|root) signed )?       right-associative
 *  postfix := primary ( ! | % | 2 | 3 | -1 )*
 *  primary := NUMBER | constant | FUNCTION sum [')'] | '(' sum [')']
 *
 * A missing ')' is only accepted at the very end of the text.
 */
internal class Parser(private val tokens: List<Token>) {

    private var pos = 0

    fun parse(): Node {
        if (tokens.isEmpty()) throw syntax()
        val node = sum()
        if (pos != tokens.size) throw syntax()
        return node
    }

    private fun sum(): Node {
        var left = product()
        while (true) {
            val op = peekOp()
            if (op == BinOp.ADD || op == BinOp.SUB) {
                pos++
                left = Node.Bin(op, left, product())
            } else {
                return left
            }
        }
    }

    private fun product(): Node {
        var left = signed()
        while (true) {
            val token = peek()
            val op = peekOp()
            if (op == BinOp.MUL || op == BinOp.DIV) {
                pos++
                left = Node.Bin(op, left, signed())
            } else if (startsPrimary(token)) {
                left = Node.Bin(BinOp.MUL, left, signed())
            } else {
                return left
            }
        }
    }

    private fun signed(): Node {
        val op = peekOp()
        if (op == BinOp.ADD || op == BinOp.SUB) {
            pos++
            val child = signed()
            return if (op == BinOp.SUB) Node.Neg(child) else child
        }
        return combo()
    }

    private fun combo(): Node {
        var left = power()
        while (true) {
            val op = peekOp()
            if (op == BinOp.NCR || op == BinOp.NPR) {
                pos++
                left = Node.Bin(op, left, power())
            } else {
                return left
            }
        }
    }

    private fun power(): Node {
        val base = postfix()
        val op = peekOp()
        if (op == BinOp.POW || op == BinOp.ROOT) {
            pos++
            return Node.Bin(op, base, signed())
        }
        return base
    }

    private fun postfix(): Node {
        var node = primary()
        while (true) {
            val token = peek()
            if (token is Token.Post) {
                pos++
                node = if (token.op == PostfixOp.PERCENT) Node.Percent(node) else Node.Post(token.op, node)
            } else {
                return node
            }
        }
    }

    private fun primary(): Node {
        val token = peek() ?: throw syntax()
        pos++
        return when (token) {
            is Token.Num -> Node.Num(token.value)
            is Token.Const -> Node.Const(token.kind)
            is Token.Func -> {
                val arg = sum()
                closeParen()
                Node.Fn(token.name, arg)
            }
            is Token.Open -> {
                val inner = sum()
                closeParen()
                inner
            }
            else -> throw syntax()
        }
    }

    private fun closeParen() {
        val token = peek()
        if (token is Token.Close) {
            pos++
        } else if (token != null) {
            throw syntax()
        }
    }

    private fun peek(): Token? = tokens.getOrNull(pos)

    private fun peekOp(): BinOp? = (peek() as? Token.Op)?.op

    private fun startsPrimary(token: Token?): Boolean =
        token is Token.Num || token is Token.Const || token is Token.Func || token is Token.Open

    private fun syntax() = CalcException(CalcError.SYNTAX)
}
