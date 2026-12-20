package com.aethryon.launcher.domain

import java.math.BigDecimal
import java.math.MathContext

/** Safe recursive-descent evaluator. No scripting engine, no eval. */
object Calculator {

    fun evaluate(input: String): Double? = try {
        val v = Parser(input.trim()).parse()
        if (v.isNaN() || v.isInfinite()) null else v
    } catch (e: Exception) { null }

    /** True when the text is an actual expression rather than just a number or a word. */
    fun looksLikeExpression(input: String): Boolean {
        val body = input.trim().removePrefix("-")
        if (body.none { it.isDigit() }) return false
        return body.any { it in "+-*/^%()×÷" } || Regex("[a-zA-Z]+\\(").containsMatchIn(body)
    }

    fun format(v: Double): String {
        if (v == Math.rint(v) && Math.abs(v) < 1e15) return v.toLong().toString()
        return BigDecimal(v).round(MathContext(12)).stripTrailingZeros().toPlainString()
    }

    private class Parser(val s: String) {
        var pos = 0

        fun parse(): Double {
            val v = expr()
            skip()
            if (pos < s.length) error("Unexpected '${s[pos]}'")
            return v
        }

        fun skip() { while (pos < s.length && s[pos].isWhitespace()) pos++ }
        fun eat(c: Char): Boolean { skip(); return if (pos < s.length && s[pos] == c) { pos++; true } else false }

        fun expr(): Double {
            var v = term()
            while (true) {
                v = if (eat('+')) v + term() else if (eat('-')) v - term() else return v
            }
        }

        fun term(): Double {
            var v = power()
            while (true) {
                if (eat('*') || eat('×')) v *= power()
                else if (eat('/') || eat('÷')) {
                    val d = power()
                    if (d == 0.0) error("Division by zero")
                    v /= d
                } else return v
            }
        }

        fun power(): Double {
            val b = unary()
            return if (eat('^')) Math.pow(b, power()) else b
        }

        fun unary(): Double = when {
            eat('-') -> -unary()
            eat('+') -> unary()
            else -> postfix()
        }

        fun postfix(): Double {
            var v = primary()
            while (eat('%')) v /= 100.0
            return v
        }

        fun primary(): Double {
            skip()
            if (pos >= s.length) error("Unexpected end")
            val c = s[pos]
            if (c == '(') {
                pos++
                val v = expr()
                if (!eat(')')) error("Missing )")
                return v
            }
            if (c.isDigit() || c == '.') {
                val start = pos
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                return s.substring(start, pos).toDouble()
            }
            if (c.isLetter()) {
                val start = pos
                while (pos < s.length && s[pos].isLetter()) pos++
                val name = s.substring(start, pos).lowercase()
                when (name) { "pi" -> return Math.PI; "e" -> return Math.E }
                if (!eat('(')) error("Expected ( after $name")
                val a = expr()
                if (!eat(')')) error("Missing )")
                return when (name) {
                    "sqrt" -> { if (a < 0) error("sqrt of negative"); Math.sqrt(a) }
                    "sin" -> Math.sin(Math.toRadians(a))
                    "cos" -> Math.cos(Math.toRadians(a))
                    "tan" -> Math.tan(Math.toRadians(a))
                    "ln" -> Math.log(a)
                    "log" -> Math.log10(a)
                    "abs" -> Math.abs(a)
                    "round" -> Math.rint(a)
                    "floor" -> Math.floor(a)
                    "ceil" -> Math.ceil(a)
                    else -> error("Unknown function $name")
                }
            }
            error("Unexpected '$c'")
        }
    }
}
