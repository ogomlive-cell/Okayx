# oxyz — Zero-Server Decentralized P2P Social Mesh

**oxyz** is an offline-first, self-hosted Android social media platform engineered with a hyper-sonic dark UI, local AES-256-GCM end-to-end encryption, embedded Wi-Fi hotspot P2P serving, mDNS peer discovery, and bandwidth-throttled automatic queue sync — requiring **zero paid cloud servers**.

## Key Features

- **Hyper-Sonic Obsidian UI**: Jetpack Compose + Material 3 with bundled `Space Grotesk`, `Plus Jakarta Sans`, and `JetBrains Mono` typography, animated live peer radar, edge-to-edge chrome, and adaptive Navigation Bar / Navigation Rail layouts.
- **Offline-First Posts & Video Vault**: Create text, photo, and video posts offline using the zero-permission Android Photo Picker (`PickVisualMedia`). Media is cached locally in `filesDir/mesh_cache/`, indexed in Room with SHA-256 content addressing (`oxz_<hash>`), and encrypted as `.oxyz` blobs.
- **Embedded Hotspot P2P HTTP Node (`:8787`)**: Turns your phone into a self-hosted web & sync node! Any device connected to your mobile hotspot can open `http://<phone-ip>:8787` directly in a browser or sync via another `oxyz` app with zero internet.
- **Automatic LAN/Hotspot Discovery**: Uses Android `NsdManager` (`_oxyz._tcp.`) to discover nearby `oxyz` devices automatically, plus manual IP:Port pairing.
- **Bandwidth-Throttled Auto-Sync**: Configurable token-bucket rate limiter (`32 KB/s` → `1 MB/s` / `∞`) and Wi-Fi/Hotspot-only mode that automatically drains the encrypted outbox when connectivity returns.
- **Real End-to-End Encryption**: Uses `AES/GCM/NoPadding` (256-bit) with a shareable/rotatable channel key and ECDSA (`secp256r1`) node identity fingerprints.
- **Long-Distance Self-Hosted Relay**: Point `oxyz` at your own free home PC, Raspberry Pi, or tunnel endpoint implementing `/api/node` and `/api/sync` for internet-wide syncing without paid servers.

## Embedded Node API

When the Hotspot P2P node is active (default port `8787`), each phone exposes:

| Endpoint | Method | Description |
|---|---|---|
| `/` | `GET` | Browser-friendly self-hosted feed portal |
| `/api/node` | `GET` | Node metadata, ECDSA fingerprint, uptime, post count |
| `/api/feed` | `GET` | JSON list of encrypted post envelopes |
| `/api/media/{cid}` | `GET` | Bandwidth-throttled cached media/video stream |
| `/api/sync` | `POST` | Accept an incoming encrypted post envelope from a peer |

## Build Requirements

- Android Studio / Gradle (AGP 9.x, Kotlin 2.4.x)
- `minSdk 24`, `targetSdk 37`
- Zero broad storage permissions required (uses Android Photo Picker)

```bash
./gradlew :app:assembleDebug
```

## License

MIT License — Open source, self-hosted, decentralized.
