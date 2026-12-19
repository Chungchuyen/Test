/*
 * Phần Messenger lấy từ FacebookGoodies của YMGPwcca
 * (https://github.com/YMGPwcca/FacebookGoodies), giấy phép Apache-2.0.
 * Bản quyền thuộc tác giả gốc; xem LICENSE-FacebookGoodies.txt ở thư mục gốc
 * project. Đã sửa để chạy trên libxposed API 102 của AppPatcher (lớp đệm
 * de.robv.android.xposed) và đọc cài đặt từ remote preferences thay cho
 * ContentProvider của bản gốc.
 */
package ymg.pwcca.facebookgoodies;

enum MessengerBuild {
    MESSENGER_584_1, MESSENGER_585, MESSENGER_586, MESSENGER_586_REBUILD,
    MESSENGER_588, MESSENGER_588_1, MESSENGER_589, MESSENGER_590, UNSUPPORTED;

    static MessengerBuild identify(String versionName, long versionCode) {
        if ("584.1.0.61.98".equals(versionName) && versionCode == 346817021L)
            return MESSENGER_584_1;
        if ("585.0.0.53.94".equals(versionName) && versionCode == 347015062L)
            return MESSENGER_585;
        if ("586.0.0.55.92".equals(versionName) && versionCode == 347215273L)
            return MESSENGER_586;
        if ("586.0.0.55.92".equals(versionName) && versionCode == 347215343L)
            return MESSENGER_586_REBUILD;
        if ("588.0.0.20.98".equals(versionName) && versionCode == 347610371L)
            return MESSENGER_588;
        if ("588.1.0.66.98".equals(versionName) && versionCode == 347617585L)
            return MESSENGER_588_1;
        if ("589.0.0.118.98".equals(versionName) && versionCode == 347826165L)
            return MESSENGER_589;
        if ("590.0.0.61.199".equals(versionName) && versionCode == 348023593L)
            return MESSENGER_590;
        return UNSUPPORTED;
    }

    boolean is586() { return this == MESSENGER_586 || this == MESSENGER_586_REBUILD; }

    // These builds share the hook entry points introduced in 588.
    boolean is588() { return this == MESSENGER_588 || this == MESSENGER_588_1 || usesGroupedRows(); }

    boolean usesGroupedRows() { return this == MESSENGER_589 || this == MESSENGER_590; }

}
