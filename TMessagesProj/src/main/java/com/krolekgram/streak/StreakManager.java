package com.krolekgram.streak;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessageObject;

import java.util.List;
import java.util.TimeZone;

/**
 * KrolekGram "fire" streak for private chats.
 * A day counts when BOTH sides wrote at least one message that day (device time zone).
 * Everything is stored locally on the phone; nothing is sent anywhere.
 */
public final class StreakManager {

    /** Streaks shorter than this are not shown. */
    public static final int MIN_STREAK_TO_SHOW = 1;

    private static final String PREFS = "krolek_streaks";
    private static final String FIRE = "\uD83D\uDD25";

    private StreakManager() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(int account, long dialogId) {
        return account + "_" + dialogId;
    }

    /** Calendar day number in the device time zone. */
    static long dayOf(long unixSeconds) {
        long ms = unixSeconds * 1000L;
        long offset = TimeZone.getDefault().getOffset(ms);
        return Math.floorDiv(ms + offset, 86400000L);
    }

    /** Stored as "streak,lastCountedDay,lastOutDay,lastInDay". */
    private static long[] read(int account, long dialogId) {
        long[] r = new long[4];
        String v = prefs().getString(key(account, dialogId), null);
        if (v == null) {
            return r;
        }
        try {
            String[] p = v.split(",");
            for (int i = 0; i < 4 && i < p.length; i++) {
                r[i] = Long.parseLong(p[i]);
            }
        } catch (NumberFormatException ignored) {
            return new long[4];
        }
        return r;
    }

    private static void write(int account, long dialogId, long[] s) {
        prefs().edit().putString(key(account, dialogId), s[0] + "," + s[1] + "," + s[2] + "," + s[3]).apply();
    }

    /**
     * Call for every NEW message of a private chat.
     *
     * @param out true if the message was sent by this user
     */
    public static synchronized void onMessage(int account, long dialogId, boolean out, int dateSeconds) {
        if (dialogId <= 0) {
            return; // private chats only (user ids are positive)
        }
        long today = dayOf(System.currentTimeMillis() / 1000L);
        long day = dayOf(dateSeconds);
        if (day < today - 1) {
            return; // ignore old messages loaded from history
        }
        long[] s = read(account, dialogId);
        if (out) {
            s[2] = day;
        } else {
            s[3] = day;
        }
        if (s[2] == day && s[3] == day && s[1] != day) {
            s[0] = (s[1] == day - 1) ? s[0] + 1 : 1;
            s[1] = day;
        }
        write(account, dialogId, s);
    }

    /** Hook for MessagesController.updateInterfaceWithMessages: new messages of a chat. */
    public static void onMessages(int account, long dialogId, List<MessageObject> messages, int mode) {
        if (mode != 0 || dialogId <= 0 || messages == null) {
            return; // 0 = normal chat messages; skip scheduled etc.
        }
        try {
            for (int i = 0; i < messages.size(); i++) {
                MessageObject m = messages.get(i);
                if (m == null || m.messageOwner == null || m.messageOwner.action != null) {
                    continue; // skip service messages
                }
                onMessage(account, dialogId, m.messageOwner.out, m.messageOwner.date);
            }
        } catch (Throwable ignored) {
            // never break message delivery because of the streak counter
        }
    }

    /** Number of days to show for this chat, or 0 if there is no active streak. */
    public static int getStreak(int account, long dialogId) {
        if (dialogId <= 0) {
            return 0;
        }
        long[] s = read(account, dialogId);
        long today = dayOf(System.currentTimeMillis() / 1000L);
        if (s[0] < MIN_STREAK_TO_SHOW || s[1] < today - 1) {
            return 0; // too short, or broken (a whole day was skipped)
        }
        return (int) s[0];
    }

    /** Text like "🔥12" for the chat list, or null. */
    public static String badge(int account, long dialogId) {
        int n = getStreak(account, dialogId);
        return n > 0 ? FIRE + n : null;
    }
}
