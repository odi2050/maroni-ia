# Portable backup format — design pending implementation

The existing MaroniBackupCipher v1 is a bounded byte-array primitive, not a production archive format. Do not expose it as a complete backup feature.

## Proposed v2
- Prefer a reviewed streaming AEAD library, with dependency and Android compatibility review before adoption.
- Derive a 256-bit key using PBKDF2-HMAC-SHA256 with a fresh 16-byte salt and 600000 iterations. Version the KDF parameters and enforce bounds before deriving keys.
- Authenticate the format header and segment ordering, including a final authenticated segment; reject truncation, duplication, reordering and trailing data.
- Never publish or restore unauthenticated plaintext. Use private temporary files, clean up on failure and cancellation, and publish only after complete authentication.
- Integrate local, WebDAV and S3 through BackupManager; never silently fall back to plaintext on encryption failure.
- Preserve legacy ZIP import as an explicit compatibility path with a warning. Passwords must not be logged or included in exported settings.
- Validate large archives, wrong passwords, tampering, truncation, cancellation and cross-device restore before release.

No build or tests until owner approval.
