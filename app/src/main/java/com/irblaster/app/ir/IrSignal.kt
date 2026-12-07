package com.irblaster.app.ir

const val DEFAULT_CARRIER_HZ = 38_000

/** A transmit-ready signal: carrier frequency plus alternating mark/space durations in microseconds, starting with a mark. */
data class IrWave(val frequencyHz: Int, val timingsUs: List<Int>)

/** A stored button. Matches the Flipper Zero .ir file types "parsed" and "raw". */
sealed interface IrSignal {
    val name: String

    /** Described by protocol, address and command, e.g. NEC address 0x04, command 0x02. */
    data class Parsed(
        override val name: String,
        val protocol: String,
        val address: Long,
        val command: Long,
    ) : IrSignal

    /** Stored as raw timings, for codes that don't fit a known protocol. */
    data class Raw(
        override val name: String,
        val frequencyHz: Int,
        val timingsUs: List<Int>,
    ) : IrSignal
}
