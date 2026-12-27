package com.example.todo

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val DONE = "com.example.todo.DONE"
private const val CLEAR = "com.example.todo.CLEAR"
private const val ID = "task_id"
private const val ADDED = "com.example.todo.ADDED"

class TodoWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = background { render(c) }

    override fun onReceive(c: Context, intent: Intent) {
        when (intent.action) {
            // Completing: show a tick and strike-through, then remove.
            DONE -> background {
                val id = intent.getLongExtra(ID, -1)
                finishing.add(id)
                render(c)
                delay(600)
                TaskStore.complete(c, id)
                finishing.remove(id)
                if (TaskStore.load(c).isEmpty()) {
                    render(c, message = "🎉 All done!")
                    delay(2500)
                }
                render(c)
            }
            // Adding: scroll to the new task and highlight it briefly.
            ADDED -> background {
                render(c, highlight = true)
                delay(1500)
                render(c)
            }
            CLEAR -> background {
                TaskStore.clear(c)
                render(c, message = "✨ All cleared")
                delay(1500)
                render(c)
            }
            else -> super.onReceive(c, intent)
        }
    }

    private fun background(block: suspend () -> Unit) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { block() } finally { result.finish() }
        }
    }

    companion object {
        private val lock = Mutex()
        private val finishing = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()

        fun taskAdded(c: Context) =
            c.sendBroadcast(Intent(c, TodoWidget::class.java).setAction(ADDED))

        /** Redraws every instance. The lock stops an older list replacing a newer one. */
        suspend fun render(
            c: Context,
            highlight: Boolean = false,
            message: String = "All caught up!"
        ) = lock.withLock {
            val manager = AppWidgetManager.getInstance(c)
            val ids = manager.getAppWidgetIds(ComponentName(c, TodoWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, build(c, TaskStore.load(c), highlight, message))
        }

        private fun build(c: Context, tasks: List<Task>, highlight: Boolean, message: String): RemoteViews {
            val views = RemoteViews(c.packageName, R.layout.widget)
            views.setTextViewText(R.id.count, "${tasks.size} remaining")

            views.setTextViewText(R.id.empty, message)

            val items = RemoteViews.RemoteCollectionItems.Builder()
                .setHasStableIds(true)
                .setViewTypeCount(1)
            tasks.forEach { task ->
                val row = RemoteViews(c.packageName, R.layout.row)
                row.setTextViewText(R.id.title, task.title)
                // Set both states every time, because rows are recycled.
                val done = task.id in finishing
                val fresh = highlight && task.id == tasks.last().id
                row.setImageViewResource(R.id.check, if (done) R.drawable.ic_check else R.drawable.ic_circle)
                row.setInt(R.id.title, "setPaintFlags", android.graphics.Paint.ANTI_ALIAS_FLAG or
                    (if (done) android.graphics.Paint.STRIKE_THRU_TEXT_FLAG else 0))
                row.setTextColor(R.id.title, c.getColor(when {
                    done -> android.R.color.system_neutral2_400
                    fresh -> android.R.color.system_accent1_200
                    else -> android.R.color.system_neutral1_50
                }))
                row.setContentDescription(R.id.check, "Complete ${task.title}")
                row.setOnClickFillInIntent(R.id.check, Intent().putExtra(ID, task.id))
                items.addItem(task.id, row)
            }
            views.setRemoteAdapter(R.id.list, items.build())
            views.setEmptyView(R.id.list, R.id.empty)
            if (highlight && tasks.isNotEmpty()) views.setScrollPosition(R.id.list, tasks.lastIndex)

            // The template must be mutable so each row can add its task id.
            views.setPendingIntentTemplate(R.id.list, broadcast(c, DONE, PendingIntent.FLAG_MUTABLE))
            views.setOnClickPendingIntent(R.id.clear, broadcast(c, CLEAR, PendingIntent.FLAG_IMMUTABLE))
            views.setOnClickPendingIntent(R.id.add, PendingIntent.getActivity(
                c, 0,
                Intent(c, AddActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE
            ))
            return views
        }

        private fun broadcast(c: Context, action: String, mutability: Int) =
            PendingIntent.getBroadcast(
                c, 0, Intent(c, TodoWidget::class.java).setAction(action),
                mutability or PendingIntent.FLAG_UPDATE_CURRENT
            )
    }
}
