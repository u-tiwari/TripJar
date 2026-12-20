package com.tripwallet.app.engine

import java.math.BigDecimal
import java.math.RoundingMode

object CalculatorParser {

    /**
     * Parses a calculator expression string (in rupees) and returns the evaluated amount in paise,
     * rounded half-up to the nearest integer paise (1 rupee = 100 paise).
     * Returns null if the expression is invalid, incomplete (e.g. "12+"), divides by zero,
     * or evaluates to <= 0 paise.
     */
    fun parseToPaise(expression: String): Long? {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return null

        return try {
            val tokens = tokenize(trimmed) ?: return null
            val parser = Parser(tokens)
            val result = parser.parse() ?: return null
            if (!parser.isAtEnd()) return null

            // Result in rupees. Convert to paise: multiply by 100 and round half-up.
            val paiseBigDecimal = result.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP)
            val paise = paiseBigDecimal.toLong()
            if (paise > 0L) paise else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Parses an expression and returns the evaluated rupees as BigDecimal rounded to 2 decimal places,
     * or null if invalid or <= 0.
     */
    fun parseToRupees(expression: String): BigDecimal? {
        val paise = parseToPaise(expression) ?: return null
        return BigDecimal(paise).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
    }

    private sealed class Token {
        data class Number(val value: BigDecimal) : Token()
        data class Operator(val op: Char) : Token()
        object OpenParen : Token()
        object CloseParen : Token()
    }

    private fun tokenize(input: String): List<Token>? {
        val tokens = mutableListOf<Token>()
        var i = 0
        val len = input.length

        while (i < len) {
            val c = input[i]
            when {
                c.isWhitespace() -> {
                    i++
                }
                c in "+-*×/÷" -> {
                    tokens.add(Token.Operator(normalizeOp(c)))
                    i++
                }
                c == '−' -> { // Unicode minus
                    tokens.add(Token.Operator('-'))
                    i++
                }
                c == '(' -> {
                    tokens.add(Token.OpenParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.CloseParen)
                    i++
                }
                c.isDigit() || c == '.' -> {
                    val start = i
                    var hasDot = (c == '.')
                    i++
                    while (i < len && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') {
                            if (hasDot) return null // Multiple dots
                            hasDot = true
                        }
                        i++
                    }
                    val numStr = input.substring(start, i)
                    if (numStr == ".") return null
                    tokens.add(Token.Number(BigDecimal(numStr)))
                }
                else -> return null // Unexpected character
            }
        }
        return tokens
    }

    private fun normalizeOp(c: Char): Char = when (c) {
        '×' -> '*'
        '÷' -> '/'
        '−' -> '-'
        else -> c
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null

        private fun advance(): Token = tokens[pos++]

        fun parse(): BigDecimal? = parseExpression()

        // Expression = Term (('+' | '-') Term)*
        private fun parseExpression(): BigDecimal? {
            var left = parseTerm() ?: return null

            while (!isAtEnd()) {
                val token = peek()
                if (token is Token.Operator && (token.op == '+' || token.op == '-')) {
                    advance()
                    val right = parseTerm() ?: return null
                    left = if (token.op == '+') left.add(right) else left.subtract(right)
                } else {
                    break
                }
            }
            return left
        }

        // Term = Factor (('*' | '/') Factor)*
        private fun parseTerm(): BigDecimal? {
            var left = parseFactor() ?: return null

            while (!isAtEnd()) {
                val token = peek()
                if (token is Token.Operator && (token.op == '*' || token.op == '/')) {
                    advance()
                    val right = parseFactor() ?: return null
                    if (token.op == '*') {
                        left = left.multiply(right)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            return null // Division by zero
                        }
                        // Use scale of 10 for intermediate precision
                        left = left.divide(right, 10, RoundingMode.HALF_UP)
                    }
                } else {
                    break
                }
            }
            return left
        }

        // Factor = ('+' | '-')? (Number | '(' Expression ')')
        private fun parseFactor(): BigDecimal? {
            if (isAtEnd()) return null

            var sign = 1
            val next = peek()
            if (next is Token.Operator && (next.op == '+' || next.op == '-')) {
                advance()
                if (next.op == '-') sign = -1
            }

            if (isAtEnd()) return null

            val factor = when (val token = advance()) {
                is Token.Number -> token.value
                is Token.OpenParen -> {
                    val inner = parseExpression() ?: return null
                    if (isAtEnd() || advance() !is Token.CloseParen) {
                        return null // Mismatched parentheses
                    }
                    inner
                }
                else -> return null
            }

            return if (sign == -1) factor.negate() else factor
        }
    }
}
