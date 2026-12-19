package com.praveen.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class CalcException(message: String) : Exception(message)

/**
 * Recursive-descent expression evaluator.
 *
 * Supports + − × ÷ ^ ! %, parentheses, implicit multiplication ("2(3)", "2π"),
 * sin cos tan (and their inverses), ln, log, √, π and e.
 * "200+10%" behaves like a phone calculator (= 220).
 */
class Evaluator(private val degrees: Boolean) {

    private data class Num(val value: Double, val isPercent: Boolean = false)

    private var src = ""
    private var pos = 0

    fun evaluate(expression: String): Double {
        try {
            src = prepare(expression)
            pos = 0
            if (src.isEmpty()) throw CalcException("Format error")
            val result = parseExpression()
            if (pos < src.length) throw CalcException("Format error")
            val v = result.value
            if (v.isNaN()) throw CalcException("Math error")
            if (v.isInfinite()) throw CalcException("Overflow")
            return v
        } catch (e: CalcException) {
            throw e
        } catch (e: StackOverflowError) {
            throw CalcException("Format error")
        } catch (e: Exception) {
            throw CalcException("Format error")
        }
    }

    // ---- preparation -----------------------------------------------------

    /** Drops dangling operators and closes any open parentheses. */
    private fun prepare(raw: String): String {
        var s = raw.replace(" ", "")
        while (s.isNotEmpty() && s.last() in "+−-×÷*/^") s = s.dropLast(1)
        val open = s.count { it == '(' } - s.count { it == ')' }
        if (open > 0) s += ")".repeat(open)
        return s
    }

    private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'

    // ---- grammar ---------------------------------------------------------

    private fun parseExpression(): Num {
        var left = parseTerm()
        while (true) {
            val c = peek()
            if (c == '+' || c == '−' || c == '-') {
                pos++
                val right = parseTerm()
                // "200 + 10%" means 200 + 10% of 200
                val rv = if (right.isPercent) left.value * right.value else right.value
                left = Num(if (c == '+') left.value + rv else left.value - rv)
            } else break
        }
        return left
    }

    private fun parseTerm(): Num {
        var left = parseUnary()
        while (true) {
            val c = peek()
            when {
                c == '×' || c == '*' -> {
                    pos++
                    left = Num(left.value * parseUnary().value)
                }
                c == '÷' || c == '/' -> {
                    pos++
                    val r = parseUnary().value
                    if (r == 0.0) throw CalcException("Can't divide by 0")
                    left = Num(left.value / r)
                }
                startsPrimary(c) -> left = Num(left.value * parseUnary().value) // implicit ×
                else -> return left
            }
        }
    }

    private fun startsPrimary(c: Char): Boolean =
        c in '0'..'9' || c == '.' || c == '(' || c == 'π' || c == '√' || c.isLetter()

    private fun parseUnary(): Num {
        return when (peek()) {
            '−', '-' -> {
                pos++
                val v = parseUnary()
                Num(-v.value, v.isPercent)
            }
            '+' -> {
                pos++
                parseUnary()
            }
            else -> parsePower()
        }
    }

    private fun parsePower(): Num {
        val base = parsePostfix()
        if (peek() == '^') {
            pos++
            val exponent = parseUnary() // right-associative, allows 2^−3
            val r = base.value.pow(exponent.value)
            if (r.isNaN()) throw CalcException("Math error")
            return Num(r)
        }
        return base
    }

    private fun parsePostfix(): Num {
        var v = parsePrimary()
        while (true) {
            when (peek()) {
                '!' -> {
                    pos++
                    v = Num(factorial(v.value))
                }
                '%' -> {
                    pos++
                    v = Num(v.value / 100.0, true)
                }
                else -> return v
            }
        }
    }

    private fun parsePrimary(): Num {
        val c = peek()
        when {
            c in '0'..'9' || c == '.' -> return Num(parseNumber())
            c == '(' -> return Num(parseParenthesized())
            c == 'π' -> {
                pos++
                return Num(PI)
            }
            c == '√' -> {
                pos++
                val arg = if (peek() == '(') parseParenthesized() else parsePostfix().value
                return Num(applyFunction("√", arg))
            }
        }
        for (name in FUNCTIONS) {
            if (src.startsWith(name, pos)) {
                pos += name.length
                if (peek() != '(') throw CalcException("Format error")
                return Num(applyFunction(name, parseParenthesized()))
            }
        }
        if (c == 'e') {
            pos++
            return Num(E)
        }
        throw CalcException("Format error")
    }

    private fun parseParenthesized(): Double {
        if (peek() != '(') throw CalcException("Format error")
        pos++
        val inner = parseExpression()
        if (peek() != ')') throw CalcException("Format error")
        pos++
        return inner.value
    }

    private fun parseNumber(): Double {
        val start = pos
        var dots = 0
        while (pos < src.length && (src[pos] in '0'..'9' || src[pos] == '.')) {
            if (src[pos] == '.') dots++
            pos++
        }
        if (dots > 1) throw CalcException("Format error")
        // optional scientific exponent, e.g. 1.5E20 or 2E−5 (produced by the formatter)
        if (peek() == 'E') {
            var p = pos + 1
            if (p < src.length && (src[p] == '−' || src[p] == '-' || src[p] == '+')) p++
            if (p < src.length && src[p] in '0'..'9') {
                while (p < src.length && src[p] in '0'..'9') p++
                pos = p
            }
        }
        val text = src.substring(start, pos).replace('−', '-')
        if (text == ".") throw CalcException("Format error")
        return text.toDouble()
    }

    // ---- math ------------------------------------------------------------

    private fun toRad(x: Double) = if (degrees) Math.toRadians(x) else x
    private fun fromRad(x: Double) = if (degrees) Math.toDegrees(x) else x
    private fun clean(v: Double) = if (abs(v) < 1e-14) 0.0 else v

    private fun applyFunction(name: String, x: Double): Double = when (name) {
        "sin" -> clean(sin(toRad(x)))
        "cos" -> clean(cos(toRad(x)))
        "tan" -> {
            val c = cos(toRad(x))
            if (abs(c) < 1e-14) throw CalcException("Math error")
            clean(sin(toRad(x)) / c)
        }
        "sin⁻¹" -> {
            if (x < -1.0 || x > 1.0) throw CalcException("Math error")
            fromRad(asin(x))
        }
        "cos⁻¹" -> {
            if (x < -1.0 || x > 1.0) throw CalcException("Math error")
            fromRad(acos(x))
        }
        "tan⁻¹" -> fromRad(atan(x))
        "ln" -> {
            if (x <= 0.0) throw CalcException("Math error")
            ln(x)
        }
        "log" -> {
            if (x <= 0.0) throw CalcException("Math error")
            log10(x)
        }
        "√" -> {
            if (x < 0.0) throw CalcException("Math error")
            sqrt(x)
        }
        else -> throw CalcException("Format error")
    }

    private fun factorial(x: Double): Double {
        if (x < 0.0 || x != Math.floor(x) || x > 170.0) throw CalcException("Math error")
        var r = 1.0
        for (i in 2..x.toInt()) r *= i
        return r
    }

    companion object {
        private val FUNCTIONS = listOf("sin⁻¹", "cos⁻¹", "tan⁻¹", "sin", "cos", "tan", "ln", "log")

        /** Formats to 12 significant digits, trimming float noise (0.1+0.2 → 0.3). */
        fun format(value: Double): String {
            if (value == 0.0 || value.isNaN() || value.isInfinite()) return "0"
            val rounded = BigDecimal(value).round(MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros()
            val magnitude = rounded.abs()
            val text = if (magnitude >= BigDecimal("1E15") || magnitude < BigDecimal("1E-9")) {
                val exp = rounded.precision() - rounded.scale() - 1
                val mantissa = rounded.movePointLeft(exp).stripTrailingZeros().toPlainString()
                mantissa + "E" + (if (exp < 0) "-" else "") + abs(exp)
            } else {
                rounded.toPlainString()
            }
            return text.replace('-', '−')
        }

        /** Inserts thousands separators into the integer parts of numbers (display only). */
        fun group(expression: String): String =
            Regex("(?<![0-9.E])[0-9]{4,}").replace(expression) { m ->
                m.value.reversed().chunked(3).joinToString(",").reversed()
            }
    }
}
