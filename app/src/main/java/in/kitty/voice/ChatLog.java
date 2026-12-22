package in.kitty.voice;

import java.util.*;
import java.util.regex.*;
import java.math.*;

/** Only the on-screen conversation. Never read it back as commands or upload it. */
final class ChatLog {
    static final class Line {
        final boolean user;
        final String text;
        Line(boolean u,String s){user=u;text=s;}
    }
    final List<Line> lines=new ArrayList<>();
    int revision;
    String name="",number="";
    void add(boolean user,String text){
        if(text==null||text.trim().isEmpty()||Recall.sensitive(text))return;
        lines.add(new Line(user,text.trim()));
        if(lines.size()>60)lines.remove(0);
        revision++;
    }
    void reset(){lines.clear();name="";number="";revision++;}
    private static final String N="([-+]?[0-9]{1,12}(?:[.][0-9]{1,6})?)";
    private static final Pattern CALC=Pattern.compile("^(?:(?:what is|calculate|kitna hai) )?"+N+" *([+*/×÷−-]|plus|minus|times|into|divided by|गुणा|जोड़|भाग) *"+N+"(?: kitna (?:hai|hoga)| कितना (?:है|होगा))?$");
    String local(String input){
        String s=input.toLowerCase(Locale.ROOT).replaceAll("[?!।,]+$","").trim().replaceAll("\\s+"," ");
        s=s.replaceFirst("^(?:(?:hey|hello|हे) )?(?:kitty|किट्टी|किटी|କିଟି)[, ]+","");
        if(s.matches("kaisi ho|kaise ho|kesi ho|kaisa hai|kaise ho tum|tum kaisi ho|kya haal hai|कैसी हो|कैसे हो|क्या हाल है|तुम कैसी हो"))return "Main badhiya hoon! Tum kaise ho?";
        if(s.matches("how are you|how are you doing"))return "I’m doing well! How are you?";
        if(s.matches("hi|hey|hello|hii+|hlo|namaste|namaskar|हेलो|हैलो|नमस्ते|नमस्कार|सुनो|suno|suno na"))return name.isEmpty()?"Bolo na":"Bolo na, "+name+"!";
        if(s.matches("ନମସ୍କାର|କେମିତି ଅଛ|କେମିତି ଅଛୁ"))return "ନମସ୍କାର! ମୁଁ କିଟି। ତୁମେ କେମିତି ଅଛ?";
        if(s.matches("tum kaun ho|aap kaun ho|kon ho tum|tumhara (?:naam|nam) kya hai|kaun ho|tumhara naam|आप कौन हो|तुम कौन हो|तुम्हारा नाम क्या है|आपका नाम क्या है"))return "Main Kitty hoon, tumhari voice assistant. Bolo na!";
        if(s.matches("who are you|what is your name|what's your name"))return "I’m Kitty, your chat and voice assistant.";
        if(s.matches("kya kar rahi ho|kya kr rhi ho|क्या कर रही हो|talk to me|mujhse baat karo|mere se baat karo|मुझसे बात करो"))return "Tumhari baat sun rahi hoon. Aaj ka din kaisa raha?";
        if(s.matches("thanks|thank you|shukriya|धन्यवाद|शुक्रिया|thik hai|theek hai"))return "Kabhi bhi! Aur kuch poochhna hai?";
        if(s.matches("(?:main |mai |mein |मैं )?(?:theek|thik|badhiya|अच्छा|ठीक|बढ़िया)(?: hoon| hu| hun| हूँ| हूं)?"))return "Achha laga sunkar. Aaj kya plan hai?";
        if(s.matches("(?:tum |aap )?kya (?:kya )?kar sakti ho|what can you do|तुम क्या कर सकती हो"))return "Main baat kar sakti hoon, notes yaad rakh sakti hoon aur awaaz se apps, music aur chats chala sakti hoon.";
        Matcher person=Pattern.compile("(?iu)^(?:(?:mera naam|मेरा नाम) ([\\p{L}\\p{M} ]{1,36}) (?:hai|है)|my name is ([\\p{L}\\p{M} ]{1,36}))[.!।]?$").matcher(input.trim());
        if(!name.isEmpty()&&s.matches("mera naam kya hai|mera nam kya hai|मेरा नाम क्या है|what is my name|what's my name"))return "Tumhara naam "+name+" hai.";
        if(person.matches()){
            String x=person.group(1)==null?person.group(2):person.group(1);
            if(!x.toLowerCase(Locale.ROOT).matches(".*(?:kya|kia|क्या|kaun|कौन).*")){
                name=x.trim();return "Hi "+name+"! Is chat mein tumhara naam yaad rakhungi.";
            }
        }
        if(!number.isEmpty()&&s.matches("(?:aur |phir |then |usme |उसमें )?(?:[+*/×÷−-]|plus|minus|times|into|divided by|गुणा|जोड़|भाग) *[0-9]+(?:[.][0-9]+)?"))
            s=number+" "+s.replaceFirst("^(?:aur |phir |then |usme |उसमें )","");
        Matcher m=CALC.matcher(s);
        if(!m.matches())return "";
        BigDecimal a=new BigDecimal(m.group(1)),b=new BigDecimal(m.group(3)),value;
        switch(m.group(2)){
            case "+":case "plus":case "जोड़":value=a.add(b);break;
            case "-":case "−":case "minus":value=a.subtract(b);break;
            case "*":case "×":case "times":case "into":case "गुणा":value=a.multiply(b);break;
            default:if(b.signum()==0)return "Zero se divide nahi kar sakte.";value=a.divide(b,10,RoundingMode.HALF_UP);
        }
        number=value.stripTrailingZeros().toPlainString();
        return m.group(1)+" "+m.group(2)+" "+m.group(3)+" = "+number;
    }
}
