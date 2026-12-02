package br.com.skyosc.app

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Casca Android do SkyOSC.
 *
 * O botÃ£o Voltar do aparelho nunca fecha a aplicaÃ§Ã£o: ele Ã© entregue ao JavaScript
 * da pÃ¡gina (window.skyoscVoltar). SÃ³ quando a pÃ¡gina responde que nÃ£o tratou
 * (por exemplo, num campo de texto sem nada aberto) o app vai para segundo plano.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val REQ_FILE = 4321
    }

    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var cameraUri: Uri? = null
    private var dialogoSaida: android.app.AlertDialog? = null

    private val startUrl: String by lazy {
        intent?.getStringExtra("url")?.takeIf { it.isNotBlank() } ?: getString(R.string.skyosc_url)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        webView = findViewById(R.id.webView)
        progress = findViewById(R.id.progress)

        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = userAgentString + " SkyOSCApp/1.0"
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                val scheme = (uri.scheme ?: "").lowercase(Locale.ROOT)
                if (scheme == "http" || scheme == "https") return false
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    true
                } catch (e: ActivityNotFoundException) {
                    true
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                progress.visibility = ProgressBar.GONE
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) ProgressBar.GONE else ProgressBar.VISIBLE
            }

            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams?
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return try {
                    startActivityForResult(escolherImagem(), REQ_FILE)
                    true
                } catch (e: ActivityNotFoundException) {
                    fileCallback = null
                    false
                }
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                request.grant(request.resources)
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            baixarArquivo(url, userAgent, contentDisposition, mimeType)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // 02/12/2026 - Logica padrao de app Android:
                // 1) a pagina decide (window.skyoscVoltar) quando sabe voltar;
                // 2) se a pagina nao tratou, o app pergunta antes de sair.
                webView.evaluateJavascript(
                    "(function(){try{return (typeof window.skyoscVoltar==='function')?(window.skyoscVoltar()?'1':'0'):'x';}catch(e){return 'x';}})()"
                ) { resultado ->
                    if (resultado != "\"1\"") confirmarSaida()
                }
            }
        })

        if (savedInstanceState == null) {
            webView.loadUrl(startUrl)
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    // 02/12/2026 - Confirmacao nativa ao sair do aplicativo (tela raiz).
    private fun confirmarSaida() {
        if (dialogoSaida?.isShowing == true) return
        dialogoSaida = android.app.AlertDialog.Builder(this)
            .setTitle("Sair do SkyOSC?")
            .setMessage("O aplicativo vai para segundo plano e a sessao continua ativa.")
            .setNegativeButton("Continuar") { d, _ -> d.dismiss() }
            .setPositiveButton("Sair") { _, _ -> moveTaskToBack(true) }
            .create()
        dialogoSaida?.show()
    }

    private fun escolherImagem(): Intent {
        val galeria = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        val camera = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            val arquivo = novoArquivoImagem()
            cameraUri = FileProvider.getUriForFile(
                this@MainActivity,
                packageName + ".fileprovider",
                arquivo
            )
            putExtra(MediaStore.EXTRA_OUTPUT, cameraUri)
        }
        return Intent.createChooser(galeria, "Foto do chamado").apply {
            putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(camera))
        }
    }

    private fun novoArquivoImagem(): File {
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "chamados")
        if (!dir.exists()) dir.mkdirs()
        val nome = "foto_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        return File(dir, nome)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQ_FILE) {
            super.onActivityResult(requestCode, resultCode, data)
            return
        }
        val callback = fileCallback ?: return
        fileCallback = null
        val uris: Array<Uri>? = if (resultCode != RESULT_OK) {
            null
        } else {
            data?.data?.let { arrayOf(it) } ?: cameraUri?.let { arrayOf(it) }
        }
        callback.onReceiveValue(uris)
    }

    private fun baixarArquivo(url: String, userAgent: String, contentDisposition: String?, mimeType: String?) {
        try {
            if (url.startsWith("blob:") || url.startsWith("data:")) {
                webView.loadUrl(url)
                return
            }
            val nome = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val pedido = DownloadManager.Request(Uri.parse(url)).apply {
                CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                addRequestHeader("User-Agent", userAgent)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, nome)
            }
            (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(pedido)
            Toast.makeText(this, "Baixando " + nome, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (ignorado: Exception) {
                Toast.makeText(this, "Nao foi possivel baixar o arquivo.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        webView.resumeTimers()
    }

    override fun onPause() {
        CookieManager.getInstance().flush()
        super.onPause()
        // Nao chamamos webView.onPause(): a pagina precisa continuar viva para a
        // sessao uniGUI nao cair quando o app vai para segundo plano.
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
