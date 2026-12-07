package com.irblaster.app.ir

class UnsupportedProtocolException(message: String) : IllegalArgumentException(message)

/**
 * Turns a stored signal into mark/space timings.
 * Phase 1 supports NEC, NECext (16-bit address) and SIRC (Sony 12-bit) and SIRC15.
 * Raw signals pass straight through.
 */
object IrEncoder {

    private const val NEC_BIT_MARK_US = 560
    private const val NEC_ZERO_SPACE_US = 560
    private const val NEC_ONE_SPACE_US = 1690
    private const val NEC_LEAD_MARK_US = 9000
    private const val NEC_LEAD_SPACE_US = 4500

    private const val SIRC_CARRIER_HZ = 40_000
    private const val SIRC_UNIT_US = 600
    private const val SIRC_ONE_MARK_US = 1200
    private const val SIRC_HEADER_MARK_US = 2400
    private const val SIRC_FRAME_PERIOD_US = 45_000
    private const val SIRC_REPEATS = 3

    fun toWave(signal: IrSignal): IrWave = when (signal) {
        is IrSignal.Raw -> IrWave(signal.frequencyHz, signal.timingsUs)
        is IrSignal.Parsed -> encodeParsed(signal)
    }

    private fun encodeParsed(signal: IrSignal.Parsed): IrWave {
        val (carrier, timings) = when (signal.protocol.uppercase()) {
            "NEC" -> DEFAULT_CARRIER_HZ to nec(signal.address, signal.command, extendedAddress = false)
            "NECEXT" -> DEFAULT_CARRIER_HZ to nec(signal.address, signal.command, extendedAddress = true)
            "SIRC" -> SIRC_CARRIER_HZ to sirc(signal.address, signal.command, addressBits = 5)
            "SIRC15" -> SIRC_CARRIER_HZ to sirc(signal.address, signal.command, addressBits = 8)
            else -> throw UnsupportedProtocolException("Protocol ${signal.protocol} is not supported yet")
        }
        return IrWave(carrier, timings)
    }

    /** NEC: 9 ms lead mark, 4.5 ms space, then address and command LSB first, each followed by its inverse. */
    private fun nec(address: Long, command: Long, extendedAddress: Boolean): List<Int> {
        val out = mutableListOf(NEC_LEAD_MARK_US, NEC_LEAD_SPACE_US)
        if (extendedAddress) {
            appendNecBits(out, address, 16)
        } else {
            appendNecBits(out, address, 8)
            appendNecBits(out, address.inv(), 8)
        }
        appendNecBits(out, command, 8)
        appendNecBits(out, command.inv(), 8)
        out.add(NEC_BIT_MARK_US) // closing mark
        return out
    }

    private fun appendNecBits(out: MutableList<Int>, value: Long, bits: Int) {
        for (i in 0 until bits) {
            val bit = ((value shr i) and 1L) == 1L
            out.add(NEC_BIT_MARK_US)
            out.add(if (bit) NEC_ONE_SPACE_US else NEC_ZERO_SPACE_US)
        }
    }

    /**
     * SIRC: 2.4 ms header mark and 0.6 ms space. Each bit is a 0.6 ms or 1.2 ms mark followed by a 0.6 ms space.
     * Command is 7 bits, then the address, both LSB first. The frame is sent three times, 45 ms apart.
     */
    private fun sirc(address: Long, command: Long, addressBits: Int): List<Int> {
        val frame = mutableListOf(SIRC_HEADER_MARK_US, SIRC_UNIT_US)
        appendSircBits(frame, command, 7)
        appendSircBits(frame, address, addressBits)

        val out = mutableListOf<Int>()
        repeat(SIRC_REPEATS) {
            out.addAll(frame)
            // Stretch the frame's final space so each frame starts 45 ms after the previous one.
            val gap = (SIRC_FRAME_PERIOD_US - frame.sum()).coerceAtLeast(0)
            out[out.lastIndex] = frame.last() + gap
        }
        return out
    }

    private fun appendSircBits(out: MutableList<Int>, value: Long, bits: Int) {
        for (i in 0 until bits) {
            val bit = ((value shr i) and 1L) == 1L
            out.add(if (bit) SIRC_ONE_MARK_US else SIRC_UNIT_US)
            out.add(SIRC_UNIT_US)
        }
    }
}
