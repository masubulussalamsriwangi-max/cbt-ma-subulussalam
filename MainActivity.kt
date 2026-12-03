package id.sekolah.cat

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var welcome: View
    private lateinit var examView: View
    private lateinit var doneView: View
    private lateinit var web: SecureWebView
    private lateinit var input: TextInputEditText
    private lateinit var btnStart: MaterialButton
    private lateinit var btnFinish: MaterialButton
    private lateinit var checkAndroid: TextView
    private lateinit var checkWindow: TextView
    private lateinit var checkNet: TextView

    private val cm by lazy { getSystemService(ConnectivityManager::class.java) }
    private val examHost: String = Uri.parse(Config.EXAM_URL).host ?: ""

    private var pesertaId = ""
    private var examActive = false
    private var armed = false          // pelanggaran baru dihitung setelah ujian "siap"
    private var checking = false
    private var dialogOpen = false
    private var loadFailed = false
    private var lastUrl: String? = null
    private var violations = 0
    private var pendingWarning = false
    private var examGraceUntil = 0L
    private var lastViolationAt = 0L

    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread {
                if (examActive && loadFailed) reloadExam()   // sinyal kembali -> muat ulang otomatis
                updateChecks()
            }
        }
        override fun onLost(network: Network) { runOnUiThread { updateChecks() } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Mencegah screenshot/recorder yang menghormati FLAG_SECURE.
        // Ini bukan jaminan terhadap kamera eksternal atau modifikasi sistem.
        if (Build.VERSION.SDK_INT >= 31) {
            try { window.setHideOverlayWindows(true) } catch (_: SecurityException) {}
        }
        window.decorView.filterTouchesWhenObscured = true
        setContentView(R.layout.activity_main)

        welcome = findViewById(R.id.welcome)
        examView = findViewById(R.id.examView)
        doneView = findViewById(R.id.doneView)
        web = findViewById(R.id.web)
        input = findViewById(R.id.inputPeserta)
        btnStart = findViewById(R.id.btnStart)
        btnFinish = findViewById(R.id.btnFinish)
        checkAndroid = findViewById(R.id.checkAndroid)
        checkWindow = findViewById(R.id.checkWindow)
        checkNet = findViewById(R.id.checkNet)

        setupWebView()
        web.onObscuredTouch = { runOnUiThread { reportViolation("overlay_touch") } }
        btnStart.setOnClickListener { onStartClicked() }
        findViewById<MaterialButton>(R.id.btnRefresh).setOnClickListener { reloadExam() }
        btnFinish.setOnClickListener { confirmFinish() }
        findViewById<MaterialButton>(R.id.btnClose).setOnClickListener { finishAndRemoveTask() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    examActive -> Toast.makeText(this@MainActivity, "Gunakan tombol Selesai untuk keluar", Toast.LENGTH_SHORT).show()
                    doneView.visibility == View.VISIBLE -> finishAndRemoveTask()
                    else -> finish()
                }
            }
        })

        try { cm.registerDefaultNetworkCallback(netCallback) } catch (_: Exception) {}
        updateChecks()
    }

    override fun onResume() { super.onResume(); updateChecks() }

    override fun onDestroy() {
        try { cm.unregisterNetworkCallback(netCallback) } catch (_: Exception) {}
        super.onDestroy()
    }

    // ---------- WebView ----------

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        web.filterTouchesWhenObscured = true
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        web.addJavascriptInterface(object {
            @JavascriptInterface fun retry() { runOnUiThread { reloadExam() } }
        }, "AppBridge")

        web.webViewClient = object : WebViewClient() {
            // Hanya domain ujian yang boleh dibuka
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val host = request.url.host ?: return true
                return !(host == examHost || host.endsWith(".$examHost"))
            }
            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                if (url.startsWith("http")) { lastUrl = url; loadFailed = false }
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) {
                    loadFailed = true
                    view.loadUrl("file:///android_asset/offline.html")
                }
            }
        }
    }

    private fun reloadExam() {
        loadFailed = false
        web.loadUrl(lastUrl ?: Config.EXAM_URL)
    }

    // ---------- Alur ujian ----------

    private fun onStartClicked() {
        val id = input.text?.toString()?.trim().orEmpty()
        if (!Regex("^[A-Za-z0-9._-]{1,40}$").matches(id)) {
            input.error = "Isi nomor peserta (huruf/angka)"
            return
        }
        checking = true
        btnStart.text = "Memeriksa…"
        updateChecks()
        thread {
            val res = api("status.php", mapOf("peserta" to id))
            runOnUiThread {
                checking = false
                btnStart.text = "Mulai Ujian"
                updateChecks()
                when (res?.optString("status")) {
                    null, "" -> toast("Tidak dapat terhubung ke server. Periksa sinyal.")
                    "selesai" -> info("Ujian sudah selesai", "Nomor peserta ini sudah menyelesaikan ujian.")
                    "dikunci" -> info("Ujian dikunci", "Ujian dikunci karena pelanggaran. Hubungi pengawas.")
                    else -> beginExam(id)
                }
            }
        }
    }

    private fun beginExam(id: String) {
        pesertaId = id
        examActive = true
        armed = false
        violations = 0
        lastViolationAt = 0L
        // Masa transisi memberi waktu WebView dan mode sematkan layar siap.
        examGraceUntil = SystemClock.elapsedRealtime() + 3000L
        welcome.visibility = View.GONE
        examView.visibility = View.VISIBLE
        web.loadUrl(Config.EXAM_URL)
        try { startLockTask() } catch (_: Exception) {}
        // Jangan mengaktifkan pencatatan sebelum masa transisi selesai.
        web.postDelayed({
            if (examActive && SystemClock.elapsedRealtime() >= examGraceUntil) {
                armed = true
                updateChecks()
            }
        }, 3200)
    }

    private fun confirmFinish() {
        dialogOpen = true
        AlertDialog.Builder(this)
            .setTitle("Akhiri ujian?")
            .setMessage("Setelah selesai, Anda tidak dapat masuk kembali.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya, selesai") { _, _ -> finishExam() }
            .setOnDismissListener { dialogOpen = false }
            .show()
    }

    private fun finishExam() {
        btnFinish.isEnabled = false
        thread {
            val ok = api("selesai.php", mapOf("peserta" to pesertaId, "alasan" to "selesai"))
                ?.optBoolean("ok") == true
            runOnUiThread {
                btnFinish.isEnabled = true
                if (ok) {
                    examActive = false
                    showDone("Ujian selesai", "Terima kasih. Ujian Anda telah dinyatakan selesai.")
                } else {
                    toast("Gagal mengirim. Periksa sinyal lalu tekan Selesai lagi.")
                }
            }
        }
    }

    private fun showDone(title: String, text: String) {
        findViewById<TextView>(R.id.doneTitle).text = title
        findViewById<TextView>(R.id.doneText).text = text
        web.loadUrl("about:blank")
        examView.visibility = View.GONE
        doneView.visibility = View.VISIBLE
        try { stopLockTask() } catch (_: Exception) {}
    }

    // ---------- Deteksi pelanggaran ----------

    private fun reportViolation(type: String) {
        if (!examActive || !armed || SystemClock.elapsedRealtime() < examGraceUntil) return
        // Beberapa callback Android dapat mewakili satu kejadian yang sama.
        // Debounce global mencegah satu tindakan dihitung berkali-kali.
        val now = SystemClock.elapsedRealtime()
        if (now - lastViolationAt < 2500L) return
        lastViolationAt = now
        violations++
        thread { api("pelanggaran.php", mapOf("peserta" to pesertaId, "jenis" to type)) }
        // BYOD: jangan otomatis mengunci ujian hanya dari sinyal perangkat yang
        // bisa memiliki false positive. Pengawas memutuskan setelah memeriksa log.
        pendingWarning = true
        if (hasWindowFocus()) warn()
    }

    private fun warn() {
        pendingWarning = false
        val msg = if (violations >= Config.MAX_VIOLATIONS) {
            "⚠ Tercatat $violations indikasi pelanggaran. Batas peringatan tercapai. Tetap di aplikasi dan hubungi pengawas untuk pemeriksaan."
        } else {
            "⚠ Indikasi pelanggaran $violations dari ${Config.MAX_VIOLATIONS} tercatat. Tetap di aplikasi ujian."
        }
        toast(msg)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!examActive) return
        if (hasFocus) {
            if (pendingWarning) warn()
        } else if (!dialogOpen) {
            reportViolation("fokus_hilang")
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Sinyal tambahan saat pengguna menekan Home/meninggalkan aktivitas.
        // Bukan bukti tunggal kecurangan; digabungkan dengan debounce.
        reportViolation("meninggalkan_aplikasi")
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        if (isInMultiWindowMode) reportViolation("multi_window")
        updateChecks()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) reportViolation("pip")
    }

    // ---------- Cek kesiapan ----------

    private fun updateChecks() {
        val multi = isInMultiWindowMode
        val net = cm.getNetworkCapabilities(cm.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        checkAndroid.text = when {
            Build.VERSION.SDK_INT >= 31 -> "✓  Android ${Build.VERSION.RELEASE} — pemblokiran overlay didukung"
            else -> "⚠  Android ${Build.VERSION.RELEASE} — pemblokiran overlay sistem terbatas"
        }
        checkWindow.text =
            if (multi) "✕  Tutup mode split-screen / jendela mengambang" else "✓  Layar penuh"
        checkNet.text = if (net) "✓  Internet tersambung" else "✕  Tidak ada internet"
        btnStart.isEnabled = !multi && net && !checking
    }

    // ---------- Utilitas ----------

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun info(title: String, msg: String) {
        AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show()
    }

    private fun api(path: String, params: Map<String, String>): JSONObject? = try {
        val body = params.entries.joinToString("&") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
        }
        val conn = (URL("${Config.API_URL}/$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("X-App-Key", Config.APP_KEY)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        conn.outputStream.use { it.write(body.toByteArray()) }
        if (conn.responseCode == 200) JSONObject(conn.inputStream.bufferedReader().readText()) else null
    } catch (e: Exception) {
        null
    }
}
