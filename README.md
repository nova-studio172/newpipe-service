# newpipe-service

Minimal HTTP wrapper around [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)
for resolving YouTube audio stream URLs. Used as a fallback extractor for
[nova-studio172/openmusic-server](https://github.com/nova-studio172/openmusic-server).

`GET /streams/{videoId}` returns `{"audioStreams":[{"url":...,"format":...,"bitrate":...}]}`.

## Credits

- [TeamNewPipe/NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) — thank you, TeamNewPipe.
  This service is licensed under GPL-3.0, same as NewPipeExtractor.
