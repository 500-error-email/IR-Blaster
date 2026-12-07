package com.irblaster.app.ir

import android.content.Context
import android.hardware.ConsumerIrManager

/** Thin wrapper around the phone's built-in IR emitter (ConsumerIrManager). Transmit only; Android has no IR receive API. */
class IrTransmitter(context: Context) {

    private val emitter = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    val isAvailable: Boolean
        get() = emitter?.hasIrEmitter() == true

    /** Blocking: returns once the pattern has been sent. Call from a background thread. */
    fun send(wave: IrWave) {
        val device = emitter ?: throw IllegalStateException("This phone has no IR emitter")
        require(wave.timingsUs.sum() < MAX_PATTERN_US) { "Pattern is too long to send" }
        device.transmit(wave.frequencyHz, wave.timingsUs.toIntArray())
    }

    private companion object {
        // ConsumerIrManager only sends patterns shorter than 2 seconds.
        const val MAX_PATTERN_US = 2_000_000
    }
}
