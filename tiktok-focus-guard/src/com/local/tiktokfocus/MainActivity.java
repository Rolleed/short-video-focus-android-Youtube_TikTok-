package com.local.tiktokfocus;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private TextView statusBadge;
    private TextView statusHint;
    private Switch switchEnabled;
    private Switch switchFriends;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0F1115"));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(36), pad, pad);

        TextView title = new TextView(this);
        title.setText("TikTok Focus");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Убирает ленту рекомендаций и подписок, оставляя только личные сообщения и видео от друзей.");
        subtitle.setTextColor(Color.parseColor("#A0A6B1"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        subLp.topMargin = dp(6);
        subLp.bottomMargin = dp(20);
        root.addView(subtitle, subLp);

        // Status card
        LinearLayout statusCard = makeCard();
        statusBadge = new TextView(this);
        statusBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        statusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        statusCard.addView(statusBadge);

        statusHint = new TextView(this);
        statusHint.setTextColor(Color.parseColor("#A0A6B1"));
        statusHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        hintLp.topMargin = dp(6);
        statusCard.addView(statusHint, hintLp);
        root.addView(statusCard, cardParams());

        // Settings card
        LinearLayout settingsCard = makeCard();
        switchEnabled = new Switch(this);
        switchEnabled.setText("Блокировать ленту (Рекомендации / Подписки)");
        switchEnabled.setTextColor(Color.WHITE);
        switchEnabled.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        switchEnabled.setChecked(Prefs.isEnabled(this));
        switchEnabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Prefs.setEnabled(MainActivity.this, isChecked);
            }
        });
        settingsCard.addView(switchEnabled);

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#2A2F3A"));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        divLp.topMargin = dp(14);
        divLp.bottomMargin = dp(14);
        settingsCard.addView(divider, divLp);

        switchFriends = new Switch(this);
        switchFriends.setText("Блокировать вкладку «Друзья»");
        switchFriends.setTextColor(Color.WHITE);
        switchFriends.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        switchFriends.setChecked(Prefs.isBlockFriendsTab(this));
        switchFriends.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Prefs.setBlockFriendsTab(MainActivity.this, isChecked);
            }
        });
        settingsCard.addView(switchFriends);
        root.addView(settingsCard, cardParams());

        // Action buttons
        Button btnAccessibility = makeButton("Открыть настройки спецвозможностей", Color.parseColor("#2563EB"));
        btnAccessibility.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });
        root.addView(btnAccessibility, buttonParams());

        Button btnTikTok = makeButton("Открыть TikTok", Color.parseColor("#272C36"));
        btnTikTok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openTikTok();
            }
        });
        root.addView(btnTikTok, buttonParams());

        TextView footer = new TextView(this);
        footer.setText("Приложение работает полностью локально без доступа в интернет. Вы можете в любой момент отключить службу в настройках Android или удалить приложение обычным способом.");
        footer.setTextColor(Color.parseColor("#737A86"));
        footer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        footer.setGravity(Gravity.START);
        LinearLayout.LayoutParams footLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        footLp.topMargin = dp(20);
        root.addView(footer, footLp);

        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshServiceStatus();
    }

    private void refreshServiceStatus() {
        boolean active = isAccessibilityServiceEnabled();
        if (active) {
            statusBadge.setText("● Защита активна");
            statusBadge.setTextColor(Color.parseColor("#22C55E"));
            statusHint.setText("Служба спецвозможностей включена. При открытии ленты TikTok экран сразу перекроется и переключится во «Входящие».");
        } else {
            statusBadge.setText("● Служба не включена");
            statusBadge.setTextColor(Color.parseColor("#EF4444"));
            statusHint.setText("Нажмите кнопку ниже -> «Скачанные приложения» (или «Установленные сервисы») -> выберите «TikTok Focus» и включите.");
        }
    }

    private boolean isAccessibilityServiceEnabled() {
        int enabled = 0;
        try {
            enabled = Settings.Secure.getInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED);
        } catch (Settings.SettingNotFoundException ignored) {
        }
        if (enabled != 1) {
            return false;
        }
        String services = Settings.Secure.getString(
                getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (TextUtils.isEmpty(services)) {
            return false;
        }
        String expectedShort = getPackageName() + "/." + TikTokFocusService.class.getSimpleName();
        String expectedFull = new ComponentName(this, TikTokFocusService.class).flattenToString();
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(services);
        while (splitter.hasNext()) {
            String s = splitter.next();
            if (s.equalsIgnoreCase(expectedShort) || s.equalsIgnoreCase(expectedFull)) {
                return true;
            }
        }
        return false;
    }

    private void openTikTok() {
        String[] pkgs = new String[]{
                "com.zhiliaoapp.musically",
                "com.ss.android.ugc.trill",
                "com.zhiliaoapp.musically.go"
        };
        for (String pkg : pkgs) {
            Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
            if (intent != null) {
                startActivity(intent);
                return;
            }
        }
        Toast.makeText(this, "TikTok не найден на устройстве", Toast.LENGTH_SHORT).show();
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        card.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1A1D24"));
        bg.setCornerRadius(dp(14));
        card.setBackground(bg);
        return card;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = dp(14);
        return lp;
    }

    private Button makeButton(String text, int color) {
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
        btn.setPadding(dp(16), dp(14), dp(16), dp(14));
        return btn;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = dp(8);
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
