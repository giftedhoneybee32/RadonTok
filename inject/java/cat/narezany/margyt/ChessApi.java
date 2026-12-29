package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.UUID;

final class ChessApi {
    static final Handler main=new Handler(Looper.getMainLooper());
    interface Reply { void done(JSONObject data,String failure); }

    static String name(){
        String name=Account.profileName();
        if(name==null||name.isEmpty())name=Account.profileHandle();
        return name==null?"":name;
    }

    private static synchronized String guest(Context ctx,String uid){
        SharedPreferences prefs=ctx.getSharedPreferences("margyt_chess",0);
        String key="guest_"+uid;
        String secret=prefs.getString(key,"");
        if(secret.length()!=64){
            secret=(UUID.randomUUID().toString()+UUID.randomUUID()).replace("-","");
            prefs.edit().putString(key,secret).apply();
        }
        return secret;
    }

    static JSONObject data(Object... pairs){
        JSONObject out=new JSONObject();
        try{
            for(int i=0;i<pairs.length;i+=2)out.put((String)pairs[i],pairs[i+1]);
        }catch(Exception e){throw new IllegalArgumentException(e);}
        return out;
    }

    static void send(Context ctx,String action,JSONObject args,Reply reply){
        String uid=Account.id();
        if(!Account.numeric(uid)){
            main.post(()->reply.done(null,"login"));
            return;
        }
        String token=Mine.token();
        JSONObject body=args==null?new JSONObject():args;
        try{
            body.put("uid",uid).put("action",action).put("token",token);
            if(token.isEmpty())body.put("guest",guest(ctx,uid));
            if(action.equals("invite")||action.equals("accept")||action.equals("search"))
                body.put("face",data("name",name(),"avatar",Account.profileAvatar()));
        }catch(Exception e){main.post(()->reply.done(null,"data"));return;}
        Net.away("chess",()->{
            try{
                Net.Said said=Net.talk(Badges.SERVER+"/chess",body.toString());
                JSONObject answer=new JSONObject(said.body);
                main.post(()->{
                    if(!uid.equals(Account.id()))reply.done(null,"login");
                    else if(said.ok())reply.done(answer,null);
                    else reply.done(null,answer.optString("error","network"));
                });
            }catch(Exception e){main.post(()->reply.done(null,"network"));}
        });
    }

    static void pending(SettingsActivity ctx,android.view.View entry){
        if(!Account.numeric(Account.id())||Mine.token().isEmpty())return;
        send(ctx,"list",null,(result,error)->{
            if(ctx.isDestroyed()||ctx.isFinishing()||result==null)return;
            JSONArray all=result.optJSONArray("games");
            if(all==null)return;
            for(int i=0;i<all.length();i++){
                JSONObject row=all.optJSONObject(i);
                if(row!=null&&"wait".equals(row.optString("state"))&&!row.optBoolean("outgoing")){
                    entry.setVisibility(android.view.View.VISIBLE);
                    return;
                }
            }
        });
    }
}
