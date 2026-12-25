### Dependency updates and smaller Docker image

- Updated Spring Boot to `4.2.1`, Kotlin to `2.5.0`, JDA to `6.8.0`, and `spotify-web-api-java` to `11.0.0` (keeping `jdave` at `0.1.8` to avoid the `0.1.9` MLS voice encryption issue).
- Replaced deprecated `getSeveralTracks` calls in Spotify playlist fetching with direct track extraction from `playlist.items`, and registered Lavaplayer's remote audio sources directly without referencing the deprecated YouTube source class.
- Optimized the Docker image using a `jlink` custom Java 25 runtime on `gcr.io/distroless/cc-debian13:nonroot` and architecture-specific native binary pruning, cutting image size from 652 MB to 249 MB.
