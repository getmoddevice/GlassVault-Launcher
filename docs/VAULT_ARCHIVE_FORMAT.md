# Portable Vault Archive Format

GlassVault's `.vault` files are a custom encrypted container, not ZIP archives. New exports use the streaming format so media payloads do not need to be assembled as a single JSON/Base64 byte array.

## Current format

- The outer container uses the `GVP2` marker and version 2, with a random salt and a passphrase-derived AES-256 key.
- The encrypted payload is chunked `GVS2` AES-GCM data. Each chunk is authenticated with its sequence number and final-chunk marker; truncation, reordering, or modification is rejected.
- The decrypted archive payload uses the `GVM2` marker and version 2. It contains item metadata followed by length-delimited media bytes. Import encrypts each item into app-private storage as it is read.
- The app does not write decrypted archive payloads to a temporary file. Failed or unauthenticated imports remove any media files created during that attempt and leave the existing index unchanged.

## Compatibility

The importer still accepts the v1.0.0 `GVLT` passphrase-encrypted JSON/Base64 archive. That legacy format is necessarily buffered in memory while it is decoded; re-exporting it creates the current streaming format. Local media stored in the earlier single-blob encryption envelope remains readable. Importing a legacy portable archive writes its media into the current chunked local-storage format.

The archive passphrase is separate from the Android Keystore key used for files stored on the device. Keep a separate, secure copy of the passphrase; GlassVault cannot recover it.
