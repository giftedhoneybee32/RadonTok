import os
import re
import unittest

from test_calm_runtime import MOD, run

ADVERTS = (
    "привет друзья|недавно зашел в казино вавада|и поднял нормально денег|вводи промокод нарез|ссылка в описании|а теперь вернемся к видео",
    "сегодня играем на моздбете|забирай бонус по промокоду старт|регистрируйся по ссылке",
    "всем привет|спонсор этого видео компания альфа|они делают крутые штуки|поехали дальше",
    "и вот я захожу на один|вин и ввожу промокод|получаю бонус к депозиту",
    "открываю кейсы на ггдроп|по промокоду плюс десять процентов|ссылка в шапке профиля",
    "эти наушники огонь|по промокоду марс скидка тридцать процентов|ссылка в описании",
    "this video is sponsored by nord|use my code for a discount|link in the description",
    "i opened ten cases on hellcase|use code mars for a bonus",
    "ставки на спорт на фонбет|первый депозит удвоят|переходи по ссылке",
)
TALK = (
    "это был мой первый день в школе|и я ничего не понял",
    "сижу дома без дел|и смотрю в окно",
    "до старта оставалось пять минут|старта не было",
    "мой дед проиграл квартиру в казино|и бабушка его выгнала",
    "купил новый кейс для телефона|он быстро сломался",
    "открываю кейсы в стандофе|выпали какие то скины|вот это да",
    "ставки высоки в этом матче|команда берет бонусное время",
    "я много заработал в этом году|получил бонус от начальника",
    "подписывайтесь на мой телеграм|там все новости",
    "ссылка в описании|спасибо за просмотр",
    "как и но это не важно|мы все равно пошли гулять",
    "сегодня розыгрыш лиги чемпионов|партнер по команде забил",
)

MAIN = """package cat.narezany.margyt;
import java.util.*;
public class Run {
    static final String[] STRONG = %s;
    static String[] brands() {
        Set<String> other = new HashSet<>();
        for (String[] one : new String[][]{AdText.SAID, AdText.TOPIC, AdText.CODE, AdText.CALL}) other.addAll(Arrays.asList(one));
        List<String> out = new ArrayList<>();
        for (String one : STRONG) if (!other.contains(one)) out.add(one);
        return out.toArray(new String[0]);
    }
    static final String[] BRANDS = brands(), OWN = {"марсианский сок"};
    static String look(String line, boolean builtIn) {
        List<long[]> times = new ArrayList<>();
        List<String> texts = Arrays.asList(line.split("[|]"));
        for (int i = 0; i < texts.size(); i++) times.add(new long[]{i * 2500L, i * 2500L + 2400L});
        long[] found = AdText.stretches(times, new ArrayList<>(texts), OWN, BRANDS, builtIn);
        return found.length == 0 ? "no" : found[0] + "-" + found[1];
    }
    public static void main(String[] args) {
        String[] adverts = {%s}, talk = {%s};
        for (int i = 0; i < adverts.length; i++) System.out.println("advert" + i + " " + look(adverts[i], true));
        for (int i = 0; i < talk.length; i++) System.out.println("talk" + i + " " + look(talk[i], true));
        System.out.println("own " + look("вот марсианский сок|он вкусный", false));
        System.out.println("built_in_off " + look(adverts[0], false));
        System.out.println("far_topic " + look("купил кейс|а|б|в|ввел промокод вавада|все", true));
    }
}
"""


class AdTextTest(unittest.TestCase):
    def test_adverts_are_found_and_talk_is_left_alone(self):
        with open(os.path.join(MOD, "AdText.java"), encoding="utf-8") as handle:
            text = handle.read()
        with open(os.path.join(MOD, "AdWords.java"), encoding="utf-8") as handle:
            strong = re.search(r"String\[\] STRONG = (\{.*?\});", handle.read(), re.S).group(1)
        quoted = lambda lines: ", ".join('"%s"' % line for line in lines)
        got = run({"cat/narezany/margyt/AdText.java": text, "cat/narezany/margyt/Run.java": MAIN % (strong, quoted(ADVERTS), quoted(TALK))}, "Run")
        self.assertEqual([], [ADVERTS[i] for i in range(len(ADVERTS)) if got["advert%d" % i] == "no"])
        self.assertEqual([], [TALK[i] for i in range(len(TALK)) if got["talk%d" % i] != "no"])
        self.assertNotEqual("no", got["own"])
        self.assertEqual("no", got["built_in_off"])
        self.assertEqual("9700-13900", got["far_topic"])


if __name__ == "__main__":
    unittest.main()
