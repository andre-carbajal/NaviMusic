package net.andrecarbajal.naviMusic.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackEndReason;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackInfo;
import kotlin.Unit;
import net.dv8tion.jda.api.entities.Guild;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TrackSchedulerTest {
    private TrackScheduler scheduler;

    @AfterEach
    void shutdownScheduler() {
        if (scheduler != null) scheduler.shutdown();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void loadFailureAdvancesExactlyOneTrackRegardlessOfRepeat(boolean repeat) {
        var fixture = fixture(repeat);

        scheduler.onTrackEnd(fixture.player, fixture.ended, AudioTrackEndReason.LOAD_FAILED);

        verify(fixture.player, times(1)).startTrack(fixture.next, false);
        assertThat(scheduler.getQueue()).containsExactly(fixture.remaining);
    }

    @Test
    void finishedTrackRepeatsItsCloneWhenRepeatIsEnabled() {
        var fixture = fixture(true);

        scheduler.onTrackEnd(fixture.player, fixture.ended, AudioTrackEndReason.FINISHED);

        verify(fixture.player).startTrack(fixture.cloneTrack, false);
        verify(fixture.player, never()).startTrack(fixture.next, false);
        assertThat(scheduler.getQueue()).containsExactly(fixture.next, fixture.remaining);
    }

    @Test
    void finishedTrackAdvancesWhenRepeatIsDisabled() {
        var fixture = fixture(false);

        scheduler.onTrackEnd(fixture.player, fixture.ended, AudioTrackEndReason.FINISHED);

        verify(fixture.player).startTrack(fixture.next, false);
        assertThat(scheduler.getQueue()).containsExactly(fixture.remaining);
    }

    @Test
    void exceptionCallbackDoesNotAdvanceQueue() {
        var fixture = fixture(true);

        scheduler.onTrackException(
                fixture.player,
                fixture.ended,
                new FriendlyException("Expected test failure", FriendlyException.Severity.COMMON, null));

        verify(fixture.player, never()).startTrack(any(), anyBoolean());
        assertThat(scheduler.getQueue()).containsExactly(fixture.next, fixture.remaining);
    }

    @ParameterizedTest
    @EnumSource(
            value = AudioTrackEndReason.class,
            names = {"STOPPED", "REPLACED", "CLEANUP"})
    void nonContinuingReasonsDoNotAdvanceQueue(AudioTrackEndReason reason) {
        var fixture = fixture(true);

        scheduler.onTrackEnd(fixture.player, fixture.ended, reason);

        verify(fixture.player, never()).startTrack(any(), anyBoolean());
        assertThat(scheduler.getQueue()).containsExactly(fixture.next, fixture.remaining);
    }

    private Fixture fixture(boolean repeat) {
        var player = mock(AudioPlayer.class);
        var ended = track("ended");
        var clone = track("clone");
        var next = track("next");
        var remaining = track("remaining");
        when(ended.makeClone()).thenReturn(clone);
        when(player.getPlayingTrack()).thenReturn(ended);
        scheduler = new TrackScheduler(
                player,
                mock(Guild.class),
                action -> {
                    action.invoke();
                    return Unit.INSTANCE;
                },
                () -> Unit.INSTANCE);
        scheduler.setRepeating(repeat);
        scheduler.getQueue().add(next);
        scheduler.getQueue().add(remaining);
        return new Fixture(player, ended, clone, next, remaining);
    }

    private AudioTrack track(String id) {
        var track = mock(AudioTrack.class);
        when(track.getInfo()).thenReturn(new AudioTrackInfo(id, "test", 1000, id, false, "https://example.com/" + id));
        return track;
    }

    private record Fixture(
            AudioPlayer player, AudioTrack ended, AudioTrack cloneTrack, AudioTrack next, AudioTrack remaining) {}
}
