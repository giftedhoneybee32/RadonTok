import pathlib
import subprocess
import tempfile
import unittest

from margyt import dexpatch
from test_archive_features_runtime import method


class MentionTest(unittest.TestCase):
    def test_badges_removed_before_comment_limits(self):
        with tempfile.TemporaryDirectory() as folder:
            path = pathlib.Path(folder, 'CommentMentionAssem.smali')
            source = (
                '.class public final ' + dexpatch.COMMENT_MENTION + '\n'
                '.method public final Iq(ILcom/ss/android/ugc/aweme/profile/model/User;Ljava/lang/String;Z)Z\n'
                '    .registers 25\n'
                '    invoke-static {v12, v1, v4, v5}, LX/0HVm;->LJ(Lcom/ss/android/ugc/aweme/profile/model/User;Ljava/lang/String;ZZ)Ljava/lang/String;\n'
                '    .line 13\n    .line 14\n    move-result-object v16\n'
                '    invoke-virtual/range {v16 .. v16}, Ljava/lang/String;->length()I\n'
                '    invoke-virtual/range {v14 .. v19}, LX/0Ach;->LJIIIIZZ(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)Z\n'
                '    move-result v0\n    return v0\n.end method\n'
            )
            path.write_text(source)
            self.assertEqual(dexpatch.rewrite_ported(folder), {'comment mention name': 1})
            self.assertFalse(dexpatch.rewrite_ported(folder))
            edited = path.read_text()
            self.assertIn('invoke-static/range {v16 .. v16}, ' + dexpatch.MENTION_NAME + '\n    move-result-object v16', edited)
            self.assertLess(edited.index(dexpatch.MENTION_NAME), edited.index('->length'))
            self.assertIn(dexpatch.MENTION_NAME, dexpatch.rewrite_targets())

    def test_native_names_for_insertion_and_badges_for_display(self):
        with tempfile.TemporaryDirectory() as folder:
            for owner, marker in list(dexpatch.MENTION_EDITORS.items()) + [('LX/Label;', 'LX/0Ach;->LJIIIIZZ(')]:
                path = pathlib.Path(folder, 'Example.smali')
                path.write_text('.class public final ' + owner + '\n' + marker + '\n    invoke-virtual {v4}, '
                                + dexpatch.USER + '->getNickname()Ljava/lang/String;\n')
                dexpatch.rewrite_models(folder)
                self.assertEqual(dexpatch.BADGE + '->getNickname(' in path.read_text(), owner == 'LX/Label;', owner)

    def test_names_and_edited_text_keep_the_same_offsets(self):
        java = r'''
public class Test {
    static class Badges {
        static boolean isPrivate(char c) { return c >= '\uE000' && c <= '\uF8FF'; }
    }
    static class Input {
        StringBuilder text;
        Input(String value) {text = new StringBuilder(value);}
        void delete(int start, int end) {text.delete(start, end);}
        int length() {return text.length();}
        char charAt(int index) {return text.charAt(index);}
    }
    static void check(String original, String expected) {
        Input input = new Input(original);
        cleanInput(input);
        if (!expected.equals(input.text.toString()) || !expected.equals(mentionName(original))) throw new AssertionError(original);
    }
    public static void main(String[] args) {
        if (mentionName(null) != null) throw new AssertionError();
        check("@Имя", "@Имя");
        check("@🐈 имя\u2009\ue123\ue234\uf810", "@🐈 имя");
        check("Привет @Вася\u2009\ue111 и @Аня\u2009\uf200!", "Привет @Вася и @Аня!");
        check("А\u2009Б  ", "А\u2009Б  ");
        check("\ue111", "");
    }
''' + method('Badge.java', 'public static String mentionName(') + method(
            'Badge.java', 'private static void cleanInput(').replace('android.text.Editable', 'Input') + '}'
        with tempfile.TemporaryDirectory() as folder:
            source = pathlib.Path(folder, 'Test.java')
            source.write_text(java)
            subprocess.run(['javac', '-encoding', 'UTF-8', str(source)], check=True)
            subprocess.run(['java', '-cp', folder, 'Test'], check=True)
