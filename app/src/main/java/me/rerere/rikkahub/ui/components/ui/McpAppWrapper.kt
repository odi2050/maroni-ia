package me.rerere.rikkahub.ui.components.ui

import android.util.Base64

internal object McpAppWrapper {
    fun html(appHtml: String): String {
        val csp = """<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; font-src data:; connect-src 'none'; form-action 'none'; base-uri 'none'">"""
        val encoded = Base64.encodeToString(
            (csp + appHtml).toByteArray(Charsets.UTF_8), Base64.NO_WRAP
        )
        return """<!doctype html><html><head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; frame-src data:; base-uri 'none'; form-action 'none'">
</head><body style="margin:0">
<iframe id="app" sandbox="allow-scripts" style="border:0;width:100%;height:100vh"></iframe>
<script>
"use strict";
const frame = document.getElementById("app");
const host = window.maroniHost;
if (host) {
  let pending = 0;
  window.addEventListener("message", function(e) {
    if (e.source !== frame.contentWindow || e.origin !== "null") return;
    if (!e.data || typeof e.data !== "object" || Array.isArray(e.data)) return;
    try {
      const raw = JSON.stringify(e.data);
      if (raw.length > 262144 || pending >= 16) return;
      if (e.data.id !== undefined) pending++;
      host.postMessage(raw);
    } catch (_) {}
  });
  host.onmessage = function(e) {
    try {
      const result = JSON.parse(e.data);
      if (pending > 0) pending--;
      frame.contentWindow.postMessage(result, "*");
    } catch (_) {}
  };
  frame.src = "data:text/html;base64,$encoded";
}
</script></body></html>"""
    }
}
