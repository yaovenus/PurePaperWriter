package com.purepaper.writer

import com.purepaper.writer.domain.PinHasher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    @Test
    fun verifiesCorrectPinAndRejectsWrongPin() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hash("1234", salt)
        assertTrue(PinHasher.verify("1234", salt, hash))
        assertFalse(PinHasher.verify("4321", salt, hash))
        assertNotEquals("1234", hash)
    }

    @Test
    fun producesDifferentHashesForDifferentSalts() {
        val salt1 = PinHasher.generateSalt()
        val salt2 = PinHasher.generateSalt()
        assertNotEquals(PinHasher.hash("2580", salt1), PinHasher.hash("2580", salt2))
    }
}
