package in.kitty.voice;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.telephony.PhoneNumberUtils;
import android.os.Build;
import java.text.Normalizer;
import java.util.*;

final class People {
    final String name,number;
    People(String n,String p){name=n;number=p;}
    static boolean allowed(String x){return x.matches("\\+?[0-9]{7,15}");}
    static String safeNumber(String x) {
        String n=PhoneNumberUtils.normalizeNumber(x);
        if(!x.matches("[+\\p{Nd} .()\\-]+")||!allowed(n))return "";
        return n;
    }
    String whatsapp(){String n=number.replaceFirst("^0(?=\\d{10}$)","");return n.startsWith("+")?n.substring(1):n.length()==10?"91"+n:n;}
    String tail(){return number.substring(Math.max(0,number.length()-4));}
    static String normalize(String n){
        return Normalizer.normalize(n,Normalizer.Form.NFC).toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{M}\\p{N}]+"," ").trim();
    }
    static String clean(String name){
        if(name==null)return "";
        String x=name.replaceAll("[^\\p{L}\\p{M}\\p{N} ._-]"," ").replaceAll("\\s+"," ").trim();
        return x.length()>50?x.substring(0,50):x;
    }
    static String lookup(Context c,String phone){
        if(phone==null||phone.isEmpty())return "";
        Uri u=Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,Uri.encode(phone));
        try(Cursor cur=c.getContentResolver().query(u,new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME},null,null,null)){
            if(cur!=null&&cur.moveToFirst())return clean(cur.getString(0));
        }catch(RuntimeException ignored){}return "";
    }
    static String familiar(String name){
        switch(normalize(name)){
            case "पापा":case "ପାପା":case "পাপা":case "પાપા":case "ਪਾਪਾ":return "papa";
            case "मम्मी":case "ମମି":case "ମମ୍ମି":return "mummy";
            case "माँ":case "मां":case "ମା":case "মা":return "maa";
            case "ବାପା":return "bapa";
            default:return normalize(name);
        }
    }
    static String latin(String name){
        if(Build.VERSION.SDK_INT>=29&&name.matches(".*[^\\x00-\\x7F].*")){
            try{
                String latin=android.icu.text.Transliterator.getInstance("Any-Latin; Latin-ASCII").transliterate(name);
                return normalize(latin);
            }catch(Exception ignored){}
        }
        return normalize(name);
    }
    static String consonants(String s){return s.replaceAll("aa","a").replaceAll("ee","i").replaceAll("oo","u").replaceAll("[aeiou]","");}
    static List<People> find(Context c,String query){
        String num=safeNumber(query);if(!num.isEmpty())return Collections.singletonList(new People(num,num));
        String n=normalize(query), alt=latin(n), familiar=familiar(query);
        if(n.isEmpty())return new ArrayList<>();
        TreeMap<Integer,LinkedHashMap<String,People>> byRank=new TreeMap<>();
        try(Cursor cur=c.getContentResolver().query(Phone.CONTENT_URI,new String[]{Phone.DISPLAY_NAME,Phone.NUMBER,Phone.NORMALIZED_NUMBER},null,null,Phone.DISPLAY_NAME+" ASC")){
            while(cur!=null&&cur.moveToNext()){
                String name=clean(cur.getString(0));
                String raw=cur.getString(1);if(name.isEmpty()||raw==null)continue;
                String number=safeNumber(raw);if(number.isEmpty())continue;
                String intl=cur.getString(2);if(intl!=null&&allowed(intl)&&intl.startsWith("+"))number=intl;
                String t=normalize(name); int rank=0;
                if(!n.equals(t)){
                    if(familiar(t).equals(familiar))rank=1;
                    else if(t.startsWith(n+" ")||(" "+t+" ").contains(" "+n+" "))rank=2;
                    else if(!alt.equals(n)&&(t.equals(alt)||alt.equals(t+"a")||t.startsWith(alt+" ")||
                       (consonants(alt).length()>=3&&consonants(t).equals(consonants(alt)))))rank=3;
                    else continue;
                }
                if(!byRank.containsKey(rank))byRank.put(rank,new LinkedHashMap<>());
                People entry=new People(name,number);
                byRank.get(rank).put(entry.whatsapp(),entry);
            }
        }
        if(byRank.isEmpty())return new ArrayList<>();
        return new ArrayList<>(byRank.firstEntry().getValue().values());
    }
}
