package tn.loukious.facebookappadsremover.core

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Nhật ký chẩn đoán BỀN qua tiến trình (v1.1.3).
 *
 * Bài học v1.1.2: quét targeted nút tải chạy ở tiến trình Facebook trước,
 * lại ghi "absent" mới, rồi tiến trình sau coi cache là tươi nên không quét
 * nữa — và toàn bộ nhật ký discovery chết theo tiến trình cũ. Báo cáo gửi
 * về chỉ còn thấy "reel=absent" mà không biết discovery chết ở giai đoạn
 * nào. Từ nay các dòng quan trọng (discovery nút tải story/reel, sự kiện
 * đổi tài khoản, activity launch bị chặn, lỗi hook đã bắt) được ghi vào
 * prefs riêng trong tiến trình Facebook và báo cáo chẩn đoán luôn in lại
 * phần này, bất kể tiến trình nào đã sinh ra chúng.
 *
 * Chỉ ghi tên class/method, số candidate, lý do loại và loại exception —
 * tuyệt đối không ghi userId/token/cookie/nội dung intent.
 */
object PersistentDiagLog {

    private const val PREFS = "fbar_diag_log"
    private const val KEY_LINES = "lines"
    private const val MAX_LINES = 300
    private const val MAX_CHARS = 60_000
    private const val MAX_LINE_CHARS = 500

    @Volatile private var prefs: SharedPreferences? = null
    private val lock = Any()
    private val timeFormat = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)

    /** Tag luôn lưu bền: toàn bộ đường nút tải + tài khoản. */
    private val PERSIST_TAGS = setOf("FBAR.ContextDownload", "FBAR.Account")

    /** Dòng của tag khác chỉ lưu khi khớp các mốc sự kiện quan trọng. */
    private val PERSIST_MARKERS = listOf(
        "Contextual download",
        "Contextual story",
        "Contextual reel",
        "quét lại nút tải",
        "blocked game ad activity launch",
        "account changed",
        "credentials cleared",
        "launch blocker",
        "theo dõi phiên đăng nhập",
        "discovery sources",
        "cache purge",
        "quét sạch",
        "block-null fired",
        "reels hook skipped",
        "reels hook blocked",
        "reel Download tapped",
        "tap did not open",
    )

    fun init(context: Context) {
        if (prefs != null) return
        prefs = runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }.getOrNull()
    }

    /** L gọi cho mọi dòng; tự lọc phần đáng lưu bền. Không bao giờ ném lỗi. */
    fun maybeRecord(level: Char, tag: String, message: String) {
        val p = prefs ?: return
        if (tag !in PERSIST_TAGS && PERSIST_MARKERS.none { it in message }) return
        runCatching {
            synchronized(lock) {
                val stamp = synchronized(timeFormat) { timeFormat.format(Date()) }
                val line = "$stamp $level/$tag: ${message.take(MAX_LINE_CHARS)}"
                val existing = p.getString(KEY_LINES, null)
                    ?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
                var lines = (existing + line).takeLast(MAX_LINES)
                var joined = lines.joinToString("\n")
                while (joined.length > MAX_CHARS && lines.size > 1) {
                    lines = lines.drop(1)
                    joined = lines.joinToString("\n")
                }
                // commit(): dòng discovery phải sống sót kể cả khi Facebook
                // bị giết ngay sau đó — apply() bất đồng bộ là đúng cách log
                // đã mất ở v1.1.2. Chỉ vài chục dòng mỗi lần quét/sự kiện.
                p.edit().putString(KEY_LINES, joined).commit()
            }
        }
    }

    /** Toàn bộ nhật ký bền hiện có, cũ trước mới sau. */
    fun snapshot(context: Context): List<String> {
        val p = prefs ?: runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }.getOrNull() ?: return emptyList()
        return runCatching {
            p.getString(KEY_LINES, null)?.split('\n')?.filter { it.isNotBlank() }
        }.getOrNull() ?: emptyList()
    }
}
