package com.krolekgram.shop;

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
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.HashSet;
import java.util.Set;

/**
 * Магазин кастомизаций KrolekGram (бета). Монеты и покупки хранятся только на телефоне.
 * Реальная оплата (DonationAlerts) и серверная проверка промокодов будут позже.
 */
public class ShopActivity extends BaseFragment {

    private static final String PREFS = "krolek_shop";
    private static final int START_COINS = 1000;
    private static final int ORANGE = 0xFFFF8F00;

    // id, название, категория, цена в монетах
    private static final String[][] ITEMS = {
            {"frame_fire", "Огненная рамка", "Рамки", "300"},
            {"frame_gold", "Золотая рамка", "Рамки", "400"},
            {"frame_neon", "Неоновая рамка", "Рамки", "500"},
            {"frame_rainbow", "Радужная рамка", "Рамки", "600"},
            {"frame_ice", "Ледяная рамка", "Рамки", "400"},
            {"frame_pink", "Розовая рамка", "Рамки", "400"},
            {"color_orange", "Оранжевый профиль", "Цвет профиля", "200"},
            {"color_violet", "Фиолетовый профиль", "Цвет профиля", "200"},
            {"color_green", "Зелёный профиль", "Цвет профиля", "200"},
            {"color_blue", "Синий профиль", "Цвет профиля", "200"},
            {"color_red", "Красный профиль", "Цвет профиля", "200"},
            {"color_pink", "Розовый профиль", "Цвет профиля", "200"},
            {"banner_flames", "Баннер: пламя", "Баннеры", "350"},
            {"banner_night", "Баннер: ночное небо", "Баннеры", "350"},
            {"banner_sunset", "Баннер: закат", "Баннеры", "350"},
            {"banner_ocean", "Баннер: океан", "Баннеры", "350"},
            {"banner_aurora", "Баннер: северное сияние", "Баннеры", "400"},
    };

    private LinearLayout content;
    private TextView coinsView;

    private SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private int coins() {
        SharedPreferences p = prefs();
        if (!p.contains("coins")) {
            p.edit().putInt("coins", START_COINS).apply();
        }
        return p.getInt("coins", START_COINS);
    }

    private Set<String> owned() {
        return new HashSet<>(prefs().getStringSet("owned", new HashSet<String>()));
    }

    private int dp(int v) {
        return AndroidUtilities.dp(v);
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("Магазин");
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

        rebuild(context);
        return fragmentView;
    }

    private void rebuild(Context context) {
        content.removeAllViews();
        { android.widget.ImageView krImg = new android.widget.ImageView(context); krImg.setImageResource(R.drawable.krolek_shop); LinearLayout.LayoutParams krLp = new LinearLayout.LayoutParams(dp(150), dp(150)); krLp.gravity = Gravity.CENTER_HORIZONTAL; krImg.setLayoutParams(krLp); content.addView(krImg); android.animation.ObjectAnimator krAnim = android.animation.ObjectAnimator.ofPropertyValuesHolder(krImg, android.animation.PropertyValuesHolder.ofFloat("rotation", -4f, 4f), android.animation.PropertyValuesHolder.ofFloat("scaleX", 1f, 1.07f), android.animation.PropertyValuesHolder.ofFloat("scaleY", 1f, 1.07f)); krAnim.setDuration(1300); krAnim.setRepeatMode(android.animation.ValueAnimator.REVERSE); krAnim.setRepeatCount(android.animation.ValueAnimator.INFINITE); krAnim.start(); }
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);

        coinsView = new TextView(context);
        coinsView.setText("Монеты: " + coins() + "  (бета, без реальных денег)");
        coinsView.setTextSize(15);
        coinsView.setTextColor(ORANGE);
        coinsView.setTypeface(Typeface.DEFAULT_BOLD);
        coinsView.setPadding(0, dp(4), 0, dp(12));
        content.addView(coinsView);

        String lastCategory = null;
        Set<String> owned = owned();
        for (final String[] item : ITEMS) {
            if (!item[2].equals(lastCategory)) {
                lastCategory = item[2];
                TextView header = new TextView(context);
                header.setText(lastCategory);
                header.setTextSize(18);
                header.setTextColor(textColor);
                header.setTypeface(Typeface.DEFAULT_BOLD);
                header.setPadding(0, dp(16), 0, dp(6));
                content.addView(header);
            }
            content.addView(makeRow(context, item, owned, textColor));
        }
    }

    private View makeRow(final Context context, final String[] item, Set<String> owned, int textColor) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
        bg.setCornerRadius(dp(14));
        row.setBackground(bg);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(8);
        row.setLayoutParams(rowLp);

        TextView name = new TextView(context);
        name.setText(item[1]);
        name.setTextSize(16);
        name.setTextColor(textColor);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final String id = item[0];
        final String category = item[2];
        final int price = Integer.parseInt(item[3]);
        boolean isOwned = price == 0 || owned.contains(id);
        boolean isSelected = id.equals(prefs().getString("sel_" + category, null));

        TextView button = new TextView(context);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable bb = new GradientDrawable();
        bb.setCornerRadius(dp(18));
        bb.setColor(isSelected ? 0xFF616161 : ORANGE);
        button.setBackground(bb);
        button.setText(isSelected ? "Снять" : (isOwned ? "Применить" : "Купить " + price));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onButton(context, id, category, price);
            }
        });
        row.addView(button);
        return row;
    }

    private void onButton(Context context, String id, String category, int price) {
        SharedPreferences p = prefs();
        Set<String> owned = owned();
        boolean isOwned = price == 0 || owned.contains(id);
        if (!isOwned) {
            int c = coins();
            if (c < price) {
                Toast.makeText(context, "Не хватает монет", Toast.LENGTH_SHORT).show();
                return;
            }
            owned.add(id);
            p.edit().putInt("coins", c - price).putStringSet("owned", owned).apply();
        }
        if (id.equals(p.getString("sel_" + category, null))) { p.edit().remove("sel_" + category).apply(); } else { if (id.equals(p.getString("sel_" + category, null))) { p.edit().remove("sel_" + category).apply(); } else { p.edit().putString("sel_" + category, id).apply(); } }
        rebuild(context);
    }

    /** Выбранный товар в категории (или null) — для использования в других частях приложения. */
    public static String getSelected(String category) {
        return ApplicationLoader.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("sel_" + category, null);
    }
}
