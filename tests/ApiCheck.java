package in.kitty.voice;
import java.io.*;
import java.util.*;
import java.nio.*;
import static java.nio.charset.StandardCharsets.*;
import org.json.*;

public class ApiCheck {
    static int count;
    static void verify(boolean test,String msg){if(!test)throw new AssertionError(msg);count++;}
    static final class Fake implements Brain.Post{
        String msg,path,mime;
        byte[] payload;
        public JSONObject send(String route,String key,String type,byte[] data)throws Exception{
            verify("test-only".equals(key),"local test key");path=route;mime=type;payload=data;
            if(route.equals(Gemini.PATH)){
                JSONObject candidate=new JSONObject().put("finishReason","STOP").put("content",Gemini.content(msg));
                return new JSONObject().put("candidates",new JSONArray().put(candidate));
            }
            if(route.equals("/speech-to-text"))return new JSONObject().put("transcript","ନମସ୍କାର").put("language_code","od-IN");
            return new JSONObject().put("choices",new JSONArray().put(new JSONObject().put("message",new JSONObject().put("content",msg))));
        }
    }
    static String action(String kind,String app,String who,String text)throws Exception{
        return new JSONObject().put("action",kind).put("app",app).put("who",who).put("text",text).toString();
    }
    public static void main(String[] args)throws Exception{
        Fake f=new Fake();Brain b=new Brain(f);
        String key="test-only",phrase="WhatsApp Papa Hi";
        f.msg=action("CHAT","whatsapp","Papa","Hi");
        Commands parsed=b.understand(key,phrase,"");
        verify("whatsapp".equals(parsed.app)&&"Papa".equals(parsed.who)&&"Hi".equals(parsed.text),"chat draft");
        verify(!parsed.explicitSend,"cloud response cannot trigger Quick send");
        verify("/v1/chat/completions".equals(f.path)&&f.mime.equals("application/json"),"chat endpoint");
        JSONObject req=new JSONObject(new String(f.payload,UTF_8));
        verify(req.getString("model").equals("sarvam-105b")&&req.isNull("reasoning_effort"),"chat model");
        verify(!req.toString().contains(key),"key kept outside body");
        for(String bad:new String[]{action("SEND","whatsapp","Papa","Hi"),action("CHAT","whatsapp","someone","Hi"),action("CHAT","whatsapp","Papa","not spoken"),action("OPEN","bank","",""),action("CALL","","somebody",""),action("DELETE","","","")}) {
            f.msg=bad;verify(b.understand(key,phrase,"").kind==Commands.Kind.NONE,"reject unsupported action");
        }
        f.msg="Yaad hai";
        verify(b.answer(key,"exam",Arrays.asList("exam 16 ko hai")).equals("Yaad hai"),"reply");
        verify(new String(f.payload,UTF_8).contains("exam 16 ko hai"),"selected memory");
        byte[] clip=new byte[]{4,3,8,7};byte[] wav=Brain.wav(clip);
        ByteBuffer buf=ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        verify(new String(wav,0,4,US_ASCII).equals("RIFF")&&wav.length==48&&buf.getInt(40)==4,"wave length");
        verify(buf.getInt(24)==16000&&buf.getShort(22)==1&&buf.getShort(34)==16,"PCM mono format");
        verify(b.transcribe(key,"or",clip).getString("transcript").equals("ନମସ୍କାର"),"STT transcript");
        verify(f.path.equals("/speech-to-text")&&f.mime.startsWith("multipart/form-data"),"speech endpoint");
        String data=new String(f.payload,ISO_8859_1);
        verify(data.contains("od-IN")&&data.contains("saaras:v4")&&data.contains("audio/wav")&&data.contains("transcribe"),"speech form");
        verify(Brain.error(new IOException("HTTP 401")).contains("key"),"authentication error");
        verify(Brain.error(new IOException("HTTP 429")).contains("limit"),"rate limit");
        Gemini google=new Gemini(f);
        f.msg=action("PLAY","youtube","","Kesariya");
        Commands plan=google.plan(key,"Suno zara Kesariya song laga sakti ho?","youtube");
        verify(plan.kind==Commands.Kind.PLAY&&!plan.explicitSend&&plan.text.equals("Kesariya"),"play tool");
        JSONObject payload=new JSONObject(new String(f.payload,UTF_8));
        verify(f.path.equals("/v1beta/models/gemini-3.1-flash-lite:generateContent"),"pinned Gemini endpoint");
        verify(payload.getJSONObject("generationConfig").getString("responseMimeType").equals("application/json"),"JSON response");
        verify(!payload.toString().contains(key)&&!payload.toString().contains("exam 16 ko hai"),"no key or prior notes");
        f.msg=action("CHAT","whatsapp","Papa","Hi");
        plan=google.plan(key,phrase,"not a valid package");
        verify(!plan.explicitSend&&plan.kind==Commands.Kind.CHAT&&plan.text.equals("Hi"),"draft only");
        verify(!new String(f.payload,UTF_8).contains("not a valid package"),"reject unknown context");
        f.msg=action("ANSWER","","","Bolo na");
        verify(google.plan(key,"Namaste","").kind==Commands.Kind.ANSWER,"conversation");
        for(String bad:new String[]{action("CHAT","whatsapp","Mummy","Hi"),action("SEND","whatsapp","Papa","Hi"),
            action("CHAT","whatsapp","Papa","Changed"),action("OPEN","unknown","",""),action("PLAY","youtube","","other"),
            action("CALL","whatsapp","Papa",""),action("TYPE","whatsapp","",""),action("ANSWER","","","OTP 12345"),
            action("POST","facebook","","Hi"),action("SEARCH","gmail","","Hi"),action("CALL","","",""),
            action("CHAT","whatsapp","Papa","Hi").replace("}",",\"send\":true}")}){
            verify(Gemini.proposal(new JSONObject(bad),phrase).kind==Commands.Kind.NONE,"invalid proposal");
        }
        f.msg=action("ANSWER","","","Theek hai");
        google.plan(key,"aur batao","","Mera naam Kitty hai.");
        verify(new String(f.payload,UTF_8).contains("Mera naam Kitty hai."),"short conversation context");
        google.plan(key,"aur batao","","password hidden");
        verify(!new String(f.payload,UTF_8).contains("password hidden"),"no sensitive prior reply");
        f.path=null;
        verify(google.plan(key,"my OTP 2222","").kind==Commands.Kind.NONE&&f.path==null,"reject private text before request");
        verify(Gemini.error(new IOException("HTTP 429")).contains("limit"),"Gemini rate limit");
        verify(Gemini.error(new IOException("HTTP 403")).contains("key"),"Gemini invalid key");
        f.msg="Agla jawab";
        b.answer(key,"aur batao",Collections.emptyList(),"Old reply");
        verify(new String(f.payload,UTF_8).contains("Old reply"),"Sarvam follow-up");
        b.answer(key,"exam",Arrays.asList("exam 16 ko hai"),"Old reply");
        verify(!new String(f.payload,UTF_8).contains("Old reply"),"no chat in notes request");
        System.out.println(count+"/"+count+" simulated API checks passed");
    }
}
