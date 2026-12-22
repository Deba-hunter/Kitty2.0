package in.kitty.voice;

/** An in-memory link to a specific draft. No app messages are written to storage. */
final class Draft {
    final String pkg,name,body;
    final int window;
    final long created;
    Draft(String pkg,int window,String name,String body,long created){
        this.pkg=pkg;this.window=window;this.name=name;this.body=body;this.created=created;
    }
    boolean matches(String appPackage,int win,String text,boolean header,long now){
        return header&&!name.isEmpty()&&pkg.equals(appPackage)&&window==win&&now>=created&&now-created<60000
            &&!body.isEmpty()&&body.equals(text)&&!Recall.sensitive(text);
    }
    static boolean canSend(boolean enabled,boolean explicit,boolean verified,boolean isMessage,boolean unlocked){
        return enabled&&explicit&&verified&&isMessage&&unlocked;
    }
}
