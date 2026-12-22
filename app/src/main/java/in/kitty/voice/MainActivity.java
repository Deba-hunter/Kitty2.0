package in.kitty.voice;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import static android.Manifest.permission.*;
import static android.view.ViewGroup.LayoutParams.*;
import static android.view.Gravity.*;
import static in.kitty.voice.Art.*;

public final class MainActivity extends Activity {
    Kitty k;
    LinearLayout root,body,answers;ScrollView scroll;TextView reply,heard,sessionLabel;
    Art orb;EditText input;Switch hands;
    int tab;
    Runnable after;String requested;
    boolean small,requestConversation,wakeChat;
    TextView engine,accessState,chatStatus,liveMic;
    LinearLayout welcome,thread;
    int painted=-1;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    int d(int n){return n<0?n:dp(n);}
    void pad(View v,int a,int b){v.setPadding(dp(a),dp(b),dp(a),dp(b));}
    <T extends View>T add(LinearLayout to,T v,int w,int h,float weight){
        to.addView(v,new LinearLayout.LayoutParams(d(w),d(h),weight));return v;
    }
    <T extends View>T add(LinearLayout to,T v){return add(to,v,MATCH_PARENT,WRAP_CONTENT,0);}
    void space(LinearLayout box,int h){add(box,new View(this),1,h,0);}
    void gap(LinearLayout box,int w){add(box,new View(this),w,1,0);}
    LinearLayout box(boolean row){
        LinearLayout b=new LinearLayout(this);b.setOrientation(row?0:1);b.setGravity(row?CENTER_VERTICAL:START);return b;
    }
    TextView txt(String text,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(sp);t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));t.setLineSpacing(dp(1),1.06f);
        t.setIncludeFontPadding(true);return t;
    }
    TextView text(LinearLayout b,String s,int sp,int ink,boolean strong){return add(b,txt(s,sp,ink,strong));}
    void click(View v,Runnable r){v.setClickable(true);v.setFocusable(true);v.setOnClickListener(w->r.run());}
    void pill(View v,int bg,int corner,int line){v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x3367F3C4),shape(bg,dp(corner),line),null));}
    TextView button(String label,boolean active,Runnable act){
        TextView t=txt(label,14,active?BG:TEXT,true);pill(t,active?MINT:PANEL,16,active?0:LINE);t.setMinHeight(dp(46));pad(t,12,9);t.setGravity(CENTER);click(t,act);return t;
    }
    void note(String value){TextView t=text(body,value,14,MUTED,false);t.setLineSpacing(dp(3),1.05f);}
    void section(String t){space(body,20);TextView x=text(body,t.toUpperCase(Locale.ROOT),11,MINT,true);x.setLetterSpacing(.1f);space(body,8);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);k=(Kitty)getApplication();
        if(saved!=null){requestConversation=saved.getBoolean("conversation",false);wakeChat=saved.getBoolean("wakeChat",false);}
        small=getResources().getConfiguration().screenHeightDp<680;
        root=box(false);root.setBackgroundColor(BG);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
            Insets x=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(x.left,x.top,x.right,x.bottom);return i;});
        setContentView(root);page(saved==null?0:saved.getInt("tab",0));
    }
    @Override protected void onSaveInstanceState(Bundle b){b.putInt("tab",tab);b.putBoolean("conversation",requestConversation);b.putBoolean("wakeChat",wakeChat);super.onSaveInstanceState(b);}
    @Override protected void onResume(){
        super.onResume();k.ui=this;if(tab==2)page(tab);else refresh();
    }
    @Override protected void onPause(){
        if(k.ui==this)k.ui=null;
        if(k.listening&&k.session==null)k.abort("Mic paused.");
        super.onPause();
    }
    @Override public void onBackPressed(){if(tab!=0)page(0);else if(k.next!=null||k.listening)k.abort("Cancel kiya.");else super.onBackPressed();}
    void page(int target){
        tab=target;root.removeAllViews();reply=heard=sessionLabel=null;orb=null;input=null;answers=null;hands=null;
        LinearLayout head=add(root,box(true));pad(head,19,9);
        if(tab==0){
            ImageView logo=add(head,new ImageView(this),41,41,0);logo.setImageResource(R.drawable.kitty);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);gap(head,10);
            add(head,txt("Kitty",25,TEXT,true),0,WRAP_CONTENT,1);
            LinearLayout lang=add(head,box(true),WRAP_CONTENT,38,0);pad(lang,12,0);
            pill(lang,PANEL,21,LINE);add(lang,new Art(this,"globe",MINT),17,17,0);gap(lang,7);
            TextView label=add(lang,txt(Languages.shortName(k.lang()),13,TEXT,true),WRAP_CONTENT,WRAP_CONTENT,0);
            label.setMaxWidth(dp(98));label.setMaxLines(1);label.setEllipsize(TextUtils.TruncateAt.END);click(lang,this::languages);
            gap(head,9);TextView help=add(head,txt("+",25,TEXT,true),38,38,0);help.setGravity(CENTER);pill(help,PANEL,22,LINE);
            help.setContentDescription("New chat");click(help,()->{
                if(k.chat.lines.isEmpty()&&k.next==null&&k.transcript.isEmpty()){input.setText("");return;}
                dialog("Nayi chat shuru karein?","Yeh chat aur pending command hat jaayenge. Memory mein save kiye notes rahenge.","New chat",()->{k.newChat();input.setText("");scroll.scrollTo(0,0);});
            });
        }else{
            String title=tab==1?"Memory":tab==2?"Setup":"Kitty help";
            add(head,txt(title,26,TEXT,true),0,WRAP_CONTENT,1);
            if(tab==1)add(head,button("+  Add",true,this::addNote),WRAP_CONTENT,WRAP_CONTENT,0);
            if(tab==3)add(head,button("Done",false,()->page(0)),WRAP_CONTENT,WRAP_CONTENT,0);
        }
        scroll=add(root,new ScrollView(this),MATCH_PARENT,0,1);
        scroll.setVerticalScrollBarEnabled(false);body=box(false);pad(body,20,0);
        scroll.addView(body,new ScrollView.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
        if(tab==0)home();else if(tab==1)memory();else if(tab==2)setup();else examples();
        space(body,10);
        if(tab==0){voiceBar();composer();}
        LinearLayout nav=add(root,box(true));nav.setBackgroundColor(0xff10121A);pad(nav,8,6);
        for(int i=0;i<3;i++){
            final int index=i;int color=tab==i?MINT:MUTED;LinearLayout item=add(nav,box(false),0,54,1);item.setGravity(CENTER);
            add(item,new Art(this,new String[]{"wave","memory","setup"}[i],color),22,22,0);
            TextView name=add(item,txt(new String[]{"Chat","Memory","Setup"}[i],12,color,true));name.setGravity(CENTER);
            click(item,()->page(index));
        }
        refresh();
    }
    void home(){
        painted=-1;
        scroll.setFillViewport(true);
        body.setGravity(CENTER_VERTICAL);
        welcome=add(body,box(false));welcome.setGravity(CENTER);
        orb=add(welcome,new Art(this,"orb",MINT),MATCH_PARENT,small?136:170,0);
        orb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);orb.setContentDescription("Speak or stop");click(orb,this::tapMic);
        reply=text(welcome,"Bolo na",28,TEXT,true);reply.setGravity(CENTER);
        space(welcome,6);
        TextView intro=text(welcome,"Kuch poochho ya koi kaam bolo",15,MUTED,false);intro.setGravity(CENTER);
        space(welcome,small?18:25);
        LinearLayout tools=add(welcome,box(true));tools.setGravity(CENTER);
        engine=add(tools,button("",false,()->page(2)),WRAP_CONTENT,WRAP_CONTENT,0);gap(tools,9);
        accessState=add(tools,button("",false,()->{if(k.pref("access")&&k.controls!=null)page(2);else access();}),WRAP_CONTENT,WRAP_CONTENT,0);
        for(TextView item:new TextView[]{engine,accessState}){item.setTextSize(13);pad(item,13,9);item.setMinHeight(dp(40));}
        thread=add(body,box(false));
        scroll.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(tab==0&&ob!=b&&!k.chat.lines.isEmpty())bottom();
        });
    }
    void bottom(){
        ScrollView container=scroll;
        container.post(()->{if(scroll==container)container.scrollTo(0,Math.max(0,body.getHeight()-container.getHeight()));});
    }
    void bubbles(){
        if(painted==k.chat.revision)return;
        painted=k.chat.revision;
        boolean empty=k.chat.lines.isEmpty();
        body.setGravity(empty?CENTER_VERTICAL:TOP);
        welcome.setVisibility(empty?View.VISIBLE:View.GONE);
        thread.removeAllViews();
        if(empty)return;
        for(ChatLog.Line line:k.chat.lines){
            space(thread,12);
            LinearLayout row=add(thread,box(true));
            row.setGravity((line.user?END:START)|TOP);
            if(!line.user){
                ImageView avatar=add(row,new ImageView(this),28,28,0);
                avatar.setImageResource(R.drawable.kitty);gap(row,8);
            }
            TextView bubble=add(row,txt(line.text,16,line.user?0xff092522:TEXT,false),WRAP_CONTENT,WRAP_CONTENT,0);
            bubble.setMaxWidth(dp(Math.max(180,Math.min(520,getResources().getConfiguration().screenWidthDp-102))));
            bubble.setBackground(shape(line.user?MINT:PANEL,dp(18),0));pad(bubble,15,11);
            bubble.setTextIsSelectable(true);
        }
        space(thread,8);bottom();
    }
    void voiceBar(){
        heard=add(root,txt("",14,MUTED,false));heard.setGravity(CENTER);heard.setMaxLines(2);pad(heard,18,4);
        chatStatus=add(root,txt("",13,MINT,false));chatStatus.setGravity(CENTER);chatStatus.setMaxLines(3);pad(chatStatus,16,5);
        answers=add(root,box(true));pad(answers,18,6);
        add(answers,button("Nahi",false,()->k.input("nahi",false)),0,45,1);gap(answers,10);
        add(answers,button("Haan",true,()->k.input("haan",false)),0,45,1);
        LinearLayout frame=add(root,box(false));pad(frame,18,0);
        LinearLayout session=add(frame,box(true));pad(session,14,9);pill(session,0xff122521,18,0xff244139);
        add(session,new Art(this,"wave",MINT),24,24,0);gap(session,12);
        LinearLayout detail=add(session,box(false),0,WRAP_CONTENT,1);
        text(detail,"Conversation",15,TEXT,true);
        sessionLabel=text(detail,"",12,0xFFABC9C2,false);
        hands=add(session,new Switch(this),WRAP_CONTENT,WRAP_CONTENT,0);
        hands.setClickable(false);hands.setFocusable(false);hands.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        click(session,this::conversation);
    }
    EditText edit(String hint){
        EditText f=new EditText(this);f.setTextColor(TEXT);f.setTextSize(15);f.setHint(hint);f.setHintTextColor(MUTED);f.setBackground(null);
        f.setImeOptions(EditorInfo.IME_ACTION_SEND);f.setMaxLines(3);f.setFilters(new InputFilter[]{new InputFilter.LengthFilter(900)});pad(f,7,8);return f;
    }
    void composer(){
        LinearLayout surround=add(root,box(true));pad(surround,18,10);
        LinearLayout field=add(surround,box(true));pad(field,7,7);pill(field,PANEL,24,LINE);
        input=add(field,edit("Kitty se poochho…"),0,WRAP_CONTENT,1);
        input.setSingleLine(true);input.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_SEND||id==EditorInfo.IME_ACTION_DONE||event!=null&&event.getKeyCode()==66&&event.getAction()==0){submit();return true;}return false;});
        liveMic=add(field,txt("",14,TEXT,false),40,40,0);
        liveMic.setContentDescription("Speak or stop");
        liveMic.setCompoundDrawablesWithIntrinsicBounds(0,0,0,0);
        liveMic.setGravity(CENTER);click(liveMic,this::tapMic);gap(field,5);
        LinearLayout send=add(field,box(true),41,41,0);send.setGravity(CENTER);pill(send,MINT,22,0);
        add(send,new Art(this,"arrow",BG),22,22,0);send.setContentDescription("Send to Kitty");click(send,this::submit);
    }
    void submit(){
        String cmd=input.getText().toString().trim();if(cmd.isEmpty()){tapMic();return;}
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        input.setText("");input.clearFocus();k.input(cmd,false);bottom();
    }
    void refresh(){
        if(tab!=0||reply==null)return;
        String msg=k.next!=null?k.question:k.state;
        if(k.conversation&&msg.equals("Sun rahi hoon…")&&!k.lastReply.isEmpty())msg=k.lastReply;
        reply.setText(msg);reply.setTextSize(msg.length()>30?16:msg.length()>18?19:26);
        bubbles();
        heard.setVisibility(k.partial.isEmpty()?View.GONE:View.VISIBLE);heard.setText(k.partial);
        boolean newQuestion=k.next!=null&&(k.chat.lines.isEmpty()||!k.chat.lines.get(k.chat.lines.size()-1).text.equals(k.question));
        String info=newQuestion?k.question:k.next!=null?"":k.listening?"Sun rahi hoon…":k.busy&&k.afterSpeech==null?k.state:"";
        if(info.isEmpty()&&!k.chat.lines.isEmpty()&&!k.state.equals("Bolo na")&&!k.state.equals(k.lastReply)&&k.next==null&&!k.state.equals(k.chat.lines.get(k.chat.lines.size()-1).text))info=k.state;
        chatStatus.setText(info);chatStatus.setVisibility(info.isEmpty()?View.GONE:View.VISIBLE);
        answers.setVisibility(k.confirming?View.VISIBLE:View.GONE);
        hands.setChecked(k.conversation);
        engine.setText(k.engine().equals("Local")?"AI setup":k.engine());engine.setTextColor(LILAC);
        boolean ready=k.pref("access")&&k.controls!=null;
        accessState.setText(ready?"Controls on":"Screen controls");
        accessState.setTextColor(ready?MINT:TEXT);
        liveMic.setBackground(shape(k.listening?LILAC:0xff282f3d,dp(22),0));
        liveMic.setText(k.listening?"■":"");
        liveMic.setTextColor(BG);
        if(!k.listening){
            Drawable mic=getDrawable(R.drawable.mic).mutate();mic.setTint(TEXT);
            mic.setBounds(0,0,dp(22),dp(22));liveMic.setCompoundDrawables(mic,null,null,null);
            liveMic.setPadding(dp(9),0,0,0);
        }else{liveMic.setCompoundDrawables(null,null,null,null);liveMic.setPadding(0,0,0,0);}
        sessionLabel.setText(k.conversation?(k.listening?"Sun rahi hoon  ·  “Bas Kitty” se band":"On  ·  “Bas Kitty” se mic band"):
            k.session!=null?(k.wakeReady?"“Hey Kitty” bolo":"Hands-free on"):"Bina “Hey Kitty” ke baat karo");
        orb.listening=k.listening;orb.invalidate();
        input.setHint(k.next==null?"Kitty se poochho…":"Apna jawab likho…");
    }
    void notesChanged(){if(tab==1)page(1);}
    void memory(){
        note("Sirf woh baatein save hoti hain jo tum “Yaad rakho” bolkar ya + Add se likhte ho.");
        section("Saved on this phone");
        try{
            List<String> list=k.vault.facts();
            if(list.isEmpty()){item("Abhi koi note nahi hai","+ Add se apna pehla note likho.",null,this::addNote);return;}
            EditText filter=add(body,edit("Search memory"));pill(filter,PANEL,13,LINE);pad(filter,12,10);
            LinearLayout cards=add(body,box(false));
            Runnable display=()->{
                cards.removeAllViews();String q=filter.getText().toString().trim();
                List<String> found=q.isEmpty()?list:Recall.best(list,q);
                if(found.isEmpty())text(cards,"Koi match nahi mila.",15,MUTED,false);
                for(String s:found){
                    space(cards,9);LinearLayout row=add(cards,box(true));pad(row,13,13);pill(row,PANEL,15,LINE);
                    TextView t=add(row,txt(s,15,TEXT,false),0,WRAP_CONTENT,1);t.setTextIsSelectable(true);
                    TextView remove=add(row,txt("Delete",13,0xFFFF989E,true),WRAP_CONTENT,42,0);remove.setGravity(CENTER);pad(remove,6,0);
                    click(remove,()->dialog("Delete note?",s,"Delete",()->{try{List<String> copy=k.vault.facts();copy.remove(s);k.vault.save(copy);page(1);}catch(Exception e){toast("Delete nahi hua.");}}));
                }
            };
            filter.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable s){display.run();}});
            display.run();
        }catch(Exception ex){note("Memory open nahi hui.");}
    }
    void dialog(String title,String desc,String yes,Runnable r){
        new AlertDialog.Builder(this).setTitle(title).setMessage(desc).setNegativeButton("Cancel",null).setPositiveButton(yes,(d,i)->r.run()).show();
    }
    void addNote(){
        EditText e=edit("Apna note likho…");pad(e,23,15);
        new AlertDialog.Builder(this).setTitle("Yaad rakho").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,i)->{
            String s=e.getText().toString().trim();if(!s.isEmpty()){k.interrupt();k.voice=false;k.saveFact(s);toast(k.state);}
        }).show();
    }
    void item(String title,String info,String tag,Runnable act){
        LinearLayout card=add(body,box(true));pad(card,15,14);pill(card,PANEL,17,LINE);
        LinearLayout labels=add(card,box(false),0,WRAP_CONTENT,1);
        text(labels,title,16,TEXT,true);if(!info.isEmpty()){space(labels,3);text(labels,info,13,MUTED,false);}
        gap(card,8);
        if(tag!=null){TextView badge=add(card,txt(tag,13,tag.equals("Off")?MUTED:MINT,true),WRAP_CONTENT,WRAP_CONTENT,0);badge.setMaxWidth(dp(86));}
        else add(card,new Art(this,"chev",MUTED),17,17,0);
        click(card,act);space(body,8);
    }
    void permission(String name,Runnable onOK){
        if(k.allowed(name)){onOK.run();return;}
        requested=name;after=onOK;requestPermissions(new String[]{name},107);
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] values){
        super.onRequestPermissionsResult(code,names,values);
        if(code==107&&requested!=null){
            Runnable r=after;after=null;
            boolean ok=k.allowed(requested);requested=null;
            if(ok&&r!=null)r.run();else if(!ok){k.abort("Permission nahi mili.");toast("Permission off hai. Setup se App info kholo.");}
            if(tab==2)page(2);
        }
        if(code==108)startSession();
        if(code==109){if(k.allowed(READ_PHONE_STATE)){set("calls",true);if(k.session!=null)k.session.watch();}else toast("Phone permission chahiye.");page(2);}
    }
    void tapMic(){permission(RECORD_AUDIO,()->{if(k.ui==null)k.ui=this;k.tap();});}
    void conversation(){
        if(k.conversation){stopService(new Intent(this,VoiceSession.class));if(tab==2)page(0);return;}
        dialog("Conversation shuru karein?","Mic abhi se har jawab ke baad phir sunega. ‘Hey Kitty’ bolne ki zaroorat nahi. Android speech service ya chuna hua cloud provider awaaz process kar sakta hai. AI on hai toh anjaan commands ka text bhi jaa sakta hai. Paas ke log bhi commands de sakte hain. Quick send on ho toh message seedha jaa sakta hai.\n\nScreen band karo, ‘Bas Kitty’ bolo ya notification mein Stop dabao.","Start",()->permission(RECORD_AUDIO,()->{
            requestConversation=true;
            if(Build.VERSION.SDK_INT>=33&&!k.allowed(POST_NOTIFICATIONS))requestPermissions(new String[]{POST_NOTIFICATIONS},108);else startSession();
        }));
    }
    void toggleSession(){
        if(k.session!=null){stopService(new Intent(this,VoiceSession.class));if(tab==2)page(0);return;}
        requestConversation=false;
        new AlertDialog.Builder(this).setTitle("Hey Kitty ke baad").setMessage("“Hey Kitty” ka detection phone par hota hai. Mic tab tak active rahega jab tak Stop na dabao. Paas ki awaaz bhi command de sakti hai. Lock par sirf time, date, battery aur Stop chalega. Call assistant alag se on kar sakte ho. Android speech service audio online process kar sakti hai. Conversation mein pehli baar ‘Hey Kitty’ bolo, phir Kitty har jawab ke baad phir sunegi. Paas ki baat bhi chune hue AI tak jaa sakti hai. Quick send on ho toh message jaa sakta hai. ‘Bas Kitty’ bolkar roko.")
            .setPositiveButton("Conversation",(d,i)->wakeMode(true))
            .setNeutralButton("Ek command",(d,i)->wakeMode(false)).setNegativeButton("Cancel",null).show();
    }
    void wakeMode(boolean repeat){
        wakeChat=repeat;
        permission(RECORD_AUDIO,()->{
            if(Build.VERSION.SDK_INT>=33&&!k.allowed(POST_NOTIFICATIONS))requestPermissions(new String[]{POST_NOTIFICATIONS},108);else startSession();
        });
    }
    void startSession(){
        try{Intent i=new Intent(this,VoiceSession.class);
            if(requestConversation){
                requestConversation=false;i.setAction("conversation");
                if(Build.VERSION.SDK_INT>=33&&!k.allowed(POST_NOTIFICATIONS))toast("Stop ke liye ‘Bas Kitty’ bolo ya screen band karo.");
            }
            else if(wakeChat)i.setAction("wake_conversation");
            wakeChat=false;
            if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);
            if(tab==2)page(0);}
        catch(RuntimeException e){toast("Kitty kholkar mic allow karo.");}
    }
    String flag(boolean b){return b?"On":"Off";}
    void set(String name,boolean value){k.vault.prefs.edit().putBoolean(name,value).apply();}
    void change(String name){set(name,!k.pref(name));page(2);}
    void go(Intent i){try{startActivity(i);}catch(Exception e){toast("Yeh setting is phone par nahi mili.");}}
    void languages(){
        ArrayList<String> labels=new ArrayList<>(Arrays.asList(Languages.label)),keys=new ArrayList<>(Arrays.asList(Languages.code));
        Map<String,String> more=new TreeMap<>();
        for(Locale l:Locale.getAvailableLocales())if(!l.getLanguage().isEmpty()&&!l.getCountry().isEmpty()&&!keys.contains(l.toLanguageTag())&&!l.toLanguageTag().endsWith("-IN"))
            more.put(l.getDisplayName(Locale.ENGLISH),l.toLanguageTag());
        for(Map.Entry<String,String> e:more.entrySet()){labels.add(e.getKey());keys.add(e.getValue());}
        new AlertDialog.Builder(this).setTitle("Voice language").setSingleChoiceItems(labels.toArray(new String[0]),keys.indexOf(k.lang()),(d,i)->{
            String lang=keys.get(i);k.vault.prefs.edit().putString("language",lang).apply();k.detected="";
            if(i>=Languages.code.length&&k.cloud("cloudStt")){set("cloudStt",false);toast("Is language ke liye Android speech use hoga.");}
            d.dismiss();page(tab);
        }).setNegativeButton("Cancel",null).show();
    }
    void setup(){
        section("Assistant  ·  "+k.engine());
        item("Gemini assistant","Gemini 3.1 Flash-Lite se sawaal aur naye commands. Apni API key lagao.",flag(k.googleAI()),this::geminiSetup);
        if(k.vault.hasGemini()){
            item("Gemini key","Key badlo ya hatao.","Saved",this::geminiKey);
            if(k.googleAI())item("Test Gemini","Sirf ek test sawaal Google ko jaayega.",null,()->{page(0);k.input("Gemini Namaste, apna naam batao",false);});
        }
        item("Conversation","Har jawab ke baad suno. ‘Bas Kitty’ se band.",flag(k.conversation),this::conversation);
        item("Hey Kitty","Ek baar “Hey Kitty” bolkar conversation shuru karo ya ek command chuno.",k.session==null?"Off":k.conversation?"Stop":"On",this::toggleSession);
        item("Voice language","Auto mein Android 14+ par switching try hogi. Purane phones par language khud chuno.",Languages.shortName(k.lang()),this::languages);
        item("Microphone","Tap, speak ya hands-free ke liye.",flag(k.allowed(RECORD_AUDIO)),()->permission(RECORD_AUDIO,()->toast("Mic allowed")));
        item("Spoken replies","Call announcements ki setting alag hai.",flag(!k.pref("mute")),()->change("mute"));
        section("Apps & chats");
        item("Contacts","Naam se WhatsApp, SMS draft aur SIM call.",flag(k.allowed(READ_CONTACTS)),()->permission(READ_CONTACTS,()->toast("Contacts allowed")));
        item("Screen controls","YouTube play, WhatsApp typing aur Send ke liye.",flag(k.pref("access")&&k.controls!=null),this::access);
        item("Quick send","‘Bhej do’ par pehchani hui chat mein seedha Send. ‘Likho’ se sirf draft banega.",flag(k.pref("quick")&&k.pref("access")&&k.controls!=null),()->{
            if(k.pref("quick")){if(k.controls!=null)k.controls.forgetDraft();change("quick");return;}
            if(k.controls==null||!k.pref("access")){toast("Pehle Screen controls allow karo.");return;}
            dialog("Quick send on karein?","Unlocked phone par kisi ki bhi awaaz se message ja sakta hai. Sirf named chat aur Kitty ka matching draft 60 seconds ke andar. ‘Bhej do’ par dobara nahi poochhegi. SMS, comments aur likes isme shamil nahi hain.","Turn on",()->change("quick"));
        });
        item("Extra typing","Telegram, Google Keep aur Google Messages ke selected khali box mein type karo.",flag(k.pref("extraTyping")&&k.pref("access")&&k.controls!=null),()->{
            if(k.pref("extraTyping")){change("extraTyping");return;}
            if(k.controls==null||!k.pref("access")){access();return;}
            dialog("Extra typing allow karein?","In teen apps mein Kitty active screen ka private text dekh sakti hai aur selected box mein likhegi. Send tum karoge.","Allow",()->change("extraTyping"));
        });
        item("Kitty Voice keyboard","Doosri apps mein cursor par bolkar text jodo. Screen controls ki zaroorat nahi.",null,()->{
            dialog("Voice keyboard","Android mein Kitty Voice enable karo. Phir text box par tap karke keyboard list se Kitty Voice chuno. Speak dabao, bolo aur Insert karo. Wapas jaane ke liye Keyboard dabao. Phone ki speech service audio online process kar sakti hai. Private codes mat bolo.","Keyboards",()->go(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        });
        item("Choose keyboard","Kitty Voice ya apna regular keyboard chuno.",null,()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        section("SIM calls");
        item("Direct calling","Confirmation ke baad call. Off par dialer khulega.",flag(k.allowed(CALL_PHONE)),()->{if(k.allowed(CALL_PHONE))appInfo();else permission(CALL_PHONE,()->{});});
        item("Incoming call assistant","Haan se answer, nahi se ring. ‘Cut’ se reject karne ki koshish hogi. Hands-free on rakho.",flag(k.pref("calls")),this::calls);
        if(Build.VERSION.SDK_INT>=29)item("Caller ID role","Naam ke liye Contacts bhi allow karo. Current caller ID app replace hogi.",flag(hasRole()),this::requestRole);
        if(k.pref("calls")&&Build.VERSION.SDK_INT>=26&&!k.allowed(ANSWER_PHONE_CALLS))item("Answer by voice","Phone support zaroori hai.","Off",()->permission(ANSWER_PHONE_CALLS,()->{}));
        section("Sarvam AI   ·   optional");
        note("Key ke bina local commands aur notes chalte hain. Cloud requests mein data Sarvam ko jaata hai aur credits lag sakte hain.");
        space(body,10);
        item("Sarvam API key",Build.VERSION.SDK_INT>=23?"Apni key yahan save ya remove karo.":"Cloud ke liye Android 6 ya naya chahiye.",k.vault.hasKey()?"Saved":"Add",this::key);
        item("Get API key","Sarvam dashboard khulega.",null,()->go(new Intent(Intent.ACTION_VIEW,Uri.parse("https://indus.sarvam.ai/key-management"))));
        aiSwitch("cloudStt","Saaras v4 speech","Mic tap, wake word aur Conversation ke voice clips Sarvam ko bheje jaayenge. Incoming call ka jawab Android speech lega.");
        aiSwitch("ai","Sarvam-105B","Unknown commands, sawaal aur pichhla Sarvam reply model ko bheje jaayenge. AI se aaya action pehle confirm hoga.");
        aiSwitch("rag","Memory answers • RAG","Sawaal aur 3 tak matching notes model ko bheje jaayenge. Off hone par local notes dikhte hain.");
        item("App info","Permissions badlo ya revoke karo.",null,this::appInfo);
        item("Kitty help","Chat, voice commands aur privacy.",null,()->page(3));
        item("Kitty 2.0","Open-source notices",null,()->{
            try{StringBuilder s=new StringBuilder();for(String f:new String[]{"NOTICES.txt","LICENSE.txt"})try(java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open(f)))){String x;while((x=reader.readLine())!=null)s.append(x).append("\n");}
            new AlertDialog.Builder(this).setTitle("Licences").setMessage(s.toString()).setPositiveButton("OK",null).show();}catch(Exception ignored){}
        });
    }


    void access(){
        if(k.controls!=null&&k.pref("access")){
            dialog("Screen controls off?","Kitty doosre apps mein type aur tap nahi karegi.","Turn off",()->{
                set("quick",false);set("extraTyping",false);set("access",false);k.abort("Screen controls off.");if(Build.VERSION.SDK_INT>=24&&k.controls!=null)k.controls.disableSelf();else go(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));page(2);
            });return;
        }
        dialog("Screen controls allow karein?","Accessibility se Kitty WhatsApp, Instagram, Messenger, Facebook, YouTube aur Google ki active screen par private text aur buttons dekh sakti hai. Tumhare command par search, type, scroll aur tap karegi. Send, Post aur Like se pehle poochhegi. Quick send alag se on kar sakte ho. Screen text AI ko nahi bheja jaata aur save nahi hota. Kabhi bhi yahin se band kar sakte ho.\n\nAgree karne ke baad Accessibility mein Kitty • Voice controls select karo.","Agree & open",()->{
            set("access",true);if(k.controls==null)go(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));else if(tab==2)page(2);else refresh();
        });
    }
    void geminiSetup(){
        if(k.googleAI()){set("gemini",false);k.clearChat();k.abort("Gemini off.");page(2);return;}
        if(Build.VERSION.SDK_INT<23){toast("Android 6 ya naya chahiye.");return;}
        String message="Common commands phone par chalenge. Baaki commands, sawaal, app ka naam aur chat ka pichhla Gemini reply Google ko jaa sakte hain. AI ke action se pehle poochha jaayega. Screen text aur saved notes Gemini ko nahi jaate. Usage charges lag sakte hain. Sarvam chat alag se phir on kar sakte ho.";
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Gemini assistant").setMessage(message)
            .setNegativeButton("Cancel",null)
            .setNeutralButton("Get key",(d,i)->go(new Intent(Intent.ACTION_VIEW,Uri.parse("https://aistudio.google.com/apikey"))));
        if(k.vault.hasGemini())b.setPositiveButton("Turn on",(d,i)->enableGemini());
        else b.setPositiveButton("Add key",(d,i)->geminiKey());
        b.show();
    }
    void enableGemini(){
        k.clearChat();set("ai",false);set("gemini",true);page(2);toast("Gemini on. Test Gemini se key check karo.");
    }
    void geminiKey(){
        EditText f=edit("Gemini API key");f.setSingleLine(true);f.setSaveEnabled(false);
        f.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if(Build.VERSION.SDK_INT>=26)f.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        pad(f,24,14);
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Gemini API key").setView(f)
            .setMessage("Apni alag key daalo. Phone par encrypted rahegi. On hone par anjaan commands aur app ka naam Google ko jaa sakte hain.")
            .setNegativeButton("Cancel",null).setPositiveButton("Save & turn on",(d,i)->{
                String key=f.getText().toString().trim();f.setText("");
                if(key.length()<15||key.matches(".*\\s.*")){toast("Gemini key check karo.");return;}
                try{k.vault.setGemini(key);enableGemini();}catch(Exception e){toast("Key save nahi hui.");}
            });
        if(k.vault.hasGemini())b.setNeutralButton("Remove",(d,i)->{k.vault.forgetGemini();k.clearChat();k.abort("Gemini key removed.");page(2);});
        AlertDialog d=b.create();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
    }
    void calls(){
        if(k.pref("calls")){set("calls",false);if(k.session!=null)k.session.watch();page(2);return;}
        dialog("Calls announce karein?","Naam sabko sunai de sakta hai aur paas ka koi bhi ‘haan’ bolkar call utha sakta hai, lock screen par bhi. ‘Cut’ bolne par supported phones par incoming call reject ho sakti hai. Sirf normal phone calls ke liye. Phone state aur Contacts chahiye. Android 10+ par Caller ID role alag se chuno. Hands-free on hona chahiye.","Allow",()->{
            if(Build.VERSION.SDK_INT<23){set("calls",true);if(k.session!=null)k.session.watch();page(2);return;}
            requestPermissions(Build.VERSION.SDK_INT>=26?new String[]{READ_CONTACTS,READ_PHONE_STATE,ANSWER_PHONE_CALLS}:new String[]{READ_CONTACTS,READ_PHONE_STATE},109);
        });
    }
    boolean hasRole(){
        RoleManager roles=getSystemService(RoleManager.class);
        return roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)&&roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING);
    }
    void requestRole(){
        RoleManager roles=getSystemService(RoleManager.class);
        if(roles==null||!roles.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)){toast("Caller ID role available nahi hai.");return;}
        if(hasRole())go(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        else go(roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING));
    }
    void appInfo(){go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
    void aiSwitch(String key,String title,String info){
        item(title,info,flag(k.cloud(key)),()->{
            if(k.cloud(key)){change(key);return;}
            if(!k.vault.hasKey()){key();return;}
            if(key.equals("cloudStt")&&!Arrays.asList(Languages.code).contains(k.lang())){toast("Auto ya Indian language choose karo.");return;}
            dialog(title,info+" Sarvam ka usage charge lag sakta hai."+(key.equals("ai")?" Gemini chat band hogi.":""),"Turn on",()->{if(key.equals("ai"))set("gemini",false);change(key);});
        });
    }
    void key(){
        if(Build.VERSION.SDK_INT<23){toast("Android 6 ya naya chahiye.");return;}
        EditText field=edit("API subscription key");
        field.setSingleLine(true);field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);field.setSaveEnabled(false);
        if(Build.VERSION.SDK_INT>=26)field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        pad(field,24,14);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle("Sarvam AI").setView(field)
            .setMessage("Key Android Keystore se encrypt hogi. Save karne ke baad required AI options alag se on karo.")
            .setNegativeButton("Cancel",null).setPositiveButton("Save",(d,i)->{
                String s=field.getText().toString().trim();field.setText("");
                if(s.length()<10||s.matches(".*\\s.*")){toast("Key check karo.");return;}
                try{k.vault.setApi(s);toast("Key saved. Cloud options neeche hain.");page(2);}catch(Exception e){toast("Key save nahi hui.");}
            });
        if(k.vault.hasKey())builder.setNeutralButton("Remove",(d,i)->{k.vault.removeKey();k.abort("Key removed");page(2);});
        AlertDialog dialog=builder.create();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
    }
    void examples(){
        section("Chat");
        note("Apni baat likhkar arrow dabao ya mic se bolo. Chat ki aakhri 60 entries sirf is session mein rehti hain. Upar + se chat saaf karo. Memory mein add kiye notes alag hain.");
        section("AI assistant");
        note("Basic baatein, hisaab aur phone commands local hain. Khule sawaalon ke liye Setup mein Gemini ya Sarvam AI connect karo. Agle sawaal ke liye do minute tak us AI ka pichhla jawab context ke liye jaa sakta hai.");
        section("Conversation");
        note("Conversation on karne par Kitty har jawab ke baad phir sunegi. Setup mein Hey Kitty se bhi shuru kar sakte ho. ‘Bas Kitty’, screen off ya notification ke Stop se conversation band hogi.");
        section("Voice controls");
        note("Phone unlock rakho. Apps mein music chalane, likhne aur Send dabane ke liye Screen controls chahiye. Naam se WhatsApp ke liye Contacts bhi chahiye. Messenger mein exact profile naam bolo.");
        section("Bhejne se pehle");
        note("‘Likho’ se draft banta hai. ‘Bhej do’ ke baad naam aur text check karke ‘Haan’ ya ‘Nahi’ bolo. Quick send on hone par matching private chat mein seedha Send dab sakta hai. SMS khud bhejo. Layout ya naam match na ho toh app mein check karo.");
        section("Privacy");
        note("Aas-paas ke log bhi commands de sakte hain. Speech service internet use kar sakti hai. Password aur private codes mat bolo. Zaroorat na ho toh Setup se permissions band karo.");
    }
}
