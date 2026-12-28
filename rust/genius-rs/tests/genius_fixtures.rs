// SPDX-License-Identifier: GPL-3.0-only
//
// Fixture tests: JSON shaped like Genius' website API answers, with the
// expected scores/fields worked out from the Kotlin original
// (providers/genius/.../Genius.kt). If a port change alters behaviour,
// these are the cases that should catch it.

use genius_rs::{normalize, read_song, score, GOOD_MATCH};
use serde_json::json;

#[test]
fn normalize_lowercases_and_collapses_punctuation() {
    assert_eq!(normalize("  Hello,   WORLD! (Remix) "), "hello world remix");
    assert_eq!(normalize("フィナーレ。"), "フィナーレ");
    assert_eq!(normalize("AC/DC — T.N.T."), "ac dc t n t");
    assert_eq!(normalize(""), "");
    assert_eq!(normalize("?!…"), "");
}

#[test]
fn score_exact_title_and_artist() {
    let hit = json!({
        "title": "Blinding Lights",
        "artist_names": "The Weeknd",
        "primary_artist": { "name": "The Weeknd" }
    });
    assert_eq!(score(&hit, "Blinding Lights", "The Weeknd"), 120);
    assert!(score(&hit, "Blinding Lights", "The Weeknd") >= GOOD_MATCH);
}

#[test]
fn score_non_ascii_title_with_parenthesized_half() {
    // Genius shows "フィナーレ。(finale.)"; the player may know either half.
    let hit = json!({
        "title": "フィナーレ。(finale.)",
        "artist_names": "eill",
        "primary_artist": { "name": "eill" }
    });
    // Japanese half matches exactly (80) + artist (40).
    assert_eq!(score(&hit, "フィナーレ。", "eill"), 120);
    // Romanized half inside the parentheses also matches exactly.
    assert_eq!(score(&hit, "finale", "eill"), 120);
}

#[test]
fn score_rejects_genius_translation_artists() {
    let hit = json!({
        "title": "Blinding Lights (English Translation)",
        "artist_names": "Genius English Translations",
        "primary_artist": { "name": "Genius English Translations" }
    });
    assert_eq!(score(&hit, "Blinding Lights", "The Weeknd"), 0);
}

#[test]
fn score_partial_title_match_is_40_plus_artist() {
    let hit = json!({
        "title": "Blinding Lights (Live at SoFi Stadium)",
        "artist_names": "The Weeknd",
        "primary_artist": { "name": "The Weeknd" }
    });
    // "blinding lights live at sofi stadium" contains the wanted title,
    // and the before-"(" half equals it, so this is actually exact: 80+40.
    assert_eq!(score(&hit, "Blinding Lights", "The Weeknd"), 120);

    let hit = json!({
        "title": "Blinding Lights - Remix",
        "artist_names": "The Weeknd & ROSALÍA",
        "primary_artist": { "name": "The Weeknd" }
    });
    // No exact half; containment only: 40 + artist 40 = 80, still a match.
    assert_eq!(score(&hit, "Blinding Lights", "The Weeknd"), 80);

    // Title containment without the artist stays under the bar.
    let hit = json!({
        "title": "Blinding Lights - Remix",
        "artist_names": "Some Cover Band",
        "primary_artist": { "name": "Some Cover Band" }
    });
    assert_eq!(score(&hit, "Blinding Lights", "The Weeknd"), 40);
    assert!(score(&hit, "Blinding Lights", "The Weeknd") < GOOD_MATCH);
}

#[test]
fn score_unrelated_song_is_zero() {
    let hit = json!({
        "title": "Levitating",
        "artist_names": "Dua Lipa",
        "primary_artist": { "name": "Dua Lipa" }
    });
    assert_eq!(score(&hit, "Blinding Lights", "The Weeknd"), 0);
}

#[test]
fn read_full_song_detail() {
    let song = json!({
        "title": "Blinding Lights",
        "url": "https://genius.com/The-weeknd-blinding-lights-lyrics",
        "release_date": "2019-11-29",
        "description": { "plain": "  “Blinding Lights” is a song...  " },
        "album": { "name": "After Hours" },
        "primary_artist": {
            "name": "The Weeknd",
            "image_url": "https://images.genius.com/weeknd.jpg"
        },
        "writer_artists": [{ "name": "Abel Tesfaye" }, { "name": "Max Martin" }],
        "producer_artists": [{ "name": "Max Martin" }, { "name": "Oscar Holter" }],
        "tags": [
            { "name": "Pop", "primary": true },
            { "name": "Canada", "primary": false },
            { "name": "R&B", "primary": true }
        ],
        "spotify_uuid": "0VjIjW4GlUZAMYd2vXMi3b",
        "apple_music_id": "1491439239",
        "media": [
            { "provider": "youtube", "url": "https://www.youtube.com/watch?v=4NRXx6U8ABQ" }
        ]
    });
    let parsed = read_song(&song);
    assert_eq!(parsed.title, "Blinding Lights");
    assert_eq!(parsed.artist, "The Weeknd");
    assert_eq!(
        parsed.about.as_deref(),
        Some("“Blinding Lights” is a song...")
    );
    assert_eq!(parsed.release_date.as_deref(), Some("2019-11-29"));
    assert_eq!(parsed.album.as_deref(), Some("After Hours"));
    assert_eq!(parsed.writers, ["Abel Tesfaye", "Max Martin"]);
    assert_eq!(parsed.producers, ["Max Martin", "Oscar Holter"]);
    // Only primary tags are genres; "Canada" is a place, not a genre.
    assert_eq!(parsed.genres, ["Pop", "R&B"]);
    assert_eq!(
        parsed.page_url,
        "https://genius.com/The-weeknd-blinding-lights-lyrics"
    );
    assert_eq!(
        parsed.artist_image_url.as_deref(),
        Some("https://images.genius.com/weeknd.jpg")
    );
    assert_eq!(parsed.spotify_id.as_deref(), Some("0VjIjW4GlUZAMYd2vXMi3b"));
    assert_eq!(parsed.apple_music_id.as_deref(), Some("1491439239"));
}

#[test]
fn read_question_mark_about_and_default_avatar_become_none() {
    let song = json!({
        "title": "Obscure Track",
        "url": "https://genius.com/Obscure-track-lyrics",
        "description": { "plain": "?" },
        "primary_artist": {
            "name": "Nobody",
            "image_url": "https://assets.genius.com/images/default_avatar.png"
        },
        "writer_artists": [],
        "producer_artists": [],
        "tags": [],
        "media": []
    });
    let parsed = read_song(&song);
    assert_eq!(parsed.about, None);
    assert_eq!(parsed.artist_image_url, None);
    assert_eq!(parsed.release_date, None);
    assert_eq!(parsed.album, None);
    assert_eq!(parsed.spotify_id, None);
    assert_eq!(parsed.apple_music_id, None);
    assert!(parsed.writers.is_empty());
    assert!(parsed.genres.is_empty());
}

#[test]
fn read_spotify_id_falls_back_to_media_url() {
    let song = json!({
        "title": "Track",
        "url": "https://genius.com/Track-lyrics",
        "primary_artist": { "name": "Artist" },
        "media": [
            { "provider": "youtube", "url": "https://www.youtube.com/watch?v=abc" },
            { "provider": "spotify", "url": "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC" }
        ]
    });
    let parsed = read_song(&song);
    assert_eq!(parsed.spotify_id.as_deref(), Some("4uLU6hMCjMI75M1A2tKUQC"));
}
