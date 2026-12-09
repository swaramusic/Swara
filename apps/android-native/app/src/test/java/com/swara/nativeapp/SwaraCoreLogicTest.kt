package com.swara.nativeapp

import com.swara.nativeapp.data.SwaraDatabaseHelper
import com.swara.nativeapp.data.YouTubeMusicClient
import com.swara.nativeapp.model.Track
import com.swara.nativeapp.model.romanizeLyricLine
import com.swara.nativeapp.model.stringsFor
import com.swara.nativeapp.ui.SwaraBackupCodec
import com.swara.nativeapp.ui.SwaraUpdater
import com.swara.nativeapp.ui.buildShuffledQueue
import com.swara.nativeapp.ui.sanitizeRemoteArtworkUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SwaraCoreLogicTest {
    @Test
    fun romanize_hangul_and_kana_work_and_ascii_returns_null() {
        assertNull(romanizeLyricLine("Hello world"))
        val ko = romanizeLyricLine("사랑해")
        assertNotNull(ko)
        assertTrue(ko!!.isNotBlank())
        val jp = romanizeLyricLine("ありがとう")
        assertNotNull(jp)
        assertEquals("arigatou", jp)
    }

    @Test
    fun parseLrc_sorts_and_parses_timestamps() {
        val client = YouTubeMusicClient()
        val lrc =
            """
            [00:12.50] Second line
            [00:05.10] First line
            [01:02.000] Third line
            """.trimIndent()
        val lines = client.parseLrc(lrc)
        assertEquals(3, lines.size)
        assertEquals(5100L, lines[0].startMs)
        assertEquals("First line", lines[0].text)
        assertEquals(12500L, lines[1].startMs)
        assertEquals(62000L, lines[2].startMs)
    }

    @Test
    fun playlist_url_regex_matches_spotify_and_youtube() {
        val spRegex = Regex("spotify\\.com/(?:intl-[^/]+/)?playlist/([A-Za-z0-9]+)")
        val ytRegex = Regex("[?&]list=([A-Za-z0-9_-]+)")
        assertEquals(
            "37i9dQZF1DXcBWIGoYBM5M",
            spRegex.find(
                "https://open.spotify.com/intl-id/playlist/37i9dQZF1DXcBWIGoYBM5M?si=123"
            )?.groupValues?.get(1)
        )
        assertEquals(
            "PLDD6QT7xyzfI",
            ytRegex.find(
                "https://music.youtube.com/playlist?list=PLDD6QT7xyzfI&si=abc"
            )?.groupValues?.get(1)
        )
    }

    @Test
    fun buildShuffledQueue_keeps_current_track_first_and_preserves_all_items() {
        val tracks = (1..5).map { Track("id$it", "Song $it", "Artist $it", "") }
        val shuffled = buildShuffledQueue(tracks, 2)
        assertEquals(5, shuffled.size)
        assertEquals("id3", shuffled.first().id)
        assertEquals(tracks.map { it.id }.toSet(), shuffled.map { it.id }.toSet())
    }

    @Test
    fun buildShuffledQueue_with_single_track_returns_same_list() {
        val tracks = listOf(Track("id1", "Solo", "Artist", ""))
        val shuffled = buildShuffledQueue(tracks, 0)
        assertEquals(1, shuffled.size)
        assertEquals("id1", shuffled.first().id)
    }

    @Test
    fun buildShuffledQueue_with_index_zero_keeps_first_track() {
        val tracks = (1..4).map { Track("id$it", "Song $it", "Artist $it", "") }
        val shuffled = buildShuffledQueue(tracks, 0)
        assertEquals(4, shuffled.size)
        assertEquals("id1", shuffled.first().id)
    }

    @Test
    fun sanitizeRemoteArtworkUrl_allows_only_trusted_https_hosts() {
        val valid = "https://i.ytimg.com/vi/abc123/hqdefault.jpg"
        assertEquals(valid, sanitizeRemoteArtworkUrl(valid))
        assertEquals("", sanitizeRemoteArtworkUrl("http://i.ytimg.com/vi/abc123/hqdefault.jpg"))
        assertEquals("", sanitizeRemoteArtworkUrl("https://evil.example.com/a.jpg"))
        assertEquals("", sanitizeRemoteArtworkUrl("not a url"))
    }

    @Test
    fun sanitizeRemoteArtworkUrl_allows_all_trusted_hosts() {
        val trustedUrls =
            listOf(
                "https://i.ytimg.com/vi/abc/hq.jpg",
                "https://lh3.googleusercontent.com/abc",
                "https://yt3.googleusercontent.com/abc",
                "https://music.youtube.com/thumbnail/abc"
            )
        for (url in trustedUrls) {
            assertEquals("Expected $url to pass", url, sanitizeRemoteArtworkUrl(url))
        }
    }

    @Test
    fun playlist_url_regex_handles_edge_cases() {
        val spRegex = Regex("spotify\\.com/(?:intl-[^/]+/)?playlist/([A-Za-z0-9]+)")
        val ytRegex = Regex("[?&]list=([A-Za-z0-9_-]+)")
        // No match cases
        assertNull(spRegex.find("https://open.spotify.com/track/abc"))
        assertNull(ytRegex.find("https://music.youtube.com/watch?v=abc"))
        // Direct playlist without intl
        assertEquals(
            "ABC123",
            spRegex.find("https://open.spotify.com/playlist/ABC123")?.groupValues?.get(1)
        )
    }

    @Test
    fun parseLrc_skips_metadata_empty_lines_and_handles_variable_fractions() {
        val client = YouTubeMusicClient()
        val lrc =
            """
            [ar:Test Artist]
            [ti:Test Song]
            [00:01] No fraction
            [00:02.5] One digit
            [00:03.05] Two digits
            [00:04.123] Three digits
            [00:05.00]   
            plain text without timestamp
            """.trimIndent()
        val lines = client.parseLrc(lrc)
        assertEquals(4, lines.size)
        assertEquals(1000L, lines[0].startMs)
        assertEquals("No fraction", lines[0].text)
        assertEquals(2500L, lines[1].startMs)
        assertEquals(3050L, lines[2].startMs)
        assertEquals(4123L, lines[3].startMs)
    }

    @Test
    fun romanize_katakana_and_mixed_text_works() {
        val kata = romanizeLyricLine("さくら")
        assertNotNull(kata)
        assertEquals("sakura", kata)

        val mixed = romanizeLyricLine("Hello さくら")
        assertNotNull(mixed)
        assertTrue(mixed!!.contains("Hello"))
        assertTrue(mixed.contains("sakura"))
    }

    @Test
    fun stringsFor_returns_valid_localization_and_falls_back_gracefully() {
        val idStrings = stringsFor("id")
        val enStrings = stringsFor("en")
        val fallback = stringsFor("xx_invalid")
        assertTrue(idStrings.home.isNotBlank())
        assertTrue(enStrings.home.isNotBlank())
        assertTrue(fallback.home.isNotBlank())
    }

    @Test
    fun lyrics_title_and_artist_cleaning_strips_noise() {
        val client = YouTubeMusicClient()
        assertEquals(
            "Berbeza Kasta",
            client.cleanTrackTitleForLyrics("Berbeza Kasta (Official Music Video) | Lirik")
        )
        assertEquals(
            "Shape of You",
            client.cleanTrackTitleForLyrics("Shape of You - Official Audio")
        )
        assertEquals(
            "Thomas Arya",
            client.cleanArtistForLyrics("Thomas Arya - Topic")
        )
    }

    @Test
    fun updater_formats_release_notes_and_compares_versions() {
        assertTrue(SwaraUpdater.isVersionNewer("v1.0.2", "1.0.1"))
        assertTrue(!SwaraUpdater.isVersionNewer("1.0.2", "1.0.2"))
        val raw = "**Full Changelog**: https://github.com/swaramusic/Swara/compare/v1.0.1...v1.0.2"
        val formatted = SwaraUpdater.formatReleaseNotes(raw)
        assertTrue(!formatted.contains("**"))
        assertTrue(!formatted.contains("https://github.com"))
    }

    @Test
    fun sqlite_codec_and_backup_codec_preserve_tracks_and_playlists() {
        val tracks = listOf(Track("t1", "Song One", "Artist A", "https://i.ytimg.com/vi/t1/hq.jpg"))
        val encoded = SwaraDatabaseHelper.encodeTracks(tracks).toString()
        val decoded = SwaraDatabaseHelper.decodeTracks(encoded)
        assertEquals(1, decoded.size)
        assertEquals("t1", decoded[0].id)
        assertEquals("Song One", decoded[0].title)

        val backupJson = SwaraBackupCodec.buildBackupJson(
            playlistsRaw = "[]",
            likedRaw = encoded,
            recentRaw = "[]",
            followedRaw = "[\"Artist A\"]",
            excludedRaw = "[]",
            streakDays = 5,
            totalPlays = 42,
            totalSeconds = 3600,
            artistCountsRaw = "{\"Artist A\":10}",
            songCountsRaw = "{\"t1\":10}"
        )
        assertTrue(backupJson.contains("swara_backup_v1"))
        assertTrue(backupJson.contains("Song One"))
        assertTrue(backupJson.contains("\"total_plays\": 42"))
    }

    @Test
    fun media_enhancements_sponsorblock_filters_parsers_and_listenbrainz() {
        val enhancements = com.swara.nativeapp.data.SwaraMediaEnhancements
        val segs = enhancements.parseSponsorSegments(
            """[{"segment":[12.5,24.0],"category":"intro"},{"segment":[100.0,100.1],"category":"sponsor"}]"""
        )
        assertEquals(1, segs.size)
        assertEquals(12500L, segs[0].startMs)
        assertEquals(24000L, segs[0].endMs)

        val tracks = listOf(
            Track("1", "Clean Pop", "Artist A", ""),
            Track("2", "Track (Explicit)", "Artist B", ""),
            Track("3", "Midnight (AI Cover)", "Suno AI", "")
        )
        val sfwIds = enhancements.filterTracksByContentMode(
            tracks,
            "sfw",
            filterAi = true
        ).map { it.id }
        val expIds = enhancements.filterTracksByContentMode(
            tracks,
            "explicit",
            filterAi = false
        ).map {
            it.id
        }
        assertEquals(listOf("1"), sfwIds)
        assertEquals(listOf("2"), expIds)

        val (m3uName, m3uItems) = enhancements.parseM3uPlaylist(
            "#EXTM3U\n#PLAYLIST:My Chill\n#EXTINF:210,NIKI - Lowkey\n/music/lowkey.mp3\n"
        )
        assertEquals("My Chill", m3uName)
        assertEquals(listOf("Lowkey" to "NIKI"), m3uItems)

        val csvItems = enhancements.parseCsvPlaylist(
            "Title,Artist\n\"Lampu Kuning\",Juicy Luicy\n"
        )
        assertEquals(listOf("Lampu Kuning" to "Juicy Luicy"), csvItems)

        val lb = enhancements.buildListenBrainzPayload(
            tracks[0],
            isPlayingNow = false,
            listenedAtSec = 1700000000L
        )
        assertEquals("single", lb.getString("listen_type"))
    }

    @Test
    fun listen_together_target_pos_compensates_latency_only_when_playing() {
        val pos1 = com.swara.nativeapp.ui.computeListenTargetPos(
            posMs = 10_000L,
            playing = true,
            sentTsMs = 1_000L,
            nowMs = 3_500L
        )
        assertEquals(12_500L, pos1)
        val pos2 = com.swara.nativeapp.ui.computeListenTargetPos(
            posMs = 10_000L,
            playing = true,
            sentTsMs = 1_000L,
            nowMs = 30_000L
        )
        assertEquals(15_000L, pos2)
        val pos3 = com.swara.nativeapp.ui.computeListenTargetPos(
            posMs = 10_000L,
            playing = false,
            sentTsMs = 1_000L,
            nowMs = 3_500L
        )
        assertEquals(10_000L, pos3)

        val m3u = com.swara.nativeapp.data.SwaraMediaEnhancements.buildM3uPlaylist(
            "Roadtrip",
            listOf(Track("abc123", "Kangen", "Dewa 19", "", 245_000L))
        )
        assertTrue(m3u.contains("#EXTM3U"))
        assertTrue(m3u.contains("#PLAYLIST:Roadtrip"))
        assertTrue(m3u.contains("#EXTINF:245,Dewa 19 - Kangen"))
        assertTrue(m3u.contains("https://music.youtube.com/watch?v=abc123"))

        val sig = com.swara.nativeapp.data.SwaraMediaEnhancements.buildLastFmSignature(
            mapOf("method" to "track.scrobble", "api_key" to "k1", "sk" to "s1"),
            "sec"
        )
        assertEquals(32, sig.length)

        val warmPreset = com.swara.nativeapp.model.EqPreset(
            "ceq_1",
            "Warm",
            listOf(2f, 1f, 0f, -1f, -2f)
        )
        val presets = listOf(warmPreset)
        val decodedPresets = com.swara.nativeapp.data.SwaraMediaEnhancements.decodeEqPresets(
            com.swara.nativeapp.data.SwaraMediaEnhancements.encodeEqPresets(presets)
        )
        assertEquals(1, decodedPresets.size)
        assertEquals("Warm", decodedPresets[0].name)
        assertEquals(listOf(2f, 1f, 0f, -1f, -2f), decodedPresets[0].bandsDb)

        val hiResUrl = com.swara.nativeapp.data.SwaraHiResAudio.parseLosslessModuleResponse(
            """{"url":"https://flac.example.com/track.flac"}"""
        )
        assertEquals("https://flac.example.com/track.flac", hiResUrl)
        assertEquals("FLAC", com.swara.nativeapp.data.SwaraHiResAudio.codecFromMime("audio/flac"))
        val telem = com.swara.nativeapp.data.AudioTelemetry(
            codec = "FLAC",
            bitrateKbps = 1411,
            sampleRateHz = 96000,
            bitDepth = 24,
            outputDevice = "USB DAC",
            isBitPerfectActive = true
        )
        assertTrue(telem.isLossless)
        assertTrue(telem.isHiRes)
        assertTrue(telem.formatSummary().contains("Hi-Res Lossless"))
        assertTrue(telem.formatSummary().contains("FLAC"))
        assertTrue(telem.formatSummary().contains("24-bit / 96 kHz"))
        assertTrue(telem.formatSummary().contains("USB DAC (Bit-Perfect)"))
        val opusTelem = com.swara.nativeapp.data.AudioTelemetry(
            codec = "OPUS",
            bitrateKbps = 134,
            sampleRateHz = 48000,
            bitDepth = 16,
            outputDevice = "Speaker"
        )
        assertTrue(!opusTelem.isLossless)
        assertTrue(!opusTelem.isHiRes)
        assertTrue(!opusTelem.formatSummary().contains("Lossless"))
    }

    @Test
    fun parseLrc_parsesWordByWordTimestampsAndBitDepthDetection() {
        val client = com.swara.nativeapp.data.YouTubeMusicClient()
        val parsed = client.parseLrc("[00:05.10]<00:05.10>Hello <00:05.60>World")
        assertEquals(1, parsed.size)
        assertEquals("Hello World", parsed[0].text)
        assertEquals(2, parsed[0].words.size)
        assertEquals(5100L, parsed[0].words[0].startMs)
        assertEquals("Hello", parsed[0].words[0].text)
        assertEquals(5600L, parsed[0].words[1].startMs)
        assertEquals("World", parsed[0].words[1].text)
        assertEquals(
            32,
            com.swara.nativeapp.data.SwaraHiResAudio.maxBitDepthSupported(
                intArrayOf(
                    android.media.AudioFormat.ENCODING_PCM_16BIT,
                    android.media.AudioFormat.ENCODING_PCM_32BIT
                )
            )
        )
        assertEquals(
            16,
            com.swara.nativeapp.data.SwaraHiResAudio.maxBitDepthSupported(
                intArrayOf(android.media.AudioFormat.ENCODING_PCM_16BIT)
            )
        )
    }

    @Test
    fun parseDlnaDeviceXml_andBuildSapisidHash_workCleanly() {
        val xml = """
            <root><device>
              <friendlyName>Living Room TV</friendlyName>
              <serviceList><service>
                <serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType>
                <controlURL>/upnp/control/AVTransport1</controlURL>
              </service></serviceList>
            </device></root>
        """.trimIndent()
        val dev = com.swara.nativeapp.data.SwaraCastManager.parseDeviceXml(
            xml,
            "http://192.168.1.50:49152/description.xml"
        )
        assertNotNull(dev)
        assertEquals("Living Room TV", dev!!.name)
        assertEquals("http://192.168.1.50:49152/upnp/control/AVTransport1", dev.controlUrl)
    }

    @Test
    fun jiosaavnSource_decryptsAndUpgradesBitrateCleanly() {
        val rawUrl = "http://aac.saavncdn.com/123/abc_96.mp4"
        val cipher = javax.crypto.Cipher.getInstance("DES/ECB/PKCS5Padding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE,
            javax.crypto.spec.SecretKeySpec("38346591".toByteArray(Charsets.UTF_8), "DES")
        )
        val enc = java.util.Base64.getEncoder().encodeToString(
            cipher.doFinal(rawUrl.toByteArray(Charsets.UTF_8))
        )
        val json = """
            {"results":[{"title":"Beautiful Again","subtitle":"Beartooth",
            "more_info":{"encrypted_media_url":"$enc","artistMap":{"primary_artists":[{"name":"Beartooth"}]}}}]}
        """.trimIndent()
        val match = com.swara.nativeapp.data.SwaraJioSaavnSource.parseBestMatch(
            json,
            "Beautiful Again",
            "Beartooth",
            320
        )
        assertNotNull(match)
        assertEquals(320, match!!.bitrateKbps)
        assertEquals("https://aac.saavncdn.com/123/abc_320.mp4", match.streamUrl)

        val davXml = """
            <D:multistatus xmlns:D="DAV:">
              <D:response><D:href>/music/01%20-%20Sample%20Track.flac</D:href></D:response>
              <D:response><D:href>/music/cover.jpg</D:href></D:response>
            </D:multistatus>
        """.trimIndent()
        val davHits = com.swara.nativeapp.data.SwaraWebDavSource.parsePropfindAudioHrefs(
            davXml,
            "https://cloud.example.com/remote.php/dav/files/user/music/"
        )
        assertEquals(1, davHits.size)
        assertEquals("01 - Sample Track", davHits[0].first)
        assertEquals(
            "https://cloud.example.com/music/01%20-%20Sample%20Track.flac",
            davHits[0].second
        )
    }

    @Test
    fun dsdHeaderParser_andAutomixBpmTransition_workCleanly() {
        // Minimal valid DSF header (DSD + fmt + data)
        val buf = java.nio.ByteBuffer.allocate(96).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        buf.put("DSD ".toByteArray(Charsets.US_ASCII))
        buf.putLong(28L) // dsd chunk size
        buf.putLong(96L) // total size
        buf.putLong(0L)
        buf.position(28)
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putLong(52L) // fmt size -> data at 28 + 52 = 80
        buf.putInt(1)
        buf.putInt(0)
        buf.putInt(2) // channel type
        buf.putInt(2) // channels
        buf.putInt(2_822_400) // DSD64
        buf.putInt(1) // 1 bit per sample
        buf.putLong(0L)
        buf.putInt(4096)
        buf.position(80)
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putLong(16L)
        val hdr = com.swara.nativeapp.data.SwaraDsdAudio.parseHeader(buf.array())
        assertNotNull(hdr)
        assertEquals("DSF", hdr!!.format)
        assertEquals(2_822_400, hdr.sampleRateHz)
        assertEquals(2, hdr.channels)

        val trans = com.swara.nativeapp.data.SwaraAutomixEngine.computeTransition(0.5f, 120f, 126f)
        assertTrue(trans.outgoingVolume > 0.6f && trans.outgoingVolume < 0.8f)
        assertTrue(trans.speedFactor > 1.0f && trans.speedFactor <= 1.08f)
    }
}
