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

data class KorgBankItem(
    val category: KorgCategory,
    val bankName: String,
    val fileName: String,
    val uri: Uri,
    val sizeBytes: Long,
    val detectedNames: List<String>
)

object KorgSetEngine {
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
                    result[category]?.add(
                        KorgBankItem(
                            category = category,
                            bankName = file.name?.substringBeforeLast(".") ?: "Unknown",
                            fileName = file.name ?: "",
                            uri = file.uri,
                            sizeBytes = file.length(),
                            detectedNames = parsedNames
                        )
                    )
                }
            }
        }
        return result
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
