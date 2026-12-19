package probe.webview;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

public class MainActivity extends Activity {
    private static final String TAG = "PROBE";

    private static void log(String s) {
        Log.i(TAG, s);
    }

    private static int hookAll(Class<?> owner, String name, XC_MethodHook hook) {
        int count = 0;
        for (Method m : owner.getDeclaredMethods()) {
            if (!m.getName().equals(name)) continue;
            try {
                XposedBridge.hookMethod(m, hook);
                count++;
                log("HOOKED " + owner.getName() + "." + name + m);
            } catch (Throwable t) {
                log("HOOK_FAILED " + owner.getName() + "." + name + " " + Log.getStackTraceString(t));
            }
        }
        return count;
    }

    private void installHooks() {
        try {
            log("DISABLE_HIDDEN_API " + XposedBridge.disableHiddenApiRestrictions());
        } catch (Throwable t) {
            log("DISABLE_HIDDEN_API_FAILED " + Log.getStackTraceString(t));
        }
        try {
            log("DISABLE_PROFILE_SAVER " + XposedBridge.disableProfileSaver());
        } catch (Throwable t) {
            log("DISABLE_PROFILE_SAVER_FAILED " + Log.getStackTraceString(t));
        }
        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
            }
        };
        int n = 0;
        n += hookAll(Runtime.class, "load0", hook);
        n += hookAll(Runtime.class, "loadLibrary0", hook);
        n += hookAll(Class.class, "forName", hook);
        n += hookAll(WebView.class, "loadUrl", hook);
        log("HOOKS_TOTAL " + n);
    }

    private void probe(final boolean hooks, final boolean debugfirst) {
        final TextView tv = new TextView(this);
        tv.setText("probe hooks=" + hooks);
        setContentView(tv, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (hooks) {
            installHooks();
        }
        if (debugfirst) {
            try {
                WebView.setWebContentsDebuggingEnabled(false);
                log("PROBE_DEBUG_FIRST_OK hooks=" + hooks);
            } catch (Throwable t) {
                log("PROBE_DEBUG_FIRST_FAIL hooks=" + hooks + " " + Log.getStackTraceString(t));
            }
        }
        try {
            WebView wv = new WebView(this);
            log("PROBE_CREATE_OK hooks=" + hooks + " debugfirst=" + debugfirst);
            wv.getSettings().setJavaScriptEnabled(true);
            wv.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    log("PROBE_PAGE_OK hooks=" + hooks + " debugfirst=" + debugfirst + " url=" + url);
                }
            });
            wv.loadUrl("data:text/html,<html><body><h1>probe</h1></body></html>");
            tv.setText("probe hooks=" + hooks + " created OK");
        } catch (Throwable t) {
            log("PROBE_CREATE_FAIL hooks=" + hooks + " debugfirst=" + debugfirst + " " + Log.getStackTraceString(t));
            tv.setText("probe hooks=" + hooks + " debugfirst=" + debugfirst + " FAILED: " + t);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final boolean hooks = getIntent() != null && getIntent().getBooleanExtra("hooks", false);
        final boolean debugfirst = getIntent() != null && getIntent().getBooleanExtra("debugfirst", false);
        log("ACTIVITY_START hooks=" + hooks + " debugfirst=" + debugfirst);
        runOnUiThread(() -> probe(hooks, debugfirst));
    }
}
