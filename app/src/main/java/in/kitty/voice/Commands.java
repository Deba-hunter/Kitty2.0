package in.kitty.voice;

import java.util.*;
import java.util.regex.*;

/** No model or page text may call this parser. Only a user's typed or spoken turn. */
final class Commands {
    enum Kind { NONE, ANSWER, HELLO, STOP, CANCEL, OPEN, SEARCH, CHAT, CALL, TYPE, COMMENT, SEND, LIKE,
        BACK, DOWN, UP, SAVE, QUERY, LIST, RECALL_SEARCH, RECALL_TYPE, HELP, PLAY, FIRST, RECALL_PLAY, PAUSE, RESUME, NEXT, PREVIOUS, CLOCK, DATE, BATTERY, DECLINE }
    final Kind kind;
    final String app, who, text;
    final boolean explicitSend;
    Commands(Kind k,String a,String w,String t,boolean send) {
        kind=k;app=a;who=w;text=t;explicitSend=send;
    }
    Commands withRecipient(String name){return new Commands(kind,app,name.trim(),text,explicitSend);}
    private static Commands chat(String target,String who,String body,boolean send) {
        String app=social(target)||target.equals("sms")?target:"whatsapp";
        return new Commands(Kind.CHAT,app,who.trim(),body.trim(),send);
    }
    Commands(Kind kind, String app, String who, String text) {
        this(kind,app,who,text,false);
    }
    static Commands of(Kind k,String a,String w,String t){return new Commands(k,a,w.trim(),t.trim());}
    static Commands cmd(Kind k){return of(k,"","","");}
    static final Map<String,String> lex=new HashMap<>();
    static void terms(String s){String[] w=s.split(" "); for(String v:w)lex.put(v,w[0]);}
    static {
        Languages.load(lex);
        terms("youtube yt youtume youtub yutub utube यूट्यूब युटुब यूट्यूब़ यूट्यूब् यूटूब यूटुब युट्यूब");
        terms("whatsapp व्हाट्सएप व्हाट्सऐप व्हाट्सएप्प व्हाट्सअप वॉट्सऐप वाट्सऐप वाट्सएप वाट्सअप watsapp whatsap watsap whatsapp");
        terms("google गूगल गुगल"); terms("facebook फेसबुक फ़ेसबुक फेसबूक fb"); terms("messenger मेसेंजर मैसेंजर मेसेंजर मैसेंज़ेर");
        terms("instagram इंस्टाग्राम इंस्टाग्रैम इन्स्टाग्राम इंस्टा insta ig"); terms("kitty किट्टी किटी कीटी");
        terms("sms एसएमएस एस.एम.एस. ଏସଏମଏସ এসএমএস");
        terms("play चला प्ले पले चलाओ बजाओ बजा chalao bajao baja ଚଲାଅ ବଜାଅ వినిపించు இயக்கு চালাও वाजवा");
        terms("cut काटो काट काटना कट kaat kato kaato kaatna reject decline ରଖିଦିଅ କାଟ କାଟିଦିଅ துண்டி কেটে");
        terms("telegram टेलीग्राम");terms("chrome क्रोम");terms("maps मैप्स");terms("settings सेटिंग्स सेटिंग setting");terms("camera कैमरा");
        terms("pe पर पे में par me mein main per pr mei");terms("ko को");terms("se से");terms("ki की का के ka ke");terms("liye लिए");
        terms("open kholo खोल खोलो khol kholna ओपन");terms("on ऑन चालू chalu");terms("ja जाओ जा jao jaiye chala");
        terms("do दो dena de दे देना dijiye दीजिए"); terms("karo करिए कीजिए करके karke krke कर करें करिए करना करो करदो kardo karna krna kar kr krdo kro kijiye");
        terms("search सर्च ढूंढो खोजो खोज ढूँढो dhundo khojo dhoondo find");
        terms("call फोन फ़ोन कॉल काल phone dial लगाओ lagao lagana लगाना laga लगा mila milao मिलाओ मिला dial");
        terms("chat चैट इनबॉक्स inbox बातचीत बात baat bat");terms("message messe mesage मैसेज मेसेज संदेश मैसेज़ msg text टेक्स्ट टेक्सट");
        terms("send bhejdo भेजदो bhejdena भेज भेजो bhej bhejo भेजना bhejna सेंड भिजवा");terms("type typing टाइपिंग टाईप लिखदो likhdo लिखो लिख लिखना टाइप likho likh likhna write लिखिए");
        terms("like लाइक पसंद");terms("comment कमेंट कॉमेंट टिप्पणी कमेन्ट comments");terms("post पोस्ट");
        terms("remember याद yaad yad save सेव");terms("rakho रखो रख rakh रखना rakhna रखना");terms("memory मेमोरी yaadein यादें");
        terms("pucho पूछो पूछ पूछना puch poochho pooch ask batao बताओ बताना recall");terms("meri मेरा मेरी मेरे mere mera hamara hamari");
        terms("kya क्या kia");terms("hai है हैं हैं। hain hu हूं हूँ हो ho");terms("kab कब");terms("kahan कहाँ कहां kaha");terms("kaun कौन kon");
        terms("haan हाँ हां हँ han ha yes हांजी जी हांजी हाँजी यस");terms("nahi ना नहीं nahin nai nhi nahi no कैंसल cancel रुको ruko");
        terms("aur और and");terms("please प्लीज प्लीज़ कृपया");terms("help हेल्प मदद madad");terms("hey हे हाय hi hello ए");
        terms("stop स्टॉप बंद bandh band");terms("back पीछे वापस piche peeche wapas");terms("scroll स्क्रॉल");terms("neeche नीचे niche down");terms("upar ऊपर up");
        terms("karni करनी");terms("mujhe मुझे muje");terms("is इस");terms("ye ये यह yeh");terms("ab अब");terms("usko उसको इसे उसे usse usko");
        terms("confirm कन्फर्म");terms("uthao उठाओ उठा उठाना utha uthana");terms("theek ठीक thik ok okay");terms("sab सब सारी sare saari");terms("dikhao दिखाओ दिखा dikha");
    }
    static String norm(String s) {return new Words(s).flat();}
    // Preserve original script, case, URLs and punctuation of the dictated message.
    static final class Words {
        final List<String> raw=new ArrayList<>(), key=new ArrayList<>();
        Words(String str) {
            for(String w:str.trim().split("\\s+")){
                if(w.isEmpty())continue;
                String s=w.toLowerCase(Locale.ROOT).replaceAll("^[\"'“‘,!?।:]+|[\"'”’,.!?।:]+$","");
                if(s.isEmpty() && !raw.isEmpty()){int n=raw.size()-1;raw.set(n,raw.get(n)+" "+w);continue;}
                String k=lex.containsKey(s)?lex.get(s):s;
                if(!lex.containsKey(s)&&(!s.endsWith("ला")||str.matches(".*(?:करा|पाठव|उघड|मेसेज|कॉल करा|बोला).*")) && s.matches(".+(କୁ|కి|க்கு|কে|ला|ને|ಗೆ)")) {
                    String stem=w.replaceFirst("(କୁ|కి|க்கு|কে|ला|ને|ಗೆ)$","");
                    if(!stem.isEmpty()&&!stem.equals(w)){
                        if(s.equals("ମାଙ୍କୁ")||s.equals("ବାପାଙ୍କୁ")){
                            raw.add(s.startsWith("ମା")?"ମା":"ବାପା");key.add(raw.get(raw.size()-1));
                            raw.add("ଙ୍କୁ");key.add("ko");continue;
                        }
                        raw.add(stem);key.add(stem);w=w.substring(stem.length());k="ko";
                    }
                }
                if(!key.isEmpty()){
                    String prev=key.get(key.size()-1);
                    if(prev.equals("whats")&&k.equals("pe")&&!s.matches("main|me|mein"))
                        key.set(key.size()-1,"whatsapp");
                    String combined=prev+" "+k;
                    String merged=combined.matches("(you tube|यू ट्यूब|यू ट्यूब्)")?"youtube":
                        combined.matches("(what|whats|व्हाट्स|वाट्स|व्हाट|वॉट्स) (app|up|ऐप|एप|अप)")?"whatsapp":
                        combined.matches("(face book|फेस बुक)")?"facebook":combined.matches("(इंस्टा|instagram) ग्राम")?"instagram":null;
                    if(merged!=null){key.set(key.size()-1,merged);raw.set(raw.size()-1,raw.get(raw.size()-1)+" "+w);continue;}
                }
                raw.add(w);key.add(k);
            }
        }
        int size(){return key.size();}
        String k(int i){return i<0||i>=size()?"":key.get(i);}
        String flat(){return Languages.join(" ",key);}
        String slice(int a,int b){return b<=a?"":Languages.join(" ",raw.subList(a,b)).trim();}
        int trimEnd(int a,int b,String re){while(b>a&&k(b-1).matches(re))--b;return b;}
        int skip(int a,int b,String re){while(a<b&&k(a).matches(re))a++;return a;}
        int find(int a,int b,String re){for(;a<b;a++)if(k(a).matches(re))return a;return -1;}
        String flat(int a,int b){return Languages.join(" ",key.subList(a,b));}
    }
    static boolean yes(String s){return s.trim().equals("हो")||norm(s).matches("(haan|confirm|haan confirm|haan send( karo)?( do)?|send( karo)?( do)?|haan karo( do)?|haan call karo|haan post karo|theek hai|yes confirm)");}
    static boolean answer(String s){return s.trim().equals("हो")||norm(s).matches("(haan|haan utha[o]?( lo| do)?|uthao( lo| do)?|call uthao( lo| do)?|haan call uthao|answer( call)?|pick up|pick up call)");}
    static boolean decline(String s){return norm(s).matches("((is |ye )?call (ko )?)?cut( karo)?( do)?( (the )?call)?");}
    static boolean needsBody(String command){
        Words words=new Words(command);
        return words.find(0,words.size(),"message|type|send")>=0&&words.find(0,words.size(),"open")<0;
    }
    static boolean stopSession(String text){
        String s=norm(text);
        return s.matches("(?:(?:hey )?kitty )?stop hai ja(?: kitty)?")||s.matches("(?:(?:hey )?kitty )?(?:(?:bas|बस|enough|चुप|chup|ruko|रुको)(?: kitty)?|(?:conversation|कन्वर्सेशन|conversation mode|listening|sunna|सुनना|hands.free|mic|माइक|बातचीत|baatcheet|बात करना|baat karna|sunana|sun|सुन) (?:stop|off|ऑफ|रोको)(?: karo)?(?: do)?|stop(?: listening| conversation| kitty| hands.free)?|ଚୁପ|ବନ୍ଦ କର)");
    }
    static boolean wake(String text){return text.matches("(hey|hello) kitty");}
    static boolean no(String s){
        String flat=norm(s);
        if(flat.matches("(?:(?:nahi|please) )?(?:ye |is )?(?:message )?(?:ko )?(?:(?:mat|मत|nahi) send|send (?:mat|मत|nahi))(?: karo)?(?: do)?(?: hai)?"))return true;
        return flat.matches("(nahi|nahi karo|cancel karo|rehne do|mat karo|मत करो|nahi uthao|mat uthao|stop|रहने do|nahi send|nahi chahiye|nahi do)");}
    static boolean social(String a){return a.matches("messenger|instagram|whatsapp|facebook");}
    static final String APPS="sms|youtube|google|whatsapp|instagram|messenger|facebook|maps|chrome|camera|settings|spotify|gmail|telegram|keep|messages";
    static final String FIN="karo|do|please|hai|karni|lo|लो";
    static Commands parse(String input,String context) {
        Words w=new Words(input);int n=w.size();
        if(n>=4&&w.find(0,n,"type|message")>=0){
            int end=w.trimEnd(0,n,"karo|do|please");
            int join=end-2;
            if(w.k(join).matches("usko|ise|ye"))join--;
            if(w.k(end-1).equals("send")&&w.k(join).matches("aur|phir|fir|फिर|then")){
                if(w.k(join-1).equals("aur"))join--;
                Commands draft=parseOne(w.slice(0,join),context);
                if(!draft.text.isEmpty()&&!draft.explicitSend&&(draft.kind==Kind.TYPE||draft.kind==Kind.CHAT))
                    return new Commands(draft.kind,draft.app,draft.who,draft.text,true);
            }
        }
        return parseOne(input,context);
    }
    static Commands parseOne(String input,String context) {
        Words w=new Words(input); int n=w.size(), a=w.skip(0,n,"hey|kitty|please|mujhe|ab");
        if(a>0&&a<n&&w.k(a).equals("type")&&w.k(a-1).equals("hey")&&w.skip(a+1,n,"karo|do|please")==n)a--;
        if(a==n)return n==0?cmd(Kind.NONE):cmd(Kind.HELLO);
        String flat=w.flat(a,n), start=w.k(a);
        if(stopSession(input))return cmd(Kind.STOP);
        if(flat.matches("(hands.?free |listening |sunna |सुनना |kitty )?stop( karo)?( do)?"))return cmd(Kind.STOP);
        if(no(flat))return cmd(Kind.CANCEL);
        if(decline(flat))return cmd(Kind.DECLINE);
        if(flat.matches("(what( is|'s) (the )?|abhi |अभी )?(time|टाइम|समय|ସମୟ|samay)( kya)?( hai)?( pucho)?|kitne baje( hai)?|कितने बज[ेई]( hai)?|କେତେ ବାଜିଛି|what time is it"))return cmd(Kind.CLOCK);
        if(flat.matches("(what is |aaj |आज |ଆଜି )?(the )?(date|तारीख|तारीख़|tarikh|ତାରିଖ)( kya)?( hai)?( pucho)?"))return cmd(Kind.DATE);
        if(flat.matches("(call (ki )?)?(battery|बैटरी|ବ୍ୟାଟେରୀ)( level| percentage| kitni| कितनी| କେତେ)?( hai| ଅଛି)?( pucho)?"))return cmd(Kind.BATTERY);
        if(start.equals("help"))return cmd(Kind.HELP);
        if(start.matches("what|whats|what.s|why|how|who|when|where|which|explain")&&
            !flat.startsWith("how to open ")&&!flat.matches("what (?:app|up) .*"))
            return of(Kind.QUERY,"","",w.slice(a,n));
        if(start.equals("remember")&&!w.k(a+1).equals("se")&&!w.k(a+1).equals("hai")){
            int p=w.skip(a+1,n,"rakho|karo|do|ki|that|कि");
            return of(Kind.SAVE,"","",w.slice(p,n));
        }
        if(n>a+2&&w.k(n-2).equals("remember")&&w.k(n-1).equals("rakho"))return of(Kind.SAVE,"","",w.slice(a,n-2));
        if(flat.matches("(meri )?(sab )?memory( dikhao| open| batao| pucho)?( do)?|kya (kya )?remember hai"))return cmd(Kind.LIST);
        if(start.equals("pucho")||start.equals("memory")||flat.startsWith("remember hai ")){
            int p=w.skip(a+1,n,"se|pucho|hai");
            if(start.equals("memory")&&w.k(p).equals("type"))return of(Kind.RECALL_TYPE,context,"",w.slice(p+1,n));
            return of(Kind.QUERY,"","",w.slice(p,n));
        }
        if(flat.matches("(go )?back( ja)?|back karo"))return cmd(Kind.BACK);
        if(flat.matches("(scroll )?neeche( scroll| ja)?( karo)?( do)?|scroll neeche karo"))return cmd(Kind.DOWN);
        if(flat.matches("(scroll )?upar( scroll| ja)?( karo)?( do)?"))return cmd(Kind.UP);
        if(flat.matches(".*(^| )(mat|मत|don.t|never|नको|ବନ୍ଦ|ନାହିଁ|nahi) (send|call|like|open|cut|post|comment|type|play)( .*)?")||
            flat.matches(".*(^| )(send|call|like|open|cut|post|comment|type|play) (mat|मत|nahi|नको|ନାହିଁ)( .*)?"))return cmd(Kind.CANCEL);
        // A recipient can come first, e.g. "Riya ko Messenger pe bhejo ...".
        int channel=w.find(a,n,"messenger|instagram");
        if(channel>a+1&&w.k(channel-1).equals("ko")&&w.find(a,channel-1,"message|type|send|chat|call|open")<0){
            int v=w.skip(channel+1,n,"pe|app|message|ek|एक");
            if(w.k(v).matches("type|send"))
                return chat(w.k(channel),w.slice(a,channel-1),w.slice(Actions.messageBody(w,v,n),n),w.k(v).equals("send"));
        }
        Commands whatsapp=Actions.whatsapp(w,a,n,context);
        if(whatsapp!=null)return whatsapp;
        boolean opened=start.matches("open|ja");
        int p=opened?w.skip(a+1,n,"to|on"):a;
        String app=w.k(p).matches(APPS)?w.k(p++):"";
        Commands med=Actions.media(w,a,n,app);
        if(med!=null)return med;
        if(!app.isEmpty())p=w.skip(p,n,"pe|ko|ki|app|ऐप");
        int b=w.trimEnd(p,n,FIN);
        if(!app.isEmpty()&&(b==p||w.flat(p,b).matches("(open|on|ja)( karo| do)?")))return of(Kind.OPEN,app,"","");
        if(!app.isEmpty() && w.k(p).matches("ja|open|on")){
            p=w.skip(p,n,"ja|open|on|karo|aur|or|do|pe|jaake|जाकर|जाके|jake|jakar|jaakar|phir|fir|फिर|then");
        }
        if(!app.isEmpty())p=w.skip(p,n,"jaake|जाकर|जाके|jake|jakar|jaakar|aur");
        String target=app.isEmpty()?context:app;
        if(p>=n)return app.isEmpty()?cmd(Kind.NONE):of(Kind.OPEN,app,"","");
        if(w.k(p).equals("meri")&&w.find(p+1,n,"chat|call|message|type|send")>p)p++;
        String head=w.k(p);
        if(app.equals("whatsapp")){
            int to=w.find(p,n,"ko|se");
            if(to>p&&w.k(to+1).matches("bolo|बोलो|bol|बोल")&&w.find(p,to,"send|type|message|chat|call")<0){
                int body=w.skip(to+2,n,"do|कि");
                if(body+1<n&&w.raw.get(body).equalsIgnoreCase("ki"))body++;
                return chat("whatsapp",w.slice(p,to),w.slice(body,n),false);
            }
        }
        Commands typing=Actions.typing(w,p,n,app);
        if(typing!=null)return typing;
        if(app.equals("sms")&&!head.matches("type|send|chat|message")&&w.find(p,n,"type|send|chat|message")<0){
            int sep=w.find(p,n,"ko|to");
            return chat("sms",w.slice(p,sep>p?sep:n),sep>p?w.slice(sep+1,n):"",false);
        }
        if(head.equals("type")||head.equals("comment")||head.equals("send")||head.equals("post")&&w.k(p+1).equals("karo")){
            int t=w.skip(p+1,n,"karo|do|type|pe|ki|कि|ye|please|message|comment");
            if(head.equals("comment"))return of(Kind.COMMENT,target,"",w.slice(t,n));
            if(head.equals("send")||head.equals("post")){
                if(t==n)return new Commands(Kind.SEND,target,"","",head.equals("send")&&w.flat(p,n).matches("send( karo)?( do)?( please)?"));
                if(head.equals("send")&&w.find(t,n,"to|ko")<0){
                    if(app.equals("sms"))return chat("sms",w.slice(t,n),"",true);
                    return of(Kind.TYPE,target,"",w.slice(t,n));
                }
            }else return of(Kind.TYPE,target,"",w.slice(t,n));
        }
        int search=w.find(p,n,"search");
        if(search>=p&&(search==p||search==b-1||w.k(search-1).matches("pe|ki")||w.k(p).equals("memory"))&&
                (search==p||w.find(p,search,"message|type|chat|comment")<0)){
            String source=target.matches("youtube|maps|google|instagram|facebook|messenger|whatsapp")?target:"google";
            if(w.k(search+1).matches("google|youtube|maps|instagram|facebook")&&search==p){source=w.k(search+1);p=w.skip(search+2,n,"pe|for|on|karo");}
            else if(search==p)p=w.skip(search+1,n,"karo|do|for|pe|please");
            int e=search>p?search:n;
            if(e==n&&w.k(e-2).matches("on|pe")&&w.k(e-1).matches("youtube|google|maps")){source=w.k(e-1);e-=2;}
            else if(e>=p+2&&w.k(e-1).equals("pe")&&w.k(e-2).matches("youtube|google|maps")){source=w.k(e-2);e-=2;}
            boolean from=w.k(p).equals("memory");
            if(from)p=w.skip(p+1,e,"se");
            if(search==p&&p>=n)e=n;
            return of(from?Kind.RECALL_SEARCH:Kind.SEARCH,source,"",w.slice(p,e));
        }
        if(w.flat(p,n).matches("((is|ye|usko|post|photo|video|reel|फोटो|रील|वीडियो) )*(ko )?like( karo)?( do)?"))return of(Kind.LIKE,target,"","");
        int comment=w.find(p,n,"comment");
        if(comment>p&&w.find(p,comment,"message|chat|type")<0){
            int t=w.skip(comment+1,n,"karo|do|type|pe|ki|कि|ye");
            return of(Kind.COMMENT,target,"",t<n?w.slice(t,n):w.k(comment-1).matches("pe|post|is|usko|ye")?"":w.slice(p,comment));
        }
        int msg=w.find(p,n,"message|chat|type|send");
        int call=w.find(p,n,"call");
        if(call>=p&&(msg<0||call<msg)&& (call==p||call>=b-2||w.k(call-1).matches("ko|se"))){
            int e=w.trimEnd(p,n,FIN+"|call|ko|se");
            int st=w.skip(p,n,"call|karo|do|to|ko");
            if(call>p&&call<e) e=w.trimEnd(p,call,"ko|se");
            return of(Kind.CALL,"",social(app)?app:"",w.slice(st,e));
        }
        if(msg>=p){
            int z=w.trimEnd(p,msg,"ko|se|ki|kiya|ka|pe|usko|ye");
            String who=w.slice(p,z), body="";
            int verb=msg;
            if(w.k(msg).matches("chat|message")){
                int v=w.skip(msg+1,n,"pe|ja|jaake|जाके|जाकर|jake|jakar|jaakar|aur|open|karo|do|ye|message");
                if(w.k(msg).equals("chat")&&v>msg+1&&w.k(v-1).equals("open")&&w.k(v).equals("ki"))
                    v=w.skip(v+1,n,"aur|ye|phir|fir|फिर");
                if(w.k(v).matches("send|type"))verb=v;
            }
            // Once the sending/typing verb has been consumed, the rest is literal.
            boolean send=w.k(verb).equals("send");
            int t=w.k(verb).matches("type|send")?Actions.messageBody(w,verb,n):
                w.skip(msg+1,n,FIN+"|message|ki|open|chat|on|karen|करनी|कि|to|with|jaake|जाके|जाकर|jake|jakar|jaakar");
            if(w.k(msg).equals("chat")&&w.k(t).equals("pe")&&w.k(t+1).matches("ja|jaake|जाके|जाकर|jake|jakar|jaakar"))
                t=w.skip(t+1,n,"ja|jaake|जाके|जाकर|jake|jakar|jaakar|karo|do");
            int sep=w.find(t,n,"ko|se|to");
            if(msg==p&&sep>t){
                who=w.slice(t,sep); t=w.skip(sep+1,n,FIN+"|message|type|send|ki|chat");
                if(w.find(sep+1,t,"send")>=0&&w.find(sep+1,t,"type")<0)send=true;
            } else if(msg==p&&t<n&&w.k(msg).matches("chat|message") && !w.k(msg+1).matches("type|karo|do|send")){
                int e=w.trimEnd(t,n,FIN+"|open|send");
                who=w.slice(t,e); t=n;
            } else if(w.k(z).equals("ko")&&z+1<msg&&verb==msg&&!w.k(msg).equals("message")&&
                      !w.flat(z+1,msg).matches("ye|usko")){t=n;}
            int ko=w.find(p,msg,"ko");
            if(ko>p&&ko+1<msg){
                who=w.slice(p,ko);body=w.slice(ko+1,msg);
                if(body.matches("(?i)ek|एक|one|a|ye|यह|ये|yeh")&&(w.k(msg).equals("message")||t<n))body="";
            }
            if(t<n)body=w.slice(t,n);
            if(!who.isEmpty())return chat(target,who,body,send);
            if(!body.isEmpty())return of(Kind.TYPE,target,"",body);
            if(w.k(msg).equals("send"))return of(Kind.SEND,target,"","");
            return chat(target,"","",send);
        }
        if(flat.matches(".*(kya|kab|kahan|kaun|pucho|remember|what|where|when|who)( hai| tha| thi| थी| था|\\s.*)?")||start.equals("meri")||input.trim().endsWith("?"))
            return of(Kind.QUERY,"","",w.slice(a,n));
        int end=w.trimEnd(p,n,FIN+"|open|on|ja|pe|ko|app");
        if(end>p&&(opened||w.find(p,n,"open|on|ja")>=0)){
            if(social(app))return of(Kind.CHAT,app,w.slice(p,end),"");
            String label=w.slice(p,end);
            return of(Kind.OPEN,lex.containsKey(label.toLowerCase(Locale.ROOT))?lex.get(label.toLowerCase(Locale.ROOT)):label.toLowerCase(Locale.ROOT),"","");
        }
        if(!app.isEmpty()&&social(app))return of(Kind.CHAT,app,w.slice(p,n),"");
        if(!app.isEmpty()&&app.matches("youtube|google|maps"))return of(Kind.SEARCH,app,"",w.slice(p,n));
        return cmd(Kind.NONE);
    }
}
