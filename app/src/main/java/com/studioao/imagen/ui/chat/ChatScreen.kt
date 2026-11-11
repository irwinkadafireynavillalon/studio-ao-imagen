package com.studioao.imagen.ui.chat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studioao.imagen.domain.model.ChatMessage
import com.studioao.imagen.domain.model.MessageType
import com.studioao.imagen.domain.model.Sender
import com.studioao.imagen.ui.theme.*
import java.io.File

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onOpenEditorWithImage: (String) -> Unit,
    onPickImage: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.checkKeyStatus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryDark)
    ) {
        // Encabezado de Estado y Proveedor
        Surface(
            color = SurfaceDark,
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AccentGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Studio AO Imagen • Multi-IA",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                if (state.isGenerating) {
                    IconButton(onClick = { viewModel.cancelGeneration() }) {
                        Icon(Icons.Default.Close, contentDescription = "Cancelar", tint = AccentGold)
                    }
                }
            }
        }

        // Aviso cuando no hay API key de Gemini configurada
        if (!state.hasGeminiKey) {
            Surface(
                color = Color(0xFF2D1B00),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB74D)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Aviso",
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sin API key de Gemini",
                            color = Color(0xFFFFE0B2),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Configura tu key en Ajustes para generar imágenes con IA sin recompilar.",
                            color = Color(0xFFFFCC80),
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = onNavigateToSettings,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Ajustes", color = PrimaryDark, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }

        // Historial de Mensajes
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            reverseLayout = false
        ) {
            items(state.messages) { message ->
                MessageBubble(
                    message = message,
                    onImageClick = { viewModel.openImageMenu(message) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (state.isGenerating) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = AccentGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = state.progressMessage, color = TextSecondary, fontSize = 13.sp)
                    }
                }
            }
        }

        // Miniatura de imagen adjunta si existe
        if (state.attachedBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = state.attachedBitmap!!.asImageBitmap(),
                    contentDescription = "Adjunto",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, AccentGold, RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Foto lista para transformar", color = AccentGold, fontSize = 12.sp)
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.onBitmapAttached(null) }) {
                    Icon(Icons.Default.Close, contentDescription = "Quitar foto", tint = TextSecondary)
                }
            }
        }

        // Chips de acciones rápidas
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val chips = listOf("✨ Crear", "✏️ Editar", "👗 Vestuario", "🔍 Mejorar calidad", "✂️ Quitar fondo")
            items(chips) { chip ->
                val label = chip.substringAfter(" ")
                Surface(
                    color = CardDark,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { viewModel.applyQuickChip(label) }
                ) {
                    Text(
                        text = chip,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Barra inferior: campo de texto, botón adjuntar, botón enviar
        Surface(
            color = SurfaceDark,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPickImage) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Adjuntar Foto", tint = AccentGold)
                }

                TextField(
                    value = state.inputText,
                    onValueChange = { viewModel.onInputTextChanged(it) },
                    placeholder = { Text("Escribe lo que imaginas o cómo editar...", color = TextSecondary.copy(alpha = 0.6f)) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CardDark,
                        unfocusedContainerColor = CardDark,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(20.dp),
                    maxLines = 4
                )

                IconButton(
                    onClick = { viewModel.sendMessage() },
                    enabled = !state.isGenerating && (state.inputText.isNotBlank() || state.attachedBitmap != null)
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Enviar",
                        tint = if (!state.isGenerating && (state.inputText.isNotBlank() || state.attachedBitmap != null)) AccentGold else TextSecondary.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }

    // Modal / Menú contextual de Imagen
    if (state.selectedImageMessage != null) {
        val msg = state.selectedImageMessage!!
        AlertDialog(
            onDismissRequest = { viewModel.closeImageMenu() },
            title = { Text("Opciones de Imagen", color = AccentGold) },
            text = {
                Column {
                    TextButton(onClick = {
                        viewModel.closeImageMenu()
                        if (msg.imageUri != null) onOpenEditorWithImage(msg.imageUri)
                    }) {
                        Text("🎨 Abrir en el Editor de Capas", color = TextPrimary)
                    }
                    TextButton(onClick = {
                        viewModel.closeImageMenu()
                        viewModel.onInputTextChanged(msg.prompt)
                        viewModel.sendMessage()
                    }) {
                        Text("🔄 Regenerar", color = TextPrimary)
                    }
                    TextButton(onClick = {
                        viewModel.closeImageMenu()
                        viewModel.onInputTextChanged("${msg.prompt}, variación artística detallada")
                        viewModel.sendMessage()
                    }) {
                        Text("🎭 Crear Variaciones", color = TextPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeImageMenu() }) {
                    Text("Cerrar", color = AccentGold)
                }
            },
            containerColor = SurfaceDark
        )
    }
}

@Composable
fun MessageBubble(message: ChatMessage, onImageClick: () -> Unit) {
    val isUser = message.sender == Sender.USER
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val bg = if (isUser) Color(0xFF3C2268) else CardDark
    val shape = if (isUser) {
        RoundedCornerShape(16.dp, 16.dp, 2.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 2.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = bg,
            shape = shape,
            border = if (!isUser) androidx.compose.foundation.BorderStroke(1.dp, AccentGold.copy(alpha = 0.2f)) else null,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!isUser && message.providerUsed.isNotEmpty()) {
                    Text(
                        text = "• ${message.providerUsed}",
                        color = AccentGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (message.text.isNotEmpty()) {
                    Text(
                        text = message.text,
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                }

                if (message.imageUri != null) {
                    val file = File(message.imageUri)
                    if (file.exists()) {
                        val bitmap = remember(message.imageUri) { BitmapFactory.decodeFile(file.absolutePath) }
                        if (bitmap != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Resultado IA",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onImageClick() },
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Toca para abrir opciones / editor",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
