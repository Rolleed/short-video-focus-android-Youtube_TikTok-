package com.local.youtubefocus;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

public class YouTubeFocusService extends AccessibilityService {

    private static final Set<String> YOUTUBE_PACKAGES = new HashSet<>(Arrays.asList(
            "com.google.android.youtube",
            "app.revanced.android.youtube"
    ));

    private static final long CHECK_DEBOUNCE_MS = 90L;
    private static final long ACTION_THROTTLE_MS = 650L;
    private static final int MAX_NODES = 500;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windowManager;
    private View overlayView;
    private boolean overlayVisible = false;
    private long lastExitActionMs = 0L;

    private final Runnable checkRunnable = new Runnable() {
        @Override
        public void run() {
            evaluateActiveScreen();
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) {
            return;
        }
        CharSequence pkgCs = event.getPackageName();
        String pkg = pkgCs != null ? pkgCs.toString() : "";

        if (!YOUTUBE_PACKAGES.contains(pkg)) {
            if (!"com.local.youtubefocus".equals(pkg) && !"com.android.systemui".equals(pkg)) {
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
    public void onDestroy() {
        handler.removeCallbacks(checkRunnable);
        hideOverlay();
        super.onDestroy();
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
        if (!YOUTUBE_PACKAGES.contains(rootPkg)) {
            hideOverlay();
            return;
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenHeight = dm.heightPixels > 0 ? dm.heightPixels : 2000;

        ScanResult scan = scanTree(root, screenHeight);

        if (scan.shortsTabSelected || scan.shortsPlayerVisible) {
            showOverlay();
            tryExitShorts(scan.homeNode, false);
        } else {
            hideOverlay();
        }
    }

    private static final class ScanResult {
        boolean shortsTabSelected;
        boolean shortsPlayerVisible;
        AccessibilityNodeInfo homeNode;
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

        String viewId = node.getViewIdResourceName();
        if (viewId != null) {
            String idLower = viewId.toLowerCase(Locale.ROOT);
            if (idLower.contains(":id/reel_recycler")
                    || idLower.contains(":id/reel_watch_")
                    || idLower.contains(":id/reel_player_")
                    || idLower.contains(":id/reel_dyn_")
                    || idLower.contains(":id/shorts_player")
                    || idLower.contains(":id/shorts_container")) {
                result.shortsPlayerVisible = true;
            }
        }

        String label = extractLabel(node);
        if (!label.isEmpty()) {
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            boolean isBottomBar = bounds.top >= (int) (screenHeight * 0.78f);

            if (isBottomBar) {
                if ("shorts".equals(label)) {
                    if (isNodeOrParentSelected(node)) {
                        result.shortsTabSelected = true;
                    }
                } else if ("главная".equals(label) || "home".equals(label)) {
                    if (result.homeNode == null) {
                        result.homeNode = findClickableTarget(node);
                    }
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

    private void tryExitShorts(AccessibilityNodeInfo homeNode, boolean force) {
        long now = System.currentTimeMillis();
        if (!force && (now - lastExitActionMs) < ACTION_THROTTLE_MS) {
            return;
        }
        lastExitActionMs = now;
        if (homeNode != null) {
            homeNode.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK);
        }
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
        title.setText("Shorts отключены");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        container.addView(title);

        TextView body = new TextView(this);
        body.setText("YouTube Shorts заблокированы.\nОбычные видео, поиск, каналы и подписки работают как обычно.");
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

        Button btnHome = makeOverlayButton("На главную", Color.parseColor("#DC2626"));
        btnHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AccessibilityNodeInfo root = getRootInActiveWindow();
                AccessibilityNodeInfo homeNode = null;
                if (root != null) {
                    DisplayMetrics dm = getResources().getDisplayMetrics();
                    ScanResult scan = scanTree(root, dm.heightPixels > 0 ? dm.heightPixels : 2000);
                    homeNode = scan.homeNode;
                }
                tryExitShorts(homeNode, true);
            }
        });
        container.addView(btnHome, overlayButtonParams());

        Button btnExit = makeOverlayButton("Закрыть YouTube", Color.parseColor("#272C36"));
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
