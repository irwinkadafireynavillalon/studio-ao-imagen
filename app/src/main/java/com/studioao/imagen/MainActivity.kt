package com.studioao.imagen

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studioao.imagen.ui.characters.CharacterScreen
import com.studioao.imagen.ui.characters.CharacterViewModel
import com.studioao.imagen.ui.chat.ChatScreen
import com.studioao.imagen.ui.chat.ChatViewModel
import com.studioao.imagen.ui.editor.EditorScreen
import com.studioao.imagen.ui.editor.EditorViewModel
import com.studioao.imagen.ui.navigation.AppScreen
import com.studioao.imagen.ui.projects.ProjectsScreen
import com.studioao.imagen.ui.projects.ProjectsViewModel
import com.studioao.imagen.ui.settings.SettingsScreen
import com.studioao.imagen.ui.settings.SettingsViewModel
import com.studioao.imagen.ui.theme.AccentGold
import com.studioao.imagen.ui.theme.PrimaryDark
import com.studioao.imagen.ui.theme.StudioAoTheme
import com.studioao.imagen.ui.theme.SurfaceDark
import com.studioao.imagen.ui.theme.TextPrimary
import com.studioao.imagen.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {

    private var onImagePickedCallback: ((android.graphics.Bitmap) -> Unit)? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            contentResolver.openInputStream(uri)?.use { stream ->
                val bitmap = BitmapFactory.decodeStream(stream)
                if (bitmap != null) {
                    onImagePickedCallback?.invoke(bitmap)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as StudioAoImagenApp

        setContent {
            StudioAoTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.CHAT) }
                var editorInitialImage by remember { mutableStateOf<String?>(null) }

                val chatViewModel: ChatViewModel = viewModel {
                    ChatViewModel(app.chatRepository, app.imageRepository, app.keyStorage)
                }
                val editorViewModel: EditorViewModel = viewModel {
                    EditorViewModel(app.projectRepository, app.imageRepository)
                }
                val characterViewModel: CharacterViewModel = viewModel {
                    CharacterViewModel(app.characterRepository)
                }
                val projectsViewModel: ProjectsViewModel = viewModel {
                    ProjectsViewModel(app.projectRepository)
                }
                val settingsViewModel: SettingsViewModel = viewModel {
                    SettingsViewModel(app.keyStorage, app.providerManager, app.modelDownloadManager)
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = PrimaryDark,
                    bottomBar = {
                        NavigationBar(
                            containerColor = SurfaceDark
                        ) {
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.CHAT,
                                onClick = { currentScreen = AppScreen.CHAT },
                                icon = { Icon(Icons.Default.ChatBubble, contentDescription = "Chat") },
                                label = { Text("Chat") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentGold,
                                    selectedTextColor = AccentGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.EDITOR,
                                onClick = { currentScreen = AppScreen.EDITOR },
                                icon = { Icon(Icons.Default.Layers, contentDescription = "Editor") },
                                label = { Text("Editor") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentGold,
                                    selectedTextColor = AccentGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.LIBRARY,
                                onClick = { currentScreen = AppScreen.LIBRARY },
                                icon = { Icon(Icons.Default.Face, contentDescription = "Vestuario") },
                                label = { Text("Personajes") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentGold,
                                    selectedTextColor = AccentGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.PROJECTS,
                                onClick = { currentScreen = AppScreen.PROJECTS },
                                icon = { Icon(Icons.Default.Folder, contentDescription = "Proyectos") },
                                label = { Text("Proyectos") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentGold,
                                    selectedTextColor = AccentGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.SETTINGS,
                                onClick = { currentScreen = AppScreen.SETTINGS },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Ajustes") },
                                label = { Text("Ajustes") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentGold,
                                    selectedTextColor = AccentGold,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                ) { innerPadding ->
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentScreen) {
                            AppScreen.CHAT -> ChatScreen(
                                viewModel = chatViewModel,
                                onOpenEditorWithImage = { imagePath ->
                                    editorInitialImage = imagePath
                                    currentScreen = AppScreen.EDITOR
                                },
                                onPickImage = {
                                    onImagePickedCallback = { bitmap ->
                                        chatViewModel.onBitmapAttached(bitmap)
                                    }
                                    pickImageLauncher.launch("image/*")
                                },
                                onNavigateToSettings = {
                                    currentScreen = AppScreen.SETTINGS
                                }
                            )
                            AppScreen.EDITOR -> EditorScreen(
                                viewModel = editorViewModel,
                                initialImagePath = editorInitialImage
                            )
                            AppScreen.LIBRARY -> CharacterScreen(
                                viewModel = characterViewModel,
                                onUsePromptInChat = { prompt ->
                                    chatViewModel.onInputTextChanged(prompt)
                                    currentScreen = AppScreen.CHAT
                                }
                            )
                            AppScreen.PROJECTS -> ProjectsScreen(
                                viewModel = projectsViewModel,
                                onOpenProject = { projectId ->
                                    currentScreen = AppScreen.EDITOR
                                }
                            )
                            AppScreen.SETTINGS -> SettingsScreen(
                                viewModel = settingsViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
