package com.arabickb.shaped

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {
    private fun calc(e: String) = Calc.eval(e)?.let { Calc.format(it) }

    @Test fun calculator() {
        assertEquals("14", calc("2+3×4"))
        assertEquals("20", calc("(2+3)×4"))
        assertEquals("0.5", calc("50%"))
        assertEquals("512", calc("2^3^2"))
        assertEquals("-4", calc("−2^2"))
        assertEquals("7", calc("√9+4"))
        assertNull(calc("1÷0"))
        assertNull(calc("√−1"))
        assertNull(calc("2+"))
    }

    @Test fun clipboardOrderAndSearch() {
        val clips = listOf("جديد", "أحمد", "Old")
        val pins = listOf("Old")
        assertEquals(listOf("Old", "جديد", "أحمد"), TextTools.orderClips(pins, clips, false, ""))
        assertEquals(listOf("Old", "أحمد", "جديد"), TextTools.orderClips(pins, clips, true, ""))
        assertEquals(listOf("أحمد"), TextTools.orderClips(pins, clips, false, "احمد"))
        assertEquals(listOf("Old"), TextTools.orderClips(pins, clips, false, "old"))
    }

    @Test fun writerTools() {
        assertEquals("مرحبا، كيف الحال؟", TextTools.tidy("مرحبا ،كيف  الحال ؟"))
        assertEquals("3 كلمة • 2 جملة • 2 فقرة • قراءة 1 د", TextTools.writerReport("أ ب.\n\nج"))
    }

    @Test fun textTools() {
        assertEquals("مرحبا بك", TextTools.clean("  مَرْحَبًا    بـك "))
        assertEquals("a\nb\nc", TextTools.sortLines("c\na\nb"))
        assertEquals("b\na", TextTools.uniqueLines("b\na\nb"))
        assertEquals("الكلمات: 2 • الأحرف: 4 • الأسطر: 1", TextTools.stats("a 😀b"))
    }
}
