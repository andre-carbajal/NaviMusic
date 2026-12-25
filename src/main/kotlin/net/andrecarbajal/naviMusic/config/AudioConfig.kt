package net.andrecarbajal.naviMusic.config

import com.sedmelluq.discord.lavaplayer.container.MediaContainerRegistry
import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager
import com.sedmelluq.discord.lavaplayer.player.DefaultAudioPlayerManager
import com.sedmelluq.discord.lavaplayer.source.bandcamp.BandcampAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.beam.BeamAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.getyarn.GetyarnAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.http.HttpAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.nico.NicoAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.soundcloud.SoundCloudAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.twitch.TwitchStreamAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.vimeo.VimeoAudioSourceManager
import com.sedmelluq.discord.lavaplayer.source.yamusic.YandexMusicAudioSourceManager
import dev.lavalink.youtube.YoutubeAudioSourceManager
import dev.lavalink.youtube.YoutubeSourceOptions
import dev.lavalink.youtube.clients.*
import dev.lavalink.youtube.clients.skeleton.Client
import net.andrecarbajal.naviMusic.audio.MusicService
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent
import net.dv8tion.jda.api.hooks.ListenerAdapter
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.net.URI

internal fun youtubeSourceOptions(cipherUrl: String, cipherPassword: String): YoutubeSourceOptions {
    val options = YoutubeSourceOptions().setAllowSearch(true)
    if (cipherUrl.isBlank()) return options
    val uri = runCatching { URI(cipherUrl) }.getOrNull()
    require(
        uri != null && uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank() &&
                uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
                (uri.port == -1 || uri.port in 1..65535)
    ) {
        "YOUTUBE_CIPHER_URL must be an HTTP(S) URL without credentials, query or fragment"
    }
    require(cipherPassword.isNotBlank() && '\r' !in cipherPassword && '\n' !in cipherPassword) {
        "YOUTUBE_CIPHER_PASSWORD must be nonblank and contain no line breaks when cipher is enabled"
    }
    return options.setRemoteCipher(cipherUrl.trimEnd('/'), cipherPassword, "NaviMusic")
}

@Configuration
class AudioConfig(private val musicService: MusicService) : ListenerAdapter() {

    private val log = LoggerFactory.getLogger(AudioConfig::class.java)

    @Value($$"${app.youtube.potoken}")
    private lateinit var poToken: String

    @Value($$"${app.youtube.visitor}")
    private lateinit var visitorData: String

    @Value($$"${app.youtube.oauth2}")
    private lateinit var oAuthToken: String

    @Value($$"${app.youtube.cipher.url}")
    private lateinit var cipherUrl: String

    @Value($$"${app.youtube.cipher.password}")
    private lateinit var cipherPassword: String

    @Bean
    fun setupAudioSources(): AudioPlayerManager {
        val options = youtubeSourceOptions(cipherUrl, cipherPassword)
        val playerManager = DefaultAudioPlayerManager()

        if (poToken.isNotBlank() && poToken != "null") {
            Web.setPoTokenAndVisitorData(poToken, visitorData)
        }

        val useOauth = oAuthToken.isNotBlank() && oAuthToken != "null" && oAuthToken != "default"

        if (!useOauth) {
            log.error("YouTube OAuth token is missing! YouTube OAuth is mandatory.")
            throw RuntimeException("YouTube OAuth token is mandatory. Please provide a valid 'app.youtube.oauth2' in application.properties or as an environment variable.")
        }

        // TV compatibility: upstream fix b33460b; remove when the dependency includes it.
        Tv.BASE_CONFIG.withUserAgent(
            "Mozilla/5.0 (PlayStation; PlayStation 4/12.00) " +
                    "AppleWebKit/605.1.15 (KHTML, like Gecko) " +
                    "Version/16.0 Safari/605.1.15"
        )

        val clients = arrayOf<Client>(
            Tv(),
            AndroidVrWithThumbnail(),
            AndroidMusicWithThumbnail(),
            TvHtml5SimplyWithThumbnail(),
            IosWithThumbnail(),
            WebWithThumbnail()
        )

        val youtube = YoutubeAudioSourceManager(options, *clients)
        log.info("YouTube remote cipher {}", if (cipherUrl.isBlank()) "disabled" else "enabled")
        youtube.useOauth2(oAuthToken, true)
        log.info("YouTube OAuth enabled with {} clients (Priority: TV)", clients.size)

        playerManager.registerSourceManager(youtube)

        listOf(
            YandexMusicAudioSourceManager(true),
            SoundCloudAudioSourceManager.createDefault(),
            BandcampAudioSourceManager(),
            VimeoAudioSourceManager(),
            TwitchStreamAudioSourceManager(),
            BeamAudioSourceManager(),
            GetyarnAudioSourceManager(),
            NicoAudioSourceManager(),
            HttpAudioSourceManager(MediaContainerRegistry.DEFAULT_REGISTRY)
        ).forEach(playerManager::registerSourceManager)

        return playerManager
    }

    override fun onGuildVoiceUpdate(e: GuildVoiceUpdateEvent) {
        val selfMember = e.guild.selfMember
        val voiceState = selfMember.voiceState ?: return
        val connectedChannel = voiceState.channel ?: return

        if (connectedChannel.members.size == 1) {
            log.info("Bot is alone. Disconnecting and clearing queue.")
            musicService.clear(e.guild)
            e.guild.audioManager.closeAudioConnection()
            musicService.releaseGuild(e.guild)
        }
    }
}
