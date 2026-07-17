package rs.crosscourt.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class MainActivity : AppCompatActivity() {

    companion object {
        /**
         * PROMENI OVO ako ti je production URL drugačiji.
         * Mora biti glavni (production) domen, bez hash-a u imenu.
         */
        const val BASE_URL = "https://crosscourt.rs"

        /** Domeni koji se otvaraju UNUTAR aplikacije. Sve ostalo ide u spoljni browser/app. */
        val INTERNAL_HOSTS = listOf("crosscourt.rs", "www.crosscourt.rs")
    }

    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout

    // --- Upload fajlova (avatar slika) ---
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            filePathCallback?.onReceiveValue(uris)
            filePathCallback = null
        }

    // --- Geolokacija (tereni blizu tebe) ---
    private var geoCallback: GeolocationPermissions.Callback? = null
    private var geoOrigin: String? = null
    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            geoCallback?.invoke(geoOrigin, granted, false)
            geoCallback = null
            geoOrigin = null
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Android 15 (API 35) primorava "edge-to-edge" prikaz po defaultu, što znači
        // da sadržaj inače crta ISPOD statusne trake/kamere i donje navigacione trake.
        // Vraćamo klasično ponašanje (kao mobilni browser) — sistem sam rezerviše
        // prostor za te trake, bez ikakvog ručnog računanja padding-a.
        WindowCompat.setDecorFitsSystemWindows(window, true)

        swipeRefresh = findViewById(R.id.swipeRefresh)
        webView = findViewById(R.id.webView)

        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true               // localStorage/sessionStorage (Supabase sesija)
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(false)
            builtInZoomControls = false
            mediaPlaybackRequiresUserGesture = true
            cacheMode = WebSettings.LOAD_DEFAULT
            setGeolocationEnabled(true)
            // Potpis po kom sajt prepoznaje da je otvoren unutar naše app (npr. da sakrije
            // baner "Preuzmi Android app" onima koji je već koriste).
            userAgentString = "$userAgentString CrossCourtApp/1.0"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val url = request.url
                val scheme = url.scheme ?: return false
                val host = url.host ?: ""

                // mailto:, tel:, whatsapp:, intent: itd. → spoljna aplikacija
                if (scheme != "http" && scheme != "https") {
                    openExternally(url)
                    return true
                }
                // Naši domeni ostaju u aplikaciji
                val isInternal = INTERNAL_HOSTS.any { host == it || host.endsWith(".$it") }
                if (isInternal) return false

                // Instagram, Google Maps, i sve ostalo → spoljni browser/app
                openExternally(url)
                return true
            }

            override fun onPageFinished(view: WebView, url: String) {
                swipeRefresh.isRefreshing = false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            // Upload slike (avatar na profilu)
            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    fileChooserLauncher.launch(params.createIntent())
                    true
                } catch (e: Exception) {
                    filePathCallback = null
                    false
                }
            }

            // Dozvola za lokaciju iz web stranice
            override fun onGeolocationPermissionsShowPrompt(
                origin: String,
                callback: GeolocationPermissions.Callback
            ) {
                val fine = Manifest.permission.ACCESS_FINE_LOCATION
                if (ContextCompat.checkSelfPermission(this@MainActivity, fine)
                    == PackageManager.PERMISSION_GRANTED
                ) {
                    callback.invoke(origin, true, false)
                } else {
                    geoCallback = callback
                    geoOrigin = origin
                    locationPermissionLauncher.launch(fine)
                }
            }
        }

        // Povuci-dole za osvežavanje
        swipeRefresh.setColorSchemeColors(getColor(R.color.brand_orange))
        swipeRefresh.setProgressBackgroundColorSchemeColor(getColor(R.color.brand_dark))
        swipeRefresh.setOnRefreshListener { webView.reload() }

        // Back dugme → nazad kroz istoriju WebView-a, pa tek onda izlaz
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        if (savedInstanceState == null) {
            webView.loadUrl(BASE_URL)
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    private fun openExternally(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: Exception) {
            // Nema aplikacije koja može da otvori link — ignoriši
        }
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
