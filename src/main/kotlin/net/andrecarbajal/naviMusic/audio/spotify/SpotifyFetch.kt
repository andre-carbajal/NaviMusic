package net.andrecarbajal.naviMusic.audio.spotify

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import se.michaelthelin.spotify.model_objects.specification.Track

@Component
class SpotifyFetch(private val tokenProvider: SpotifyTokenProvider) {

    private val log = LoggerFactory.getLogger(SpotifyFetch::class.java)

    fun isConfigured(): Boolean = tokenProvider.isConfigured()

    fun fetchSong(id: String): SpotifySong? {
        return try {
            val spotify = tokenProvider.getSpotifyApi()
            val trackFuture = spotify.getTrack(id).build().executeAsync()
            val track = trackFuture.join()
            SpotifySong(track.name, track.artists)
        } catch (e: Exception) {
            log.error("Error when fetching spotify song `{}`: {}", id, e.message)
            null
        }
    }

    fun fetchPlaylist(id: String): SpotifyPlaylist? {
        return try {
            val spotify = tokenProvider.getSpotifyApi()
            val playlist = spotify.getPlaylist(id).build().executeAsync().join()

            val songs = playlist.items?.items.orEmpty()
                .mapNotNull { it.item as? Track }
                .map { SpotifySong(it.name, it.artists) }

            SpotifyPlaylist(playlist.name, songs.toTypedArray())
        } catch (e: Exception) {
            log.error("Error when fetching spotify playlist `{}`: {}", id, e.message)
            null
        }
    }

    fun fetchAlbum(id: String): SpotifyPlaylist? {
        return try {
            val spotify = tokenProvider.getSpotifyApi()
            val albumFuture = spotify.getAlbum(id).build().executeAsync()
            val album = albumFuture.get()

            val songs = album.tracks.items.map { SpotifySong(it.name, it.artists) }
            SpotifyPlaylist(album.name, songs.toTypedArray())
        } catch (e: Exception) {
            log.error("Error when fetching spotify album `{}`: {}", id, e.message)
            null
        }
    }
}
