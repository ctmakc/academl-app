package com.academl.app;

import android.net.Uri;
import android.os.Bundle;
import android.webkit.ServiceWorkerClient;
import android.webkit.ServiceWorkerController;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import com.getcapacitor.Bridge;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebViewClient;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends BridgeActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Read on the UI thread: shouldInterceptRequest runs on a WebView worker thread,
        // where WebView methods (getSettings) throw.
        final String ua = bridge.getWebView().getSettings().getUserAgentString();
        bridge.setWebViewClient(new AppWebViewClient(bridge, ua));
        // Page navigations of academl.com go through its service worker (sw.js, network-first),
        // and those requests reach Capacitor through the ServiceWorkerClient: same fix there.
        ServiceWorkerController.getInstance().setServiceWorkerClient(
            new ServiceWorkerClient() {
                @Override
                public WebResourceResponse shouldInterceptRequest(WebResourceRequest request) {
                    return bridge.getLocalServer().shouldInterceptRequest(AppWebViewClient.withUserAgent(request, ua));
                }
            }
        );
    }

    /**
     * Capacitor re-requests every HTML page of the remote site itself (HttpURLConnection, to inject
     * the bridge script) and copies the headers the WebView hands over, whose User-Agent lacks the
     * appended "AcademlApp/1.0". The site recognises the app by "AcademlApp/1.0" in the User-Agent (no purchase
     * paths in the app), so the WebView's own User-Agent is added to every intercepted request.
     */
    static class AppWebViewClient extends BridgeWebViewClient {

        private final String userAgent;

        AppWebViewClient(Bridge bridge, String userAgent) {
            super(bridge);
            this.userAgent = userAgent;
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            return super.shouldInterceptRequest(view, withUserAgent(request, userAgent));
        }

        static WebResourceRequest withUserAgent(final WebResourceRequest r, final String ua) {
            if (ua == null) return r;
            // The header the WebView hands over carries its default User-Agent, without the
            // appended "AcademlApp/1.0": replace it with the one the page itself reports.
            final Map<String, String> headers = new HashMap<>();
            for (Map.Entry<String, String> e : r.getRequestHeaders().entrySet()) {
                if (!"User-Agent".equalsIgnoreCase(e.getKey())) headers.put(e.getKey(), e.getValue());
            }
            headers.put("User-Agent", ua);
            return new WebResourceRequest() {
                @Override
                public Uri getUrl() {
                    return r.getUrl();
                }

                @Override
                public boolean isForMainFrame() {
                    return r.isForMainFrame();
                }

                @Override
                public boolean isRedirect() {
                    return r.isRedirect();
                }

                @Override
                public boolean hasGesture() {
                    return r.hasGesture();
                }

                @Override
                public String getMethod() {
                    return r.getMethod();
                }

                @Override
                public Map<String, String> getRequestHeaders() {
                    return headers;
                }
            };
        }
    }
}
