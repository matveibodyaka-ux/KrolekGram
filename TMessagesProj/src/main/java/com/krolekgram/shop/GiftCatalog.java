package com.krolekgram.shop;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

/** Каталог подарков-кроликов и «инвентарь» (хранится только на телефоне). */
public class GiftCatalog {

    public static final int RARE = 0xFF42A5F5;
    public static final int SUPER_RARE = 0xFFAB47BC;
    public static final int EPIC = 0xFFFFA000;
    public static final int LIMITED = 0xFFEF5350;

    public static final class Gift {
        public final String id;
        public final String name;
        public final String rarity;
        public final int rarityColor;
        public final int coinPrice;   // цена в монетах
        public final int rubPrice;    // цена в рублях (когда появится оплата)
        public final String res;      // имя картинки в drawable

        Gift(String id, String name, String rarity, int rarityColor, int coinPrice, int rubPrice, String res) {
            this.id = id;
            this.name = name;
            this.rarity = rarity;
            this.rarityColor = rarityColor;
            this.coinPrice = coinPrice;
            this.rubPrice = rubPrice;
            this.res = res;
        }

        /** Можно ли купить за монеты (у всех максимум 100 монет). */
        public boolean buyableWithCoins() {
            return coinPrice > 0 && coinPrice <= 100;
        }
    }

    public static final Gift[] ALL = {
            new Gift("rabbit_banana", "Банановый кролик", "Редкий", RARE, 15, 15, "gift_banana"),
            new Gift("rabbit_cabbage", "Капусточка", "Редкий", RARE, 15, 15, "gift_cabbage"),
            new Gift("rabbit_strawberry", "Клубничный кролик", "Сверхредкий", SUPER_RARE, 25, 25, "gift_strawberry"),
            new Gift("rabbit_pineapple", "Ананасовый кролик", "Сверхредкий", SUPER_RARE, 25, 25, "gift_pineapple"),
            new Gift("rabbit_orange", "Апельсиновый кролик", "Эпический", EPIC, 50, 50, "gift_orange"),
            new Gift("rabbit_newyear", "Новогодний кролик", "Лимитированный", LIMITED, 655, 1655, "gift_newyear"),
            new Gift("rabbit_margy", "Margy кролик", "Лимитированный", LIMITED, 655, 1655, "gift_margy"),
    };

    private static final String PREFS = "krolek_gifts";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int count(String id) {
        return prefs().getInt("count_" + id, 0);
    }

    public static void add(String id, int n) {
        prefs().edit().putInt("count_" + id, Math.max(0, count(id) + n)).apply();
    }

    public static int total() {
        int t = 0;
        for (Gift g : ALL) {
            t += count(g.id);
        }
        return t;
    }

    public static int drawableOf(Gift g) {
        try {
            Context c = ApplicationLoader.applicationContext;
            return c.getResources().getIdentifier(g.res, "drawable", c.getPackageName());
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Создателю (@Kr0l3k) один раз выдаёт по 10 штук каждого подарка. */
    public static void grantCreatorOnce(String username) {
        if (username == null || !username.equalsIgnoreCase("Kr0l3k")) {
            return;
        }
        SharedPreferences p = prefs();
        if (p.getBoolean("creator_grant_v1", false)) {
            return;
        }
        SharedPreferences.Editor e = p.edit();
        for (Gift g : ALL) {
            e.putInt("count_" + g.id, p.getInt("count_" + g.id, 0) + 10);
        }
        e.putBoolean("creator_grant_v1", true).apply();
    }
}
