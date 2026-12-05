package com.emypedia.spelltracker

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.view.*
import android.widget.*
import kotlin.math.ceil

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: View? = null
    private val timers = mutableMapOf<String, CountDownTimer>()
    private val ends = mutableMapOf<String, Long>()
    private val timerLabels = mutableMapOf<String, TextView>()
    private lateinit var activeBox: LinearLayout
    private var minimized = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DETECTED) {
            val name = intent.getStringExtra("spellName")
            SpellCatalog.all.firstOrNull { it.name.equals(name, true) }?.let { if (!timers.containsKey(it.name)) startTimer(it) }
        }
        return START_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        createNotification()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showOverlay()
    }

    private fun createNotification() {
        val channel = "spell_tracker_overlay"
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, "Spell Tracker", NotificationManager.IMPORTANCE_LOW))
        val n = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel) else Notification.Builder(this)
        startForeground(7, n.setContentTitle("MLBB Spell Tracker").setContentText("Floating cooldown overlay aktif")
            .setSmallIcon(android.R.drawable.ic_media_play).build())
    }

    private fun showOverlay() {
        val root = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(10,10,10,10); setBackgroundColor(Color.argb(225,20,22,34)) }
        val header = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply { text="SPELL TRACKER"; textSize=13f; setTextColor(Color.WHITE); setPadding(5,8,12,8) }
        val grid = GridLayout(this).apply { columnCount=3 }
        val fold = Button(this).apply { text="—"; textSize=10f; setOnClickListener { minimized = !minimized; grid.visibility=if(minimized) View.GONE else View.VISIBLE; activeBox.visibility=if(minimized) View.GONE else View.VISIBLE } }
        val close = Button(this).apply { text="×"; textSize=10f; setOnClickListener { stopSelf() } }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f)); header.addView(fold); header.addView(close)
        root.addView(header)
        SpellCatalog.all.forEach { spell ->
            val b = Button(this).apply { text="${spell.symbol}\n${spell.name}"; textSize=10f; isAllCaps=false; setOnClickListener { startTimer(spell) } }
            grid.addView(b, ViewGroup.LayoutParams(150, 105))
        }
        root.addView(grid)
        val activeTitle = TextView(this).apply { text="ACTIVE TIMERS (MAX 5)"; textSize=11f; setTextColor(Color.WHITE); setPadding(5,12,5,5) }
        root.addView(activeTitle)
        activeBox = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        root.addView(activeBox)
        panel = root
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.END; x=20; y=140 }
        header.setOnTouchListener(object : View.OnTouchListener {
            var sx=0f; var sy=0f; var px=0; var py=0
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when(e.action) { MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; px=params.x; py=params.y; return true }
                    MotionEvent.ACTION_MOVE -> { params.x=px-(e.rawX-sx).toInt(); params.y=py+(e.rawY-sy).toInt(); wm.updateViewLayout(root,params); return true } }
                return false
            }
        })
        wm.addView(root, params)
    }

    private fun startTimer(spell: Spell) {
        if (timers.containsKey(spell.name)) { timers.remove(spell.name)?.cancel(); ends.remove(spell.name); timerLabels.remove(spell.name); refreshActive(); return }
        if (timers.size >= 5) { Toast.makeText(this, "Maksimal 5 timer aktif. Hapus salah satu dulu.", Toast.LENGTH_SHORT).show(); return }
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val talent = prefs.getBoolean("talent", false)
        val reduction = prefs.getInt("reduction", 15).coerceIn(0,80)
        val seconds = if (talent) ceil(spell.cooldown * (100 - reduction) / 100.0).toInt() else spell.cooldown
        ends[spell.name] = System.currentTimeMillis() + seconds * 1000L
        refreshActive()
        val timer = object : CountDownTimer(seconds * 1000L, 250L) {
            override fun onTick(ms: Long) { timerLabels[spell.name]?.text = "${spell.name}: ${ceil(ms/1000.0).toInt()}s" }
            override fun onFinish() { timers.remove(spell.name); ends.remove(spell.name); timerLabels.remove(spell.name); refreshActive(); Toast.makeText(this@OverlayService, "${spell.name} siap!", Toast.LENGTH_SHORT).show() }
        }
        timers[spell.name] = timer; timer.start()
    }

    private fun refreshActive() {
        if (!::activeBox.isInitialized) return
        activeBox.removeAllViews(); timerLabels.clear()
        ends.keys.toList().forEach { name ->
            val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
            val label = TextView(this).apply { setTextColor(Color.WHITE); textSize=12f; text="$name: ${ceil(((ends[name] ?: 0L)-System.currentTimeMillis()).coerceAtLeast(0)/1000.0).toInt()}s" }
            timerLabels[name]=label
            val reset = Button(this).apply { text="×"; setOnClickListener { timers.remove(name)?.cancel(); ends.remove(name); timerLabels.remove(name); refreshActive() } }
            row.addView(label, LinearLayout.LayoutParams(0,-2,1f)); row.addView(reset)
            activeBox.addView(row)
        }
    }

    override fun onDestroy() { timers.values.forEach { it.cancel() }; timers.clear(); if (panel != null) wm.removeView(panel); panel=null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object { const val ACTION_DETECTED = "com.emypedia.spelltracker.SPELL_DETECTED" }
}
