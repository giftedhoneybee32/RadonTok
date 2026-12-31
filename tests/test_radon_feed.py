"""Exercise the actual page boundary used by the TikTok 47.9.3 recommendations model."""
import unittest

from margyt import dexpatch
from test_radon_release import JDK, run_java
from test_settings_safety_runtime import method


class RadonFeed(unittest.TestCase):
    def test_only_the_recommendation_receiver_is_instrumented(self):
        def receiver(owner, markers):
            return f""".class public L{owner};
.method public receive({dexpatch.FEED_ITEM_LIST})V
    .registers 21
{markers}
    return-void
.end method
"""
        markers = '\n'.join('    const-string v0, "%s"' % tag
                            for tag in ("FeedFetchModel", "homepage_hot", "feedapi"))
        home = receiver("X/07CB", markers)
        patched = dexpatch._recommendations(home)
        self.assertEqual(patched.count(dexpatch.HOME_PAGE), 1)
        self.assertEqual(dexpatch._recommendations(patched), patched)
        for owner in ("UserPost", "AwemeListFragmentImpl", "RepostList"):
            other = receiver(owner, '    const-string v0, "homepage_hot"')
            self.assertEqual(dexpatch._recommendations(other), other)
        self.assertNotIn("VideoResume", method("Feed.java", "public static List getItems("))

    @unittest.skipUnless(JDK, "requires a JDK")
    def test_resume_and_ai_do_not_mutate_shared_pages(self):
        feed = "\n".join(method("Feed.java", key) for key in (
            "public static FeedItemList homePage(", "static boolean generated(", "private static List withoutAi("))
        resume = method("VideoResume.java", "static synchronized java.util.List resume(")
        resume = resume.replace("com.ss.android.ugc.aweme.feed.model.Aweme", "Aweme")
        run_java("""
import java.util.*;
class Aweme {
    public boolean createByAI, own;
    public int moderationAigcLabelType;
    int type;
    String id;
    Aweme(String id){ this.id = id; }
    public Aweme getAigcInfo(){ return this; }
    public Aweme getModerationAigcInfo(){ return this; }
    public int getAIGCLabelType(){ return type; }
}
class FeedItemList {
    List items;
    String user = "";
    public String getDataUserId(){ return user; }
    public FeedItemList clone(){ return new FeedItemList(); }
    List getItems(){ return items; }
    void setItems(List value){ items = value; }
}
class NativeRead {
    static Object get(Object o,String name){
        try{return o.getClass().getMethod(name).invoke(o);}catch(Exception e){return null;}
    }
    static Object field(Object o,String name){
        try{return o.getClass().getField(name).get(o);}catch(Exception e){return null;}
    }
    static String aid(Object item){return ((Aweme)item).id;}
}
class VideoResume {
    static boolean placed;
    static String wantedAid = "repost";
    static long wantedUntil = 100;
    static Object waitingPost = new Aweme(wantedAid);
    static boolean on(){ return true; }
    static boolean pending(){ return waitingPost != null; }
    static class SystemClock {static long uptimeMillis(){return 42;}}
""" + resume + """
}
class Test {
    static boolean ai;
    static String KEY_AI="rt_hide_ai";
    static boolean hides(String key){return ai;}
    static boolean mine(Aweme a){return a.own;}
""" + feed + """
    public static void main(String[] args) {
        Aweme original = new Aweme("owned");
        original.own=true;
        original.type=1;
        Aweme generated = new Aweme("ai");
        generated.createByAI=true;
        Aweme labelled = new Aweme("label");
        labelled.type=2;
        Aweme flagged = new Aweme("flag");
        flagged.moderationAigcLabelType=1;
        Aweme ordinary = new Aweme("ordinary");
        List shared=Arrays.asList(original,generated,labelled,flagged,ordinary);
        FeedItemList page=new FeedItemList();
        page.user="account";
        page.items=shared;
        if(homePage(page)!=page || !VideoResume.pending()) throw new AssertionError("profile consumed saved video");
        page.user="";
        FeedItemList home=homePage(page);
        if(home==page || home.items.size()!=6 || page.items!=shared || shared.get(0)!=original)
            throw new AssertionError("contaminated profile or cache");
        if(homePage(page)!=page) throw new AssertionError("duplicate resume");
        ai=true;
        if(!homePage(page).items.equals(Arrays.asList(original,ordinary)) || page.items.size()!=5)
            throw new AssertionError("AI filter, own post or original cache");
        VideoResume.waitingPost=new Aweme("repost");
        VideoResume.placed=false;
        VideoResume.wantedUntil=0;
        ai=false;
        if(homePage(page)!=page || VideoResume.pending()) throw new AssertionError("expired resume");
    }
}
""")
