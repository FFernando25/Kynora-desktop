package com.kynora.desktop.core

import java.math.BigDecimal
import java.math.MathContext

/** Avalia + − × ÷, parênteses e % (divide por 100). Aceita vírgula decimal. */
object Calculator {
    private val mc = MathContext.DECIMAL64

    fun evaluate(input: String): String? = try {
        val p = Parser(input.replace(" ", "").replace(',', '.').replace('×', '*').replace('÷', '/').replace('−', '-'))
        val value = p.expression()
        if (!p.done()) null else format(value)
    } catch (e: ArithmeticException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun format(v: BigDecimal): String =
        if (v.signum() == 0) "0" else v.round(MathContext(12)).stripTrailingZeros().toPlainString().replace('.', ',')

    private class Parser(private val s: String) {
        private var i = 0
        private var depth = 0
        fun done() = i == s.length
        private fun peek() = if (i < s.length) s[i] else '\u0000'

        fun expression(): BigDecimal {
            var v = term()
            while (peek() == '+' || peek() == '-') {
                val op = s[i++]
                v = if (op == '+') v.add(term(), mc) else v.subtract(term(), mc)
            }
            return v
        }

        private fun term(): BigDecimal {
            var v = factor()
            while (peek() == '*' || peek() == '/') {
                val op = s[i++]
                v = if (op == '*') v.multiply(factor(), mc) else v.divide(factor(), mc)
            }
            return v
        }

        private fun factor(): BigDecimal {
            require(++depth < 100)
            var v = when {
                peek() == '-' -> { i++; factor().negate() }
                peek() == '(' -> {
                    i++
                    val inner = expression()
                    require(peek() == ')')
                    i++
                    inner
                }
                else -> {
                    val start = i
                    while (peek().isDigit() || peek() == '.') i++
                    require(i > start)
                    BigDecimal(s.substring(start, i))
                }
            }
            while (peek() == '%') { i++; v = v.divide(BigDecimal(100), mc) }
            depth--
            return v
        }
    }
}
