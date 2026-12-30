package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.widget.EditText;
import android.content.Intent;
import android.net.Uri;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

final class Release {
    static final String UPDATE_JSON_URL = "";
    static boolean configured() {
        return https(url());
    }

    private static long installedCode(Context context) throws android.content.pm.PackageManager.NameNotFoundException {
        android.content.pm.PackageInfo info=context.getPackageManager().getPackageInfo(context.getPackageName(),0);
        return android.os.Build.VERSION.SDK_INT>=28 ? info.getLongVersionCode() : info.versionCode;
    }
    private static final String KEY = "rt_update_json";
    private static final AtomicBoolean busy = new AtomicBoolean();
    private static String url() {
        return Margy.context().getSharedPreferences(Margy.PREFS,0).getString(KEY,UPDATE_JSON_URL);
    }
    static String urlLabel() { return url().isEmpty() ? "Указать HTTPS-ссылку" : Uri.parse(url()).getHost(); }
    private static boolean https(String s) {
        Uri u = Uri.parse(s);
        return "https".equals(u.getScheme()) && u.getHost()!=null && !u.getHost().isEmpty() && u.getUserInfo()==null;
    }
    static void edit(Activity a, Runnable done) {
        EditText input = new EditText(a);
        input.setSingleLine(true);
        input.setHint("https://raw.githubusercontent.com/…/update.json");
        input.setText(url());
        input.setSelectAllOnFocus(true);
        Skin skin = Skin.forSettings(a);
        input.setTextColor(skin.text);
        input.setHintTextColor((skin.text & 0xFFFFFF) | 0xAA000000);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        Panel editor = Panel.with(a, skin, "Адрес update.json").view(input);
        editor.primaryKeepOpen("Сохранить", () -> {
                String s=input.getText().toString().trim();
                if(!s.isEmpty()&&!https(s)){input.setError("Нужна HTTPS-ссылка");return;}
                a.getSharedPreferences(Margy.PREFS,0).edit().putString(KEY,s).apply();
                editor.dialog().dismiss();
                done.run();
            });
        editor.quiet(Text.CANCEL, null);
        editor.show();
    }
    static void check(Context context, boolean manual) {
        String source=url();
        if(!https(source))return;
        if(!manual && !Updater.remind(context))return;
        if(!busy.compareAndSet(false,true))return;
        Net.away("radon-update",()->{
            try {
                Net.Answer response = Net.fetch(source,null);
                if(response==null||response.body==null||response.body.length>131072)throw new Exception();
                JSONObject json = new JSONObject(new String(response.body,"UTF-8"));
                if(!source.equals(url()))return;
                if(json.getLong("versionCode")<=installedCode(context)){
                    if(manual)Screen.say(Text.UPDATE_NONE);
                    return;
                }
                String version=json.getString("versionName"), changes=json.getString("changelog");
                String target=json.getString("downloadUrl");
                if(!https(target))throw new Exception();
                Activity a=context instanceof Activity?(Activity)context:Watch.here();
                if(a!=null)a.runOnUiThread(()->{
                    if(a.isFinishing()||a.isDestroyed()||!source.equals(url()))return;
                    Uri uri=Uri.parse(target);
                    new ModDialog.Builder(a).setTitle("RadonTok "+version)
                        .setMessage(changes+"\n\n"+uri.getHost())
                        .setNegativeButton(Text.CANCEL,null)
                        .setPositiveButton("t.me".equals(uri.getHost())?"Перейти в ТГК":"Скачать",(d,w)->{
                            try {a.startActivity(new Intent(Intent.ACTION_VIEW,uri));}
                            catch(RuntimeException e){Screen.say(Text.NO_BROWSER);}
                        }).show();
                });
            }catch(Exception e){if(manual)Screen.say(Text.UPDATE_NO_ANSWER);}
            finally{busy.set(false);}
        });
    }
}
