package in.kitty.voice;

import android.content.*;
import android.inputmethodservice.InputMethodService;
import android.os.*;
import android.speech.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import static in.kitty.voice.Art.*;

/** Dictation is isolated from command parsing. An explicit tap inserts the preview. */
public final class VoiceKeyboard extends InputMethodService {
    private Kitty k;
    private SpeechRecognizer speech;
    private TextView preview,talk,insert;
    private String pending="";
    private int generation;
    private InputConnection target;
    @Override public void onCreate(){super.onCreate();k=(Kitty)getApplication();}
    @Override public boolean onEvaluateFullscreenMode(){return false;}
    static boolean permitted(EditorInfo e){
        if(e==null||e.packageName==null||e.packageName.isEmpty()||e.packageName.equals("in.kitty.voice"))return false;
        int t=e.inputType,variation=t&InputType.TYPE_MASK_VARIATION;
        if((t&InputType.TYPE_MASK_CLASS)!=InputType.TYPE_CLASS_TEXT)return false;
        if(variation!=InputType.TYPE_TEXT_VARIATION_NORMAL&&variation!=InputType.TYPE_TEXT_VARIATION_SHORT_MESSAGE&&
           variation!=InputType.TYPE_TEXT_VARIATION_LONG_MESSAGE&&variation!=InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT&&
           variation!=InputType.TYPE_TEXT_VARIATION_EMAIL_SUBJECT&&variation!=InputType.TYPE_TEXT_VARIATION_FILTER)return false;
        String hints=(e.hintText+" "+e.fieldName+" "+e.label).replace('_',' ').toLowerCase(Locale.ROOT);
        return !Recall.sensitive(hints)&&!hints.matches("(?s).*(payment|upi|account number|debit|credit|card number|verification|security code|log in|username|sign in|one.time|phone number|bank).*");
    }
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView label(String value,int ink,int sp){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(ink);t.setTextSize(sp);
        t.setGravity(Gravity.CENTER);t.setPadding(dp(4),dp(7),dp(4),dp(7));return t;
    }
    TextView key(LinearLayout row,String title,boolean primary,Runnable r){
        TextView v=label(title,primary?BG:TEXT,15);
        v.setBackground(shape(primary?MINT:PANEL,dp(15),LINE));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);
        lp.setMargins(dp(3),0,dp(3),0);row.addView(v,lp);v.setOnClickListener(t->r.run());
        return v;
    }
    @Override public View onCreateInputView(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setBackgroundColor(BG);
        box.setPadding(dp(10),dp(7),dp(10),dp(16));
        box.addView(label("Kitty Voice  ·  "+Languages.shortName(k.lang()),MINT,13));
        preview=label("Speak dabao, phir text bolo.",TEXT,16);preview.setMinHeight(dp(75));preview.setMaxLines(5);
        preview.setMovementMethod(new android.text.method.ScrollingMovementMethod());box.addView(preview);
        LinearLayout row=new LinearLayout(this);box.addView(row);
        key(row,"Keyboard",false,()->{clear();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();});
        talk=key(row,"Speak",true,this::mic);
        insert=key(row,"Insert",false,this::apply);ready(false);
        return box;
    }
    void ready(boolean yes){insert.setEnabled(yes);insert.setAlpha(yes?1f:.45f);}
    @Override public void onStartInput(EditorInfo e,boolean restarting){super.onStartInput(e,restarting);clear();}
    @Override public void onStartInputView(EditorInfo e,boolean restarting){
        super.onStartInputView(e,restarting);clear();
        if(preview!=null)preview.setText(permitted(e)?"Speak dabao. Check karke Insert karo.":"Yahaan doosra keyboard chuno.");
    }
    @Override public void onFinishInputView(boolean finishing){clear();super.onFinishInputView(finishing);}
    @Override public void onFinishInput(){clear();super.onFinishInput();}
    @Override public void onWindowHidden(){clear();super.onWindowHidden();}
    @Override public void onDestroy(){clear();super.onDestroy();}
    void resetMic(){
        generation++;
        if(speech!=null){
            SpeechRecognizer old=speech;speech=null;
            try{old.cancel();old.destroy();}catch(Exception ignored){}
        }
        if(talk!=null)talk.setText("Speak");
    }
    void cancelled(){resetMic();pending="";target=null;if(preview!=null){preview.setText("Speak dabao.");ready(false);}}
    void clear(){
        cancelled();
        if(k!=null&&k.keyboard==this){k.keyboard=null;k.idle();}
    }
    boolean sameTarget(){return target!=null&&target==getCurrentInputConnection()&&permitted(getCurrentInputEditorInfo())&&!k.locked()&&isInputViewShown();}
    void fail(String s){clear();if(preview!=null)preview.setText(s);}
    void mic(){
        if(speech!=null){fail("Rok diya.");return;}
        if(k.locked()||!permitted(getCurrentInputEditorInfo())){fail("Yahaan doosra keyboard chuno.");return;}
        if(!k.allowed(android.Manifest.permission.RECORD_AUDIO)){fail("Kitty → Setup mein Microphone allow karo.");return;}
        if(!SpeechRecognizer.isRecognitionAvailable(this)){fail("Android speech service nahi mili.");return;}
        if(k.phone||k.session!=null&&k.session.paused||k.next!=null){fail("Pehle Kitty ka sawaal ya call poora karo.");return;}
        k.interrupt();k.keyboard=this;pending="";ready(false);target=getCurrentInputConnection();
        preview.setText("Mic taiyaar ho raha hai…");talk.setText("Stop");
        int id=++generation;
        k.audio.mic.execute(()->k.h.post(()->{if(id==generation)record(id);}));
        k.h.postDelayed(()->{if(id==generation)fail("Time khatam. Phir se bolo.");},20000);
    }
    void record(int id){
        if(!sameTarget()){fail("Field badli. Phir se bolo.");return;}
        try{
            speech=SpeechRecognizer.createSpeechRecognizer(this);
            speech.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){if(id==generation)preview.setText("Bolo…");}
                public void onBeginningOfSpeech(){}
                public void onRmsChanged(float v){}
                public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){if(id==generation)preview.setText("Likh rahi hoon…");}
                public void onEvent(int i,Bundle b){}
                public void onPartialResults(Bundle b){}
                public void onError(int e){if(id==generation)fail("Awaaz nahi mili. Phir se try karo.");}
                public void onResults(Bundle b){
                    if(id!=generation)return;
                    List<String> lines=b==null?null:b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String s=lines==null||lines.isEmpty()||lines.get(0)==null?"":lines.get(0).trim();
                    if(!sameTarget()||s.isEmpty()||s.length()>900||Recall.sensitive(s)){fail("Text insert nahi hua.");return;}
                    resetMic();pending=s;preview.setText(s);ready(true);
                    int rev=generation;k.h.postDelayed(()->{if(rev==generation)clear();},60000);
                }
            });
            speech.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,Languages.tag(k.lang()))
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1));
        }catch(Exception e){fail("Mic nahi chala. Kitty mein permission check karo.");}
    }
    static boolean commit(InputConnection target,EditorInfo info,String words){
        if(target==null||!permitted(info)||words.trim().isEmpty()||words.length()>900||Recall.sensitive(words))return false;
        try{
            CharSequence selected=target.getSelectedText(0);
            if(selected!=null&&selected.length()>0)return false;
            target.finishComposingText();
            return target.commitText(words,1);
        }catch(RuntimeException stale){return false;}
    }
    void apply(){
        boolean ok=sameTarget()&&commit(target,getCurrentInputEditorInfo(),pending);
        clear();preview.setText(ok?"Text daal diya.":"Cursor rakho aur phir se try karo.");
    }
}
