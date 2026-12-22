package in.kitty.voice;

import java.util.*;
import static in.kitty.voice.Commands.*;
import static in.kitty.voice.Commands.Kind.*;

/** Normalize the instruction only. Dictated text is copied verbatim from Words.raw. */
final class Actions {
    private static final String MUSIC="song|songs|music|gaana|gana|gaane|gane|geet|ganaa|ganna|gano|gaanon|गाना|गाने|गीत|सॉन्ग|सांग|सोंग|म्यूजिक|म्यूज़िक|ଗୀତ|ଗୀତଟେ|gita|geeta";
    private static final String PLAYER="play|chala|चला|chla|chalado|chalaado|bajado|bajaa|bjado|bja|bjao|suna|sunao|sunado|सुनाओ|सुना|बजाना|चलाना|बजादो|चलादो|ଚଲାଇଦିଅ|ବଜାଇଦିଅ|ବଜେଇଦିଅ|ବଜା|bajaa[o]?|bajao|bajaide|lagao|लगाओ|laga|लगा";
    private static final String LINK="pe|youtube|on|in|from|app|ऐप|jaake|जाकर|जाके|जाकरके|jake|jakar|jaakar|khulke|kholke|खोलकर|open|ja|aur|or|do|karo|karke|krke|करके|phir|fir|फिर|then|please|mujhe|जरा|zara|abhi|अभी|chalo|to";
    private static final String END="karo|do|please|na|न|ना|hai|karni|lo|लो|abhi|अभी|denge|दें|dijiye|दीजिये|अभी";
    private static final String CONNECT="karo|karke|करके|krke|aur|do|phir|fir|फिर|then|please";
    private static final String NEG="mat|मत|nahi|never|don't|dont|not|नको|ନାହିଁ";
    static boolean verb(Words w,int i){
        if(i<0||i>=w.size())return false;
        return w.k(i).equals("play")||w.raw.get(i).toLowerCase(Locale.ROOT).replaceAll("[,!?।.]+$","").matches(PLAYER);
    }
    static boolean filler(Words w,int i){
        return w.k(i).matches(END)||i>=0&&i<w.size()&&w.raw.get(i).matches("(?i)ना|na");
    }
    static Commands media(Words w,int a,int n,String app){
        if(!app.isEmpty()&&!app.equals("youtube"))return null;
        if(w.find(a,n,"send|type|comment|message|chat|remember|post|whatsapp|instagram|facebook|sms|messenger|maps|google|spotify")>=0)return null;
        String s=w.flat(a,n);
        String thing="(?:(?:"+MUSIC+"|video|वीडियो|youtube|isko|इसे|usko|ye|ko) )*";
        String rest="(?: (?:"+MUSIC+"|video|वीडियो|karo|do|please|pe|play|चलाओ|चला|ja|track|ko|करो))*";
        if(s.matches(thing+"(pause|रोक|रोको|roko|rok|पॉज़|पॉज|pause karo)"+rest)||
            s.matches("("+MUSIC+"|video|youtube) stop( karo)?( do)?"))return cmd(PAUSE);
        if(s.matches(thing+"(resume|रिज्यूम|continue|phir se play|फिर se play)"+rest))return cmd(RESUME);
        if(s.matches(thing+"(next|agla|अगला|नेक्स्ट|skip)"+rest))return cmd(NEXT);
        if(s.matches(thing+"(previous|pichla|पिछला|prev|पिछले)"+rest))return cmd(PREVIOUS);
        if(s.matches("(youtube (pe )?)?(pehla|पहला|first|1st)( wala| वाला)?( result| video| वीडियो)? (play|चला|ja|खोलो|open)( karo)?( do)?"))return cmd(FIRST);
        boolean yt=w.find(a,n,"youtube")>=0;
        int end=n;
        while(end>a&&filler(w,end-1))end--;
        if(end>a&&w.k(end-1).equals("youtube")){end--;if(end>a&&w.k(end-1).matches("on|pe|in"))end--;}
        int at=-1;
        for(int i=a;i<end;i++)if(verb(w,i))at=i;
        if(at<0)return null;
        if(w.find(a,n,NEG)>=0&&!w.k(n-1).equals("nahi"))return cmd(CANCEL);
        if(w.find(a,n-1,NEG)>=0||w.raw.get(n-1).matches("(?i)nahi|nahin|nhi|नहीं|नही|मत|mat|not|never"))return cmd(CANCEL);
        boolean music=w.find(a,end,MUSIC+"|video|वीडियो")>=0;
        if(w.k(at).matches("call|ja")&&!yt&&!music&&(!w.k(at).equals("ja")||!w.k(at+1).equals("do")))return null;
        if(w.k(at).equals("call")&&w.find(a,at,"ko")>=0&&!music)return null;
        int start=a;
        while(start<end&&!verb(w,start)){
            if(w.k(start).equals("ki")&&w.k(start-1).equals("open")){start++;continue;}
            if(w.k(start).equals("meri")&&w.k(start+1).equals("liye")){start+=2;continue;}
            if(w.k(start).equals("pe")&&w.raw.get(start).matches("(?i)main|mein|me")&&!w.k(start-1).equals("youtube"))break;
            if(!w.k(start).matches(LINK+"|can|could|would|you|for|aap|आप|jara|go|ekbar"))break;
            start++;
        }
        if(at!=start&&at!=end-1)return null;
        int left=start,right=at;
        if(at==start){
            left=at+1;right=end;
            while(left<right&&w.k(left).matches("karo|do|please|youtube|on|in|pe|the|for|app|ऐप"))left++;
        }
        while(right>left&&w.k(right-1).matches(CONNECT+"|ko|youtube|pe|on|search|karke|krke|करके|usko|फिर|use|इसे|वाला|wala"))right--;
        // The title sometimes precedes "YouTube mein jaake" in a spoken request.
        int service=w.find(left,right,"youtube");
        if(service>left&&w.skip(service+1,right,"pe|ja|jaake|जाकर|जाके|jake|jakar|jaakar|open|karo|ki|aur|do")==right)
            right=service;
        if(left<right&&w.k(left).equals("search"))left=w.skip(left+1,right,CONNECT+"|for");
        if(w.find(left,right,"search|youtube|open")>=0)return null;
        if(left<right&&w.k(left).equals("memory"))return of(RECALL_PLAY,"youtube","",w.slice(w.skip(left+1,right,"se"),right));
        if(left<right&&w.k(left).equals("meri")&&w.k(left+1).matches("favourite|favorite|पसंदीदा|फेवरेट"))left++;
        if(left<right&&w.k(left).matches("favourite|favorite|पसंदीदा|फेवरेट")&&w.k(left+1).matches(MUSIC))return of(RECALL_PLAY,"youtube","",w.slice(left,right));
        int orig=left;
        if(music){
            while(left<right&&w.k(left).matches("koi|koyi|कोई|भी|bhi|ek|एक|any|some|a|achha|accha|acha|अच्छा|sa|सा|badhiya|बढ़िया|gote|ଗୋଟେ|ଗୋଟିଏ|sundar|the"))left++;
            if(left<right-1&&w.k(left).matches(MUSIC+"|video|वीडियो"))left++;
        }
        String q=w.slice(left,right);
        if(q.isEmpty()&&orig<right)q=w.slice(orig,right);
        if(q.matches("(?i)"+MUSIC+"|koi|कोई|any|something|कुछ|kuch"))q=q.matches(".*[଀-୿].*")?"Odia songs":"Hindi songs";
        if(q.equalsIgnoreCase("it")||q.equalsIgnoreCase("again"))return cmd(RESUME);
        if(q.isEmpty()&&w.k(at).equals("play")&&w.raw.get(at).equalsIgnoreCase("play")&&!yt)return cmd(RESUME);
        return of(PLAY,"youtube","",q);
    }
    // Keep "hai" as literal text unless it completes an infinitive like "bhejna hai".
    static int messageBody(Words w,int verb,int n){
        int start=w.skip(verb+1,n,"karo|do|please");
        if(start<n&&w.raw.get(start).matches("(?i)(hai|है|he|h)[?.!।,]*")&&
            w.raw.get(start-1).matches("(?i)bhejna|भेजना|likhna|लिखना|karna|करना|krna"))start++;
        if(start<n&&w.raw.get(start).matches("(?i)ki|कि|to")&&
            (start+1<n||w.k(start).equals("कि")))start++;
        return start;
    }
    static Commands whatsapp(Words w,int a,int n,String context){
        int wa=w.find(a,n,"whatsapp"), verb=w.find(a,n,"type|send|chat|comment|call");
        if(verb<0)return null;
        // "Papa ko WhatsApp pe message bhejo ...", preserving the original text after the verb.
        if(wa>a&&wa<verb&&w.k(wa-1).equals("ko")&&w.find(a,wa-1,"message|send|type|chat|call|open")<0){
            int pos=w.skip(wa+1,n,"pe|ki|app|ऐप|jaake|jake|जाकर|जाके|message|ek|एक|karo|do");
            if(pos==verb&&w.k(verb).matches("type|send")){
                int body=messageBody(w,verb,n);
                return new Commands(CHAT,"whatsapp",w.slice(a,wa-1),w.slice(body,n),w.k(verb).equals("send"));
            }
        }
        int pos=wa==a?w.skip(a+1,n,"pe|ki|app|ऐप"):a;
        if(w.flat(pos,n).matches("(?:ek |एक )?(?:message )?send(?: karo)? hai")&&
            w.raw.get(n-1).matches("(?i)(hai|है|he|h)[?.!।,]*"))
            return new Commands(CHAT,wa==a?"whatsapp":social(context)?context:"whatsapp","","",true);
        if(w.flat(pos,n).matches("(?:aur |haan |phir |fir |फिर )?(?:ye |is )?(?:message |draft |मैसेज |ise |इसे |usko |ko )*(?:send)(?: karo)?(?: do)?(?: please)?"))
            return new Commands(SEND,wa==a?"whatsapp":context,"","",true);
        if(wa==a&&w.k(pos).equals("send")&&w.k(pos+1).equals("message")&&w.k(pos+2).equals("to")){
            int cut=w.find(pos+3,n,"saying|कि|that");
            if(cut>pos+3)return new Commands(CHAT,"whatsapp",w.slice(pos+3,cut),w.slice(cut+1,n),true);
        }
        return null;
    }
    static Commands typing(Words w,int p,int n,String app){
        int t=w.find(p,n,"type");
        if(t<0)return null;
        if(w.flat(p,t).matches("(?:jo|जो) (?:pe |मैं )?(?:bol|बोल) (?:raha|rahi|रहा|रही) (?:hai|hoon|hun) (?:wo|vo|woh|वो|वह|usko|ye|sab)")&&
            w.skip(t+1,n,"karo|do|please")==n)return of(TYPE,app,"","");
        int left=w.skip(p,t,"message|box|बॉक्स|field|फ़ील्ड|फील्ड|textbox|textbook|pe|is|ye|usko|here|yaha|yahan|idhar|यहां|यहाँ|इधर|ab|please|jo|bhi|chat|में|mujhe|andar|अंदर");
        if(left==t){
            if(w.raw.get(t).matches("(?i)likhna|लिखना"))return of(TYPE,app,"",w.slice(messageBody(w,t,n),n));
            int begin=t+1;
            if(w.k(begin).matches("karo|do"))begin++;
            if(w.k(begin).equals("do")&&w.k(begin-1).equals("karo"))begin++;
            if(w.k(begin).matches("कि|that"))begin++;
            return of(TYPE,app,"",w.slice(begin,n));
        }
        if(w.find(p,t,"ko|se|chat|send|message|comment|search|call|ki|to|open|aur")<0&&w.skip(t+1,n,"karo|do|please")==n){
            return of(TYPE,app,"",w.slice(p,t));
        }
        return null;
    }
}
