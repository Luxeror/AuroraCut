package com.luxeron.auroracut.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.media3.common.util.UnstableApi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luxeron.auroracut.domain.media.VideoAsset
import com.luxeron.auroracut.feature.gallery.GalleryBrowserScreen
import com.luxeron.auroracut.feature.gallery.GalleryViewModel
import com.luxeron.auroracut.feature.player.VideoPlayerScreen
import com.luxeron.auroracut.ui.theme.AccentWorld
import com.luxeron.auroracut.ui.state.AuroraAction
import com.luxeron.auroracut.ui.state.AuroraDestination
import com.luxeron.auroracut.ui.state.AuroraReducer
import com.luxeron.auroracut.ui.state.AuroraUiState
import com.luxeron.auroracut.ui.theme.AuroraTheme

@UnstableApi
@Composable
fun AuroraRoot(
    initialMedia: List<Uri> = emptyList(),
    galleryViewModel: GalleryViewModel
) {
    var uiState by remember {
        mutableStateOf(AuroraUiState(selectedMedia = initialMedia.distinct()))
    }

    fun dispatch(action: AuroraAction) {
        uiState = AuroraReducer.reduce(uiState, action)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        dispatch(AuroraAction.AddMedia(uris))
    }

    BackHandler(enabled = uiState.playingVideo != null) {
        dispatch(AuroraAction.ClosePlayer)
    }

    AuroraTheme(world = uiState.world) {
        val activeVideo = uiState.playingVideo
        if (activeVideo != null) {
            VideoPlayerScreen(
                asset = activeVideo,
                onBack = { dispatch(AuroraAction.ClosePlayer) }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Black,
                bottomBar = {
                    NavigationBar(
                        containerColor = Color(0xFF080707),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp
                    ) {
                        AuroraDestination.entries.forEach { item ->
                            NavigationBarItem(
                                selected = uiState.destination == item,
                                onClick = { dispatch(AuroraAction.Navigate(item)) },
                                icon = {
                                    Text(
                                        text = item.glyph,
                                        fontSize = if (item == AuroraDestination.CREATE) 25.sp else 21.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                label = { Text(item.title, fontSize = 10.sp, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    unselectedIconColor = Color(0xFF827A79),
                                    unselectedTextColor = Color(0xFF827A79)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                when (uiState.destination) {
                    AuroraDestination.GALLERY -> GalleryBrowserScreen(
                        viewModel = galleryViewModel,
                        importedMediaCount = uiState.selectedMedia.size,
                        onImport = { importLauncher.launch(arrayOf("video/*", "image/*")) },
                        onPlay = { dispatch(AuroraAction.PlayVideo(it)) },
                        modifier = Modifier.padding(innerPadding)
                    )
                    AuroraDestination.PROJECTS -> ProjectsScreen(Modifier.padding(innerPadding))
                    AuroraDestination.CREATE -> CreateScreen(
                        selectedWorld = uiState.world,
                        onWorldSelected = { dispatch(AuroraAction.SelectWorld(it)) },
                        onImport = { importLauncher.launch(arrayOf("video/*", "image/*")) },
                        modifier = Modifier.padding(innerPadding)
                    )
                    AuroraDestination.TEMPLATES -> TemplatesScreen(Modifier.padding(innerPadding))
                    AuroraDestination.PROFILE -> ProfileScreen(uiState.world, Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
private fun ScreenFrame(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 20.dp)
            .padding(top = 22.dp, bottom = 12.dp),
        content = content
    )
}

@Composable
private fun BrandHeader(eyebrow: String, title: String, subtitle: String) {
    Text(
        text = eyebrow.uppercase(),
        color = MaterialTheme.colorScheme.secondary,
        fontSize = 10.sp,
        letterSpacing = 2.6.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(9.dp))
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(7.dp))
    Text(
        text = subtitle,
        color = Color(0xFFAAA2A1),
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
}

@Composable
private fun GalleryScreen(
    selectedMedia: List<Uri>,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenFrame(modifier) {
        BrandHeader(
            eyebrow = "AURORACUT  /  MOROK",
            title = "Твоя история\nобретает форму",
            subtitle = "Тёмная монтажная мастерская. Всё начинается с первого кадра."
        )
        Spacer(Modifier.height(26.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF100D0E),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    text = "МЕДИАБИБЛИОТЕКА",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (selectedMedia.isEmpty()) "Пока тихо в лесу…" else "Выбрано: ${selectedMedia.size}",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (selectedMedia.isEmpty()) {
                        "Добавь видео или изображения. Доступ предоставляется системным выбором файлов."
                    } else {
                        "Файлы выбраны в этой сессии. Каталог с превью и сортировкой появится в этапе галереи."
                    },
                    color = Color(0xFFAAA2A1),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onImport,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color(0xFFFFF3E6)
                    )
                ) {
                    Text("Выбрать медиа", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "ТРИ МИРА",
            color = Color(0xFF827A79),
            fontSize = 10.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        WorldPreviewRow()
    }
}

@Composable
private fun WorldPreviewRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple("ЯВЬ", Color(0xFFA8832E), "Жизнь"),
            Triple("НАВЬ", Color(0xFF536A7B), "Тени"),
            Triple("ПРАВЬ", Color(0xFFD4DDE0), "Свет")
        ).forEach { (name, tint, caption) ->
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF111010),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.6f))
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(name, color = tint, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Spacer(Modifier.height(3.dp))
                    Text(caption, color = Color(0xFFAAA2A1), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ProjectsScreen(modifier: Modifier = Modifier) {
    ScreenFrame(modifier) {
        BrandHeader("АРХИВ", "Проекты", "Рабочие монтажи и сохранённые истории.")
        Spacer(Modifier.height(24.dp))
        EmptyState(
            title = "Пока нет проектов",
            description = "Создание проекта, автосохранение и история команд войдут в следующие этапы редактора."
        )
    }
}

@Composable
private fun CreateScreen(
    selectedWorld: AccentWorld,
    onWorldSelected: (AccentWorld) -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenFrame(modifier) {
        BrandHeader("МАСТЕРСКАЯ", "Создать", "Выбери мир, в котором оживёт твой материал.")
        Spacer(Modifier.height(24.dp))
        AccentWorld.entries.forEach { world ->
            val selected = selectedWorld == world
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                onClick = { onWorldSelected(world) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) Color(0xFF171112) else Color(0xFF0C0B0B),
                border = BorderStroke(
                    if (selected) 1.5.dp else 1.dp,
                    Color(world.primaryHex).copy(alpha = if (selected) 1f else 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(12.dp).background(Color(world.primaryHex), CircleShape))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(world.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Text(world.subtitle, color = Color(0xFFAAA2A1), fontSize = 12.sp)
                    }
                    if (selected) {
                        Text("ВЫБРАНО", color = Color(world.highlightHex), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onImport,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Добавить исходные файлы", color = Color(0xFFFFF3E6), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TemplatesScreen(modifier: Modifier = Modifier) {
    ScreenFrame(modifier) {
        BrandHeader("БИБЛИОТЕКА", "Шаблоны", "Тематические монтажные миры AuroraCut.")
        Spacer(Modifier.height(22.dp))
        EmptyState(
            title = "Морок готовит свои узоры",
            description = "Каталог будет наполняться реальными шаблонами с монтажным ритмом, эффектами, титрами и проверенными лицензиями. Пустые карточки не выдаются за готовые шаблоны."
        )
    }
}

@Composable
private fun ProfileScreen(world: AccentWorld, modifier: Modifier = Modifier) {
    ScreenFrame(modifier) {
        BrandHeader("ПРОФИЛЬ", "AuroraCut", "Личная монтажная мастерская.")
        Spacer(Modifier.height(24.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF100D0E),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("ТЕКУЩИЙ МИР", color = Color(0xFFAAA2A1), fontSize = 10.sp, letterSpacing = 1.8.sp)
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "${world.title} · ${world.subtitle}",
                    color = Color(world.highlightHex),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color(0xFF282326))
                Spacer(Modifier.height(14.dp))
                Text("Версия 0.1.0 · Этап 0", color = Color(0xFFE8DCC4), fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
                Text("Без рекламы и водяных знаков.", color = Color(0xFFAAA2A1), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, description: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0D0B0C),
        border = BorderStroke(1.dp, Color(0xFF282326))
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("✧", color = MaterialTheme.colorScheme.secondary, fontSize = 26.sp)
            Spacer(Modifier.height(8.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text(description, color = Color(0xFFAAA2A1), fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}
