package com.krolekgram.shop;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.HashSet;
import java.util.Set;

/**
 * Магазин кастомизаций KrolekGram (бета). Монеты и покупки хранятся только на телефоне.
 * Реальная оплата (DonationAlerts) и серверная проверка промокодов будут позже.
 */
public class ShopActivity extends BaseFragment {

    private static final String PREFS = "krolek_shop";
    private static final int START_COINS = 100;
    private static final int MAX_COINS = 100;
    private static final int DAILY_BONUS = 20;
    private static final String PROMO_CODE = "UZiALer-34";
    private static final int ORANGE = 0xFFFF8F00;
    private static final int ORANGE_DARK = 0xFFE65100;
    private static final int CARD = 0xFF17171D;
    private static final int TEXT_DIM = 0xFFB0B0B8;

    private static final String[] CATEGORIES = {"Рамки", "Цвет профиля", "Баннеры", "Подарки"};

    // id, название, категория, цена в монетах
    private static final String[][] ITEMS = {
            {"frame_fire", "Огненная рамка", "Рамки", "30"},
            {"frame_gold", "Золотая рамка", "Рамки", "40"},
            {"frame_neon", "Неоновая рамка", "Рамки", "50"},
            {"frame_rainbow", "Радужная рамка", "Рамки", "60"},
            {"frame_ice", "Ледяная рамка", "Рамки", "40"},
            {"frame_pink", "Розовая рамка", "Рамки", "40"},
            {"color_orange", "Оранжевый профиль", "Цвет профиля", "15"},
            {"color_violet", "Фиолетовый профиль", "Цвет профиля", "15"},
            {"color_green", "Зелёный профиль", "Цвет профиля", "15"},
            {"color_blue", "Синий профиль", "Цвет профиля", "15"},
            {"color_red", "Красный профиль", "Цвет профиля", "15"},
            {"color_pink", "Розовый профиль", "Цвет профиля", "15"},
            {"banner_flames", "Баннер: пламя", "Баннеры", "35"},
            {"banner_night", "Баннер: ночное небо", "Баннеры", "35"},
            {"banner_sunset", "Баннер: закат", "Баннеры", "35"},
            {"banner_ocean", "Баннер: океан", "Баннеры", "35"},
            {"banner_aurora", "Баннер: северное сияние", "Баннеры", "40"},
    };

    private LinearLayout chipsRow;
    private LinearLayout grid;
    private TextView balanceView;
    private String category = CATEGORIES[0];
    private ValueAnimator coinAnimator;
    private ObjectAnimator headerAnimator;

    // ---------- данные ----------

    private SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private int coins() {
        SharedPreferences p = prefs();
        if (!p.getBoolean("coins_v3", false)) {
            p.edit().putInt("coins", START_COINS).putBoolean("coins_v3", true).apply();
        }
        long today = System.currentTimeMillis() / 86400000L;
        int c = Math.min(MAX_COINS, p.getInt("coins", START_COINS));
        if (p.getLong("bonus_day", -1) != today) {
            c += Math.min(DAILY_BONUS, MAX_COINS - c);
            p.edit().putLong("bonus_day", today).apply();
        }
        p.edit().putInt("coins", c).apply();
        return c;
    }

    private Set<String> owned() {
        return new HashSet<>(prefs().getStringSet("owned", new HashSet<String>()));
    }

    private boolean promoActive() {
        return prefs().getBoolean("promo", false);
    }

    private int priceOf(int base) {
        if (base > 0 && promoActive()) {
            return Math.round(base * 0.7f);
        }
        return base;
    }

    private int dp(int v) {
        return AndroidUtilities.dp(v);
    }

    /** Выбранный товар в категории (или null) — для других частей приложения. */
    public static String getSelected(String category) {
        return ApplicationLoader.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("sel_" + category, null);
    }

    // ---------- экран ----------

    @Override
    public View createView(final Context context) {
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
        GradientDrawable rootBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF08080C, 0xFF140B04});
        root.setBackground(rootBg);
        fragmentView = root;
        try {
            org.telegram.tgnet.TLRPC.User krUser = org.telegram.messenger.UserConfig.getInstance(currentAccount).getCurrentUser();
            GiftCatalog.grantCreatorOnce(krUser != null ? krUser.username : null);
        } catch (Throwable ignored) {
        }

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), ActionBar.getCurrentActionBarHeight() + dp(4), dp(14), dp(28));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // витрина
        ImageView header = new ImageView(context);
        header.setImageResource(R.drawable.krolek_shop);
        header.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(170), dp(170));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        content.addView(header, hlp);
        headerAnimator = ObjectAnimator.ofPropertyValuesHolder(header,
                PropertyValuesHolder.ofFloat("rotation", -3.5f, 3.5f),
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.06f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 1.06f));
        headerAnimator.setDuration(1400);
        headerAnimator.setRepeatMode(ValueAnimator.REVERSE);
        headerAnimator.setRepeatCount(ValueAnimator.INFINITE);
        headerAnimator.start();

        // баланс
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(18), dp(10), dp(22), dp(10));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(0xFF1E1A14);
        pillBg.setCornerRadius(dp(30));
        pillBg.setStroke(dp(1), 0x88FF8F00);
        pill.setBackground(pillBg);
        pill.addView(new CoinView(context), new LinearLayout.LayoutParams(dp(30), dp(30)));
        balanceView = new TextView(context);
        balanceView.setText(String.valueOf(coins()));
        balanceView.setTextSize(24);
        balanceView.setTypeface(Typeface.DEFAULT_BOLD);
        balanceView.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = dp(10);
        pill.addView(balanceView, blp);
        TextView coinsLabel = new TextView(context);
        coinsLabel.setText("монет");
        coinsLabel.setTextSize(14);
        coinsLabel.setTextColor(TEXT_DIM);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.leftMargin = dp(8);
        pill.addView(coinsLabel, llp);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        plp.topMargin = dp(4);
        content.addView(pill, plp);

        TextView beta = new TextView(context);
        beta.setText("Бета-версия: монеты ненастоящие");
        beta.setTextSize(12);
        beta.setTextColor(0xFF7C7C86);
        beta.setGravity(Gravity.CENTER);
        beta.setPadding(0, dp(6), 0, dp(10));
        content.addView(beta);

        TextView myGifts = new TextView(context);
        myGifts.setText("Мои подарки: " + GiftCatalog.total() + "  ›");
        myGifts.setTextSize(14);
        myGifts.setTypeface(Typeface.DEFAULT_BOLD);
        myGifts.setTextColor(0xFFFFFFFF);
        myGifts.setGravity(Gravity.CENTER);
        myGifts.setPadding(dp(18), dp(9), dp(18), dp(9));
        GradientDrawable mgBg = new GradientDrawable();
        mgBg.setColor(0xFF1E1E26);
        mgBg.setCornerRadius(dp(22));
        myGifts.setBackground(mgBg);
        myGifts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShopSounds.play(ShopSounds.TAP);
                presentFragment(new GiftsActivity());
            }
        });
        LinearLayout.LayoutParams mglp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mglp.gravity = Gravity.CENTER_HORIZONTAL;
        mglp.bottomMargin = dp(10);
        content.addView(myGifts, mglp);

        // категории
        HorizontalScrollView chipsScroll = new HorizontalScrollView(context);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        chipsRow = new LinearLayout(context);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setPadding(0, dp(4), 0, dp(10));
        chipsScroll.addView(chipsRow);
        content.addView(chipsScroll);

        // сетка товаров
        grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        content.addView(grid);

        // промокод
        content.addView(makePromoRow(context));

        rebuildChips(context);
        buildGrid(context);
        return fragmentView;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (headerAnimator != null) {
            headerAnimator.cancel();
        }
        if (coinAnimator != null) {
            coinAnimator.cancel();
        }
    }

    // ---------- категории ----------

    private void rebuildChips(final Context context) {
        chipsRow.removeAllViews();
        for (final String name : CATEGORIES) {
            boolean selected = name.equals(category);
            TextView chip = new TextView(context);
            chip.setText(name);
            chip.setTextSize(14);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setTextColor(selected ? 0xFFFFFFFF : TEXT_DIM);
            chip.setPadding(dp(18), dp(9), dp(18), dp(9));
            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    selected ? new int[]{ORANGE, ORANGE_DARK} : new int[]{0xFF1E1E26, 0xFF1E1E26});
            bg.setCornerRadius(dp(22));
            chip.setBackground(bg);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!name.equals(category)) {
                        category = name;
                        ShopSounds.play(ShopSounds.TAP);
                        rebuildChips(context);
                        buildGrid(context);
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            chipsRow.addView(chip, lp);
        }
    }

    // ---------- сетка ----------

    private void buildGrid(Context context) {
        grid.removeAllViews();
        if ("Подарки".equals(category)) {
            buildGiftGrid(context);
            return;
        }
        Set<String> owned = owned();
        LinearLayout row = null;
        int index = 0;
        for (String[] item : ITEMS) {
            if (!item[2].equals(category)) {
                continue;
            }
            if (index % 2 == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            View card = makeCard(context, item, owned);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            row.addView(card, lp);
            card.setAlpha(0f);
            card.setTranslationY(dp(16));
            card.animate().alpha(1f).translationY(0f).setStartDelay(35L * index).setDuration(280).start();
            index++;
        }
        if (index % 2 == 1 && row != null) {
            View filler = new View(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            row.addView(filler, lp);
        }
    }

    private View makeCard(final Context context, final String[] item, Set<String> owned) {
        final String id = item[0];
        final String itemCategory = item[2];
        final int base = Integer.parseInt(item[3]);
        final int price = priceOf(base);
        final boolean isOwned = base == 0 || owned.contains(id);
        final boolean isSelected = id.equals(prefs().getString("sel_" + itemCategory, null));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(10), dp(10), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(20));
        bg.setStroke(isSelected ? dp(2) : dp(1), isSelected ? ORANGE : 0x22FFFFFF);
        card.setBackground(bg);

        card.addView(makePreview(context, id, itemCategory), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(116)));

        TextView name = new TextView(context);
        name.setText(item[1]);
        name.setTextSize(14);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(0xFFFFFFFF);
        name.setMaxLines(2);
        name.setMinLines(2);
        name.setPadding(dp(2), dp(10), dp(2), dp(6));
        card.addView(name);

        LinearLayout priceRow = new LinearLayout(context);
        priceRow.setOrientation(LinearLayout.HORIZONTAL);
        priceRow.setGravity(Gravity.CENTER_VERTICAL);
        priceRow.setPadding(dp(2), 0, dp(2), dp(8));
        if (isOwned) {
            TextView have = new TextView(context);
            have.setText("Куплено");
            have.setTextSize(13);
            have.setTextColor(0xFF66BB6A);
            have.setTypeface(Typeface.DEFAULT_BOLD);
            priceRow.addView(have);
        } else {
            priceRow.addView(new CoinView(context), new LinearLayout.LayoutParams(dp(16), dp(16)));
            TextView pv = new TextView(context);
            pv.setText(String.valueOf(price));
            pv.setTextSize(14);
            pv.setTypeface(Typeface.DEFAULT_BOLD);
            pv.setTextColor(0xFFFFD54F);
            LinearLayout.LayoutParams pvlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pvlp.leftMargin = dp(6);
            priceRow.addView(pv, pvlp);
            if (promoActive() && base > 0) {
                TextView off = new TextView(context);
                off.setText("−30%");
                off.setTextSize(11);
                off.setTextColor(ORANGE);
                off.setTypeface(Typeface.DEFAULT_BOLD);
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                olp.leftMargin = dp(6);
                priceRow.addView(off, olp);
            }
        }
        card.addView(priceRow);

        TextView button = new TextView(context);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(8), dp(10), dp(8), dp(10));
        GradientDrawable bb = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                isSelected ? new int[]{0xFF3A3A44, 0xFF3A3A44} : new int[]{ORANGE, ORANGE_DARK});
        bb.setCornerRadius(dp(22));
        button.setBackground(bb);
        button.setTextColor(0xFFFFFFFF);
        button.setText(isSelected ? "Снять" : (isOwned ? "Надеть" : "Купить"));
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onButton(context, id, itemCategory, base);
            }
        });
        card.addView(button, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private View makePreview(Context context, String id, String itemCategory) {
        FrameLayout f = new FrameLayout(context);
        if ("Рамки".equals(itemCategory)) {
            GradientDrawable pbg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF22222C, 0xFF14141A});
            pbg.setCornerRadius(dp(14));
            f.setBackground(pbg);

            TextView avatar = new TextView(context);
            avatar.setText("К");
            avatar.setTextSize(26);
            avatar.setTypeface(Typeface.DEFAULT_BOLD);
            avatar.setTextColor(0xFFFFFFFF);
            avatar.setGravity(Gravity.CENTER);
            GradientDrawable abg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF6A6A82, 0xFF34344A});
            abg.setShape(GradientDrawable.OVAL);
            avatar.setBackground(abg);
            f.addView(avatar, new FrameLayout.LayoutParams(dp(62), dp(62), Gravity.CENTER));
            f.addView(new AvatarFrameView(context, id), new FrameLayout.LayoutParams(dp(74), dp(74), Gravity.CENTER));
        } else {
            ImageView iv = new ImageView(context);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Bitmap bmp = BannerHelper.preview(id, 512);
            if (bmp != null) {
                iv.setImageBitmap(bmp);
            }
            final int radius = dp(14);
            iv.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                }
            });
            iv.setClipToOutline(true);
            f.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return f;
    }

    // ---------- подарки ----------

    private void buildGiftGrid(Context context) {
        LinearLayout row = null;
        int index = 0;
        for (GiftCatalog.Gift g : GiftCatalog.ALL) {
            if (index % 2 == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            View card = makeGiftCard(context, g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            row.addView(card, lp);
            card.setAlpha(0f);
            card.setTranslationY(dp(16));
            card.animate().alpha(1f).translationY(0f).setStartDelay(35L * index).setDuration(280).start();
            index++;
        }
        if (index % 2 == 1 && row != null) {
            View filler = new View(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            row.addView(filler, lp);
        }
    }

    private View makeGiftCard(final Context context, final GiftCatalog.Gift g) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(10), dp(10), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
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

        int have = GiftCatalog.count(g.id);
        if (have > 0) {
            TextView cnt = new TextView(context);
            cnt.setText("×" + have);
            cnt.setTextSize(13);
            cnt.setTypeface(Typeface.DEFAULT_BOLD);
            cnt.setTextColor(0xFFFFFFFF);
            FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.RIGHT);
            clp.setMargins(0, 0, dp(8), dp(6));
            preview.addView(cnt, clp);
        }
        card.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)));

        TextView name = new TextView(context);
        name.setText(g.name);
        name.setTextSize(14);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(0xFFFFFFFF);
        name.setMaxLines(2);
        name.setMinLines(2);
        name.setPadding(dp(2), dp(10), dp(2), dp(6));
        card.addView(name);

        LinearLayout priceRow = new LinearLayout(context);
        priceRow.setOrientation(LinearLayout.HORIZONTAL);
        priceRow.setGravity(Gravity.CENTER_VERTICAL);
        priceRow.setPadding(dp(2), 0, dp(2), dp(8));
        final boolean coinsOk = g.buyableWithCoins();
        if (coinsOk) {
            priceRow.addView(new CoinView(context), new LinearLayout.LayoutParams(dp(16), dp(16)));
            TextView pv = new TextView(context);
            pv.setText(g.coinPrice + " или " + g.rubPrice + " ₽");
            pv.setTextSize(13);
            pv.setTypeface(Typeface.DEFAULT_BOLD);
            pv.setTextColor(0xFFFFD54F);
            LinearLayout.LayoutParams pvlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pvlp.leftMargin = dp(6);
            priceRow.addView(pv, pvlp);
        } else {
            TextView pv = new TextView(context);
            pv.setText("от " + g.rubPrice + " ₽");
            pv.setTextSize(13);
            pv.setTypeface(Typeface.DEFAULT_BOLD);
            pv.setTextColor(0xFFFFD54F);
            priceRow.addView(pv);
        }
        card.addView(priceRow);

        TextView button = new TextView(context);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(8), dp(10), dp(8), dp(10));
        button.setTextColor(0xFFFFFFFF);
        GradientDrawable btnBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                coinsOk ? new int[]{ORANGE, ORANGE_DARK} : new int[]{0xFF3A3A44, 0xFF3A3A44});
        btnBg.setCornerRadius(dp(22));
        button.setBackground(btnBg);
        button.setText(coinsOk ? "Купить за монеты" : "Скоро за ₽");
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                buyGift(context, g);
            }
        });
        card.addView(button, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private void buyGift(Context context, GiftCatalog.Gift g) {
        if (!g.buyableWithCoins()) {
            ShopSounds.play(ShopSounds.ERROR);
            Toast.makeText(context, "Этот подарок будет за рубли, оплату подключим позже", Toast.LENGTH_SHORT).show();
            return;
        }
        int price = priceOf(g.coinPrice);
        int c = coins();
        if (c < price) {
            ShopSounds.play(ShopSounds.ERROR);
            Toast.makeText(context, "Не хватает монет", Toast.LENGTH_SHORT).show();
            return;
        }
        prefs().edit().putInt("coins", c - price).apply();
        GiftCatalog.add(g.id, 1);
        animateCoins(c, c - price);
        ShopSounds.play(ShopSounds.BUY);
        buildGrid(context);
    }

    // ---------- покупка и выбор ----------

    private void onButton(Context context, String id, String itemCategory, int base) {
        SharedPreferences p = prefs();
        Set<String> owned = owned();
        boolean isOwned = base == 0 || owned.contains(id);

        if (!isOwned) {
            int price = priceOf(base);
            int c = coins();
            if (c < price) {
                ShopSounds.play(ShopSounds.ERROR);
                Toast.makeText(context, "Не хватает монет", Toast.LENGTH_SHORT).show();
                return;
            }
            owned.add(id);
            p.edit().putInt("coins", c - price).putStringSet("owned", owned)
                    .putString("sel_" + itemCategory, id).apply();
            animateCoins(c, c - price);
            ShopSounds.play(ShopSounds.BUY);
        } else {
            if (id.equals(p.getString("sel_" + itemCategory, null))) {
                p.edit().remove("sel_" + itemCategory).apply();
            } else {
                p.edit().putString("sel_" + itemCategory, id).apply();
            }
            ShopSounds.play(ShopSounds.EQUIP);
        }
        buildGrid(context);
    }

    private void animateCoins(int from, int to) {
        if (coinAnimator != null) {
            coinAnimator.cancel();
        }
        coinAnimator = ValueAnimator.ofInt(from, to);
        coinAnimator.setDuration(650);
        coinAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                balanceView.setText(String.valueOf((int) animation.getAnimatedValue()));
            }
        });
        coinAnimator.start();
    }

    // ---------- промокод ----------

    private View makePromoRow(final Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(18), 0, 0);

        TextView title = new TextView(context);
        title.setText("Промокод");
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(dp(4), 0, 0, dp(8));
        box.addView(title);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        final EditText input = new EditText(context);
        input.setHint("Введите код");
        input.setHintTextColor(0xFF6C6C76);
        input.setTextColor(0xFFFFFFFF);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setColor(0xFF1E1E26);
        ibg.setCornerRadius(dp(22));
        input.setBackground(ibg);
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView apply = new TextView(context);
        apply.setText("Применить");
        apply.setTextSize(14);
        apply.setTypeface(Typeface.DEFAULT_BOLD);
        apply.setTextColor(0xFFFFFFFF);
        apply.setGravity(Gravity.CENTER);
        apply.setPadding(dp(16), dp(11), dp(16), dp(11));
        GradientDrawable abg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{ORANGE, ORANGE_DARK});
        abg.setCornerRadius(dp(22));
        apply.setBackground(abg);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.leftMargin = dp(8);
        row.addView(apply, alp);
        apply.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String code = input.getText().toString().trim();
                if (promoActive()) {
                    Toast.makeText(context, "Промокод уже применён", Toast.LENGTH_SHORT).show();
                } else if (PROMO_CODE.equals(code)) {
                    prefs().edit().putBoolean("promo", true).apply();
                    ShopSounds.play(ShopSounds.BUY);
                    Toast.makeText(context, "Скидка 30% применена", Toast.LENGTH_SHORT).show();
                    buildGrid(context);
                } else {
                    ShopSounds.play(ShopSounds.ERROR);
                    Toast.makeText(context, "Неверный промокод", Toast.LENGTH_SHORT).show();
                }
            }
        });
        box.addView(row);

        TextView note = new TextView(context);
        note.setText("В бета-версии проверка кода идёт на телефоне, позже она переедет на сервер.");
        note.setTextSize(11);
        note.setTextColor(0xFF6C6C76);
        note.setPadding(dp(4), dp(6), 0, 0);
        box.addView(note);
        return box;
    }

    // ---------- значок монеты ----------

    private static class CoinView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path star = new Path();

        CoinView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f;
            if (r <= 0) {
                return;
            }
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, cy - r, 0, cy + r, 0xFFFFE082, 0xFFFF8F00, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * 0.14f);
            p.setColor(0xFFE65100);
            canvas.drawCircle(cx, cy, r * 0.78f, p);

            star.reset();
            float outer = r * 0.48f;
            float inner = outer * 0.45f;
            for (int i = 0; i < 10; i++) {
                double angle = -Math.PI / 2 + i * Math.PI / 5;
                float rad = i % 2 == 0 ? outer : inner;
                float x = cx + (float) Math.cos(angle) * rad;
                float y = cy + (float) Math.sin(angle) * rad;
                if (i == 0) {
                    star.moveTo(x, y);
                } else {
                    star.lineTo(x, y);
                }
            }
            star.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFE65100);
            canvas.drawPath(star, p);
        }
    }
}
