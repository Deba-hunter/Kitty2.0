package in.kitty.voice;

import android.content.*;
import android.net.Uri;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.*;
import java.util.regex.Pattern;
import static in.kitty.voice.ScreenControl.*;

/** One request, one visible result and at most one click. No coordinates or arbitrary deep links. */
final class YouTube {
    static final String PKG="com.google.android.youtube";
    static final Pattern SKIP=Pattern.compile("(?iu)(?:\\b(?:ad|ads|sponsored|promoted|advertisement|shorts|playlist|subscribers|subscribe|install|shop now|visit site|download|members only|upcoming|premiere reminder|live now)\\b|विज्ञापन|प्रायोजित|शॉर्ट्स|सदस्यता|ବିଜ୍ଞାପନ|ପ୍ରାୟୋଜିତ)");
    static final Pattern INFO=Pattern.compile("(?iu)(?:\\b(?:views?|minutes?|seconds?|hours?|watching|mins?|secs?)\\b|\\b\\d{1,3}:\\d{2}\\b|बार देखा|व्यू|मिनट|सेकंड|घंटे|ଦର୍ଶନ|ମିନିଟ୍|ଥର ଦେଖା|ଭ୍ୟୁ)");
    static String videoId(String query){
        try{
            Uri u=Uri.parse(query.trim());
            if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getPort()!=-1)return "";
            String host=u.getHost().toLowerCase(Locale.ROOT), result="";
            if(host.equals("youtu.be")&&u.getPathSegments().size()==1)result=u.getLastPathSegment();
            else if(host.matches("(?:(?:m|www|music)\\.)?youtube\\.com")){
                if("/watch".equals(u.getPath()))result=u.getQueryParameter("v");
                else if(u.getPathSegments().size()==2&&u.getPathSegments().get(0).matches("shorts|live|embed"))result=u.getLastPathSegment();
            }
            return result!=null&&result.matches("[a-zA-Z0-9_-]{11}")?result:"";
        }catch(RuntimeException ex){return "";}
    }
    static Intent watch(Context c,String id){
        if(!id.matches("[a-zA-Z0-9_-]{11}"))return null;
        Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/watch?v="+id));
        if(new Intent(i).setPackage(PKG).resolveActivity(c.getPackageManager())!=null)i.setPackage(PKG);
        return i;
    }
    static String info(AccessibilityNodeInfo n){
        return (str(n.getText())+" "+str(n.getContentDescription())).trim();
    }
    static boolean skip(AccessibilityNodeInfo n){
        return SKIP.matcher(info(n)).find()||id(n).matches(".*(?:promoted|sponsor|shorts|ad_badge|ad_layout|ad_video|ad_container|reel_|playlist|menu_button|channel_name|overflow|subscribe_button).*");
    }
    static boolean badCard(AccessibilityNodeInfo card,int depth,int[] left){
        if(card==null||depth>4||left[0]--<=0)return false;
        // A regular video card often includes its own channel label and overflow button.
        // Ignore these as click targets without rejecting the rest of the video.
        if(SKIP.matcher(info(card)).find()||id(card).matches(".*(?:promoted|sponsor|shorts|ad_badge|ad_layout|ad_video|ad_container|reel_|playlist).*"))return true;
        for(int i=0;i<card.getChildCount()&&left[0]>0;i++)if(badCard(card.getChild(i),depth+1,left))return true;
        return false;
    }
    static boolean player(Page p){
        for(AccessibilityNodeInfo n:p.nodes){
            if(!exposed(n))continue;
            if(id(n).matches("watch_player|player_view|watch_player_container|player_control_play_pause_replay_button|player_controls_base_container|watch_while_player|watch_player_overlay|player_overlays|player_container")&&rect(n).height()>rect(p.nodes.get(0)).height()*.17)return true;
            if(id(n).matches("player_control_play_pause_replay_button|play_pause_button")&&title(n).matches("pause|रोकें|पॉज़ करें|विराम दें|pause video"))return true;
        }
        return false;
    }
    static String norm(String s){return People.normalize(s).replaceAll("(?iu)\\b(odia|oriya|ଓଡ଼ିଆ|ओड़िया|ओडिया)\\b","odia").replaceAll("(?iu)\\b(हिन्दी|हिंदी)\\b","hindi");}
    static String mainWords(String s){
        String t=norm(s).replaceAll("(?iu)(?:^|\\s)(?:songs?|music|full|official|videos?|audio|gana|gaana|gane|gaane|geet|गाना|गाने|सॉन्ग|गीत|वीडियो|का|के|की|वाला|वाली|ଗୀତ|by|ka|ki|ke|wala|wali|the|on|of)(?= |$)"," ").trim().replaceAll(" +"," ");
        return t.isEmpty()?norm(s):t;
    }
    static int score(String q,String candidate){
        String t=norm(candidate),words=mainWords(q);
        if(words.isEmpty())return -1;
        if((" "+t+" ").contains(" "+words+" "))return t.startsWith(words)?105:95;
        int match=0;String[] parts=words.split(" ");
        for(String token:parts)if((" "+t+" ").contains(" "+token+" "))match++;
        if(match>0&&match*3>=parts.length*2)return 55+match*30/parts.length;
        return -1;
    }
    static final class Result {
        final AccessibilityNodeInfo button;
        final int rank,top;
        Result(AccessibilityNodeInfo b,int r,int y){button=b;rank=r;top=y;}
    }
    static boolean containsQuery(Page p,String query){
        if(query.isEmpty())return false;
        for(AccessibilityNodeInfo n:p.nodes)if(exposed(n)&&score(query,info(n))>0)return true;
        return false;
    }
    static Result best(Page p,String q,boolean first){return best(p,q,first,People.latin(q));}
    static Result best(Page p,String q,boolean first,String alt){
        if(!p.app.equals("youtube")||!PKG.equals(p.pkg)||p.nodes.isEmpty()||player(p))return null;
        Result best=null;
        String normalized=norm(q);
        boolean requestedPage=false;
        for(AccessibilityNodeInfo n:p.nodes){
            if(!exposed(n))continue;
            String name=id(n);
            if(normalized.isEmpty())continue;
            if((name.contains("search")||n.isEditable())&&norm(info(n)).contains(normalized))requestedPage=true;
            else if(rect(n).top<rect(p.nodes.get(0)).height()*.2&&title(n).equals(normalized))requestedPage=true;
        }
        Rect viewport=rect(p.nodes.get(0));
        for(AccessibilityNodeInfo n:p.nodes){
            if(!exposed(n)||n.isEditable()||skip(n))continue;
            String id=id(n);
            if(id.matches(".*(?:search|navigation|thumbnail_menu|voice_search|description_button|suggestion|avatar|header|player_|miniplayer|filter_chip|channel_icon).*"))continue;
            String label=info(n);if(label.isEmpty())continue;
            boolean video=id.matches("video_title|video_renderer|video_item|video_title_text_view|video_list_item|video_container|video_with_context|video_title_text|video_card");
            if(!video&&!INFO.matcher(label).find())continue;
            AccessibilityNodeInfo button=p.clickable(n);
            if(button==null||button.isEditable()||button.isCheckable()||button.isLongClickable()&&id(button).contains("menu"))continue;
            Rect box=rect(button);
            if(!box.isEmpty()&&!viewport.isEmpty()&&(!Rect.intersects(viewport,box)||box.height()>viewport.height()*.88))continue;
            if(badCard(button,0,new int[]{45}))continue;
            AccessibilityNodeInfo parent=button.getParent();
            if(parent!=null&&(skip(parent)||(!parent.isScrollable()&&parent.getChildCount()<=7&&
                    rect(parent).height()<=box.height()+Math.max(90,box.height()/2)&&badCard(parent,0,new int[]{25}))))continue;
            int weight=first?1:score(normalized,label);
            if(!first&&weight<0&&!alt.equals(normalized))weight=score(alt,label);
            if(!first&&weight<0&&requestedPage){
                boolean broad=normalized.matches("(?:hindi|odia|english) (?:song|songs|music)|हिंदी गाना|odia ଗୀତ");
                // Cross-script choices are useful for Hindi/Odia voice searches with English titles.
                boolean indic=normalized.matches("(?s).*[\\u0900-\\u0dff].*");
                boolean titleIndic=label.matches("(?s).*[\\u0900-\\u0dff].*");
                if(broad||indic!=titleIndic)weight=1;
            }
            if(weight<0)continue;
            if(!first&&weight>1&&label.toLowerCase(Locale.ROOT).matches("(?s).*(official|full song|audio|music video).*"))weight+=5;
            if(best==null||weight>best.rank||weight==best.rank&&box.top<best.top)best=new Result(button,weight,box.top);
        }
        return best;
    }
}
