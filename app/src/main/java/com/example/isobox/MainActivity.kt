package com.example.isobox

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

class MainActivity : AppCompatActivity() {

    private lateinit var runtime: GeckoRuntime
    private lateinit var session: GeckoSession
    private lateinit var geckoView: GeckoView

    private val sites = listOf(
        "https://www.52pojie.cn",       // 吾爱破解
        "https://bbs.pediy.com",        // 看雪论坛
        "https://www.anquanke.com",     // 安全客
        "https://www.secrss.com",       // 安全内参
        "https://xz.aliyun.com",        // 先知社区
        "https://www.vulbox.com",       // 漏洞盒子
        "https://www.freebuf.com"       // FreeBuf
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        runtime = GeckoRuntime.create(this)

        session = GeckoSession()
        session.open(runtime)

        // 伪装桌面 Chrome，绕过站点 UA 检测
        session.settings.userAgentOverride =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

        geckoView = findViewById(R.id.geckoview)
        geckoView.setSession(session)

        session.loadUri(sites[0])

        findViewById<TextView>(R.id.btn1).setOnClickListener { session.loadUri(sites[0]) }
        findViewById<TextView>(R.id.btn2).setOnClickListener { session.loadUri(sites[1]) }
        findViewById<TextView>(R.id.btn3).setOnClickListener { session.loadUri(sites[2]) }
        findViewById<TextView>(R.id.btn4).setOnClickListener { session.loadUri(sites[3]) }
        findViewById<TextView>(R.id.btn5).setOnClickListener { session.loadUri(sites[4]) }
        findViewById<TextView>(R.id.btn6).setOnClickListener { session.loadUri(sites[5]) }
        findViewById<TextView>(R.id.btn7).setOnClickListener { session.loadUri(sites[6]) }
    }

    override fun onDestroy() {
        session.close()
        super.onDestroy()
    }
}