package cat.narezany.margyt;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.InputStream;

import java.util.Random;
import org.json.JSONArray;
import org.json.JSONObject;
import static cat.narezany.margyt.ChessApi.data;

final class ChessRoom extends Dialog {
    static final String TITLE=Text.pick("Шахматы","Шахи","Chess");
    static final String NOTE=Text.pick("Подбор по Эло, друзья и боты","Підбір за Ело, друзі та боти","Ranked games, friends and bots");
    static final String INVITE=Text.pick("Приглашение в шахматы","Запрошення до гри в шахи","Chess invitation");
    private static final String[] NAMES={"Тилкайо","Прошаренный Тилкайо","Миттенс"};
    private static final int[] ELO={1,300,1000};
    private static final String[] FILES={"tilcayo_run.png","tilcayo_run_crown.png","chess_mittens.webp"};
    private static final int FULL=-1,AUTO=-2;
    private final SettingsActivity ctx;
    private final boolean margy=Design.margy();
    private LinearLayout shell;
    private InkHead top;
    private final int page,card,ink,muted,accent,tint,onPrimary,onTint;
    private final SharedPreferences prefs;
    private final String saveKey;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final Bitmap[] bots=new Bitmap[3];
    private final LinearLayout root;
    private final ScrollView scroll;
    private final TextView message;
    private final Runnable poll=this::refresh;
    private LinearLayout list,control;
    private int serial,generation,screen,level=-1,color=1;
    private boolean loading,prompt,thinking;
    private Thread engine;
    private String match="",state="",signature="";
    private JSONObject peer,profile,current,rated;
    private Bitmap badge;
    private String ticket="";
    private boolean cancelPending;
    private TextView points,outsiders,hint,range,findButton,clock;
    private android.widget.ProgressBar meter;
    private final Runnable ticker=this::tick;
    private long deadline;
    private ChessRules.Game game;
    private ChessBoard board;
    private TextView status,ownScore,peerScore;

    private static boolean showing;
    private static java.lang.ref.WeakReference<ChessRoom> last=new java.lang.ref.WeakReference<>(null);

    static void open(SettingsActivity activity){
        if(activity.isFinishing()||activity.isDestroyed())return;
        ChessRoom made=new ChessRoom(activity);
        last=new java.lang.ref.WeakReference<>(made);
        showing=true;
        int before=activity.getRequestedOrientation();
        activity.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED);
        made.setOnDismissListener(gone->{
            if(activity.isChangingConfigurations())return;
            showing=false;
            if(!activity.isDestroyed())activity.setRequestedOrientation(before);
        });
        made.show();
    }

    static void closing(SettingsActivity activity){
        ChessRoom old=last.get();
        if(old!=null&&showing&&activity.isChangingConfigurations())try{old.dismiss();}catch(RuntimeException gone){Diary.detail("chess: "+gone);}
    }

    private void resume(int bot){
        String saved=prefs.getString(saveKey,"");
        if(saved.startsWith(bot+":"))startBot(bot,saved.substring(2));
    }

    static void turned(SettingsActivity activity){
        if(!showing)return;
        ChessRoom old=last.get();
        int screen=old==null?0:old.screen,level=old==null?-1:old.level;
        activity.getWindow().getDecorView().post(()->{
            open(activity);
            ChessRoom now=last.get();
            if(now!=null&&screen==2&&level>=0)now.resume(level);
        });
    }

    private ChessRoom(SettingsActivity activity){
        super(activity,android.R.style.Theme_Material_Light_NoActionBar);
        ctx=activity;
        setOwnerActivity(ctx);
        Skin skin=Skin.forSettings(ctx);
        boolean dark=skin.dark();
        page=skin.page;
        card=skin.card;
        int customInk=AppearanceColors.get(AppearanceColors.TEXT);
        int customMuted=AppearanceColors.get(AppearanceColors.SECONDARY_TEXT);
        ink=customInk!=0?customInk:Design.m3OnSurface(skin);
        muted=customMuted!=0?customMuted:Design.m3OnSurfaceVariant(skin);
        accent=Design.m3Primary(skin);
        onPrimary=Design.m3OnPrimary(skin);
        tint=margy?Ink.body():Design.m3TonalContainer(skin);
        onTint=Design.m3OnTonalContainer(skin);
        prefs=ctx.getSharedPreferences("margyt_chess",0);
        saveKey="bot_"+Account.id();
        scroll=new ScrollView(ctx);
        scroll.setBackgroundColor(page);
        scroll.setFillViewport(true);
        FrameLayout holder=new FrameLayout(ctx){
            @Override protected void onMeasure(int w,int h){
                super.onMeasure(MeasureSpec.makeMeasureSpec(Math.min(MeasureSpec.getSize(w),dp(560)),MeasureSpec.EXACTLY),h);
            }
        };
        root=column();
        if(margy){
            root.setPadding(dp(14),0,dp(14),dp(32));
            root.setClipToPadding(false);
            root.setClipChildren(false);
            shell=column();
            shell.setClipChildren(false);
            shell.addView(root,new LinearLayout.LayoutParams(FULL,AUTO));
            holder.setClipChildren(false);
            holder.addView(shell,new FrameLayout.LayoutParams(FULL,AUTO));
        }else{
            root.setPadding(dp(16),dp(12),dp(16),dp(32));
            holder.addView(root,new FrameLayout.LayoutParams(FULL,AUTO));
        }
        scroll.addView(holder,new FrameLayout.LayoutParams(FULL,AUTO,Gravity.CENTER_HORIZONTAL));
        setContentView(scroll);
        if(margy)Design.own(scroll);
        Window window=getWindow();
        window.setStatusBarColor(margy?android.os.Build.VERSION.SDK_INT>=30?0:Ink.body():page);
        window.setNavigationBarColor(page);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if(margy)Ink.bars(window);
        else if(!dark)window.getDecorView().setSystemUiVisibility(0x2000|0x10);
        if(android.os.Build.VERSION.SDK_INT>=30){
            window.setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((v,ins)->{
                android.graphics.Insets edges=ins.getInsets(android.view.WindowInsets.Type.systemBars()|
                        android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());
                v.setPadding(edges.left,margy?0:edges.top,edges.right,edges.bottom);
                return ins;
            });
        }
        message=text("",margy?15:14,margy?Ink.onPage():accent,false);
        message.setPadding(dp(6),dp(8),dp(6),dp(8));
        try(InputStream in=ctx.getAssets().open("margyt/chess_player.png")){
            badge=BitmapFactory.decodeStream(in);
        }catch(Exception e){Diary.note("chess badge");}
        for(int i=0;i<3;i++){
            try(InputStream in=ctx.getAssets().open("margyt/"+FILES[i])){
                bots[i]=BitmapFactory.decodeStream(in);
            }catch(Exception e){Diary.note("chess image "+i);}
        }
    }

    @Override protected void onStart(){
        super.onStart();
        getWindow().setLayout(FULL,FULL);
        home();
    }

    @Override protected void onStop(){
        if(!ticket.isEmpty()){
            ChessApi.send(ctx,"leave",data("ticket",ticket),(reply,error)->{});
            ticket="";
        }
        stopWork();
        super.onStop();
    }

    @Override public void onBackPressed(){
        if(prompt&&screen==2){update();if(level>=0&&color!=game.board.side)think();return;}
        if(screen==4){cancelSearch();return;}
        if(screen==0)dismiss();else home();
    }

    private void stopWork(){
        generation++;
        timer.removeCallbacksAndMessages(null);
        if(engine!=null)engine.interrupt();
        engine=null;thinking=false;loading=false;prompt=false;
    }

    private int dp(float v){return Math.round(v*ctx.getResources().getDisplayMetrics().density);}
    private LinearLayout line(){
        LinearLayout l=new LinearLayout(ctx);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private LinearLayout column(){
        LinearLayout l=new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView text(String words,int size,int color,boolean bold){
        TextView t=new TextView(ctx);
        t.setText(words);t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    private GradientDrawable shape(int color,int top,int bottom){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);
        float a=dp(top),b=dp(bottom);
        g.setCornerRadii(new float[]{a,a,a,a,b,b,b,b});
        return g;
    }

    private TextView quiet(String words,int size){
        return text(words,size,margy?Ink.onPageDim():muted,false);
    }

    private LinearLayout pool(){
        return margy?new Expressive.Group(ctx,card,0):column();
    }

    private void tap(View v,int bg,int top,int bottom,Runnable action){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf((ink&0xffffff)|0x26000000),shape(bg,top,bottom),shape(-1,top,bottom)));
        Motion.touch(v);
        v.setOnClickListener(clicked->action.run());
    }

    private ImageView symbol(String icon,int color){
        ImageView v=new ImageView(ctx);
        v.setImageDrawable(margy?Ink.glyph(ctx,icon,color):SettingsGlyph.make(icon,color));
        return v;
    }

    private void put(LinearLayout parent,View view,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(FULL,AUTO);
        lp.topMargin=dp(gap);
        parent.addView(view,lp);
    }

    private void begin(int where){
        stopWork();
        int prior=screen;
        screen=where;
        if(prior!=where)Motion.enter(root,where==0?-1f:1f);
        signature="";
        root.removeAllViews();
        if(margy){
            TextView title=text(TITLE,30,Ink.milk(),true);
            Ink.head(title,30);
            title.setPadding(dp(6),0,0,0);
            ImageView reload=null;
            if(where==0){
                reload=symbol("sync",Ink.milk());
                reload.setPadding(dp(12),dp(12),dp(12),dp(12));
                reload.setContentDescription("Обновить партии");
                reload.setOnClickListener(v->refresh());
                Motion.touch(reload);
            }
            crown(title,reload);
            root.addView(new View(ctx),new LinearLayout.LayoutParams(1,1));
            note("");
            root.addView(message);
            scroll.scrollTo(0,0);
            return;
        }
        LinearLayout head=line();
        ImageView back=symbol("arrow_back",ink);
        back.setPadding(dp(10),dp(10),dp(10),dp(10));
        back.setContentDescription("Назад");
        tap(back,0,24,24,this::onBackPressed);
        head.addView(back,dp(46),dp(46));
        TextView title=text(TITLE,23,ink,true);
        title.setPadding(dp(8),0,0,0);
        head.addView(title,new LinearLayout.LayoutParams(0,AUTO,1));
        if(where==0){
            ImageView reload=symbol("refresh",accent);
            reload.setPadding(dp(11),dp(11),dp(11),dp(11));
            reload.setContentDescription("Обновить партии");
            tap(reload,0,24,24,this::refresh);
            head.addView(reload,dp(46),dp(46));
        }
        root.addView(head);
        note("");
        root.addView(message);
        scroll.scrollTo(0,0);
    }

    private void crown(View middle,View end){
        float before=top==null?0f:top.tall();
        if(top!=null)shell.removeView(top);
        int status=0;
        if(android.os.Build.VERSION.SDK_INT>=30){
            int id=ctx.getResources().getIdentifier("status_bar_height","dimen","android");
            status=id>0?ctx.getResources().getDimensionPixelSize(id):dp(28);
        }
        top=new InkHead(ctx,status,26,26);
        LinearLayout bar=line();
        bar.setPadding(dp(8),dp(4),dp(12),0);
        ImageView back=symbol("arrow_back",Ink.milk());
        back.setPadding(dp(11),dp(11),dp(11),dp(11));
        back.setContentDescription("Назад");
        back.setOnClickListener(v->onBackPressed());
        Motion.touch(back);
        bar.addView(back,dp(48),dp(48));
        bar.addView(middle,new LinearLayout.LayoutParams(0,AUTO,1));
        if(end!=null){
            if(end instanceof ImageView)bar.addView(end,dp(48),dp(48));
            else bar.addView(end,new LinearLayout.LayoutParams(AUTO,AUTO));
        }
        top.inside().addView(bar,new LinearLayout.LayoutParams(FULL,dp(60)));
        shell.addView(top,0);
        top.from(before);
    }

    private void note(String s){
        message.setText(s);
        message.setVisibility(s.isEmpty()?View.GONE:View.VISIBLE);
    }

    private void label(String s){
        TextView t=text(s,15,margy?Ink.onPage():accent,true);
        if(margy)Ink.head(t,26);
        t.setPadding(dp(margy?10:6),dp(22),0,dp(10));
        root.addView(t);
    }

    private View avatar(String url,String who,int bot){
        if(bot<0&&(url==null||!url.startsWith("https://"))){
            TextView initial=text(who.isEmpty()?"?":who.substring(0,who.offsetByCodePoints(0,1)),19,ink,true);
            initial.setGravity(Gravity.CENTER);
            return initial;
        }
        ImageView image=new ImageView(ctx);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setBackground(null);
        image.setClipToOutline(false);
        if(bot>=0)image.setImageBitmap(bots[bot]);
        else {
            image.setOutlineProvider(new android.view.ViewOutlineProvider(){
                @Override public void getOutline(View view,android.graphics.Outline outline){
                    outline.setOval(0,0,view.getWidth(),view.getHeight());
                }
            });
            image.setClipToOutline(true);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImageDrawable(SettingsGlyph.make("group",muted));
            FriendAvatars.bind(image,url);
        }
        return image;
    }

    private LinearLayout row(View image,String name,String subtitle,String action){
        LinearLayout r=line();
        r.setPadding(dp(14),dp(12),dp(14),dp(12));
        r.addView(image,dp(50),dp(50));
        LinearLayout words=column();
        words.setPadding(dp(12),0,dp(6),0);
        TextView title=text(name,16,ink,true);
        if(margy)Ink.name(title);
        title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title);
        if(!subtitle.isEmpty())put(words,text(subtitle,13,muted,false),4);
        r.addView(words,new LinearLayout.LayoutParams(0,AUTO,1));
        if(action.equals(">")||action.equals("play"))r.addView(symbol(action.equals(">")?"arrow_forward":"play_arrow",action.equals(">")?ink:accent),dp(23),dp(23));
        else if(!action.isEmpty())r.addView(text(action,14,accent,true));
        return r;
    }

    private void button(LinearLayout parent,String words,boolean primary,Runnable action){
        TextView t=text(words,margy?16:14,primary?onPrimary:margy&&words.equals("Сдаться")?Ink.HOT:onTint,true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(margy?54:50));t.setPadding(dp(7),dp(8),dp(7),dp(8));
        tap(t,primary?accent:tint,28,28,action);
        share(parent,t);
    }

    private void share(LinearLayout parent,View child){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,AUTO,1);
        if(parent.getChildCount()>0)lp.leftMargin=dp(9);
        parent.addView(child,lp);
    }

    private LinearLayout actions(LinearLayout parent){
        LinearLayout r=line();
        put(parent,r,16);
        return r;
    }

    private ImageView medal(){
        ImageView v=new ImageView(ctx);
        v.setImageBitmap(badge);
        v.setContentDescription("Шахматист");
        return v;
    }

    private void crownCard(){
        points=text("",84,Ink.milk(),true);
        points.setGravity(Gravity.CENTER);
        outsiders=text("",14,Ink.dim(),false);
        outsiders.setGravity(Gravity.CENTER);
        hint=text("",15,Ink.dim(),false);
        hint.setGravity(Gravity.CENTER);
        LinearLayout body=column();
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(20),0,dp(20),0);
        body.addView(points,new LinearLayout.LayoutParams(FULL,AUTO));
        body.addView(hint,new LinearLayout.LayoutParams(FULL,AUTO));
        put(body,outsiders,2);
        meter=new android.widget.ProgressBar(ctx,null,android.R.attr.progressBarStyleHorizontal);
        meter.setProgressTintList(ColorStateList.valueOf(Ink.rim()));
        meter.setProgressBackgroundTintList(ColorStateList.valueOf(Ink.wire()));
        LinearLayout.LayoutParams wire=new LinearLayout.LayoutParams(dp(220),dp(14));
        wire.topMargin=dp(6);
        body.addView(meter,wire);
        body.setOnClickListener(v->details());
        top.inside().addView(body,new LinearLayout.LayoutParams(FULL,AUTO));
        LinearLayout buttons=line();
        LinearLayout.LayoutParams where=new LinearLayout.LayoutParams(FULL,AUTO);
        where.setMargins(dp(56),dp(14),dp(56),0);
        top.inside().addView(buttons,where);
        button(buttons,"Найти соперника",true,this::search);
        findButton=(TextView)buttons.getChildAt(0);
        displayProfile();
    }

    private void crownProfile(){
        boolean known=profile!=null;
        int elo=known?profile.optInt("elo"):0,goal=known?profile.optInt("goal",1000):1000;
        points.setText(known?GiftSheets.number(elo):"На рейтинг");
        Ink.head(points,known?84:44);
        boolean guest=!known&&Mine.token().isEmpty();
        boolean got=known&&profile.optBoolean("badge");
        hint.setText(!known?guest?"Для подбора подтвердите аккаунт":"Загружаем рейтинг…":got?"Эло, значок «Шахматист» ваш":"Эло, до «Шахматиста» ещё "+(goal-elo));
        outsiders.setText("");
        outsiders.setVisibility(View.GONE);
        meter.setVisibility(known&&!got?View.VISIBLE:View.GONE);
        meter.setMax(goal);
        meter.setProgress(Math.min(goal,elo));
    }

    private void ratingCard(){
        if(margy){crownCard();return;}
        LinearLayout box=line();
        box.setPadding(dp(18),dp(15),dp(18),dp(15));
        LinearLayout body=column();
        points=text("Рейтинг",27,onTint,true);
        body.addView(points);
        outsiders=text("",14,onTint,false);
        put(body,outsiders,3);
        meter=new android.widget.ProgressBar(ctx,null,android.R.attr.progressBarStyleHorizontal);
        meter.setProgressTintList(ColorStateList.valueOf(onTint));
        meter.setProgressBackgroundTintList(ColorStateList.valueOf((onTint&0xffffff)|0x33000000));
        put(body,meter,6);
        hint=text("",13,onTint,false);
        put(body,hint,3);
        body.setPadding(0,0,dp(12),0);
        box.addView(body,new LinearLayout.LayoutParams(0,AUTO,1));
        box.addView(medal(),dp(50),dp(50));
        tap(box,tint,26,26,this::details);
        put(root,box,12);
        LinearLayout buttons=line();
        put(root,buttons,10);
        button(buttons,"Найти соперника · 3 мин на ход",true,this::search);
        findButton=(TextView)buttons.getChildAt(0);
        displayProfile();
    }

    private void displayProfile(){
        if(margy){crownProfile();return;}
        if(profile==null){
            boolean guest=Mine.token().isEmpty();
            points.setText("Рейтинговая игра");
            outsiders.setText(guest?"Для подбора подтвердите аккаунт":"Загружаем рейтинг…");
            hint.setText("«Шахматист» за 1000 Эло");
            meter.setVisibility(View.GONE);
            return;
        }
        int elo=profile.optInt("elo"),goal=profile.optInt("goal",1000);
        points.setText(elo+" Эло");
        outsiders.setText("Аутсайдер · "+profile.optInt("outsiders"));
        meter.setVisibility(View.VISIBLE);
        meter.setMax(goal);
        meter.setProgress(Math.min(goal,elo));
        hint.setText(profile.optBoolean("badge")?"Значок «Шахматист» получен":"До «Шахматиста» ещё "+(goal-elo)+" Эло");
    }

    private void details(){
        begin(5);
        LinearLayout top=row(medal(),"Шахматист",profile!=null&&profile.optBoolean("badge")?"Значок получен":"Наберите 1000 Эло в подборе","");
        top.setBackground(shape(card,23,23));
        put(root,top,14);
        if(profile!=null){
            label("Ваши партии");
            paragraph(profile.optInt("elo")+" Эло  ·  Рекорд "+profile.optInt("peak")+"\nПобеды "+profile.optInt("wins")+"  ·  Ничьи "+profile.optInt("draws")+"  ·  Поражения "+profile.optInt("losses")+"\nАутсайдер · "+profile.optInt("outsiders"));
        }
        label("Как меняется рейтинг");
        paragraph("В начале у вас 100 Эло. Рейтинг меняют только партии через подбор. С друзьями и ботами можно тренироваться без риска.\n\nПри равном рейтинге за победу вы получите 16 Эло, за поражение потеряете 16. Чем сильнее соперник, тем больше даст победа и тем меньше снимет поражение. При ничьей игрок с меньшим рейтингом может получить несколько очков.\n\nЕсли вы проиграли сопернику с более высоким Эло, получите отметку «Аутсайдер». Она ведёт отдельный счёт таких партий.\n\nЗа 1000 Эло вы получите значок «Шахматист». Он останется у вас и после снижения рейтинга.");
        button(actions(root),"К партиям",false,this::home);
    }

    private void paragraph(String content){
        TextView t=text(content,15,ink,false);
        t.setBackground(shape(card,22,22));
        t.setPadding(dp(16),dp(14),dp(16),dp(14));
        t.setLineSpacing(0,1.15f);
        root.addView(t);
    }

    private void search(){
        if(!Account.numeric(Account.id())){note("Войдите в TikTok для игры по рейтингу");return;}
        if(Mine.token().isEmpty()){verify();return;}
        if(current!=null){enter(current);return;}
        begin(4);
        ticket=java.util.UUID.randomUUID().toString().replace("-","");
        LinearLayout box=line();
        box.setPadding(dp(18),dp(18),dp(18),dp(18));
        box.setBackground(shape(tint,26,26));
        box.addView(ChessBoard.icon(ctx,ChessRules.N),dp(56),dp(56));
        LinearLayout body=column();
        body.setPadding(dp(14),0,0,0);
        body.addView(text("Ищем соперника…",17,onTint,true));
        range=text("Подключаемся…",14,onTint,false);
        put(body,range,6);
        box.addView(body,new LinearLayout.LayoutParams(0,AUTO,1));
        put(root,box,14);
        button(actions(root),"Отменить поиск",false,this::cancelSearch);
        label("Рейтинговая партия");
        paragraph("Сначала ищем игроков с близким Эло. Каждые 10 секунд диапазон расширяется. Оставайтесь на этом экране.\n\nНа каждый ход есть 3 минуты. Если время закончится, сервер засчитает поражение.");
        request("search",data("ticket",ticket));
    }

    private void cancelSearch(){
        if(ticket.isEmpty())return;
        if(loading){cancelPending=true;note("Отменяем поиск…");return;}
        request("leave",data("ticket",ticket));
    }

    private static String time(int seconds){
        return seconds/60+":"+(seconds%60<10?"0":"")+seconds%60;
    }

    private static String signed(int value){
        return value>0?"+"+value:String.valueOf(value);
    }

    private void tick(){
        timer.removeCallbacks(ticker);
        if(screen!=2||rated==null||!state.equals("play")||clock==null)return;
        long left=deadline-android.os.SystemClock.elapsedRealtime();
        clock.setText(time((int)Math.max(0,(left+999)/1000)));
        if(left>0)timer.postDelayed(ticker,Math.min(1000,left));
        else if(!loading)schedule();
    }

    private void resultCard(){
        LinearLayout box=column();
        box.setPadding(dp(16),dp(13),dp(16),dp(13));
        box.setBackground(shape(tint,22,22));
        box.addView(text(rated.optInt("after")+" Эло   "+signed(rated.optInt("delta")),18,onTint,true));
        if(rated.optBoolean("outsider"))put(box,text("Аутсайдер +1 · Соперник сильнее",14,onTint,false),5);
        if(rated.optBoolean("awarded")){
            LinearLayout gift=line();
            gift.addView(medal(),dp(38),dp(38));
            gift.addView(text("  Получен значок «Шахматист»",14,onTint,true),new LinearLayout.LayoutParams(0,AUTO,1));
            put(box,gift,8);
        }
        put(control,box,8);
    }

    private void home(){
        begin(0);
        level=-1;match="";game=null;rated=null;clock=null;
        current=null;cancelPending=false;ticket="";
        ratingCard();
        LinearLayout human=row(ChessBoard.icon(ctx,ChessRules.N),"Партия с другом","По нику · Без рейтинга",">");
        if(margy){
            LinearLayout alone=pool();
            alone.addView(human);
            human.setOnClickListener(v->find());
            put(root,alone,16);
        }else{
        tap(human,card,23,23,this::find);
        put(root,human,12);
        }
        label("Против бота");
        LinearLayout crowd=pool();
        if(margy)root.addView(crowd,new LinearLayout.LayoutParams(FULL,AUTO));
        String saved=prefs.getString(saveKey,"");
        for(int i=0;i<3;i++){
            final int index=i;
            boolean resume=saved.startsWith(i+":");
            LinearLayout bot=row(avatar(null,"",i),NAMES[i],ELO[i]+" Эло"+(resume?" · Продолжить":""),"play");
            if(margy){
                crowd.addView(bot);
                bot.setOnClickListener(v->startBot(index,resume?saved.substring(2):""));
                continue;
            }
            tap(bot,card,i==0?23:7,i==2?23:7,()->startBot(index,resume?saved.substring(2):""));
            put(root,bot,3);
        }
        label("Мои партии");
        list=column();root.addView(list);
        if(!Account.numeric(Account.id()))list.addView(quiet("Войдите в TikTok для игры с друзьями",14));
        else {
            if(Mine.token().isEmpty()){
                list.addView(quiet("Можно пригласить друга как гость. Для входящих приглашений подтвердите аккаунт в MargyT.",14));
                button(actions(list),"Подтвердить аккаунт",false,this::verify);
                list=column();root.addView(list);
            }
            list.addView(quiet("Загрузка…",14));
        }
        if(Account.numeric(Account.id()))timer.postDelayed(poll,260);
    }

    private void verify(){
        dismiss();
        ctx.chessProof();
    }

    private static String name(JSONObject person){
        String n=person==null?"":person.optString("name");
        return person!=null&&person.optBoolean("guest")?"Гость":n.isEmpty()?"Игрок":n;
    }

    private void games(JSONArray games){
        if(games==null||games.toString().equals(signature))return;
        signature=games.toString();
        current=null;
        list.removeAllViews();
        if(games.length()==0){
            TextView empty=quiet("Здесь появятся приглашения и ваши партии",14);
            empty.setPadding(dp(6),dp(4),dp(6),dp(8));list.addView(empty);
        }
        LinearLayout crowd=pool();
        if(margy&&games.length()>0)list.addView(crowd,new LinearLayout.LayoutParams(FULL,AUTO));
        for(int i=0;i<games.length();i++){
            JSONObject g=games.optJSONObject(i);
            if(g==null)continue;
            JSONObject player=g.optJSONObject("peer");
            String phase=g.optString("state");
            boolean wait=phase.equals("wait"),sent=g.optBoolean("outgoing");
            boolean white=g.optBoolean("white");
            String sub=wait?(sent?"Ждём ответа":"Приглашает сыграть"):
                    phase.equals("play")?((g.optInt("ply")%2==0)==white?"Ваш ход":"Ход соперника"):result(phase,white);
            String nm=name(player);
            if(g.optBoolean("ranked")){
                nm+=" · "+g.optInt("peer_elo")+" Эло";
                sub="Рейтинг · "+sub+(g.has("delta")?" · "+signed(g.optInt("delta")):"");
                if(g.optBoolean("outsider"))sub+=" · Аутсайдер";
                if(phase.equals("play"))current=g;
            }
            LinearLayout r=row(avatar(player.optString("avatar"),nm,-1),nm,sub,wait&&!sent?"Ответить":">");
            if(margy){
                crowd.addView(r);
                r.setOnClickListener(v->enter(g));
                continue;
            }
            tap(r,card,i==0?23:7,i==games.length()-1?23:7,()->enter(g));
            put(list,r,3);
        }
        findButton.setText(margy?current==null?"Найти соперника":"Продолжить партию":current==null?"Найти соперника · 3 мин на ход":"Продолжить рейтинговую партию");
    }

    private void find(){
        if(!Account.numeric(Account.id())){note("Войдите в TikTok, чтобы пригласить друга");return;}
        begin(1);
        label("Партия с другом");
        EditText query=new EditText(ctx);
        query.setHighlightColor(tint);query.setSingleLine(true);query.setTextSize(16);query.setTextColor(ink);
        query.setHint("@ник в TikTok");query.setHintTextColor(muted);
        query.setBackground(shape(card,20,20));query.setPadding(dp(17),dp(14),dp(17),dp(14));
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        query.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        root.addView(query,FULL,dp(56));
        LinearLayout area=column();
        int epoch=generation;
        Runnable search=()->{
            String q=query.getText().toString().trim().replaceFirst("^@","");
            if(loading)return;
            if(!q.matches("[a-zA-Z0-9._]{1,32}")){note("Введите ник в TikTok");return;}
            loading=true;area.removeAllViews();note("Ищу игрока…");
            Presents.who(q,(who,error)->{
                if(epoch!=generation)return;
                loading=false;note("");
                if(who==null){note("Игрок не найден. Проверьте ник или повторите поиск");return;}
                if(who.uid.equals(Account.id())){note("Это ваш профиль");return;}
                String nick=who.nickname.isEmpty()?who.username:who.nickname;
                LinearLayout found=row(avatar(who.avatar,nick,-1),nick,"@"+who.username,"Пригласить");
                tap(found,card,23,23,()->{
                    if(!q.equals(query.getText().toString().trim().replaceFirst("^@",""))){area.removeAllViews();note("Снова нажмите «Найти игрока»");return;}
                    request("invite",data("to",who.uid,"peer",data("name",nick,"avatar",who.avatar)));
                });
                put(area,found,18);
            });
        };
        button(actions(root),"Найти игрока",true,search);
        query.setOnEditorActionListener((v,id,event)->{search.run();return true;});
        root.addView(area);
        TextView hint=quiet("Приглашение действует сутки. Принять его можно в шахматах MargyT."+
                (Mine.token().isEmpty()?" До подтверждения аккаунта вы играете как гость.":""),14);
        hint.setPadding(dp(6),0,dp(6),0);
        put(root,hint,18);
    }

    private void enter(JSONObject data){
        ticket="";cancelPending=false;
        begin(3);
        match=data.optString("id");level=-1;
        peer=data.optJSONObject("peer");
        color=data.optBoolean("white")?1:-1;
        state=data.optString("state");
        if(!state.equals("wait")){
            if(data.has("moves"))sync(data);
            else {note("Загрузка партии…");refresh();}
            return;
        }
        boolean sent=data.optBoolean("outgoing");
        label(sent?"Приглашение отправлено":"Приглашение");
        LinearLayout info=row(avatar(peer.optString("avatar"),name(peer),-1),name(peer),
                sent?"Ждём ответа · 24 часа":(color==1?"Вы играете белыми":"Вы играете чёрными"),"");
        info.setBackground(shape(card,23,23));root.addView(info);
        LinearLayout buttons=actions(root);
        button(buttons,sent?"Отозвать":"Отклонить",false,()->request("close",data("id",match)));
        if(!sent)button(buttons,"Принять",true,()->request("accept",data("id",match)));
        schedule();
    }

    private void schedule(){
        timer.removeCallbacks(poll);
        if(screen==1||screen==5||level>=0||screen==2&&!state.equals("play"))return;
        timer.postDelayed(poll,screen==0?7500:screen==4?2000:2500);
    }

    private void refresh(){
        if(ctx.isDestroyed()||ctx.isFinishing())return;
        if(loading||(prompt&&rated==null)||!isShowing()||!getWindow().getDecorView().hasWindowFocus()){schedule();return;}
        if(screen==0)request("list",null);
        else if(screen==4)request(cancelPending?"leave":"pulse",data("ticket",ticket));
        else if(!match.isEmpty())request("get",data("id",match));
    }

    private void request(String action,JSONObject args){
        if(!saveKey.equals("bot_"+Account.id())){dismiss();return;}
        boolean background=action.equals("get")||action.equals("list");
        if(loading&&!background)return;
        int epoch=generation;
        int requestId=++serial;
        if(!background){loading=true;if(screen!=4&&!action.equals("move"))note("Отправка…");}
        timer.removeCallbacks(poll);
        ChessApi.send(ctx,action,args,(response,error)->{
            if(epoch!=generation||requestId!=serial||background&&loading)return;
            loading=false;note("");
            if(screen==4){
                if(response!=null&&response.has("id")){enter(response);return;}
                if(error!=null){
                    if(!error.equals("network")){home();note("Для подбора подтвердите аккаунт в MargyT");return;}
                    if(action.equals("leave")||cancelPending){
                        home();note("Нет связи. Проверьте список партий после подключения");return;
                    }
                    note("Восстанавливаем связь…");
                    schedule();return;
                }
                if(action.equals("leave")){home();return;}
                if(cancelPending){cancelSearch();return;}
                if(!response.optBoolean("searching")){home();note("Поиск остановлен. Можно начать заново");return;}
                profile=response.optJSONObject("profile");
                range.setText(profile.optInt("elo")+" Эло · ±"+response.optInt("range")+" · "+time(response.optInt("elapsed")));
                schedule();return;
            }
            if(error!=null){
                if(error.equals("missing")||error.equals("exists"))home();
                else if(screen==2&&!prompt)update();
                else if(screen==0&&signature.isEmpty()){
                    list.removeAllViews();
                    if(profile==null)(margy?hint:outsiders).setText("Рейтинг недоступен");
                }
                note(error.equals("exists")?"Партия уже есть в списке":error.equals("missing")?"Приглашение истекло":
                        error.equals("prove")?"Подтвердите аккаунт в настройках MargyT":error.equals("turn")||error.equals("state")?"Обновляю позицию…":
                        error.equals("limit")?"Слишком много приглашений. Попробуйте позже":error.equals("login")?"Войдите в TikTok":"Нет связи с сервером. Повторите попытку");
                schedule();return;
            }
            if(action.equals("list")){
                profile=response.optJSONObject("profile");
                displayProfile();
                games(response.optJSONArray("games"));
            }
            else if("closed".equals(response.optString("state"))){home();note("Приглашение закрыто");return;}
            else if(action.equals("invite")){enter(response);return;}
            else if(!"wait".equals(response.optString("state")))sync(response);
            schedule();
        });
    }

    private void sync(JSONObject response){
        String moves=response.optString("moves"),phase=response.optString("state");
        rated=response.optBoolean("ranked")?response:null;
        if(rated!=null){
            deadline=android.os.SystemClock.elapsedRealtime()+rated.optInt("remaining")*1000L;
            if(rated.has("after"))profile=null;
            if(rated.optBoolean("awarded"))ChessApi.main.postDelayed(Badges::refresh,16000);
        }
        if(screen==2&&moves.equals(signature)&&phase.equals(state)){
            if(rated!=null)tick();
            return;
        }
        peer=response.optJSONObject("peer");
        color=response.optBoolean("white")?1:-1;
        int epoch=generation;
        loading=true;
        Net.away("chess-board",()->{
            ChessRules.Game loaded=new ChessRules.Game();
            try{
                if(!moves.isEmpty())for(String m:moves.split(" "))loaded.play(m);
            }catch(RuntimeException e){
                ChessApi.main.post(()->{if(epoch==generation){loading=false;note("Не удалось восстановить партию");}});
                return;
            }
            ChessApi.main.post(()->{
                if(epoch!=generation)return;
                loading=false;
                boolean entering=screen!=2;
                if(entering)begin(2);
                game=loaded;state=phase;signature=moves;
                if(entering)drawGame();else update();
                schedule();
            });
        });
    }

    private void startBot(int index,String history){
        begin(2);
        level=index;match="";peer=null;color=1;rated=null;
        game=new ChessRules.Game();
        if(!history.isEmpty()){
            try{for(String m:history.split(" "))game.play(m);}
            catch(RuntimeException ignored){game=new ChessRules.Game();}
        }
        state="play";
        drawGame();
        if(game.board.side==-1&&game.end.isEmpty())think();
    }

    private void drawGame(){
        while(root.getChildCount()>2)root.removeViewAt(2);
        boolean bot=level>=0;
        String nm=bot?NAMES[level]:name(peer);
        String url=bot?"":peer.optString("avatar");
        String theirName=nm+(rated==null?"":" · "+rated.optInt("peer_elo")+" Эло");
        LinearLayout other=row(avatar(url,nm,level),theirName,(bot?ELO[level]+" Эло · ":"")+(color==1?"Чёрные":"Белые"),"");
        peerScore=scoreView(other);
        if(margy){drawSlab(other);return;}
        if(rated!=null){
            clock=text("",16,accent,true);
            other.addView(clock);
        }
        other.setPadding(dp(4),dp(13),dp(4),dp(13));root.addView(other);
        board=new ChessBoard(ctx,this::choose);
        root.addView(board,FULL,AUTO);
        if(Motion.enabled(ctx)){
            board.setScaleX(.95f);board.setScaleY(.95f);
            board.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(Motion.OUT).start();
        }
        String mine="Вы";
        if(rated!=null)mine+=" · "+rated.optInt("elo")+" Эло";
        else if(profile!=null)mine+=" · "+profile.optInt("elo")+" Эло";
        LinearLayout me=row(avatar(Account.profileAvatar(),"Я",-1),mine,color==1?"Белые":"Чёрные","");
        ownScore=scoreView(me);
        me.setPadding(dp(4),dp(13),dp(4),dp(13));
        status=text("",15,accent,true);
        status.setMaxWidth(dp(160));status.setGravity(Gravity.END);
        me.addView(status);
        root.addView(me);
        control=column();root.addView(control);
        update();
    }

    private void drawSlab(LinearLayout other){
        other.setPadding(dp(4),0,dp(6),0);
        if(rated!=null){
            clock=text("",28,Ink.milk(),true);
            Ink.head(clock,28);
            clock.setPadding(0,0,dp(10),0);
        }
        crown(other,rated!=null?clock:null);
        LinearLayout slab=column();
        slab.setBackground(shape(card,20,38));
        slab.setPadding(dp(8),dp(8),dp(8),dp(8));
        board=new ChessBoard(ctx,this::choose);
        slab.addView(board,FULL,AUTO);
        if(Motion.enabled(ctx)){
            slab.setScaleX(.94f);slab.setScaleY(.94f);
            slab.animate().scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(new android.view.animation.OvershootInterpolator(1.3f)).start();
        }
        String mine="Вы";
        if(rated!=null)mine+=" · "+rated.optInt("elo")+" Эло";
        else if(profile!=null)mine+=" · "+profile.optInt("elo")+" Эло";
        LinearLayout me=row(avatar(Account.profileAvatar(),"Я",-1),mine,color==1?"Белые":"Чёрные","");
        ownScore=scoreView(me);
        me.setPadding(dp(12),dp(12),dp(12),dp(8));
        slab.addView(me);
        LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(FULL,AUTO);
        at.leftMargin=at.rightMargin=-dp(6);
        root.addView(slab,at);
        status=text("",36,Ink.onPage(),true);
        Ink.head(status,34);
        status.setPadding(dp(10),dp(16),dp(10),0);
        root.addView(status);
        control=column();root.addView(control);
        update();
    }

    private void choose(int from,int to,int move){
        if(thinking||loading||prompt||!state.equals("play")||game.board.side!=color){update();return;}
        if(ChessRules.promote(move)==0){submit(move);return;}
        prompt=true;
        control.removeAllViews();
        control.addView(text("Превращение пешки",15,margy?Ink.onPage():accent,true));
        LinearLayout pieces=actions(control);
        for(int p=ChessRules.Q;p>=ChessRules.N;p--){
            final int promotion=p;
            View piece=ChessBoard.icon(ctx,p*color);
            piece.setMinimumHeight(dp(64));
            piece.setContentDescription(new String[]{"","","Конь","Слон","Ладья","Ферзь"}[p]);
            tap(piece,margy?Ink.rim():tint,23,23,()->submit(from|(to<<6)|(promotion<<12)));
            share(pieces,piece);
        }
        button(actions(control),"Отмена",false,this::update);
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void submit(int m){
        prompt=false;
        if(level<0){
            control.removeAllViews();
            board.show(game.board.after(m),color,false);
            status.setText("Отправка…");
            request("move",data("id",match,"ply",game.moves.size(),"move",ChessRules.uci(m)));
            return;
        }
        game.play(ChessRules.uci(m));
        update();
        if(game.end.isEmpty())think();
    }

    private void think(){
        thinking=true;
        int epoch=generation;
        int difficulty=level;
        ChessRules b=game.board;
        long start=android.os.SystemClock.uptimeMillis();
        engine=new Thread(()->{
            int move=b.choose(difficulty,new Random());
            long delay=Math.max(0,480-(android.os.SystemClock.uptimeMillis()-start));
            if(Thread.currentThread().isInterrupted())return;
            timer.postDelayed(()->{
                if(epoch!=generation||game.board!=b)return;
                thinking=false;engine=null;
                if(move>=0)game.play(ChessRules.uci(move));
                update();
            },delay);
        },"margyt-chess-bot");
        engine.setDaemon(true);
        engine.start();
    }

    private static String result(String end,boolean white){
        switch(end){
            case "white":case "black":return "Мат · "+(white==end.equals("white")?"Вы выиграли":"Вы проиграли");
            case "resign_white":case "resign_black":return white==end.equals("resign_white")?"Вы сдались":"Соперник сдался";
            case "timeout_white":case "timeout_black":return white==end.equals("timeout_white")?"Время вышло · Вы проиграли":"Время вышло · Вы выиграли";
            case "stalemate":return "Ничья · Пат";
            case "material":return "Ничья · Недостаточно фигур";
            case "repeat":return "Ничья · Троекратное повторение";
            case "fifty":return "Ничья · 50 ходов";
            default:return "Партия завершена";
        }
    }

    private TextView scoreView(LinearLayout player){
        LinearLayout words=(LinearLayout)player.getChildAt(1);
        View caption=words.getChildAt(1);
        words.removeView(caption);
        LinearLayout detail=line();
        detail.addView(caption,new LinearLayout.LayoutParams(AUTO,AUTO));
        TextView value=text("",15,accent,true);
        value.setPadding(dp(9),0,0,0);
        detail.addView(value);
        put(words,detail,4);
        return value;
    }

    private void score(TextView view,int value){
        String words=value>0?"+"+value:value<0?"−"+(-value):"0";
        if(words.contentEquals(view.getText()))return;
        boolean animate=view.length()>0&&Motion.enabled(ctx);
        view.setText(words);
        view.setContentDescription("Баланс фигур "+words);
        view.setTextColor(value>0?accent:muted);
        if(animate){
            view.animate().cancel();
            view.setScaleX(.72f);view.setScaleY(.72f);view.setAlpha(.2f);
            view.animate().alpha(1).scaleX(1).scaleY(1).setStartDelay(90L).setDuration(230L)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.5f)).start();
        }
    }

    private void update(){
        prompt=false;
        if(level>=0){
            if(!game.end.isEmpty())state=game.end;
            if(state.equals("play")&&!game.moves.isEmpty())prefs.edit().putString(saveKey,level+":"+TextUtils.join(" ",game.moves)).apply();
            else if(prefs.getString(saveKey,"").startsWith(level+":"))prefs.edit().remove(saveKey).apply();
        }
        boolean play=state.equals("play"),turn=color==game.board.side;
        board.show(game.board,color,turn&&play&&!loading&&!thinking);
        int delta=color*game.board.material();
        score(ownScore,delta);
        score(peerScore,-delta);
        Motion.change(status);
        status.setText(play?(game.board.check()?"Шах · ":"")+(turn?"Ваш ход":level>=0?"Бот думает…":"Ход соперника"):result(state,color>0));
        control.removeAllViews();
        if(rated!=null){
            clock.setVisibility(play?View.VISIBLE:View.GONE);
            if(play)tick();
            else if(rated.has("after"))resultCard();
        }
        LinearLayout buttons=actions(control);
        buttons.setGravity(Gravity.CENTER_HORIZONTAL);
        if(play){
            if(level>=0&&!game.moves.isEmpty()){
                button(buttons,"Вернуть ход",false,()->{
                    int ply=game.moves.size();
                    startBot(level,TextUtils.join(" ",game.moves.subList(0,Math.max(0,ply-(ply%2==0?2:1)))));
                });
            }else button(buttons,"К партиям",false,this::home);
            button(buttons,"Сдаться",false,this::resign);
        }else{
            button(buttons,"К партиям",false,this::home);
            if(level>=0)button(buttons,"Ещё партию",true,()->startBot(level,""));
        }
        if(!game.moves.isEmpty()){
            StringBuilder history=new StringBuilder();
            int first=Math.max(0,game.moves.size()/2*2-6);
            for(int i=first;i<game.moves.size();i++){
                if(i%2==0)history.append(i/2+1).append(". ");
                history.append(game.moves.get(i)).append(i%2==0?"  ":"    ");
            }
            TextView last=quiet(history.toString().trim(),13);
            last.setGravity(Gravity.CENTER);
            put(control,last,18);
        }
    }

    private void resign(){
        if(loading)return;
        if(engine!=null){engine.interrupt();engine=null;}
        generation++;
        schedule();
        thinking=false;
        prompt=true;
        board.show(game.board,color,false);
        control.removeAllViews();
        control.addView(text("Сдаться в этой партии?",16,margy?Ink.onPage():ink,true));
        LinearLayout ask=actions(control);
        button(ask,"Отмена",false,()->{
            update();
            if(level>=0&&color!=game.board.side)think();
        });
        button(ask,margy?"Да, сдаться":"Сдаться",true,()->{
            prompt=false;
            if(level>=0){state="resign_white";update();}
            else request("resign",data("id",match));
        });
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }
}
