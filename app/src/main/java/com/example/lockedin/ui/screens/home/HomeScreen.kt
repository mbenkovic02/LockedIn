package com.example.lockedin.ui.screens.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.lockedin.notifications.WorkoutReminderWorker
import com.example.lockedin.viewmodel.WorkoutViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    workoutVm: WorkoutViewModel,
    onLogout: () -> Unit,
    onAddExercise: () -> Unit
) {
    LaunchedEffect(Unit) { workoutVm.startListening() }

    val context = LocalContext.current

    var showDatePicker by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }

    // super-simple inputs
    var reminderHourText by remember { mutableStateOf("") }
    var reminderMinuteText by remember { mutableStateOf("") }


    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* ok i ako odbije */ }
    )

    fun scheduleReminder(hour: Int, minute: Int) {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1) // ako je prošlo danas → sutra
        }

        val delayMs = target.timeInMillis - now.timeInMillis

        val req = OneTimeWorkRequestBuilder<WorkoutReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "workout_reminder",
            ExistingWorkPolicy.REPLACE,
            req
        )
    }

    fun clampToRange(value: Int, min: Int, max: Int): Int {
        if (value < min) return min
        if (value > max) return max
        return value
    }

    val headerFormatter = remember { DateTimeFormatter.ofPattern("MMMM d, yyyy") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("LockedIn") },
                actions = {
                    TextButton(onClick = {
                        // default values: current time + 5 min
                        val now = Calendar.getInstance()
                        reminderHourText = now.get(Calendar.HOUR_OF_DAY).toString()
                        reminderMinuteText = (now.get(Calendar.MINUTE) + 5).toString()
                        showReminderDialog = true
                    }) {
                        Text("Set reminder")
                    }
                    TextButton(onClick = onLogout) {
                        Text("Logout")
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onAddExercise,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Add exercise +")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    workoutVm.selectedDate.format(headerFormatter),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pick date")
                }

                TextButton(onClick = { workoutVm.setToday() }) {
                    Text("Today")
                }
            }

            Spacer(Modifier.height(12.dp))

            StatsCard(
                totalVolume = workoutVm.stats.totalVolume,
                exercises = workoutVm.stats.exercises,
                sets = workoutVm.stats.sets,
                reps = workoutVm.stats.reps
            )

            Spacer(Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                workoutVm.uiItems.forEach { ui ->
                    ExerciseBlock(
                        name = ui.item.name,
                        subtitle = "${ui.item.part} / ${ui.item.equipment}",
                        volume = ui.volume,
                        setCount = ui.setCount,
                        sets = ui.sets.mapIndexed { index, s -> index to s },
                        onAddSet = { w, r -> workoutVm.addSet(ui.item.id, w, r) },
                        onUpdateSet = { setId, w, r -> workoutVm.updateSet(ui.item.id, setId, w, r) },
                        onDeleteSet = { setId -> workoutVm.deleteSet(ui.item.id, setId) },

                        // ✅ NOVO: brisanje cijele vježbe
                        onDeleteExercise = { workoutVm.deleteWorkoutItem(ui.item.id) }
                    )
                    Divider(Modifier.padding(vertical = 8.dp))
                }

                if (workoutVm.uiItems.isEmpty()) {
                    Text(
                        "No exercises for this day yet.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    // Date picker
    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = workoutVm.selectedDate
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ms = state.selectedDateMillis
                        if (ms != null) {
                            val date = Instant.ofEpochMilli(ms)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            workoutVm.setDate(date)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    // SUPER SIMPLE reminder dialog: hour + minute inputs
    if (showReminderDialog) {
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Workout reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter time (24h):")

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = reminderHourText,
                            onValueChange = { reminderHourText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Hour") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reminderMinuteText,
                            onValueChange = { reminderMinuteText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Minute") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        "Example: 20 : 30",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (Build.VERSION.SDK_INT >= 33) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }

                    val h = reminderHourText.toIntOrNull() ?: 0
                    val m = reminderMinuteText.toIntOrNull() ?: 0

                    val hour = clampToRange(h, 0, 23)
                    val minute = clampToRange(m, 0, 59)

                    scheduleReminder(hour, minute)
                    showReminderDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatsCard(
    totalVolume: Double,
    exercises: Int,
    sets: Int,
    reps: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("TOTAL VOLUMES", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))

            Text(
                "${totalVolume.toInt()} kg",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatMini(label = "EXERCISES", value = exercises.toString())
                StatMini(label = "SETS", value = sets.toString())
                StatMini(label = "REPS", value = reps.toString())
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ExerciseBlock(
    name: String,
    subtitle: String,
    volume: Double,
    setCount: Int,
    sets: List<Pair<Int, com.example.lockedin.data.model.WorkoutSet>>,
    onAddSet: (Double, Int) -> Unit,
    onUpdateSet: (String, Double, Int) -> Unit,
    onDeleteSet: (String) -> Unit,
    onDeleteExercise: () -> Unit
) {
    var showAddSet by remember { mutableStateOf(false) }

    var showEditSet by remember { mutableStateOf(false) }
    var editSetId by remember { mutableStateOf("") }
    var editWeight by remember { mutableStateOf("") }
    var editReps by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }

        Column(horizontalAlignment = Alignment.End) {
            Text("${volume.toInt()} kg", fontWeight = FontWeight.SemiBold)
            Text("$setCount Set", style = MaterialTheme.typography.bodySmall)
        }

        // ✅ NOVO: delete cijele vježbe
        IconButton(onClick = onDeleteExercise) {
            Icon(Icons.Default.Delete, contentDescription = "Delete exercise")
        }
    }

    Spacer(Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sets.forEach { (index, s) ->
            SetRow(
                index = index + 1,
                text = "${formatWeight(s.weight)}kg×${s.reps}",
                onEdit = {
                    editSetId = s.id
                    editWeight = formatWeight(s.weight)
                    editReps = s.reps.toString()
                    showEditSet = true
                },
                onDelete = { onDeleteSet(s.id) }
            )
        }

        TextButton(onClick = { showAddSet = true }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add set")
        }
    }

    if (showAddSet) {
        AddSetDialog(
            onDismiss = { showAddSet = false },
            onAdd = { w, r ->
                onAddSet(w, r)
                showAddSet = false
            }
        )
    }

    if (showEditSet) {
        EditSetDialog(
            weightText = editWeight,
            repsText = editReps,
            onWeightChange = { editWeight = it },
            onRepsChange = { editReps = it },
            onDismiss = { showEditSet = false },
            onSave = {
                val w = editWeight.replace(',', '.').toDoubleOrNull() ?: 0.0
                val r = editReps.toIntOrNull() ?: 0
                onUpdateSet(editSetId, w, r)
                showEditSet = false
            }
        )
    }
}

@Composable
private fun SetRow(
    index: Int,
    text: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            index.toString(),
            modifier = Modifier.width(24.dp),
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.SemiBold
        )

        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Edit set")
        }

        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete set")
        }
    }
}

@Composable
private fun AddSetDialog(
    onDismiss: () -> Unit,
    onAdd: (Double, Int) -> Unit
) {
    var weightText by remember { mutableStateOf("") }
    var repsText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add set") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it },
                    label = { Text("Reps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val w = weightText.replace(',', '.').toDoubleOrNull() ?: 0.0
                val r = repsText.toIntOrNull() ?: 0
                onAdd(w, r)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditSetDialog(
    weightText: String,
    repsText: String,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit set") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = onWeightChange,
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = onRepsChange,
                    label = { Text("Reps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun formatWeight(w: Double): String {
    return if (w % 1.0 == 0.0) w.toInt().toString() else String.format("%.1f", w)
}
