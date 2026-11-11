package com.studioao.imagen.ui.characters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studioao.imagen.ui.theme.*

@Composable
fun CharacterScreen(
    viewModel: CharacterViewModel,
    onUsePromptInChat: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPrompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryDark)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Personajes y Vestuario", color = AccentGold, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            IconButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo Personaje", tint = AccentGold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Lista horizontal de personajes
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.characters) { char ->
                val isSelected = char.id == state.selectedCharacter?.id
                Surface(
                    color = if (isSelected) SurfaceDark else CardDark,
                    shape = RoundedCornerShape(12.dp),
                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, AccentGold) else null,
                    modifier = Modifier.clickable { viewModel.selectCharacter(char) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = AccentGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(char.name, color = TextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Detalle del personaje seleccionado y sus Presets de vestuario
        state.selectedCharacter?.let { char ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(char.name, color = AccentGold, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(char.basePrompt, color = TextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onUsePromptInChat(char.basePrompt) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGold)
                    ) {
                        Text("Usar en Chat IA", color = PrimaryDark)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Looks y Presets de Vestuario", color = TextPrimary, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.presets) { preset ->
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onUsePromptInChat("${char.basePrompt}, ${preset.fullPrompt}") }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(preset.name, color = AccentGold, fontSize = 14.sp)
                            Text(preset.fullPrompt, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Nuevo Personaje", color = AccentGold) },
            text = {
                Column {
                    TextField(value = newName, onValueChange = { newName = it }, label = { Text("Nombre") })
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(value = newPrompt, onValueChange = { newPrompt = it }, label = { Text("Prompt base de consistencia") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        viewModel.addCharacter(newName, newPrompt)
                        newName = ""
                        newPrompt = ""
                        showAddDialog = false
                    }
                }) {
                    Text("Guardar")
                }
            },
            containerColor = SurfaceDark
        )
    }
}
