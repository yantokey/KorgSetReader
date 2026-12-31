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
    val bankName: String,     // Contoh: USER01, FAVORITE01
    val fileName: String,     // Nama file di dalam .SET
    val uri: Uri,
    val sizeBytes: Long,
    val detectedNames: List<String> // Nama-nama internal (Style/Sound/Pad) yang terbaca
)

object KorgSetEngine {

    /**
     * Memindai folder .SET utama yang dipilih user
     */
    fun scanSetFolder(context: Context, rootUri: Uri): Map<KorgCategory, List<KorgBankItem>> {
        val result = mutableMapOf<KorgCategory, MutableList<KorgBankItem>>()
        KorgCategory.values().forEach { result[it] = mutableListOf() }

        val rootDir = DocumentFile.fromTreeUri(context, rootUri) ?: return result

        for (subFolder in rootDir.listFiles()) {
            if (!subFolder.isDirectory) continue
            val folderName = subFolder.name?.uppercase() ?: continue

            val category = KorgCategory.values().find { folderName.startsWith(it.folderPrefix) }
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

    /**
     * Ekstraksi awal string nama (ASCII yang terbaca) dari file biner Korg (.STY, .PCG, .PRF, .PAD)
     * Sebagai pondasi awal sebelum masuk ke parsing offset MSB/LSB/PC yang spesifik.
     */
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
                            // Filter kata sampah/header sistem Korg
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
        return names.distinct().take(100) // Batasi agar RAM HP tetap ringan
    }
}
