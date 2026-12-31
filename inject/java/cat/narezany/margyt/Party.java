package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;

/** Нарезанный's birthday event, MargyT 2.3.1 Birthday Bash. */
public final class Party {
    private Party() {}

    /** 24.11.2026 00:00 and 25.11.2026 00:00, Moscow time, and 27.11 00:00 when the reward expires. */
    static final long OPENS = 1795467600000L, CAKE_ENDS = 1795554000000L, REWARD_ENDS = 1795726800000L;
    /** His handle: the videos that get a cake. */
    private static final String OWNER = "narezany";

    static boolean preview() { return Version.PARTY_PREVIEW; }

    /** The game: from the day on, for good. */
    static boolean open() { return !Version.LITE && (preview() || System.currentTimeMillis() >= OPENS); }

    /** The game stays available after the reward expires. */
    static boolean expired() { return !preview() && System.currentTimeMillis() >= REWARD_ENDS; }

    /** The cake on his videos: the birthday itself, all day. */
    static boolean cakeDay() {
        long now = System.currentTimeMillis();
        return !Version.LITE && (preview() || (now >= OPENS && now < CAKE_ENDS));
    }

    /** Into the game; it wants a proved account, as the badges do, and says where to get one. */
    static void play(Context c) {
        try {
            if (!Proof.proved()) {
                Popup.ask(c, Text.pick("Сначала подтверди аккаунт", "Спочатку підтверди акаунт", "Verify your account first"),
                        Text.pick("На праздник пускают только с подтверждённым аккаунтом TikTok, как и за значками. Это минута: мод проверит, что аккаунт твой.", "На свято пускають тільки з підтвердженим акаунтом TikTok, як і по значки. Це хвилина: мод перевірить, що акаунт твій.", "The party lets in only verified TikTok accounts, as the badges do. It takes a minute: the mod checks the account is yours."),
                        Text.pick("Подтвердить", "Підтвердити", "Verify"), () -> {
                            Intent i = new Intent(c, SettingsActivity.class).putExtra("margyt_prove", true);
                            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            c.startActivity(i);
                        },
                        Text.CANCEL, null, null, null);
                return;
            }
            Intent i = new Intent(c, PartyActivity.class);
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable error) {
            Diary.note("party: " + error);
        }
    }

    static Typeface hand(Context c) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "margyt/fonts/caveat.ttf");
        } catch (Throwable error) {
            return Typeface.SERIF;
        }
    }


    // ------------------------------------------------------------ what the rest of the mod asks of the party
    // (a beta for testers is built with an empty Party in place of all of this: MARGYT_NO_PARTY=1, see build.py)

    static String title() { return Text.pick("Нарезанный против Селфкодинга", "Нарізаний проти Селфкодингу", "Narezany vs Selfcoding"); }

    static String note() { return Text.pick("Мини-игра ко дню рождения Нарезанного", "Міні-гра до дня народження Нарізаного", "A mini game for Narezany's birthday"); }

    static void trimMemory() { PartyDeco.trimMemory(); }
}
