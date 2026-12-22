package in.kitty.voice;

import android.telecom.*;
import android.net.Uri;

/** Does not screen out calls or store call history. */
public final class CallerId extends CallScreeningService {
    @Override public void onScreenCall(Call.Details d){
        if(android.os.Build.VERSION.SDK_INT<29||d.getCallDirection()!=Call.Details.DIRECTION_INCOMING)return;
        Uri u=d.getHandle();
        respondToCall(d,new CallResponse.Builder().setDisallowCall(false).build());
        Kitty kitty=(Kitty)getApplication();
        if(kitty.session!=null&&kitty.pref("calls")&&u!=null&&"tel".equals(u.getScheme()))
             kitty.session.caller(u.getSchemeSpecificPart());
    }
}
