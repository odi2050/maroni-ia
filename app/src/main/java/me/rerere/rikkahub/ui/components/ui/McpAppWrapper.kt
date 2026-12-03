package me.rerere.rikkahub.ui.components.ui

import android.util.Base64

internal object McpAppWrapper {
    fun html(appHtml: String): String {
        val csp = """<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data: blob:; font-src data:; media-src data: blob:; connect-src 'none'; form-action 'none'; base-uri 'none'">"""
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
  const pending = new Map();
  let windowStart = Date.now();
  let count = 0;
  function requestKey(id) { return JSON.stringify(id); }
  window.addEventListener("message", function(e) {
    if (e.source !== frame.contentWindow || e.origin !== "null") return;
    if (!e.data || typeof e.data !== "object" || Array.isArray(e.data)) return;
    try {
      const raw = JSON.stringify(e.data);
      const now = Date.now();
      if (now - windowStart >= 1000) { windowStart = now; count = 0; }
      if (++count > 32 || raw.length > 262144 || pending.size >= 16) return;
      if (e.data.id !== undefined) {
        const id = e.data.id;
        if (typeof id !== "string" && !Number.isSafeInteger(id)) return;
        const key = requestKey(id);
        if (pending.has(key)) return;
        pending.set(key, setTimeout(function() {
          pending.delete(key);
          frame.contentWindow.postMessage({
            jsonrpc: "2.0", id: id,
            error: {code: -32000, message: "Host request timed out"}
          }, "*");
        }, 180000));
      }
      host.postMessage(raw);
    } catch (_) {}
  });
  host.onmessage = function(e) {
    try {
      const result = JSON.parse(e.data);
      if (result.id !== undefined) {
        const key = requestKey(result.id);
        if (!pending.has(key)) return;
        clearTimeout(pending.get(key));
        pending.delete(key);
      }
      frame.contentWindow.postMessage(result, "*");
    } catch (_) {}
  };
  frame.src = "data:text/html;base64,$encoded";
}
</script></body></html>"""
    }
}
