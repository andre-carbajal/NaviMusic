package net.andrecarbajal.naviMusic.audio.spotify;

import org.junit.jupiter.api.Test;
import se.michaelthelin.spotify.SpotifyApi;
import se.michaelthelin.spotify.model_objects.specification.ArtistSimplified;
import se.michaelthelin.spotify.model_objects.specification.Episode;
import se.michaelthelin.spotify.model_objects.specification.Paging;
import se.michaelthelin.spotify.model_objects.specification.Playlist;
import se.michaelthelin.spotify.model_objects.specification.PlaylistTrack;
import se.michaelthelin.spotify.model_objects.specification.Track;
import se.michaelthelin.spotify.requests.data.playlists.GetPlaylistRequest;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class SpotifyFetchTest {

    @Test
    @SuppressWarnings("unchecked")
    void fetchPlaylistExtractsTracksDirectlyWithoutGetSeveralTracks() {
        var tokenProvider = mock(SpotifyTokenProvider.class);
        var spotifyApi = mock(SpotifyApi.class);
        var requestBuilder = mock(GetPlaylistRequest.Builder.class);
        var request = mock(GetPlaylistRequest.class);
        var playlist = mock(Playlist.class);
        var paging = (Paging<PlaylistTrack>) mock(Paging.class);

        var artist = new ArtistSimplified.Builder().setName("Artist Name").build();
        var track = new Track.Builder()
                .setName("Track Title")
                .setArtists(artist)
                .build();
        var trackItem = mock(PlaylistTrack.class);
        when(trackItem.getItem()).thenReturn(track);

        var episodeItem = mock(PlaylistTrack.class);
        when(episodeItem.getItem()).thenReturn(mock(Episode.class));

        var emptyItem = mock(PlaylistTrack.class);
        when(emptyItem.getItem()).thenReturn(null);

        when(paging.getItems()).thenReturn(new PlaylistTrack[] {trackItem, episodeItem, emptyItem});
        when(playlist.getName()).thenReturn("My Playlist");
        when(playlist.getItems()).thenReturn(paging);

        when(tokenProvider.getSpotifyApi()).thenReturn(spotifyApi);
        when(spotifyApi.getPlaylist("pl123")).thenReturn(requestBuilder);
        when(requestBuilder.build()).thenReturn(request);
        when(request.executeAsync()).thenReturn(CompletableFuture.completedFuture(playlist));

        var fetcher = new SpotifyFetch(tokenProvider);
        var result = fetcher.fetchPlaylist("pl123");

        assertThat(result).isNotNull();
        assertThat(result.getTitle()).isEqualTo("My Playlist");
        assertThat(result.getSongs())
                .containsExactly(new SpotifySong("Track Title", new ArtistSimplified[] {artist}));

        verify(spotifyApi).getPlaylist("pl123");
        verifyNoMoreInteractions(spotifyApi);
    }
}
