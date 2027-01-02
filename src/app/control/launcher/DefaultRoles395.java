package app.control.launcher;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.provider.Telephony;
import android.telecom.TelecomManager;
/** 3.395: is Control already the default for a role? Marker: hide-default-options-3.395 */
public final class DefaultRoles395 {
    private DefaultRoles395(){}
    public static boolean held(Context c,String role){
        try{
            if("SMS".equals(role)) return c.getPackageName().equals(Telephony.Sms.getDefaultSmsPackage(c));
            if("DIALER".equals(role)){ TelecomManager tm=(TelecomManager)c.getSystemService(Context.TELECOM_SERVICE); return tm!=null&&c.getPackageName().equals(tm.getDefaultDialerPackage()); }
            if("HOME".equals(role)) return HomeRole.isHeld(c);
            if("AUTOFILL".equals(role)){ String s=Settings.Secure.getString(c.getContentResolver(),"autofill_service"); return s!=null&&s.contains(c.getPackageName()); }
            if("BROWSER".equals(role)){ Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://example.com")); i.addCategory(Intent.CATEGORY_BROWSABLE); android.content.pm.ResolveInfo r=c.getPackageManager().resolveActivity(i,65536); return r!=null&&r.activityInfo!=null&&c.getPackageName().equals(r.activityInfo.packageName); }
            if(Build.VERSION.SDK_INT>=29){ RoleManager rm=(RoleManager)c.getSystemService(RoleManager.class); if(rm!=null) return rm.isRoleHeld("android.app.role."+role); }
        }catch(Throwable ignored){}
        return false;
    }
    /** True when a "set Control as default" option is pointless because already default. */
    public static boolean hideOption(Context c,String label){
        if(c==null||label==null) return false;
        String l=label.toLowerCase(java.util.Locale.US);
        if(!(l.contains("make control")||l.contains("set control")||l.contains("set default")||l.contains("pick control")||l.contains("open autofill"))) return false;
        if(l.contains("sms")) return held(c,"SMS");
        if(l.contains("phone")||l.contains("dialer")) return held(c,"DIALER");
        if(l.contains("home")||l.contains("launcher")) return held(c,"HOME");
        if(l.contains("browser")) return held(c,"BROWSER");
        if(l.contains("autofill")) return held(c,"AUTOFILL");
        if(l.contains("assistant")) return held(c,"ASSISTANT");
        return false;
    }
}
