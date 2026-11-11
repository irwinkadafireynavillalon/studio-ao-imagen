package com.studioao.imagen.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.domain.model.QualityProfile
import com.studioao.imagen.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsState()
    var newGeminiKey by remember { mutableStateOf("") }
    var newFluxKey by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Ajustes y Proveedores Multi-IA", color = AccentGold, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text("Gestión de claves cifradas, respaldo automático y modelos locales", color = TextSecondary, fontSize = 12.sp)
        }

        // Proveedor: Gemini Imagen
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Google Gemini (Imagen 3 / Vision)", color = AccentGold, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextField(
                            value = newGeminiKey,
                            onValueChange = { newGeminiKey = it },
                            placeholder = { Text("Pegar nueva API Key...", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = {
                            if (newGeminiKey.isNotBlank()) {
                                viewModel.addApiKey(AIProviderType.GEMINI, newGeminiKey)
                                newGeminiKey = ""
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Agregar", tint = AccentGold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Claves en rotación (${state.geminiKeys.size}):", color = TextSecondary, fontSize = 12.sp)
                    state.geminiKeys.forEach { key ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("••••" + key.takeLast(6), color = TextPrimary, fontSize = 12.sp)
                            IconButton(onClick = { viewModel.removeApiKey(AIProviderType.GEMINI, key) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = androidx.compose.ui.graphics.Color(0xFFEF5350))
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.testConnection(AIProviderType.GEMINI) },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Probar Conexión Gemini", color = AccentGold)
                    }

                    state.connectionStatus[AIProviderType.GEMINI]?.let { (ok, msg) ->
                        Text(msg, color = if (ok) androidx.compose.ui.graphics.Color(0xFF4CAF50) else androidx.compose.ui.graphics.Color(0xFFEF5350), fontSize = 11.sp)
                    }
                }
            }
        }

        // Proveedor: Flux API
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Flux API (fal.ai / Replicate / HF)", color = AccentGold, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextField(
                            value = newFluxKey,
                            onValueChange = { newFluxKey = it },
                            placeholder = { Text("Pegar clave Flux...", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true
                        )
                        IconButton(onClick = {
                            if (newFluxKey.isNotBlank()) {
                                viewModel.addApiKey(AIProviderType.FLUX, newFluxKey)
                                newFluxKey = ""
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Agregar", tint = AccentGold)
                        }
                    }
                }
            }
        }

        // Servidores Locales / Propios
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Servidores Propios y Locales", color = AccentGold, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = state.sdServerUrl,
                        onValueChange = { viewModel.updateSdServerUrl(it) },
                        label = { Text("URL Servidor Stable Diffusion") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextField(
                        value = state.llamaServerUrl,
                        onValueChange = { viewModel.updateLlamaServerUrl(it) },
                        label = { Text("URL llama-server (Gemma Orquestador)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        }

        // Gestor de Modelos Locales en el Dispositivo
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Gestor de Modelos Locales (Hugging Face)", color = AccentGold, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))

                    state.availableModels.forEach { model ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(model.name, color = TextPrimary, fontSize = 13.sp)
                                Text("${model.sizeBytes / 1_000_000} MB • ${if (model.isDownloaded) "Instalado" else "No descargado"}", color = TextSecondary, fontSize = 11.sp)
                            }
                            if (model.isDownloaded) {
                                IconButton(onClick = { viewModel.deleteModel(model) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = androidx.compose.ui.graphics.Color(0xFFEF5350))
                                }
                            } else {
                                IconButton(onClick = { viewModel.downloadModel(model) }) {
                                    Icon(Icons.Default.Download, contentDescription = "Descargar", tint = AccentGold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
