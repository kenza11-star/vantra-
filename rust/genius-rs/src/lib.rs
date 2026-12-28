// SPDX-License-Identifier: GPL-3.0-only
//
// Rust port of the pure logic in
// providers/genius/src/main/kotlin/com/music/genius/Genius.kt
//
// Ported here: normalize(), score() and read() (JSON song -> GeniusSong).
// NOT ported yet (next phase): the HTTP client, the in-memory cache, the
// coroutine entry point `song()`, and the JNI bridge back into Kotlin.
// The Kotlin original stays the source of truth for behaviour; the tests in
// tests/ replay fixture JSON shaped like Genius' API answers and pin the
// exact scores/fields the Kotlin code would produce.

use serde::Serialize;
use serde_json::Value;

/// A title match (80 or 40) plus the artist (40): anything less is a
/// different song. Mirrors `GoodMatch` in Genius.kt.
pub const GOOD_MATCH: i32 = 60;

/// What Genius knows about one song; whatever it didn't say stays `None`
/// or empty. Mirrors the `GeniusSong` data class.
#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct GeniusSong {
    pub title: String,
    pub artist: String,
    /// The song's "about", written by fans and sometimes the artist;
    /// `None` when nobody has yet.
    pub about: Option<String>,
    /// e.g. "2014-03-17"
    pub release_date: Option<String>,
    pub album: Option<String>,
    pub writers: Vec<String>,
    pub producers: Vec<String>,
    pub genres: Vec<String>,
    pub page_url: String,
    pub artist_image_url: Option<String>,
    pub spotify_id: Option<String>,
    pub apple_music_id: Option<String>,
}

/// Lowercase, then collapse every run of non-letter/non-number characters
/// into a single space and trim. Mirrors Kotlin's
/// `text.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()`.
///
/// Note: Rust's `char::is_alphanumeric` covers Unicode letters and numbers;
/// it is the closest std equivalent of `\p{L}` + `\p{N}` without pulling in
/// the regex crate.
pub fn normalize(text: &str) -> String {
    let mut out = String::with_capacity(text.len());
    let mut pending_space = false;
    for ch in text.to_lowercase().chars() {
        if ch.is_alphanumeric() {
            if pending_space && !out.is_empty() {
                out.push(' ');
            }
            pending_space = false;
            out.push(ch);
        } else {
            pending_space = true;
        }
    }
    out
}

/// Score one search hit against the wanted title/artist.
/// Mirrors `score()` in Genius.kt exactly:
///
/// - artist name starting with "Genius " (translations/romanizations Genius
///   files under itself) scores 0 outright;
/// - title: 80 when any of (full title, before "(", inside "(...)") equals
///   the wanted title after normalization, else 40 when one contains the
///   other, else 0;
/// - +40 when the normalized artist matches or contains the wanted artist.
pub fn score(result: &Value, title: &str, artist: &str) -> i32 {
    let artist_name = obj(result, "primary_artist")
        .and_then(|a| string(a, "name"))
        .unwrap_or_default();
    // Genius files translations and romanizations under its own
    // "Genius English Translations" and friends.
    if artist_name.starts_with("Genius ") {
        return 0;
    }
    let wanted = normalize(title);
    let shown = string(result, "title").unwrap_or_default();
    // Titles come as "フィナーレ。(finale.)": either half may be the one
    // the player knows.
    let names: Vec<String> = [
        shown.clone(),
        substring_before(&shown, '(').to_string(),
        substring_before_last(substring_after(&shown, '('), ')').to_string(),
    ]
    .iter()
    .map(|n| normalize(n))
    .filter(|n| !n.is_empty())
    .collect();
    let mut score = if names.contains(&wanted) {
        80
    } else if names
        .iter()
        .any(|n| n.contains(&wanted) || wanted.contains(n.as_str()))
    {
        40
    } else {
        0
    };
    let artists: Vec<String> = [
        artist_name.clone(),
        substring_before(&artist_name, '(').to_string(),
        string(result, "artist_names").unwrap_or_default(),
    ]
    .iter()
    .map(|a| normalize(a))
    .collect();
    let wanted_artist = normalize(artist);
    if !wanted_artist.is_empty()
        && artists
            .iter()
            .any(|a| !a.is_empty() && (a == &wanted_artist || a.contains(&wanted_artist)))
    {
        score += 40;
    }
    score
}

/// Parse the `song` object of a Genius song-detail response.
/// Mirrors `read()` in Genius.kt, including its quirks: an about of "?"
/// means nobody wrote one yet, the placeholder `default_avatar` image is
/// dropped, only tags marked `primary` count as genres, and the Spotify id
/// falls back to the tail of the Spotify media URL.
pub fn read_song(song: &Value) -> GeniusSong {
    let about = obj(song, "description")
        .and_then(|d| string(d, "plain"))
        .map(|s| s.trim().to_string())
        .filter(|s| !s.is_empty() && s != "?");
    let media: Vec<&Value> = array(song, "media")
        .iter()
        .filter(|m| m.is_object())
        .collect();
    GeniusSong {
        title: string(song, "title").unwrap_or_default(),
        artist: obj(song, "primary_artist")
            .and_then(|a| string(a, "name"))
            .unwrap_or_default(),
        about,
        release_date: string(song, "release_date"),
        album: obj(song, "album").and_then(|a| string(a, "name")),
        writers: names(song, "writer_artists"),
        producers: names(song, "producer_artists"),
        // The tags Genius marks primary are genres; the rest are places
        // and languages.
        genres: array(song, "tags")
            .iter()
            .filter(|t| t.get("primary").and_then(Value::as_bool) == Some(true))
            .filter_map(|t| string(t, "name"))
            .collect(),
        page_url: string(song, "url").unwrap_or_default(),
        artist_image_url: obj(song, "primary_artist")
            .and_then(|a| string(a, "image_url"))
            .filter(|u| !u.contains("default_avatar")),
        spotify_id: string(song, "spotify_uuid").or_else(|| {
            media
                .iter()
                .find(|m| string(m, "provider").as_deref() == Some("spotify"))
                .and_then(|m| string(m, "url"))
                .map(|u| substring_after_last(&u, '/').to_string())
        }),
        apple_music_id: string(song, "apple_music_id"),
    }
}

// --- helpers mirroring the Kotlin JsonObject extensions -------------------

fn obj<'a>(value: &'a Value, key: &str) -> Option<&'a Value> {
    value.get(key).filter(|v| v.is_object())
}

/// Kotlin: `(this[key] as? JsonPrimitive)?.contentOrNull?.trim()
/// .takeIf { it.isNotEmpty() }`. Note contentOrNull also stringifies
/// number/boolean primitives; Genius sends these fields as strings, and
/// we deliberately only accept strings here.
fn string(value: &Value, key: &str) -> Option<String> {
    let s = value.get(key)?.as_str()?.trim();
    if s.is_empty() {
        None
    } else {
        Some(s.to_string())
    }
}

fn array<'a>(value: &'a Value, key: &str) -> &'a [Value] {
    value
        .get(key)
        .and_then(Value::as_array)
        .map(Vec::as_slice)
        .unwrap_or(&[])
}

fn names(song: &Value, key: &str) -> Vec<String> {
    array(song, key)
        .iter()
        .filter_map(|item| string(item, "name"))
        .collect()
}

// --- Kotlin substring semantics -------------------------------------------
// substringBefore(d): whole string when d is absent.
// substringAfter(d, ""): "" when d is absent.
// substringBeforeLast(d): whole string when d is absent.
// substringAfterLast(d): whole string when d is absent.

fn substring_before(s: &str, delim: char) -> &str {
    match s.find(delim) {
        Some(i) => &s[..i],
        None => s,
    }
}

fn substring_after(s: &str, delim: char) -> &str {
    match s.find(delim) {
        Some(i) => &s[i + delim.len_utf8()..],
        None => "",
    }
}

fn substring_before_last(s: &str, delim: char) -> &str {
    match s.rfind(delim) {
        Some(i) => &s[..i],
        None => s,
    }
}

fn substring_after_last(s: &str, delim: char) -> &str {
    match s.rfind(delim) {
        Some(i) => &s[i + delim.len_utf8()..],
        None => s,
    }
}
