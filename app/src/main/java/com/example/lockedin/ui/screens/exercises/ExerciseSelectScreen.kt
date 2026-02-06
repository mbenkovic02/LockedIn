package com.example.lockedin.ui.screens.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lockedin.data.model.Exercise
import com.example.lockedin.data.model.Instrument
import com.example.lockedin.data.model.Part
import com.example.lockedin.viewmodel.ExerciseViewModel
import com.google.accompanist.flowlayout.FlowRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSelectScreen(
    onBack: () -> Unit,
    onCreateNew: () -> Unit,
    onSelectExercise: (Exercise) -> Unit
) {
    val vm: ExerciseViewModel = viewModel()

    LaunchedEffect(Unit) { vm.startListening() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Exercise") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateNew) {
                Icon(Icons.Default.Add, contentDescription = "New")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (vm.errorMessage != null) {
                Text(vm.errorMessage!!, color = MaterialTheme.colorScheme.error)
            }

            OutlinedTextField(
                value = vm.search,
                onValueChange = { vm.search = it },
                label = { Text("Search") },
                modifier = Modifier.fillMaxWidth()
            )

            Text("Part", style = MaterialTheme.typography.titleMedium)
            ChipRow(
                items = Part.entries.map { it.label },
                selected = vm.selectedPart.label,
                onSelect = { label -> vm.selectedPart = Part.fromLabel(label) }
            )

            Text("Instrument", style = MaterialTheme.typography.titleMedium)
            ChipRow(
                items = Instrument.entries.map { it.label },
                selected = vm.selectedInstrument.label,
                onSelect = { label -> vm.selectedInstrument = Instrument.fromLabel(label) }
            )

            val list = vm.filtered()

            if (list.isEmpty()) {
                Text("No exercises. Tap + to create.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(list, key = { it.id }) { ex ->
                        ExerciseCard(
                            exercise = ex,
                            onSelect = { onSelectExercise(ex) },
                            onDelete = { vm.deleteExercise(ex.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipRow(
    items: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    FlowRow(
        mainAxisSpacing = 8.dp,
        crossAxisSpacing = 8.dp
    ) {
        items.forEach { label ->
            FilterChip(
                selected = label.equals(selected, true),
                onClick = { onSelect(label) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelect() }
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${exercise.part} / ${exercise.instrument} / ${exercise.countType}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
            }
        }
    }
}
