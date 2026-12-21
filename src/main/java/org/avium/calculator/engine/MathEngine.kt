/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.calculator.engine

import java.math.BigDecimal
import java.math.BigInteger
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
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleMode(val storageKey: String) {
    DEG("DEG"),
    RAD("RAD");

    companion object {
        fun fromKey(key: String?): AngleMode =
            entries.firstOrNull { it.storageKey == key } ?: DEG
    }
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
    private val HALF_PI_BD = PI_BD.divide(BigDecimal("2"), MC_CALC)
    private val E_BD = BigDecimal("2.7182818284590452353602874713526625")
    private val LN10_BD = BigDecimal("2.3025850929940456840179914546843642")
    private val DEG_PER_RAD_BD = BigDecimal("180").divide(PI_BD, MC_CALC)
    private val HUNDRED = BigDecimal("100")
    private val TWO = BigDecimal("2")
    private val HALF = BigDecimal("0.5")
    private val NEG_ONE = BigDecimal("-1")
    private val CIRCLE_DEG = BigDecimal("360")
    private val RIGHT_ANGLE_DEG = BigDecimal("90")
    private val FOUR_BI = BigInteger.valueOf(4L)
    private val SCI_HIGH_THRESHOLD = BigDecimal("1E12")
    private val SCI_LOW_THRESHOLD = BigDecimal("1E-9")
    private val MAX_ABS_VALUE = BigDecimal("1E308")
    private val RAD_EXACT_LIMIT = BigDecimal("1E12")
    private val RAD_SNAP_REL_TOL = BigDecimal("1E-25")
    private val TINY_ANGLE_THRESHOLD = BigDecimal("1E-100")
    private const val MAX_LOG10_VALUE = 308.0
    private const val MIN_LOG10_VALUE = -9999.0
    private const val MAX_FACTORIAL = 170
    private const val MAX_INT_EXPONENT = 10_000
    private const val MAX_PARSE_DEPTH = 128

    private class CalcException(val kind: MathErrorKind) : RuntimeException()

    private sealed interface Token {
        data class Number(val value: BigDecimal) : Token
        data class Func(val name: String) : Token
        data class Const(val name: String) : Token
        data class Op(val symbol: Char) : Token // +, -, *, /, ^, %, !, ²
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

        val tokens = try {
            tokenize(trimmed)
        } catch (_: CalcException) {
            return EvalResult.Empty
        }
        if (tokens.isEmpty() || isSingleNumber(tokens)) return EvalResult.Empty

        // Trim trailing binary operators for smoother live preview while entering
        val cleaned = trimmed.trimEnd {
            it == '+' || it == '-' || it == '−' || it == '×' || it == '*' || it == '÷' || it == '/' || it == '^'
        }
        if (cleaned.isEmpty()) return EvalResult.Empty
        val cleanedTokens = try {
            tokenize(cleaned)
        } catch (_: CalcException) {
            return EvalResult.Empty
        }
        if (cleanedTokens.isEmpty() || isSingleNumber(cleanedTokens)) return EvalResult.Empty

        return evaluate(cleaned, angleMode)
    }

    private fun isSingleNumber(tokens: List<Token>): Boolean {
        if (tokens.size == 1 && tokens[0] is Token.Number) return true
        if (tokens.size == 2 &&
            tokens[0] is Token.Op &&
            (tokens[0] as Token.Op).symbol == '-' &&
            tokens[1] is Token.Number
        ) {
            return true
        }
        return false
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
        val exp = sci.precision().toLong() - sci.scale().toLong() - 1L
        if (exp < MIN_LOG10_VALUE.toLong()) return "0"
        val expInt = exp.toInt()
        val mantissa = sci.movePointLeft(expInt).stripTrailingZeros().toPlainString()
        return "${mantissa}E$expInt"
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

    private fun isAsciiLetter(ch: Char): Boolean = ch in 'a'..'z' || ch in 'A'..'Z'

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
                    val mantissaEnd = i
                    var expSign = 1
                    var expDigitsStr: String? = null

                    // Support scientific notation literals like 1.5E12 or 3.2E-4 (from reused results)
                    if (i < n && input[i] == 'E') {
                        val ePos = i
                        var j = i + 1
                        if (j < n && (input[j] == '+' || input[j] == '-' || input[j] == '−')) {
                            if (input[j] == '-' || input[j] == '−') expSign = -1
                            j++
                        }
                        val expDigitsStart = j
                        while (j < n && input[j].isDigit()) j++
                        if (j > expDigitsStart) {
                            expDigitsStr = input.substring(expDigitsStart, j)
                            i = j
                        } else {
                            i = ePos
                        }
                    }

                    val mantissaRaw = input.substring(start, mantissaEnd).replace(",", "")
                    if (mantissaRaw == "." || mantissaRaw.isEmpty()) {
                        throw CalcException(MathErrorKind.SYNTAX_ERROR)
                    }

                    val bd = if (expDigitsStr != null) {
                        val mantissaBd = try {
                            BigDecimal(mantissaRaw)
                        } catch (_: NumberFormatException) {
                            throw CalcException(MathErrorKind.SYNTAX_ERROR)
                        }
                        if (mantissaBd.signum() == 0) {
                            BigDecimal.ZERO
                        } else {
                            val trimmedExp = expDigitsStr.trimStart('0')
                            val parsedExp = if (trimmedExp.isEmpty()) {
                                0L
                            } else if (trimmedExp.length > 9) {
                                if (expSign > 0) Long.MAX_VALUE else Long.MIN_VALUE
                            } else {
                                expSign * trimmedExp.toLong()
                            }
                            val mantissaExp = mantissaBd.precision().toLong() - mantissaBd.scale().toLong() - 1L
                            val approxTotalExp = when {
                                parsedExp == Long.MAX_VALUE -> Long.MAX_VALUE
                                parsedExp == Long.MIN_VALUE -> Long.MIN_VALUE
                                else -> mantissaExp + parsedExp
                            }
                            when {
                                approxTotalExp > MAX_LOG10_VALUE.toLong() + 1L -> {
                                    throw CalcException(MathErrorKind.OVERFLOW)
                                }
                                approxTotalExp < MIN_LOG10_VALUE.toLong() -> {
                                    BigDecimal.ZERO
                                }
                                else -> {
                                    val rawNum = input.substring(start, i)
                                        .replace(",", "")
                                        .replace('−', '-')
                                    try {
                                        BigDecimal(rawNum)
                                    } catch (_: NumberFormatException) {
                                        throw CalcException(MathErrorKind.SYNTAX_ERROR)
                                    }
                                }
                            }
                        }
                    } else {
                        try {
                            BigDecimal(mantissaRaw)
                        } catch (_: NumberFormatException) {
                            throw CalcException(MathErrorKind.SYNTAX_ERROR)
                        }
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
                    tokens.add(Token.Func("sqrt"))
                    i++
                }

                ch == '²' -> {
                    tokens.add(Token.Op('²'))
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

                isAsciiLetter(ch) -> {
                    val start = i
                    while (i < n && isAsciiLetter(input[i])) i++
                    val alphaEnd = i
                    // Handle inverse trig superscripts like sin⁻¹
                    var isInverseSuffix = false
                    if (i + 1 < n && input[i] == '⁻' && input[i + 1] == '¹') {
                        isInverseSuffix = true
                        i += 2
                    }
                    val baseLower = input.substring(start, alphaEnd).lowercase()
                    when {
                        isInverseSuffix && baseLower == "sin" -> tokens.add(Token.Func("asin"))
                        isInverseSuffix && baseLower == "cos" -> tokens.add(Token.Func("acos"))
                        isInverseSuffix && baseLower == "tan" -> tokens.add(Token.Func("atan"))
                        !isInverseSuffix && baseLower == "pi" -> tokens.add(Token.Const("pi"))
                        !isInverseSuffix && baseLower == "e" -> tokens.add(Token.Const("e"))
                        !isInverseSuffix && baseLower in VALID_FUNCTIONS -> tokens.add(Token.Func(baseLower))
                        else -> {
                            // Support adjacent constants/functions like "ee", "esin(30)", "pisin(30)"
                            when {
                                baseLower.startsWith("e") && baseLower.length > 1 -> {
                                    tokens.add(Token.Const("e"))
                                    i = start + 1
                                }
                                baseLower.startsWith("pi") && baseLower.length > 2 -> {
                                    tokens.add(Token.Const("pi"))
                                    i = start + 2
                                }
                                else -> throw CalcException(MathErrorKind.SYNTAX_ERROR)
                            }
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
                    (prev is Token.Op && (prev.symbol == '!' || prev.symbol == '%' || prev.symbol == '²'))
                val currStartsValue = curr is Token.Number ||
                    curr is Token.Const ||
                    curr is Token.Func ||
                    curr is Token.LParen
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
        private var depth = 0

        fun hasRemaining(): Boolean = pos < tokens.size

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null

        private fun consume(): Token = tokens[pos++]

        private inline fun <T> withDepth(block: () -> T): T {
            if (++depth > MAX_PARSE_DEPTH) {
                throw CalcException(MathErrorKind.SYNTAX_ERROR)
            }
            return try {
                block()
            } finally {
                depth--
            }
        }

        fun parseExpression(): BigDecimal = parseAdditive().value

        private fun parseAdditive(): TermValue {
            var left = parseMultiplicative()
            while (true) {
                val op = peek() as? Token.Op ?: break
                if (op.symbol != '+' && op.symbol != '-') break
                consume()
                val right = parseMultiplicative()
                val scaleByLeft = right.isDirectPercent && !left.isDirectPercent
                val combined = if (scaleByLeft) {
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
                val resultIsPercent = left.isDirectPercent && right.isDirectPercent
                left = TermValue(checkBounds(combined), isDirectPercent = resultIsPercent)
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
                        return withDepth { parseUnary() }
                    }
                    '-' -> {
                        consume()
                        val inner = withDepth { parseUnary() }
                        return TermValue(inner.value.negate(), inner.isDirectPercent)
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
                val exponent = withDepth { parseUnary() }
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
                    '²' -> {
                        consume()
                        term = TermValue(
                            value = checkBounds(term.value.multiply(term.value, MC_CALC)),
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
                    val inner = withDepth { parseExpression() }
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
                        val v = withDepth { parseExpression() }
                        if (peek() == Token.RParen) {
                            consume()
                        } else if (hasRemaining()) {
                            throw CalcException(MathErrorKind.SYNTAX_ERROR)
                        }
                        v
                    } else {
                        withDepth { parseUnary().value }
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
            "asin" -> evalAsin(arg, angleMode)
            "acos" -> evalAcos(arg, angleMode)
            "atan" -> evalAtan(arg, angleMode)
            "ln" -> bigLn(arg)
            "log" -> bigLog10(arg)
            "exp" -> {
                val d = arg.toDouble()
                if (d > 709.8) throw CalcException(MathErrorKind.OVERFLOW)
                if (d < -745.0) return BigDecimal.ZERO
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
        if (arg.signum() == 0) return BigDecimal.ZERO
        if (arg.abs() < TINY_ANGLE_THRESHOLD) return arg
        exactHalfPiMultipleMod4(arg)?.let { quadrant ->
            return when (quadrant) {
                0, 2 -> BigDecimal.ZERO
                1 -> BigDecimal.ONE
                else -> NEG_ONE
            }
        }
        return fromFiniteDouble(sin(arg.toDouble()))
    }

    private fun evalCos(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (angleMode == AngleMode.DEG) {
            val norm = normalizeDegrees(arg)
            return evalSin(RIGHT_ANGLE_DEG.subtract(norm, MC_CALC), AngleMode.DEG)
        }
        if (arg.signum() == 0 || arg.abs() < TINY_ANGLE_THRESHOLD) return BigDecimal.ONE
        exactHalfPiMultipleMod4(arg)?.let { quadrant ->
            return when (quadrant) {
                0 -> BigDecimal.ONE
                1, 3 -> BigDecimal.ZERO
                else -> NEG_ONE
            }
        }
        return fromFiniteDouble(cos(arg.toDouble()))
    }

    private fun evalTan(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (angleMode == AngleMode.DEG) {
            val norm = normalizeDegrees(arg)
            if (norm.compareTo(RIGHT_ANGLE_DEG) == 0 || norm.compareTo(BigDecimal("270")) == 0) {
                throw CalcException(MathErrorKind.DOMAIN_ERROR)
            }
            if (norm.compareTo(BigDecimal.ZERO) == 0 || norm.compareTo(BigDecimal("180")) == 0) {
                return BigDecimal.ZERO
            }
            if (norm.compareTo(BigDecimal("45")) == 0 || norm.compareTo(BigDecimal("225")) == 0) {
                return BigDecimal.ONE
            }
            if (norm.compareTo(BigDecimal("135")) == 0 || norm.compareTo(BigDecimal("315")) == 0) {
                return NEG_ONE
            }
            return fromFiniteDouble(tan(Math.toRadians(norm.toDouble())))
        }
        if (arg.signum() == 0) return BigDecimal.ZERO
        if (arg.abs() < TINY_ANGLE_THRESHOLD) return arg
        exactHalfPiMultipleMod4(arg)?.let { quadrant ->
            if (quadrant == 1 || quadrant == 3) {
                throw CalcException(MathErrorKind.DOMAIN_ERROR)
            }
            return BigDecimal.ZERO
        }
        return fromFiniteDouble(tan(arg.toDouble()))
    }

    private fun evalAsin(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (arg.abs() > BigDecimal.ONE) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (arg.signum() == 0) return BigDecimal.ZERO
        if (angleMode == AngleMode.DEG) {
            when {
                arg.compareTo(BigDecimal.ONE) == 0 -> return RIGHT_ANGLE_DEG
                arg.compareTo(NEG_ONE) == 0 -> return RIGHT_ANGLE_DEG.negate()
                arg.compareTo(HALF) == 0 -> return BigDecimal("30")
                arg.compareTo(HALF.negate()) == 0 -> return BigDecimal("-30")
            }
        }
        if (arg.abs() < TINY_ANGLE_THRESHOLD) {
            return if (angleMode == AngleMode.DEG) arg.multiply(DEG_PER_RAD_BD, MC_CALC) else arg
        }
        return toOutputAngle(asin(arg.toDouble()), angleMode)
    }

    private fun evalAcos(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (arg.abs() > BigDecimal.ONE) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (arg.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        if (angleMode == AngleMode.DEG) {
            when {
                arg.signum() == 0 -> return RIGHT_ANGLE_DEG
                arg.compareTo(NEG_ONE) == 0 -> return BigDecimal("180")
                arg.compareTo(HALF) == 0 -> return BigDecimal("60")
                arg.compareTo(HALF.negate()) == 0 -> return BigDecimal("120")
            }
        }
        return toOutputAngle(acos(arg.toDouble()), angleMode)
    }

    private fun evalAtan(arg: BigDecimal, angleMode: AngleMode): BigDecimal {
        if (arg.signum() == 0) return BigDecimal.ZERO
        if (angleMode == AngleMode.DEG) {
            when {
                arg.compareTo(BigDecimal.ONE) == 0 -> return BigDecimal("45")
                arg.compareTo(NEG_ONE) == 0 -> return BigDecimal("-45")
            }
        }
        if (arg.abs() < TINY_ANGLE_THRESHOLD) {
            return if (angleMode == AngleMode.DEG) arg.multiply(DEG_PER_RAD_BD, MC_CALC) else arg
        }
        return toOutputAngle(atan(arg.toDouble()), angleMode)
    }

    /**
     * Checks whether [rad] is an exact non-zero integer multiple of π/2 within 34-digit
     * BigDecimal tolerance. Returns k mod 4 in 0..3 if matched, else null.
     */
    private fun exactHalfPiMultipleMod4(rad: BigDecimal): Int? {
        val absRad = rad.abs()
        if (absRad > RAD_EXACT_LIMIT) return null
        val q = rad.divide(HALF_PI_BD, MC_CALC)
        val k = q.setScale(0, RoundingMode.HALF_UP)
        if (k.signum() == 0) return null
        val diff = rad.subtract(k.multiply(HALF_PI_BD, MC_CALC), MC_CALC).abs()
        val tol = absRad.multiply(RAD_SNAP_REL_TOL, MC_CALC)
        if (diff <= tol) {
            return k.toBigIntegerExact().mod(FOUR_BI).toInt()
        }
        return null
    }

    private fun normalizeDegrees(deg: BigDecimal): BigDecimal {
        var rem = if (deg.abs() < CIRCLE_DEG) {
            deg
        } else {
            deg.remainder(CIRCLE_DEG)
        }
        if (rem.signum() < 0) rem = rem.add(CIRCLE_DEG, MC_CALC)
        if (rem.compareTo(CIRCLE_DEG) == 0) rem = BigDecimal.ZERO
        return rem
    }

    private fun exactSinDeg(normDeg: BigDecimal): BigDecimal? {
        return when {
            normDeg.compareTo(BigDecimal.ZERO) == 0 || normDeg.compareTo(BigDecimal("180")) == 0 -> BigDecimal.ZERO
            normDeg.compareTo(RIGHT_ANGLE_DEG) == 0 -> BigDecimal.ONE
            normDeg.compareTo(BigDecimal("270")) == 0 -> NEG_ONE
            normDeg.compareTo(BigDecimal("30")) == 0 || normDeg.compareTo(BigDecimal("150")) == 0 -> HALF
            normDeg.compareTo(BigDecimal("210")) == 0 || normDeg.compareTo(BigDecimal("330")) == 0 -> HALF.negate()
            else -> null
        }
    }

    private fun toOutputAngle(radians: Double, angleMode: AngleMode): BigDecimal {
        val v = if (angleMode == AngleMode.DEG) Math.toDegrees(radians) else radians
        return fromFiniteDouble(v)
    }

    private fun fromFiniteDouble(d: Double): BigDecimal {
        if (d.isNaN()) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (d.isInfinite()) throw CalcException(MathErrorKind.OVERFLOW)
        val bd = BigDecimal.valueOf(d)
        return checkBounds(bd)
    }

    private fun bigLn(x: BigDecimal): BigDecimal {
        if (x.signum() <= 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO
        if (x.compareTo(E_BD) == 0) return BigDecimal.ONE

        val exp10 = x.precision().toLong() - x.scale().toLong() - 1L
        val mantissa = x.movePointLeft(exp10.toInt())
        val lnMantissa = BigDecimal.valueOf(ln(mantissa.toDouble()))
        return checkBounds(
            lnMantissa.add(BigDecimal.valueOf(exp10).multiply(LN10_BD, MC_CALC), MC_CALC),
        )
    }

    private fun bigLog10(x: BigDecimal): BigDecimal {
        if (x.signum() <= 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (x.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ZERO

        val exp10 = x.precision().toLong() - x.scale().toLong() - 1L
        val mantissa = x.movePointLeft(exp10.toInt())
        if (mantissa.compareTo(BigDecimal.ONE) == 0) {
            return BigDecimal.valueOf(exp10)
        }
        val logMantissa = BigDecimal.valueOf(log10(mantissa.toDouble()))
        return checkBounds(logMantissa.add(BigDecimal.valueOf(exp10), MC_CALC))
    }

    /**
     * Pure-Kotlin 34-digit Newton-Raphson square root (compatible with API 31+).
     * Scales by 10^(2k) before seeding so arbitrarily small or large values converge in <= 4 steps.
     */
    private fun bigSqrt(x: BigDecimal): BigDecimal {
        if (x.signum() < 0) throw CalcException(MathErrorKind.DOMAIN_ERROR)
        if (x.signum() == 0) return BigDecimal.ZERO

        val rawExp = x.precision().toLong() - x.scale().toLong() - 1L
        val k = Math.floorDiv(rawExp, 2L).toInt()
        val scaled = x.movePointLeft(2 * k)
        var guess = BigDecimal.valueOf(sqrt(scaled.toDouble())).movePointRight(k)
        val mc = MathContext(38, RoundingMode.HALF_EVEN)
        repeat(10) {
            val next = guess.add(x.divide(guess, mc), mc).divide(TWO, mc)
            if (next.compareTo(guess) == 0) return next.round(MC_CALC)
            guess = next
        }
        return guess.round(MC_CALC)
    }

    private fun approxLog10Abs(positive: BigDecimal): Double {
        val exp10 = positive.precision().toLong() - positive.scale().toLong() - 1L
        val mantissa = positive.movePointLeft(exp10.toInt()).toDouble()
        return log10(mantissa) + exp10.toDouble()
    }

    private fun bigPow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        if (exponent.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
        if (base.compareTo(BigDecimal.ZERO) == 0) {
            if (exponent.signum() < 0) throw CalcException(MathErrorKind.DIVISION_BY_ZERO)
            return BigDecimal.ZERO
        }
        if (base.compareTo(BigDecimal.ONE) == 0) return BigDecimal.ONE

        val strippedExp = exponent.stripTrailingZeros()
        val isIntegerExp = strippedExp.scale() <= 0

        if (base.compareTo(NEG_ONE) == 0) {
            if (!isIntegerExp) throw CalcException(MathErrorKind.DOMAIN_ERROR)
            val isOdd = strippedExp.toBigIntegerExact().testBit(0)
            return if (isOdd) NEG_ONE else BigDecimal.ONE
        }

        if (base.signum() < 0 && !isIntegerExp) {
            throw CalcException(MathErrorKind.DOMAIN_ERROR)
        }

        val absBase = base.abs()
        val estLog10 = exponent.toDouble() * approxLog10Abs(absBase)
        if (!estLog10.isNaN()) {
            if (estLog10 > MAX_LOG10_VALUE + 1.0) {
                throw CalcException(MathErrorKind.OVERFLOW)
            }
            if (estLog10 < MIN_LOG10_VALUE) {
                return BigDecimal.ZERO
            }
        }

        if (isIntegerExp) {
            val longExp = try {
                strippedExp.longValueExact()
            } catch (_: ArithmeticException) {
                null
            }
            if (longExp != null && abs(longExp) <= MAX_INT_EXPONENT.toLong()) {
                val intExp = longExp.toInt()
                return checkBounds(bigIntPow(base, intExp, estLog10))
            }
            val mag = fromFiniteDouble(absBase.toDouble().pow(exponent.toDouble()))
            val isOdd = strippedExp.toBigIntegerExact().testBit(0)
            return if (base.signum() < 0 && isOdd) mag.negate() else mag
        }

        val res = absBase.toDouble().pow(exponent.toDouble())
        return fromFiniteDouble(res)
    }

    private fun bigIntPow(base: BigDecimal, exp: Int, estLog10: Double): BigDecimal {
        if (exp == 0) return BigDecimal.ONE
        val neg = exp < 0
        val n = abs(exp.toLong()).toInt()
        if (neg && estLog10 < -300.0) {
            // Avoid intermediate overflow on base^|exp| when result is very small (e.g. 10^-350)
            val invBase = BigDecimal.ONE.divide(base, MC_CALC)
            return bigPosIntPow(invBase, n)
        }
        val posPow = bigPosIntPow(base, n)
        return if (neg) BigDecimal.ONE.divide(posPow, MC_CALC) else posPow
    }

    private fun bigPosIntPow(base: BigDecimal, exp: Int): BigDecimal {
        var n = exp
        var result = BigDecimal.ONE
        var current = base
        while (n > 0) {
            if ((n and 1) == 1) {
                result = result.multiply(current, MC_CALC)
                if (result.abs() > MAX_ABS_VALUE) throw CalcException(MathErrorKind.OVERFLOW)
            }
            n = n ushr 1
            if (n > 0) {
                current = current.multiply(current, MC_CALC)
                if (current.abs() > MAX_ABS_VALUE) throw CalcException(MathErrorKind.OVERFLOW)
            }
        }
        return result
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
