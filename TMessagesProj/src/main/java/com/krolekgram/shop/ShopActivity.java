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
import org.telegram.ui.ActionBar.Theme;

import java.util.HashSet;
import java.util.Set;

/**
 * Магазин KrolekGram (бета): подарки-кролики, рамки, цвета профиля и баннеры.
 * Монеты и покупки хранятся только на телефоне. Оплата рублями и серверная проверка промокодов будут позже.
 */
public class ShopActivity extends BaseFragment {

    private static final String PREFS = "krolek_shop";
    private static final int START_COINS = 100;
    private static final int MAX_COINS = 100;
    private static final int DAILY_BONUS = 20;
    private static final String PROMO_CODE = "UZiALer-34";
    private static final int ORANGE = 0xFFFF8F00;
    private static final int ORANGE_SOFT = 0x26FF8F00;

    private static final String GIFTS = "Подарки";
    private static final String[] CATEGORIES = {GIFTS, "Рамки", "Цвет профиля", "Баннеры"};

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
    private TextView myGiftsCount;
    private String category = GIFTS;
    private ValueAnimator coinAnimator;
    private ObjectAnimator headerAnimator;

    // ---------- цвета темы ----------

    private int bgColor() {
        return Theme.getColor(Theme.key_windowBackgroundGray);
    }

    private int cardColor() {
        return Theme.getColor(Theme.key_windowBackgroundWhite);
    }

    private int textColor() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
    }

    private int dimColor() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
    }

    private int dp(int v) {
        return AndroidUtilities.dp(v);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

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
        root.setBackgroundColor(bgColor());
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
        content.setPadding(dp(12), ActionBar.getCurrentActionBarHeight() + dp(4), dp(12), dp(28));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // витрина
        ImageView header = new ImageView(context);
        header.setImageResource(R.drawable.krolek_shop);
        header.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(120), dp(120));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        content.addView(header, hlp);
        headerAnimator = ObjectAnimator.ofPropertyValuesHolder(header,
                PropertyValuesHolder.ofFloat("rotation", -3f, 3f),
                PropertyValuesHolder.ofFloat("scaleX", 1f, 1.05f),
                PropertyValuesHolder.ofFloat("scaleY", 1f, 1.05f));
        headerAnimator.setDuration(1400);
        headerAnimator.setRepeatMode(ValueAnimator.REVERSE);
        headerAnimator.setRepeatCount(ValueAnimator.INFINITE);
        headerAnimator.start();

        // баланс
        LinearLayout balance = new LinearLayout(context);
        balance.setOrientation(LinearLayout.HORIZONTAL);
        balance.setGravity(Gravity.CENTER);
        balance.addView(new CoinView(context), new LinearLayout.LayoutParams(dp(22), dp(22)));
        balanceView = new TextView(context);
        balanceView.setText(String.valueOf(coins()));
        balanceView.setTextSize(22);
        balanceView.setTypeface(Typeface.DEFAULT_BOLD);
        balanceView.setTextColor(textColor());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = dp(8);
        balance.addView(balanceView, blp);
        TextView coinsLabel = new TextView(context);
        coinsLabel.setText("монет");
        coinsLabel.setTextSize(15);
        coinsLabel.setTextColor(dimColor());
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.leftMargin = dp(6);
        balance.addView(coinsLabel, llp);
        content.addView(balance, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView caption = new TextView(context);
        caption.setText("Максимум 100 монет, +20 каждый день. Передавать монеты пока нельзя.");
        caption.setTextSize(12);
        caption.setTextColor(dimColor());
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(dp(8), dp(4), dp(8), dp(12));
        content.addView(caption);

        // мои подарки
        LinearLayout mine = new LinearLayout(context);
        mine.setOrientation(LinearLayout.HORIZONTAL);
        mine.setGravity(Gravity.CENTER_VERTICAL);
        mine.setPadding(dp(16), dp(14), dp(16), dp(14));
        mine.setBackground(rounded(cardColor(), 14));
        TextView mineTitle = new TextView(context);
        mineTitle.setText("Мои подарки");
        mineTitle.setTextSize(16);
        mineTitle.setTextColor(textColor());
        mine.addView(mineTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        myGiftsCount = new TextView(context);
        myGiftsCount.setText(GiftCatalog.total() + "  ›");
        myGiftsCount.setTextSize(16);
        myGiftsCount.setTextColor(dimColor());
        mine.addView(myGiftsCount);
        mine.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ShopSounds.play(ShopSounds.TAP);
                presentFragment(new GiftsActivity());
            }
        });
        LinearLayout.LayoutParams minelp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        minelp.bottomMargin = dp(12);
        content.addView(mine, minelp);

        // категории
        HorizontalScrollView chipsScroll = new HorizontalScrollView(context);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        chipsRow = new LinearLayout(context);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsScroll.addView(chipsRow);
        content.addView(chipsScroll);

        // сетка товаров
        grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(10), 0, 0);
        content.addView(grid);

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
            chip.setTextColor(selected ? ORANGE : dimColor());
            chip.setPadding(dp(16), dp(8), dp(16), dp(8));
            chip.setBackground(rounded(selected ? ORANGE_SOFT : cardColor(), 18));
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

    private LinearLayout newRow(Context context) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        grid.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void addCell(Context context, LinearLayout row, View card, int index) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        row.addView(card, lp);
        card.setAlpha(0f);
        card.setTranslationY(dp(12));
        card.animate().alpha(1f).translationY(0f).setStartDelay(30L * index).setDuration(240).start();
    }

    private void fillRow(Context context, LinearLayout row, int cols, int count) {
        for (int i = count; i < cols; i++) {
            View filler = new View(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            row.addView(filler, lp);
        }
    }

    private void buildGrid(Context context) {
        grid.removeAllViews();
        myGiftsCount.setText(GiftCatalog.total() + "  ›");
        boolean gifts = GIFTS.equals(category);
        int cols = gifts ? 3 : 2;
        LinearLayout row = null;
        int index = 0;
        if (gifts) {
            for (GiftCatalog.Gift g : GiftCatalog.ALL) {
                if (index % cols == 0) {
                    row = newRow(context);
                }
                addCell(context, row, makeGiftCard(context, g), index);
                index++;
            }
        } else {
            Set<String> owned = owned();
            for (String[] item : ITEMS) {
                if (!item[2].equals(category)) {
                    continue;
                }
                if (index % cols == 0) {
                    row = newRow(context);
                }
                addCell(context, row, makeItemCard(context, item, owned), index);
                index++;
            }
        }
        if (row != null && index % cols != 0) {
            fillRow(context, row, cols, index % cols);
        }
    }

    // ---------- карточка подарка ----------

    private View makeGiftCard(final Context context, final GiftCatalog.Gift g) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(10));
        card.setBackground(rounded(cardColor(), 16));

        FrameLayout top = new FrameLayout(context);
        TextView rarity = new TextView(context);
        rarity.setText(g.rarity);
        rarity.setTextSize(10);
        rarity.setTypeface(Typeface.DEFAULT_BOLD);
        rarity.setTextColor(g.rarityColor);
        rarity.setPadding(dp(6), dp(2), dp(6), dp(2));
        rarity.setBackground(rounded((g.rarityColor & 0x00FFFFFF) | 0x33000000, 8));
        top.addView(rarity, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        int have = GiftCatalog.count(g.id);
        if (have > 0) {
            TextView cnt = new TextView(context);
            cnt.setText("×" + have);
            cnt.setTextSize(11);
            cnt.setTypeface(Typeface.DEFAULT_BOLD);
            cnt.setTextColor(dimColor());
            top.addView(cnt, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        }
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
        name.setTextColor(textColor());
        name.setGravity(Gravity.CENTER);
        name.setMinLines(2);
        name.setMaxLines(2);
        name.setPadding(0, dp(4), 0, dp(6));
        card.addView(name);

        final boolean coinsOk = g.buyableWithCoins();
        View pill = coinsOk ? pricePill(context, String.valueOf(priceOf(g.coinPrice)), true)
                : textPill(context, "от " + g.rubPrice + " ₽", false);
        card.addView(pill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(30)));

        View.OnClickListener click = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tapGift(context, g);
            }
        };
        card.setOnClickListener(click);
        pill.setOnClickListener(click);
        return card;
    }

    private View pricePill(Context context, String price, boolean accent) {
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setBackground(rounded(accent ? ORANGE_SOFT : 0x22888888, 15));
        pill.addView(new CoinView(context), new LinearLayout.LayoutParams(dp(14), dp(14)));
        TextView t = new TextView(context);
        t.setText(price);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(accent ? ORANGE : dimColor());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(5);
        pill.addView(t, lp);
        return pill;
    }

    private View textPill(Context context, String text, boolean accent) {
        TextView t = new TextView(context);
        t.setText(text);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(accent ? ORANGE : dimColor());
        t.setBackground(rounded(accent ? ORANGE_SOFT : 0x22888888, 15));
        return t;
    }

    private void tapGift(final Context context, final GiftCatalog.Gift g) {
        if (!g.buyableWithCoins()) {
            ShopSounds.play(ShopSounds.ERROR);
            Toast.makeText(context, "Этот подарок будет за рубли, оплату подключим позже", Toast.LENGTH_SHORT).show();
            return;
        }
        final int price = priceOf(g.coinPrice);
        if (coins() < price) {
            ShopSounds.play(ShopSounds.ERROR);
            Toast.makeText(context, "Не хватает монет", Toast.LENGTH_SHORT).show();
            return;
        }
        confirm(context, g.name, price, new Runnable() {
            @Override
            public void run() {
                int c = coins();
                prefs().edit().putInt("coins", c - price).apply();
                GiftCatalog.add(g.id, 1);
                animateCoins(c, c - price);
                ShopSounds.play(ShopSounds.BUY);
                buildGrid(context);
            }
        });
    }

    private void confirm(Context context, String title, int price, final Runnable onYes) {
        if (getParentActivity() == null) {
            onYes.run();
            return;
        }
        new org.telegram.ui.ActionBar.AlertDialog.Builder(getParentActivity())
                .setTitle(title)
                .setMessage("Купить за " + price + " монет?")
                .setPositiveButton("Купить", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        onYes.run();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    // ---------- карточка рамки, цвета, баннера ----------

    private View makeItemCard(final Context context, final String[] item, Set<String> owned) {
        final String id = item[0];
        final String itemCategory = item[2];
        final int base = Integer.parseInt(item[3]);
        final int price = priceOf(base);
        final boolean isOwned = base == 0 || owned.contains(id);
        final boolean isSelected = id.equals(prefs().getString("sel_" + itemCategory, null));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(10));
        card.setBackground(rounded(cardColor(), 16));

        card.addView(makePreview(context, id, itemCategory), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(104)));

        TextView name = new TextView(context);
        name.setText(item[1]);
        name.setTextSize(13);
        name.setTextColor(textColor());
        name.setGravity(Gravity.CENTER);
        name.setMinLines(2);
        name.setMaxLines(2);
        name.setPadding(0, dp(8), 0, dp(6));
        card.addView(name);

        View pill;
        if (!isOwned) {
            pill = pricePill(context, String.valueOf(price), true);
        } else if (isSelected) {
            pill = textPill(context, "Снять", false);
        } else {
            pill = textPill(context, "Надеть", true);
        }
        card.addView(pill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(30)));

        View.OnClickListener click = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tapItem(context, id, itemCategory, base);
            }
        };
        card.setOnClickListener(click);
        pill.setOnClickListener(click);
        return card;
    }

    private View makePreview(Context context, String id, String itemCategory) {
        FrameLayout f = new FrameLayout(context);
        if ("Рамки".equals(itemCategory)) {
            f.setBackground(rounded(0x22888888, 12));
            TextView avatar = new TextView(context);
            avatar.setText("К");
            avatar.setTextSize(24);
            avatar.setTypeface(Typeface.DEFAULT_BOLD);
            avatar.setTextColor(0xFFFFFFFF);
            avatar.setGravity(Gravity.CENTER);
            GradientDrawable abg = new GradientDrawable();
            abg.setShape(GradientDrawable.OVAL);
            abg.setColor(0xFF6A6A82);
            avatar.setBackground(abg);
            f.addView(avatar, new FrameLayout.LayoutParams(dp(58), dp(58), Gravity.CENTER));
            f.addView(new AvatarFrameView(context, id), new FrameLayout.LayoutParams(dp(68), dp(68), Gravity.CENTER));
        } else {
            ImageView iv = new ImageView(context);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Bitmap bmp = BannerHelper.preview(id, 512);
            if (bmp != null) {
                iv.setImageBitmap(bmp);
            }
            final int radius = dp(12);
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

    private void tapItem(final Context context, final String id, final String itemCategory, final int base) {
        final SharedPreferences p = prefs();
        final Set<String> owned = owned();
        boolean isOwned = base == 0 || owned.contains(id);

        if (!isOwned) {
            final int price = priceOf(base);
            if (coins() < price) {
                ShopSounds.play(ShopSounds.ERROR);
                Toast.makeText(context, "Не хватает монет", Toast.LENGTH_SHORT).show();
                return;
            }
            String title = "Покупка";
            for (String[] it : ITEMS) {
                if (it[0].equals(id)) {
                    title = it[1];
                }
            }
            confirm(context, title, price, new Runnable() {
                @Override
                public void run() {
                    int c = coins();
                    owned.add(id);
                    p.edit().putInt("coins", c - price).putStringSet("owned", owned)
                            .putString("sel_" + itemCategory, id).apply();
                    animateCoins(c, c - price);
                    ShopSounds.play(ShopSounds.BUY);
                    buildGrid(context);
                }
            });
            return;
        }
        if (id.equals(p.getString("sel_" + itemCategory, null))) {
            p.edit().remove("sel_" + itemCategory).apply();
        } else {
            p.edit().putString("sel_" + itemCategory, id).apply();
        }
        ShopSounds.play(ShopSounds.EQUIP);
        buildGrid(context);
    }

    private void animateCoins(int from, int to) {
        if (coinAnimator != null) {
            coinAnimator.cancel();
        }
        coinAnimator = ValueAnimator.ofInt(from, to);
        coinAnimator.setDuration(600);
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
        title.setTextSize(14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(ORANGE);
        title.setPadding(dp(6), 0, 0, dp(8));
        box.addView(title);

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(4), dp(4), dp(4));
        row.setBackground(rounded(cardColor(), 14));

        final EditText input = new EditText(context);
        input.setHint("Введите код");
        input.setHintTextColor(dimColor());
        input.setTextColor(textColor());
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setBackground(null);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView apply = new TextView(context);
        apply.setText("Применить");
        apply.setTextSize(14);
        apply.setTypeface(Typeface.DEFAULT_BOLD);
        apply.setTextColor(ORANGE);
        apply.setGravity(Gravity.CENTER);
        apply.setPadding(dp(14), dp(10), dp(14), dp(10));
        apply.setBackground(rounded(ORANGE_SOFT, 12));
        row.addView(apply);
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
