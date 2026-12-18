package tn.loukious.facebookappadsremover.core

import android.util.Log
import tn.loukious.facebookappadsremover.ModuleMain
import io.github.libxposed.api.XposedModule

/**
 * Dual logging: logcat (readable via `adb logcat -s FacebookAppAdsRemover FBAR.Discovery`)
 * plus the framework's module log. The libxposed log implementation is
 * framework-dependent (some builds route it to a file we cannot reach from
 * the host), so logcat is the primary channel for on-device validation.
 *
 * AppPatcher v1.0.7: every line is also kept in a small in-process ring
 * buffer. On ColorOS the diagnostics report repeatedly came back with an
 * empty log section even though discovery had run — the FB process could
 * not read its own logcat back in a format the sanitizer recognised.
 * The report now reads this buffer first (still through the sanitizer),
 * so discovery/hook events are visible without logcat. Only the exception
 * type is buffered, never its message or stack trace.
 */
object L {

    @JvmStatic
    var module: ModuleMain? = null

    data class DiagLine(val timeMs: Long, val level: Char, val tag: String, val message: String)

    private const val MAX_BUFFER_LINES = 120
    private const val MAX_MESSAGE_CHARS = 600
    private val buffer = ArrayDeque<DiagLine>()

    private fun record(level: Char, tag: String, msg: String, tr: Throwable?) {
        val text = if (tr == null) msg else "$msg [${tr.javaClass.simpleName}]"
        synchronized(buffer) {
            buffer.addLast(DiagLine(System.currentTimeMillis(), level, tag, text.take(MAX_MESSAGE_CHARS)))
            while (buffer.size > MAX_BUFFER_LINES) buffer.removeFirst()
        }
    }

    /** Snapshot of this process's module log lines, oldest first. */
    fun snapshot(): List<DiagLine> = synchronized(buffer) { buffer.toList() }

    // v1.1.7 bản dùng lâu dài: log info chi tiết (discovery/appended/
    // handler/block-null) tắt hẳn — chỉ giữ cảnh báo/lỗi thật trong bộ
    // đệm tiến trình cho báo cáo chẩn đoán gọn.
    fun i(tag: String, msg: String) = Unit

    fun w(tag: String, msg: String, tr: Throwable? = null) {
        record('W', tag, msg, tr)
        Log.w(tag, msg, tr)
        module?.let { if (tr != null) it.log(Log.WARN, tag, msg, tr) else it.log(Log.WARN, tag, msg) }
    }

    fun e(tag: String, msg: String, tr: Throwable? = null) {
        record('E', tag, msg, tr)
        Log.e(tag, msg, tr)
        module?.let { if (tr != null) it.log(Log.ERROR, tag, msg, tr) else it.log(Log.ERROR, tag, msg) }
    }
}
