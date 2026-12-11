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

/** Экран «Мои подарки»: кролики, которые у тебя есть, с редкостью и количеством. */
public class GiftsActivity extends BaseFragment {

    private int dp(int v) {
        return AndroidUtilities.dp(v);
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

        FrameLayout root = new FrameLayout(context);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF08080C, 0xFF140B04}));
        fragmentView = root;

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), ActionBar.getCurrentActionBarHeight() + dp(8), dp(14), dp(28));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView total = new TextView(context);
        total.setText("Всего подарков: " + GiftCatalog.total());
        total.setTextSize(16);
        total.setTypeface(Typeface.DEFAULT_BOLD);
        total.setTextColor(0xFFFFFFFF);
        total.setPadding(dp(4), 0, 0, dp(10));
        content.addView(total);

        LinearLayout row = null;
        int index = 0;
        for (GiftCatalog.Gift g : GiftCatalog.ALL) {
            int n = GiftCatalog.count(g.id);
            if (n <= 0) {
                continue;
            }
            if (index % 2 == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                content.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            row.addView(makeCard(context, g, n), lp);
            index++;
        }
        if (index % 2 == 1 && row != null) {
            View filler = new View(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            row.addView(filler, lp);
        }
        if (index == 0) {
            TextView empty = new TextView(context);
            empty.setText("Пока пусто. Подарки можно купить в магазине, вкладка «Подарки».");
            empty.setTextSize(15);
            empty.setTextColor(0xFFB0B0B8);
            empty.setPadding(dp(4), dp(20), dp(4), 0);
            content.addView(empty);
        }
        return fragmentView;
    }

    private View makeCard(Context context, GiftCatalog.Gift g, int count) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(10), dp(10), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF17171D);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(2), g.rarityColor);
        card.setBackground(bg);

        FrameLayout preview = new FrameLayout(context);
        GradientDrawable pbg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{(g.rarityColor & 0x00FFFFFF) | 0x44000000, 0xFF14141A});
        pbg.setCornerRadius(dp(14));
        preview.setBackground(pbg);
        ImageView iv = new ImageView(context);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(dp(6), dp(6), dp(6), dp(6));
        int res = GiftCatalog.drawableOf(g);
        if (res != 0) {
            iv.setImageResource(res);
        }
        preview.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView badge = new TextView(context);
        badge.setText(g.rarity);
        badge.setTextSize(10);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(0xFFFFFFFF);
        badge.setPadding(dp(8), dp(3), dp(8), dp(3));
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(g.rarityColor);
        bb.setCornerRadius(dp(10));
        badge.setBackground(bb);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT);
        blp.setMargins(dp(6), dp(6), 0, 0);
        preview.addView(badge, blp);

        TextView cnt = new TextView(context);
        cnt.setText("×" + count);
        cnt.setTextSize(13);
        cnt.setTypeface(Typeface.DEFAULT_BOLD);
        cnt.setTextColor(0xFFFFFFFF);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.RIGHT);
        clp.setMargins(0, 0, dp(8), dp(6));
        preview.addView(cnt, clp);

        card.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)));

        TextView name = new TextView(context);
        name.setText(g.name);
        name.setTextSize(14);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(0xFFFFFFFF);
        name.setPadding(dp(2), dp(10), dp(2), 0);
        card.addView(name);
        return card;
    }
}
