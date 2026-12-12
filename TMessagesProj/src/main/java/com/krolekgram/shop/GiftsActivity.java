package com.krolekgram.shop;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

/** Экран «Мои подарки»: визуальные подарки-кролики, которые у тебя есть. */
public class GiftsActivity extends BaseFragment {

    private int dp(int v) {
        return AndroidUtilities.dp(v);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("Мои подарки");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        try {
            org.telegram.tgnet.TLRPC.User u = org.telegram.messenger.UserConfig.getInstance(currentAccount).getCurrentUser();
            GiftCatalog.grantCreatorOnce(u != null ? u.username : null);
        } catch (Throwable ignored) {
        }

        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int dimColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = root;

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), ActionBar.getCurrentActionBarHeight() + dp(8), dp(12), dp(28));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView total = new TextView(context);
        total.setText("Визуальные подарки: " + GiftCatalog.total());
        total.setTextSize(15);
        total.setTypeface(Typeface.DEFAULT_BOLD);
        total.setTextColor(textColor);
        total.setPadding(dp(6), 0, 0, dp(8));
        content.addView(total);

        LinearLayout row = null;
        int index = 0;
        for (GiftCatalog.Gift g : GiftCatalog.ALL) {
            int n = GiftCatalog.count(g.id);
            if (n <= 0) {
                continue;
            }
            if (index % 3 == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                content.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            row.addView(makeCard(context, g, n, textColor, dimColor), lp);
            index++;
        }
        if (row != null && index % 3 != 0) {
            for (int i = index % 3; i < 3; i++) {
                View filler = new View(context);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                row.addView(filler, lp);
            }
        }
        if (index == 0) {
            TextView empty = new TextView(context);
            empty.setText("Пока пусто. Подарки можно купить в магазине, вкладка «Подарки».");
            empty.setTextSize(15);
            empty.setTextColor(dimColor);
            empty.setPadding(dp(6), dp(16), dp(6), 0);
            content.addView(empty);
        }
        return fragmentView;
    }

    private View makeCard(Context context, GiftCatalog.Gift g, int count, int textColor, int dimColor) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(10));
        card.setBackground(rounded(Theme.getColor(Theme.key_windowBackgroundWhite), 16));

        FrameLayout top = new FrameLayout(context);
        TextView rarity = new TextView(context);
        rarity.setText(g.rarity);
        rarity.setTextSize(10);
        rarity.setTypeface(Typeface.DEFAULT_BOLD);
        rarity.setTextColor(g.rarityColor);
        rarity.setPadding(dp(6), dp(2), dp(6), dp(2));
        rarity.setBackground(rounded((g.rarityColor & 0x00FFFFFF) | 0x33000000, 8));
        top.addView(rarity, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        TextView cnt = new TextView(context);
        cnt.setText("×" + count);
        cnt.setTextSize(11);
        cnt.setTypeface(Typeface.DEFAULT_BOLD);
        cnt.setTextColor(dimColor);
        top.addView(cnt, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        card.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(20)));

        ImageView iv = new ImageView(context);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageResource(g.res);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(92));
        ilp.topMargin = dp(4);
        card.addView(iv, ilp);

        TextView name = new TextView(context);
        name.setText(g.name);
        name.setTextSize(12);
        name.setTextColor(textColor);
        name.setGravity(Gravity.CENTER);
        name.setMinLines(2);
        name.setMaxLines(2);
        name.setPadding(0, dp(4), 0, 0);
        card.addView(name);
        return card;
    }
}
