package com.focuslock.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/** Full-screen lock: shows the countdown. Emergency exit needs a 3-second press. */
class LockActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    private val tick = object : Runnable {
        override fun run() {
            if (!TaskStore.isActive(this@LockActivity)) {
                finish()
                return
            }
            val left = TaskStore.activeEnd(this@LockActivity) - System.currentTimeMillis()
            findViewById<TextView>(R.id.lockTimer).text = TaskStore.fmt(left)
            handler.postDelayed(this, 1000L)
        }
    }

    private val exitRunnable = Runnable {
        TaskStore.clearActive(this)
        stopService(Intent(this, SessionService::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lock)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        findViewById<TextView>(R.id.lockTitle).text = TaskStore.activeName(this)
        findViewById<Button>(R.id.backBtn).setOnClickListener { finish() }
        findViewById<Button>(R.id.exitBtn).setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> handler.postDelayed(exitRunnable, 3000L)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> handler.removeCallbacks(exitRunnable)
            }
            true
        }
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onBackPressed() {
        // Back is ignored during a session.
    }
}
