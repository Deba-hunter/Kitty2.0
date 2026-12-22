package in.kitty.voice;

import android.media.*;
import android.content.*;
import android.os.*;
import android.speech.*;
import org.json.*;
import org.vosk.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class AudioInput {
    final Kitty k;
    final ExecutorService mic=Executors.newSingleThreadExecutor();
    volatile int token;
    SpeechRecognizer sr;
    Model model;
    AudioInput(Kitty k){this.k=k;}
    void stop(){
        token++;if(sr!=null){try{sr.cancel();sr.destroy();}catch(Exception ignored){}sr=null;}
    }
    void release(){
        stop();mic.execute(()->{if(model!=null){model.close();model=null;}});
    }
    private void run(int t,Runnable r){k.h.post(()->{if(t==token)r.run();});}
    void listen(boolean answer){
        stop(); int t=token;
        if(k.cloud("cloudStt")&&!answer&&!k.limited&&!k.locked()){capture(t,1);return;}
        if(!SpeechRecognizer.isRecognitionAvailable(k)){capture(t,2);return;}
        // Serialize with termination of wake-word AudioRecord.
        mic.execute(()->run(t,()->system(t,answer)));
    }
    void system(final int t,boolean answer){
        try{
            sr=SpeechRecognizer.createSpeechRecognizer(k);
            sr.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle a){if(t==token)k.status("Listening…");}
                public void onBeginningOfSpeech(){}
                @Override public void onLanguageDetection(Bundle b){
                    if(t!=token||!k.lang().equals("auto")||Build.VERSION.SDK_INT<34||b==null)return;
                    String lang=b.getString(SpeechRecognizer.DETECTED_LANGUAGE,"");
                    if(!lang.isEmpty())k.detected=Locale.forLanguageTag(lang).getLanguage();
                }
                public void onRmsChanged(float v){}
                public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){if(t==token)k.status("Samajh rahi hoon…");}
                public void onEvent(int i,Bundle a){}
                public void onPartialResults(Bundle b){
                    if(t!=token||b==null||k.limited||k.locked()||answer||k.confirming||k.ui==null)return;
                    List<String> words=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(words==null||words.isEmpty())return;
                    String s=words.get(0);if(s==null||s.length()>900||Recall.sensitive(s))return;
                    k.partial=s;k.update();
                }
                public void onResults(Bundle b){
                    if(t!=token)return;
                    List<String> options=b==null?null:b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(options==null||options.isEmpty()||options.get(0)==null)k.retryVoice(true,"Awaaz clear nahi thi.");
                    else k.heard(options.get(0));
                }
                public void onError(int e){
                    if(t!=token)return;
                    if(e==7||e==6||e==8||e==5||e==1||e==2||e==4){
                        k.retryVoice(e==7||e==6,e==7||e==6?"Awaaz clear nahi thi. Phir bolo.":"Voice error "+e+". Speech service check karo.");return;
                    }
                    if(k.conversation&&k.next==null){
                        k.stopConversation(e==12||e==13?"Language pack check karo.":"Voice error "+e+". Mic band kiya.");return;
                    }
                    k.missed(e==7||e==6?"Awaaz clear nahi thi. Phir bolo.":e==12||e==13?"Language pack nahi mila. Setup mein language badlo.":"Voice error "+e+". Mic, network ya voice service check karo.");
                }
            });
            Intent in=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,Languages.tag(k.lang()))
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,!answer&&!k.limited&&k.ui!=null)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE,k.getPackageName());
            if(k.lang().equals("auto")&&Build.VERSION.SDK_INT>=34)in.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION,true)
                .putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,RecognizerIntent.LANGUAGE_SWITCH_BALANCED);
            sr.startListening(in);
        }catch(RuntimeException e){k.retryVoice(false,"Phone ki speech service nahi chali. Setup check karo.");}
    }
    private void install(String asset,File dest)throws Exception{
        String[] files=k.getAssets().list(asset);
        if(files!=null&&files.length>0){
            if(!dest.isDirectory()&&!dest.mkdirs())throw new IOException();
            for(String name:files)install(asset+"/"+name,new File(dest,name));
        }else try(InputStream in=k.getAssets().open(asset);FileOutputStream out=new FileOutputStream(dest)){
            byte[] buf=new byte[65536];int count;while((count=in.read(buf))!=-1)out.write(buf,0,count);
        }
    }
    private Model getModel() throws Exception{
        if(model==null){
            File root=new File(k.getFilesDir(),"speech15");
            File complete=new File(root,"ready");
            if(!complete.exists()){install("speech",root);if(!complete.createNewFile())throw new IOException();}
            LibVosk.setLogLevel(LogLevel.WARNINGS);
            model=new Model(root.getPath());
        }return model;
    }
    void wake(){stop();capture(token,0);}
    // Mode 0 = local wake word; 1 = opt-in isolated speech clip; 2 = local English fallback.
    private void capture(int t,int mode){
        final String language=k.lang();
        mic.execute(()->{
            if(token!=t)return;
            AudioRecord in=null;Recognizer recognizer=null;
            try{
                if(mode==0)recognizer=new Recognizer(getModel(),16000f,
                    "[\"hey kitty\",\"hello kitty\",\"hey katie\",\"hello kitty cat\",\"hey google\",\"hello there\",\"[unk]\"]");
                else if(mode==2)recognizer=new Recognizer(getModel(),16000f);
                if(t!=token)return;
                int size=Math.max(8192,AudioRecord.getMinBufferSize(16000,16,2)*2);
                in=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,size);
                if(in.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException();
                in.startRecording();
                if(in.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException();
                run(t,()->{if(mode==0)k.armed();else k.status(mode==2?"Listening • Offline English":"Listening • Saaras");});
                short[] data=new short[1280];int total=0,last=0,active=0;
                ByteArrayOutputStream buf=new ByteArrayOutputStream();
                while(t==token){
                    int n=in.read(data,0,data.length);if(n<=0)throw new IOException();total+=n;
                    if(mode==0){
                        // Partial hypotheses often contain a wake phrase that vanishes after silence.
                        if(recognizer.acceptWaveForm(data,n)&&Commands.wake(new JSONObject(recognizer.getResult()).optString("text",""))){
                            run(t,k::woke);return;
                        }
                        continue;
                    }
                    long volume=0;
                    for(int i=0;i<n;i++){
                        volume+=(long)data[i]*data[i];
                        if(mode==1){buf.write(data[i]&255);buf.write((data[i]>>8)&255);}
                    }
                    if(volume/n>350*350){last=total;active+=n;}
                    if(mode==2&&recognizer.acceptWaveForm(data,n)){
                        String result=new JSONObject(recognizer.getResult()).optString("text","");
                        if(!result.isEmpty()){run(t,()->k.heard(result));return;}
                    }
                    if(total>16000*15||(active>3000&&total-last>16000*1.1)||(last==0&&total>16000*6))break;
                }
                if(t!=token)return;
                if(mode==2){
                    String result=new JSONObject(recognizer.getFinalResult()).optString("text","");
                    run(t,()->k.heard(result));return;
                }
                if(active<2800){run(t,()->k.retryVoice(true,"Awaaz clear nahi thi."));return;}
                byte[] clip=buf.toByteArray();
                run(t,()->{k.status("Saaras • Samajh rahi hoon…");
                    k.io.execute(()->{
                        try{
                            if(token!=t)return;
                            if(!k.cloud("cloudStt")||k.locked()){run(t,()->k.missed("Voice command cancel hua."));return;}
                            JSONObject response=k.brain.transcribe(k.vault.api(),language,clip);
                            String value=response.optString("transcript",""),det=response.optString("language_code","");
                            run(t,()->{if(det.endsWith("-IN"))k.detected=det.substring(0,det.length()-3).replace("od","or");k.heard(value);});
                        }catch(Exception e){run(t,()->k.retryVoice(false,Brain.error(e)));}
                        finally{Arrays.fill(clip,(byte)0);}
                    });
                });
            }catch(Exception|LinkageError e){
                run(t,()->{if(mode==0)k.wakeFailed();else k.retryVoice(false,"Mic available nahi hai. Phir try karo.");});
            }finally{
                if(in!=null){try{in.stop();}catch(Exception ignored){}in.release();}
                if(recognizer!=null)recognizer.close();
            }
        });
    }
}
