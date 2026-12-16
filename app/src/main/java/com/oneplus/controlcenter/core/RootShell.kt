package com.oneplus.controlcenter.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Root access is requested only when the user starts a diagnostic action. */
data class ShellResult(val exitCode: Int, val output: String) {
    val success: Boolean get() = exitCode == 0
}

object RootShell {
    suspend fun runReadOnly(command: String): ShellResult = withContext(Dispatchers.IO) {
        // Callers pass only app-authored diagnostic commands; never interpolate user input.
        try {
            val process = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val code = process.waitFor()
            ShellResult(code, output.trim())
        } catch (t: Throwable) {
            ShellResult(-1, t.message ?: "Không thể gọi su")
        }
    }
}
