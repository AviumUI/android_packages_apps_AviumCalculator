/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.calculator.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

enum class AngleMode {
    DEG,
    RAD,
}

enum class MathErrorKind {
    DIVISION_BY_ZERO,
    DOMAIN_ERROR,
    SYNTAX_ERROR,
    OVERFLOW,
}

sealed interface EvalResult {
    data class Success(
        val value: BigDecimal,
        val formatted: String,
    ) : EvalResult

    data class Error(
        val kind: MathErrorKind,
    ) : EvalResult

    data object Empty : EvalResult
}

/**
 * High-precision recursive-descent mathematical expression parser and evaluator.
 *
 * Uses IEEE 754 decimal128 (34 significant digits) BigDecimal arithmetic internally
 * to eliminate binary floating-point representation errors (e.g., 0.1 + 0.2 = 0.3).
 */
object MathEngine {

    private val MC_CALC = MathContext(34, RoundingMode.HALF_EVEN)
    private val MC_DISPLAY = MathContext(15, RoundingMode.HALF_EVEN)

    private val PI_BD = BigDecimal("3.1415926535897932384626433832795029")
    private val E_BD = BigDecimal("2.7182818284590452353602874713526625")
    private val HUNDRED = BigDecimal("100")
    private val TWO = BigDecimal("2")
    private val SCI_HIGH_THRESHOLD = BigDecimal("1E12")
    private val SCI_LOW_THRESHOLD = BigDecimal("1E-9")
    private val MAX_ABS_VALUE = BigDecimal("1E308")
    private const val MAX_FACTORIAL = 170
    private const val MAX_INT_EXPONENT = 10_000
    private const val ZERO_SNAP_EPSILON = 1e-14

    private class CalcException(val kind: MathErrorKind) : RuntimeException()

    private sealed interface Token {
        data class Number(val value: BigDecimal) : Token
        data class Func(val name: String) : Token
        data class Const(val name: String) : Token
        data class Op(val symbol: Char) : Token // +, -, *, /, ^, %, !, √
        data object LParen : Token
        data object RParen : Token
    }

    private data class TermValue(
        val value: BigDecimal,
        val isDirectPercent: Boolean = false,
    )

    fun evaluate(expression: String, angleMode: AngleMode = AngleMode.DEG): EvalResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return EvalResult.Empty

        return try {
            val tokens = tokenize(trimmed)
            if (tokens.isEmpty()) return EvalResult.Empty
            val parser = Parser(tokens, angleMode)
            val result = parser.parseExpression()
            if (parser.hasRemaining()) {
                return EvalResult.Error(MathErrorKind.SYNTAX_ERROR)
            }
            val checked = checkBounds(result)
            EvalResult.Success(checked, formatResult(checked))
        } catch (e: CalcException) {
            EvalResult.Error(e.kind)
        } catch (_: ArithmeticException) {
            EvalResult.Error(MathErrorKind.OVERFLOW)
        } catch (_: NumberFormatException) {
            EvalResult.Error(MathErrorKind.SYNTAX_ERROR)
        }
    }

    /**
     * Evaluates an expression as a live preview while typing.
     * Strips trailing incomplete binary operators and ignores incomplete expressions gracefully.
     */
    fun evaluatePreview(expression: String, angleMode: AngleMode = AngleMode.DEG): EvalResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return EvalResult.Empty

        // Skip preview if the input is only a single bare number without operators/functions
        val tokens = try {
            tokenize(trimmed)
        } catch (_: CalcException) {
            return EvalResult.Empty
        }
        if (tokens.isEmpty()) return EvalResult.Empty
        if (tokens.size == 1 && tokens[0] is Token.Number) return EvalResult.Empty
        if (tokens.size == 2 && tokens[0] is Token.Op && (tokens[0] as Token.Op).symbol == '-' && tokens[1] is Token.Number) {
            return EvalResult.Empty
        }

        // Trim trailing binary operators for smoother live preview while entering
        val cleaned = trimmed.trimEnd { it == '+' || it == '-' || it == '−' || it == '×' || it == '*' || it == '÷' || it == '/' || it == '^' }
        if (cleaned.isEmpty()) return EvalResult.Empty
        val cleanedTokens = try {
            tokenize(cleaned)
        } catch (_: CalcException) {
            return EvalResult.Empty
        }
        if (cleanedTokens.size == 1 && cleanedTokens[0] is Token.Number) return EvalResult.Empty

        return evaluate(cleaned, angleMode)
    }

    fun formatResult(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"

        val rounded = value.round(MC_DISPLAY).stripTrailingZeros()
        if (rounded.compareTo(BigDecimal.ZERO) == 0) return "0"

        val negative = rounded.signum() < 0
        val absVal = rounded.abs()

        val raw = if (absVal >= SCI_HIGH_THRESHOLD || absVal < SCI_LOW_THRESHOLD) {
            formatScientific(absVal)
        } else {
            formatPlainWithGrouping(absVal)
        }
        return if (negative) "−$raw" else raw
    }

    private fun formatScientific(absVal: BigDecimal): String {
        val sci = absVal.round(MathContext(10, RoundingMode.HALF_EVEN)).stripTrailingZeros()
        val exp = sci.precision() - sci.scale() - 1
        val mantissa = sci.movePointLeft(exp).stripTrailingZeros().toPlainString()
        return "${mantissa}E$exp"
    }

    private fun formatPlainWithGrouping(absVal: BigDecimal): String {
        val plain = absVal.toPlainString()
        val dotIdx = plain.indexOf('.')
        val intPart = if (dotIdx >= 0) plain.substring(0, dotIdx) else plain
        val fracPart = if (dotIdx >= 0) plain.substring(dotIdx) else ""

        if (intPart.length <= 3) return plain

        val sb = StringBuilder(intPart.length + intPart.length / 3 + fracPart.length)
        val firstGroup = intPart.length % 3
        if (firstGroup > 0) {
            sb.append(intPart, 0, firstGroup)
            if (intPart.length > firstGroup) sb.append(',')
        }
        var i = firstGroup
        while (i < intPart.length) {
            sb.append(intPart, i, i + 3)
            i += 3
            if (i < intPart.length) sb.append(',')
        }
        sb.append(fracPart)
        return sb.toString()
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = ArrayList<Token>()
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            when {
                ch.isWhitespace() || ch == ',' -> i++

                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var hasDot = false
                    while (i < n && (input[i].isDigit() || input[i] == '.' || input[i] == ',')) {
                        if (input[i] == '.') {
                            if (hasDot) throw CalcException(MathErrorKind.SYNTAX_ERROR)
                            hasDot = true
                        }
                        i++
                    }
                    // Support scientific notation literals like 1.5E12 or 3.2E-4 (from reused results)
                    if (i < n && input[i] == 'E') {
                        val ePos = i
                        var j = i + 1
                        if (j < n && (input[j] == '+' || input[j] == '-' || input[j] == '−')) {
                            j++
                        }
                        val expDigitsStart = j
                        while (j < n && input[j].isDigit()) j++
                        if (j > expDigitsStart) {
                            i = j
                        } else {
                            i = ePos
                        }
                    }
                    val rawNum = input.substring(start, i)
                        .replace(",", "")
                        .replace('−', '-')
                    if (rawNum == "." || rawNum.isEmpty()) {
                        throw CalcException(MathErrorKind.SYNTAX_ERROR)
                    }
                    val bd = try {
                        BigDecimal(rawNum)
                    } catch (_: NumberFormatException) {
                        throw CalcException(MathErrorKind.SYNTAX_ERROR)
                    }
                    tokens.add(Token.Number(bd))
                }

                ch == '+' -> {
                    tokens.add(Token.Op('+'))
                    i++
                }

                ch == '-' || ch == '−' -> {
                    tokens.add(Token.Op('-'))
                    i++
                }

                ch == '*' || ch == '×' -> {
                    tokens.add(Token.Op('*'))
                    i++
                }

                ch == '/' || ch == '÷' -> {
                    tokens.add(Token.Op('/'))
                    i++
                }

                ch == '^' -> {
                    tokens.add(Token.Op('^'))
                    i++
                }

                ch == '%' -> {
                    tokens.add(Token.Op('%'))
                    i++
                }

                ch == '!' -> {
                    tokens.add(Token.Op('!'))
                    i++
                }

                ch == '√' -> {
                    tokens.add(Token.Op('√'))
                    i++
                }

                ch == '²' -> {
                    tokens.add(Token.Op('^'))
                    tokens.add(Token.Number(TWO))
                    i++
                }

                ch == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }

                ch == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }

                ch == 'π' -> {
                    tokens.add(Token.Const("pi"))
                    i++
                }

                ch.isLetter() -> {
                    val start = i
                    while (i < n && input[i].isLetter()) i++
                    // Handle inverse trig superscripts like sin⁻¹
                    var isInverseSuffix = false
                    if (i + 1 < n && input[i] == '⁻' && input[i + 1] == '¹') {
                        isInverseSuffix = true
                        i += 2
                    }
                    val word = input.substring(start, i)
                    val lower = word.lowercase()
                    when {
                        isInverseSuffix && lower.startsWith("sin") -> tokens.add(Token.Func("asin"))
                        isInverseSuffix && lower.startsWith("cos") -> tokens.add(Token.Func("acos"))
                        isInverseSuffix && lower.startsWith("tan") -> tokens.add(Token.Func("atan"))
                        lower == "pi" -> tokens.add(Token.Const("pi"))
                        lower == "e" -> tokens.add(Token.Const("e"))
                        lower in VALID_FUNCTIONS -> tokens.add(Token.Func(lower))
                        else -> {
                            // Support adjacent constants/functions like "ee" or "esin(30)"
                            var consumed = false
                            if (lower.startsWith("e") && lower.length > 1) {
                                tokens.add(Token.Const("e"))
                                i = start + 1
                                consumed = true
                            }
                            if (!consumed) throw CalcException(MathErrorKind.SYNTAX_ERROR)
                        }
                    }
                }

                else -> throw CalcException(MathErrorKind.SYNTAX_ERROR)
            }
        }

        return insertImplicitMultiplication(tokens)
    }

    private fun insertImplicitMultiplication(raw: List<Token>): List<Token> {
        if (raw.size <= 1) return raw
        val result = ArrayList<Token>(raw.size + 4)
        for (idx in raw.indices) {
            val curr = raw[idx]
            if (result.isNotEmpty()) {
                val prev = result.last()
                val prevEndsValue = prev is Token.Number ||
                    prev is Token.Const ||
                    prev is Token.RParen ||
                    (prev is Token.Op && (prev.symbol == '!' || prev.symbol == '%'))
                val currStartsValue = curr is Token.Number ||
                    curr is Token.Const ||
                    curr is Token.Func ||
                    curr is Token.LParen ||
                    (curr is Token.Op && curr.symbol == '√')
                if (prevEndsValue && currStartsValue) {
                    result.add(Token.Op('*'))
                }
            }
            result.add(curr)
        }
        return result
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode,
    ) {
        private var pos = 0

        fun hasRemaining(): Boolean = pos < tokens.size

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): BigDecimal = parseAdditive().value

        private fun parseAdditive(): TermValue {
            var left = parseMultiplicative()
            while (true) {
                val op = peek() as? Token.Op ?: break
                if (op.symbol != '+' && op.symbol != '-') break
                consume()
                val right = parseMultiplicative()
                val combined = if (right.isDirectPercent) {
                    val delta = left.value.multiply(right.value, MC_CALC)
                    if (op.symbol == '+') {
                        left.value.add(delta, MC_CALC)
                    } else {
                        left.value.subtract(delta, MC_CALC)
                    }
                } else {
                    if (op.symbol == '+') {
                        left.value.add(right.value, MC_CALC)
                    } else {
                        left.value.subtract(right.value, MC_CALC)
                    }
                }
                left = TermValue(checkBounds(combined), isDirectPercent = false)
            }
            return left
        }

        private fun parseMultiplicative(): TermValue {
            var left = parseUnary()
            while (true) {
                val op = peek() as? Token.Op ?: break
                if (op.symbol != '*' && op.symbol != '/') break
                consume()
                val right = parseUnary()
                val combined = if (op.symbol == '*') {
                    left.value.multiply(right.value, MC_CALC)
                } else {
                    if (right.value.compareTo(BigDecimal.ZERO) == 0) {
                        throw CalcException(MathErrorKind.DIVISION_BY_ZERO)
                    }
                    left.value.divide(right.value, MC_CALC)
                }
                left = TermValue(checkBounds(combined), isDirectPercent = false)
            }
            return left
        }

        private fun parseUnary(): TermValue {
            val tok = peek()
            if (tok is Token.Op) {
                when (tok.symbol) {
                    '+' -> {
                        consume()
                        return parseUnary()
                    }
                    '-' -> {
                        consume()
                        val inner = parseUnary()
                        return TermValue(inner.value.negate(), inner.isDirectPercent)
                    }
                    '√' -> {
                        consume()
                        val inner = parseUnary()
                        return TermValue(bigSqrt(inner.value), isDirectPercent = false)
                    }
                }
            }
            return parsePower()
        }

        private fun parsePower(): TermValue {
            val base = parsePostfix()
            val tok = peek()
            if (tok is Token.Op && tok.symbol == '^') {
                consume()
                val exponent = parseUnary()
                return TermValue(bigPow(base.value, exponent.value), isDirectPercent = false)
            }
            return base
        }

        private fun parsePostfix(): TermValue {
            var term = parsePrimary()
            while (true) {
                val tok = peek() as? Token.Op ?: break
                when (tok.symbol) {
                    '%' -> {
                        consume()
                        term = TermValue(
                            value = term.value.divide(HUNDRED, MC_CALC),
                            isDirectPercent = true,
                        )
                    }
                    '!' -> {
                        consume()
                        term = TermValue(
                            value = bigFactorial(term.value),
                            isDirectPercent = false,
                        )
                    }
                    else -> break
                }
            }
            return term
        }

        private fun parsePrimary(): TermValue {
            val tok = peek() ?: throw CalcException(MathErrorKind.SYNTAX_ERROR)
            return when (tok) {
                is Token.Number -> {
                    consume()
                    TermValue(tok.value)
                }
                is Token.Const -> {
                    consume()
                    val value = when (tok.name) {
                        "pi" -> PI_BD
                        "e" -> E_BD
                        else -> throw CalcException(MathErrorKind.SYNTAX_ERROR)
                    }
                    TermValue(value)
                }
                is Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    // Auto-balance trailing unclosed parenthesis at EOF
                    if (peek() == Token.RParen) {
                        consume()
                    } else if (hasRemaining()) {
                        throw CalcException(MathErrorKind.SYNTAX_ERROR)
                    }
                    TermValue(inner)
                }
                is Token.Func -> {
                    consume()
                    val arg = if (peek() == Token.LParen) {
                        consume()
                        val v = parseExpression()
                        if (peek() == Token.RParen) {
                            consume()
                        } else if (hasRemaining()) {
                            throw CalcException(MathErrorKind.SYNTAX_ERROR)
                        }
                        v
                    } else {
                        parseUnary().value
                    }
                    TermValue(applyFunction(tok.name, arg, angleMode))
                }
                else -> throw CalcException(MathErrorKind.SYNTAX_ERROR)
            }
        }
    }

    private val VALID_FUNCTIONS = setOf(
        "sin", "cos", "tan",
        "asin", "acos", "atan",
        "ln", "log", "sqrt", "abs", "exp",
    )

    private fun applyFunction(name: String, arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        return when (name) {
            "sqrt" -> bigSqrt(arg)
            "abs" -> arg.abs()
            "sin" -> evalSin(arg, angleMode)
            "cos" -> evalCos(arg, angleMode)
            "tan" -> evalTan(arg, angleMode)
            "asin" -> {
                val d = arg.toDouble()
                if (d < -1.0 || d > 1.0 || d.isNaN()) throw CalcException(MathErrorKind.DOMAIN_ERROR)
                val rad = asin(d)
                toOutputAngle(rad, angleMode)
            }
            "acos" -> {
                val d = arg.toDouble()
                if (d < -1.0 || d > 1.0 || d.isNaN()) throw CalcException(MathErrorKind.DOMAIN_ERROR)
                val rad = acos(d)
                toOutputAngle(rad, angleMode)
            }
            "atan" -> {
                val d = arg.toDouble()
                if (d.isNaN()) throw CalcException(MathErrorKind.DOMAIN_ERROR)
                val rad = atan(d)
                toOutputAngle(rad, angleMode)
            }
            "ln" -> {
                if (arg.signum() <= 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)
                val res = ln(arg.toDouble())
                fromFiniteDouble(res)
            }
            "log" -> {
                if (arg.signum() <= 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)
                val res = log10(arg.toDouble())
                fromFiniteDouble(res)
            }
            "exp" -> {
                val d = arg.toDouble()
                if (d > 709.0) throw CalcException(MathErrorKind.OVERFLOW)
                fromFiniteDouble(exp(d))
            }
            else -> throw CalcException(MathErrorKind.SYNTAX_ERROR)
        }
    }

    private fun evalSin(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (angleMode == AngleMode.DEG) {
            val norm = normalizeDegrees(arg)
            exactSinDeg(norm)?.let { return it }
            return fromFiniteDouble(sin(Math.toRadians(norm.toDouble())))
        }
        val res = sin(arg.toDouble())
        return fromFiniteDouble(if (abs(res) < ZERO_SNAP_EPSILON) 0.0 else res)
    }

    private fun evalCos(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (angleMode == AngleMode.DEG) {
            return evalSin(BigDecimal("90").subtract(arg, MC_CALC), AngleMode.DEG)
        }
        val res = cos(arg.toDouble())
        return fromFiniteDouble(if (abs(res) < ZERO_SNAP_EPSILON) 0.0 else res)
    }

    private fun evalTan(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (angleMode == AngleMode.DEG) {
            val norm = normalizeDegrees(arg)
            if (norm.compareTo(BigDecimal("90")) == 0 || norm.compareTo(BigDecimal("270")) == 0) {
                throw CalcException(MathErrorKind.DOMAIN_ERROR)
            }
            if (norm.compareTo(BigDecimal.ZERO) == 0 || norm.compareTo(BigDecimal("180")) == 0) {
                return BigDecimal.ZERO
            }
            if (norm.compareTo(BigDecimal("45")) == 0 || norm.compareTo(BigDecimal("225")) == 0) {
                return BigDecimal.ONE
            }
            if (norm.compareTo(BigDecimal("135")) == 0 || norm.compareTo(BigDecimal("315")) == 0) {
                return BigDecimal("-1")
            }
            return fromFiniteDouble(tan(Math.toRadians(norm.toDouble())))
        }
        val rad = arg.toDouble()
        if (abs(cos(rad)) < ZERO_SNAP_EPSILON) {
            throw CalcException(MathErrorKind.DOMAIN_ERROR)
        }
        val res = tan(rad)
        return fromFiniteDouble(if (abs(res) < ZERO_SNAP_EPSILON) 0.0 else res)
    }

    private fun normalizeDegrees(deg: BigDecimal): BigDecimal {
        val circle = BigDecimal("360")
        var rem = deg.remainder(circle, MC_CALC)
        if (rem.signum() < 0) rem = rem.add(circle, MC_CALC)
        if (rem.compareTo(circle) == 0) rem = BigDecimal.ZERO
        return rem
    }

    private fun exactSinDeg(normDeg: BigDecimal): BigDecimal? {
        return when {
            normDeg.compareTo(BigDecimal.ZERO) == 0 || normDeg.compareTo(BigDecimal("180")) == 0 -> BigDecimal.ZERO
            normDeg.compareTo(BigDecimal("90")) == 0 -> BigDecimal.ONE
            normDeg.compareTo(BigDecimal("270")) == 0 -> BigDecimal("-1")
            normDeg.compareTo(BigDecimal("30")) == 0 || normDeg.compareTo(BigDecimal("150")) == 0 -> BigDecimal("0.5")
            normDeg.compareTo(BigDecimal("210")) == 0 || normDeg.compareTo(BigDecimal("330")) == 0 -> BigDecimal("-0.5")
            else -> null
        }
    }

    private fun toOutputAngle(radians: Double, angleMode: AngleMode): BigDecimal {
        val v = if (angleMode == AngleMode.DEG) Math.toDegrees(radians) else radians
        return fromFiniteDouble(if (abs(v) < ZERO_SNAP_EPSILON) 0.0 else v)
    }

    private fun fromFiniteDouble(d: Double): BigDecimal {
        if (d.isNaN()) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (d.isInfinite()) throw CalcException(MathErrorKind.OVERFLOW)
        val bd = BigDecimal.valueOf(d)
        return checkBounds(bd)
    }

    /**
     * Pure-Kotlin 34-digit Newton-Raphson square root (compatible with API 31+).
     */
    private fun bigSqrt(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (x.signum() == 0) return BigDecimal.ZERO

        var guess = BigDecimal.valueOf(kotlin.math.sqrt(x.toDouble()))
        if (guess.signum() <= 0 || guess.toDouble().isInfinite() || guess.toDouble().isNaN()) {
            guess = BigDecimal.ONE
        }
        val mc = MathContext(38, RoundingMode.HALF_EVEN)
        repeat(10) {
            val next = guess.add(x.divide(guess, mc), mc).divide(TWO, mc)
            if (next.compareTo(guess) == 0) return next.round(MC_CALC)
            guess = next
        }
        return guess.round(MC_CALC)
    }

    private fun bigPow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        if (exponent.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
        if (base.compareTo(BigDecimal.ZERO) == 0) {
            if (exponent.signum() < 0) throw CalcException(MathErrorKind.DIVISION_BY_ZERO)
            return BigDecimal.ZERO
        }

        val strippedExp = exponent.stripTrailingZeros()
        if (strippedExp.scale() <= 0) {
            val intExp = try {
                strippedExp.intValueExact()
            } catch (_: ArithmeticException) {
                throw CalcException(MathErrorKind.OVERFLOW)
            }
            if (abs(intExp) <= MAX_INT_EXPONENT) {
                return checkBounds(bigIntPow(base, intExp))
            }
        }

        if (base.signum() < 0) {
            throw CalcException(MathErrorKind.DOMAIN_ERROR)
        }

        val res = base.toDouble().pow(exponent.toDouble())
        return fromFiniteDouble(res)
    }

    private fun bigIntPow(base: BigDecimal, exp: Int): BigDecimal {
        if (exp == 0) return BigDecimal.ONE
        val neg = exp < 0
        var n = abs(exp)
        var result = BigDecimal.ONE
        var current = base
        while (n > 0) {
            if ((n and 1) == 1) {
                result = checkBounds(result.multiply(current, MC_CALC))
            }
            n = n ushr 1
            if (n > 0) {
                current = checkBounds(current.multiply(current, MC_CALC))
            }
        }
        return if (neg) BigDecimal.ONE.divide(result, MC_CALC) else result
    }

    private fun bigFactorial(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        val stripped = x.stripTrailingZeros()
        if (stripped.scale() > 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)

        val n = try {
            stripped.intValueExact()
        } catch (_: ArithmeticException) {
            throw CalcException(MathErrorKind.OVERFLOW)
        }
        if (n > MAX_FACTORIAL) throw CalcException(MathErrorKind.OVERFLOW)

        var acc = BigDecimal.ONE
        for (k in 2..n) {
            acc = acc.multiply(BigDecimal.valueOf(k.toLong()), MC_CALC)
        }
        return checkBounds(acc)
    }

    private fun checkBounds(v: BigDecimal): BigDecimal {
        if (v.abs() > MAX_ABS_VALUE) {
            throw CalcException(MathErrorKind.OVERFLOW)
        }
        return v
    }
}
