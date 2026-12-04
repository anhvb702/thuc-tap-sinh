package com.loitu.yourrefri.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class CleanArchitectureGuardTest {
    private val repoRoot: File = findRepoRoot()

    private fun findRepoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").exists() || File(dir, "settings.gradle").exists()) return dir
            dir = dir.parentFile
        }
        error("Không tìm thấy gốc repo từ ${System.getProperty("user.dir")}")
    }

    private fun kotlinFiles(relativeDir: String): List<File> {
        val root = File(repoRoot, relativeDir)
        if (!root.exists()) return emptyList()
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    private fun isUnder(file: File, segment: String): Boolean =
        file.invariantSeparatorsPath.contains("/$segment/")

    private fun violations(files: List<File>, forbidden: Regex): List<String> =
        files.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (forbidden.containsMatchIn(line)) {
                    "${file.relativeTo(repoRoot).invariantSeparatorsPath}:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }
        }

    @Test
    fun sharedCommonMainHasNoPlatformImports() {
        val files = kotlinFiles("shared/src/commonMain/kotlin")
        assertTrue(files.isNotEmpty(), "Không tìm thấy file nào trong shared/commonMain")
        val found = violations(files, Regex("""^\s*import\s+(android\.|androidx\.|java\.)"""))
        assertTrue(found.isEmpty(), "commonMain import API nền tảng:\n" + found.joinToString("\n"))
    }

    @Test
    fun domainLayerDoesNotDependOnDataOrUiOrPresentation() {
        val domainFiles =
            (kotlinFiles("shared/src/commonMain/kotlin") + kotlinFiles("composeApp/src/main/kotlin"))
                .filter { isUnder(it, "domain") }
        assertTrue(domainFiles.isNotEmpty(), "Không tìm thấy file domain nào")
        val found = violations(
            domainFiles,
            Regex("""^\s*import\s+.*(\.data\.|\.ui\.|\.presentation\.|android\.|androidx\.|app\.cash\.sqldelight\.)"""),
        )
        assertTrue(found.isEmpty(), "Tầng domain phụ thuộc tầng ngoài:\n" + found.joinToString("\n"))
    }

    @Test
    fun uiLayerDoesNotImportInfraDirectly() {
        val uiFiles = kotlinFiles("composeApp/src/main/kotlin").filter { isUnder(it, "ui") }
        assertTrue(uiFiles.isNotEmpty(), "Không tìm thấy file ui nào")
        val found = violations(
            uiFiles,
            Regex("""^\s*import\s+(com\.google\.firebase\.|app\.cash\.sqldelight\.|java\.net\.HttpURLConnection|io\.ktor\.)"""),
        )
        assertTrue(found.isEmpty(), "Tầng ui import hạ tầng trực tiếp:\n" + found.joinToString("\n"))
    }

    @Test
    fun onlyCoreNetworkUsesHttpUrlConnection() {
        val files = kotlinFiles("composeApp/src/main/kotlin")
        assertTrue(files.isNotEmpty(), "Không tìm thấy file nào trong composeApp/main")
        val found = violations(
            files.filterNot { isUnder(it, "core/network") },
            Regex("""^\s*import\s+java\.net\.HttpURLConnection"""),
        )
        assertTrue(found.isEmpty(), "HttpURLConnection dùng ngoài core/network:\n" + found.joinToString("\n"))
    }
}
