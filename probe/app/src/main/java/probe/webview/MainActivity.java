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
                log("HOOKED " + owner.getName() + "." + name);
            } catch (Throwable t) {
                log("HOOK_FAILED " + owner.getName() + "." + name + " " + Log.getStackTraceString(t));
            }
        }
        return count;
    }

    private void installInit() {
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
    }

    private void installHooks(String mode) {
        installInit();
        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
            }
        };
        int n = 0;
        if ("native".equals(mode) || "all".equals(mode)) {
            n += hookAll(Runtime.class, "load0", hook);
            n += hookAll(Runtime.class, "loadLibrary0", hook);
        }
        if ("forname".equals(mode) || "all".equals(mode)) {
            n += hookAll(Class.class, "forName", hook);
        }
        if ("webview".equals(mode) || "all".equals(mode)) {
            n += hookAll(WebView.class, "loadUrl", hook);
        }
        log("HOOKS_TOTAL " + n + " mode=" + mode);
    }

    private void probe(final String requestedMode, final boolean debugfirst) {
        final TextView tv = new TextView(this);
        tv.setText("probe mode=" + requestedMode + " debugfirst=" + debugfirst);
        setContentView(tv, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        String workingMode = requestedMode;
        boolean preinit = workingMode.startsWith("preinit_");
        if (preinit) {
            try {
                WebView warm = new WebView(this);
                warm.loadUrl("about:blank");
                log("PROBE_PREINIT_OK mode=" + requestedMode);
            } catch (Throwable t) {
                log("PROBE_PREINIT_FAIL mode=" + requestedMode + " " + Log.getStackTraceString(t));
            }
            workingMode = workingMode.substring("preinit_".length());
        }
        final String mode = workingMode;
        if ("initonly".equals(mode)) {
            installInit();
        } else if (!"plain".equals(mode)) {
            installHooks(mode);
        }
        if (debugfirst) {
            try {
                WebView.setWebContentsDebuggingEnabled(false);
                log("PROBE_DEBUG_FIRST_OK mode=" + mode);
            } catch (Throwable t) {
                log("PROBE_DEBUG_FIRST_FAIL mode=" + mode + " " + Log.getStackTraceString(t));
            }
        }
        try {
            WebView wv = new WebView(this);
            log("PROBE_CREATE_OK mode=" + mode + " debugfirst=" + debugfirst);
            wv.getSettings().setJavaScriptEnabled(true);
            wv.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    log("PROBE_PAGE_OK mode=" + mode + " debugfirst=" + debugfirst);
                }
            });
            wv.loadUrl("data:text/html,<html><body><h1>probe</h1></body></html>");
            tv.setText("probe mode=" + mode + " created OK");
        } catch (Throwable t) {
            log("PROBE_CREATE_FAIL mode=" + mode + " " + Log.getStackTraceString(t));
            tv.setText("probe mode=" + mode + " FAILED: " + t);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final String mode = getIntent() != null && getIntent().getStringExtra("mode") != null
                ? getIntent().getStringExtra("mode") : "plain";
        final boolean debugfirst = getIntent() != null && getIntent().getBooleanExtra("debugfirst", false);
        log("ACTIVITY_START mode=" + mode + " debugfirst=" + debugfirst);
        runOnUiThread(() -> probe(mode, debugfirst));
    }
}
