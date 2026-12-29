package cat.narezany.margyt;

import android.app.Activity;
import android.view.WindowManager;
import android.content.Context;
import java.util.WeakHashMap;

final class Privacy {
    static final String APP="rt_secure_app", CHAT="rt_secure_chat", STATS="rt_block_stats";
    private static final WeakHashMap<Object,Activity> messages=new WeakHashMap<>();
    private static final WeakHashMap<Activity,Boolean> windows=new WeakHashMap<>();
    static boolean on(String key){
        Context c=Margy.context();
        return c!=null&&c.getSharedPreferences(Margy.PREFS,0).getBoolean(key,false);
    }
    static void set(String key,boolean value){
        Margy.context().getSharedPreferences(Margy.PREFS,0).edit().putBoolean(key,value).apply();
        for(Activity a:new java.util.ArrayList<>(windows.keySet()))apply(a);
        if(STATS.equals(key))analytics(value);
    }
    private static volatile boolean applied;
    static synchronized void analytics(boolean block){
        if(block&&applied)return;
        Context c=Margy.context();
        if(c==null)return;
        android.content.SharedPreferences prefs=c.getSharedPreferences(Margy.PREFS,0);
        try{
            Class<?> type=Class.forName("com.appsflyer.AppsFlyerLib");
            Object sdk=type.getMethod("getInstance").invoke(null);
            boolean stopped=(Boolean)type.getMethod("isStopped").invoke(sdk);
            if(block&&!stopped){
                type.getMethod("stop",boolean.class,Context.class).invoke(sdk,true,c);
                prefs.edit().putBoolean("rt_af_paused",true).apply();
            }else if(!block&&prefs.getBoolean("rt_af_paused",false)){
                type.getMethod("stop",boolean.class,Context.class).invoke(sdk,false,c);
                prefs.edit().remove("rt_af_paused").apply();
            }
        }catch(Exception|LinkageError ignored){}
        try{
            Class<?> log=Class.forName("com.bytedance.applog.AppLog");
            log.getMethod("setEventSenderEnable",boolean.class,String.class).invoke(null,!block,"RadonTok");
            applied=block;
        }catch(Exception|LinkageError ignored){applied=false;}
    }
    static void enter(Object fragment,Activity a){
        if(a!=null){messages.put(fragment,a); apply(a);}
    }
    static void leave(Object fragment){
        Activity a=messages.remove(fragment);
        if(a!=null)a.getWindow().getDecorView().post(()->{if(a.hasWindowFocus())apply(a);});
    }
    static void apply(Activity a){
        if(a==null||a.getWindow()==null)return;
        boolean secure=on(APP)||(on(CHAT)&&messages.containsValue(a));
        int flag=WindowManager.LayoutParams.FLAG_SECURE;
        boolean mine=Boolean.TRUE.equals(windows.get(a));
        if(secure&&(a.getWindow().getAttributes().flags&flag)==0){a.getWindow().addFlags(flag);mine=true;}
        if(!secure&&mine){a.getWindow().clearFlags(flag);mine=false;}
        windows.put(a,mine);
        if(android.os.Build.VERSION.SDK_INT>=33)a.setRecentsScreenshotEnabled(!(secure||AppLock.app()));
    }
}
