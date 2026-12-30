import unittest
from test_memory_stability import JAVA, run_java


class ExitTest(unittest.TestCase):
    def test_android_exit_filters_and_consent(self):
        files = {
            'ExitReports.java': (JAVA / 'ExitReports.java').read_text(),
            'ExitTrace.java': (JAVA / 'ExitTrace.java').read_text(),
            'android/os/Build.java': 'package android.os; public class Build {public static class VERSION {public static int SDK_INT=30;}}',
            'android/os/Process.java': 'package android.os; public class Process {public static int myPid(){return 42;}}',
            'android/content/Context.java': '''
package android.content;
public class Context {
    public static final String ACTIVITY_SERVICE="activity";
    public SharedPreferences p=new SharedPreferences();
    public Object getSystemService(String service){return new android.app.ActivityManager();}
    public String getPackageName(){return "user.app";}
    public SharedPreferences getSharedPreferences(String store,int mode){return p;}
}
''',
            'android/content/SharedPreferences.java': '''
package android.content;
public class SharedPreferences {
    java.util.Map<String,Object> values=new java.util.HashMap<>();
    public SharedPreferences edit(){return this;}
    public SharedPreferences clear(){values.clear();return this;}
    public void apply(){}
    public boolean getBoolean(String k,boolean v){return (boolean)values.getOrDefault(k,v);}
    public int getInt(String k,int v){return (int)values.getOrDefault(k,v);}
    public long getLong(String k,long v){return (long)values.getOrDefault(k,v);}
    public String getString(String k,String v){return (String)values.getOrDefault(k,v);}
    public SharedPreferences putBoolean(String k,boolean v){values.put(k,v);return this;}
    public SharedPreferences putInt(String k,int v){values.put(k,v);return this;}
    public SharedPreferences putLong(String k,long v){values.put(k,v);return this;}
    public SharedPreferences putString(String k,String v){values.put(k,v);return this;}
}
''',
            'android/app/ActivityManager.java': '''
package android.app;
public class ActivityManager {
    public static int queries;
    public static ApplicationExitInfo event = new ApplicationExitInfo();
    public java.util.List<ApplicationExitInfo> getHistoricalProcessExitReasons(String pkg,int pid,int n){
        queries++;
        return java.util.Collections.singletonList(event);
    }
}
''',
            'android/app/ApplicationExitInfo.java': '''
package android.app;
public class ApplicationExitInfo {
    public static final int REASON_CRASH=4,REASON_CRASH_NATIVE=5,REASON_ANR=6,REASON_LOW_MEMORY=3;
    public int reason=6,pid=8;
    public String process="user.app";
    public long at=1000;
    public int getReason(){return reason;}
    public long getTimestamp(){return at;}
    public int getPid(){return pid;}
    public String getProcessName(){return process;}
    public int getImportance(){return 100;}
    public long getPss(){return 1024;}
    public long getRss(){return 2048;}
    public java.io.InputStream getTraceInputStream(){return new java.io.ByteArrayInputStream("\\"main\\" prio=5 tid=1 Blocked\\n  at frozen.Here(X)\\n\\n".getBytes());}
}
''',
            'org/json/JSONObject.java': '''
package org.json;
public class JSONObject {
    StringBuilder content=new StringBuilder();
    public JSONObject put(String k,Object v){all.put(k,v);content.append(k).append(v);return this;}
    public String toString(){return content.toString();}
    java.util.Map<String,Object> all=new java.util.HashMap<>();
    public String getString(String k){return String.valueOf(all.get(k));}
}
''',
            'ExitHarness.java': '''
package cat.narezany.margyt;
import android.content.Context;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.os.Build;
class Margy {static String PREFS="settings";}
class Version {static boolean ART=true; static String MOD="2.6", TIKTOK="47.9.3";}
class Badges {static String KEY="badge";}
class Dim {static String KEY_ON="dim";}
class CommentStyle {static String KEY="comments";}
class Md3 {static String KEY_PROFILE="profile",KEY_FEED="feed",KEY_INBOX="inbox";}
class CrashReports {
    static boolean allow=true, recorded;
    static String last;
    static int sent;
    static void discardExtra(){}
    static boolean enabled(Context app){return allow;}
    static boolean recorded(String id){return recorded;}
    static void keep(String id,org.json.JSONObject body,String trace){
        if(!trace.contains("frozen.Here")&&trace.startsWith("ANR"))throw new AssertionError(trace);
        last=body.toString();
        sent++;
    }
}
class ExitHarness {
    static Context app=new Context();
    static void previous(){
        app.p.putString("session","aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa").putInt("pid",8).putLong("since",50);
    }
    static void expect(boolean accepted)throws Exception {
        previous();
        int old=CrashReports.sent;
        ExitReports.collect(app);
        ExitReports.collect(app);
        if(CrashReports.sent!=old+(accepted?1:0))throw new AssertionError("count "+old);
    }
    public static void main(String[] args)throws Exception {
        ExitReports.collect(app);
        if(ActivityManager.queries!=0)throw new AssertionError();
        ExitReports.set(app,true);
        ExitReports.collect(app);
        if(ActivityManager.queries!=0)throw new AssertionError();
        ApplicationExitInfo e=ActivityManager.event;
        Build.VERSION.SDK_INT=29;expect(false);
        Build.VERSION.SDK_INT=30;
        CrashReports.allow=false;expect(false);CrashReports.allow=true;
        CrashReports.recorded=true;expect(false);CrashReports.recorded=false;
        if(ActivityManager.queries!=0)throw new AssertionError();
        e.process="user.app:other";expect(false);e.process="user.app";
        e.pid=7;expect(false);e.pid=8;
        e.at=49;expect(false);e.at=1000;
        e.reason=10;expect(false);
        String[] names={"LowMemoryKill","JavaCrashWithoutStack","NativeCrash","ANR"};
        for(int i=0;i<4;i++){
            e.reason=i+3;expect(true);
            if(!CrashReports.last.contains(names[i])||CrashReports.last.contains(e.process))throw new AssertionError();
        }
        ExitReports.set(app,false);expect(false);
    }
}
'''
        }
        run_java(files, 'ExitHarness')
