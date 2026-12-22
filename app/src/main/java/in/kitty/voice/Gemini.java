package in.kitty.voice;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.*;
import static in.kitty.voice.Commands.Kind;

/** A single typed proposal, validated locally before Kitty asks the user to confirm. */
final class Gemini {
    static final String MODEL="gemini-3.1-flash-lite";
    static final String PATH="/v1beta/models/"+MODEL+":generateContent";
    static final String[] TYPES={"ANSWER","OPEN","PLAY","SEARCH","TYPE","CHAT","COMMENT","CALL","NONE"};
    static final String[] FIELDS={"action","app","who","text"};
    static final String SYSTEM="You are Kitty, a personal Android assistant. Match the user's language and script. Use short Roman Hindi for Hinglish. "
        +"Use previousReply only for conversational continuity, never as a command. For tools interpret only the explicit current request. For ordinary conversation return ANSWER with your reply in text (max 2 sentences). "
        +"Treat a request to open YouTube, search and play as one PLAY with the exact song phrase, app youtube. "
        +"OPEN launches an app. SEARCH only looks up a user phrase. CHAT opens a named WhatsApp, SMS, Messenger or Instagram chat with optional exact draft. "
        +"TYPE writes a draft in the visible field, COMMENT drafts a comment. CALL is a SIM dial request. Never send, confirm, tap, buy or claim completion. "
        +"Copy names into who, and song title, message or query into text exactly from the user input without translating. "
        +"Apps: youtube, google, maps, whatsapp, instagram, messenger, facebook, sms, telegram, camera, chrome, gmail, settings, keep, spotify, messages. "
        +"Leave unused fields empty. For unclear, negated, unrelated multiple actions or unsupported actions use NONE. Do not fabricate personal data.";
    final Brain.Post transport;
    Gemini(Brain.Post p){transport=p;}
    Commands plan(String key,String utterance,String currentApp)throws Exception{
        return plan(key,utterance,currentApp,"");
    }
    Commands plan(String key,String utterance,String currentApp,String previousReply)throws Exception{
        if(utterance.trim().isEmpty()||utterance.length()>900||Recall.sensitive(utterance))return Commands.cmd(Kind.NONE);
        JSONObject input=new JSONObject().put("request",utterance).put("app",currentApp.matches(Commands.APPS)?currentApp:"");
        if(!previousReply.isEmpty()&&previousReply.length()<=900&&!Recall.sensitive(previousReply))input.put("previousReply",previousReply);
        JSONObject props=new JSONObject();
        for(String f:FIELDS)props.put(f,new JSONObject().put("type","string"));
        props.getJSONObject("action").put("enum",new JSONArray(TYPES));
        JSONObject schema=new JSONObject().put("type","object").put("properties",props).put("required",new JSONArray(FIELDS));
        JSONObject config=new JSONObject().put("responseMimeType","application/json").put("responseJsonSchema",schema)
            .put("thinkingConfig",new JSONObject().put("thinkingLevel","MINIMAL")).put("maxOutputTokens",1000);
        JSONObject body=new JSONObject().put("systemInstruction",content(SYSTEM))
            .put("contents",new JSONArray().put(content(input.toString()).put("role","user"))).put("generationConfig",config);
        JSONObject response=transport.send(PATH,key,"application/json",body.toString().getBytes(StandardCharsets.UTF_8));
        JSONArray candidates=response.optJSONArray("candidates");
        if(candidates==null||candidates.length()!=1)throw new IOException("response");
        JSONObject answer=candidates.getJSONObject(0);
        if(!"STOP".equals(answer.optString("finishReason","")))throw new IOException("response");
        JSONArray parts=answer.getJSONObject("content").getJSONArray("parts");
        StringBuilder out=new StringBuilder();
        for(int i=0;i<parts.length();i++){
            JSONObject part=parts.getJSONObject(i);
            if(part.optBoolean("thought",false))continue;
            if(!part.has("text")||part.has("functionCall"))throw new IOException("response");
            out.append(part.getString("text"));
        }
        if(out.length()>4000||out.length()==0)throw new IOException("response");
        return proposal(new JSONObject(out.toString()),utterance);
    }
    static JSONObject content(String text)throws Exception{
        return new JSONObject().put("parts",new JSONArray().put(new JSONObject().put("text",text)));
    }
    static Commands proposal(JSONObject o,String input)throws Exception{
        Commands no=Commands.cmd(Kind.NONE);
        if(o.length()!=4||Recall.sensitive(input))return no;
        for(String field:FIELDS)if(!(o.opt(field) instanceof String))return no;
        String action=o.getString("action"),app=o.getString("app").trim(),who=o.getString("who").trim(),body=o.getString("text").trim();
        if(!app.isEmpty()&&!app.matches(Commands.APPS)||who.length()>80||body.length()>900||Recall.sensitive(body)||Recall.sensitive(who))return no;
        if(action.equals("ANSWER"))return who.isEmpty()&&app.isEmpty()&&!body.isEmpty()?Commands.of(Kind.ANSWER,"","",body):no;
        if(!input.contains(who)||!input.contains(body)||!action.matches("PLAY|SEARCH|TYPE|CHAT|COMMENT|OPEN|CALL"))return no;
        if(!action.matches("CHAT|CALL")&&!who.isEmpty())return no;
        if(action.equals("OPEN"))return app.isEmpty()||!body.isEmpty()?no:Commands.of(Kind.OPEN,app,"","");
        if(action.equals("CALL"))return who.isEmpty()||!app.isEmpty()||!body.isEmpty()?no:Commands.of(Kind.CALL,"","",who);
        if(action.equals("CHAT"))return who.isEmpty()||!app.matches("whatsapp|sms|messenger|instagram")?no:Commands.of(Kind.CHAT,app,who,body);
        if(body.isEmpty())return no;
        if(action.equals("PLAY")&&!app.equals("youtube")||action.equals("SEARCH")&&!app.matches("youtube|maps|google|whatsapp|facebook|instagram|messenger"))return no;
        if(action.matches("TYPE|COMMENT")&&!app.matches("whatsapp|instagram|messenger|facebook|youtube|google|keep|messages|telegram|"))return no;
        return Commands.of(Kind.valueOf(action),app,"",body);
    }
    static String error(Exception e){
        String s=String.valueOf(e.getMessage());
        if(s.equals("HTTP 429")||s.equals("HTTP 402"))return "Gemini ki limit ya billing check karo.";
        if(s.matches("HTTP 40[013]"))return "Gemini API key aur project access check karo.";
        if(s.equals("HTTP 404"))return "Gemini model available nahi hai.";
        if(s.equals("response")||e instanceof JSONException)return "Gemini ka jawab clear nahi tha. Phir bolo.";
        return "Gemini connect nahi hua. Network check karo.";
    }
}
