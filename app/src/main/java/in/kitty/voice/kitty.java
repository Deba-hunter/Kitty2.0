package in.kitty.voice;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.os.*;
import android.speech.tts.*;
import android.widget.Toast;
import java.util.*;
import java.util.concurrent.*;
import static android.Manifest.permission.*;
import static in.kitty.voice.Commands.Kind;

/** Single main-thread coordinator. Sequence ids invalidate stale audio, UI and network callbacks. */
public final class Kitty extends Application {
    final Handler h=new Handler(Looper.getMainLooper());
    final ExecutorService io=Executors.newFixedThreadPool(2);
    final Brain brain=new Brain(new Brain.Live());
    final Gemini gemini=new Gemini(brain.post);
    boolean googleAI(){return pref("gemini")&&vault.hasGemini();}
    String engine(){return googleAI()?"Gemini":cloud("ai")?"Sarvam":"Local";}
    Vault vault; AudioInput audio; MainActivity ui;
    VoiceSession session; ScreenControl controls;
    String state="Bolo na",transcript="",lastApp="",detected="";
    long lastTime;
    boolean conversation;
    final ChatLog chat=new ChatLog();
    boolean chatTurn;
    String priorEngine="";
    void beginTurn(String text){
        chatTurn=ui!=null&&ui.tab==0&&!locked()&&!phone;
        if(chatTurn)chat.add(true,text);
    }
    void record(String text){
        if(chatTurn&&!locked()&&!phone)chat.add(false,text);
        chatTurn=false;
    }
    void newChat(){
        interrupt();clearChat();chat.reset();transcript="";lastReply="";lastApp="";
        if(controls!=null)controls.forgetDraft();
        status("Bolo na");idle();
    }
    void rememberAnswer(String answer){
        if(!Recall.sensitive(answer)&&answer.length()<=900){
            priorAI=answer;priorTime=SystemClock.elapsedRealtime();priorEngine=engine();
        }else clearChat();
    }
    String priorAI="";
    long priorTime;
    void clearChat(){priorAI="";priorTime=0;}
    String previousReply(){
        if(!priorEngine.equals(engine())||locked()||SystemClock.elapsedRealtime()-priorTime>120000)clearChat();
        return priorAI;
    }
    void micOff(String reason){
        interrupt();conversation=false;clearChat();retries=0;
        if(controls!=null)controls.forgetDraft();
        if(session!=null)session.stopSelf();
        status(reason);
    }
    int retries;
    String partial="",lastReply="";
    VoiceKeyboard keyboard;
    boolean continuous(){return conversation&&session!=null&&!session.paused&&!locked();}
    void startConversation(){
        if(session==null||session.paused||locked()||!allowed(RECORD_AUDIO))return;
        interrupt();clearChat();lastReply="";conversation=true;voice=true;retries=0;session.refresh();listen();
    }
    void stopConversation(String message){
        micOff(message);
        if(ui==null&&!message.isEmpty())Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
    }
    void retryVoice(boolean silence,String error){
        if(!continuous()||next!=null||phone||limited){missed(error);return;}
        if(!silence&&++retries>3){stopConversation(error+" Conversation pause hua.");return;}
        audio.stop();listening=false;busy=false;partial="";
        status(silence?"Sun rahi hoon…":"Mic dobara connect ho raha hai…");
        rearm(silence?420:800L*retries);
    }
    void rearm(long delay){
        int ticket=seq, t=audio.token;
        h.postDelayed(()->{
            if(ticket!=seq||t!=audio.token||next!=null||busy||listening||keyboard!=null)return;
            if(!continuous()){if(conversation)stopConversation("Conversation ruk gayi.");return;}
            voice=true;listen();
        },delay);
    }
    int seq,utterance; boolean voice, listening, busy, wakeReady;
    TextToSpeech tts; boolean ttsReady;
    Runnable afterSpeech;
    interface Next{void take(String answer);}
    Next next; String question=""; boolean confirming,phone,limited;
    @Override public void onCreate(){
        super.onCreate();vault=new Vault(this);audio=new AudioInput(this);
        tts=new TextToSpeech(this,s->{
            ttsReady=s==TextToSpeech.SUCCESS;
            if(ttsReady)tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                public void onStart(String id){}
                public void onError(String id){onDone(id);}
                public void onDone(String id){h.post(()->spoken(id));}
            });
        });
    }
    boolean allowed(String name){return Build.VERSION.SDK_INT<23||checkSelfPermission(name)==PackageManager.PERMISSION_GRANTED;}
    boolean pref(String key){return vault.prefs.getBoolean(key,false);}
    boolean cloud(String kind){return vault.hasKey()&&pref(kind);}
    String lang(){return vault.prefs.getString("language","auto");}
    String prompt(String name){return Languages.prompt(lang().equals("auto")&&!detected.isEmpty()?detected:lang(),name);}
    boolean locked(){return ((KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked();}
    void update(){if(ui!=null)ui.refresh();}
    void status(String msg){state=msg;update();}
    void say(String text,Runnable done){
        afterSpeech=done;
        String tag=String.valueOf(++utterance);
        if(ttsReady&&!text.isEmpty()&&(!pref("mute")||phone)){
            String use=lang().equals("auto")?(detected.isEmpty()?"hi":detected):lang();
            Locale locale=Locale.forLanguageTag(Languages.tag(use));
            try{
                if(tts.setLanguage(locale)<0)tts.setLanguage(Locale.ENGLISH);
                String clipped=text.length()>300?text.substring(0,300):text;
                if(tts.speak(clipped,TextToSpeech.QUEUE_FLUSH,null,tag)==TextToSpeech.SUCCESS){
                    h.postDelayed(()->spoken(tag),Math.max(5500,clipped.length()*115L));return;
                }
            }catch(Exception ignored){}
        }
        h.postDelayed(()->spoken(tag),250);
    }
    void spoken(String id){
        if(!id.equals(String.valueOf(utterance))||afterSpeech==null)return;
        Runnable r=afterSpeech;afterSpeech=null;int id0=seq;
        h.postDelayed(()->{if(id0==seq)r.run();},300);
    }
    void interrupt(){
        seq++;utterance++;afterSpeech=null;partial="";chatTurn=false;
        if(keyboard!=null){VoiceKeyboard pad=keyboard;keyboard=null;pad.cancelled();}
        if(tts!=null&&ttsReady)tts.stop();
        audio.stop();listening=false;wakeReady=false;busy=false;
        next=null;question="";confirming=false;phone=false;limited=false;
    }
    void idle(){
        busy=false;listening=false;update();
        if(continuous()&&next==null&&allowed(RECORD_AUDIO))rearm(280);
        else if(session!=null&&!session.paused&&next==null&&allowed(RECORD_AUDIO))audio.wake();
        else if(session==null)audio.release();
    }
    void abort(String s){record(s);interrupt();if(controls!=null)controls.forgetDraft();status(s);idle();}
    void finish(String msg){
        if(next!=null){next=null;question="";confirming=false;phone=false;}
        record(msg.isEmpty()?"Theek hai.":msg);
        lastReply=msg;listening=false;status(msg.isEmpty()?"Bolo na":msg);
        if(ui==null&&!voice&&!msg.isEmpty())Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();
        if(voice&&!msg.isEmpty())say(msg,this::idle);else idle();
    }
    void beginSession(){interrupt();status("Wake word taiyaar ho raha hai…");idle();}
    void endSession(){clearChat();conversation=false;retries=0;interrupt();if(controls!=null)controls.forgetDraft();audio.release();status("Hands-free off");}
    void armed(){wakeReady=true;if(state.startsWith("Wake word"))state="Hey Kitty bolo";update();}
    void wakeFailed(){
        if(session!=null){session.stopSelf();h.postDelayed(()->{if(session==null)status("Mic start nahi hua. Doosra recording app band karke phir try karo.");},700);}
    }
    void woke(){
        if(session==null||session.paused)return;
        interrupt();voice=true;
        limited=locked();
        if(session.wakeChat&&!limited){clearChat();conversation=true;session.refresh();lastReply="";retries=0;}
        String greeting=lang().equals("hi")||lang().equals("auto")?"बोलो ना":prompt("hello");
        busy=true;status(greeting);say(greeting,this::listen);
    }
    void tap(){
        if(listening){if(conversation&&session!=null)micOff("Mic band kiya.");else abort("Rok diya.");return;}
        if(session!=null&&session.paused&&!phone)return;
        if(next==null)interrupt();
        else {utterance++;afterSpeech=null;if(ttsReady)tts.stop();}
        voice=true;listen();
    }
    void listen(){
        if((locked()&&!phone&&!limited)||(!phone&&session!=null&&session.paused)){abort("Pehle unlock karo.");return;}
        if(!allowed(RECORD_AUDIO)){abort("Setup se mic allow karo.");return;}
        if(ui==null&&session==null){abort("Hands-free on karo.");return;}
        busy=true;listening=true;wakeReady=false;partial="";
        status(next==null?(continuous()?"Sun rahi hoon…":"Listening…"):question);
        int current=seq;audio.listen(phone);
        int t=audio.token;
        h.postDelayed(()->{if(seq==current&&audio.token==t&&listening)retryVoice(false,"Voice timeout. Phir bolo.");},phone?9000:cloud("cloudStt")&&!limited?41000:18000);
    }
    void missed(String error){abort(phone?"Phone app se answer karo.":error);}
    void heard(String line){
        retries=0;partial="";
        if(line.trim().isEmpty())retryVoice(true,"Phir se bolo.");else input(line,true);
    }
    void waitReply(String q,boolean confirm,boolean incoming,Next action){
        if(!incoming)record(q);question=q;confirming=confirm;phone=incoming;next=action;busy=false;listening=false;status(q);
        int ticket=seq;
        if(voice&&allowed(RECORD_AUDIO)&&(ui!=null||session!=null)){
            if(incoming&&!ttsReady){abort("Phone app se answer karo.");return;}
            say(q,()->{if(next==action)listen();});
        }else if(ui==null){
            if(!q.isEmpty())Toast.makeText(this,q,Toast.LENGTH_LONG).show();
            if(voice)say(q,()->{});
        }
        h.postDelayed(()->{if(seq==ticket&&next==action)abort("Time khatam. Action cancel kiya.");},incoming?17000:55000);
    }
    void ask(String q,Runnable yes){waitReply(q,true,false,a->{if(Commands.yes(a)&&!locked())yes.run();else abort("Cancel kiya.");});}
    void incoming(String name){
        interrupt();clearChat();voice=true;
        String caller=name.isEmpty()?prompt("unknown"):name;
        String msg=caller+" "+prompt("incoming");
        if(Build.VERSION.SDK_INT<26||!allowed(ANSWER_PHONE_CALLS)){status(msg);say(msg,this::idle);return;}
        waitReply(msg,true,true,a->{
            if(session!=null&&session.ringing()&&Commands.answer(a)){status("Phone app check karo.");session.accept();}
            else if(session!=null&&session.ringing()&&Commands.decline(a))session.decline();
            else status("Phone ring hone diya.");
            busy=false;update();
        });
    }
    void input(String raw,boolean byVoice){
        String text=raw.trim();
        if(text.isEmpty())return;
        Next follow=next;boolean isPhone=phone;
        if(!isPhone&&conversation&&text.length()<=80&&Commands.stopSession(text)){
            micOff("Mic band kiya.");return;
        }
        if((locked()||limited)&&!isPhone){
            boolean wasLimited=limited&&byVoice&&session!=null;
            interrupt();voice=byVoice;
            if(!wasLimited||text.length()>100){abort("Phone unlock karo.");return;}
            Kind choice=Commands.parse(text,"").kind;
            if(!simple(choice))finish("Iske liye phone unlock karo.");
            return;
        }
        if(session!=null&&session.paused&&!isPhone)return;
        interrupt();voice=byVoice;busy=true;
        if(text.length()>900||Recall.sensitive(text)){finish("Sensitive ya bahut lamba text nahi le sakti.");return;}
        if(!isPhone){transcript=text;lastReply="";}
        status("Samajh rahi hoon…");
        if(follow!=null){
            if(!isPhone)beginTurn(text);
            if(Commands.no(text)){abort(isPhone?"Phone ring hone diya.":"Cancel kiya.");return;}
            follow.take(text);return;
        }
        String context=SystemClock.elapsedRealtime()-lastTime<120000?lastApp:"";
        if(controls!=null&&pref("access")&&ui==null)context=controls.current();
        if(byVoice&&continuous()&&music()&&"youtube".equals(context)){
            // Avoid acting on lyrics or relaying them as cloud chat while a video is playing.
            Commands m=Commands.parse(text,"youtube");
            if(m.kind==Kind.PAUSE||m.kind==Kind.NEXT||m.kind==Kind.PREVIOUS||m.kind==Kind.PLAY||
                    m.kind==Kind.RESUME||m.kind==Kind.STOP||m.kind==Kind.BACK)execute(m);
            else{transcript="";finish("");}
            return;
        }
        beginTurn(text);
        String local=chat.local(text);
        if(!local.isEmpty()&&!text.matches("(?i)(?:hey )?kitty")){finish(local);return;}
        if(text.matches("(?is)^(gemini|जेमिनी|जेमिनाई)\\s+.+")){
            if(googleAI())googlePlan(text.substring(text.indexOf(' ')+1).trim(),context);
            else finish("Setup mein Gemini assistant on karo.");
            return;
        }
        Commands c=Commands.parse(text,context);
        if(c.kind==Kind.CHAT&&!c.who.isEmpty()&&c.text.isEmpty()&&Commands.needsBody(text)){
            waitReply(prompt("type"),false,false,body->execute(new Commands(Kind.CHAT,c.app,c.who,body,c.explicitSend)));
            return;
        }
        if(c.kind==Kind.NONE&&googleAI()){googlePlan(text,context);return;}
        if(c.kind==Kind.NONE&&cloud("ai")){understand(text,context);return;}
        execute(c);
    }
    void later(int id,Runnable r){h.post(()->{if(id==seq&&!locked())r.run();else if(id==seq)abort("Phone locked hai.");});}
    void googlePlan(String text,String app){
        final int id=seq;final String previous=previousReply();status("Gemini samajh raha hai…");
        io.execute(()->{
            try{
                if(!googleAI()||locked()){later(id,()->finish("Gemini off hai."));return;}
                Commands c=gemini.plan(vault.gemini(),text,app,previous);
                later(id,()->{
                    if(!googleAI()){abort("Gemini off hai.");return;}
                    if(c.kind==Kind.NONE){finish("Ek baar mein ek kaam bolo. Jaise ‘Rangabati chalao’.");return;}
                    if(c.kind==Kind.ANSWER){
                        rememberAnswer(c.text);
                        finish(c.text);return;
                    }
                    String verb=c.kind==Kind.PLAY?"gaana chalaun":c.kind==Kind.CHAT||c.kind==Kind.TYPE||c.kind==Kind.COMMENT?"draft banaun":
                        c.kind==Kind.SEARCH?"search karun":c.kind==Kind.CALL?"dialer ya call ki request karun":"kholun";
                    String label=(c.app.isEmpty()?"":Apps.label(c.app)+" ")+(c.who.isEmpty()?"":c.who+" ")+(c.text.isEmpty()?"":"“"+c.text+"” ");
                    if(ui==null&&(pref("mute")||!ttsReady||!voice||session==null||label.length()>220)){finish("Is action ko confirm karne ke liye Kitty kholo.");return;}
                    ask("Gemini • "+label+verb+"?",()->{if(googleAI())execute(c);else abort("Gemini off hai.");});
                });
            }catch(Exception e){later(id,()->finish(Gemini.error(e)));}
        });
    }
    void understand(String text,String app){
        int id=seq;status("Sarvam AI…");
        io.execute(()->{try{
            Commands c=brain.understand(vault.api(),text,app);
            later(id,()->{
                if(c.kind==Kind.QUERY||c.kind==Kind.NONE){query(text);return;}
                ask("AI • "+c.kind+" "+Apps.label(c.app)+" "+c.who+" "+c.text+". "+prompt("yes"),()->execute(c));
            });
        }catch(Exception e){later(id,()->finish(Brain.error(e)));}});
    }
    boolean simple(Kind action){
        switch(action){
            case CLOCK:finish(android.text.format.DateFormat.getTimeFormat(this).format(new Date()));return true;
            case DATE:finish(android.text.format.DateFormat.getLongDateFormat(this).format(new Date()));return true;
            case BATTERY:
                BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);
                int percent=bm==null?-1:bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                finish(percent>=0&&percent<=100?"Battery "+percent+"%":"Battery level nahi mila.");return true;
            case STOP: if(session!=null)session.stopSelf();else abort("Rok diya.");return true;
            case CANCEL:abort("Cancel kiya.");return true;
            default:return false;
        }
    }
    void execute(Commands c){
        if(locked()){abort("Pehle unlock karo.");return;}
        if(simple(c.kind))return;
        switch(c.kind){
            case DECLINE:finish("Sirf incoming call par ‘cut’ bolo.");break;
            case HELLO:if(voice){record(prompt("hello"));status(prompt("hello"));say(prompt("hello"),this::listen);}else finish(prompt("hello"));break;
            case HELP:case LIST:
                if(ui!=null){ui.page(c.kind==Kind.LIST?1:3);finish("");}
                else {launch(new Intent(this,MainActivity.class),"");finish(c.kind==Kind.LIST?"Kitty mein Memory kholo.":"Kitty mein Setup kholo.");}break;
            case OPEN:
                Intent open=Apps.open(this,c.app);
                if(open==null&&googleAI()&&!c.app.matches(Commands.APPS)){googlePlan(transcript,"");break;}
                if(launch(open,c.app))finish(Apps.label(c.app)+" khol rahi hoon.");break;
            case SAVE:saveFact(c.text);break;
            case QUERY:query(c.text);break;
            case RECALL_SEARCH:case RECALL_TYPE:reuse(c);break;
            case SEARCH:search(c.app,c.text);break;
            case PLAY:play(c.text);break;
            case PAUSE:case RESUME:case NEXT:case PREVIOUS:media(c.kind);break;
            case FIRST:screen("youtube",()->controls.play("",true));break;
            case RECALL_PLAY:
                try{
                    List<String> songs=Recall.best(vault.facts(),c.text);
                    if(songs.size()==1)play(Recall.value(songs.get(0)));
                    else waitReply("Kaunsa gaana chalaun?",false,false,this::play);
                }catch(Exception e){finish("Memory nahi khuli.");}
                break;
            case CALL:case CHAT:
                if(c.kind==Kind.CALL&&!c.who.isEmpty()){finish("SIM call ke liye naam aur ‘call karo’ bolo.");break;}
                if(c.kind==Kind.CALL&&c.text.isEmpty()||c.kind==Kind.CHAT&&c.who.isEmpty()){
                    waitReply(prompt("who"),false,false,name->{
                        if(c.kind==Kind.CALL)execute(Commands.of(Kind.CALL,"","",name));
                        else if(c.explicitSend&&c.text.isEmpty())
                            waitReply(prompt("type"),false,false,body->execute(new Commands(Kind.CHAT,c.app,name,body,true)));
                        else execute(c.withRecipient(name));
                    });break;
                }
                if(c.kind==Kind.CHAT&&!c.app.matches("whatsapp|sms")){socialFind(c.app.equals("facebook")?"messenger":c.app,c.who,true,c.text,c.explicitSend);break;}
                resolve(c);break;
            case TYPE:case COMMENT:
                if(c.text.isEmpty())dictate(c.app,c.kind==Kind.COMMENT);
                else if(c.explicitSend)screen(c.app,()->controls.type(c.app,c.text,false,"",true));
                else type(c.app,c.text,c.kind==Kind.COMMENT);break;
            case SEND:case LIKE:
                screen(c.app,()->controls.commit(c.app,c.kind==Kind.LIKE,"",c.explicitSend));break;
            case BACK:case UP:case DOWN:screen("",()->controls.move(c.kind));break;
            default:finish("Is sawaal ke liye Setup mein Gemini assistant ya Sarvam AI on karo. Phone ke commands bina key ke chalenge.");
        }
    }
    void saveFact(String text){
        if(text.isEmpty()){waitReply("Kya yaad rakhun?",false,false,this::saveFact);return;}
        if(Recall.sensitive(text)||text.length()>500){finish("Private code ya lamba note save nahi hua.");return;}
        try{
            List<String> notes=vault.facts();notes.remove(text);
            if(notes.size()>=500){finish("Memory full hai. Pehle kuch notes delete karo.");return;}
            notes.add(0,text);vault.save(notes);finish(prompt("saved"));if(ui!=null)ui.notesChanged();
        }catch(Exception ex){finish("Memory save nahi hui. Phone ka storage check karo.");}
    }
    void query(String q){
        if(q.isEmpty()){waitReply("Memory mein kya khojun?",false,false,this::query);return;}
        try{
            List<String> facts=Recall.best(vault.facts(),q);
            if(facts.isEmpty()&&googleAI()){googlePlan(q,"");return;}
            if(facts.isEmpty()&&!cloud("ai")){
                finish(q.matches("(?iu).*(mera |mer[ei] |my |मेरा |मेरी |मेरे |ମୋ ).*")?Recall.reply(facts):"Is sawaal ke liye Setup mein Gemini assistant ya Sarvam AI on karo.");return;
            }
            if(!facts.isEmpty()&&!cloud("rag")){finish(Recall.reply(facts));return;}
            int id=seq;String previous=facts.isEmpty()?previousReply():"";status("Sarvam AI…");
            io.execute(()->{
                try{String answer=brain.answer(vault.api(),q,facts,previous);later(id,()->{if(facts.isEmpty()&&cloud("ai")&&!googleAI())rememberAnswer(answer);finish(answer);});}
                catch(Exception ex){later(id,()->finish(facts.isEmpty()?Brain.error(ex):Recall.reply(facts)));}
            });
        }catch(Exception e){finish("Memory nahi khuli.");}
    }
    void reuse(Commands c){
        try{
            List<String> facts=Recall.best(vault.facts(),c.text);
            if(facts.size()!=1){finish(facts.isEmpty()?"Note nahi mila.":"Ek se zyada notes mile. Poora naam bolo.");return;}
            String t=Recall.value(facts.get(0));
            ask((c.kind==Kind.RECALL_SEARCH?"Search karun? ":"Likhun? ")+t,()->{if(c.kind==Kind.RECALL_SEARCH)search(c.app,t);else type(c.app,t,false);});
        }catch(Exception e){finish("Memory nahi khuli.");}
    }
    boolean launch(Intent i,String app){
        if(i==null){finish("App nahi mili. Install ya naam check karo.");return false;}
        try{
            if(ui==null&&(controls==null||!pref("access"))&&session!=null){session.offer(i);finish("Notification par tap karo.");return false;}
            Context launchFrom=ui!=null?ui:controls!=null&&pref("access")?controls:this;
            if(!(launchFrom instanceof Activity))i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            launchFrom.startActivity(i);
            if(!app.isEmpty()){lastApp=app;lastTime=SystemClock.elapsedRealtime();}
            return true;
        }catch(RuntimeException e){finish("App open nahi hui. Install aur permissions check karo.");return false;}
    }
    boolean music(){
        AudioManager manager=(AudioManager)getSystemService(AUDIO_SERVICE);
        return manager!=null&&manager.isMusicActive();
    }
    void media(Kind action){
        int key=action==Kind.PAUSE?KeyEvent.KEYCODE_MEDIA_PAUSE:action==Kind.RESUME?KeyEvent.KEYCODE_MEDIA_PLAY:
            action==Kind.NEXT?KeyEvent.KEYCODE_MEDIA_NEXT:KeyEvent.KEYCODE_MEDIA_PREVIOUS;
        try{
            AudioManager manager=(AudioManager)getSystemService(AUDIO_SERVICE);
            manager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));
            manager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));
            finish("");
        }catch(RuntimeException ex){finish("Media control nahi chala. Player check karo.");}
    }
    void play(String query){
        if(query.isEmpty()){waitReply("Kaunsa gaana chalaun?",false,false,this::play);return;}
        String link=YouTube.videoId(query);
        if(!link.isEmpty()){if(launch(YouTube.watch(this,link),"youtube"))finish("");return;}
        boolean access=controls!=null&&pref("access");
        Intent i=access?Apps.search(this,"youtube",query):Apps.play(this,query);
        if(!launch(i,"youtube"))return;
        if(access&&YouTube.PKG.equals(i.getPackage()))controls.play(query,false);
        else if(Intent.ACTION_VIEW.equals(i.getAction()))finish(access?"YouTube app nahi mili. Video chuno.":"Auto-play ke liye Setup mein Screen controls on karo.");
        else finish("");
    }
    void search(String app,String q){
        if(q.isEmpty()){waitReply(prompt("search"),false,false,v->search(app,v));return;}
        if(Commands.social(app)){socialFind(app,q,false,"",false);return;}
        if(launch(Apps.search(this,app,q),app))finish("");
    }
    boolean available(){
        if(controls!=null&&pref("access"))return true;
        finish("Setup mein Screen controls allow karo. Phir se command bolo.");return false;
    }
    void screen(String app,Runnable r){
        if(!available())return;
        if(ui!=null)ui.moveTaskToBack(true);
        int id=seq;
        h.postDelayed(()->{if(seq==id){if(locked()||controls==null||!pref("access"))abort("Screen available nahi hai.");else r.run();}},ui==null?100:700);
    }
    void socialFind(String app,String who,boolean inbox,String body,boolean send){
        if(!available())return;
        if(!controls.current().equals(app)&&!launch(Apps.open(this,app),app))return;
        controls.find(app,who,inbox,body,send);
    }
    void dictateTo(String app,String who){
        waitReply(prompt("type"),false,false,text->{
            Commands c=Commands.parse(text,app);
            String t=c.kind==Kind.TYPE&&!c.text.isEmpty()?c.text:text;
            screen(app,()->controls.type(app,t,false,who,false));
        });
    }
    void dictate(String app,boolean comment){
        waitReply(prompt("type"),false,false,text->{
            Commands c=Commands.parse(text,app);
            type(app,c.kind==Kind.TYPE&&!c.text.isEmpty()?c.text:text,comment);
        });
    }
    void type(String app,String text,boolean comment){screen(app,()->controls.type(app,text,comment,"",false));}
    void draft(String app,String text,String who,boolean send){
        if(!pref("access")||controls==null){finish("Draft check karo.");return;}
        controls.rememberDraft(app,text,who);
        if(send)controls.commit(app,false,text,true);
        else finish(continuous()?"Draft ready. Bhejna hai toh ‘bhej do’ bolo.":session!=null?"Draft ready. ‘Hey Kitty’ ke baad ‘bhej do’ bolo.":"Draft ready. Check karke Send dabao.");
    }
    void resolve(Commands c){
        String who=c.kind==Kind.CALL?c.text:c.who;
        if(People.safeNumber(who).isEmpty()&&!allowed(READ_CONTACTS)){
            if(ui!=null)ui.permission(READ_CONTACTS,()->resolve(c));
            else finish("Setup mein Contacts allow karo ya number bolo.");return;
        }
        int ticket=seq;status("Contact khoj rahi hoon…");
        io.execute(()->{try{
            List<People> hits=People.find(this,who);
            later(ticket,()->choose(hits,c,who));
        }catch(Exception e){later(ticket,()->finish("Contacts check karo."));}});
    }
    void choose(List<People> hits,Commands c,String who){
        if(hits.isEmpty()){finish("Contact nahi mila. Poora naam ya number bolo.");return;}
        if(hits.size()>3){finish("Kaafi contacts mile. Poora naam bolo.");return;}
        if(hits.size()==1){
            People p=hits.get(0);
            if(c.kind==Kind.CHAT&&!People.familiar(p.name).equals(People.familiar(who))&&!People.allowed(People.safeNumber(who)))
                ask(p.name+" "+p.tail()+" ki chat kholun?",()->person(p,c));
            else person(p,c);return;
        }
        StringBuilder q=new StringBuilder("Kaunsa number? ");
        for(int i=0;i<hits.size();i++)q.append(i+1).append(". ").append(hits.get(i).name).append(" ").append(hits.get(i).tail()).append(". ");
        waitReply(q.toString(),false,false,reply->{
            String x=reply.trim().toLowerCase(Locale.ROOT);
            int i=x.matches("1|one|ek|एक|पहला|pehla")?0:x.matches("2|two|do|दो|दूसरा|dusra")?1:x.matches("3|three|teen|तीन|तीसरा")?2:-1;
            if(i<0||i>=hits.size())finish("Contact select nahi hua.");else person(hits.get(i),c);
        });
    }
    void person(People p,Commands c){
        if(c.kind==Kind.CALL){
            ask(p.name+" "+(p.name.equals(p.number)?"":p.tail())+" ko SIM call karun?",()->{
                if(launch(new Intent(allowed(CALL_PHONE)?Intent.ACTION_CALL:Intent.ACTION_DIAL,Uri.fromParts("tel",p.number,null)),""))finish("");
            });return;
        }
        if(c.app.equals("sms")){
            if(c.text.isEmpty()){waitReply(prompt("type"),false,false,v->person(p,Commands.of(Kind.CHAT,"sms",c.who,v)));return;}
            if(launch(Apps.sms(p,c.text),"sms"))finish("SMS check karke Send dabao.");return;
        }
        if(c.text.isEmpty()&&c.explicitSend){
            waitReply(prompt("type"),false,false,v->person(p,new Commands(Kind.CHAT,"whatsapp",c.who,v,true)));return;
        }
        if(c.explicitSend&&!c.text.isEmpty()&&pref("access")&&controls!=null&&!pref("quick")&&ui!=null&&(!voice||session==null||!ttsReady||pref("mute"))){
            ask("WhatsApp par "+p.name+" ko “"+c.text+"” bhejun?",()->openChat(p,c,true));return;
        }
        openChat(p,c,false);
    }
    void openChat(People p,Commands c,boolean approved){
        if(controls!=null)controls.forgetDraft();
        if(!launch(Apps.chat(this,p,c.text),"whatsapp"))return;
        if(!pref("access")||controls==null){finish(c.text.isEmpty()?"WhatsApp check karo.":"Draft check karke Send dabao.");return;}
        if((!voice||session==null)&&c.text.isEmpty()){finish("Chat khulne ke baad ‘likho’ bolo.");return;}
        boolean[] wrote={false};
        controls.waitFor("whatsapp",20,"Chat verify nahi hui. WhatsApp check karo.",pg->{
            if(pg.person(p.name,true)==null&&pg.person(p.number,true)==null)return false;
            if(!c.text.isEmpty()&&c.explicitSend&&!pg.verifiedHeader(p.name))return false;
            android.view.accessibility.AccessibilityNodeInfo e=pg.edit(false,false);if(e==null)return false;
            if(!c.text.isEmpty()&&!ScreenControl.content(e).equals(c.text)){
                if(!wrote[0]&&pg.verifiedHeader(p.name)&&ScreenControl.content(e).isEmpty()){
                    wrote[0]=true;ScreenControl.fill(e,c.text);
                }
                return false;
            }
            if(!c.text.isEmpty()&&c.explicitSend&&pg.button(ScreenControl.SEND,"send|send_button|send_message_button")==null)return false;
            if(c.text.isEmpty()&&ScreenControl.content(e).isEmpty())dictateTo("whatsapp",p.name);
            else if(c.text.isEmpty())finish("Purana draft hai. Chat check karo.");
            else if(approved){
                controls.rememberDraft("whatsapp",c.text,p.name);
                controls.commit("whatsapp",false,c.text,true,p.name);
            }else draft("whatsapp",c.text,p.name,c.explicitSend);
            return true;
        });
    }
}
