package com.ziracode.calculator.engine

import kotlin.math.abs
import kotlin.math.floor

enum class AngleUnit { DEG, RAD }

data class EvalContext(
    val angleUnit: AngleUnit,
    val ans: Double,
    val memory: Double,
    val random: () -> Double = { kotlin.random.Random.nextDouble() }
)

sealed class EvalResult {
    data class Value(val value: Double) : EvalResult()
    data class Error(val error: CalcError) : EvalResult()
}

object Evaluator {

    fun evaluate(expression: String, context: EvalContext): EvalResult {
        return try {
            val tree = Parser(Tokenizer.tokenize(expression)).parse()
            EvalResult.Value(Interpreter(context).eval(tree))
        } catch (e: CalcException) {
            EvalResult.Error(e.error)
        }
    }

    private enum class Trig { SIN, COS, TAN }

    private class Interpreter(private val ctx: EvalContext) {

        /** Every node result goes through [check]: NaN, overflow and underflow rules. */
        fun eval(node: Node): Double = check(
            when (node) {
                is Node.Num -> node.value
                is Node.Const -> constant(node.kind)
                is Node.Neg -> -eval(node.child)
                is Node.Percent -> eval(node.child) / 100.0
                is Node.Post -> postfix(node.op, eval(node.child))
                is Node.Bin -> binary(node)
                is Node.Fn -> function(node.name, eval(node.arg))
            }
        )

        private fun check(v: Double): Double {
            if (v.isNaN()) throw math()
            if (v.isInfinite() || abs(v) >= MAX_VALUE) throw CalcException(CalcError.OVERFLOW)
            if (abs(v) < MIN_VALUE) return 0.0 // also turns -0.0 into 0.0
            return v
        }

        private fun constant(kind: ConstKind): Double = when (kind) {
            ConstKind.PI -> Math.PI
            ConstKind.E -> Math.E
            ConstKind.ANS -> ctx.ans
            ConstKind.MEMORY -> ctx.memory
            ConstKind.RANDOM -> floor(ctx.random() * 1000.0) / 1000.0
        }

        private fun postfix(op: PostfixOp, v: Double): Double = when (op) {
            PostfixOp.FACTORIAL -> factorial(v)
            PostfixOp.SQUARE -> v * v
            PostfixOp.CUBE -> v * v * v
            PostfixOp.RECIPROCAL -> if (v == 0.0) throw math() else 1.0 / v
            PostfixOp.PERCENT -> v / 100.0
        }

        private fun binary(node: Node.Bin): Double {
            val left = eval(node.left)
            // Phone-calculator percent: "200+10%" is 200 + 200*10/100.
            val right = node.right
            if ((node.op == BinOp.ADD || node.op == BinOp.SUB) && right is Node.Percent) {
                val x = eval(right.child)
                val delta = left * x / 100.0
                return if (node.op == BinOp.ADD) left + delta else left - delta
            }
            val r = eval(right)
            return when (node.op) {
                BinOp.ADD -> left + r
                BinOp.SUB -> left - r
                BinOp.MUL -> left * r
                BinOp.DIV -> if (r == 0.0) throw math() else left / r
                BinOp.POW -> power(left, r)
                BinOp.ROOT -> root(left, r)
                BinOp.NCR -> combinatorics(left, r, permutation = false)
                BinOp.NPR -> combinatorics(left, r, permutation = true)
            }
        }

        private fun power(base: Double, exponent: Double): Double {
            if (base == 0.0 && exponent < 0.0) throw math()
            return Math.pow(base, exponent) // NaN for negative base with fractional exponent
        }

        /** n root of x. */
        private fun root(n: Double, x: Double): Double {
            if (n == 0.0) throw math()
            if (x >= 0.0) return power(x, 1.0 / n)
            if (n == floor(n) && abs(n) % 2.0 == 1.0) return -power(-x, 1.0 / n)
            throw math()
        }

        private fun factorial(v: Double): Double {
            if (v < 0.0 || v != floor(v)) throw math()
            if (v > 69.0) throw CalcException(CalcError.OVERFLOW)
            var result = 1.0
            var i = 2.0
            while (i <= v) {
                result *= i
                i += 1.0
            }
            return result
        }

        private fun combinatorics(n: Double, r: Double, permutation: Boolean): Double {
            if (n < 0.0 || r < 0.0 || n != floor(n) || r != floor(r) || r > n) throw math()
            val count = if (permutation) r else minOf(r, n - r)
            var result = 1.0
            var i = 1.0
            while (i <= count) {
                result = if (permutation) result * (n - i + 1.0) else result * (n - count + i) / i
                if (result >= MAX_VALUE) throw CalcException(CalcError.OVERFLOW)
                i += 1.0
            }
            return result
        }

        private fun function(name: String, x: Double): Double = when (name) {
            Symbols.SIN -> trig(Trig.SIN, x)
            Symbols.COS -> trig(Trig.COS, x)
            Symbols.TAN -> trig(Trig.TAN, x)
            Symbols.ASIN -> { requireUnit(x); toAngle(Math.asin(x)) }
            Symbols.ACOS -> { requireUnit(x); toAngle(Math.acos(x)) }
            Symbols.ATAN -> toAngle(Math.atan(x))
            Symbols.SINH -> Math.sinh(x)
            Symbols.COSH -> Math.cosh(x)
            Symbols.TANH -> Math.tanh(x)
            Symbols.ASINH -> asinh(x)
            Symbols.ACOSH -> if (x < 1.0) throw math() else Math.log(x + Math.sqrt(x * x - 1.0))
            Symbols.ATANH ->
                if (abs(x) >= 1.0) throw math() else 0.5 * Math.log((1.0 + x) / (1.0 - x))
            Symbols.LN -> if (x <= 0.0) throw math() else Math.log(x)
            Symbols.LOG -> if (x <= 0.0) throw math() else Math.log10(x)
            Symbols.SQRT -> if (x < 0.0) throw math() else Math.sqrt(x)
            Symbols.CBRT -> Math.cbrt(x)
            Symbols.ABS -> abs(x)
            else -> throw CalcException(CalcError.SYNTAX)
        }

        private fun asinh(x: Double): Double =
            if (x < 0.0) -asinh(-x) else Math.log(x + Math.sqrt(x * x + 1.0))

        private fun requireUnit(x: Double) {
            if (abs(x) > 1.0) throw math()
        }

        private fun toAngle(radians: Double): Double =
            if (ctx.angleUnit == AngleUnit.DEG) Math.toDegrees(radians) else radians

        private fun trig(fn: Trig, x: Double): Double {
            if (ctx.angleUnit == AngleUnit.DEG) {
                var a = x % 360.0
                if (a < 0.0) a += 360.0
                val quarter = Math.round(a / 90.0)
                if (abs(a - quarter * 90.0) < EXACT_ANGLE_TOLERANCE) {
                    val q = (quarter % 4).toInt()
                    return when (fn) {
                        Trig.SIN -> doubleArrayOf(0.0, 1.0, 0.0, -1.0)[q]
                        Trig.COS -> doubleArrayOf(1.0, 0.0, -1.0, 0.0)[q]
                        Trig.TAN -> if (q % 2 == 1) throw math() else 0.0
                    }
                }
                return raw(fn, Math.toRadians(a))
            }
            val v = raw(fn, x)
            return if (abs(v) < 1E-15) 0.0 else v
        }

        private fun raw(fn: Trig, radians: Double): Double = when (fn) {
            Trig.SIN -> Math.sin(radians)
            Trig.COS -> Math.cos(radians)
            Trig.TAN -> Math.tan(radians)
        }

        private fun math() = CalcException(CalcError.MATH)
    }

    private const val MAX_VALUE = 1E100
    private const val MIN_VALUE = 1E-99
    private const val EXACT_ANGLE_TOLERANCE = 1E-9
}
