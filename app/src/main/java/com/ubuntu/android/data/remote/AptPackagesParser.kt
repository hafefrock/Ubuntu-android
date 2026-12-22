package com.ubuntu.android.data.remote

import com.ubuntu.android.data.local.TermuxPackageEntity

object AptPackagesParser {
    /**
     * Parses Debian/Termux APT `Packages` stanza index text into [TermuxPackageEntity] items.
     * Existing tracked state is preserved by [existingMap].
     */
    fun parse(
        rawText: String,
        fallbackArch: String,
        existingMap: Map<String, TermuxPackageEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): List<TermuxPackageEntity> {
        val result = ArrayList<TermuxPackageEntity>(512)
        val lines = rawText.lineSequence()

        var name = ""
        var version = ""
        var arch = fallbackArch
        var section = "utils"
        var maintainer = "Termux"
        var installedSizeKb = 0L
        var homepage = ""
        var filename = ""
        var depends = ""
        val descBuilder = StringBuilder()
        var inDescription = false

        fun flush() {
            if (name.isNotBlank() && version.isNotBlank()) {
                val existing = existingMap[name]
                result.add(
                    TermuxPackageEntity(
                        name = name,
                        version = version,
                        architecture = arch.ifBlank { fallbackArch },
                        section = section.ifBlank { "utils" },
                        maintainer = maintainer.ifBlank { "Termux" },
                        installedSizeKb = installedSizeKb,
                        homepage = homepage,
                        filename = filename,
                        depends = depends,
                        description = descBuilder.toString().trim().ifBlank { "Paket repositori Termux" },
                        isTracked = existing?.isTracked ?: false,
                        trackedVersion = existing?.trackedVersion,
                        updatedAt = nowMs
                    )
                )
            }
            name = ""
            version = ""
            arch = fallbackArch
            section = "utils"
            maintainer = "Termux"
            installedSizeKb = 0L
            homepage = ""
            filename = ""
            depends = ""
            descBuilder.setLength(0)
            inDescription = false
        }

        for (line in lines) {
            if (line.isBlank()) {
                flush()
                continue
            }
            if (inDescription && (line.startsWith(" ") || line.startsWith("\t"))) {
                val trimmed = line.trim()
                if (trimmed != ".") {
                    if (descBuilder.isNotEmpty()) descBuilder.append('\n')
                    descBuilder.append(trimmed)
                }
                continue
            }
            val colonIdx = line.indexOf(':')
            if (colonIdx <= 0) continue

            val key = line.substring(0, colonIdx).trim()
            val value = line.substring(colonIdx + 1).trim()
            inDescription = false

            when (key) {
                "Package" -> name = value
                "Version" -> version = value
                "Architecture" -> arch = value
                "Section" -> section = value
                "Maintainer" -> maintainer = value.substringBefore('<').trim().ifBlank { value }
                "Installed-Size" -> installedSizeKb = value.toLongOrNull() ?: 0L
                "Homepage" -> homepage = value
                "Filename" -> filename = value
                "Depends" -> depends = value
                "Description" -> {
                    descBuilder.setLength(0)
                    descBuilder.append(value)
                    inDescription = true
                }
            }
        }
        flush()
        return result.distinctBy { it.name }
    }
}
