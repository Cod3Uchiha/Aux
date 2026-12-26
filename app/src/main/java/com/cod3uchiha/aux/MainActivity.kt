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
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.YtConfigParserImpl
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
    private lateinit var extractor: InnerTubeExtractor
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
        val configStore = RemotePlayerConfigStore(
            httpClient = httpClient,
            repository = PlayerConfigRepository.disabled()
        )
        val cipher = YouTubeCipherService(httpClient, configStore)
        extractor = InnerTubeExtractor(
            configParser = YtConfigParserImpl(
                httpClient = httpClient,
                innerTube = innerTube,
                cipherService = cipher
            ),
            cipherService = cipher,
            innerTube = innerTube
        )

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
            maxLines = 1
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(14), 0, dp(14), 0)
            background = rounded(Color.rgb(20, 20, 20), dp(12))
            setOnEditorActionListener { view, action, _ ->
                if (action == EditorInfo.IME_ACTION_SEARCH) {
                    searchSongs(view.text.toString())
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
            } catch (_: ExecutionException) {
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
                val stream = extractor.extract(
                    videoId = song.id,
                    hints = ContentHints(wantVideo = false),
                    audioQuality = AudioQuality.HIGH
                ) ?: throw IllegalStateException("No playable stream")
                if (stream.audioUrl.isBlank()) {
                    throw IllegalStateException("SABR-only stream is not supported by this player build")
                }
                val player = controller ?: throw IllegalStateException("Player service is still starting")
                val mediaItem = MediaItem.Builder()
                    .setUri(stream.audioUrl)
                    .setMediaId(song.id)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(song.title)
                            .setArtist(song.artists.joinToString(", ") { it.name })
                            .setArtworkUri(song.thumbnail?.let(android.net.Uri::parse))
                            .build()
                    )
                    .build()
                player.setMediaItem(mediaItem)
                player.prepare()
                player.play()
                status.text = "NOW PLAYING · ${song.title}"
            } catch (_: Exception) {
                status.text = "PLAYBACK FAILED"
            }
        }
    }

    override fun onDestroy() {
        MediaController.releaseFuture(controllerFuture)
        scope.cancel()
        CoroutineScope(Dispatchers.IO).launch {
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
