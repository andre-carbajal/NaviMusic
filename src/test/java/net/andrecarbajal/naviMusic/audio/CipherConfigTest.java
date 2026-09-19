package net.andrecarbajal.naviMusic.audio;

import net.andrecarbajal.naviMusic.config.AudioConfigKt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CipherConfigTest {
    @Test
    void keepsRemoteCipherDisabledWithoutUrl() {
        var options = AudioConfigKt.youtubeSourceOptions("", "");

        assertThat(options.isAllowSearch()).isTrue();
        assertThat(options.getRemoteCipherUrl()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://127.0.0.1:8001", "http://yt-cipher:8001", "https://cipher.example/"})
    void configuresValidRemoteCipher(String url) {
        var options = AudioConfigKt.youtubeSourceOptions(url, "test-password");

        assertThat(options.getRemoteCipherUrl()).isEqualTo(url.replaceAll("/++$", ""));
        assertThat(options.getRemoteCipherPassword()).isEqualTo("test-password");
        assertThat(options.getRemoteCipherUserAgent()).isEqualTo("NaviMusic");
        assertThat(options.isAllowSearch()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "ftp://host", "http:///path", "http://host:99999", "http://host:0",
                "http://user:secret@host", "https://host?token=secret", "https://host#secret", "not a URL"
            })
    void rejectsInvalidUrlWithoutLeakingIt(String url) {
        assertThatThrownBy(() -> AudioConfigKt.youtubeSourceOptions(url, "test-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("YOUTUBE_CIPHER_URL must be an HTTP(S) URL without credentials, query or fragment");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "secret\r\nheader"})
    void rejectsInvalidPasswordWithoutLeakingIt(String password) {
        assertThatThrownBy(() -> AudioConfigKt.youtubeSourceOptions("http://localhost:8001", password))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(
                        "YOUTUBE_CIPHER_PASSWORD must be nonblank and contain no line breaks when cipher is enabled");
    }
}
