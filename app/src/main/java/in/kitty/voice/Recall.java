package in.kitty.voice;

import java.util.*;

/** Local BM25 retrieval, with a small bilingual lexicon for common Hindi voice transcripts. */
final class Recall {
    static final Map<String,String> syn=new HashMap<>();
    static void group(String terms){String[] t=terms.split(" ");for(String w:t)syn.put(w,t[0]);}
    static {
        group("birthday ଜନ୍ମଦିନ bday जन्मदिन बर्थडे janamdin janmdin जन्म तारीख dob");
        group("exam ପରୀକ୍ଷା test परीक्षा pariksha एग्जाम एग्ज़ाम");
        group("college कॉलेज महाविद्यालय"); group("school स्कूल विद्यालय");
        group("name ନାମ ନାଁ naam नाम nam"); group("date tarikh तारीख तारीख़ डेट");
        group("time samay समय टाइम बजे baje");group("office ऑफिस दफ्तर दफ़्तर");
        group("home ghar घर मकान house"); group("address pata पता एड्रेस location लोकेशन");
        group("favorite favourite fav पसंदीदा pasandida फेवरेट फेवरेट");
        group("song ଗୀତ songs gaana gana गाना सॉन्ग गीत"); group("colour color रंग रंगों कलर rang");
        group("meeting मीटिंग appointment मुलाकात"); group("tomorrow kal कल"); group("today aaj आज");
        group("cookies cookie कुकीज कुकीज़ कुकी");group("number no नंबर नम्बर");group("friend दोस्त dost");
        group("mother ମା mummy maa mom मम्मी माँ मां");group("father ବାପା papa dad पापा पिता");
        group("train ट्रेन");group("bus बस");group("bike बाइक"); group("birthday जन्मतिथि");
    }
    static final Set<String> stop=new HashSet<>(Arrays.asList(("ମୋ ମୋର ଅଛି ହେବ kya kab hai kaun kahan thi tha h tha hota meri ki mujhe ko pe se aur do karo pucho remember memory rakho the what which when where how who is it am i at by for of my me with was a an to in please about you this that tha bata de mujko hum apna tum kis din kabki kaise कलका किस दिन था थी को आप मुझे बारे बारेमें है हुआ वो ho kitna kitni कितना कितनी kya kya bata bataiye batao").split(" ")));
    static List<String> tokens(String text){
        List<String> out=new ArrayList<>();
        for(String t:Commands.norm(text.replaceAll("[^\\p{L}\\p{M}\\p{N}]+"," ")).split(" ")){
            if(stop.contains(t)||t.isEmpty())continue;
            out.add((syn.containsKey(t)?syn.get(t):t));
        }return out;
    }
    static final class Hit {
        final String fact; final double score;
        Hit(String fact,double score){this.fact=fact;this.score=score;}
    }
    static List<String> best(List<String> notes,String question){
        Set<String> q=new HashSet<>(tokens(question));
        ArrayList<List<String>> docs=new ArrayList<>();
        HashMap<String,Integer> df=new HashMap<>();int length=0;
        for(String text:notes){
            List<String> d=tokens(text);docs.add(d);length+=d.size();
            for(String w:new HashSet<>(d))df.put(w,(df.containsKey(w)?df.get(w):0)+1);
        }
        List<Hit> hits=new ArrayList<>();
        double avg=Math.max(1.0,length/(double)Math.max(1,notes.size()));
        for(int i=0;i<notes.size();i++){
            List<String> d=docs.get(i);double s=0;int matches=0;
            for(String w:q){
                int f=Collections.frequency(d,w); if(f==0)continue;
                int count=df.get(w);
                s+=Math.log(1+(notes.size()-count+0.5)/(count+0.5))*f*2.2/(f+1.2*(0.25+0.75*d.size()/avg));matches++;
            }
            if(matches>0 && (q.size()<3||matches*3>=q.size()))hits.add(new Hit(notes.get(i),s*matches));
        }
        Collections.sort(hits,(x,y)->Double.compare(y.score,x.score));
        List<String> out=new ArrayList<>();
        for(Hit h:hits)if(out.size()<3&&h.score>=hits.get(0).score*0.40)out.add(h.fact);
        return out;
    }
    static String value(String f){
        String[] t=f.split("\\s*(?:=|:)\\s*|\\s+(?i:is|hai|है)\\s+",2);
        return t.length>1&&!t[1].isEmpty()?t[1]:f;
    }
    static String reply(List<String> found){
        if(found.isEmpty())return "Yeh baat memory mein nahi mili. “Yaad rakho” bolkar save karo.";
        if(found.size()==1)return "Mujhe yaad hai, "+found.get(0);
        return "Ye baatein yaad hain.\n"+Languages.join("\n",found);
    }
    static boolean sensitive(String s){
        return s.toLowerCase(Locale.ROOT).matches("(?s).*(?:\\b(?:otp|pin|passcode|password|cvv|aadhar|aadhaar|वेरिफिकेशन|पासवर्ड|पिन|ओटीपी)\\b|api[ _-]?key|private key|secret key|sk-[a-z0-9_-]{14,}|(?:\\d[ -]?){13,19}).*");
    }
}
