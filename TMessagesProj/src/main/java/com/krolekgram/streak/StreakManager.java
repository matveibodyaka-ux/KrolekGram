package com.krolekgram.streak;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;

import java.util.List;
import java.util.TimeZone;

/**
 * KrolekGram "fire" streak.
 * Private chats: a day counts when BOTH sides wrote at least one message that day (device time zone).
 * Groups: a day counts when at least 10 messages were written that day by at least 2 different people.
 * Everything is stored locally on the phone; nothing is sent anywhere.
 */
public final class StreakManager {

    /** Streaks shorter than this are not shown. */
    public static final int MIN_STREAK_TO_SHOW = 1;

    /** Messages per day needed to count a day in a group. */
    public static final int GROUP_MIN_MESSAGES = 10;

    private static final String PREFS = "krolek_streaks";
    private static final String FIRE = "\uD83D\uDD25";

    private StreakManager() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(int account, long dialogId) {
        return account + "_" + dialogId;
    }

    private static String groupKey(int account, long dialogId) {
        return "g_" + account + "_" + dialogId;
    }

    /** Calendar day number in the device time zone. */
    static long dayOf(long unixSeconds) {
        long ms = unixSeconds * 1000L;
        long offset = TimeZone.getDefault().getOffset(ms);
        return Math.floorDiv(ms + offset, 86400000L);
    }

    // ---------------- private chats ----------------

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

    // ---------------- groups ----------------

    /** Stored as "streak,lastCountedDay,currentDay,messagesToday,senderA,senderB,lastMessageId". */
    private static long[] readGroup(int account, long dialogId) {
        long[] r = new long[7];
        String v = prefs().getString(groupKey(account, dialogId), null);
        if (v == null) {
            return r;
        }
        try {
            String[] p = v.split(",");
            for (int i = 0; i < 7 && i < p.length; i++) {
                r[i] = Long.parseLong(p[i]);
            }
        } catch (NumberFormatException ignored) {
            return new long[7];
        }
        return r;
    }

    private static void writeGroup(int account, long dialogId, long[] g) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < g.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(g[i]);
        }
        prefs().edit().putString(groupKey(account, dialogId), sb.toString()).apply();
    }

    /** Call for every NEW message of a group chat. */
    public static synchronized void onGroupMessage(int account, long dialogId, long fromId, int messageId, int dateSeconds) {
        if (dialogId >= 0) {
            return;
        }
        long today = dayOf(System.currentTimeMillis() / 1000L);
        long day = dayOf(dateSeconds);
        if (day != today) {
            return; // only today's messages count
        }
        long[] g = readGroup(account, dialogId);
        if (messageId > 0) {
            if (messageId <= g[6]) {
                return; // already counted
            }
            g[6] = messageId;
        }
        if (g[2] != day) {
            g[2] = day;
            g[3] = 0;
            g[4] = 0;
            g[5] = 0;
        }
        g[3]++;
        if (fromId != 0 && fromId != g[4] && fromId != g[5]) {
            if (g[4] == 0) {
                g[4] = fromId;
            } else if (g[5] == 0) {
                g[5] = fromId;
            }
        }
        if (g[1] != day && g[3] >= GROUP_MIN_MESSAGES && g[4] != 0 && g[5] != 0) {
            g[0] = (g[1] == day - 1) ? g[0] + 1 : 1;
            g[1] = day;
        }
        writeGroup(account, dialogId, g);
    }

    private static boolean isCountableGroup(int account, long dialogId) {
        try {
            TLRPC.Chat chat = MessagesController.getInstance(account).getChat(-dialogId);
            return chat != null && !ChatObject.isChannelAndNotMegaGroup(chat);
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------- common ----------------

    /** Hook for MessagesController.updateInterfaceWithMessages: new messages of a chat. */
    public static void onMessages(int account, long dialogId, List<MessageObject> messages, int mode) {
        if (mode != 0 || dialogId == 0 || messages == null) {
            return; // 0 = normal chat messages; skip scheduled etc.
        }
        try {
            boolean group = dialogId < 0;
            if (group && !isCountableGroup(account, dialogId)) {
                return;
            }
            for (int i = 0; i < messages.size(); i++) {
                MessageObject m = messages.get(i);
                if (m == null || m.messageOwner == null || m.messageOwner.action != null) {
                    continue; // skip service messages
                }
                if (group) {
                    onGroupMessage(account, dialogId, m.getFromChatId(), m.getId(), m.messageOwner.date);
                } else {
                    onMessage(account, dialogId, m.messageOwner.out, m.messageOwner.date);
                }
            }
        } catch (Throwable ignored) {
            // never break message delivery because of the streak counter
        }
    }

    /** Number of days to show for this chat, or 0 if there is no active streak. */
    public static int getStreak(int account, long dialogId) {
        if (dialogId == 0) {
            return 0;
        }
        long today = dayOf(System.currentTimeMillis() / 1000L);
        if (dialogId < 0) {
            long[] g = readGroup(account, dialogId);
            if (g[0] < MIN_STREAK_TO_SHOW || g[1] < today - 1) {
                return 0;
            }
            return (int) g[0];
        }
        long[] s = read(account, dialogId);
        if (s[0] < MIN_STREAK_TO_SHOW || s[1] < today - 1) {
            return 0; // too short, or broken (a whole day was skipped)
        }
        return (int) s[0];
    }

    /** Text like "🔥12" for the chat, or null. */
    public static String badge(int account, long dialogId) {
        int n = getStreak(account, dialogId);
        return n > 0 ? FIRE + n : null;
    }
}
