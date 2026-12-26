package com.cod3uchiha.aux

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.PlayableStream
import com.metrolist.innertubex.extraction.YouTubeStreams
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.searchPage
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutionException

@UnstableApi
class MainActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var httpClient: HttpClient
    private lateinit var innerTube: InnerTube
    private lateinit var streams: YouTubeStreams
    private lateinit var list: ListView
    private lateinit var status: TextView
    private lateinit var search: EditText
    private lateinit var controllerFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>
    private var controller: MediaController? = null
    private val songs = mutableListOf<SongItem>()

    private val black = Color.BLACK
    private val gold = Color.rgb(214, 179, 106)
    private val muted = Color.rgb(145, 145, 145)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = black
        window.navigationBarColor = black
        window.decorView.systemUiVisibility = 0

        httpClient = HttpClient(OkHttp)
        innerTube = InnerTube(httpClient)
        streams = YouTubeStreams(innerTube)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(12))
            setBackgroundColor(black)
        }
        val brand = TextView(this).apply {
            text = "AUX"
            textSize = 27f
            letterSpacing = .22f
            setTextColor(gold)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        root.addView(brand)

        status = TextView(this).apply {
            text = "YOUTUBE MUSIC"
            textSize = 10f
            letterSpacing = .14f
            setTextColor(muted)
            setPadding(0, dp(3), 0, dp(20))
        }
        root.addView(status)

        search = EditText(this).apply {
            hint = "Search songs and artists"
            setHintTextColor(Color.DKGRAY)
            setTextColor(Color.WHITE)
            textSize = 15f
            singleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(14), 0, dp(14), 0)
            background = rounded(Color.rgb(20, 20, 20), dp(12))
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_SEARCH) {
                    searchSongs(text.toString())
                    true
                } else false
            }
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(52)))

        val searchButton = Button(this).apply {
            text = "SEARCH"
            setTextColor(gold)
            setBackgroundColor(black)
            setOnClickListener { searchSongs(search.text.toString()) }
        }
        root.addView(searchButton, LinearLayout.LayoutParams(-1, dp(48)))

        list = ListView(this).apply {
            divider = android.graphics.drawable.ColorDrawable(Color.rgb(34, 34, 34))
            dividerHeight = dp(1)
            setBackgroundColor(black)
            setOnItemClickListener { _, _, position, _ ->
                songs.getOrNull(position)?.let(::playSong)
            }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))

        val now = TextView(this).apply {
            text = "NOTHING PLAYING"
            setTextColor(gold)
            textSize = 12f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(8))
        }
        root.addView(now, LinearLayout.LayoutParams(-1, dp(44)))
        setContentView(root)

        val token = SessionToken(this, android.content.ComponentName(this, AuxPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture.addListener({
            try {
                controller = controllerFuture.get()
            } catch (e: ExecutionException) {
                status.text = "PLAYER UNAVAILABLE"
            } catch (_: Exception) {
                status.text = "PLAYER UNAVAILABLE"
            }
        }, java.util.concurrent.Executor { command -> command.run() })
    }

    private fun searchSongs(query: String) {
        if (query.isBlank()) return
        status.text = "SEARCHING"
        scope.launch {
            try {
                val page = innerTube.searchPage(query, SearchFilter.SONGS)
                songs.clear()
                songs.addAll(page.items.filterIsInstance<SongItem>())
                list.adapter = android.widget.ArrayAdapter(
                    this@MainActivity,
                    android.R.layout.simple_list_item_1,
                    songs.map { song ->
                        song.title + "\n" + song.artists.joinToString(", ") { it.name }
                    }
                )
                status.text = if (songs.isEmpty()) "NO RESULTS" else "${songs.size} TRACKS"
            } catch (_: Exception) {
                status.text = "SEARCH FAILED"
            }
        }
    }

    private fun playSong(song: SongItem) {
        status.text = "RESOLVING STREAM"
        scope.launch {
            try {
                val playable = streams.resolve(
                    videoId = song.id,
                    hints = ContentHints(wantVideo = false),
                    audioQuality = AudioQuality.HIGH
                )
                val player = controller ?: throw IllegalStateException("Player service is still starting")
                val mediaItem = MediaItem.Builder()
                    .setMediaId(song.id)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(song.title)
                            .setArtist(song.artists.joinToString(", ") { it.name })
                            .setArtworkUri(song.thumbnail?.let(android.net.Uri::parse))
                            .build()
                    )
                    .build()

                val mediaSource = when (playable) {
                    is PlayableStream.Direct, is PlayableStream.Hls -> {
                        val http = DefaultHttpDataSource.Factory()
                            .setDefaultRequestProperties(playable.stream.headers)
                            .setUserAgent("com.cod3uchiha.aux")
                        androidx.media3.exoplayer.source.DefaultMediaSourceFactory(http)
                            .createMediaSource(mediaItem.buildUpon().setUri(playable.stream.audioUrl).build())
                    }
                    is PlayableStream.Sabr -> {
                        val sabrItem = mediaItem.buildUpon()
                            .setUri("aux-sabr://${song.id}")
                            .setMimeType(playable.stream.mimeType ?: "audio/webm")
                            .build()
                        ProgressiveMediaSource.Factory(SabrDataSource.Factory(playable))
                            .createMediaSource(sabrItem)
                    }
                }
                player.setMediaSource(mediaSource)
                player.prepare()
                player.play()
                status.text = "NOW PLAYING · ${song.title}"
            } catch (error: Exception) {
                status.text = "PLAYBACK FAILED"
            }
        }
    }

    override fun onDestroy() {
        MediaController.releaseFuture(controllerFuture)
        scope.cancel()
        CoroutineScope(Dispatchers.IO).launch {
            streams.close()
            innerTube.close()
            httpClient.close()
        }
        super.onDestroy()
    }

    private fun rounded(color: Int, radius: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
