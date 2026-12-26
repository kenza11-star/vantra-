# genius-rs

Rust port of the pure logic in `providers/genius/.../Genius.kt`, the first
unit of the gradual Kotlin → Rust migration. License: GPL-3.0-only, same as
the rest of Vantra.

## Ported

- `normalize()` — lowercase + collapse non-alphanumeric runs to one space.
- `score()` — search-hit scoring, including rejecting "Genius …"
  translation artists, the 80/40 title rules (either half of a
  `フィナーレ。(finale.)`-style title may match), +40 for the artist, and
  `GOOD_MATCH = 60`.
- `read_song()` — Genius song-detail JSON → `GeniusSong` (about, release
  date, album, writers, producers, primary-tag genres, page URL, artist
  image without the `default_avatar` placeholder, Spotify id from
  `spotify_uuid` or the Spotify media URL, Apple Music id).

Behaviour is pinned by fixture tests in `tests/genius_fixtures.rs` using
JSON shaped like Genius' API answers.

## Not ported yet (next phase)

- HTTP calls to `genius.com/api` (search + song detail) — stays in Kotlin
  (OkHttp) for now; a Rust version would use reqwest.
- The in-memory lookup cache and the coroutine entry point `song()`.
- The JNI/UniFFI bridge that lets the Kotlin app call this crate as a
  native `.so`. Until then this crate is standalone and unused by the app.

## Test

```sh
cargo test
cargo fmt --check
cargo clippy --all-targets
```
