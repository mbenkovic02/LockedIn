package com.example.lockedin.ui.screens.exercises

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lockedin.data.model.CountType
import com.example.lockedin.data.model.Instrument
import com.example.lockedin.data.model.Part
import com.example.lockedin.viewmodel.ExerciseViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseCreateScreen(
    onBack: () -> Unit
) {
    val vm: ExerciseViewModel = viewModel()

    var name by remember { mutableStateOf("") }
    var part by remember { mutableStateOf(Part.CHEST) }
    var instrument by remember { mutableStateOf(Instrument.DUMBBELL) }
    var countType by remember { mutableStateOf(CountType.VOLUME_X_REPS) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New exercise") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }
            )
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
                value = name,
                onValueChange = { name = it; vm.clearError() },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth()
            )

            EnumDropdown(
                label = "Part",
                selected = part.label,
                options = Part.entries.filter { it != Part.ALL }.map { it.label },
                onSelect = { part = Part.fromLabel(it) }
            )

            EnumDropdown(
                label = "Instrument",
                selected = instrument.label,
                options = Instrument.entries.filter { it != Instrument.ALL }.map { it.label },
                onSelect = { instrument = Instrument.fromLabel(it) }
            )

            EnumDropdown(
                label = "Count type",
                selected = countType.label,
                options = CountType.entries.map { it.label },
                onSelect = { countType = CountType.fromLabel(it) }
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    vm.createExercise(
                        name = name,
                        part = part,
                        instrument = instrument,
                        countType = countType
                    ) { onBack() }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnumDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
