import os

# NoteChain v2.2 - Tam Kapsamlı Güncelleme
# Özellikler: Arşiv, AutoSave, Encryption Altyapısı, UI Düzeltmeleri

kotlin_code = """package com.notechain

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

// --- VERİ MODELİ ---
data class Note(
    val id: String = UUID.randomUUID().toString(),
    var title: String = "",
    var content: String = "",
    var date: String = "",
    var colorHex: Long = 0xFFFFF59D,
    var isPinned: Boolean = false,
    var isArchived: Boolean = false, // Arşiv Özelliği
    var pinCode: String = "",
    var timestamp: Long = System.currentTimeMillis()
)

// --- YEREL DEPOLAMA & AYARLAR ---
class LocalStorage(context: Context) {
    private val prefs = context.getSharedPreferences("NoteChainDB", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getNotes(): List<Note> {
        val json = prefs.getString("notes", null) ?: return emptyList()
        val type = object : TypeToken<List<Note>>() {}.type
        return gson.fromJson(json, type)
    }

    fun saveNotes(notes: List<Note>) {
        prefs.edit().putString("notes", gson.toJson(notes)).apply()
    }
    
    // Sync Ayarı
    fun setSyncEnabled(enabled: Boolean) = prefs.edit().putBoolean("auto_sync", enabled).apply()
    fun isSyncEnabled(): Boolean = prefs.getBoolean("auto_sync", false)
}

// --- ANA AKTİVİTE ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val storage = LocalStorage(this)
        
        // Uygulama Adını Güncelle
        title = "NoteChain"

        setContent {
            val isDarkTheme = isSystemInDarkTheme()
            val colors = if (isDarkTheme) {
                darkColorScheme(background = Color(0xFF000000), surface = Color(0xFF1E1E1E), onBackground = Color.White, onSurface = Color.White)
            } else {
                lightColorScheme(background = Color(0xFFFFFFFF), surface = Color(0xFFF5F5F5), onBackground = Color.Black, onSurface = Color.Black)
            }
            MaterialTheme(colorScheme = colors) {
                NoteChainApp(storage)
            }
        }
    }
}

// --- ANA MANTIK ---
@Composable
fun NoteChainApp(storage: LocalStorage) {
    var currentScreen by remember { mutableStateOf("List") } // List, Edit, Settings, Archive
    var selectedNote by remember { mutableStateOf<Note?>(null) }
    var noteList by remember { mutableStateOf(storage.getNotes()) }
    
    // Veri Güncelleme Fonksiyonu
    fun updateData(newList: List<Note>) {
        val sortedList = newList.sortedByDescending { it.timestamp }
        noteList = sortedList
        storage.saveNotes(sortedList)
        
        // BURASI FIREBASE SYNC YERİ OLACAK
        if (storage.isSyncEnabled()) {
            // TODO: EncryptAndSync(newList)
        }
    }

    when (currentScreen) {
        "List" -> {
            // Sadece Arşivlenmemişleri Göster
            val activeNotes = noteList.filter { !it.isArchived }
            NoteListScreen(
                notes = activeNotes,
                title = "NoteChain",
                isArchiveMode = false,
                onAddClick = { selectedNote = null; currentScreen = "Edit" },
                onNoteClick = { note -> selectedNote = note; currentScreen = "Edit" },
                onUpdateData = { updatedNotes -> 
                    // Gelen liste sadece aktifler, arşivlileri koruyarak birleştir
                    val archivedNotes = noteList.filter { it.isArchived }
                    val newFullList = updatedNotes + archivedNotes
                    updateData(newFullList)
                },
                onArchiveNote = { noteToArchive ->
                    val updatedList = noteList.map { if(it.id == noteToArchive.id) it.copy(isArchived = true, isPinned = false) else it }
                    updateData(updatedList)
                },
                onNavigate = { target -> currentScreen = target }
            )
        }
        "Archive" -> {
            val archivedNotes = noteList.filter { it.isArchived }
            NoteListScreen(
                notes = archivedNotes,
                title = "Arşiv",
                isArchiveMode = true,
                onAddClick = { }, // Arşivde ekleme yok
                onNoteClick = { note -> selectedNote = note; currentScreen = "Edit" },
                onUpdateData = { updatedArchived ->
                    val activeNotes = noteList.filter { !it.isArchived }
                    updateData(activeNotes + updatedArchived)
                },
                onArchiveNote = { noteToUnarchive -> // Geri Yükle
                    val updatedList = noteList.map { if(it.id == noteToUnarchive.id) it.copy(isArchived = false) else it }
                    updateData(updatedList)
                },
                onNavigate = { target -> currentScreen = target }
            )
        }
        "Edit" -> {
            NoteEditScreen(
                note = selectedNote,
                onBack = { noteToSave -> 
                    // Boş notları kaydetme
                    if (noteToSave.title.isNotBlank() || noteToSave.content.isNotBlank()) {
                        val existing = noteList.find { it.id == noteToSave.id }
                        val isArchivedState = existing?.isArchived ?: false // Arşiv durumunu koru
                        
                        val finalNote = noteToSave.copy(isArchived = isArchivedState)
                        val updatedList = noteList.filter { it.id != finalNote.id } + finalNote
                        updateData(updatedList)
                    }
                    currentScreen = if (selectedNote?.isArchived == true) "Archive" else "List"
                }
            )
        }
        "Settings" -> {
            SettingsScreen(
                storage = storage,
                onBack = { currentScreen = "List" },
                onNavigateToArchive = { currentScreen = "Archive" }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteListScreen(
    notes: List<Note>,
    title: String,
    isArchiveMode: Boolean,
    onAddClick: () -> Unit,
    onNoteClick: (Note) -> Unit,
    onUpdateData: (List<Note>) -> Unit,
    onArchiveNote: (Note) -> Unit, // Arşivle veya Çıkar
    onNavigate: (String) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val topBarColor = if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE)
    val context = LocalContext.current
    
    var selectedNotes by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSelectionMode = selectedNotes.isNotEmpty()
    var lockDialogNote by remember { mutableStateOf<Note?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var setupLockNote by remember { mutableStateOf<Note?>(null) }

    // Kilit Açma Dialogu
    if (lockDialogNote != null) {
        AlertDialog(
            onDismissRequest = { lockDialogNote = null; pinInput = "" },
            title = { Text("Kilidi Aç") },
            text = { OutlinedTextField(value = pinInput, onValueChange = { if(it.length <= 4) pinInput = it }, label = { Text("PIN") }, singleLine = true) },
            confirmButton = { Button(onClick = { if (pinInput == lockDialogNote?.pinCode) { val n = lockDialogNote!!; lockDialogNote = null; pinInput = ""; onNoteClick(n) } else Toast.makeText(context, "Hatalı PIN", Toast.LENGTH_SHORT).show() }) { Text("Aç") } },
            dismissButton = { Button(onClick = { lockDialogNote = null }) { Text("İptal") } }
        )
    }

    // Kilit Koyma Dialogu
    if (setupLockNote != null) {
        AlertDialog(
            onDismissRequest = { setupLockNote = null; pinInput = "" },
            title = { Text("Şifre Belirle") },
            text = { OutlinedTextField(value = pinInput, onValueChange = { if(it.length <= 4) pinInput = it }, label = { Text("4 Haneli PIN") }, singleLine = true) },
            confirmButton = { Button(onClick = { if (pinInput.length == 4) { 
                val updated = notes.map { if (it.id == setupLockNote?.id) it.copy(pinCode = pinInput) else it }
                onUpdateData(updated)
                setupLockNote = null; pinInput = ""; selectedNotes = emptySet()
            } else Toast.makeText(context, "4 hane girin", Toast.LENGTH_SHORT).show() }) { Text("Kaydet") } },
            dismissButton = { Button(onClick = { setupLockNote = null }) { Text("İptal") } }
        )
    }

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    title = { Text("${selectedNotes.size} seçildi") },
                    navigationIcon = { IconButton(onClick = { selectedNotes = emptySet() }) { Icon(Icons.Filled.Close, contentDescription = "İptal") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = topBarColor)
                )
            } else {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 22.sp) },
                    navigationIcon = if(isArchiveMode) { { IconButton(onClick = { onNavigate("Settings") }) { Icon(Icons.Filled.ArrowBack, contentDescription = "Geri") } } } else null,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = topBarColor)
                )
            }
        },
        bottomBar = {
            if (isSelectionMode) {
                BottomAppBar(containerColor = topBarColor) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        // Sil Butonu
                        IconButton(onClick = {
                            val updated = notes.filterNot { selectedNotes.contains(it.id) }
                            onUpdateData(updated)
                            selectedNotes = emptySet()
                        }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.Delete, contentDescription = null); Text("Sil", fontSize = 10.sp) } }
                        
                        // Diğer Menüsü
                        var showMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.MoreVert, contentDescription = null); Text("Diğer", fontSize = 10.sp) } }
                            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                if (!isArchiveMode) {
                                    DropdownMenuItem(text = { Text("Sabitle") }, onClick = {
                                        val pinnedCount = notes.count { it.isPinned && !selectedNotes.contains(it.id) }
                                        if (pinnedCount + selectedNotes.size > 4) Toast.makeText(context, "Max 4 pin", Toast.LENGTH_SHORT).show()
                                        else {
                                            val updated = notes.map { if (selectedNotes.contains(it.id)) it.copy(isPinned = true) else it }
                                            onUpdateData(updated)
                                            selectedNotes = emptySet()
                                        }
                                        showMoreMenu = false
                                    }, leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) })
                                    
                                    DropdownMenuItem(text = { Text("Arşivle") }, onClick = {
                                        val notesToArchive = notes.filter { selectedNotes.contains(it.id) }
                                        notesToArchive.forEach { onArchiveNote(it) } // Tek tek arşivle
                                        selectedNotes = emptySet()
                                        showMoreMenu = false
                                    }, leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) })
                                } else {
                                    DropdownMenuItem(text = { Text("Arşivden Çıkar") }, onClick = {
                                        val notesToUnarchive = notes.filter { selectedNotes.contains(it.id) }
                                        notesToUnarchive.forEach { onArchiveNote(it) }
                                        selectedNotes = emptySet()
                                        showMoreMenu = false
                                    }, leadingIcon = { Icon(Icons.Filled.Unarchive, contentDescription = null) })
                                }

                                DropdownMenuItem(text = { Text("Kilitle") }, onClick = {
                                    if (selectedNotes.size == 1) setupLockNote = notes.find { it.id == selectedNotes.first() }
                                    else Toast.makeText(context, "Sadece tekli seçim", Toast.LENGTH_SHORT).show()
                                    showMoreMenu = false
                                }, leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })
                            }
                        }
                    }
                }
            } else if (!isArchiveMode) {
                // Ana Ekran Alt Barı
                BottomAppBar(containerColor = topBarColor, contentColor = Color.Gray) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { }) { Icon(Icons.Filled.Description, contentDescription = "Notlar", tint = Color(0xFF4DD0E1)) } // Notlar İkonu
                        IconButton(onClick = { Toast.makeText(context, "Arama yakında...", Toast.LENGTH_SHORT).show() }) { Icon(Icons.Filled.Search, contentDescription = "Arama") }
                        IconButton(onClick = { onNavigate("Settings") }) { Icon(Icons.Filled.Settings, contentDescription = "Ayarlar") } // Ayarlar İkonu
                    }
                }
            }
        },
        floatingActionButton = {
            if (!isSelectionMode && !isArchiveMode) {
                FloatingActionButton(onClick = onAddClick, containerColor = Color(0xFF4DD0E1), contentColor = Color.Black) { Icon(Icons.Filled.Add, contentDescription = "Ekle") }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding)) {
            if (!isArchiveMode) {
                Row(modifier = Modifier.fillMaxWidth().background(if (isDark) Color(0xFF333333) else Color(0xFFE0E0E0)).padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
                    Text("Düzenlenme zamanına göre sırala ▼", fontSize = 12.sp, color = if (isDark) Color.LightGray else Color.DarkGray)
                }
            }

            val pinnedNotes = notes.filter { it.isPinned }
            val normalNotes = notes.filter { !it.isPinned }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                // Pinned Section
                if (pinnedNotes.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(8.dp)) {
                            for (i in pinnedNotes.indices step 2) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Box(modifier = Modifier.weight(1f).padding(4.dp)) {
                                        PinnedNoteCard(pinnedNotes[i], 
                                            onClick = { if (pinnedNotes[i].pinCode.isNotEmpty()) lockDialogNote = pinnedNotes[i] else onNoteClick(pinnedNotes[i]) },
                                            onUnpin = { 
                                                val up = notes.map { if(it.id == pinnedNotes[i].id) it.copy(isPinned = false) else it }
                                                onUpdateData(up)
                                            }
                                        )
                                    }
                                    if (i + 1 < pinnedNotes.size) {
                                        Box(modifier = Modifier.weight(1f).padding(4.dp)) {
                                            PinnedNoteCard(pinnedNotes[i+1], 
                                                onClick = { if (pinnedNotes[i+1].pinCode.isNotEmpty()) lockDialogNote = pinnedNotes[i+1] else onNoteClick(pinnedNotes[i+1]) },
                                                onUnpin = { 
                                                    val up = notes.map { if(it.id == pinnedNotes[i+1].id) it.copy(isPinned = false) else it }
                                                    onUpdateData(up)
                                                }
                                            )
                                        }
                                    } else { Spacer(modifier = Modifier.weight(1f).padding(4.dp)) }
                                }
                            }
                        }
                    }
                }
                
                // Normal List
                items(normalNotes) { note ->
                    val isSelected = selectedNotes.contains(note.id)
                    NormalNoteListItem(
                        note = note, isDark = isDark, isSelected = isSelected,
                        onClick = {
                            if (isSelectionMode) {
                                selectedNotes = if (isSelected) selectedNotes - note.id else selectedNotes + note.id
                            } else {
                                if (note.pinCode.isNotEmpty()) lockDialogNote = note else onNoteClick(note)
                            }
                        },
                        onLongClick = {
                            if (!isSelectionMode) selectedNotes = setOf(note.id)
                        }
                    )
                    Divider(color = if (isDark) Color(0xFF333333) else Color(0xFFE0E0E0), thickness = 1.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditScreen(note: Note?, onBack: (Note) -> Unit) {
    var title by remember { mutableStateOf(note?.title ?: "") }
    var content by remember { mutableStateOf(note?.content ?: "") }
    var selectedColor by remember { mutableStateOf(note?.colorHex ?: 0xFFFFF59D) } 
    val topBarColor = if(selectedColor == 0xFF000000L) Color(0xFF333333) else Color(selectedColor)
    
    // Auto-Save Lifecycle Observer
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentNoteState by rememberUpdatedState(Note(
        id = note?.id ?: UUID.randomUUID().toString(),
        title = title, content = content,
        date = SimpleDateFormat("dd MMM", Locale("tr")).format(Date()),
        colorHex = selectedColor,
        isPinned = note?.isPinned ?: false,
        isArchived = note?.isArchived ?: false,
        pinCode = note?.pinCode ?: "",
        timestamp = System.currentTimeMillis()
    ))

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                // Uygulama alta atılınca kaydet
                onBack(currentNoteState) 
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Geri Tuşu Handler
    BackHandler { onBack(currentNoteState) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = { IconButton(onClick = { onBack(currentNoteState) }) { Icon(Icons.Filled.ArrowBack, tint = if(selectedColor == 0xFF000000L) Color.White else Color.Black, contentDescription = "Geri") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = topBarColor)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().background(topBarColor).padding(padding).padding(16.dp)) {
            val contentTextColor = if(selectedColor == 0xFF000000L) Color.White else Color.Black
            OutlinedTextField(
                value = title, onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(), placeholder = { Text("Başlık", color = Color.Gray) },
                colors = TextFieldDefaults.outlinedTextFieldColors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedTextColor = contentTextColor, unfocusedTextColor = contentTextColor),
                textStyle = LocalTextStyle.current.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold)
            )
            OutlinedTextField(
                value = content, onValueChange = { content = it },
                modifier = Modifier.fillMaxWidth().weight(1f), placeholder = { Text("Notunuzu yazın...", color = Color.Gray) },
                colors = TextFieldDefaults.outlinedTextFieldColors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedTextColor = contentTextColor, unfocusedTextColor = contentTextColor)
            )
            
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                val colorOptions = listOf(0xFF000000, 0xFFFFF59D, 0xFF90CAF9, 0xFFA5D6A7, 0xFFEF9A9A)
                colorOptions.forEach { colorVal ->
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(colorVal))
                        .border(BorderStroke(2.dp, Color.Gray), CircleShape)
                        .clickable { selectedColor = colorVal }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(storage: LocalStorage, onBack: () -> Unit, onNavigateToArchive: () -> Unit) {
    val isDark = isSystemInDarkTheme()
    val bgColor = if (isDark) Color(0xFF121212) else Color(0xFFF5F5F5)
    val textColor = if (isDark) Color.White else Color.Black
    var isSyncEnabled by remember { mutableStateOf(storage.isSyncEnabled()) }

    BackHandler { onBack() }
    
    Scaffold(
        topBar = { TopAppBar(title = { Text("Ayarlar", color = textColor) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = textColor) }}, colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor)) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().background(bgColor).padding(padding).padding(16.dp)) {
            
            // Login / Sync Kartı
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if(isDark) Color(0xFF1E1E1E) else Color.White)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Gray)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("NoteChain Sync", fontWeight = FontWeight.Bold, color = textColor)
                            Text("Firebase Bağlantısı", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Otomatik Şifreli Yedekleme", color = textColor)
                        Switch(checked = isSyncEnabled, onCheckedChange = { 
                            isSyncEnabled = it
                            storage.setSyncEnabled(it)
                            Toast.makeText(LocalContext.current as Context, if(it) "Sync Açık: Notlar şifrelenip yedeklenecek" else "Sync Kapalı", Toast.LENGTH_SHORT).show()
                        })
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Menü İkonları
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SettingsIcon(Icons.Filled.Archive, "Arşiv", textColor, onClick = onNavigateToArchive)
                SettingsIcon(Icons.Filled.Delete, "Çöp Kutusu", textColor, onClick = { Toast.makeText(LocalContext.current as Context, "Çöp Kutusu boş", Toast.LENGTH_SHORT).show() })
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                SettingsIcon(Icons.Filled.Palette, "Tema", textColor, onClick = { })
                SettingsIcon(Icons.Filled.Info, "Hakkında", textColor, onClick = { })
            }
        }
    }
}

@Composable
fun SettingsIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, textColor: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }) {
        Icon(icon, contentDescription = label, tint = Color.Gray, modifier = Modifier.size(32.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(label, color = textColor, fontSize = 12.sp)
    }
}

@Composable
fun PinnedNoteCard(note: Note, onClick: () -> Unit, onUnpin: () -> Unit) {
    val displayColor = if(note.colorHex == 0xFF000000L) Color(0xFF333333) else Color(note.colorHex)
    val textColor = if(note.colorHex == 0xFF000000L) Color.White else Color.Black
    
    Card(modifier = Modifier.fillMaxWidth().height(110.dp).clickable { onClick() }, shape = RoundedCornerShape(4.dp), colors = CardDefaults.cardColors(containerColor = displayColor)) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Text(text = note.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 20.dp))
                Spacer(modifier = Modifier.height(4.dp))
                if (note.pinCode.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Lock, contentDescription = "Kilitli", tint = textColor, modifier = Modifier.size(14.dp)); Spacer(modifier = Modifier.width(4.dp)); Text("İçerik Gizli ***", fontSize = 13.sp, color = textColor) }
                } else {
                    Text(text = note.content, fontSize = 13.sp, color = textColor.copy(alpha=0.7f), maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onUnpin, modifier = Modifier.align(Alignment.TopEnd).size(32.dp).padding(4.dp)) {
                Icon(Icons.Outlined.PushPin, contentDescription = "Kaldır", tint = textColor, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NormalNoteListItem(note: Note, isDark: Boolean, isSelected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val textColor = if (isDark) Color.White else Color.Black
    val indicatorColor = if(note.colorHex == 0xFF000000L && isDark) Color.DarkGray else Color(note.colorHex)
    val bgColor = if (isSelected) Color(0xFF424242).copy(alpha = 0.5f) else MaterialTheme.colorScheme.background

    Row(modifier = Modifier.fillMaxWidth().height(56.dp).background(bgColor).combinedClickable(onClick = onClick, onLongClick = onLongClick), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(indicatorColor))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = note.title.ifEmpty { if(note.pinCode.isNotEmpty()) "Kilitli Not" else note.content }, fontSize = 16.sp, color = textColor, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (note.pinCode.isNotEmpty()) {
            Icon(Icons.Filled.Lock, contentDescription = "Kilitli", tint = Color.Gray, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = note.date, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(end = 16.dp))
    }
}
"""

# Dosyayı yaz
file_path = "app/src/main/java/com/notechain/MainActivity.kt"
with open(file_path, "w") as f:
    f.write(kotlin_code)

print("NoteChain v2.2 Başarıyla Yüklendi! (Python Installer)")
