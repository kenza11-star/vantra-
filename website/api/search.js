// Song search on YouTube Music (the same catalogue the Android app uses).
module.exports = async (req, res) => {
  const q = String(req.query.q || '').slice(0, 100).trim();
  if (!q) return res.status(400).json({ songs: [] });
  try {
    const r = await fetch('https://music.youtube.com/youtubei/v1/search?prettyPrint=false', {
      method: 'POST',
      headers: { 'content-type': 'application/json', origin: 'https://music.youtube.com' },
      body: JSON.stringify({
        context: { client: { clientName: 'WEB_REMIX', clientVersion: '1.20250101.01.00', hl: 'id', gl: 'ID' } },
        query: q,
        params: 'EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D',
      }),
    });
    if (!r.ok) throw new Error('upstream ' + r.status);
    const songs = [];
    (function walk(o) {
      if (!o || typeof o !== 'object') return;
      const it = o.musicResponsiveListItemRenderer;
      if (!it) return Object.values(o).forEach(walk);
      const id = it.playlistItemData && it.playlistItemData.videoId;
      const cols = (it.flexColumns || []).map(c => (c.musicResponsiveListItemFlexColumnRenderer.text.runs || []).map(x => x.text).join(''));
      const thumbs = it.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails;
      if (id && cols[0] && thumbs) songs.push({
        id, title: cols[0], artist: (cols[1] || '').split(' • ')[0],
        cover: thumbs[thumbs.length - 1].url.replace(/=w\d+-h\d+/, '=w400-h400'),
      });
    })(await r.json());
    res.setHeader('cache-control', 's-maxage=3600, stale-while-revalidate=86400');
    res.json({ songs });
  } catch (e) {
    res.status(502).json({ songs: [], error: String(e.message) });
  }
};
