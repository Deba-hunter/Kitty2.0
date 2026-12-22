package in.kitty.voice;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import java.util.*;

final class Apps {
    static final Map<String,String> pkgs=new LinkedHashMap<>();
    static {
        pkgs.put("whatsapp","com.whatsapp");pkgs.put("instagram","com.instagram.android");
        pkgs.put("facebook","com.facebook.katana");pkgs.put("messenger","com.facebook.orca");
        pkgs.put("youtube","com.google.android.youtube");pkgs.put("google","com.google.android.googlequicksearchbox");
        pkgs.put("chrome","com.android.chrome");pkgs.put("maps","com.google.android.apps.maps");
        pkgs.put("messages","com.google.android.apps.messaging");pkgs.put("keep","com.google.android.keep");
        pkgs.put("spotify","com.spotify.music");pkgs.put("gmail","com.google.android.gm");pkgs.put("telegram","org.telegram.messenger");
    }
    static String label(String name){
        if("sms".equals(name))return "SMS";if("youtube".equals(name))return "YouTube";if("whatsapp".equals(name))return "WhatsApp";
        return name.isEmpty()?"App":name.substring(0,1).toUpperCase(Locale.ROOT)+name.substring(1);
    }
    static String from(String pkg){
        if("com.whatsapp.w4b".equals(pkg))return "whatsapp";
        for(Map.Entry<String,String> e:pkgs.entrySet())if(e.getValue().equals(pkg))return e.getKey();
        return "";
    }
    static Intent open(Context c,String app){
        if(app.equals("sms"))return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING);
        if(app.equals("settings"))return new Intent(Settings.ACTION_SETTINGS);
        if(app.equals("camera"))return new Intent("android.media.action.STILL_IMAGE_CAMERA");
        PackageManager pm=c.getPackageManager();
        String pkg=pkgs.get(app);
        if(pkg!=null){
            Intent it=pm.getLaunchIntentForPackage(pkg);
            if(it==null&&app.equals("whatsapp"))it=pm.getLaunchIntentForPackage("com.whatsapp.w4b");
            if(it==null&&app.matches("youtube|google|maps"))return search(c,app,"");
            return it;
        }
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Intent r=null;
        for(ResolveInfo info:pm.queryIntentActivities(launcher,0)){
            if(!People.normalize(info.loadLabel(pm).toString()).equals(People.normalize(app)))continue;
            if(r!=null)return null;
            r=pm.getLaunchIntentForPackage(info.activityInfo.packageName);
        }
        return r;
    }
    static Intent search(Context c,String app,String q){
        String path=app.equals("youtube")?"https://www.youtube.com/":app.equals("maps")?"https://www.google.com/maps/":"https://www.google.com/";
        if(!q.isEmpty())path+=(app.equals("youtube")?"results?search_query=":app.equals("maps")?"search/?api=1&query=":"search?q=")+Uri.encode(q);
        Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(path));
        if(app.matches("youtube|maps")&&new Intent(i).setPackage(pkgs.get(app)).resolveActivity(c.getPackageManager())!=null)i.setPackage(pkgs.get(app));
        if("youtube".equals(app)&&!q.isEmpty()&&i.getPackage()==null){
            Intent nativeSearch=new Intent(Intent.ACTION_SEARCH).setPackage(pkgs.get("youtube"))
                .putExtra(android.app.SearchManager.QUERY,q);
            if(nativeSearch.resolveActivity(c.getPackageManager())!=null)return nativeSearch;
        }
        return i;
    }
    static Intent play(Context c,String query){
        Intent i=new Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .setPackage(pkgs.get("youtube")).putExtra(android.app.SearchManager.QUERY,query)
            .putExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS,"vnd.android.cursor.item/audio")
            .putExtra(android.provider.MediaStore.EXTRA_MEDIA_TITLE,query);
        return i.resolveActivity(c.getPackageManager())==null?search(c,"youtube",query):i;
    }
    static Intent sms(People p,String draft){
        return new Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",p.number,null)).putExtra("sms_body",draft);
    }
    static Intent chat(Context c,People p,String draft){
        String pkg="com.whatsapp";
        PackageManager pm=c.getPackageManager();
        if(pm.getLaunchIntentForPackage(pkg)==null)pkg="com.whatsapp.w4b";
        Uri.Builder b=new Uri.Builder().scheme("https").authority("wa.me").appendPath(p.whatsapp());
        if(!draft.isEmpty())b.appendQueryParameter("text",draft);
        return new Intent(Intent.ACTION_VIEW,b.build()).setPackage(pkg);
    }
}
