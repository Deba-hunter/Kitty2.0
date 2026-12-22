package in.kitty.voice;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import android.view.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import android.view.accessibility.AccessibilityNodeInfo;
@RunWith(RobolectricTestRunner.class)
@Config(sdk={28,30,35}, application=Kitty.class, qualifiers="w360dp-h760dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Smoke {
   private AccessibilityNodeInfo node(MainActivity a,String id,String text,boolean edit,int top){
      AccessibilityNodeInfo n=AccessibilityNodeInfo.obtain(new View(a));
      n.setPackageName("com.whatsapp");n.setViewIdResourceName("com.whatsapp:id/"+id);
      n.setClassName(edit?"android.widget.EditText":"android.widget.TextView");
      n.setVisibleToUser(true);n.setEnabled(true);n.setEditable(edit);
      n.setBoundsInScreen(new Rect(10,top,420,top+50));n.setText(text);
      return n;
   }
   @Test public void screenMatching() throws Exception{
      try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
        MainActivity a=flow.get();
        AccessibilityNodeInfo root=node(a,"root","",false,0);root.setBoundsInScreen(new Rect(0,0,720,1440));
        AccessibilityNodeInfo title=node(a,"conversation_contact_name","Papa",false,70);
        AccessibilityNodeInfo editor=node(a,"entry","Ghar aa gaya",true,1250);
        AccessibilityNodeInfo send=node(a,"send","Send",false,1240);send.setClickable(true);
        for(AccessibilityNodeInfo n:new AccessibilityNodeInfo[]{title,editor,send})Shadows.shadowOf(root).addChild(n);
        ScreenControl.Page pg=new ScreenControl.Page(root,"whatsapp");
        assertTrue(pg.verifiedHeader("Papa"));assertFalse(pg.verifiedHeader("Mummy"));
        assertEquals("Ghar aa gaya",ScreenControl.content(pg.edit(false,false)));
        assertFalse(ScreenControl.fill(pg.edit(false,false),"overwrite"));
        assertNotNull(pg.button("send","send"));
        AccessibilityNodeInfo duplicate=node(a,"send_button","Send",false,1160);duplicate.setClickable(true);
        Shadows.shadowOf(root).addChild(duplicate);
        assertNull(new ScreenControl.Page(root,"whatsapp").button("send","send_button|send"));
        AccessibilityNodeInfo secret=node(a,"entry","",true,1080);secret.setPassword(true);
        assertFalse(ScreenControl.fill(secret,"Hello"));
        assertEquals("papa",People.familiar("पापा"));assertEquals("papa",People.familiar("ପାପା"));
        a.k.input("WhatsApp pe Papa ko message likho",false);
        assertNotNull(a.k.next);assertEquals("Kya likhun?",a.k.question);
        assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        a.k.input("nahi",false);assertNull(a.k.next);
      }
   }
   @Test public void entryAndRouting() throws Exception{
      try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
        MainActivity a=flow.get();Kitty app=a.k;
        assertFalse(app.cloud("ai"));assertFalse(app.cloud("rag"));assertFalse(app.cloud("cloudStt"));
        assertFalse(app.pref("quick")); assertNull(app.session);
        app.input("Kitty",false);assertEquals("Bolo na",a.reply.getText().toString());
        app.input("Time kya hai",false);assertFalse(app.state.isEmpty());
        app.input("Hey Kitty YouTube pe search karo",false);assertNotNull(app.next);
        app.input("Rangabati & friends",false);
        Intent i=Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(i);assertEquals("Rangabati & friends",i.getData().getQueryParameter("search_query"));
        app.input("Google pe search karo",false);app.input("Nahi",false);
        assertNull(app.next);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        app.input("Yaad rakho my password is hidden",false);assertFalse(app.vault.prefs.contains("facts"));
        app.input("Google pe weather search karo",false);
        i=Shadows.shadowOf(a).getNextStartedActivity();assertEquals("weather",i.getData().getQueryParameter("q"));
        app.input("ୟୁଟ୍ୟୁବରେ ଓଡ଼ିଆ ଗୀତ ଖୋଜ",false);
        i=Shadows.shadowOf(a).getNextStartedActivity();assertEquals("ଓଡ଼ିଆ ଗୀତ",i.getData().getQueryParameter("search_query"));
        app.input("YouTube pe Rangabati chalao",false);
        i=Shadows.shadowOf(a).getNextStartedActivity();assertEquals("Rangabati",i.getData().getQueryParameter("search_query"));
        a.page(3);a.page(0);assertNotNull(a.input);assertEquals(0,a.tab);
      }
   }
   @Test public void messagesAndCalls() throws Exception{
      try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
        MainActivity a=flow.get();Kitty app=a.k;
        People p=new People("Papa","9876543210");assertEquals("919876543210",p.whatsapp());
        assertEquals("",People.safeNumber("*123#"));assertEquals("",People.safeNumber("112"));
        String body="Papa kya kar rahe ho? & कल";
        Intent wa=Apps.chat(a,p,body);assertEquals("wa.me",wa.getData().getHost());assertEquals(body,wa.getData().getQueryParameter("text"));
        app.person(p,Commands.of(Commands.Kind.CHAT,"sms","Papa",body));
        Intent i=Shadows.shadowOf(a).getNextStartedActivity();assertEquals(Intent.ACTION_SENDTO,i.getAction());
        assertEquals("smsto",i.getData().getScheme());assertEquals(p.number,i.getData().getSchemeSpecificPart());
        assertEquals(body,i.getStringExtra("sms_body"));
        app.person(p,Commands.parse("Papa ko call karo",""));assertTrue(app.confirming);
        assertNull(Shadows.shadowOf(a).getNextStartedActivity());app.input("Nahi",false);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        app.person(p,Commands.parse("Papa ko call karo",""));app.input("Haan",false);
        i=Shadows.shadowOf(a).getNextStartedActivity();assertEquals("tel",i.getData().getScheme());assertEquals(p.number,i.getData().getSchemeSpecificPart());
        app.choose(java.util.Arrays.asList(p,new People("Papa","9988776655")),Commands.parse("Papa ko call karo",""),"Papa");
        assertTrue(app.question.contains("Kaunsa"));app.input("nahi",false);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        android.app.KeyguardManager key=(android.app.KeyguardManager)a.getSystemService(Context.KEYGUARD_SERVICE);
        Shadows.shadowOf(key).setKeyguardLocked(true);
        app.input("WhatsApp pe Papa ko bhejo Hello",false);
        assertNull(Shadows.shadowOf(a).getNextStartedActivity());assertTrue(app.state.contains("unlock"));
        Shadows.shadowOf(key).setKeyguardLocked(false);
      }
   }
   @Test public void opens() throws Exception{
      try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
        MainActivity a=flow.get();
        assertEquals("Bolo na",a.reply.getText().toString());
        for(int page:new int[]{0,1,2,3}){
           a.page(page);
           int w=720,h=1440;
           a.root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
           a.root.layout(0,0,w,h);Bitmap pic=Bitmap.createBitmap(w,h, Bitmap.Config.ARGB_8888);
           a.root.draw(new Canvas(pic));
           try(FileOutputStream out=new FileOutputStream("build/android-tests/out/screen"+page+"-"+Build.VERSION.SDK_INT+".png")){pic.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
        a.page(0);a.input.setText("YouTube pe Odia songs search karo");a.submit();
        Intent i=Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(i);assertEquals("Odia songs",i.getData().getQueryParameter("search_query"));
      }
   }
   @Implements(android.accessibilityservice.AccessibilityService.class)
   public static class TestWindow extends org.robolectric.shadows.ShadowAccessibilityService {
       static AccessibilityNodeInfo active;
       @Implementation protected AccessibilityNodeInfo getRootInActiveWindow(){return active;}
   }
   private void advance(long ms){Shadows.shadowOf(Looper.getMainLooper()).idleFor(ms,java.util.concurrent.TimeUnit.MILLISECONDS);}
   private AccessibilityNodeInfo yt(MainActivity a,String id,String text,int y){
       AccessibilityNodeInfo v=node(a,id,text,false,y);
       v.setPackageName(YouTube.PKG);v.setViewIdResourceName(YouTube.PKG+":id/"+id);v.setClickable(true);return v;
   }
   @Test public void youtubeRanking(){
      try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
          MainActivity a=flow.get();
          AccessibilityNodeInfo root=yt(a,"root","",0);root.setClickable(false);root.setBoundsInScreen(new Rect(0,0,720,1440));
          AccessibilityNodeInfo ad=yt(a,"video_title","Rangabati • Sponsored",120);
          AccessibilityNodeInfo unrelated=yt(a,"video_title","Another video • 200,000 views",180);
          AccessibilityNodeInfo shorts=yt(a,"video_title","Rangabati Shorts • 32K views",270);
          AccessibilityNodeInfo video=yt(a,"","Rangabati Official Video • 4 minutes 13 seconds • 2M views",390);
          AccessibilityNodeInfo video2=yt(a,"video_title","Rangabati Cover • 90K views",520);
          for(AccessibilityNodeInfo v:new AccessibilityNodeInfo[]{ad,unrelated,shorts,video,video2})Shadows.shadowOf(root).addChild(v);
          ScreenControl.Page p=new ScreenControl.Page(root,"youtube");
          assertEquals(video,YouTube.best(p,"Rangabati song",false).button);
          assertEquals(unrelated,YouTube.best(p,"",true).button);
          assertNull(YouTube.best(p,"Kesariya",false));
          assertTrue(YouTube.score("Tum hi ho song","Tum Hi Ho Full Song Aashiqui 2")>0);
          assertTrue(YouTube.score("केसरिया गाना","केसरिया • 5 मिनट")>0);
          assertEquals("abcdef12345",YouTube.videoId("https://youtu.be/abcdef12345?si=test"));
          assertEquals("abcdef12345",YouTube.videoId("https://m.youtube.com/watch?v=abcdef12345&t=15"));
          for(String u:new String[]{"https://youtu.be.evil.com/abcdef12345","https://other.example/?v=abcdef12345","https://www.youtube.com/watch?v=123","http://youtu.be/abcdef12345"})assertTrue(YouTube.videoId(u).isEmpty());
          a.k.input("play https://youtu.be/abcdef12345?si=test",false);
          assertEquals("https://www.youtube.com/watch?v=abcdef12345",Shadows.shadowOf(a).getNextStartedActivity().getDataString());
      }
   }
   @Test public void keyboardInsertion(){
      try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
          MainActivity a=flow.get();
          android.view.inputmethod.EditorInfo info=new android.view.inputmethod.EditorInfo();
          info.packageName="test.editor";info.inputType=android.text.InputType.TYPE_CLASS_TEXT;
          EditText e=new EditText(a);e.setText("Hello !");e.setSelection(6);
          android.view.inputmethod.BaseInputConnection c=new android.view.inputmethod.BaseInputConnection(e,true){
              @Override public android.text.Editable getEditable(){return e.getText();}
          };
          assertTrue(VoiceKeyboard.commit(c,info,"दोस्त"));assertEquals("Hello दोस्त!",e.getText().toString());
          e.setSelection(0,4);assertFalse(VoiceKeyboard.commit(c,info,"test"));e.setSelection(2);
          assertFalse(VoiceKeyboard.commit(c,info,"OTP 1234"));
          info.hintText="Enter verification code";assertFalse(VoiceKeyboard.commit(c,info,"Test"));
          info.hintText=null;info.inputType|=android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD;
          assertFalse(VoiceKeyboard.commit(c,info,"no"));assertEquals("Hello दोस्त!",e.getText().toString());
      }
   }
   @Test @Config(shadows={TestWindow.class}) public void directAndConfirmedSend(){
      try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
          org.robolectric.android.controller.ServiceController<ScreenControl> ctl=Robolectric.buildService(ScreenControl.class).create();
          MainActivity a=flow.get();Kitty k=a.k;ScreenControl controls=ctl.get();
          controls.onServiceConnected();a.set("access",true);a.set("quick",true);
          AccessibilityNodeInfo root=node(a,"root","",false,0);root.setBoundsInScreen(new Rect(0,0,720,1440));
          AccessibilityNodeInfo title=node(a,"conversation_contact_name","Papa",false,70);
          AccessibilityNodeInfo edit=node(a,"entry","",true,1250);edit.setFocused(true);
          AccessibilityNodeInfo send=node(a,"send","Send",false,1250);send.setClickable(true);
          int[] taps={0};
          Shadows.shadowOf(send).setOnPerformActionListener((action,args)->{if(action!=AccessibilityNodeInfo.ACTION_CLICK)return false;taps[0]++;edit.setText("");return true;});
          Shadows.shadowOf(edit).setOnPerformActionListener((action,args)->{
              if(action!=AccessibilityNodeInfo.ACTION_SET_TEXT)return false;
              edit.setText(args.getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE));return true;
          });
          for(AccessibilityNodeInfo v:new AccessibilityNodeInfo[]{title,edit,send})Shadows.shadowOf(root).addChild(v);
          TestWindow.active=root;
          assertEquals("whatsapp",controls.current());
          controls.type("whatsapp","Kal aana",false,"",false);advance(1000);
          assertEquals("Kal aana",edit.getText().toString());assertEquals(0,taps[0]);
          controls.commit("whatsapp",false,"",true);assertEquals(1,taps[0]);advance(600);
          controls.commit("whatsapp",false,"",true);assertEquals(1,taps[0]);
          edit.setText("Hello");controls.rememberDraft("whatsapp","Hello","Papa");edit.setText("Edited");
          controls.commit("whatsapp",false,"",true);assertEquals(1,taps[0]);assertFalse(k.confirming);
          edit.setText("Hello");controls.rememberDraft("whatsapp","Hello","Papa");title.setText("Other");
          controls.commit("whatsapp",false,"",true);assertEquals(1,taps[0]);assertFalse(k.confirming);
          title.setText("Papa");a.set("quick",false);
          controls.rememberDraft("whatsapp","Hello","Papa");controls.commit("whatsapp",false,"",true);
          assertTrue(k.confirming);assertEquals(1,taps[0]);k.input("nahi",false);assertEquals(1,taps[0]);
          controls.commit("whatsapp",false,"",true);assertTrue(k.confirming);
          title.setText("Mummy");k.input("haan",false);assertEquals(1,taps[0]);
          title.setText("Papa");controls.commit("whatsapp",false,"",true);k.input("haan",false);
          assertEquals(2,taps[0]);advance(600);
          edit.setText("Aaj");controls.rememberDraft("whatsapp","Aaj","Papa");
          controls.commit("whatsapp",false,"Aaj",true,"Papa");assertEquals(3,taps[0]);advance(600);
          edit.setText("B");controls.rememberDraft("whatsapp","B","Papa");
          controls.commit("whatsapp",false,"B",true,"Other");assertEquals(3,taps[0]);
          edit.setText("");controls.type("whatsapp","cancelled",false,"",false);k.abort("Cancelled");advance(3500);
          assertEquals("",edit.getText().toString());
          a.set("quick",false);
          k.person(new People("Papa","9876543210"),Commands.parse("Papa ko WhatsApp pe bhejo Kal milte hain",""));
          assertTrue(k.confirming);assertTrue(k.question.contains("Papa"));
          k.input("haan",false);
          Intent intent=Shadows.shadowOf(a).getNextStartedActivity();
          assertEquals("Kal milte hain",intent.getData().getQueryParameter("text"));
          assertEquals("919876543210",intent.getData().getLastPathSegment());
          advance(2000);assertEquals(4,taps[0]);
          a.set("quick",true);k.ui=null;
          k.input("Text me type karo Main ghar aa gaya",false);advance(1500);
          assertEquals("Main ghar aa gaya",edit.getText().toString());assertEquals(4,taps[0]);
          k.input("Bhej do",false);advance(1000);assertEquals(5,taps[0]);
          k.ui=a;
          TestWindow.active=null;ctl.destroy();
      }
   }
   @Test public void conversation(){
       try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
           org.robolectric.android.controller.ServiceController<VoiceSession> ctl=Robolectric.buildService(VoiceSession.class).create();
           MainActivity a=flow.get();Kitty k=a.k;
           Shadows.shadowOf(k).grantPermissions(android.Manifest.permission.RECORD_AUDIO);
           k.session=ctl.get();a.set("mute",true);
           k.session.wakeChat=true;
           k.woke();advance(700);assertTrue(k.conversation);assertTrue(k.listening);
           k.retryVoice(true,"silence");assertTrue(k.continuous());assertFalse(k.listening);
           advance(440);assertTrue(k.listening);k.heard("Kitty battery kitni hai");
           advance(1000);assertTrue(k.listening);assertTrue(k.continuous());
           k.heard("time kya hai");advance(1000);assertTrue(k.listening);
           k.input("Bas Kitty",true);advance(1000);
           assertFalse(k.conversation);assertFalse(k.listening);
           k.session=null;k.interrupt();ctl.destroy();
       }
   }

   @Test @Config(shadows={TestWindow.class}) public void youtubePlayAndCancel(){
       try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
           org.robolectric.android.controller.ServiceController<ScreenControl> service=Robolectric.buildService(ScreenControl.class).create();
           MainActivity a=flow.get();ScreenControl ctl=service.get();ctl.onServiceConnected();a.set("access",true);
           AccessibilityNodeInfo root=yt(a,"root","",0);root.setClickable(false);root.setBoundsInScreen(new Rect(0,0,720,1440));
           AccessibilityNodeInfo ad=yt(a,"video_title","Kesariya | Sponsored",150);
           AccessibilityNodeInfo first=yt(a,"video_title","Kesariya Official Video • 4 minutes",250);
           AccessibilityNodeInfo second=yt(a,"video_title","Kesariya cover • 7 minutes",600);
           int[] clicks={0,0,0};
           int index=0;
           for(AccessibilityNodeInfo v:new AccessibilityNodeInfo[]{ad,first,second}){
               int i=index++;Shadows.shadowOf(v).setOnPerformActionListener((action,args)->{clicks[i]++;return true;});
               Shadows.shadowOf(root).addChild(v);
           }
           TestWindow.active=root;ctl.play("Kesariya",false);
           advance(450);assertEquals(0,clicks[1]);advance(400);assertArrayEquals(new int[]{0,1,0},clicks);
           advance(7000);assertArrayEquals(new int[]{0,1,0},clicks);
           ctl.play("Kesariya",false);advance(420);a.k.abort("cancel");advance(4500);
           assertArrayEquals(new int[]{0,1,0},clicks);
           TestWindow.active=null;service.destroy();
       }
   }
 
   private AccessibilityNodeInfo messenger(MainActivity a,String id,String text,boolean editor,int top){
       AccessibilityNodeInfo n=node(a,id,text,editor,top);
       n.setPackageName("com.facebook.orca");
       n.setViewIdResourceName("com.facebook.orca:id/"+id);
       return n;
   }
   @Test @Config(shadows={TestWindow.class}) public void messengerConfirmation(){
       try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
           MainActivity a=flow.get();Kitty k=a.k;
           org.robolectric.android.controller.ServiceController<ScreenControl> service=Robolectric.buildService(ScreenControl.class).create();
           ScreenControl ctl=service.get();ctl.onServiceConnected();a.set("access",true);
           AccessibilityNodeInfo root=messenger(a,"root","",false,0);
           root.setBoundsInScreen(new Rect(0,0,720,1440));
           AccessibilityNodeInfo search=messenger(a,"search","",true,60);
           AccessibilityNodeInfo result=messenger(a,"user_name","Riya",false,175);
           result.setClickable(true);search.setFocused(true);
           Shadows.shadowOf(root).addChild(search);Shadows.shadowOf(root).addChild(result);
           AccessibilityNodeInfo chat=messenger(a,"thread","",false,0);
           chat.setBoundsInScreen(new Rect(0,0,720,1440));
           AccessibilityNodeInfo title=messenger(a,"thread_title","Riya",false,70);
           AccessibilityNodeInfo edit=messenger(a,"composer_input","",true,1260);
           AccessibilityNodeInfo button=messenger(a,"send_button","Send",false,1270);
           button.setClickable(true);edit.setFocused(true);
           for(AccessibilityNodeInfo n:new AccessibilityNodeInfo[]{title,edit,button})Shadows.shadowOf(chat).addChild(n);
           int[] taps={0};
           for(AccessibilityNodeInfo field:new AccessibilityNodeInfo[]{search,edit}){
               Shadows.shadowOf(field).setOnPerformActionListener((action,args)->{
                   if(action!=AccessibilityNodeInfo.ACTION_SET_TEXT)return false;
                   field.setText(args.getCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE));return true;
               });
           }
           Shadows.shadowOf(result).setOnPerformActionListener((action,args)->{
               if(action!=AccessibilityNodeInfo.ACTION_CLICK||!"Riya".contentEquals(search.getText()))return false;
               TestWindow.active=chat;return true;
           });
           Shadows.shadowOf(button).setOnPerformActionListener((action,args)->{
               if(action!=AccessibilityNodeInfo.ACTION_CLICK)return false;
               taps[0]++;edit.setText("");return true;
           });
           TestWindow.active=root;
           k.input("Riya ko Messenger pe bhejo Kal milte hain",false);advance(2400);
           assertEquals("Kal milte hain",ScreenControl.content(edit));
           assertTrue(k.confirming);assertEquals(0,taps[0]);
           k.input("Haan",false);advance(1100);assertEquals(1,taps[0]);
           assertEquals("",ScreenControl.content(edit));
           edit.setText("New");ctl.rememberDraft("messenger","New","Riya");
           ctl.commit("messenger",false,"New",true);assertTrue(k.confirming);
           title.setText("Other");k.input("Haan",false);assertEquals(1,taps[0]);
           TestWindow.active=null;service.destroy();
       }
   }
   @Test public void chatAndCommandsTogether() throws Exception{
       try(org.robolectric.android.controller.ActivityController<MainActivity> flow=Robolectric.buildActivity(MainActivity.class).setup()){
           MainActivity a=flow.get();Kitty k=a.k;
           assertTrue(k.chat.lines.isEmpty());assertEquals(View.VISIBLE,a.welcome.getVisibility());
           a.input.setText("Hi");a.submit();
           assertEquals(2,k.chat.lines.size());assertTrue(k.chat.lines.get(0).user);assertFalse(k.chat.lines.get(1).user);
           k.input("Mera naam Aadi hai",false);k.input("Mera naam kya hai?",false);
           assertEquals("Tumhara naam Aadi hai.",k.state);
           assertEquals(View.GONE,a.welcome.getVisibility());
           k.input("12 plus 8",false);k.input("aur times 3",false);
           assertEquals("20 times 3 = 60",k.state);
           a.page(2);a.page(0);assertEquals(10,k.chat.lines.size());
           int w=720,h=1440;
           a.root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
           a.root.layout(0,0,w,h);advance(150);w=a.root.getWidth();h=a.root.getHeight();
           Bitmap pic=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
           a.root.draw(new Canvas(pic));
           try(FileOutputStream out=new FileOutputStream("build/android-tests/out/chat-"+Build.VERSION.SDK_INT+".png")){pic.compress(Bitmap.CompressFormat.PNG,100,out);}
           k.input("WhatsApp pe message bhejna hai",false);assertEquals("Kisko?",k.question);
           k.input("Riya",false);assertEquals("Kya likhun?",k.question);
           k.input("mat bhejna",false);assertNull(k.next);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
           k.input("Riya ko Messenger pe message bhejna hai",false);assertEquals("Kya likhun?",k.question);
           k.input("Nahi",false);assertNull(k.next);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
           k.input("YouTube pe Rangabati chalao",false);
           assertEquals("Rangabati",Shadows.shadowOf(a).getNextStartedActivity().getData().getQueryParameter("search_query"));
           k.newChat();assertEquals(0,k.chat.lines.size());assertEquals("",k.chat.name);
           assertEquals(View.VISIBLE,a.welcome.getVisibility());
           k.input("my password is test",false);assertTrue(k.chat.lines.isEmpty());
       }
   }
}
