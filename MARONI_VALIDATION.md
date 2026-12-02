# Maroni IA — validation alpha

No build or Gradle test without explicit owner approval.

## Acceptance checks
- [ ] Compile debug APK and JVM tests.
- [ ] Install on Android; verify app identity, icon and language selection.
- [ ] Configure OpenAI, Mistral, Albert and custom HTTP/HTTPS endpoints with test credentials.
- [ ] Verify streaming, model discovery, attachments and MCP.
- [ ] Verify Keystore roundtrip, restart, tamper rejection and missing-key behavior.
- [ ] Inspect settings file for plaintext test credentials.
- [ ] Verify manual export and restore on same and different devices; do not use real secrets before this passes.
- [ ] Verify no Firebase or upstream update traffic; inspect logs for credentials.
- [ ] Verify HTTP warning without blocking local endpoints; TLS validation remains enabled.
- [ ] Verify French resources and fallback languages.
- [ ] Verify release links and signing strategy before distribution.

All checks pending execution. Debug APK is not a production release.
