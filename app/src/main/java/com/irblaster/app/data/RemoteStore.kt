package com.irblaster.app.data

import com.irblaster.app.ir.FlipperIrFormat
import com.irblaster.app.ir.IrSignal
import java.io.File

/** A named set of buttons, stored as one Flipper-format .ir file. */
data class Remote(val name: String, val signals: List<IrSignal>)

/** Keeps each remote as "<name>.ir" in [dir]. */
class RemoteStore(private val dir: File) {

    init {
        dir.mkdirs()
    }

    fun list(): List<Remote> =
        (dir.listFiles { file -> file.extension == "ir" } ?: emptyArray<File>())
            .sortedBy { it.nameWithoutExtension.lowercase() }
            .map(::readRemote)

    fun load(name: String): Remote? =
        fileFor(name).takeIf { it.exists() }?.let(::readRemote)

    fun save(remote: Remote) {
        fileFor(remote.name).writeText(FlipperIrFormat.write(remote.signals))
    }

    /** Creates an empty remote if the name is free. Returns the saved name. */
    fun create(name: String): String {
        val safe = sanitize(name)
        if (!fileFor(safe).exists()) save(Remote(safe, emptyList()))
        return safe
    }

    /** Imports Flipper-format text. Returns the saved name, or null if the text holds no valid buttons. */
    fun importText(name: String, text: String): String? {
        val signals = runCatching { FlipperIrFormat.parse(text) }.getOrNull()
        if (signals.isNullOrEmpty()) return null
        val safe = sanitize(name)
        save(Remote(safe, signals))
        return safe
    }

    fun delete(name: String) {
        fileFor(name).delete()
    }

    private fun readRemote(file: File): Remote = Remote(
        name = file.nameWithoutExtension,
        signals = runCatching { FlipperIrFormat.parse(file.readText()) }.getOrDefault(emptyList()),
    )

    private fun fileFor(name: String): File = File(dir, sanitize(name) + ".ir")

    companion object {
        fun sanitize(name: String): String =
            name.trim().replace(Regex("[^A-Za-z0-9 _-]"), "_").ifEmpty { "remote" }
    }
}
