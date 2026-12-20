package com.aethryon.launcher

import com.aethryon.launcher.domain.Calculator
import org.junit.Assert.*
import org.junit.Test

class CalculatorTest {
    @Test fun basicArithmetic() { assertEquals(14.0, Calculator.evaluate("2+3*4")!!, 1e-9) }
    @Test fun parentheses() { assertEquals(20.0, Calculator.evaluate("(2+3)*4")!!, 1e-9) }
    @Test fun decimals() { assertEquals(0.3, Calculator.evaluate("0.1+0.2")!!, 1e-9) }
    @Test fun percent() { assertEquals(0.5, Calculator.evaluate("50%")!!, 1e-9) }
    @Test fun power() { assertEquals(512.0, Calculator.evaluate("2^3^2")!!, 1e-9) }
    @Test fun functions() {
        assertEquals(3.0, Calculator.evaluate("sqrt(9)")!!, 1e-9)
        assertEquals(1.0, Calculator.evaluate("sin(90)")!!, 1e-9)
    }
    @Test fun unaryMinus() { assertEquals(-5.0, Calculator.evaluate("-2-3")!!, 1e-9) }
    @Test fun divisionByZeroIsNull() { assertNull(Calculator.evaluate("1/0")) }
    @Test fun garbageIsNull() {
        assertNull(Calculator.evaluate("System.exit(0)"))
        assertNull(Calculator.evaluate("2+"))
        assertNull(Calculator.evaluate("abc"))
    }
    @Test fun expressionDetection() {
        assertTrue(Calculator.looksLikeExpression("2+2"))
        assertFalse(Calculator.looksLikeExpression("2048"))
        assertFalse(Calculator.looksLikeExpression("chrome"))
        assertTrue(Calculator.looksLikeExpression("sqrt(16)"))
    }
    @Test fun formatting() {
        assertEquals("4", Calculator.format(4.0))
        assertEquals("0.3", Calculator.format(0.1 + 0.2))
    }
}
