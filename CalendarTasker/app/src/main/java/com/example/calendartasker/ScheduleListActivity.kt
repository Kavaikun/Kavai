package com.example.calendartasker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton

class ScheduleListActivity : AppCompatActivity() {

    private val viewModel: TaskViewModel by viewModels()
    private lateinit var adapter: ScheduleAdapter
    private lateinit var recycler: RecyclerView
    private lateinit var emptyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule_list)

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        recycler = findViewById(R.id.schedulesRecycler)
        emptyText = findViewById(R.id.emptyText)

        adapter = ScheduleAdapter(
            onClick = { schedule -> openEditor(schedule.id) },
            onLongClick = { schedule -> confirmDelete(schedule) }
        )
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener { openEditor(0) }

        viewModel.schedules.observe(this) { schedules ->
            adapter.submitList(schedules)
            val empty = schedules.isEmpty()
            emptyText.visibility = if (empty) View.VISIBLE else View.GONE
            recycler.visibility = if (empty) View.GONE else View.VISIBLE
        }
    }

    private fun openEditor(scheduleId: Int) {
        startActivity(
            Intent(this, ScheduleEditActivity::class.java)
                .putExtra(ScheduleEditActivity.EXTRA_SCHEDULE_ID, scheduleId)
        )
    }

    private fun confirmDelete(schedule: Schedule) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Удалить график?")
            .setMessage("График «${schedule.name}» будет удалён с календаря.")
            .setPositiveButton("Удалить") { _, _ -> viewModel.deleteSchedule(schedule) }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
