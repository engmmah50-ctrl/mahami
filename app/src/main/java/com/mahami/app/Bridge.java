package com.mahami.app;

import android.content.Context;
import android.webkit.JavascriptInterface;

/** Methods the page calls as window.Android.* */
public class Bridge {
    private final Context ctx;

    Bridge(Context c) {
        ctx = c.getApplicationContext();
    }

    /** json: [{key, at (epoch ms), title, body}] — replaces every reminder scheduled before. */
    @JavascriptInterface
    public void setAll(String json) {
        Alarms.replaceAll(ctx, json);
    }

    @JavascriptInterface
    public boolean saveBackup(String name, String text) {
        return Backup.save(ctx, name, text);
    }
}
