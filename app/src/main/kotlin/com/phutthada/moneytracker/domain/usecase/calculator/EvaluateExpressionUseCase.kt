package com.phutthada.moneytracker.domain.usecase.calculator

import java.util.Locale
import javax.inject.Inject

/**
 * Pure Kotlin Shunting-Yard expression evaluator ported from Flutter CalculatorEngine.
 * Supports +, -, *, /, %, parentheses, unary minus, and division-by-zero safety (returns 0.0).
 */
class EvaluateExpressionUseCase @Inject constructor() {
    operator fun invoke(expression: String): Double? = evaluate(expression)

    companion object {
        fun evaluate(expression: String): Double? {
            if (expression.isBlank()) return null

            return runCatching {
                val sanitized = expression
                    .replace("×", "*")
                    .replace("÷", "/")
                    .replace(",", "")
                    .replace(" ", "")

                if (sanitized.isEmpty()) return null
                val tokens = tokenize(sanitized)
                if (tokens.isEmpty()) return null
                val rpn = toRpn(tokens)
                evalRpn(rpn)
            }.getOrNull()
        }

        fun formatNumber(value: Double): String {
            if (value.isNaN() || value.isInfinite()) return "0"
            return if (value % 1.0 == 0.0) {
                value.toLong().toString()
            } else {
                String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
            }
        }

        private fun tokenize(expr: String): List<String> {
            val tokens = mutableListOf<String>()
            var i = 0

            while (i < expr.length) {
                val ch = expr[i]

                if (ch.isDigit() || ch == '.') {
                    val sb = StringBuilder()
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                        sb.append(expr[i])
                        i++
                    }
                    tokens.add(sb.toString())
                    continue
                }

                if (ch == '-') {
                    val isUnary = tokens.isEmpty() ||
                        isOperator(tokens.last()) ||
                        tokens.last() == "("
                    if (isUnary) {
                        i++
                        val sb = StringBuilder("-")
                        while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                            sb.append(expr[i])
                            i++
                        }
                        if (sb.length == 1) {
                            tokens.add("0")
                            tokens.add("-")
                        } else {
                            tokens.add(sb.toString())
                        }
                        continue
                    }
                }

                if (isOperator(ch.toString()) || ch == '(' || ch == ')') {
                    tokens.add(ch.toString())
                    i++
                    continue
                }

                i++
            }
            return tokens
        }

        private fun isOperator(token: String): Boolean =
            token == "+" || token == "-" || token == "*" || token == "/" || token == "%"

        private fun precedence(op: String): Int =
            when (op) {
                "+", "-" -> 1
                "*", "/", "%" -> 2
                else -> 0
            }

        private fun toRpn(tokens: List<String>): List<String> {
            val output = mutableListOf<String>()
            val opStack = ArrayDeque<String>()

            for (token in tokens) {
                if (token.toDoubleOrNull() != null) {
                    output.add(token)
                } else if (token == "(") {
                    opStack.addLast(token)
                } else if (token == ")") {
                    while (opStack.isNotEmpty() && opStack.last() != "(") {
                        output.add(opStack.removeLast())
                    }
                    if (opStack.isNotEmpty() && opStack.last() == "(") {
                        opStack.removeLast()
                    }
                } else if (isOperator(token)) {
                    while (
                        opStack.isNotEmpty() &&
                        isOperator(opStack.last()) &&
                        precedence(opStack.last()) >= precedence(token)
                    ) {
                        output.add(opStack.removeLast())
                    }
                    opStack.addLast(token)
                }
            }

            while (opStack.isNotEmpty()) {
                output.add(opStack.removeLast())
            }
            return output
        }

        private fun evalRpn(rpn: List<String>): Double? {
            val stack = ArrayDeque<Double>()

            for (token in rpn) {
                val number = token.toDoubleOrNull()
                if (number != null) {
                    stack.addLast(number)
                } else if (isOperator(token)) {
                    if (stack.size < 2) return null
                    val b = stack.removeLast()
                    val a = stack.removeLast()

                    val res = when (token) {
                        "+" -> a + b
                        "-" -> a - b
                        "*" -> a * b
                        "/" -> if (b == 0.0) return 0.0 else a / b
                        "%" -> if (b == 0.0) return 0.0 else a % b
                        else -> return null
                    }
                    stack.addLast(res)
                }
            }

            if (stack.isEmpty()) return null
            val finalResult = stack.last()
            return if (finalResult.isNaN() || finalResult.isInfinite()) 0.0 else finalResult
        }
    }
}
