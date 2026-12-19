/*
 * Phần Messenger lấy từ FacebookGoodies của YMGPwcca
 * (https://github.com/YMGPwcca/FacebookGoodies), giấy phép Apache-2.0.
 * Bản quyền thuộc tác giả gốc; xem LICENSE-FacebookGoodies.txt ở thư mục gốc
 * project. Đã sửa để chạy trên libxposed API 102 của AppPatcher (lớp đệm
 * de.robv.android.xposed) và đọc cài đặt từ remote preferences thay cho
 * ContentProvider của bản gốc.
 */
package ymg.pwcca.facebookgoodies;

import android.content.Context;
import android.os.Bundle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

final class MessengerPrivacyHooks {
    private volatile boolean seen;
    private volatile boolean localRead;
    private volatile boolean markers;
    private volatile boolean typing;
    private volatile boolean storySeen;
    private volatile boolean presence;
    private volatile boolean inboxAds;
    private volatile boolean aiSummary;
    private volatile boolean hideInstant;
    private final AtomicInteger installedHooks = new AtomicInteger();
    private final AtomicInteger readsBlocked = new AtomicInteger();
    private final AtomicInteger typingBlocked = new AtomicInteger();
    private final AtomicInteger storiesBlocked = new AtomicInteger();
    private final AtomicInteger presenceBlocked = new AtomicInteger();
    private final AtomicInteger inboxAdsRemoved = new AtomicInteger();
    private final AtomicInteger summaryHidden = new AtomicInteger();
    private final AtomicInteger errors = new AtomicInteger();
    private volatile String lastReport;
    private volatile String lastConfig;
    private int aiHooks;
    private int presenceHooks;
    private int inboxAdHook;
    private int summaryHooks;
    private int chatMenuHooks;
    private MessengerReadControls readControls;
    private MessengerMessageBorders messageBorders;
    private MessengerChatMenu chatMenu;

    static void install(Context app, ClassLoader loader, int aiHooks, MessengerBuild build) {
        MessengerPrivacyHooks hooks = new MessengerPrivacyHooks();
        hooks.aiHooks = aiHooks;
        hooks.refresh(app);
        XposedBridge.log("FacebookGoodies: Messenger privacy enabled seen=" + hooks.seen
                + " localRead=" + hooks.localRead + " markers=" + hooks.markers
                + " typing=" + hooks.typing + " story=" + hooks.storySeen
                + " presence=" + hooks.presence + " inboxAds=" + hooks.inboxAds
                + " aiSummary=" + hooks.aiSummary);
        hooks.readControls = new MessengerReadControls(app, loader,
                () -> hooks.seen, () -> hooks.localRead, () -> hooks.markers, build);
        hooks.readControls.install();
        hooks.messageBorders = new MessengerMessageBorders(app, loader, hooks.readControls,
                () -> hooks.markers, build);
        hooks.messageBorders.install();
        hooks.chatMenu = new MessengerChatMenu(loader, build, hooks.readControls, () -> hooks.seen);
        hooks.chatMenuHooks = hooks.chatMenu.install();
        hooks.installSeen(loader, build);
        hooks.installTyping(loader, build);
        hooks.installStorySeen(loader, build);
        hooks.installPresence(loader);
        hooks.installInboxAds(loader, build);
        hooks.installAiSummary(loader, build);
        if (build.usesGroupedRows()) hooks.installInstantButton(loader, build);
        hooks.report(app);
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "FacebookGoodies-Messenger-settings");
            thread.setDaemon(true);
            return thread;
        }).scheduleWithFixedDelay(() -> {
            try {
                hooks.refresh(app);
                hooks.report(app);
            } catch (Throwable ignored) {
                // Tác vụ nền lỗi không được giết lịch refresh/report.
            }
        }, 2, 2, TimeUnit.SECONDS);
    }

    private void report(Context app) {
        Bundle status = new Bundle();
        status.putBoolean("supported", true);
        status.putInt("hooks", installedHooks.get() + aiHooks
                + (readControls == null ? 0 : readControls.installedGroups())
                + (messageBorders == null ? 0 : messageBorders.installedHooks())
                + presenceHooks + inboxAdHook + summaryHooks + chatMenuHooks);
        status.putInt("aiFab", aiHooks > 0 ? 1 : 0);
        status.putInt("reads", readsBlocked.get() + (readControls == null ? 0 : readControls.blockedCount()));
        status.putInt("typing", typingBlocked.get());
        status.putInt("stories", storiesBlocked.get());
        status.putInt("presence", presenceBlocked.get());
        status.putInt("inboxAds", inboxAdsRemoved.get());
        status.putInt("aiSummary", summaryHidden.get());
        status.putInt("chatMenu", chatMenu == null ? 0 : chatMenu.toggleCount());
        status.putInt("chatMenuShown", chatMenu == null ? 0 : chatMenu.shownCount());
        status.putInt("readsAllowed", readControls == null ? 0 : readControls.allowedCount());
        status.putInt("manualSeen", readControls == null ? 0 : readControls.manualSentCount());
        status.putInt("errors", errors.get() + (readControls == null ? 0 : readControls.errorCount())
                + (messageBorders == null ? 0 : messageBorders.errorCount())
                + (chatMenu == null ? 0 : chatMenu.errorCount()));
        // Bản ổn định: chỉ gửi bộ đếm khi số liệu đổi, không IPC/ghi prefs
        // mỗi 2 giây. Refresh cài đặt vẫn 2 giây trong tiến trình Messenger.
        String fingerprint = status.toString();
        if (fingerprint.equals(lastReport)) return;
        lastReport = fingerprint;
        try { MessengerConfig.report(app, status); }
        catch (RuntimeException ignored) { }
    }

    private void refresh(Context app) {
        try {
            Bundle config = MessengerConfig.bundle();
            seen = config != null && config.getBoolean("messenger_seen");
            localRead = config != null && config.getBoolean("messenger_local_read");
            markers = config != null && config.getBoolean("messenger_markers");
            typing = config != null && config.getBoolean("messenger_typing");
            storySeen = config != null && config.getBoolean("messenger_story_seen");
            presence = config != null && config.getBoolean("messenger_presence");
            inboxAds = config != null && config.getBoolean("messenger_inbox_ads");
            aiSummary = config != null && config.getBoolean("messenger_ai_summary");
            hideInstant = config != null && config.getBoolean("messenger_hide_instant");
        } catch (RuntimeException failure) {
            seen = localRead = markers = typing = storySeen = presence = inboxAds = aiSummary = false;
            hideInstant = false;
        }
        // Bản tối ưu v1.3.0: refresh cài đặt vẫn 2 giây để công tắc áp dụng
        // nhanh, nhưng chỉ chạm UI (nút đã xem/marker) khi cấu hình thật sự
        // đổi, không post việc lên main thread mỗi 2 giây khi không đổi gì.
        String fingerprint = seen + "|" + localRead + "|" + markers + "|" + typing
                + "|" + storySeen + "|" + presence + "|" + inboxAds + "|" + aiSummary
                + "|" + hideInstant;
        if (!fingerprint.equals(lastConfig)) {
            lastConfig = fingerprint;
            if (readControls != null) readControls.updateButtonVisibility();
            if (messageBorders != null) messageBorders.refresh();
        }
    }

    private void installSeen(ClassLoader loader, MessengerBuild build) {
        try {
            boolean messenger585 = build == MessengerBuild.MESSENGER_585;
            boolean messenger586 = build.is586();
            boolean messenger588 = build.is588();
            String callbackName = messenger588 ? MessengerHostBindings.type588(build, "X.Cno") : build == MessengerBuild.MESSENGER_584_1
                    ? "X.FZ1" : MessengerHostBindings.typeName(build, "X.Gmd");
            int readAction = build == MessengerBuild.MESSENGER_589 ? 1
                    : messenger588 ? 0 : messenger586 ? 4 : messenger585 ? 5 : 3;
            Class<?> callback = Class.forName(callbackName, false, loader);
            Field kind = callback.getDeclaredField("$t");
            Field futureField = callback.getDeclaredField("A03");
            kind.setAccessible(true);
            futureField.setAccessible(true);
            hookVoid(callback.getDeclaredMethod("onCompletion", Object.class), new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) throws IllegalAccessException {
                    if (seen && kind.getInt(param.thisObject) == readAction
                            && cancelAndSkip(param, futureField.get(param.thisObject)))
                        readsBlocked.incrementAndGet();
                }
            });

            Class<?> shim = Class.forName("com.facebook.messengershimcqljava.SHIMThreadWriterQuery", false, loader);
            hookVoid(shim.getDeclaredMethod("nativeSHIMTransportHybridThreadMarkThreadRead",
                    long.class, long.class, long.class, String.class), new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if (seen) {
                        param.setResult(null);
                        readsBlocked.incrementAndGet();
                    }
                }
            });
            XposedBridge.log("FacebookGoodies: Messenger seen hooks installed");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            errors.incrementAndGet();
            XposedBridge.log("FacebookGoodies: Messenger seen hook unavailable: " + failure.getClass().getSimpleName());
        }
    }

    private void installTyping(ClassLoader loader, MessengerBuild build) {
        try {
            boolean messenger585 = build == MessengerBuild.MESSENGER_585;
            boolean messenger586 = build.is586();
            boolean messenger588 = build.is588();
            String mqttName = messenger588 ? MessengerHostBindings.type588(build, "X.3gn") : build == MessengerBuild.MESSENGER_584_1
                    ? "X.3hu" : MessengerHostBindings.typeName(build, "X.3hT");
            Class<?> mqtt = Class.forName(mqttName, false, loader);
            hookVoid(mqtt.getDeclaredMethod("A00", Integer.class, String.class, byte[].class), new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if (typing && "/t_st".equals(param.args[1])) {
                        param.setResult(null);
                        typingBlocked.incrementAndGet();
                    }
                }
            });

            String callbackName = messenger588 ? MessengerHostBindings.type588(build, "X.6S3") : build == MessengerBuild.MESSENGER_584_1
                    ? "X.9qD" : MessengerHostBindings.typeName(build, "X.Ak3");
            Class<?> callback = Class.forName(callbackName, false, loader);
            Method completion = callback.getDeclaredMethod("onCompletion", Object.class);
            if (messenger585 || messenger586 || messenger588) {
                hookVoid(completion, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam param) {
                        if (typing) {
                            param.setResult(null);
                            typingBlocked.incrementAndGet();
                        }
                    }
                });
            } else {
                Field futureField = callback.getDeclaredField("A01");
                futureField.setAccessible(true);
                hookVoid(completion, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam param) throws IllegalAccessException {
                        if (typing && cancelAndSkip(param, futureField.get(param.thisObject)))
                            typingBlocked.incrementAndGet();
                    }
                });
            }
            XposedBridge.log("FacebookGoodies: Messenger typing hooks installed");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            errors.incrementAndGet();
            XposedBridge.log("FacebookGoodies: Messenger typing hook unavailable: " + failure.getClass().getSimpleName());
        }
    }

    private void installStorySeen(ClassLoader loader, MessengerBuild build) {
        try {
            Class<?> card = Class.forName("com.facebook.messaging.montage.model.MontageCard", false, loader);
            boolean messenger585 = build == MessengerBuild.MESSENGER_585;
            boolean messenger586 = build.is586();
            boolean messenger588 = build.is588();
            XC_MethodHook skip = new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if (storySeen) {
                        param.setResult(null);
                        storiesBlocked.incrementAndGet();
                    }
                }
            };
            if (messenger585 || messenger586 || messenger588) {
                Class<?> callback = Class.forName(messenger588 ? MessengerHostBindings.type588(build, "X.SSw")
                        : MessengerHostBindings.typeName(build, "X.K4W"), false, loader);
                int firstStoryReadAction = build == MessengerBuild.MESSENGER_590 ? 2
                        : build.usesGroupedRows() ? 6
                        : build == MessengerBuild.MESSENGER_588_1 ? 5
                        : messenger588 ? 2 : messenger586 ? 1 : 14;
                Field kind = callback.getDeclaredField("$t");
                Field futureField = callback.getDeclaredField("A03");
                kind.setAccessible(true);
                futureField.setAccessible(true);
                hookVoid(callback.getDeclaredMethod("onCompletion", Object.class), new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam param) throws IllegalAccessException {
                        int action = kind.getInt(param.thisObject);
                        boolean markRead = action == firstStoryReadAction || action == firstStoryReadAction + 1;
                        if (storySeen && markRead
                                && cancelAndSkip(param, futureField.get(param.thisObject)))
                            storiesBlocked.incrementAndGet();
                    }
                });
                Class<?> handler = Class.forName(messenger588 ? MessengerHostBindings.type588(build, "X.SJL")
                        : MessengerHostBindings.typeName(build, "X.VIG"), false, loader);
                hookVoid(MessengerHostBindings.method(build, handler, messenger588 ? "EFm" : "DTN",
                        card, boolean.class), skip);
            } else {
                for (String name : new String[]{"X.Nwi", "X.Nwj"}) {
                    Class<?> handler = Class.forName(name, false, loader);
                    hookVoid(handler.getDeclaredMethod("C7r", card, boolean.class), skip);
                }
            }
            XposedBridge.log("FacebookGoodies: Messenger story seen hooks installed");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            errors.incrementAndGet();
            XposedBridge.log("FacebookGoodies: Messenger story seen hook unavailable: " + failure.getClass().getSimpleName());
        }
    }

    private void installPresence(ClassLoader loader) {
        try {
            presenceHooks = MessengerPresenceHooks.install(loader, () -> presence, presenceBlocked);
            XposedBridge.log("FacebookGoodies: Messenger presence hooks=" + presenceHooks);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            errors.incrementAndGet();
            XposedBridge.log("FacebookGoodies: Messenger presence hook unavailable: "
                    + failure.getClass().getSimpleName());
        }
    }

    private void installInboxAds(ClassLoader loader, MessengerBuild build) {
        try {
            inboxAdHook = MessengerInboxAds.install(loader, build, () -> inboxAds, inboxAdsRemoved);
            XposedBridge.log("FacebookGoodies: Messenger inbox ads hook installed");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            errors.incrementAndGet();
            XposedBridge.log("FacebookGoodies: Messenger inbox ads hook unavailable: "
                    + failure.getClass().getSimpleName());
        }
    }

    private void installAiSummary(ClassLoader loader, MessengerBuild build) {
        try {
            summaryHooks = MessengerAiSummary.install(loader, build, () -> aiSummary, summaryHidden);
            XposedBridge.log("FacebookGoodies: Messenger AI summary hooks=" + summaryHooks);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            errors.incrementAndGet();
            XposedBridge.log("FacebookGoodies: Messenger AI summary hook unavailable: "
                    + failure.getClass().getSimpleName());
        }
    }

    private void installInstantButton(ClassLoader loader, MessengerBuild build) {
        for (String name : new String[]{"X.L0x", "X.L3a"}) {
            try {
                Class<?> component = Class.forName(MessengerHostBindings.groupedType(build, name), false, loader);
                Class<?> context = Class.forName(MessengerHostBindings.type588(build, "X.28I"), false, loader);
                Method render = component.getDeclaredMethod("render", context);
                if (render.getReturnType() != Class.forName(MessengerHostBindings.type588(build, "X.1Fd"), false, loader))
                    throw new NoSuchMethodException("Messenger Instant render contract changed");
                XposedBridge.hookMethod(render, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam param) {
                        if (hideInstant) param.setResult(null);
                    }
                });
                installedHooks.incrementAndGet();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
                errors.incrementAndGet();
                XposedBridge.log("FacebookGoodies: Messenger Instant button hook unavailable: "
                        + name + " " + failure.getClass().getSimpleName());
            }
        }
    }

    private static boolean cancelAndSkip(XC_MethodHook.MethodHookParam param, Object value) {
        if (!(value instanceof Future<?>)) return false;
        Future<?> future = (Future<?>) value;
        if (future.cancel(false) || future.isCancelled()) {
            param.setResult(null);
            return true;
        }
        return false;
    }

    private void hookVoid(Method method, XC_MethodHook callback) throws NoSuchMethodException {
        if (method.getReturnType() != void.class)
            throw new NoSuchMethodException("Messenger hook return contract changed: " + method.getName());
        XposedBridge.hookMethod(method, callback);
        installedHooks.incrementAndGet();
    }
}
