package com.irblaster.app.ir

/**
 * Reads and writes the Flipper Zero ".ir" text format, so remotes can move between this app and a Flipper.
 * Only the "parsed" and "raw" block types are handled.
 */
object FlipperIrFormat {

    private const val FILETYPE = "IR signals file"
    private val whitespace = Regex("\\s+")

    fun parse(text: String): List<IrSignal> {
        val signals = mutableListOf<IrSignal>()
        var block = linkedMapOf<String, String>()

        fun flush() {
            if (block.isNotEmpty()) toSignal(block)?.let(signals::add)
            block = linkedMapOf()
        }

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) {
                flush()
                continue
            }
            val colon = line.indexOf(':')
            if (colon < 0) continue
            val key = line.substring(0, colon).trim().lowercase()
            val value = line.substring(colon + 1).trim()
            if (key == "name" && block.containsKey("name")) flush()
            block[key] = value
        }
        flush()
        return signals
    }

    fun write(signals: List<IrSignal>): String = buildString {
        appendLine("Filetype: $FILETYPE")
        appendLine("Version: 1")
        for (signal in signals) {
            appendLine("#")
            appendLine("name: ${signal.name}")
            when (signal) {
                is IrSignal.Parsed -> {
                    appendLine("type: parsed")
                    appendLine("protocol: ${signal.protocol}")
                    appendLine("address: ${longToHexBytes(signal.address)}")
                    appendLine("command: ${longToHexBytes(signal.command)}")
                }
                is IrSignal.Raw -> {
                    appendLine("type: raw")
                    appendLine("frequency: ${signal.frequencyHz}")
                    appendLine("duty_cycle: 0.330000")
                    appendLine("data: ${signal.timingsUs.joinToString(" ")}")
                }
            }
        }
    }

    private fun toSignal(block: Map<String, String>): IrSignal? {
        val name = block["name"] ?: return null
        return when (block["type"]?.lowercase()) {
            "parsed" -> IrSignal.Parsed(
                name = name,
                protocol = block["protocol"] ?: return null,
                address = hexBytesToLong(block["address"] ?: return null),
                command = hexBytesToLong(block["command"] ?: return null),
            )
            "raw" -> IrSignal.Raw(
                name = name,
                frequencyHz = block["frequency"]?.toIntOrNull() ?: DEFAULT_CARRIER_HZ,
                timingsUs = (block["data"] ?: return null)
                    .split(whitespace)
                    .mapNotNull { it.toIntOrNull() },
            )
            else -> null
        }
    }

    /** Flipper stores address and command as little-endian hex bytes, e.g. "04 00 00 00". */
    private fun hexBytesToLong(hex: String): Long =
        hex.trim().split(whitespace).withIndex().fold(0L) { acc, (index, byte) ->
            acc or (byte.toLong(16) shl (8 * index))
        }

    private fun longToHexBytes(value: Long): String =
        (0 until 4).joinToString(" ") { index -> "%02X".format((value shr (8 * index)) and 0xFF) }
}
