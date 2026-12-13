package com.criminalmusic.player

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.ExecutionException
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private val bg = Color.rgb(13, 13, 13)
    private val card = Color.rgb(34, 34, 34)
    private val green = Color.rgb(220, 20, 60)
    private val white = Color.WHITE
    private val muted = Color.rgb(179, 179, 179)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val storage by lazy { getSharedPreferences("criminal_music_library", MODE_PRIVATE) }
    private lateinit var trackTitle: TextView
    private lateinit var trackArtist: TextView
    private lateinit var playButton: Button
    private lateinit var seekBar: SeekBar
    private lateinit var elapsed: TextView
    private lateinit var duration: TextView
    private lateinit var urlInput: EditText
    private lateinit var miniTitle: TextView
    private lateinit var miniPlay: TextView
    private lateinit var libraryStatus: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var userSeeking = false

    private val progressTask = object : Runnable {
        override fun run() {
            updateProgress()
            handler.postDelayed(this, 500)
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { saveCurrentToHistory(); refreshPlayer() }
        override fun onIsPlayingChanged(isPlaying: Boolean) = refreshPlayer()
        override fun onPlaybackStateChanged(playbackState: Int) = refreshPlayer()
        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            trackArtist.text = "Não foi possível reproduzir este áudio."
            toast("Verifique o arquivo ou o link direto.")
            refreshPlayer()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildScreen()
        connectPlayer()
        handler.post(progressTask)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply { isFillViewport = false }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val greeting = TextView(this).apply {
            text = "Boa música."
            textSize = 27f
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            setTextColor(white)
        }
        val profile = TextView(this).apply {
            text = "●"
            textSize = 26f
            setTextColor(green)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        top.addView(greeting, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(profile, LinearLayout.LayoutParams(dp(44), dp(44)))

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(14), 0, dp(18))
        }
        tabs.addView(chip("Tudo", true))
        tabs.addView(chip("Músicas", false))
        tabs.addView(chip("Links", false))

        content.addView(top, match())
        content.addView(tabs, match())
        content.addView(sectionHeading("Feito para você"), match())

        val quickGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rowOne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowOne.addView(quickTile("♫", "Suas músicas", green) { chooseLocalMusic() }, weighted())
        rowOne.addView(quickTile("▶", "Tocar por link", Color.rgb(112, 83, 160)) { urlInput.requestFocus() }, weighted())
        val rowTwo = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowTwo.addView(quickTile("♥", "Favoritas", Color.rgb(150, 25, 55)) { openSavedItems("favorites", "Favoritas") }, weighted())
        rowTwo.addView(quickTile("◷", "Reproduzidas", Color.rgb(90, 35, 55)) { openSavedItems("history", "Reproduzidas recentemente") }, weighted())
        quickGrid.addView(rowOne)
        quickGrid.addView(rowTwo)
        content.addView(quickGrid, match())

        content.addView(sectionHeading("Sua biblioteca"), LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(24)
            bottomMargin = dp(10)
        })
        val libraryCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(card)
        }
        val libraryIcon = TextView(this).apply {
            text = "♫"
            textSize = 28f
            setTextColor(white)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(65, 45, 80))
        }
        libraryCard.addView(libraryIcon, LinearLayout.LayoutParams(dp(54), dp(54)))
        val libraryText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        val libraryTitle = TextView(this).apply {
            text = "Arquivos do dispositivo"
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        }
        libraryStatus = TextView(this).apply {
            text = "Escolha uma ou várias faixas"
            textSize = 11f
            setTextColor(muted)
            setPadding(0, dp(4), 0, 0)
        }
        libraryText.addView(libraryTitle)
        libraryText.addView(libraryStatus)
        libraryCard.addView(libraryText, LinearLayout.LayoutParams(0, -2, 1f))
        val openLibrary = TextView(this).apply {
            text = "›"
            textSize = 30f
            setTextColor(muted)
        }
        libraryCard.addView(openLibrary)
        libraryCard.setOnClickListener { chooseLocalMusic() }
        content.addView(libraryCard, match())

        content.addView(sectionHeading("Reproduzir por link"), LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(24)
            bottomMargin = dp(10)
        })
        urlInput = EditText(this).apply {
            hint = "Cole um link direto HTTPS de áudio"
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 13f
            isSingleLine = true
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(card)
        }
        content.addView(urlInput, LinearLayout.LayoutParams(-1, dp(50)).apply { bottomMargin = dp(9) })
        val urlButton = actionButton("TOCAR LINK", true)
        urlButton.setOnClickListener { playUrl() }
        content.addView(urlButton, LinearLayout.LayoutParams(-1, dp(48)))

        content.addView(sectionHeading("Tocando agora"), LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(26)
            bottomMargin = dp(8)
        })
        val nowCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(12))
            setBackgroundColor(card)
        }
        trackTitle = TextView(this).apply {
            text = "Nenhuma música selecionada"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            maxLines = 2
        }
        trackArtist = TextView(this).apply {
            text = "Escolha uma faixa para começar"
            textSize = 11f
            setTextColor(muted)
            setPadding(0, dp(4), 0, dp(8))
        }
        seekBar = SeekBar(this).apply {
            progressTintList = android.content.res.ColorStateList.valueOf(green)
            thumbTintList = android.content.res.ColorStateList.valueOf(white)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.DKGRAY)
            max = 1000
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {}
                override fun onStartTrackingTouch(seekBar: SeekBar?) { userSeeking = true }
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    userSeeking = false
                    val c = controller
                    if (c != null && c.duration > 0) c.seekTo((c.duration * (seekBar?.progress ?: 0) / 1000f).toLong())
                }
            })
        }
        val times = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        elapsed = timeLabel("00:00")
        duration = timeLabel("00:00")
        times.addView(elapsed, LinearLayout.LayoutParams(0, -2, 1f))
        times.addView(duration, LinearLayout.LayoutParams(0, -2, 1f).apply { gravity = Gravity.END })
        val playerControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        val favorite = actionButton("♥", false)
        favorite.setOnClickListener { toggleCurrentFavorite() }
        val previous = actionButton("⏮", false)
        previous.setOnClickListener { controller?.seekToPreviousMediaItem() }
        playButton = actionButton("▶  REPRODUZIR", true)
        playButton.setOnClickListener { togglePlayback() }
        val next = actionButton("⏭", false)
        next.setOnClickListener { controller?.seekToNextMediaItem() }
        playerControls.addView(favorite, LinearLayout.LayoutParams(dp(48), dp(46)).apply { rightMargin = dp(6) })
        playerControls.addView(previous, LinearLayout.LayoutParams(dp(52), dp(46)).apply { rightMargin = dp(8) })
        playerControls.addView(playButton, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(8) })
        playerControls.addView(next, LinearLayout.LayoutParams(dp(52), dp(46)))
        nowCard.addView(trackTitle)
        nowCard.addView(trackArtist)
        nowCard.addView(seekBar)
        nowCard.addView(times)
        nowCard.addView(playerControls)
        content.addView(nowCard, match())

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val mini = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(Color.rgb(34, 34, 34))
        }
        val miniArtwork = TextView(this).apply {
            text = "♫"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(white)
            setBackgroundColor(Color.rgb(80, 55, 95))
        }
        mini.addView(miniArtwork, LinearLayout.LayoutParams(dp(42), dp(42)))
        miniTitle = TextView(this).apply {
            text = "Criminal Music"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            maxLines = 1
            setPadding(dp(10), 0, dp(6), 0)
        }
        mini.addView(miniTitle, LinearLayout.LayoutParams(0, -2, 1f))
        miniPlay = TextView(this).apply {
            text = "▶"
            textSize = 22f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { togglePlayback() }
        }
        mini.addView(miniPlay)
        root.addView(mini, LinearLayout.LayoutParams(-1, dp(60)))
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(15, 15, 15))
            setPadding(0, dp(5), 0, dp(5))
        }
        nav.addView(navItem("⌂", "Início", true), weighted())
        nav.addView(navItem("▤", "Sua biblioteca", false) { chooseLocalMusic() }, weighted())
        root.addView(nav, LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun connectPlayer() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try {
                controller = controllerFuture?.get()
                controller?.addListener(playerListener)
                refreshPlayer()
            } catch (_: ExecutionException) {
                toast("Não foi possível iniciar o mecanismo de áudio.")
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }, { command -> runOnUiThread(command) })
    }

    private fun chooseLocalMusic() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        startActivityForResult(intent, REQUEST_AUDIO)
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_AUDIO || resultCode != RESULT_OK || data == null) return
        val uris = mutableListOf<Uri>()
        data.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
        } ?: data.data?.let { uris.add(it) }
        if (uris.isEmpty()) return
        try {
            uris.forEach { uri ->
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val items = uris.map { uri ->
                val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Faixa local"
                MediaItem.Builder().setUri(uri).setMediaMetadata(MediaMetadata.Builder().setTitle(name).build()).build()
            }
            val c = controller ?: return toast("O player ainda está iniciando. Tente novamente.")
            c.setMediaItems(items)
            c.prepare()
            c.play()
            libraryStatus.text = items.size.toString() + " faixa(s) selecionada(s)"
        } catch (_: SecurityException) {
            toast("Não foi possível obter acesso aos arquivos selecionados.")
        }
    }

    private fun playUrl() {
        val address = urlInput.text.toString().trim()
        if (!address.startsWith("https://", true)) return toast("Use um link HTTPS direto para um arquivo ou fluxo de áudio.")
        val c = controller ?: return toast("O player ainda está iniciando.")
        val title = address.substringAfterLast('/').substringBefore('?').ifBlank { "Áudio online" }
        val item = MediaItem.Builder().setUri(address)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build()).build()
        c.setMediaItem(item)
        c.prepare()
        c.play()
    }

    private fun togglePlayback() {
        val c = controller ?: return toast("O player ainda está iniciando.")
        if (c.isPlaying) c.pause() else if (c.mediaItemCount > 0) c.play() else return toast("Escolha uma música primeiro.")
        refreshPlayer()
    }

    private fun savedItems(key: String): JSONArray = try {
        JSONArray(storage.getString(key, "[]") ?: "[]")
    } catch (_: Exception) {
        JSONArray()
    }

    private fun saveCurrentToHistory() {
        val item = controller?.currentMediaItem ?: return
        val uri = item.localConfiguration?.uri?.toString() ?: return
        val title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Faixa local"
        val old = savedItems("history")
        val updated = JSONArray()
        updated.put(JSONObject().put("uri", uri).put("title", title))
        for (i in 0 until old.length()) {
            val entry = old.optJSONObject(i) ?: continue
            if (entry.optString("uri") != uri && updated.length() < 50) updated.put(entry)
        }
        storage.edit().putString("history", updated.toString()).apply()
    }

    private fun toggleCurrentFavorite() {
        val item = controller?.currentMediaItem ?: return toast("Escolha uma música primeiro.")
        val uri = item.localConfiguration?.uri?.toString() ?: return toast("Não foi possível salvar este endereço.")
        val title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Faixa local"
        val old = savedItems("favorites")
        val updated = JSONArray()
        var removed = false
        for (i in 0 until old.length()) {
            val entry = old.optJSONObject(i) ?: continue
            if (entry.optString("uri") == uri) {
                removed = true
            } else {
                updated.put(entry)
            }
        }
        if (!removed) updated.put(JSONObject().put("uri", uri).put("title", title))
        storage.edit().putString("favorites", updated.toString()).apply()
        toast(if (removed) "Removida das favoritas." else "Adicionada às favoritas.")
    }

    private fun openSavedItems(key: String, heading: String) {
        val stored = savedItems(key)
        val entries = mutableListOf<Pair<String, String>>()
        for (i in 0 until stored.length()) {
            val entry = stored.optJSONObject(i) ?: continue
            val uri = entry.optString("uri")
            if (uri.isNotBlank()) entries.add(entry.optString("title", "Faixa") to uri)
        }
        if (entries.isEmpty()) return toast(if (key == "favorites") "Ainda não há músicas favoritas. Toque em ♥ durante uma música." else "Seu histórico aparecerá aqui quando você ouvir músicas.")
        AlertDialog.Builder(this)
            .setTitle(heading)
            .setItems(entries.map { it.first }.toTypedArray()) { _, which ->
                val (title, address) = entries[which]
                val media = MediaItem.Builder()
                    .setUri(Uri.parse(address))
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
                    .build()
                controller?.let { player ->
                    player.setMediaItem(media)
                    player.prepare()
                    player.play()
                } ?: toast("O player ainda está iniciando.")
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun refreshPlayer() {
        val c = controller ?: return
        val title = c.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Nenhuma música selecionada"
        trackTitle.text = title
        miniTitle.text = title
        trackArtist.text = when {
            c.playbackState == Player.STATE_BUFFERING -> "Carregando áudio..."
            c.playbackState == Player.STATE_READY && c.isPlaying -> "REPRODUZINDO AGORA"
            c.playbackState == Player.STATE_READY -> "Pronto para reproduzir"
            c.playerError != null -> "Erro na reprodução"
            else -> "Escolha uma faixa para começar"
        }
        playButton.text = if (c.isPlaying) "Ⅱ  PAUSAR" else "▶  REPRODUZIR"
        miniPlay.text = if (c.isPlaying) "Ⅱ" else "▶"
        updateProgress()
    }

    private fun updateProgress() {
        val c = controller ?: return
        val total = c.duration.coerceAtLeast(0L)
        val position = c.currentPosition.coerceAtLeast(0L)
        if (!userSeeking) seekBar.progress = if (total > 0) ((position * 1000) / total).toInt().coerceIn(0, 1000) else 0
        elapsed.text = formatTime(position)
        duration.text = formatTime(total)
    }

    private fun formatTime(ms: Long): String {
        val seconds = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(seconds / 60, seconds % 60)
    }

    private fun sectionHeading(value: String) = TextView(this).apply {
        text = value
        textSize = 19f
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        setTextColor(white)
        setPadding(0, dp(5), 0, dp(12))
    }

    private fun chip(value: String, selected: Boolean) = TextView(this).apply {
        text = value
        textSize = 12f
        setTextColor(if (selected) Color.BLACK else white)
        setPadding(dp(16), dp(9), dp(16), dp(9))
        setBackgroundColor(if (selected) green else card)
        val params = LinearLayout.LayoutParams(-2, -2)
        params.rightMargin = dp(8)
        layoutParams = params
    }

    private fun quickTile(symbol: String, label: String, color: Int, action: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundColor(card)
        val icon = TextView(this@MainActivity).apply {
            text = symbol
            textSize = 22f
            setTextColor(white)
            gravity = Gravity.CENTER
            setBackgroundColor(color)
        }
        addView(icon, LinearLayout.LayoutParams(dp(54), dp(54)))
        val title = TextView(this@MainActivity).apply {
            text = label
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(dp(9), 0, dp(4), 0)
        }
        addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        setOnClickListener { action() }
        val p = LinearLayout.LayoutParams(0, dp(54), 1f)
        p.rightMargin = dp(6)
        p.bottomMargin = dp(6)
        layoutParams = p
    }

    private fun actionButton(value: String, primary: Boolean) = Button(this).apply {
        text = value
        textSize = if (primary) 12f else 17f
        isAllCaps = false
        setTextColor(if (primary) Color.BLACK else white)
        setBackgroundColor(if (primary) green else card)
    }

    private fun navItem(symbol: String, label: String, selected: Boolean, action: (() -> Unit)? = null) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        val icon = TextView(this@MainActivity).apply {
            text = symbol
            textSize = 20f
            setTextColor(if (selected) white else muted)
            gravity = Gravity.CENTER
        }
        val caption = TextView(this@MainActivity).apply {
            text = label
            textSize = 9f
            setTextColor(if (selected) white else muted)
        }
        addView(icon)
        addView(caption)
        setOnClickListener { action?.invoke() }
    }

    private fun timeLabel(value: String) = TextView(this).apply {
        text = value
        textSize = 10f
        setTextColor(muted)
    }

    private fun weighted() = LinearLayout.LayoutParams(0, -2, 1f)
    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        handler.removeCallbacks(progressTask)
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onDestroy()
    }

    companion object { private const val REQUEST_AUDIO = 100 }
}
