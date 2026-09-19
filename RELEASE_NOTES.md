### Reliable YouTube playback

- Added optional remote `yt-cipher` configuration through `YOUTUBE_CIPHER_URL` and
  `YOUTUBE_CIPHER_PASSWORD`, allowing current YouTube player signatures to be resolved
  without exposing signed stream URLs to a public service.
- Applied the upstream PlayStation 4 User-Agent workaround for YouTube's TV client.
- Fixed failed tracks being treated as normal continuations: `LOAD_FAILED` now advances
  exactly once, repeat mode only repeats successfully finished tracks, and playback
  exceptions are logged without advancing the queue a second time.