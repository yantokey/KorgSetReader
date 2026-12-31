package com.korg.setreader

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

enum class KorgCategory(val label: String, val folderPrefix: String, val ext: String) {
    STYLE("Style", "STYLE", ".STY"),
    SOUND("Sound", "SOUND", ".PCG"),
    PERFORM("Perform", "PERFORM", ".PRF"),
    PAD("Pad", "PAD", ".PAD"),
    GLOBAL("Global", "GLOBAL", ".GBL")
}

data class KorgProgramSlot(
    val slotIndex: Int,
    val name: String?,
    val msb: Int?,
    val lsb: Int?,
    val pc: Int
) {
    val pcCode: String
        get() {
            val m = msb?.coerceIn(0, 127)?.toString()?.padStart(3, '0') ?: "---"
            val l = lsb?.coerceIn(0, 127)?.toString()?.padStart(3, '0') ?: "---"
            val p = pc.coerceIn(0, 127).toString().padStart(3, '0')
            return "$m.$l.$p"
        }
}

data class KorgStyleTrack(
    val trackLabel: String, // DRUM, PERC, BASS, ACC1..ACC5
    val soundName: String?,
    val bankSource: String?,
    val msb: Int?,
    val lsb: Int?,
    val pc: Int?,
    val volume: Int? = null
) {
    val pcCode: String
        get() {
            val m = msb?.coerceIn(0, 127)?.toString()?.padStart(3, '0') ?: "---"
            val l = lsb?.coerceIn(0, 127)?.toString()?.padStart(3, '0') ?: "---"
            val p = pc?.coerceIn(0, 127)?.toString()?.padStart(3, '0') ?: "---"
            return "$m.$l.$p"
        }
}

data class KorgBankItem(
    val category: KorgCategory,
    val bankName: String,
    val fileName: String,
    val uri: Uri,
    val sizeBytes: Long,
    val detectedNames: List<String>,
    val programSlots: List<KorgProgramSlot> = emptyList(),
    val tracks: List<KorgStyleTrack> = emptyList()
)

object KorgSetEngine {
    private val styleTrackLabels = listOf(
        "DRUM", "PERC", "BASS", "ACC1", "ACC2", "ACC3", "ACC4", "ACC5"
    )

    fun scanSetFolder(context: Context, rootUri: Uri): Map<KorgCategory, List<KorgBankItem>> {
        val result = mutableMapOf<KorgCategory, MutableList<KorgBankItem>>()
        KorgCategory.entries.forEach { result[it] = mutableListOf() }

        val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return result

        for (subFolder in rootDir.listFiles()) {
            if (!subFolder.isDirectory) continue
            val folderName = subFolder.name?.uppercase() ?: continue

            val category = KorgCategory.entries.find { folderName.startsWith(it.folderPrefix) }
                ?: continue

            for (file in subFolder.listFiles()) {
                if (file.isFile && (file.name?.uppercase()?.endsWith(category.ext) == true)) {
                    val parsedNames = extractInternalNames(context, file.uri)
                    val slots = buildSlotPreview(category, parsedNames)
                    val styleTracks = if (category == KorgCategory.STYLE) {
                        buildStyleTrackPreview(file.name ?: "", parsedNames)
                    } else {
                        emptyList()
                    }
                    result[category]?.add(
                        KorgBankItem(
                            category = category,
                            bankName = file.name?.substringBeforeLast(".") ?: "Unknown",
                            fileName = file.name ?: "",
                            uri = file.uri,
                            sizeBytes = file.length(),
                            detectedNames = parsedNames,
                            programSlots = slots,
                            tracks = styleTracks
                        )
                    )
                }
            }
        }
        return result
    }

    private fun buildStyleTrackPreview(
        fileName: String,
        names: List<String>
    ): List<KorgStyleTrack> {
        val candidates = names.filter { candidate ->
            val clean = candidate.trim()
            clean.length in 3..28 && !clean.equals(fileName.substringBeforeLast("."), ignoreCase = true)
        }
        return styleTrackLabels.mapIndexed { index, label ->
            KorgStyleTrack(
                trackLabel = label,
                soundName = candidates.getOrNull(index),
                bankSource = null,
                msb = null,
                lsb = null,
                pc = null,
                volume = null
            )
        }
    }

    private fun buildSlotPreview(
        category: KorgCategory,
        names: List<String>
    ): List<KorgProgramSlot> {
        if (category != KorgCategory.SOUND && category != KorgCategory.PERFORM) {
            return emptyList()
        }
        val targetCount = maxOf(8, ((names.size + 1) / 2) * 2).coerceAtMost(32)
        return (0 until targetCount).map { idx ->
            KorgProgramSlot(
                slotIndex = idx,
                name = names.getOrNull(idx),
                msb = null,
                lsb = null,
                pc = idx % 128
            )
        }
    }

    private fun extractInternalNames(context: Context, uri: Uri): List<String> {
        val names = mutableListOf<String>()
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                val sb = StringBuilder()
                for (b in bytes) {
                    val charCode = b.toInt() and 0xFF
                    if (charCode in 32..126) {
                        sb.append(charCode.toChar())
                    } else {
                        if (sb.length >= 4) {
                            val word = sb.toString().trim()
                            if (word.any { it.isLetter() } && !word.startsWith("KORF")) {
                                names.add(word)
                            }
                        }
                        sb.clear()
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return names.distinct().take(100)
    }
}
