package com.irblaster.app.ir

import org.junit.Assert.assertEquals
import org.junit.Test

class FlipperIrFormatTest {

    private val sample = """
        Filetype: IR signals file
        Version: 1
        #
        name: Power
        type: parsed
        protocol: NEC
        address: 04 00 00 00
        command: 02 00 00 00
        #
        name: Raw one
        type: raw
        frequency: 38000
        duty_cycle: 0.330000
        data: 9000 4500 560 560
    """.trimIndent()

    @Test
    fun parsesParsedAndRawBlocks() {
        val signals = FlipperIrFormat.parse(sample)

        assertEquals(
            listOf(
                IrSignal.Parsed("Power", "NEC", 0x04L, 0x02L),
                IrSignal.Raw("Raw one", 38_000, listOf(9000, 4500, 560, 560)),
            ),
            signals,
        )
    }

    @Test
    fun roundTripsThroughWrite() {
        val signals = FlipperIrFormat.parse(sample)

        assertEquals(signals, FlipperIrFormat.parse(FlipperIrFormat.write(signals)))
    }
}
