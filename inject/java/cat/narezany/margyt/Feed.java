package cat.narezany.margyt;

import android.content.SharedPreferences;

import com.ss.android.ugc.aweme.feed.model.Aweme;
import com.ss.android.ugc.aweme.feed.model.FeedItemList;

import java.util.ArrayList;
import java.util.List;

/**
 * The advertisements, taken out of the page before anything sees it.
 *
 * TikTok's feed arrives as a `FeedItemList`, and every post in it says for
 * itself whether it is an advertisement -- `Aweme.isAd()`, a real name in a
 * real model. So the ads are dropped where the page is read rather than hidden
 * on each screen that might draw one: `FeedItemList.getItems()` is rewritten
 * to come through here, and what comes back is the same list without them.
 *
 * Answering `isAd()` with false instead would be the wrong lever. The post
 * would still be in the feed; it would simply stop being labelled as an
 * advertisement, which is worse than leaving it alone.
 *
 * Whatever cannot be understood is passed through untouched. A feed with no
 * ads is a preference; a feed that does not load is a broken app.
 */
public final class Feed {

    private Feed() {}

    static void reloadSettings(){clean=null;}
    public static final String KEY = "hide_ads";
    public static final String KEY_AI = "rt_hide_ai";
    public static final String KEY_LIVE = "hide_live";
    public static final String KEY_PHOTOS = "hide_photos";
    public static final String KEY_STORIES="hide_stories",KEY_SUGGESTIONS="hide_suggestions";


    public static boolean isEnabled() {
        SharedPreferences p = prefs();
        return p == null || p.getBoolean(KEY, true);
    }

    public static void setEnabled(boolean enabled) {
        clean = null;
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY, enabled).apply();
    }

    // --------------------------------------------- what else to leave out

    public static boolean hides(String key) {
        // 2.2.2: hiding the suggestion cards is gone; whoever had it on gets them back
        if (KEY_SUGGESTIONS.equals(key)) return false;
        SharedPreferences prefs = prefs();
        return prefs != null && prefs.getBoolean(key, false);
    }

    public static void setHides(String key, boolean on) {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(key, on).apply();
    }

    /** TikTok's own number for a live room in the feed. */
    private static final int LIVE = 101;

    /** A live room in the feed: never anything but the "hide live" switch takes it away. */
    static boolean live(Object post) { return post instanceof Aweme && isLive((Aweme) post); }

    private static boolean isLive(Aweme post) {
        try {
            if (post.getAwemeType() == LIVE) return true;
            if (post.getLiveId() != 0) return true;
            return post.getRoomFeedCellStruct() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean isPhotos(Aweme post) {
        try {
            return post.getPhotoModeImageInfo() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Your own post, which is never hidden from you.
     *
     * These filters are for recommendations, but every list of posts goes
     * through the same place, including your own profile. Turn off photo
     * posts and your own vanish from your own page.
     */
    private static boolean mine(Aweme post) {
        try {
            String me = Account.id();
            if (me == null || me.length() == 0) return false;
            return me.equals(post.getAuthorUid());
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Made outside the dates the person chose; their own posts and live rooms stay. */
    private static boolean outOfDates(Aweme post) {
        try {
            if (mine(post) || isLive(post) || advert(post)) return false;
            return FeedDates.leavesOut(NativeRead.number(NativeRead.get(post, "getCreateTime")));
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Whether this post is one the person asked not to see. */
    private static boolean unwanted(Object item, boolean ads, boolean live, boolean photos) {
        if (!(item instanceof Aweme)) return false;
        Aweme post = (Aweme) item;
        if (mine(post)) return false;
        try {
            if (ads && advert(post)) { Blocked.hidden(post); return true; }
            if (live && isLive(post)) return true;
            if (isLive(post)) return false;   // a room is neither a photo nor a video
            if (photos && isPhotos(post)) return true;
            if (Tags.blocks(post)) return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** isAd() in 47.2.41 also requires awemeRawAd != null. The server's explicit
     * _isAd flag must still exclude an ad while its payload is missing/loading.
     * A raw-ad payload alone is deliberately insufficient for organic posts. */
    static boolean advert(Object post){
        if(!(post instanceof Aweme))return false;
        return ((Aweme)post).isAd() || Boolean.TRUE.equals(NativeRead.field(post,"_isAd"));
    }
    /** Native getter/ingress hook: does not run plugins or other feed preferences twice. */
    public static List withoutAds(List items){
        boolean ads=isEnabled(),words=AdWords.hides();
        if(items==null || !(ads||words))return items;
        Clean known=clean;
        if(known!=null&&known.holds(items))return items;
        ArrayList kept=null;
        for(int i=0;i<items.size();i++){
            Object item=items.get(i);
            Object post=item instanceof Aweme?item:NativeRead.get(item,"getAweme");
            boolean card=!(item instanceof Aweme) && (NativeRead.get(item,"getPreciseAd")!=null || NativeRead.get(item,"getAiAdCard")!=null);
            // TikTok's own ads, and advertising it does not call one (casinos, drops: AdWords)
            if((ads&&(advert(post) || card)) || (words&&!(post instanceof Aweme&&mine((Aweme)post))&&AdWords.hidesPost(post))){
                Blocked.hidden(post == null ? item : post);
                if(kept==null){kept=new ArrayList(items.size());kept.addAll(items.subList(0,i));}}
            else if(kept!=null)kept.add(item);
        }
        if(kept==null)clean=new Clean(items);
        return kept==null?items:kept;
    }
    private static volatile Clean clean;
    static final class Clean{
        private final java.lang.ref.WeakReference<List> list;
        private final java.lang.ref.WeakReference<Object> last;
        private final int size;
        private final long at=android.os.SystemClock.uptimeMillis();
        Clean(List items){list=new java.lang.ref.WeakReference<>(items);size=items.size();last=new java.lang.ref.WeakReference<>(size==0?null:items.get(size-1));}
        boolean holds(List items){
            if(list.get()!=items||items.size()!=size||size==0||android.os.SystemClock.uptimeMillis()-at>150L)return false;
            return items.get(size-1)==last.get();
        }
    }
    public static List searchItems(com.ss.android.ugc.aweme.search.pages.result.topsearch.core.model.SearchMixFeedList page){
        if(page==null)return null;
        List given=page.mItems,kept=withoutAds(given);
        // Some people search and are told at once that nothing was found. Whether TikTok
        // had nothing to show or the mod took it all away is the first thing to know.
        int had=given==null?-1:given.size(),left=kept==null?-1:kept.size();
        if(had<=0||left!=had)Diary.note("search: a page of "+(had<0?"nothing at all":had+" from TikTok")+(left!=had?", "+left+" after the mod":""));
        return kept;
    }
    public static List rawItems(FeedItemList page){return page==null?null:withoutAds(page.items);}

    private static SharedPreferences prefs() {
        try {
            android.content.Context context = Margy.context();
            if (context == null) return null;
            return context.getSharedPreferences(Margy.PREFS, android.content.Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** A social repost card is not a suggested-account card. Preserve its native data. */
    static boolean socialRepost(Object post){return NativeRead.get(post,"getUpvoteReason")!=null || NativeRead.get(post,"getUpvoteInfo")!=null || NativeRead.get(post,"getUpvotePreload")!=null;}
    static boolean suggestion(Object post){
        if(NativeRead.number(NativeRead.get(post,"getRecommendCardType"))<=0)return false;
        if(socialRepost(post))return false;
        return true;
    }

    /** How many have been dropped since the process started, for the diary. */
    private static int dropped;
    private static long reportedAt;

    // ------------------------------------------------ where the call lands

    /**
     * Every `FeedItemList.getItems()` in TikTok's bytecode comes here first.
     *
     * The list is only rebuilt when there is something to leave out -- the
     * ordinary page comes back as the very object the app asked for, which
     * keeps this out of the way of everything that reads a feed and is not
     * looking for advertisements.
     */
    public static List getItems(FeedItemList page) {
        if (page == null) return null;
        long probe = Probe.start();
        List out = without(page.getItems());
        Probe.stop(Probe.FEED, probe);
        return out;
    }

    /** FeedItemList is also the backing model for authored posts and reposts. Only FeedFetchModel
     * has a recommendation page. Keep its changes out of the original response and its cache. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static FeedItemList homePage(FeedItemList page) {
        if (page == null) return null;
        try {
            boolean hideAi = hides(KEY_AI);
            if (!hideAi && !VideoResume.pending()) return page;
            Object user = NativeRead.get(page, "getDataUserId");
            if (user instanceof String && !((String) user).isEmpty() && !"0".equals(user)) return page;
            List original = page.getItems();
            if (original == null || original.isEmpty()) return page;
            List visible = VideoResume.resume(original);
            if (hideAi) visible = withoutAi(visible);
            if (visible == original) return page;
            Object detached = NativeRead.get(page, "clone");
            if (!(detached instanceof FeedItemList) || detached == page) return page;
            FeedItemList copy = (FeedItemList) detached;
            copy.setItems(visible);
            return copy;
        } catch (RuntimeException ignored) {
            return page;
        }
    }

    /** Explicit labels only. An AI effect, caption, or music track alone is insufficient. */
    static boolean generated(Object post) {
        Object info = NativeRead.get(post, "getAigcInfo");
        if (info != null) {
            if (Boolean.TRUE.equals(NativeRead.field(info, "createByAI"))) return true;
            Object label = NativeRead.get(info, "getAIGCLabelType");
            if (label instanceof Number && ((Number) label).intValue() > 0) return true;
        }
        Object moderation = NativeRead.get(post, "getModerationAigcInfo");
        if (moderation == null) return false;
        Object verdict = NativeRead.field(moderation, "moderationAigcLabelType");
        return verdict instanceof Number && ((Number) verdict).intValue() > 0;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static List withoutAi(List items) {
        List kept = null;
        int index = 0;
        for (Object item : items) {
            if (item instanceof Aweme && !mine((Aweme) item) && generated(item)) {
                if (kept == null) {
                    kept = new ArrayList(items.size());
                    kept.addAll(items.subList(0, index));
                }
            } else if (kept != null) kept.add(item);
            index++;
        }
        return kept == null ? items : kept;
    }

    /** A page of posts without the ones nobody asked to see. */
    private static List without(List items) {
        if (items == null) return items;
        boolean ads=isEnabled();SharedPreferences options=prefs();
        boolean live=options!=null && options.getBoolean(KEY_LIVE,false);
        boolean photos=options!=null && options.getBoolean(KEY_PHOTOS,false);
        boolean stories=options!=null && options.getBoolean(KEY_STORIES,false);
        boolean suggestions=options!=null && options.getBoolean(KEY_SUGGESTIONS,false);
        boolean authors=!FeedBlacklist.items().isEmpty() || !FeedBlacklist.cards().isEmpty();
        // a hashtag somebody blocked is a reason to look at the page too
        boolean others=!Tags.all().isEmpty();
        boolean dated=FeedDates.active();
        if (!ads && !live && !photos && !stories && !suggestions && !authors && !others && !dated) {
            return Plugins.feed(items);
        }
        try {
            int out=0,index=0;
            List kept=null;
            for(Object item:items) {
                boolean extra=item instanceof Aweme && ((stories && !socialRepost(item) && Boolean.TRUE.equals(NativeRead.get(item,"getIsTikTokStory")))
                        || (suggestions && suggestion(item))
                        || (authors && FeedBlacklist.hides(item))
                        || (dated && outOfDates((Aweme)item)));
                if(extra || unwanted(item,ads,live,photos)) {
                    if(kept==null){kept=new ArrayList(items.size());kept.addAll(items.subList(0,index));}
                    out++;
                } else if(kept!=null)kept.add(item);
                index++;
            }
            if(kept==null)return Plugins.feed(items);
            synchronized(Feed.class) {
                dropped+=out;long now=System.currentTimeMillis();
                if(now-reportedAt>=1000L){reportedAt=now;Diary.note("feed: " + out + " left out, " + dropped + " so far");}
            }
            return Plugins.feed(kept);
        } catch (Throwable error) {
            Diary.note("feed: leaving the page alone, " + error);
            return items;
        }
    }
}
