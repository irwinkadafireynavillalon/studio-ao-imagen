package com.studioao.imagen.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studioao.imagen.domain.model.AIProviderType
import com.studioao.imagen.ui.theme.*

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current

    var geminiInputKey by remember { mutableStateOf("") }
    var geminiKeyVisible by remember { mutableStateOf(false) }

    var fluxInputKey by remember { mutableStateOf("") }
    var fluxKeyVisible by remember { mutableStateOf(false) }

    var sdInputUrl by remember { mutableStateOf(state.sdServerUrl) }
    var llamaInputUrl by remember { mutableStateOf(state.llamaServerUrl) }

    // Sincronizar URLs iniciales
    LaunchedEffect(state.sdServerUrl) {
        if (sdInputUrl.isEmpty()) sdInputUrl = state.sdServerUrl
    }
    LaunchedEffect(state.llamaServerUrl) {
        if (llamaInputUrl.isEmpty()) llamaInputUrl = state.llamaServerUrl
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Ajustes de IA y Proveedores",
                color = AccentGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Claves cifradas en dispositivo (EncryptedSharedPreferences) con rotación automática",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        // ==========================================
        // SECCIÓN 1: Google Gemini (Imagen 3 / Vision)
        // ==========================================
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Google Gemini (Imagen 3)",
                            color = AccentGold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Origen activo: ${state.geminiKeySource}",
                        color = if (state.geminiKeys.isNotEmpty()) Color(0xFF81C784) else Color(0xFFFFB74D),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Campo de texto con ojito y botón de pegar
                    OutlinedTextField(
                        value = geminiInputKey,
                        onValueChange = { geminiInputKey = it },
                        label = { Text("API Key de Gemini", color = TextSecondary) },
                        placeholder = { Text("AIzaSy...", color = TextSecondary.copy(alpha = 0.5f)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (geminiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { geminiKeyVisible = !geminiKeyVisible }) {
                                    Icon(
                                        imageVector = if (geminiKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (geminiKeyVisible) "Ocultar" else "Mostrar",
                                        tint = AccentGold
                                    )
                                }
                                IconButton(onClick = {
                                    val clip = clipboardManager.getText()?.text
                                    if (!clip.isNullOrBlank()) {
                                        geminiInputKey = clip.trim()
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Pegar",
                                        tint = AccentGold
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SurfaceDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Botones: Guardar, Probar conexión y Borrar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (geminiInputKey.isNotBlank()) {
                                    viewModel.addApiKey(AIProviderType.GEMINI, geminiInputKey)
                                    geminiInputKey = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar", color = PrimaryDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.testGemini(geminiInputKey.ifBlank { null })
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold),
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (state.isTesting["GEMINI"] == true) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = AccentGold, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = AccentGold, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Probar", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                if (geminiInputKey.isNotEmpty()) {
                                    geminiInputKey = ""
                                } else {
                                    viewModel.clearApiKeys(AIProviderType.GEMINI)
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF5350)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Borrar", fontSize = 12.sp)
                        }
                    }

                    // Estado de la conexión
                    state.connectionStatus["GEMINI"]?.let { (ok, msg) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (ok) Color(0xFF4CAF50) else Color(0xFFEF5350),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = msg,
                                color = if (ok) Color(0xFF81C784) else Color(0xFFEF5350),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Lista de claves en rotación
                    if (state.geminiKeys.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Claves en rotación automática (${state.geminiKeys.size}):",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        state.geminiKeys.forEach { key ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .background(SurfaceDark, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = viewModel.maskKey(key),
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                IconButton(
                                    onClick = { viewModel.removeApiKey(AIProviderType.GEMINI, key) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Eliminar",
                                        tint = Color(0xFFEF5350),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // SECCIÓN 2: Flux API (fal.ai / Replicate / HF)
        // ==========================================
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Flux API (fal.ai / Replicate)",
                        color = AccentGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Origen activo: ${state.fluxKeySource}",
                        color = if (state.fluxKeys.isNotEmpty()) Color(0xFF81C784) else TextSecondary,
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = fluxInputKey,
                        onValueChange = { fluxInputKey = it },
                        label = { Text("API Key de Flux", color = TextSecondary) },
                        placeholder = { Text("Key ...", color = TextSecondary.copy(alpha = 0.5f)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (fluxKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { fluxKeyVisible = !fluxKeyVisible }) {
                                    Icon(
                                        imageVector = if (fluxKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (fluxKeyVisible) "Ocultar" else "Mostrar",
                                        tint = AccentGold
                                    )
                                }
                                IconButton(onClick = {
                                    val clip = clipboardManager.getText()?.text
                                    if (!clip.isNullOrBlank()) {
                                        fluxInputKey = clip.trim()
                                    }
                                }) {
                                    Icon(Icons.Default.ContentPaste, contentDescription = "Pegar", tint = AccentGold)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SurfaceDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (fluxInputKey.isNotBlank()) {
                                    viewModel.addApiKey(AIProviderType.FLUX, fluxInputKey)
                                    fluxInputKey = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar", color = PrimaryDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.testFlux(fluxInputKey.ifBlank { null })
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold),
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (state.isTesting["FLUX"] == true) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = AccentGold, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = AccentGold, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Probar", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                if (fluxInputKey.isNotEmpty()) {
                                    fluxInputKey = ""
                                } else {
                                    viewModel.clearApiKeys(AIProviderType.FLUX)
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF5350)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Borrar", fontSize = 12.sp)
                        }
                    }

                    state.connectionStatus["FLUX"]?.let { (ok, msg) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (ok) Color(0xFF4CAF50) else Color(0xFFEF5350),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = msg, color = if (ok) Color(0xFF81C784) else Color(0xFFEF5350), fontSize = 11.sp)
                        }
                    }

                    if (state.fluxKeys.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Claves en rotación (${state.fluxKeys.size}):",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        state.fluxKeys.forEach { key ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .background(SurfaceDark, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = viewModel.maskKey(key), color = TextPrimary, fontSize = 13.sp)
                                IconButton(
                                    onClick = { viewModel.removeApiKey(AIProviderType.FLUX, key) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // SECCIÓN 3: Servidor Stable Diffusion Local
        // ==========================================
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Servidor Stable Diffusion (Propio)",
                        color = AccentGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("WebUI / Automatic1111 / ComfyUI local en LAN", color = TextSecondary, fontSize = 11.sp)

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = sdInputUrl,
                        onValueChange = { sdInputUrl = it },
                        label = { Text("URL Servidor SD", color = TextSecondary) },
                        placeholder = { Text("http://127.0.0.1:7860", color = TextSecondary.copy(alpha = 0.5f)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val clip = clipboardManager.getText()?.text
                                if (!clip.isNullOrBlank()) {
                                    sdInputUrl = clip.trim()
                                }
                            }) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Pegar", tint = AccentGold)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SurfaceDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.updateSdServerUrl(sdInputUrl)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar", color = PrimaryDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.testSdServer(sdInputUrl.ifBlank { null })
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold),
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (state.isTesting["SD"] == true) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = AccentGold, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = AccentGold, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Probar", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.resetSdServerUrl()
                                sdInputUrl = "http://127.0.0.1:7860"
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF5350)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Borrar", fontSize = 12.sp)
                        }
                    }

                    state.connectionStatus["SD"]?.let { (ok, msg) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (ok) Color(0xFF4CAF50) else Color(0xFFEF5350),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = msg, color = if (ok) Color(0xFF81C784) else Color(0xFFEF5350), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // ==========================================
        // SECCIÓN 4: Servidor llama-server Gemma
        // ==========================================
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "llama-server Gemma (Orquestador)",
                        color = AccentGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Inferencia local en puerto 4250 para enriquecimiento de prompts", color = TextSecondary, fontSize = 11.sp)

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = llamaInputUrl,
                        onValueChange = { llamaInputUrl = it },
                        label = { Text("URL llama-server", color = TextSecondary) },
                        placeholder = { Text("http://127.0.0.1:4250", color = TextSecondary.copy(alpha = 0.5f)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val clip = clipboardManager.getText()?.text
                                if (!clip.isNullOrBlank()) {
                                    llamaInputUrl = clip.trim()
                                }
                            }) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Pegar", tint = AccentGold)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = SurfaceDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.updateLlamaServerUrl(llamaInputUrl)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = PrimaryDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar", color = PrimaryDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.testLlamaServer(llamaInputUrl.ifBlank { null })
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold),
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (state.isTesting["LLAMA"] == true) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = AccentGold, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = AccentGold, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Probar", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.resetLlamaServerUrl()
                                llamaInputUrl = "http://127.0.0.1:4250"
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF5350)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Borrar", fontSize = 12.sp)
                        }
                    }

                    state.connectionStatus["LLAMA"]?.let { (ok, msg) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (ok) Color(0xFF4CAF50) else Color(0xFFEF5350),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = msg, color = if (ok) Color(0xFF81C784) else Color(0xFFEF5350), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // ==========================================
        // SECCIÓN 5: Modelos Locales en Dispositivo
        // ==========================================
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Modelos Locales (Hugging Face / ONNX)",
                        color = AccentGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    state.availableModels.forEach { model ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(model.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "${model.sizeBytes / 1_000_000} MB • ${if (model.isDownloaded) "Instalado en dispositivo" else "Pendiente de descarga"}",
                                    color = if (model.isDownloaded) Color(0xFF81C784) else TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            if (model.isDownloaded) {
                                IconButton(onClick = { viewModel.deleteModel(model) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = Color(0xFFEF5350))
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
