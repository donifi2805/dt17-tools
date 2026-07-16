package com.example

import android.webkit.JavascriptInterface

class ConsoleBridge(
    private val onLogReceived: (String) -> Unit,
    private val onErrorReceived: (String) -> Unit
) {
    @JavascriptInterface
    fun log(message: String) {
        onLogReceived(message)
    }

    @JavascriptInterface
    fun error(message: String) {
        onErrorReceived(message)
    }

    // Capture standard script to inject into head
    fun getInterceptorScript(): String {
        return """
            <script>
                (function() {
                    window.onerror = function(msg, url, line, col, error) {
                        if (window.AndroidBridge) {
                            window.AndroidBridge.error(msg + ' (Baris: ' + line + ')');
                        }
                        return false;
                    };
                    const origLog = console.log;
                    console.log = function(...args) {
                        const msg = args.join(' ');
                        if (window.AndroidBridge) {
                            window.AndroidBridge.log(msg);
                        }
                        origLog.apply(console, args);
                    };
                    const origWarn = console.warn;
                    console.warn = function(...args) {
                        const msg = 'WARN: ' + args.join(' ');
                        if (window.AndroidBridge) {
                            window.AndroidBridge.log(msg);
                        }
                        origWarn.apply(console, args);
                    };
                    const origError = console.error;
                    console.error = function(...args) {
                        const msg = args.join(' ');
                        if (window.AndroidBridge) {
                            window.AndroidBridge.error(msg);
                        }
                        origError.apply(console, args);
                    };
                    const origInfo = console.info;
                    console.info = function(...args) {
                        const msg = 'INFO: ' + args.join(' ');
                        if (window.AndroidBridge) {
                            window.AndroidBridge.log(msg);
                        }
                        origInfo.apply(console, args);
                    };
                })();
            </script>
        """.trimIndent()
    }
}
