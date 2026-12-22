package in.kitty.voice;

import android.app.*;
import android.content.*;
import android.os.*;
import android.telephony.*;
import android.telecom.TelecomManager;
import static android.Manifest.permission.*;

/** Started only from a visible activity. No boot receiver or automatic restart. */
public final class VoiceSession extends Service {
    static final String CHANNEL="kitty_mic_v1";
    static final int ID=17;
    Kitty k;TelephonyManager tm;NotificationManager nm;PhoneStateListener listener;
    boolean paused,incoming,registered,otherCall,wakeChat;
    int generation;
    String handle="";
    long arrived;
    final BroadcastReceiver screen=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(k.session==VoiceSession.this&&k.conversation){
                k.micOff("Screen band hai.");
            }
        }
    };
    void refresh(){
        try{if(k.session==this)nm.notify(ID,notification());}catch(RuntimeException ignored){}
    }
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onCreate(){
        super.onCreate();k=(Kitty)getApplication();nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        IntentFilter off=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,off,RECEIVER_NOT_EXPORTED);else registerReceiver(screen,off);
        tm=(TelephonyManager)getSystemService(TELEPHONY_SERVICE);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Hands-free voice",NotificationManager.IMPORTANCE_LOW));
    }
    int flags(){return PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0);}
    PendingIntent main(){return PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class),flags());}
    Notification.Builder builder(){return Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);}
    Notification notification(){
        return builder().setSmallIcon(R.drawable.mic).setContentTitle(k.conversation?"Kitty • Conversation":"Kitty • Hands-free")
            .setContentText(paused?"Call mode":k.conversation?"Mic on • “Bas Kitty” ya Stop":"Bolo “Hey Kitty”").setOngoing(true).setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(main())
            .addAction(R.drawable.mic,"Speak",PendingIntent.getService(this,2,new Intent(this,VoiceSession.class).setAction("listen"),flags()))
            .addAction(R.drawable.mic,"Stop",PendingIntent.getService(this,3,new Intent(this,VoiceSession.class).setAction("stop"),flags())).build();
    }
    void offer(Intent i){
        try{
            PendingIntent tap=PendingIntent.getActivity(this,8,i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),flags()|PendingIntent.FLAG_ONE_SHOT);
            Notification.Builder b=builder().setSmallIcon(R.drawable.mic).setContentTitle("Kitty • Tap to continue")
                .setContentText("Apna command poora karne ke liye tap karo.").setAutoCancel(true)
                .setContentIntent(tap).setVisibility(Notification.VISIBILITY_PRIVATE);
            if(Build.VERSION.SDK_INT>=26)b.setTimeoutAfter(20000);
            nm.notify(18,b.build());k.h.postDelayed(()->tap.cancel(),20000);
        }catch(RuntimeException ignored){}
    }
    @Override public int onStartCommand(Intent i,int flags,int startId){
        String a=i==null?"":i.getAction();
        if("stop".equals(a)){stopSelf();return START_NOT_STICKY;}
        try{startForeground(ID,notification());}catch(RuntimeException e){k.status("Hands-free start nahi hua. Mic permission check karo.");stopSelf();return START_NOT_STICKY;}
        boolean immediate="conversation".equals(a)&&!k.locked()&&k.allowed(RECORD_AUDIO);
        if(k.session!=this){
            k.session=this;wakeChat="wake_conversation".equals(a);
            if(!immediate)k.beginSession();
            watch();
        }
        if(immediate&&!paused)k.startConversation();
        if("listen".equals(a)&&!paused&&!k.locked())k.tap();
        return START_NOT_STICKY;
    }
    @SuppressWarnings("deprecation") void watch(){
        if(registered){try{tm.listen(listener,PhoneStateListener.LISTEN_NONE);}catch(RuntimeException ignored){}registered=false;}
        if(k.pref("calls")&&k.allowed(READ_PHONE_STATE)&&tm!=null){
            listener=new PhoneStateListener(){@Override public void onCallStateChanged(int state,String number){if(k.session==VoiceSession.this&&k.pref("calls"))stateChanged(state,number);}};
            try{tm.listen(listener,PhoneStateListener.LISTEN_CALL_STATE);registered=true;}catch(RuntimeException ex){k.status("Phone state unavailable hai.");}
        }else if(paused){otherCall=false;paused=false;incoming=false;refresh();generation++;k.abort("Call mode off");}
    }
    void caller(String number){
        handle=number;arrived=SystemClock.elapsedRealtime();
        long id=arrived;k.h.postDelayed(()->{if(arrived==id)handle="";},18000);
    }
    @SuppressWarnings("deprecation") boolean ringing(){
        try{return k.session==this&&incoming&&k.pref("calls")&&tm.getCallState()==TelephonyManager.CALL_STATE_RINGING;}
        catch(Exception e){return false;}
    }
    private void stateChanged(int state,String number){
        if(state==TelephonyManager.CALL_STATE_RINGING){
            if(incoming||otherCall)return;
            incoming=true;paused=true;k.conversation=false;refresh();int id=++generation;
            if(number!=null&&!number.isEmpty())caller(number);
            k.interrupt();k.status("Incoming call…");
            k.h.postDelayed(()->{
                if(id!=generation||!ringing())return;
                String phone=SystemClock.elapsedRealtime()-arrived<15000?handle:"";
                k.io.execute(()->{
                    String name=People.lookup(this,phone);
                    k.h.post(()->{if(id==generation&&ringing())k.incoming(name);});
                });
            },700);
        }else if(state==TelephonyManager.CALL_STATE_OFFHOOK){
            otherCall=true;incoming=false;paused=true;generation++;handle="";
            k.interrupt();k.status("Call chal rahi hai • Mic paused");
        }else if(state==TelephonyManager.CALL_STATE_IDLE&&paused){
            otherCall=false;
            paused=false;incoming=false;refresh();generation++;handle="";
            k.abort("Call khatam.");
        }
    }
    @SuppressWarnings("deprecation") void accept(){
        if(!ringing()||Build.VERSION.SDK_INT<26||!k.allowed(ANSWER_PHONE_CALLS)){k.status("Phone app se answer karo.");return;}
        try{
            ((TelecomManager)getSystemService(TELECOM_SERVICE)).acceptRingingCall();
            k.h.postDelayed(()->{if(ringing())k.status("Phone app se answer karo.");},1300);
        }catch(RuntimeException e){k.status("Phone app se answer karo.");}
    }
    @SuppressWarnings("deprecation") void decline(){
        if(!ringing()||otherCall||Build.VERSION.SDK_INT<28||!k.allowed(ANSWER_PHONE_CALLS)){
            k.status("Phone app se decline karo.");return;
        }
        try{
            TelecomManager manager=(TelecomManager)getSystemService(TELECOM_SERVICE);
            if(!ringing()||otherCall||manager==null||!manager.endCall())k.status("Phone app se decline karo.");
            else k.status("Call decline request bheji.");
        }catch(RuntimeException ex){k.status("Phone app se decline karo.");}
    }
    @Override public void onDestroy(){
        unregisterReceiver(screen);generation++;if(registered)try{tm.listen(listener,PhoneStateListener.LISTEN_NONE);}catch(Exception ignored){}
        if(k.session==this){k.session=null;k.endSession();}
        nm.cancel(18);stopForeground(true);super.onDestroy();
    }
}
