package com.apppatcher.module;

import my.MrxSiN.gmailhideads.GmailModule;

/** Cài đặt Gmail (Gmail Hide Ads của MrxSiN, GPL-3.0). */
public final class GmailSettingsActivity extends SimpleToggleSettingsActivity {
    @Override protected String title() { return "Gmail"; }
    @Override protected String targetPackage() { return GmailModule.TARGET; }
    @Override protected String targetName() { return "Gmail"; }
    @Override protected String prefsGroup() { return GmailModule.GROUP; }
    @Override protected String prefsKey() { return GmailModule.KEY_ENABLED; }
    @Override protected String toggleName() { return "Ẩn quảng cáo tài trợ"; }
    @Override protected String toggleDesc() {
        return "Xóa dòng quảng cáo tài trợ trong tab Quảng cáo/Mạng xã hội của "
                + "Gmail, không để lại khoảng trống. Đổi xong khởi động lại Gmail.";
    }
    @Override protected String footer() {
        return "Dựa trên Gmail Hide Ads (MrxSiN, GPL-3.0). Gmail chỉ đưa quảng "
                + "cáo vào tab Quảng cáo/Mạng xã hội và không thường xuyên; tắt "
                + "tab Quảng cáo trong Gmail thì không còn quảng cáo để xóa. Tick "
                + "phạm vi Gmail trong LSPosed rồi buộc dừng Gmail mở lại.";
    }
}
