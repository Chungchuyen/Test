package com.golda.patchertiktok;

/**
 * Bảng màu chung của App Patcher cho các bề mặt riêng của phần TikTok.
 * {@link #of} dùng cho các mảnh vẽ trong bảng của TikTok; {@link #settings}
 * dùng cho màn hình cài đặt. AMOLED vẫn đen tuyền khi người dùng bật.
 */
final class Palette {
    final boolean dark;
    /** Màn hình cài đặt dùng công tắc phẳng, không bóng và không dấu tích. */
    final boolean mono;
    final int background;
    final int statusBar;
    final int card;
    final int pressed;
    final int textPrimary;
    final int textSecondary;
    final int textTertiary;
    final int chevron;
    final int field;
    final int accent;
    final int trackOn;
    final int trackOff;
    final int thumb;
    /** Nền lặng dưới các dấu nhỏ. */
    final int deep;
    /** Màu dấu nhỏ vẽ trên {@link #deep}. */
    final int frost;
    /** Thanh khởi động lại: đảo màu để nổi bật trên màn hình. */
    final int warm;
    final int onWarm;
    /** Đường mảnh cho dấu viền. */
    final int hairline;

    private Palette(boolean dark) {
        this.dark = dark;
        mono = false;
        if (dark) {
            background = 0xFF0B1220;
            statusBar = 0xFF0B1220;
            card = 0xFF121C2E;
            pressed = 0xFF1C2A42;
            textPrimary = 0xFFE6EDF7;
            textSecondary = 0xFFA8B8CC;
            textTertiary = 0xFF8FA1B8;
            chevron = 0xFF8FA1B8;
            field = 0xFF1C2A42;
            trackOff = 0xFF3A4C68;
        } else {
            background = 0xFFF4F6FB;
            statusBar = 0xFFF4F6FB;
            card = 0xFFFFFFFF;
            pressed = 0xFFE8EDF5;
            textPrimary = 0xFF14213D;
            textSecondary = 0xFF5B6B82;
            textTertiary = 0xFF8FA1B8;
            chevron = 0xFF8FA1B8;
            field = 0xFFE8EDF5;
            trackOff = 0xFFC4CFDE;
        }
        accent = dark ? 0xFF8FB4FF : 0xFF2563EB;
        trackOn = dark ? 0xFF5EEAD4 : 0xFF0F766E;
        thumb = 0xFFFFFFFF;
        deep = dark ? 0xFF1D3A6E : 0xFFDCE8FF;
        frost = accent;
        warm = dark ? 0xFFF2B866 : 0xFFFBEFD9;
        onWarm = dark ? 0xFF3A2A12 : 0xFF8A5510;
        hairline = 0;
    }

    /**
     * Màn hình cài đặt theo bảng màu chung App Patcher. Màu nhấn mặc định là
     * primary chung; nếu người dùng đã chọn màu nhấn riêng cho TikTok
     * ({@code accent != 0}) thì giữ nguyên lựa chọn đó.
     */
    private Palette(boolean dark, boolean amoled, int accent) {
        this.dark = dark;
        mono = true;
        if (dark) {
            background = amoled ? 0xFF000000 : 0xFF0B1220;
            statusBar = background;
            card = amoled ? 0xFF10151F : 0xFF121C2E;
            pressed = 0xFF1C2A42;
            textPrimary = 0xFFE6EDF7;
            textSecondary = 0xFFA8B8CC;
            textTertiary = 0xFF8FA1B8;
            chevron = 0xFF8FA1B8;
            field = 0xFF1C2A42;
            trackOff = 0xFF3A4C68;
            thumb = 0xFFA8B8CC;
            hairline = 0x263A4C68;
        } else {
            background = 0xFFF4F6FB;
            statusBar = background;
            card = 0xFFFFFFFF;
            pressed = 0xFFE8EDF5;
            textPrimary = 0xFF14213D;
            textSecondary = 0xFF5B6B82;
            textTertiary = 0xFF8FA1B8;
            chevron = 0xFF8FA1B8;
            field = 0xFFE8EDF5;
            trackOff = 0xFFC4CFDE;
            thumb = 0xFFFFFFFF;
            hairline = 0x26C4CFDE;
        }
        deep = dark ? 0xFF1D3A6E : 0xFFDCE8FF;
        frost = dark ? 0xFF8FB4FF : 0xFF2563EB;
        warm = textPrimary;
        onWarm = background;
        this.accent = accent != 0 ? accent : frost;
        trackOn = this.accent;
    }

    private static final Palette DARK = new Palette(true);
    private static final Palette LIGHT = new Palette(false);

    static Palette of(boolean dark) { return dark ? DARK : LIGHT; }

    /**
     * Bảng màu màn hình cài đặt. {@code accent} là màu người dùng tự chọn, hoặc 0
     * nếu không có; màu xám/gần đen coi như không có vì trạng thái bật sẽ trông như tắt,
     * khi đó dùng primary chung của App Patcher.
     */
    static Palette settings(boolean dark, boolean amoled, int accent) {
        if (accent != 0) {
            float[] hsv = new float[3];
            android.graphics.Color.colorToHSV(accent, hsv);
            if (hsv[1] < 0.25f || hsv[2] < 0.35f) accent = 0;
        }
        return new Palette(dark, amoled, accent);
    }
}
