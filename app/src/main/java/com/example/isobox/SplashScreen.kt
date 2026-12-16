package com.example.isobox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

class SplashScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        // LifeView 在 onAttachedToWindow 时自动开始动画
        // 15 秒后跳转主页
        window.decorView.postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, 15000)
    }
}