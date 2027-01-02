package com.local.tiktokfocus;

import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class TikTokFocusService extends AccessibilityService {

    private static final Set<String> TIKTOK_PACKAGES = new HashSet<>(Arrays.asList(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.zhiliaoapp.musically.go"
    ));

    private static final long CHECK_DEBOUNCE_MS = 90L;
    private static final long CLICK_THROTTLE_MS = 650L;
    private static final int MAX_NODES = 450;
    private static final String CHANNEL_ID = "tiktok_focus_guard_min";
    private static final int NOTIF_ID = 1001;

    public static volatile boolean isRunning = false;
    private static volatile TikTokFocusService activeInstance = null;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;
    private View overlayView;
    private boolean overlayVisible = false;
    private long lastInboxClickMs = 0L;

    private final Runnable checkRunnable = new Runnable() {
        @Override
        public void run() {
            evaluateActiveScreen();
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        isRunning = true;
        activeInstance = this;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        syncForegroundState();
    }

    public static void refreshForegroundMode() {
        TikTokFocusService svc = activeInstance;
        if (svc != null) {
            svc.handler.post(new Runnable() {
                @Override
                public void run() {
                    svc.syncForegroundState();
                }
            });
        }
    }

    private void syncForegroundState() {
        if (Prefs.isKeepAliveNotification(this)) {
            startForegroundNotification();
        } else {
            stopForegroundSafe();
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) {
            return;
        }
        CharSequence pkgCs = event.getPackageName();
        String pkg = pkgCs != null ? pkgCs.toString() : "";

        if (!TIKTOK_PACKAGES.contains(pkg)) {
            if (!"com.local.tiktokfocus".equals(pkg) && !"com.android.systemui".equals(pkg)) {
                hideOverlay();
            }
            return;
        }

        handler.removeCallbacks(checkRunnable);
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            evaluateActiveScreen();
        } else {
            handler.postDelayed(checkRunnable, CHECK_DEBOUNCE_MS);
        }
    }

    @Override
    public void onInterrupt() {
        handler.removeCallbacks(checkRunnable);
        hideOverlay();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        isRunning = false;
        if (activeInstance == this) {
            activeInstance = null;
        }
        handler.removeCallbacks(checkRunnable);
        hideOverlay();
        stopForegroundSafe();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        isRunning = false;
        if (activeInstance == this) {
            activeInstance = null;
        }
        handler.removeCallbacks(checkRunnable);
        hideOverlay();
        stopForegroundSafe();
        super.onDestroy();
    }

    private void startForegroundNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID,
                        "Защита TikTok Focus",
                        NotificationManager.IMPORTANCE_MIN
                );
                ch.setShowBadge(false);
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            }

            Intent openIntent = new Intent(this, MainActivity.class);
            openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(
                    this,
                    0,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(this, CHANNEL_ID)
                    : new Notification.Builder(this);

            Notification notif = builder
                    .setContentTitle("TikTok Focus — защита MIUI")
                    .setContentText("Чтобы это уведомление не мешало, отключите уведомления этого приложения в настройках.")
                    .setStyle(new Notification.BigTextStyle().bigText(
                            "Защита от выгрузки MIUI активна. Чтобы скрыть это уведомление и оно вам не мешало — зажмите его и отключите уведомления от этого приложения в настройках Android (защита при этом продолжит работать)."
                    ))
                    .setSmallIcon(R.drawable.ic_stat_focus)
                    .setOngoing(true)
                    .setContentIntent(pi)
                    .build();

            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, notif);
            }
        } catch (Exception ignored) {
        }
    }

    private void stopForegroundSafe() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } catch (Exception ignored) {
        }
    }

    private void evaluateActiveScreen() {
        if (!Prefs.isEnabled(this)) {
            hideOverlay();
            return;
        }

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) {
            return;
        }

        CharSequence rootPkgCs = root.getPackageName();
        String rootPkg = rootPkgCs != null ? rootPkgCs.toString() : "";
        if (!TIKTOK_PACKAGES.contains(rootPkg)) {
            hideOverlay();
            return;
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenHeight = dm.heightPixels > 0 ? dm.heightPixels : 2000;
        boolean blockFriends = Prefs.isBlockFriendsTab(this);

        ScanResult scan = scanTree(root, screenHeight);

        boolean safeTab = (scan.inboxTabSelected || scan.profileTabSelected) && !scan.topFeedTabVisible;
        boolean blockedFeed = scan.homeTabSelected
                || scan.topFeedTabVisible
                || (blockFriends && scan.friendsTabSelected);

        if (safeTab) {
            hideOverlay();
        } else if (blockedFeed) {
            showOverlay();
            tryClickInbox(scan.inboxNode, false);
        } else {
            // Inside DM chat, video opened from DM, or other non-feed screen
            hideOverlay();
        }
    }

    private static final class ScanResult {
        boolean homeTabSelected;
        boolean friendsTabSelected;
        boolean inboxTabSelected;
        boolean profileTabSelected;
        boolean topFeedTabVisible;
        AccessibilityNodeInfo inboxNode;
        int visited;
    }

    private ScanResult scanTree(AccessibilityNodeInfo root, int screenHeight) {
        ScanResult result = new ScanResult();
        scanRecursive(root, screenHeight, result);
        return result;
    }

    private void scanRecursive(AccessibilityNodeInfo node, int screenHeight, ScanResult result) {
        if (node == null || result.visited >= MAX_NODES) {
            return;
        }
        result.visited++;

        String label = extractLabel(node);
        if (!label.isEmpty()) {
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            boolean isBottomBar = bounds.top >= (int) (screenHeight * 0.78f);
            boolean isTopBar = bounds.top >= 0 && bounds.top <= (int) (screenHeight * 0.22f);
            boolean selected = isNodeOrParentSelected(node);

            if (isBottomBar) {
                if (matchesAny(label, "главная", "home")) {
                    if (selected) {
                        result.homeTabSelected = true;
                    }
                } else if (matchesAny(label, "друзья", "friends")) {
                    if (selected) {
                        result.friendsTabSelected = true;
                    }
                } else if (matchesAny(label, "входящие", "inbox", "уведомления", "notifications")) {
                    if (selected) {
                        result.inboxTabSelected = true;
                    }
                    if (result.inboxNode == null) {
                        result.inboxNode = findClickableTarget(node);
                    }
                } else if (matchesAny(label, "профиль", "profile", "я", "me")) {
                    if (selected) {
                        result.profileTabSelected = true;
                    }
                }
            }

            if (isTopBar) {
                if (matchesAny(label, "рекомендации", "for you", "подписки", "following")) {
                    result.topFeedTabVisible = true;
                }
            }
        }

        int count = node.getChildCount();
        for (int i = 0; i < count && result.visited < MAX_NODES; i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                scanRecursive(child, screenHeight, result);
            }
        }
    }

    private String extractLabel(AccessibilityNodeInfo node) {
        CharSequence text = node.getText();
        if (text != null && text.length() > 0) {
            return text.toString().trim().toLowerCase(Locale.ROOT);
        }
        CharSequence desc = node.getContentDescription();
        if (desc != null && desc.length() > 0) {
            return desc.toString().trim().toLowerCase(Locale.ROOT);
        }
        return "";
    }

    private boolean matchesAny(String label, String... targets) {
        for (String t : targets) {
            if (label.equals(t)) {
                return true;
            }
        }
        return false;
    }

    private boolean isNodeOrParentSelected(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo cur = node;
        for (int depth = 0; depth < 3 && cur != null; depth++) {
            if (cur.isSelected()) {
                return true;
            }
            cur = cur.getParent();
        }
        return false;
    }

    private AccessibilityNodeInfo findClickableTarget(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo cur = node;
        for (int depth = 0; depth < 4 && cur != null; depth++) {
            if (cur.isClickable()) {
                return cur;
            }
            cur = cur.getParent();
        }
        return node;
    }

    private void tryClickInbox(AccessibilityNodeInfo inboxNode, boolean force) {
        if (inboxNode == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!force && (now - lastInboxClickMs) < CLICK_THROTTLE_MS) {
            return;
        }
        lastInboxClickMs = now;
        inboxNode.performAction(AccessibilityNodeInfo.ACTION_CLICK);
    }

    private void showOverlay() {
        if (overlayVisible || windowManager == null) {
            return;
        }
        if (overlayView == null) {
            overlayView = buildOverlayView();
        }
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        lp.gravity = Gravity.CENTER;
        try {
            windowManager.addView(overlayView, lp);
            overlayVisible = true;
        } catch (Exception ignored) {
        }
    }

    private void hideOverlay() {
        if (!overlayVisible || windowManager == null || overlayView == null) {
            return;
        }
        try {
            windowManager.removeView(overlayView);
        } catch (Exception ignored) {
        }
        overlayVisible = false;
    }

    private View buildOverlayView() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER);
        container.setBackgroundColor(Color.parseColor("#F50B0D11"));
        int pad = dp(28);
        container.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Лента отключена");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        container.addView(title);

        TextView body = new TextView(this);
        body.setText("Рекомендации и подписки скрыты.\nОткрыты только сообщения и видео от друзей во «Входящих».");
        body.setTextColor(Color.parseColor("#B0B7C3"));
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        body.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        bodyLp.topMargin = dp(10);
        bodyLp.bottomMargin = dp(26);
        container.addView(body, bodyLp);

        Button btnInbox = makeOverlayButton("Перейти во Входящие", Color.parseColor("#2563EB"));
        btnInbox.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AccessibilityNodeInfo root = getRootInActiveWindow();
                if (root != null) {
                    DisplayMetrics dm = getResources().getDisplayMetrics();
                    ScanResult scan = scanTree(root, dm.heightPixels > 0 ? dm.heightPixels : 2000);
                    tryClickInbox(scan.inboxNode, true);
                }
            }
        });
        container.addView(btnInbox, overlayButtonParams());

        Button btnExit = makeOverlayButton("Закрыть TikTok", Color.parseColor("#272C36"));
        btnExit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideOverlay();
                performGlobalAction(GLOBAL_ACTION_HOME);
            }
        });
        container.addView(btnExit, overlayButtonParams());

        return container;
    }

    private Button makeOverlayButton(String text, int color) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(12));
        btn.setBackground(bg);
        btn.setPadding(dp(18), dp(14), dp(18), dp(14));
        return btn;
    }

    private LinearLayout.LayoutParams overlayButtonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(10);
        return lp;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
