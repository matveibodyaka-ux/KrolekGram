package com.krolekgram.streak;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.HashSet;
import java.util.Set;

/** Экран подробностей серии: число дней, персонаж и украшения. */
public class StreakActivity extends BaseFragment {

    private static final String PREFS = "krolek_shop";
    private static final String DECOR_KEY = "sel_Стили огонька";
    private static final int ORANGE = 0xFFFF8F00;
    private static final int[] TIERS = {10, 30, 100, 200};

    private static final String[][] DECOR = {
            {"flame_hat", "Огонёк в шапке"},
            {"flame_glasses", "Огонёк в очках"},
            {"flame_crown", "Огонёк с короной"},
    };

    private final int days;
    private LinearLayout content;
    private FlameMascotView mascot;

    public StreakActivity(int days) {
        this.days = days;
    }

    private SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private int dp(int v) {
        return AndroidUtilities.dp(v);
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("Серия");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        fragmentView = root;

        ScrollView scroll = new ScrollView(context);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), ActionBar.getCurrentActionBarHeight() + dp(8), dp(16), dp(24));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        build(context);
        return fragmentView;
    }

    private void build(Context context) {
        content.removeAllViews();
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);

        TextView number = new TextView(context);
        number.setText(String.valueOf(days));
        number.setTextSize(56);
        number.setTypeface(Typeface.DEFAULT_BOLD);
        number.setTextColor(StreakFlameSpan.colorsFor(days)[1]);
        number.setGravity(Gravity.CENTER);
        content.addView(number);

        TextView label = new TextView(context);
        label.setText("дней серии");
        label.setTextSize(16);
        label.setTextColor(textColor);
        label.setGravity(Gravity.CENTER);
        content.addView(label);

        mascot = new FlameMascotView(context, days);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(220), dp(280));
        mlp.gravity = Gravity.CENTER_HORIZONTAL;
        mlp.topMargin = dp(8);
        content.addView(mascot, mlp);

        TextView next = new TextView(context);
        next.setTextSize(15);
        next.setTextColor(ORANGE);
        next.setGravity(Gravity.CENTER);
        next.setPadding(0, dp(4), 0, dp(12));
        int target = -1;
        for (int t : TIERS) {
            if (days < t) {
                target = t;
                break;
            }
        }
        next.setText(target < 0 ? "Максимальный уровень огонька" : "До следующего цвета: " + (target - days) + " дн.");
        content.addView(next);

        TextView header = new TextView(context);
        header.setText("Украшения");
        header.setTextSize(18);
        header.setTextColor(textColor);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setPadding(0, dp(8), 0, dp(6));
        content.addView(header);

        String selected = prefs().getString(DECOR_KEY, "");
        Set<String> owned = new HashSet<>(prefs().getStringSet("owned", new HashSet<String>()));

        content.addView(row(context, "Без украшений", "", true, "".equals(selected), textColor));
        for (String[] d : DECOR) {
            content.addView(row(context, d[1], d[0], owned.contains(d[0]), d[0].equals(selected), textColor));
        }
    }

    private View row(final Context context, String name, final String id, boolean owned, boolean selected, int textColor) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        bg.setCornerRadius(dp(14));
        row.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        TextView title = new TextView(context);
        title.setText(name);
        title.setTextSize(16);
        title.setTextColor(textColor);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView button = new TextView(context);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable bb = new GradientDrawable();
        bb.setCornerRadius(dp(18));
        bb.setColor(selected ? 0xFF616161 : ORANGE);
        button.setBackground(bb);
        button.setText(selected ? "Надето" : (owned ? "Надеть" : "В магазин"));
        final boolean canWear = owned;
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (canWear) {
                    prefs().edit().putString(DECOR_KEY, id).apply();
                    build(context);
                } else {
                    presentFragment(new com.krolekgram.shop.ShopActivity());
                }
            }
        });
        row.addView(button);
        return row;
    }
}
