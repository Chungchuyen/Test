package com.golda.patchertiktok;

/**
 * Bảng màu Apple design của App Patcher cho các bề mặt riêng của phần TikTok.
 * Một màu nhấn duy nhất là xanh Apple; AMOLED vẫn đen tuyền.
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
            background = 0xFF000000;
            statusBar = 0xFF000000;
            card = 0xFF1C1C1E;
            pressed = 0xFF2C2C2E;
            textPrimary = 0xFFFFFFFF;
            textSecondary = 0xFF98989F;
            textTertiary = 0xFF636366;
            chevron = 0xFF636366;
            field = 0xFF2C2C2E;
            trackOff = 0xFF39393D;
        } else {
            background = 0xFFF5F5F7;
            statusBar = 0xFFF5F5F7;
            card = 0xFFFFFFFF;
            pressed = 0xFFE8E8ED;
            textPrimary = 0xFF1D1D1F;
            textSecondary = 0xFF6E6E73;
            textTertiary = 0xFF86868B;
            chevron = 0xFFAEAEB2;
            field = 0xFFE8E8ED;
            trackOff = 0xFFD1D1D6;
        }
        accent = dark ? 0xFF2997FF : 0xFF0066CC;
        trackOn = accent;
        thumb = 0xFFFFFFFF;
        deep = dark ? 0xFF0A2A4A : 0xFFD6E8F7;
        frost = accent;
        warm = dark ? 0xFFF2B866 : 0xFFFBEFD9;
        onWarm = dark ? 0xFF3A2A12 : 0xFF8A5510;
        hairline = 0;
    }

    /**
     * Màn hình cài đặt theo Apple design. Màu nhấn mặc định là
     * xanh Apple (#0066CC sáng / #2997FF tối); nếu người dùng đã chọn màu nhấn riêng cho TikTok
     * ({@code accent != 0}) thì giữ nguyên lựa chọn đó.
     */
    private Palette(boolean dark, boolean amoled, int accent) {
        this.dark = dark;
        mono = true;
        if (dark) {
            background = 0xFF000000;
            statusBar = background;
            card = 0xFF1C1C1E;
            pressed = 0xFF2C2C2E;
            textPrimary = 0xFFFFFFFF;
            textSecondary = 0xFF98989F;
            textTertiary = 0xFF636366;
            chevron = 0xFF636366;
            field = 0xFF2C2C2E;
            trackOff = 0xFF39393D;
            thumb = 0xFFFFFFFF;
            hairline = 0xFF38383A;
        } else {
            background = 0xFFF5F5F7;
            statusBar = background;
            card = 0xFFFFFFFF;
            pressed = 0xFFE8E8ED;
            textPrimary = 0xFF1D1D1F;
            textSecondary = 0xFF6E6E73;
            textTertiary = 0xFF86868B;
            chevron = 0xFFAEAEB2;
            field = 0xFFE8E8ED;
            trackOff = 0xFFD1D1D6;
            thumb = 0xFFFFFFFF;
            hairline = 0xFFE0E0E0;
        }
        deep = dark ? 0xFF0A2A4A : 0xFFD6E8F7;
        frost = dark ? 0xFF2997FF : 0xFF0066CC;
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
     * khi đó dùng xanh Apple mặc định.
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
