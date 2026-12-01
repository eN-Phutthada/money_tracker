package com.phutthada.moneytracker.domain.usecase.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EvaluateExpressionUseCaseTest {
    private val useCase = EvaluateExpressionUseCase()

    @Test
    fun evaluatesBasicAndPrecedenceExpressions() {
        assertEquals(210.0, useCase("150 + 20 * 3")!!, 0.001)
        assertEquals(510.0, useCase("(150 + 20) × 3")!!, 0.001)
        assertEquals(62.5, useCase("125 ÷ 2")!!, 0.001)
        assertEquals(1500.0, useCase("1,000 + 500")!!, 0.001)
    }

    @Test
    fun handlesUnaryMinusAndModulo() {
        assertEquals(5.0, useCase("-10 + 15")!!, 0.001)
        assertEquals(2.0, useCase("17 % 5")!!, 0.001)
    }

    @Test
    fun protectsAgainstDivisionByZero() {
        assertEquals(0.0, useCase("100 / 0")!!, 0.001)
        assertEquals(0.0, useCase("100 % 0")!!, 0.001)
    }

    @Test
    fun returnsNullForBlankOrMalformedInput() {
        assertNull(useCase(""))
        assertNull(useCase("   "))
        assertNull(useCase("100 +"))
    }
}
