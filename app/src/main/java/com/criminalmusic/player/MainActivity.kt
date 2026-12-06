package com.criminalmusic.player

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private var player: MediaPlayer? = null
    private lateinit var status: TextView
    private lateinit var urlInput: EditText
    private lateinit var playButton: Button

    private val red = Color.rgb(230, 20, 45)
    private val black = Color.rgb(12, 12, 14)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = black
        window.navigationBarColor = black

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 36, 24, 24)
            setBackgroundColor(black)
        }
        val title = TextView(this).apply {
            text = "CRIMINAL MUSIC"
            textSize = 28f
            setTextColor(red)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
        }
        val subtitle = TextView(this).apply {
            text = "SEU SOM. SUAS REGRAS."
            textSize = 12f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 36)
        }
        status = TextView(this).apply {
            text = "Nenhuma música selecionada"
            textSize = 15f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(8, 28, 8, 28)
        }
        val localButton = makeButton("ESCOLHER MÚSICA DO CELULAR")
        localButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "audio/*"
            }
            startActivityForResult(intent, 100)
        }

        urlInput = EditText(this).apply {
            hint = "Cole aqui o link direto do áudio"
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            setSingleLine(true)
            setPadding(14, 12, 14, 12)
        }
        val streamButton = makeButton("TOCAR POR URL")
        streamButton.setOnClickListener {
            val address = urlInput.text.toString().trim()
            if (address.startsWith("https://")) playSource(address) else toast("Informe um link HTTPS válido.")
        }
        playButton = makeButton("▶  REPRODUZIR")
        playButton.setOnClickListener { togglePlayback() }

        root.addView(title, matchWrap())
        root.addView(subtitle, matchWrap())
        root.addView(status, matchWrap())
        root.addView(localButton, matchWrap(64))
        root.addView(urlInput, matchWrap(58))
        root.addView(streamButton, matchWrap(58))
        root.addView(playButton, matchWrap(64))
        val note = TextView(this).apply {
            text = "MVP • Arquivos locais e links diretos de áudio"
            textSize = 11f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, 30, 0, 0)
        }
        root.addView(note, matchWrap())
        setContentView(root)
    }

    private fun makeButton(label: String) = Button(this).apply {
        text = label
        textSize = 13f
        setTextColor(white)
        setBackgroundColor(red)
        isAllCaps = false
    }

    private fun matchWrap(height: Int = ViewGroup.LayoutParams.WRAP_CONTENT) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height).apply {
            bottomMargin = 12
        }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                playSource(uri)
            }
        }
    }

    private fun playSource(source: Any) {
        releasePlayer()
        status.text = "Carregando áudio..."
        playButton.text = "⏸  PAUSAR"
        try {
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build())
            mp.setOnPreparedListener {
                it.start()
                status.text = if (source is Uri) "Reproduzindo arquivo local" else "Reproduzindo transmissão"
                playButton.text = "⏸  PAUSAR"
            }
            mp.setOnCompletionListener {
                playButton.text = "▶  REPRODUZIR"
                status.text = "Reprodução concluída"
            }
            mp.setOnErrorListener { _, _, _ ->
                status.text = "Não foi possível reproduzir este áudio."
                playButton.text = "▶  REPRODUZIR"
                releasePlayer()
                true
            }
            if (source is Uri) mp.setDataSource(this, source) else mp.setDataSource(source as String)
            mp.prepareAsync()
        } catch (e: Exception) {
            status.text = "Falha ao abrir o áudio."
            playButton.text = "▶  REPRODUZIR"
            releasePlayer()
            toast("Não foi possível abrir este áudio.")
        }
    }

    private fun togglePlayback() {
        val mp = player ?: return toast("Escolha uma música primeiro.")
        if (mp.isPlaying) {
            mp.pause()
            playButton.text = "▶  CONTINUAR"
            status.text = "Pausado"
        } else {
            try {
                mp.start()
                playButton.text = "⏸  PAUSAR"
                status.text = "Reproduzindo"
            } catch (_: IllegalStateException) {
                toast("O áudio ainda está carregando.")
            }
        }
    }

    private fun releasePlayer() {
        player?.release()
        player = null
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onDestroy() {
        releasePlayer()
        super.onDestroy()
    }
}
