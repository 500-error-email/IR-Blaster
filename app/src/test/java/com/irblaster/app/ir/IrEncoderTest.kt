package com.irblaster.app.ir

import org.junit.Assert.assertEquals
import org.junit.Test

class IrEncoderTest {

    @Test
    fun necFrameHasLeaderBitsAndClosingMark() {
        val wave = IrEncoder.toWave(IrSignal.Parsed("p", "NEC", 0x04L, 0x02L))

        assertEquals(DEFAULT_CARRIER_HZ, wave.frequencyHz)
        // 9 ms lead mark, 4.5 ms space, 32 bits at two entries each, then a closing mark.
        assertEquals(2 + 64 + 1, wave.timingsUs.size)
        assertEquals(9000, wave.timingsUs[0])
        assertEquals(4500, wave.timingsUs[1])
        assertEquals(560, wave.timingsUs.last())
    }

    @Test
    fun necSendsLeastSignificantBitFirst() {
        val wave = IrEncoder.toWave(IrSignal.Parsed("p", "NEC", 0x01L, 0x00L))

        // Address bit 0 is 1, so the first data space is the long one (1690 µs).
        assertEquals(1690, wave.timingsUs[3])
    }

    @Test
    fun rawSignalPassesThroughUnchanged() {
        val raw = IrSignal.Raw("r", 36_000, listOf(100, 200, 300))
        val wave = IrEncoder.toWave(raw)

        assertEquals(36_000, wave.frequencyHz)
        assertEquals(listOf(100, 200, 300), wave.timingsUs)
    }

    @Test(expected = UnsupportedProtocolException::class)
    fun unknownProtocolIsRejected() {
        IrEncoder.toWave(IrSignal.Parsed("p", "RC5", 0x00L, 0x00L))
    }
}
