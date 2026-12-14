package com.focuslock.app

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.util.Calendar

private val DEFAULT_ALLOWED = setOf(
    "com.openai.chatgpt",
    "com.google.android.apps.bard",
    "com.anthropic.claude"
)

class MainActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private var inForm = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        container = findViewById(R.id.container)
        Notifications.ensure(this)
        if (Build.VERSION.SDK_INT >= 33) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        showTasks()
    }

    override fun onResume() {
        super.onResume()
        if (!inForm) showTasks()
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun add(v: View) {
        container.addView(v, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) })
    }

    private fun text(s: String, size: Float = 16f, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(0xFF111827.toInt())
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun button(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            setOnClickListener { onClick() }
        }

    private fun accessibilityOn(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return enabled.contains("$packageName/.FocusAccessibilityService") ||
            enabled.contains("$packageName/$packageName.FocusAccessibilityService")
    }

    private fun showTasks() {
        inForm = false
        container.removeAllViews()
        add(text("FocusLock", 24f, true))
        if (accessibilityOn()) {
            add(text("App lock is on."))
        } else {
            add(text("Turn on app lock so other apps are blocked during a session.", 14f))
            add(button("Turn on app lock") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        }
        add(button("New task") { showForm(null) })

        val tasks = TaskStore.loadTasks(this)
        if (tasks.isEmpty()) add(text("No tasks yet. Tap New task to add one."))
        tasks.forEach { t ->
            add(text(t.name, 18f, true))
            add(text("%02d:%02d · %d min · %d apps".format(t.hour, t.minute, t.minutes, t.apps.size), 14f))
            add(button("Edit") { showForm(t) })
            add(button("Delete") {
                cancelAlarm(t.id)
                TaskStore.saveTasks(this, tasks.filter { it.id != t.id })
                showTasks()
            })
        }
    }

    private fun showForm(task: Task?) {
        inForm = true
        container.removeAllViews()
        add(text(if (task == null) "New task" else "Edit task", 22f, true))

        val name = EditText(this).apply {
            hint = "Task name"
            setText(task?.name ?: "")
        }
        val time = EditText(this).apply {
            hint = "Start time HH:mm"
            setText(task?.let { "%02d:%02d".format(it.hour, it.minute) } ?: "19:00")
        }
        val mins = EditText(this).apply {
            hint = "Length in minutes"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText((task?.minutes ?: 60).toString())
        }
        add(name); add(time); add(mins)

        add(text("Allowed apps during focus", 16f, true))
        val selected = (task?.apps ?: DEFAULT_ALLOWED).toMutableSet()
        val checks = mutableMapOf<String, CheckBox>()
        allLaunchableApps().forEach { (pkg, label) ->
            val cb = CheckBox(this).apply {
                text = label
                isChecked = pkg in selected
            }
            checks[pkg] = cb
            add(cb)
        }

        add(button("Save") {
            val parts = time.text.toString().split(":")
            val h = parts.getOrNull(0)?.toIntOrNull()
            val m = parts.getOrNull(1)?.toIntOrNull()
            val len = mins.text.toString().toIntOrNull()
            val chosen = checks.filterValues { it.isChecked }.keys
            if (name.text.isBlank() || h == null || m == null || h !in 0..23 ||
                m !in 0..59 || len == null || len <= 0 || chosen.isEmpty()) {
                Toast.makeText(this, "Check the name, time, length and allowed apps.", Toast.LENGTH_SHORT).show()
                return@button
            }
            val t = Task(task?.id ?: nextId(), name.text.toString().trim(), h, m, len, chosen.toSet())
            TaskStore.saveTasks(this, TaskStore.loadTasks(this).filter { it.id != t.id } + t)
            scheduleAlarm(t)
            Toast.makeText(this, "Task saved.", Toast.LENGTH_SHORT).show()
            showTasks()
        })
        add(button("Cancel") { showTasks() })
    }

    private fun nextId(): Int = (TaskStore.loadTasks(this).maxOfOrNull { it.id } ?: 0) + 1

    private fun allLaunchableApps(): List<Pair<String, String>> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    private fun alarmIntent(id: Int): PendingIntent = PendingIntent.getBroadcast(
        this, id,
        Intent(this, SessionAlarmReceiver::class.java).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun scheduleAlarm(t: Task) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, t.hour)
            set(Calendar.MINUTE, t.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
        val am = getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(t.id)
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }

    private fun cancelAlarm(id: Int) {
        getSystemService(AlarmManager::class.java).cancel(alarmIntent(id))
    }
}
