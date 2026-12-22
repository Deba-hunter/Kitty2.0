package in.kitty.voice;

import android.content.*;
import android.os.Build;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import java.nio.charset.StandardCharsets;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;
import java.util.*;

final class Vault {
    private static final String ALIAS="KittyPrivateData1";
    final SharedPreferences prefs;
    private SecretKey key;
    Vault(Context c){prefs=c.getSharedPreferences("kitty1",0);}
    private synchronized SecretKey secret() throws Exception {
        if(key!=null)return key;
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS))key=(SecretKey)store.getKey(ALIAS,null);
        else {
            KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
            key=gen.generateKey();
        }
        return key;
    }
    private void put(String id,String text)throws Exception {
        if(Build.VERSION.SDK_INT<23){
            if(!"facts".equals(id))throw new Exception();
            prefs.edit().putString(id,text).apply();return;
        }
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,secret());
        c.updateAAD(id.getBytes(StandardCharsets.UTF_8));
        String v=Base64.encodeToString(c.getIV(),2)+"."+Base64.encodeToString(c.doFinal(text.getBytes(StandardCharsets.UTF_8)),2);
        prefs.edit().putString(id,v).apply();
    }
    private String get(String id)throws Exception {
        String v=prefs.getString(id,"");if(v.isEmpty()||Build.VERSION.SDK_INT<23)return v;
        String[] parts=v.split("\\.",2);
        // Handle pre-Marshmallow notes after a system upgrade.
        if("facts".equals(id)&&v.startsWith("[")){put(id,v);return v;}
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,secret(),new GCMParameterSpec(128,Base64.decode(parts[0],2)));
        c.updateAAD(id.getBytes(StandardCharsets.UTF_8));
        return new String(c.doFinal(Base64.decode(parts[1],2)),StandardCharsets.UTF_8);
    }
    boolean hasGemini(){return prefs.contains("gemini_key");}
    void setGemini(String k)throws Exception{put("gemini_key",k);}
    String gemini()throws Exception{return get("gemini_key");}
    void forgetGemini(){prefs.edit().remove("gemini_key").remove("gemini").apply();}
    boolean hasKey(){return prefs.contains("api");}
    void setApi(String api)throws Exception{put("api",api);}
    String api()throws Exception{return get("api");}
    void removeKey(){prefs.edit().remove("api").remove("cloudStt").remove("ai").remove("rag").apply();}
    List<String> facts()throws Exception{
        List<String> r=new ArrayList<>();String f=get("facts");if(f.isEmpty())return r;
        JSONArray a=new JSONArray(f);for(int i=0;i<a.length();i++)r.add(a.getString(i));return r;
    }
    void save(List<String> notes)throws Exception{put("facts",new JSONArray(notes).toString());}
}
