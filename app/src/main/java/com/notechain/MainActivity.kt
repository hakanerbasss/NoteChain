package com.notechain

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.*
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

// ========================== VERI MODELLERI ==========================

data class ChecklistItem(val id: String = UUID.randomUUID().toString(), var text: String = "", var isChecked: Boolean = false)
data class Reminder(var enabled: Boolean = false, var timeMillis: Long = 0L, var type: String = "once")
data class NotePayload(val title: String = "", val content: String = "", val checklistItems: List<ChecklistItem> = emptyList(), val pinCode: String = "")

data class Note(
    val id: String = UUID.randomUUID().toString(), var title: String = "", var content: String = "",
    var type: String = "text", var checklistItems: List<ChecklistItem> = emptyList(),
    var date: String = "", var colorHex: Long = 0xFFFFFFFF, var isPinned: Boolean = false,
    var pinCode: String = "", var isArchived: Boolean = false, var isDeleted: Boolean = false,
    var deletedAt: Long = 0L, var calendarDate: String = "", var reminder: Reminder = Reminder(),
    var timestamp: Long = System.currentTimeMillis(), var createdAt: Long = System.currentTimeMillis()
)

val NoteColors = listOf(0xFFFFFFFF, 0xFFFFF59D, 0xFFFFCC80, 0xFFEF9A9A, 0xFFA5D6A7, 0xFF90CAF9, 0xFFCE93D8, 0xFFB0BEC5, 0xFF80DEEA)
val NoteColorNames = listOf("Beyaz", "Sari", "Turuncu", "Kirmizi", "Yesil", "Mavi", "Mor", "Gri", "Turkuaz")
val AccentColors = listOf(0xFF1976D2 to "Koyu Mavi", 0xFF0097A7 to "Turkuaz", 0xFF388E3C to "Yesil", 0xFFE64A19 to "Turuncu", 0xFFC62828 to "Kirmizi", 0xFF7B1FA2 to "Mor", 0xFFAD1457 to "Pembe", 0xFF455A64 to "Grafit")

// ========================== COK DIL ==========================

object Lang {
    private val strings = mapOf(
        "en" to mapOf("app_name" to "NoteChain", "all_notes" to "All Notes", "archive" to "Archive", "trash" to "Trash", "calendar" to "Calendar", "settings" to "Settings", "theme" to "Theme", "theme_color" to "Theme Color", "change_accent" to "Change accent color", "language" to "Language", "cloud_sync" to "Cloud Sync", "sync_enabled" to "Cloud sync enabled", "sync_disabled" to "Local storage only", "change_password" to "Change Password", "delete_account" to "Delete Account", "logout" to "Logout", "delete_account_confirm" to "Delete your account? All cloud data and local notes will be permanently lost!", "delete" to "Delete", "cancel" to "Cancel", "current_password" to "Current Password", "new_password" to "New Password", "confirm_password" to "Confirm Password", "save" to "Save", "passwords_not_match" to "Passwords do not match", "wrong_password" to "Wrong password", "password_changed" to "Password changed", "password_min" to "Password must be at least 4 characters", "color_groups" to "Color Groups", "new_note" to "New Note", "text_note" to "Text Note", "checklist" to "Checklist", "search" to "Search notes...", "sort_date" to "Modified date", "sort_created" to "Created date", "sort_title" to "Title", "sort_color" to "Color", "sort_alpha_az" to "Alphabetical A-Z", "sort_alpha_za" to "Alphabetical Z-A", "selected" to "selected", "pin" to "Pin", "unpin" to "Unpin", "lock" to "Lock", "unlock" to "Unlock", "share" to "Share", "color" to "Color", "more" to "More", "restore" to "Restore", "perm_delete" to "Permanent Delete", "unarchive" to "Unarchive", "reminder" to "Reminder", "active" to "Active", "date_label" to "Date", "time_label" to "Time", "repeat" to "Repeat", "once" to "Once", "daily" to "Daily", "weekly" to "Weekly", "remove" to "Remove", "about" to "About", "security" to "Security", "account" to "Account", "appearance" to "Appearance", "master_pass" to "Master Password", "encryption_info" to "All notes encrypted with this password", "add_item" to "Add Item", "title" to "Title", "write_note" to "Write your note...", "item" to "Item", "empty_archive" to "Archive is empty", "empty_trash" to "Trash is empty", "no_notes_date" to "No notes for this date", "no_results" to "No results found", "add_note_hint" to "Press + to add a note", "locked_note" to "Locked Note", "content_hidden" to "Content Hidden", "empty_list" to "Empty List", "completed" to "completed", "pinned" to "Pinned", "deleting" to "Deleting account...", "logout_confirm" to "Your notes will remain locally. They will sync when you log in again.", "saved" to "Saved", "syncing" to "Syncing...", "synced" to "Synced", "view_list" to "List", "view_detail" to "Detailed List", "view_grid" to "Grid", "view_small_grid" to "Small Grid", "tap_to_edit" to "Tap pencil icon to edit", "edit_mode" to "Edit Mode"),
        "tr" to mapOf("app_name" to "NoteChain", "all_notes" to "Tum Notlar", "archive" to "Arsiv", "trash" to "Cop Kutusu", "calendar" to "Takvim", "settings" to "Ayarlar", "theme" to "Tema", "theme_color" to "Tema Rengi", "change_accent" to "Vurgu rengini degistir", "language" to "Dil", "cloud_sync" to "Bulut Senkronizasyonu", "sync_enabled" to "Bulut senkronizasyonu aktif", "sync_disabled" to "Sadece yerel depolama", "change_password" to "Ana Sifre Degistir", "delete_account" to "Hesabi Sil", "logout" to "Cikis Yap", "delete_account_confirm" to "Hesabinizi silmek istiyor musunuz? Tum bulut verileri ve yerel notlar kalici olarak kaybolacak!", "delete" to "Sil", "cancel" to "Iptal", "current_password" to "Mevcut Sifre", "new_password" to "Yeni Sifre", "confirm_password" to "Sifreyi Onayla", "save" to "Kaydet", "passwords_not_match" to "Sifreler eslemiyor", "wrong_password" to "Yanlis sifre", "password_changed" to "Sifre degistirildi", "password_min" to "Sifre en az 4 karakter olmali", "color_groups" to "Renk Gruplari", "new_note" to "Yeni Not", "text_note" to "Metin Notu", "checklist" to "Kontrol Listesi", "search" to "Not ara...", "sort_date" to "Duzenlenme zamani", "sort_created" to "Olusturulma zamani", "sort_title" to "Baslik", "sort_color" to "Renk", "sort_alpha_az" to "Alfabetik A-Z", "sort_alpha_za" to "Alfabetik Z-A", "selected" to "secildi", "pin" to "Sabitle", "unpin" to "Sabitlemeyi Kaldir", "lock" to "Kilitle", "unlock" to "Kilidi Ac", "share" to "Paylas", "color" to "Renk", "more" to "Diger", "restore" to "Geri Yukle", "perm_delete" to "Kalici Sil", "unarchive" to "Cikar", "reminder" to "Hatirlatici", "active" to "Aktif", "date_label" to "Tarih", "time_label" to "Saat", "repeat" to "Tekrar", "once" to "Bir Kez", "daily" to "Gunluk", "weekly" to "Haftalik", "remove" to "Kaldir", "about" to "Hakkinda", "security" to "Guvenlik", "account" to "Hesap", "appearance" to "Gorunum", "master_pass" to "Ana Sifre", "encryption_info" to "Tum notlariniz bu sifre ile sifrelenir", "add_item" to "Madde Ekle", "title" to "Baslik", "write_note" to "Notunuzu yazin...", "item" to "Madde", "empty_archive" to "Arsiv bos", "empty_trash" to "Cop kutusu bos", "no_notes_date" to "Bu tarihte not yok", "no_results" to "Sonuc bulunamadi", "add_note_hint" to "Not eklemek icin + butonuna basin", "locked_note" to "Kilitli Not", "content_hidden" to "Icerik Gizli", "empty_list" to "Bos Liste", "completed" to "tamamlandi", "pinned" to "Sabitlendi", "deleting" to "Hesap siliniyor...", "logout_confirm" to "Notlariniz yerel olarak kalacak. Tekrar giris yapinca senkronize edilir.", "saved" to "Kaydedildi", "syncing" to "Senkronize ediliyor...", "synced" to "Senkronize edildi", "view_list" to "Liste", "view_detail" to "Ayrintili Liste", "view_grid" to "Izgara", "view_small_grid" to "Kucuk Izgara", "tap_to_edit" to "Duzenlemek icin kalem ikonuna basin", "edit_mode" to "Duzenleme Modu"),
        "es" to mapOf("app_name" to "NoteChain", "all_notes" to "Todas las Notas", "archive" to "Archivo", "trash" to "Papelera", "calendar" to "Calendario", "settings" to "Configuracion", "theme" to "Tema", "language" to "Idioma", "cloud_sync" to "Sincronizacion", "change_password" to "Cambiar Contrasena", "delete_account" to "Eliminar Cuenta", "logout" to "Cerrar Sesion", "delete" to "Eliminar", "cancel" to "Cancelar", "save" to "Guardar"),
        "fr" to mapOf("app_name" to "NoteChain", "all_notes" to "Toutes les Notes", "archive" to "Archives", "trash" to "Corbeille", "calendar" to "Calendrier", "settings" to "Parametres", "theme" to "Theme", "language" to "Langue", "cloud_sync" to "Synchronisation", "change_password" to "Changer le Mot de Passe", "delete_account" to "Supprimer le Compte", "logout" to "Deconnexion", "delete" to "Supprimer", "cancel" to "Annuler", "save" to "Sauvegarder"),
        "de" to mapOf("app_name" to "NoteChain", "all_notes" to "Alle Notizen", "archive" to "Archiv", "trash" to "Papierkorb", "calendar" to "Kalender", "settings" to "Einstellungen", "theme" to "Design", "language" to "Sprache", "cloud_sync" to "Synchronisierung", "change_password" to "Passwort Andern", "delete_account" to "Konto Loschen", "logout" to "Abmelden", "delete" to "Loschen", "cancel" to "Abbrechen", "save" to "Speichern")
    )
    fun get(key: String, lang: String): String = strings[lang]?.get(key) ?: strings["en"]?.get(key) ?: key
}

// ========================== AES-256 SIFRELEME ==========================

object CryptoManager {
    private val gson = Gson()
    fun generateSalt(): ByteArray { val salt = ByteArray(32); SecureRandom().nextBytes(salt); return salt }
    fun deriveKey(password: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
        val secret = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }
    fun hashKey(key: SecretKey): String = Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(key.encoded), Base64.NO_WRAP)
    fun encrypt(data: String, key: SecretKey): String { val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE, key); return Base64.encodeToString(cipher.iv + cipher.doFinal(data.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP) }
    fun decrypt(data: String, key: SecretKey): String { val combined = Base64.decode(data, Base64.NO_WRAP); val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, combined, 0, 12)); return String(cipher.doFinal(combined, 12, combined.size - 12), Charsets.UTF_8) }
    fun encryptNote(note: Note, key: SecretKey): String = encrypt(gson.toJson(NotePayload(note.title, note.content, note.checklistItems, note.pinCode)), key)
    fun decryptNote(encData: String, key: SecretKey): NotePayload = try { gson.fromJson(decrypt(encData, key), NotePayload::class.java) } catch (e: Exception) { NotePayload("Sifre cozulemedi", "Bu not acilemiyor") }
}

// ========================== BILDIRIM ==========================

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) nm.createNotificationChannel(NotificationChannel("notechain_rem", "Hatirlaticilar", NotificationManager.IMPORTANCE_HIGH))
        nm.notify(intent.getIntExtra("note_hash", 0), NotificationCompat.Builder(context, "notechain_rem")
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(intent.getStringExtra("note_title") ?: "NoteChain").setContentText(intent.getStringExtra("note_content") ?: "Kontrol edin")
            .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).build())
    }
}
fun scheduleReminder(context: Context, note: Note) {
    if (!note.reminder.enabled || note.reminder.timeMillis <= System.currentTimeMillis()) return
    val pi = PendingIntent.getBroadcast(context, note.id.hashCode(), Intent(context, ReminderReceiver::class.java).apply { putExtra("note_title", note.title.ifEmpty { "Hatirlatici" }); putExtra("note_content", note.content.take(100)); putExtra("note_hash", note.id.hashCode()) }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    try { (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, note.reminder.timeMillis, pi) } catch (_: Exception) {}
}
fun cancelReminder(context: Context, note: Note) { (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(PendingIntent.getBroadcast(context, note.id.hashCode(), Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)) }

// ========================== YEREL DEPOLAMA ==========================

class LocalStorage(private val context: Context, private val userId: String) {
    private val prefs = context.getSharedPreferences("notechain_$userId", Context.MODE_PRIVATE)
    private val gson = Gson()
    fun getNotes(): List<Note> { val json = prefs.getString("notes_v3", null) ?: return emptyList(); return try { gson.fromJson(json, object : TypeToken<List<Note>>() {}.type) } catch (e: Exception) { emptyList() } }
    fun saveNotes(notes: List<Note>) { prefs.edit().putString("notes_v3", gson.toJson(notes)).apply() }
    fun clearAll() { prefs.edit().clear().apply() }
    fun getViewMode(): String = prefs.getString("view_mode", "list") ?: "list"
    fun saveViewMode(mode: String) = prefs.edit().putString("view_mode", mode).apply()
    fun getSortMode(): String = prefs.getString("sort_mode", "date") ?: "date"
    fun saveSortMode(mode: String) = prefs.edit().putString("sort_mode", mode).apply()
    fun getAccentColor(): Long = prefs.getLong("accent_color", 0xFF1976D2)
    fun saveAccentColor(color: Long) = prefs.edit().putLong("accent_color", color).apply()
    fun getSyncEnabled(): Boolean = prefs.getBoolean("sync_enabled", false)
    fun saveSyncEnabled(enabled: Boolean) = prefs.edit().putBoolean("sync_enabled", enabled).apply()
    fun getLanguage(): String = prefs.getString("language", "tr") ?: "tr"
    fun saveLanguage(lang: String) = prefs.edit().putString("language", lang).apply()

    companion object {
        fun deleteUserData(context: Context, userId: String) {
            context.getSharedPreferences("notechain_$userId", Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}

// ========================== FIREBASE YARDIMCI ==========================

object CloudSync {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val uid get() = auth.currentUser?.uid ?: ""

    suspend fun getProfile(): Map<String, Any>? = try { db.collection("users").document(uid).get().await().data } catch (_: Exception) { null }
    suspend fun saveProfile(data: Map<String, Any>) { try { db.collection("users").document(uid).set(data).await() } catch (_: Exception) {} }

    suspend fun uploadNote(note: Note, key: SecretKey) {
        val encData = CryptoManager.encryptNote(note, key)
        val doc = hashMapOf<String, Any>("encData" to encData, "colorHex" to note.colorHex, "isPinned" to note.isPinned,
            "isArchived" to note.isArchived, "isDeleted" to note.isDeleted, "deletedAt" to note.deletedAt,
            "calendarDate" to note.calendarDate, "type" to note.type, "date" to note.date,
            "reminderEnabled" to note.reminder.enabled, "reminderTime" to note.reminder.timeMillis, "reminderType" to note.reminder.type,
            "timestamp" to note.timestamp, "createdAt" to note.createdAt)
        try { db.collection("users").document(uid).collection("notes").document(note.id).set(doc).await() } catch (_: Exception) {}
    }

    suspend fun downloadNotes(key: SecretKey): List<Note> {
        return try {
            db.collection("users").document(uid).collection("notes").get().await().documents.mapNotNull { doc ->
                val encData = doc.getString("encData") ?: return@mapNotNull null
                val payload = CryptoManager.decryptNote(encData, key)
                Note(id = doc.id, title = payload.title, content = payload.content, checklistItems = payload.checklistItems,
                    pinCode = payload.pinCode, type = doc.getString("type") ?: "text", date = doc.getString("date") ?: "",
                    colorHex = doc.getLong("colorHex") ?: 0xFFFFFFFF, isPinned = doc.getBoolean("isPinned") ?: false,
                    isArchived = doc.getBoolean("isArchived") ?: false, isDeleted = doc.getBoolean("isDeleted") ?: false,
                    deletedAt = doc.getLong("deletedAt") ?: 0L, calendarDate = doc.getString("calendarDate") ?: "",
                    reminder = Reminder(doc.getBoolean("reminderEnabled") ?: false, doc.getLong("reminderTime") ?: 0L, doc.getString("reminderType") ?: "once"),
                    timestamp = doc.getLong("timestamp") ?: 0L, createdAt = doc.getLong("createdAt") ?: (doc.getLong("timestamp") ?: 0L))
            }
        } catch (_: Exception) { emptyList() }
    }

    suspend fun syncNotes(localNotes: List<Note>, key: SecretKey): List<Note> {
        val cloudNotes = downloadNotes(key)
        val merged = mutableMapOf<String, Note>()
        localNotes.forEach { merged[it.id] = it }
        cloudNotes.forEach { cloud -> val local = merged[cloud.id]; if (local == null || cloud.timestamp > local.timestamp) merged[cloud.id] = cloud }
        val result = merged.values.toList()
        result.forEach { uploadNote(it, key) }
        return result
    }

    suspend fun uploadAllNotes(notes: List<Note>, key: SecretKey) { notes.forEach { uploadNote(it, key) } }

    suspend fun deleteAllUserData() {
        try {
            // Tum notlari sil
            val notesRef = db.collection("users").document(uid).collection("notes")
            val allDocs = notesRef.get().await()
            for (doc in allDocs.documents) { doc.reference.delete().await() }
            // Kullanici profilini sil
            db.collection("users").document(uid).delete().await()
        } catch (_: Exception) {}
    }

    suspend fun uploadSettings(storage: LocalStorage) {
        val profile = getProfile() ?: hashMapOf()
        val updated = profile.toMutableMap()
        updated["accentColor"] = storage.getAccentColor()
        updated["viewMode"] = storage.getViewMode()
        updated["sortMode"] = storage.getSortMode()
        updated["language"] = storage.getLanguage()
        saveProfile(updated)
    }
    suspend fun syncSettings(storage: LocalStorage) {
        val profile = getProfile() ?: return
        profile["accentColor"]?.let { if (it is Long) storage.saveAccentColor(it) }
        profile["viewMode"]?.let { if (it is String) storage.saveViewMode(it) }
        profile["sortMode"]?.let { if (it is String) storage.saveSortMode(it) }
        profile["language"]?.let { if (it is String) storage.saveLanguage(it) }
    }
}

// ========================== MAIN ACTIVITY ==========================

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail().build()
        val gsc = GoogleSignIn.getClient(this, gso)
        val appContext = this.applicationContext
        setContent {
            val isDarkTheme = isSystemInDarkTheme()
            val colors = if (isDarkTheme) darkColorScheme(background = Color(0xFF121212), surface = Color(0xFF1E1E1E), onBackground = Color.White, onSurface = Color.White)
            else lightColorScheme(background = Color(0xFFF5F5F5), surface = Color.White, onBackground = Color.Black, onSurface = Color.Black)
            MaterialTheme(colorScheme = colors) { AppRouter(appContext, gsc) }
        }
    }
}

@Composable
fun AppRouter(appContext: Context, gsc: GoogleSignInClient) {
    val auth = FirebaseAuth.getInstance()
    var appState by remember { mutableStateOf(if (auth.currentUser != null) "password" else "login") }
    var masterKey by remember { mutableStateOf<SecretKey?>(null) }
    var userStorage by remember { mutableStateOf(
        if (auth.currentUser != null) LocalStorage(appContext, auth.currentUser!!.uid) else null
    ) }
    val scope = rememberCoroutineScope()

    Crossfade(targetState = appState) { state ->
        when (state) {
            "login" -> LoginScreen(gsc) {
                // Login basarili - bu kullaniciya ozel storage olustur
                val uid = auth.currentUser?.uid ?: return@LoginScreen
                userStorage = LocalStorage(appContext, uid)
                appState = "password"
            }
            "password" -> MasterPasswordScreen(onUnlocked = { key ->
                masterKey = key; appState = "syncing"
                scope.launch {
                    try {
                        val storage = userStorage ?: return@launch
                        if (storage.getSyncEnabled()) {
                            val local = storage.getNotes()
                            val merged = CloudSync.syncNotes(local, key)
                            storage.saveNotes(merged)
                            CloudSync.syncSettings(storage)
                        }
                    } catch (_: Exception) {}
                    appState = "main"
                }
            })
            "syncing" -> SyncingScreen()
            else -> {
                val key = masterKey; val storage = userStorage
                if (key != null && storage != null) MainAppLogic(appContext, storage, key, gsc) {
                    // Logout - tamamen temizle
                    masterKey = null; userStorage = null
                    FirebaseAuth.getInstance().signOut(); gsc.signOut()
                    appState = "login"
                }
            }
        }
    }
}

// ========================== GIRIS EKRANI ==========================

@Composable
fun LoginScreen(gsc: GoogleSignInClient, onSignedIn: () -> Unit) {
    val context = LocalContext.current; val isDark = isSystemInDarkTheme(); val accent = Color(0xFF1976D2)
    var isLoading by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
            FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(account.idToken, null)).addOnCompleteListener { task ->
                isLoading = false; if (task.isSuccessful) onSignedIn() else Toast.makeText(context, "Giris basarisiz", Toast.LENGTH_SHORT).show()
            }
        } catch (e: ApiException) { isLoading = false; Toast.makeText(context, "Giris iptal edildi", Toast.LENGTH_SHORT).show() }
    }
    Box(Modifier.fillMaxSize().background(if (isDark) Color(0xFF121212) else Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Filled.Lock, null, Modifier.size(80.dp), tint = accent); Spacer(Modifier.height(16.dp))
            Text("NoteChain", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
            Spacer(Modifier.height(8.dp)); Text("Sifrelenmis & Guvenli Notlar", fontSize = 14.sp, color = Color.Gray)
            Spacer(Modifier.height(8.dp)); Text("AES-256 Uctan Uca Sifreleme", fontSize = 12.sp, color = accent)
            Spacer(Modifier.height(48.dp))
            if (isLoading) CircularProgressIndicator(color = accent)
            else Button(onClick = { isLoading = true; launcher.launch(gsc.signInIntent) }, colors = ButtonDefaults.buttonColors(containerColor = accent), modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Login, null, tint = Color.White); Spacer(Modifier.width(12.dp)); Text("Google ile Giris Yap", fontSize = 16.sp, color = Color.White)
            }
        }
    }
}

// ========================== ANA SIFRE ==========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterPasswordScreen(onUnlocked: (SecretKey) -> Unit) {
    val isDark = isSystemInDarkTheme(); val accent = Color(0xFF1976D2); val errColor = if (isDark) Color(0xFFFF6B6B) else Color.Red
    var password by remember { mutableStateOf("") }; var confirmPassword by remember { mutableStateOf("") }
    var isNewUser by remember { mutableStateOf<Boolean?>(null) }; var isLoading by remember { mutableStateOf(true) }; var errorMsg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope(); val user = FirebaseAuth.getInstance().currentUser
    LaunchedEffect(Unit) { val profile = CloudSync.getProfile(); isNewUser = profile == null || !profile.containsKey("salt"); isLoading = false }
    Box(Modifier.fillMaxSize().background(if (isDark) Color(0xFF121212) else Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
        if (isLoading) { CircularProgressIndicator(color = accent) }
        else { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Icon(Icons.Filled.Key, null, Modifier.size(64.dp), tint = accent); Spacer(Modifier.height(16.dp))
            Text(if (user?.displayName != null) "Hosgeldin, ${user.displayName}" else "Hosgeldin", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (isDark) Color.White else Color.Black)
            Spacer(Modifier.height(8.dp)); Text(if (isNewUser == true) "Notlarinizi korumak icin ana sifre olusturun" else "Ana sifrenizi girin", fontSize = 14.sp, color = Color.Gray, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))
            OutlinedTextField(value = password, onValueChange = { password = it; errorMsg = "" }, label = { Text("Ana Sifre") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            if (isNewUser == true) { Spacer(Modifier.height(12.dp)); OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it; errorMsg = "" }, label = { Text("Sifreyi Onayla") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)) }
            if (errorMsg.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text(errorMsg, color = errColor, fontSize = 13.sp) }
            Spacer(Modifier.height(24.dp))
            Button(onClick = {
                if (password.length < 4) { errorMsg = "Sifre en az 4 karakter olmali"; return@Button }
                if (isNewUser == true && password != confirmPassword) { errorMsg = "Sifreler uyusmuyor"; return@Button }
                isLoading = true
                scope.launch {
                    try {
                        if (isNewUser == true) { val salt = CryptoManager.generateSalt(); val key = CryptoManager.deriveKey(password, salt); CloudSync.saveProfile(mapOf("salt" to Base64.encodeToString(salt, Base64.NO_WRAP), "keyHash" to CryptoManager.hashKey(key))); onUnlocked(key) }
                        else { val profile = CloudSync.getProfile()!!; val salt = Base64.decode(profile["salt"] as String, Base64.NO_WRAP); val key = CryptoManager.deriveKey(password, salt); if (CryptoManager.hashKey(key) == profile["keyHash"]) onUnlocked(key) else { errorMsg = "Yanlis sifre"; isLoading = false } }
                    } catch (e: Exception) { errorMsg = "Hata: ${e.message}"; isLoading = false }
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = accent), modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), enabled = !isLoading) {
                if (isLoading) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White) else Text(if (isNewUser == true) "Olustur ve Devam Et" else "Kilidini Ac", fontSize = 16.sp)
            }
            Spacer(Modifier.height(16.dp)); Text("Bu sifre notlarinizi sifreler.\nKaybederseniz notlariniz acilamaz!", fontSize = 11.sp, color = errColor.copy(alpha = 0.7f), textAlign = TextAlign.Center)
        } }
    }
}

@Composable
fun SyncingScreen() {
    val isDark = isSystemInDarkTheme()
    Box(Modifier.fillMaxSize().background(if (isDark) Color(0xFF121212) else Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator(color = Color(0xFF1976D2)); Spacer(Modifier.height(16.dp)); Text("Notlar senkronize ediliyor...", color = Color.Gray) }
    }
}

// ========================== ANA NAVIGASYON ==========================

@Composable
fun MainAppLogic(appContext: Context, storage: LocalStorage, masterKey: SecretKey, gsc: GoogleSignInClient, onLogout: () -> Unit) {
    var currentScreen by remember { mutableStateOf("List") }; var selectedNote by remember { mutableStateOf<Note?>(null) }
    var allNotes by remember { mutableStateOf(storage.getNotes()) }; var viewMode by remember { mutableStateOf(storage.getViewMode()) }
    var sortMode by remember { mutableStateOf(storage.getSortMode()) }; var accentColor by remember { mutableStateOf(storage.getAccentColor()) }
    var currentLang by remember { mutableStateOf(storage.getLanguage()) }
    var drawerFilter by remember { mutableStateOf("all") }; var calendarDate by remember { mutableStateOf("") }
    val accent = Color(accentColor); val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { val s = 7 * 24 * 60 * 60 * 1000L; val c = allNotes.filter { !(it.isDeleted && it.deletedAt > 0 && System.currentTimeMillis() - it.deletedAt > s) }; if (c.size != allNotes.size) { allNotes = c; storage.saveNotes(c) } }

    fun updateData(newList: List<Note>) { allNotes = newList; storage.saveNotes(newList); if (storage.getSyncEnabled()) scope.launch { try { CloudSync.uploadAllNotes(newList, masterKey) } catch (_: Exception) {} } }
    fun updateSingleNote(note: Note) { allNotes = allNotes.filter { it.id != note.id } + note; storage.saveNotes(allNotes); if (storage.getSyncEnabled()) scope.launch { try { CloudSync.uploadNote(note, masterKey) } catch (_: Exception) {} } }
    fun sortNotes(notes: List<Note>): List<Note> { val p = notes.filter { it.isPinned }.sortedByDescending { it.timestamp }; val u = notes.filter { !it.isPinned }; return p + when (sortMode) { "created" -> u.sortedByDescending { it.createdAt }; "color" -> u.sortedBy { it.colorHex }; "alpha_az" -> u.sortedBy { (it.title.ifEmpty { it.content }).lowercase() }; "alpha_za" -> u.sortedByDescending { (it.title.ifEmpty { it.content }).lowercase() }; else -> u.sortedByDescending { it.timestamp } } }
    fun getFilteredNotes(): List<Note> {
        val base = when { drawerFilter == "archive" -> allNotes.filter { it.isArchived && !it.isDeleted }; drawerFilter == "trash" -> allNotes.filter { it.isDeleted }; drawerFilter == "calendar" -> allNotes.filter { !it.isDeleted && it.calendarDate == calendarDate }; else -> allNotes.filter { !it.isArchived && !it.isDeleted } }
        return sortNotes(base)
    }

    Crossfade(targetState = currentScreen) { screen ->
    when (screen) {
        "List" -> NoteListScreen(notes = getFilteredNotes(), allNotes = allNotes, viewMode = viewMode, sortMode = sortMode, drawerFilter = drawerFilter, accent = accent, lang = currentLang,
            onAddClick = { type -> selectedNote = Note(type = type, calendarDate = if (drawerFilter == "calendar") calendarDate else ""); currentScreen = if (type == "checklist") "EditChecklist" else "Edit" },
            onNoteClick = { selectedNote = it; currentScreen = if (it.type == "checklist") "EditChecklist" else "Edit" },
            onUpdateData = { updateData(it) }, onViewModeChange = { viewMode = it; storage.saveViewMode(it); scope.launch { CloudSync.uploadSettings(storage) } },
            onSortModeChange = { sortMode = it; storage.saveSortMode(it); scope.launch { CloudSync.uploadSettings(storage) } }, onDrawerFilterChange = { drawerFilter = it },
            onNavigate = { currentScreen = it }, calendarDate = calendarDate, onCalendarDateChange = { calendarDate = it },
            onManualSync = if (storage.getSyncEnabled()) { { onDone -> scope.launch { try { val merged = CloudSync.syncNotes(allNotes, masterKey); allNotes = merged; storage.saveNotes(merged) } catch (_: Exception) {}; onDone() } } } else null)
        "Edit" -> NoteEditScreen(note = selectedNote, accent = accent, lang = currentLang,
            onSave = { note -> if (note.title.isNotBlank() || note.content.isNotBlank()) updateSingleNote(note); currentScreen = "List" },
            onAutoSave = { note -> if (note.title.isNotBlank() || note.content.isNotBlank()) updateSingleNote(note) },
            onDelete = { note -> updateSingleNote(note.copy(isDeleted = true, deletedAt = System.currentTimeMillis())); currentScreen = "List" },
            onArchive = { note -> updateSingleNote(note.copy(isArchived = true)); currentScreen = "List" })
        "EditChecklist" -> ChecklistEditScreen(note = selectedNote, accent = accent, lang = currentLang,
            onSave = { note -> if (note.title.isNotBlank() || note.checklistItems.any { it.text.isNotBlank() }) updateSingleNote(note); currentScreen = "List" },
            onAutoSave = { note -> if (note.title.isNotBlank() || note.checklistItems.any { it.text.isNotBlank() }) updateSingleNote(note) },
            onDelete = { note -> updateSingleNote(note.copy(isDeleted = true, deletedAt = System.currentTimeMillis())); currentScreen = "List" },
            onArchive = { note -> updateSingleNote(note.copy(isArchived = true)); currentScreen = "List" })
        else -> SettingsScreen(appContext = appContext, storage = storage, accent = accent, lang = currentLang, onBack = { currentScreen = "List" },
            onAccentChange = { accentColor = it; storage.saveAccentColor(it); scope.launch { CloudSync.uploadSettings(storage) } },
            onLangChange = { currentLang = it; storage.saveLanguage(it); scope.launch { CloudSync.uploadSettings(storage) } },
            gsc = gsc, onLogout = onLogout, masterKey = masterKey)
    }
    }
}

// ========================== NOT LISTE EKRANI ==========================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteListScreen(
    notes: List<Note>, allNotes: List<Note>, viewMode: String, sortMode: String, drawerFilter: String, accent: Color, lang: String,
    onAddClick: (String) -> Unit, onNoteClick: (Note) -> Unit, onUpdateData: (List<Note>) -> Unit,
    onViewModeChange: (String) -> Unit, onSortModeChange: (String) -> Unit,
    onDrawerFilterChange: (String) -> Unit, onNavigate: (String) -> Unit,
    calendarDate: String, onCalendarDateChange: (String) -> Unit,
    onManualSync: ((onDone: () -> Unit) -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme(); val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed); val scope = rememberCoroutineScope()
    var selectedNotes by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSelectionMode = selectedNotes.isNotEmpty()
    var showNewNoteDialog by remember { mutableStateOf(false) }; var showSortMenu by remember { mutableStateOf(false) }
    var isSearchMode by remember { mutableStateOf(false) }; var searchQuery by remember { mutableStateOf("") }
    var lockDialogNote by remember { mutableStateOf<Note?>(null) }; var pinInput by remember { mutableStateOf("") }; var setupLockNote by remember { mutableStateOf<Note?>(null) }

    BackHandler(enabled = isSelectionMode || isSearchMode) { if (isSelectionMode) selectedNotes = emptySet() else { isSearchMode = false; searchQuery = "" } }

    val displayedNotes = if (isSearchMode && searchQuery.isNotBlank()) notes.filter { it.title.contains(searchQuery, true) || it.content.contains(searchQuery, true) || it.checklistItems.any { i -> i.text.contains(searchQuery, true) } } else notes
    val screenTitle = when { drawerFilter == "archive" -> Lang.get("archive", lang); drawerFilter == "trash" -> Lang.get("trash", lang); drawerFilter == "calendar" -> Lang.get("calendar", lang); else -> "NoteChain" }

    if (lockDialogNote != null) {
        AlertDialog(onDismissRequest = { lockDialogNote = null; pinInput = "" }, title = { Text(Lang.get("unlock", lang)) },
            text = { OutlinedTextField(value = pinInput, onValueChange = { if (it.length <= 4) pinInput = it }, label = { Text("4 Haneli PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)) },
            confirmButton = { Button(onClick = { if (pinInput == lockDialogNote?.pinCode) { val t = lockDialogNote!!; lockDialogNote = null; pinInput = ""; onNoteClick(t) } else Toast.makeText(context, Lang.get("wrong_password", lang), Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text(Lang.get("save", lang)) } },
            dismissButton = { TextButton(onClick = { lockDialogNote = null; pinInput = "" }) { Text(Lang.get("cancel", lang)) } })
    }
    if (setupLockNote != null) {
        AlertDialog(onDismissRequest = { setupLockNote = null; pinInput = "" }, title = { Text(Lang.get("lock", lang)) },
            text = { OutlinedTextField(value = pinInput, onValueChange = { if (it.length <= 4) pinInput = it }, label = { Text("Yeni 4 Haneli PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)) },
            confirmButton = { Button(onClick = { if (pinInput.length == 4) { onUpdateData(allNotes.map { if (it.id == setupLockNote?.id) it.copy(pinCode = pinInput) else it }); setupLockNote = null; pinInput = ""; selectedNotes = emptySet() } else Toast.makeText(context, "4 hane girin", Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text(Lang.get("save", lang)) } },
            dismissButton = { TextButton(onClick = { setupLockNote = null; pinInput = "" }) { Text(Lang.get("cancel", lang)) } })
    }
    if (showNewNoteDialog) {
        AlertDialog(onDismissRequest = { showNewNoteDialog = false }, title = { Text(Lang.get("new_note", lang)) },
            text = { Column {
                Row(Modifier.fillMaxWidth().clickable { showNewNoteDialog = false; onAddClick("text") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Notes, null, tint = accent); Spacer(Modifier.width(16.dp)); Text(Lang.get("text_note", lang), fontSize = 16.sp) }
                Divider()
                Row(Modifier.fillMaxWidth().clickable { showNewNoteDialog = false; onAddClick("checklist") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.CheckBox, null, tint = accent); Spacer(Modifier.width(16.dp)); Text(Lang.get("checklist", lang), fontSize = 16.sp) }
            } }, confirmButton = {}, dismissButton = { TextButton(onClick = { showNewNoteDialog = false }) { Text(Lang.get("cancel", lang)) } })
    }

    val user = FirebaseAuth.getInstance().currentUser
    ModalNavigationDrawer(drawerState = drawerState, drawerContent = {
        ModalDrawerSheet(drawerContainerColor = if (isDark) Color(0xFF1E1E1E) else Color.White) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().background(accent).padding(24.dp)) {
                    Column { Icon(Icons.Filled.AccountCircle, null, Modifier.size(56.dp), tint = Color.White); Spacer(Modifier.height(12.dp))
                        Text(user?.displayName ?: "NoteChain", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                        Text(user?.email ?: "", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f)) }
                }
                Spacer(Modifier.height(8.dp))
                DrawerItem(Icons.Filled.Notes, Lang.get("all_notes", lang), drawerFilter == "all", allNotes.count { !it.isArchived && !it.isDeleted }, isDark, accent) { onDrawerFilterChange("all"); scope.launch { drawerState.close() } }
                DrawerItem(Icons.Filled.CalendarMonth, Lang.get("calendar", lang), drawerFilter == "calendar", 0, isDark, accent) { onDrawerFilterChange("calendar"); if (calendarDate.isEmpty()) onCalendarDateChange(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())); scope.launch { drawerState.close() } }
                DrawerItem(Icons.Filled.Archive, Lang.get("archive", lang), drawerFilter == "archive", allNotes.count { it.isArchived && !it.isDeleted }, isDark, accent) { onDrawerFilterChange("archive"); scope.launch { drawerState.close() } }
                DrawerItem(Icons.Filled.Delete, Lang.get("trash", lang), drawerFilter == "trash", allNotes.count { it.isDeleted }, isDark, accent) { onDrawerFilterChange("trash"); scope.launch { drawerState.close() } }
                Divider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                DrawerItem(Icons.Filled.Settings, Lang.get("settings", lang), false, 0, isDark, accent) { scope.launch { drawerState.close() }; onNavigate("Settings") }
                Spacer(Modifier.height(8.dp))
            }
        }
    }) {
        Scaffold(
            topBar = {
                if (isSelectionMode) TopAppBar(title = { Text("${selectedNotes.size} ${Lang.get("selected", lang)}") }, navigationIcon = { IconButton(onClick = { selectedNotes = emptySet() }) { Icon(Icons.Filled.Close, null) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE)))
                else if (isSearchMode) TopAppBar(title = { OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, placeholder = { Text(Lang.get("search", lang), color = Color.Gray) }, singleLine = true, modifier = Modifier.fillMaxWidth(), colors = TextFieldDefaults.outlinedTextFieldColors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)) }, navigationIcon = { IconButton(onClick = { isSearchMode = false; searchQuery = "" }) { Icon(Icons.Filled.ArrowBack, null) } }, actions = { if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Filled.Clear, null) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE)))
                else TopAppBar(title = { Text(screenTitle, fontWeight = FontWeight.Bold, fontSize = 20.sp) }, navigationIcon = { IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Filled.Menu, null) } }, actions = { IconButton(onClick = { isSearchMode = true }) { Icon(Icons.Filled.Search, null) }; var showViewMenu by remember { mutableStateOf(false) }; Box { IconButton(onClick = { showViewMenu = true }) { Icon(when (viewMode) { "detail_list" -> Icons.Filled.ViewList; "grid" -> Icons.Filled.GridView; "small_grid" -> Icons.Filled.Apps; else -> Icons.Filled.List }, null) }; DropdownMenu(expanded = showViewMenu, onDismissRequest = { showViewMenu = false }) { DropdownMenuItem(text = { Text(Lang.get("view_list", lang)) }, onClick = { onViewModeChange("list"); showViewMenu = false }, leadingIcon = { Icon(Icons.Filled.List, null) }); DropdownMenuItem(text = { Text(Lang.get("view_detail", lang)) }, onClick = { onViewModeChange("detail_list"); showViewMenu = false }, leadingIcon = { Icon(Icons.Filled.ViewList, null) }); DropdownMenuItem(text = { Text(Lang.get("view_grid", lang)) }, onClick = { onViewModeChange("grid"); showViewMenu = false }, leadingIcon = { Icon(Icons.Filled.GridView, null) }); DropdownMenuItem(text = { Text(Lang.get("view_small_grid", lang)) }, onClick = { onViewModeChange("small_grid"); showViewMenu = false }, leadingIcon = { Icon(Icons.Filled.Apps, null) }) } }; if (onManualSync != null) { var isSyncing by remember { mutableStateOf(false) }; IconButton(onClick = { if (!isSyncing) { isSyncing = true; onManualSync { isSyncing = false } } }) { if (isSyncing) CircularProgressIndicator(Modifier.size(20.dp), color = accent, strokeWidth = 2.dp) else Icon(Icons.Filled.Sync, null) } } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE)))
            },
            bottomBar = { if (isSelectionMode) SelectionBottomBar(allNotes, selectedNotes, drawerFilter, accent, lang, onUpdateData, { selectedNotes = emptySet() }, { setupLockNote = it }, context) },
            floatingActionButton = { if (!isSelectionMode && drawerFilter != "trash") FloatingActionButton(onClick = { showNewNoteDialog = true }, containerColor = accent, contentColor = Color.White) { Icon(Icons.Filled.Add, null) } }
        ) { padding ->
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding)) {
                if (drawerFilter == "calendar") CalendarView(calendarDate, { onCalendarDateChange(it) }, allNotes.filter { !it.isDeleted && it.calendarDate.isNotEmpty() }.map { it.calendarDate }.toSet(), isDark, accent)
                Row(Modifier.fillMaxWidth().background(if (isDark) Color(0xFF2A2A2A) else Color(0xFFE8E8E8)).clickable { showSortMenu = true }.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("${when (sortMode) { "created" -> Lang.get("sort_created", lang); "color" -> Lang.get("sort_color", lang); "alpha_az" -> Lang.get("sort_alpha_az", lang); "alpha_za" -> Lang.get("sort_alpha_za", lang); else -> Lang.get("sort_date", lang) }} ▼", fontSize = 12.sp, color = if (isDark) Color.LightGray else Color.DarkGray)
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        DropdownMenuItem(text = { Text(Lang.get("sort_date", lang)) }, onClick = { onSortModeChange("date"); showSortMenu = false }, leadingIcon = { Icon(Icons.Filled.Schedule, null) })
                        DropdownMenuItem(text = { Text(Lang.get("sort_created", lang)) }, onClick = { onSortModeChange("created"); showSortMenu = false }, leadingIcon = { Icon(Icons.Filled.AccessTime, null) })
                        DropdownMenuItem(text = { Text(Lang.get("sort_color", lang)) }, onClick = { onSortModeChange("color"); showSortMenu = false }, leadingIcon = { Icon(Icons.Filled.Palette, null) })
                        DropdownMenuItem(text = { Text(Lang.get("sort_alpha_az", lang)) }, onClick = { onSortModeChange("alpha_az"); showSortMenu = false }, leadingIcon = { Icon(Icons.Filled.SortByAlpha, null) })
                        DropdownMenuItem(text = { Text(Lang.get("sort_alpha_za", lang)) }, onClick = { onSortModeChange("alpha_za"); showSortMenu = false }, leadingIcon = { Icon(Icons.Filled.SortByAlpha, null) })
                    }
                }
                if (displayedNotes.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(when (drawerFilter) { "archive" -> Icons.Filled.Archive; "trash" -> Icons.Filled.Delete; "calendar" -> Icons.Filled.CalendarMonth; else -> Icons.Filled.NoteAdd }, null, Modifier.size(64.dp), tint = Color.Gray); Spacer(Modifier.height(16.dp)); Text(when (drawerFilter) { "archive" -> Lang.get("empty_archive", lang); "trash" -> Lang.get("empty_trash", lang); "calendar" -> Lang.get("no_notes_date", lang); else -> if (isSearchMode) Lang.get("no_results", lang) else Lang.get("add_note_hint", lang) }, color = Color.Gray, fontSize = 16.sp) } }
                } else if (viewMode == "grid" || viewMode == "small_grid") {
                    val columns = if (viewMode == "small_grid") 3 else 2
                    LazyVerticalGrid(columns = GridCells.Fixed(columns), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        gridItems(displayedNotes, key = { it.id }) { note -> GridNoteCard(note, isDark, selectedNotes.contains(note.id), accent, lang, compact = viewMode == "small_grid", onClick = { if (isSelectionMode) selectedNotes = if (selectedNotes.contains(note.id)) selectedNotes - note.id else selectedNotes + note.id else if (drawerFilter == "trash") Toast.makeText(context, "Read-only", Toast.LENGTH_SHORT).show() else if (note.pinCode.isNotEmpty()) lockDialogNote = note else onNoteClick(note) }, onLongClick = { if (!isSelectionMode) selectedNotes = setOf(note.id) }) }
                    }
                } else if (viewMode == "detail_list") {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(displayedNotes, key = { it.id }) { note -> DetailListNoteItem(note, isDark, selectedNotes.contains(note.id), accent, lang, onClick = { if (isSelectionMode) selectedNotes = if (selectedNotes.contains(note.id)) selectedNotes - note.id else selectedNotes + note.id else if (drawerFilter == "trash") Toast.makeText(context, "Read-only", Toast.LENGTH_SHORT).show() else if (note.pinCode.isNotEmpty()) lockDialogNote = note else onNoteClick(note) }, onLongClick = { if (!isSelectionMode) selectedNotes = setOf(note.id) }); Divider(color = if (isDark) Color(0xFF333333) else Color(0xFFE0E0E0), thickness = 0.5.dp) }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(displayedNotes, key = { it.id }) { note -> ListNoteItem(note, isDark, selectedNotes.contains(note.id), accent, lang, onClick = { if (isSelectionMode) selectedNotes = if (selectedNotes.contains(note.id)) selectedNotes - note.id else selectedNotes + note.id else if (drawerFilter == "trash") Toast.makeText(context, "Read-only", Toast.LENGTH_SHORT).show() else if (note.pinCode.isNotEmpty()) lockDialogNote = note else onNoteClick(note) }, onLongClick = { if (!isSelectionMode) selectedNotes = setOf(note.id) }); Divider(color = if (isDark) Color(0xFF333333) else Color(0xFFE0E0E0), thickness = 0.5.dp) }
                    }
                }
            }
        }
    }
}

// ========================== TAKVIM ==========================

@Composable
fun CalendarView(selectedDate: String, onDateSelected: (String) -> Unit, noteDates: Set<String>, isDark: Boolean, accent: Color) {
    val cal = remember { mutableStateOf(Calendar.getInstance()) }
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val year = cal.value.get(Calendar.YEAR); val month = cal.value.get(Calendar.MONTH)
    val monthName = SimpleDateFormat("MMMM yyyy", Locale("tr")).format(cal.value.time)
    val tempCal = Calendar.getInstance().apply { set(year, month, 1) }
    val firstDow = (tempCal.get(Calendar.DAY_OF_WEEK) + 5) % 7; val dim = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val tc = if (isDark) Color.White else Color.Black
    Column(Modifier.fillMaxWidth().background(if (isDark) Color(0xFF1E1E1E) else Color(0xFFE8E8E8))) {
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { cal.value = (cal.value.clone() as Calendar).apply { add(Calendar.MONTH, -1) } }) { Icon(Icons.Filled.ChevronLeft, null, tint = tc) }
            Text(monthName.replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = tc)
            IconButton(onClick = { cal.value = (cal.value.clone() as Calendar).apply { add(Calendar.MONTH, 1) } }) { Icon(Icons.Filled.ChevronRight, null, tint = tc) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) { listOf("Pt","Sa","Ca","Pe","Cu","Ct","Pz").forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold) } }
        for (row in 0 until (firstDow + dim + 6) / 7) { Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) { for (col in 0..6) { val d = row * 7 + col - firstDow + 1
            if (d in 1..dim) { val ds = String.format("%04d-%02d-%02d", year, month + 1, d); val isSel = ds == selectedDate; val isT = ds == today
                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape).background(when { isSel -> accent; isT -> accent.copy(alpha = 0.3f); else -> Color.Transparent }).clickable { onDateSelected(ds) }, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("$d", fontSize = 13.sp, fontWeight = if (isT || isSel) FontWeight.Bold else FontWeight.Normal, color = if (isSel) Color.White else tc); if (noteDates.contains(ds)) Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSel) Color.White else accent)) } }
            } else Spacer(Modifier.weight(1f)) } } }
        Spacer(Modifier.height(4.dp))
    }
}

// ========================== SECIM ALT BAR ==========================

@Composable
fun SelectionBottomBar(notes: List<Note>, sel: Set<String>, filter: String, accent: Color, lang: String, onUpdate: (List<Note>) -> Unit, onClear: () -> Unit, onLock: (Note) -> Unit, ctx: Context) {
    val isDark = isSystemInDarkTheme()
    BottomAppBar(containerColor = if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (filter == "trash") {
                IconButton(onClick = { onUpdate(notes.map { if (sel.contains(it.id)) it.copy(isDeleted = false, deletedAt = 0L) else it }); onClear() }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.Restore, null); Text(Lang.get("restore", lang), fontSize = 10.sp) } }
                IconButton(onClick = { onUpdate(notes.filterNot { sel.contains(it.id) }); onClear() }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.DeleteForever, null); Text(Lang.get("perm_delete", lang), fontSize = 9.sp) } }
            } else if (filter == "archive") {
                IconButton(onClick = { onUpdate(notes.map { if (sel.contains(it.id)) it.copy(isArchived = false) else it }); onClear() }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.Unarchive, null); Text(Lang.get("unarchive", lang), fontSize = 10.sp) } }
                IconButton(onClick = { onUpdate(notes.map { if (sel.contains(it.id)) it.copy(isDeleted = true, deletedAt = System.currentTimeMillis()) else it }); onClear() }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.Delete, null); Text(Lang.get("delete", lang), fontSize = 10.sp) } }
            } else {
                IconButton(onClick = { onUpdate(notes.map { if (sel.contains(it.id)) it.copy(isDeleted = true, deletedAt = System.currentTimeMillis()) else it }); onClear() }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.Delete, null); Text(Lang.get("delete", lang), fontSize = 10.sp) } }
                var scm by remember { mutableStateOf(false) }
                Box { IconButton(onClick = { scm = true }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.Palette, null); Text(Lang.get("color", lang), fontSize = 10.sp) } }
                    DropdownMenu(expanded = scm, onDismissRequest = { scm = false }) { NoteColors.forEachIndexed { i, c -> DropdownMenuItem(text = { Text(NoteColorNames[i]) }, onClick = { onUpdate(notes.map { if (sel.contains(it.id)) it.copy(colorHex = c) else it }); onClear(); scm = false }, leadingIcon = { Box(Modifier.size(20.dp).clip(CircleShape).background(Color(c)).border(1.dp, Color.Gray, CircleShape)) }) } } }
                IconButton(onClick = { val sn = notes.filter { sel.contains(it.id) }; val t = sn.joinToString("\n\n") { "${it.title}\n${if (it.type == "checklist") it.checklistItems.joinToString("\n") { i -> (if (i.isChecked) "[x] " else "[ ] ") + i.text } else it.content}" }; ctx.startActivity(Intent.createChooser(Intent().apply { action = Intent.ACTION_SEND; putExtra(Intent.EXTRA_TEXT, t); type = "text/plain" }, Lang.get("share", lang))); onClear() }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.Share, null); Text(Lang.get("share", lang), fontSize = 10.sp) } }
                var smm by remember { mutableStateOf(false) }
                Box { IconButton(onClick = { smm = true }) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Filled.MoreVert, null); Text(Lang.get("more", lang), fontSize = 10.sp) } }
                    DropdownMenu(expanded = smm, onDismissRequest = { smm = false }) {
                        val ap = sel.all { id -> notes.find { it.id == id }?.isPinned == true }
                        DropdownMenuItem(text = { Text(if (ap) Lang.get("unpin", lang) else Lang.get("pin", lang)) }, onClick = { onUpdate(notes.map { if (sel.contains(it.id)) it.copy(isPinned = !ap) else it }); onClear(); smm = false }, leadingIcon = { Icon(Icons.Filled.PushPin, null) })
                        DropdownMenuItem(text = { Text(Lang.get("lock", lang)) }, onClick = { if (sel.size == 1) notes.find { it.id == sel.first() }?.let { onLock(it) }; smm = false }, leadingIcon = { Icon(Icons.Filled.Lock, null) })
                        DropdownMenuItem(text = { Text(Lang.get("archive", lang)) }, onClick = { onUpdate(notes.map { if (sel.contains(it.id)) it.copy(isArchived = true) else it }); onClear(); smm = false }, leadingIcon = { Icon(Icons.Filled.Archive, null) })
                    } }
            }
        }
    }
}

// ========================== LISTE & GRID ==========================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListNoteItem(note: Note, isDark: Boolean, isSelected: Boolean, accent: Color, lang: String, onClick: () -> Unit, onLongClick: () -> Unit) {
    val tc = if (isDark) Color.White else Color.Black
    Row(Modifier.fillMaxWidth().height(60.dp).background(if (isSelected) accent.copy(alpha = 0.15f) else Color.Transparent).combinedClickable(onClick = onClick, onLongClick = onLongClick), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(if (note.colorHex == 0xFFFFFFFFL && isDark) Color.DarkGray else Color(note.colorHex))); Spacer(Modifier.width(12.dp))
        if (note.isPinned) { Icon(Icons.Filled.PushPin, null, tint = accent, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
        Icon(if (note.type == "checklist") Icons.Filled.CheckBox else Icons.Filled.Notes, null, tint = Color.Gray, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(note.title.ifEmpty { if (note.pinCode.isNotEmpty()) Lang.get("locked_note", lang) else if (note.type == "checklist") note.checklistItems.firstOrNull { it.text.isNotBlank() }?.text ?: Lang.get("empty_list", lang) else note.content.take(50) }, fontSize = 15.sp, color = tc, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
            if (note.type == "checklist" && note.pinCode.isEmpty()) { val t = note.checklistItems.size; val c = note.checklistItems.count { it.isChecked }; if (t > 0) Text("$c/$t ${Lang.get("completed", lang)}", fontSize = 11.sp, color = Color.Gray) }
        }
        if (note.reminder.enabled) { Icon(Icons.Filled.Alarm, null, tint = Color(0xFFFFA726), modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
        if (note.pinCode.isNotEmpty()) { Icon(Icons.Filled.Lock, null, tint = Color.Gray, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(6.dp)) }
        Text(note.date, fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(end = 12.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailListNoteItem(note: Note, isDark: Boolean, isSelected: Boolean, accent: Color, lang: String, onClick: () -> Unit, onLongClick: () -> Unit) {
    val tc = if (isDark) Color.White else Color.Black
    Row(Modifier.fillMaxWidth().background(if (isSelected) accent.copy(alpha = 0.15f) else Color.Transparent).combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.width(5.dp).height(72.dp).background(if (note.colorHex == 0xFFFFFFFFL && isDark) Color.DarkGray else Color(note.colorHex))); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.isPinned) { Icon(Icons.Filled.PushPin, null, tint = accent, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
                Text(note.title.ifEmpty { if (note.pinCode.isNotEmpty()) Lang.get("locked_note", lang) else if (note.type == "checklist") note.checklistItems.firstOrNull { it.text.isNotBlank() }?.text ?: Lang.get("empty_list", lang) else note.content.take(50) }, fontSize = 15.sp, color = tc, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                if (note.reminder.enabled) { Spacer(Modifier.width(4.dp)); Icon(Icons.Filled.Alarm, null, tint = Color(0xFFFFA726), modifier = Modifier.size(14.dp)) }
                if (note.pinCode.isNotEmpty()) { Spacer(Modifier.width(4.dp)); Icon(Icons.Filled.Lock, null, tint = Color.Gray, modifier = Modifier.size(14.dp)) }
            }
            Spacer(Modifier.height(2.dp))
            if (note.pinCode.isNotEmpty()) {
                Text(Lang.get("content_hidden", lang), fontSize = 12.sp, color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis)
            } else if (note.type == "checklist") {
                val preview = note.checklistItems.take(3).joinToString(", ") { (if (it.isChecked) "✓ " else "○ ") + it.text }
                Text(preview, fontSize = 12.sp, color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis)
            } else if (note.content.isNotBlank()) {
                Text(note.content, fontSize = 12.sp, color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            Text(note.date, fontSize = 10.sp, color = Color.Gray.copy(alpha = 0.7f))
        }
        Spacer(Modifier.width(12.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GridNoteCard(note: Note, isDark: Boolean, isSelected: Boolean, accent: Color, lang: String, compact: Boolean = false, onClick: () -> Unit, onLongClick: () -> Unit) {
    val cc = if (note.colorHex == 0xFFFFFFFFL) { if (isDark) Color(0xFF2A2A2A) else Color.White } else Color(note.colorHex)
    val tc = if (note.colorHex == 0xFFFFFFFFL) { if (isDark) Color.White else Color.Black } else Color.Black
    val minH = if (compact) 80.dp else 100.dp; val maxH = if (compact) 140.dp else 180.dp
    Card(Modifier.fillMaxWidth().heightIn(min = minH, max = maxH).border(2.dp, if (isSelected) accent else Color.Transparent, RoundedCornerShape(8.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = cc), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxSize().padding(if (compact) 8.dp else 12.dp)) {
            if (note.isPinned) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.PushPin, null, tint = accent, modifier = Modifier.size(if (compact) 10.dp else 12.dp)); Spacer(Modifier.width(4.dp)); Text(Lang.get("pinned", lang), fontSize = if (compact) 8.sp else 10.sp, color = accent) }; Spacer(Modifier.height(2.dp)) }
            if (note.title.isNotBlank()) { Text(note.title, fontWeight = FontWeight.Bold, fontSize = if (compact) 12.sp else 14.sp, color = tc, maxLines = 1, overflow = TextOverflow.Ellipsis); Spacer(Modifier.height(4.dp)) }
            if (note.pinCode.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Lock, null, tint = tc, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)); Text(Lang.get("content_hidden", lang), fontSize = if (compact) 10.sp else 12.sp, color = tc.copy(alpha = 0.7f)) }
            else if (note.type == "checklist") { val maxItems = if (compact) 2 else 4; note.checklistItems.take(maxItems).forEach { item -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (item.isChecked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank, null, tint = tc.copy(alpha = 0.6f), modifier = Modifier.size(if (compact) 12.dp else 14.dp)); Spacer(Modifier.width(4.dp)); Text(item.text, fontSize = if (compact) 10.sp else 12.sp, color = tc.copy(alpha = if (item.isChecked) 0.4f else 0.7f), maxLines = 1, textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None) } }; if (note.checklistItems.size > maxItems) Text("+${note.checklistItems.size - maxItems}", fontSize = if (compact) 9.sp else 11.sp, color = tc.copy(alpha = 0.5f)) }
            else Text(note.content, fontSize = if (compact) 10.sp else 12.sp, color = tc.copy(alpha = 0.7f), maxLines = if (compact) 3 else 5, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f)); Row(verticalAlignment = Alignment.CenterVertically) { Text(note.date, fontSize = if (compact) 8.sp else 10.sp, color = tc.copy(alpha = 0.5f)); if (note.reminder.enabled) { Spacer(Modifier.width(4.dp)); Icon(Icons.Filled.Alarm, null, tint = Color(0xFFFFA726), modifier = Modifier.size(if (compact) 8.dp else 10.dp)) } }
        }
    }
}

// ========================== METIN NOT DUZENLEME ==========================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun NoteEditScreen(note: Note?, accent: Color, lang: String, onSave: (Note) -> Unit, onAutoSave: (Note) -> Unit, onDelete: (Note) -> Unit, onArchive: (Note) -> Unit) {
    var title by remember { mutableStateOf(note?.title ?: "") }; var content by remember { mutableStateOf(note?.content ?: "") }
    var selectedColor by remember { mutableStateOf(note?.colorHex ?: 0xFFFFFFFF) }; var showMenu by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }; var reminder by remember { mutableStateOf(note?.reminder ?: Reminder()) }
    val isNewNote = note?.title.isNullOrEmpty() && note?.content.isNullOrEmpty()
    var isEditing by remember { mutableStateOf(isNewNote) }
    val isDark = isSystemInDarkTheme(); val context = LocalContext.current; val lo = LocalLifecycleOwner.current
    val contentFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val tbc = if (selectedColor == 0xFFFFFFFFL) { if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE) } else Color(selectedColor)
    val ctc = if (selectedColor == 0xFFFFFFFFL) { if (isDark) Color.White else Color.Black } else Color.Black
    val bgc = if (selectedColor == 0xFFFFFFFFL) { if (isDark) Color(0xFF121212) else Color(0xFFF5F5F5) } else Color(selectedColor)

    fun buildNote(): Note = Note(id = note?.id ?: UUID.randomUUID().toString(), title = title, content = content, type = "text", date = SimpleDateFormat("dd MMM", Locale("tr")).format(Date()), colorHex = selectedColor, isPinned = note?.isPinned ?: false, pinCode = note?.pinCode ?: "", isArchived = note?.isArchived ?: false, calendarDate = note?.calendarDate ?: "", reminder = reminder, timestamp = System.currentTimeMillis(), createdAt = note?.createdAt ?: System.currentTimeMillis())
    DisposableEffect(lo) { val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_PAUSE) { onAutoSave(buildNote()); Toast.makeText(context, "NoteChain ${Lang.get("saved", lang)}", Toast.LENGTH_SHORT).show() } }; lo.lifecycle.addObserver(obs); onDispose { lo.lifecycle.removeObserver(obs) } }
    if (showReminderDialog) ReminderDialog(reminder, accent, lang, isDark, { showReminderDialog = false }) { r -> reminder = r; showReminderDialog = false; val n = buildNote(); if (r.enabled) scheduleReminder(context, n) else cancelReminder(context, n) }

    // Editing açıldığında content'e focus ver
    LaunchedEffect(isEditing) { if (isEditing && !isNewNote) { try { contentFocusRequester.requestFocus(); keyboardController?.show() } catch (_: Exception) {} } }

    BackHandler { Toast.makeText(context, "NoteChain ${Lang.get("saved", lang)} ✓", Toast.LENGTH_SHORT).show(); onSave(buildNote()) }
    Scaffold(
        topBar = { TopAppBar(title = { }, navigationIcon = { IconButton(onClick = { Toast.makeText(context, "NoteChain ${Lang.get("saved", lang)} ✓", Toast.LENGTH_SHORT).show(); onSave(buildNote()) }) { Icon(Icons.Filled.ArrowBack, null, tint = ctc) } },
            actions = {
                IconButton(onClick = { isEditing = !isEditing; if (!isEditing) keyboardController?.hide() }) { Icon(if (isEditing) Icons.Filled.EditOff else Icons.Filled.Edit, null, tint = if (isEditing) accent else ctc) }
                IconButton(onClick = { showReminderDialog = true }) { Icon(Icons.Filled.Alarm, null, tint = if (reminder.enabled) Color(0xFFFFA726) else ctc) }
                Box { IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreVert, null, tint = ctc) }; DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text(Lang.get("share", lang)) }, onClick = { showMenu = false; context.startActivity(Intent.createChooser(Intent().apply { action = Intent.ACTION_SEND; putExtra(Intent.EXTRA_TEXT, "$title\n$content"); type = "text/plain" }, Lang.get("share", lang))) }, leadingIcon = { Icon(Icons.Filled.Share, null) })
                    DropdownMenuItem(text = { Text(Lang.get("archive", lang)) }, onClick = { showMenu = false; onArchive(buildNote()) }, leadingIcon = { Icon(Icons.Filled.Archive, null) })
                    DropdownMenuItem(text = { Text(Lang.get("delete", lang)) }, onClick = { showMenu = false; onDelete(buildNote()) }, leadingIcon = { Icon(Icons.Filled.Delete, null) })
                } } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = tbc)) },
        bottomBar = { if (isEditing) Surface(color = if (isDark) Color(0xFF1E1E1E) else Color(0xFFEEEEEE), shadowElevation = 8.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) { NoteColors.forEach { cv -> val ic = selectedColor == cv; Box(Modifier.size(if (ic) 36.dp else 30.dp).clip(CircleShape).background(Color(cv)).border(BorderStroke(if (ic) 3.dp else 1.dp, if (ic) accent else Color.Gray.copy(alpha = 0.5f)), CircleShape).clickable { selectedColor = cv }) } }
        } }
    ) { p ->
        Column(Modifier.fillMaxSize().background(bgc).padding(p).then(
            if (!isEditing) Modifier.pointerInput(Unit) { detectTapGestures(onDoubleTap = { isEditing = true }) } else Modifier
        )) {
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), placeholder = { Text(Lang.get("title", lang), color = Color.Gray) }, readOnly = !isEditing, colors = TextFieldDefaults.outlinedTextFieldColors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedTextColor = ctc, unfocusedTextColor = ctc), textStyle = androidx.compose.ui.text.TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold))
            OutlinedTextField(value = content, onValueChange = { content = it }, modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp).focusRequester(contentFocusRequester), placeholder = { Text(Lang.get("write_note", lang), color = Color.Gray) }, readOnly = !isEditing, colors = TextFieldDefaults.outlinedTextFieldColors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedTextColor = ctc, unfocusedTextColor = ctc))
        }
    }
}

// ========================== CHECKLIST DUZENLEME ==========================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun ChecklistEditScreen(note: Note?, accent: Color, lang: String, onSave: (Note) -> Unit, onAutoSave: (Note) -> Unit, onDelete: (Note) -> Unit, onArchive: (Note) -> Unit) {
    var title by remember { mutableStateOf(note?.title ?: "") }
    var items by remember { mutableStateOf(if (note?.checklistItems?.isNotEmpty() == true) note.checklistItems else listOf(ChecklistItem())) }
    var selectedColor by remember { mutableStateOf(note?.colorHex ?: 0xFFFFFFFF) }; var showMenu by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }; var reminder by remember { mutableStateOf(note?.reminder ?: Reminder()) }
    val isNewNote = note?.title.isNullOrEmpty() && (note?.checklistItems?.all { it.text.isBlank() } != false)
    var isEditing by remember { mutableStateOf(isNewNote) }
    val isDark = isSystemInDarkTheme(); val context = LocalContext.current; val lo = LocalLifecycleOwner.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val tbc = if (selectedColor == 0xFFFFFFFFL) { if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE) } else Color(selectedColor)
    val ctc = if (selectedColor == 0xFFFFFFFFL) { if (isDark) Color.White else Color.Black } else Color.Black
    val bgc = if (selectedColor == 0xFFFFFFFFL) { if (isDark) Color(0xFF121212) else Color(0xFFF5F5F5) } else Color(selectedColor)

    fun buildNote(): Note = Note(id = note?.id ?: UUID.randomUUID().toString(), title = title, type = "checklist", checklistItems = items.filter { it.text.isNotBlank() }, date = SimpleDateFormat("dd MMM", Locale("tr")).format(Date()), colorHex = selectedColor, isPinned = note?.isPinned ?: false, pinCode = note?.pinCode ?: "", isArchived = note?.isArchived ?: false, calendarDate = note?.calendarDate ?: "", reminder = reminder, timestamp = System.currentTimeMillis(), createdAt = note?.createdAt ?: System.currentTimeMillis())
    DisposableEffect(lo) { val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_PAUSE) { onAutoSave(buildNote()); Toast.makeText(context, "NoteChain ${Lang.get("saved", lang)}", Toast.LENGTH_SHORT).show() } }; lo.lifecycle.addObserver(obs); onDispose { lo.lifecycle.removeObserver(obs) } }
    if (showReminderDialog) ReminderDialog(reminder, accent, lang, isDark, { showReminderDialog = false }) { r -> reminder = r; showReminderDialog = false; val n = buildNote(); if (r.enabled) scheduleReminder(context, n) else cancelReminder(context, n) }
    BackHandler { Toast.makeText(context, "NoteChain ${Lang.get("saved", lang)} ✓", Toast.LENGTH_SHORT).show(); onSave(buildNote()) }
    Scaffold(
        topBar = { TopAppBar(title = { }, navigationIcon = { IconButton(onClick = { Toast.makeText(context, "NoteChain ${Lang.get("saved", lang)} ✓", Toast.LENGTH_SHORT).show(); onSave(buildNote()) }) { Icon(Icons.Filled.ArrowBack, null, tint = ctc) } },
            actions = {
                IconButton(onClick = { isEditing = !isEditing; if (!isEditing) keyboardController?.hide() }) { Icon(if (isEditing) Icons.Filled.EditOff else Icons.Filled.Edit, null, tint = if (isEditing) accent else ctc) }
                IconButton(onClick = { showReminderDialog = true }) { Icon(Icons.Filled.Alarm, null, tint = if (reminder.enabled) Color(0xFFFFA726) else ctc) }
                Box { IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreVert, null, tint = ctc) }; DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text(Lang.get("share", lang)) }, onClick = { showMenu = false; val t = "$title\n${items.joinToString("\n") { (if (it.isChecked) "[x] " else "[ ] ") + it.text }}"; context.startActivity(Intent.createChooser(Intent().apply { action = Intent.ACTION_SEND; putExtra(Intent.EXTRA_TEXT, t); type = "text/plain" }, Lang.get("share", lang))) }, leadingIcon = { Icon(Icons.Filled.Share, null) })
                    DropdownMenuItem(text = { Text(Lang.get("archive", lang)) }, onClick = { showMenu = false; onArchive(buildNote()) }, leadingIcon = { Icon(Icons.Filled.Archive, null) })
                    DropdownMenuItem(text = { Text(Lang.get("delete", lang)) }, onClick = { showMenu = false; onDelete(buildNote()) }, leadingIcon = { Icon(Icons.Filled.Delete, null) })
                } } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = tbc)) },
        bottomBar = { if (isEditing) Surface(color = if (isDark) Color(0xFF1E1E1E) else Color(0xFFEEEEEE), shadowElevation = 8.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) { NoteColors.forEach { cv -> val ic = selectedColor == cv; Box(Modifier.size(if (ic) 36.dp else 30.dp).clip(CircleShape).background(Color(cv)).border(BorderStroke(if (ic) 3.dp else 1.dp, if (ic) accent else Color.Gray.copy(alpha = 0.5f)), CircleShape).clickable { selectedColor = cv }) } }
        } }
    ) { p ->
        Column(Modifier.fillMaxSize().background(bgc).padding(p).then(
            if (!isEditing) Modifier.pointerInput(Unit) { detectTapGestures(onDoubleTap = { isEditing = true }) } else Modifier
        )) {
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), placeholder = { Text(Lang.get("title", lang), color = Color.Gray) }, readOnly = !isEditing, colors = TextFieldDefaults.outlinedTextFieldColors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedTextColor = ctc, unfocusedTextColor = ctc), textStyle = androidx.compose.ui.text.TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold))
            LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp)) {
                items(items.size) { idx -> val item = items[idx]
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Checkbox(checked = item.isChecked, onCheckedChange = { ch -> items = items.toMutableList().also { it[idx] = item.copy(isChecked = ch) } }, colors = CheckboxDefaults.colors(checkedColor = accent, uncheckedColor = Color.Gray))
                        OutlinedTextField(value = item.text, onValueChange = { nt -> items = items.toMutableList().also { it[idx] = item.copy(text = nt) } }, modifier = Modifier.weight(1f), placeholder = { Text(Lang.get("item", lang), color = Color.Gray) }, singleLine = true, readOnly = !isEditing,
                            colors = TextFieldDefaults.outlinedTextFieldColors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedTextColor = ctc, unfocusedTextColor = ctc),
                            textStyle = androidx.compose.ui.text.TextStyle(textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None, color = if (item.isChecked) ctc.copy(alpha = 0.5f) else ctc),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { if (idx == items.size - 1) items = items + ChecklistItem() }))
                        if (isEditing && items.size > 1) IconButton(onClick = { items = items.toMutableList().also { it.removeAt(idx) } }, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.Close, null, tint = Color.Gray, modifier = Modifier.size(16.dp)) }
                    }
                }
                if (isEditing) item { Row(Modifier.fillMaxWidth().clickable { items = items + ChecklistItem() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Add, null, tint = accent); Spacer(Modifier.width(8.dp)); Text(Lang.get("add_item", lang), color = accent) } }
            }
        }
    }
}

// ========================== HATIRLATICI DIALOG ==========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDialog(reminder: Reminder, accent: Color, lang: String, isDark: Boolean, onDismiss: () -> Unit, onSave: (Reminder) -> Unit) {
    val context = LocalContext.current
    val cal = remember { mutableStateOf(Calendar.getInstance().apply { if (reminder.timeMillis > 0) timeInMillis = reminder.timeMillis else { add(Calendar.HOUR_OF_DAY, 1); set(Calendar.MINUTE, 0) } }) }
    var selType by remember { mutableStateOf(reminder.type) }
    val errColor = if (isDark) Color(0xFFFF6B6B) else Color.Red
    val tc = if (isDark) Color.White else Color.Black

    fun showDatePicker() {
        DatePickerDialog(context, { _, y, m, d -> cal.value = (cal.value.clone() as Calendar).apply { set(Calendar.YEAR, y); set(Calendar.MONTH, m); set(Calendar.DAY_OF_MONTH, d) } },
            cal.value.get(Calendar.YEAR), cal.value.get(Calendar.MONTH), cal.value.get(Calendar.DAY_OF_MONTH)).show()
    }
    fun showTimePicker() {
        TimePickerDialog(context, { _, h, m -> cal.value = (cal.value.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m) } },
            cal.value.get(Calendar.HOUR_OF_DAY), cal.value.get(Calendar.MINUTE), true).show()
    }

    AlertDialog(onDismissRequest = onDismiss, title = { Text(Lang.get("reminder", lang)) },
        text = { Column {
            // Tarih bölümü
            Text(Lang.get("date_label", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tc)
            Spacer(Modifier.height(6.dp))
            // Seçili tarih - tıklanabilir
            Card(Modifier.fillMaxWidth().clickable { showDatePicker() }, colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF2A2A2A) else Color(0xFFF0F0F0))) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = accent, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr")).format(cal.value.time), fontSize = 15.sp, color = tc, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Edit, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            // Hızlı tarih butonları
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(0 to "Bugun", 1 to "Yarin", 7 to "+7 Gun").forEach { (d, l) ->
                    TextButton(onClick = { cal.value = Calendar.getInstance().apply { if (d > 0) add(Calendar.DAY_OF_YEAR, d); set(Calendar.HOUR_OF_DAY, cal.value.get(Calendar.HOUR_OF_DAY)); set(Calendar.MINUTE, cal.value.get(Calendar.MINUTE)) } }) { Text(l, fontSize = 12.sp, color = accent) }
                }
            }

            Spacer(Modifier.height(12.dp))
            // Saat bölümü
            Text(Lang.get("time_label", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tc)
            Spacer(Modifier.height(6.dp))
            // Seçili saat - tıklanabilir
            Card(Modifier.fillMaxWidth().clickable { showTimePicker() }, colors = CardDefaults.cardColors(containerColor = if (isDark) Color(0xFF2A2A2A) else Color(0xFFF0F0F0))) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccessTime, null, tint = accent, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.value.time), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = tc, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Edit, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            // Hızlı saat butonları
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(8 to "08:00", 12 to "12:00", 15 to "15:00", 18 to "18:00", 21 to "21:00").forEach { (h, l) ->
                    TextButton(onClick = { cal.value = (cal.value.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, 0) } }) { Text(l, fontSize = 11.sp, color = accent) }
                }
            }

            Spacer(Modifier.height(12.dp))
            // Tekrar bölümü
            Text(Lang.get("repeat", lang), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tc)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("once" to Lang.get("once", lang), "daily" to Lang.get("daily", lang), "weekly" to Lang.get("weekly", lang)).forEach { (t, l) ->
                    FilterChip(selected = selType == t, onClick = { selType = t }, label = { Text(l, fontSize = 12.sp) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.2f)))
                }
            }
        } },
        confirmButton = { Button(onClick = { onSave(Reminder(true, cal.value.timeInMillis, selType)) }, colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text(Lang.get("save", lang)) } },
        dismissButton = { Row { if (reminder.enabled) TextButton(onClick = { onSave(Reminder(false)) }) { Text(Lang.get("remove", lang), color = errColor) }; TextButton(onClick = onDismiss) { Text(Lang.get("cancel", lang)) } } })
}

// ========================== AYARLAR ==========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(appContext: Context, storage: LocalStorage, accent: Color, lang: String, onBack: () -> Unit, onAccentChange: (Long) -> Unit, onLangChange: (String) -> Unit, gsc: GoogleSignInClient, onLogout: () -> Unit, masterKey: SecretKey) {
    val isDark = isSystemInDarkTheme(); val bgc = if (isDark) Color(0xFF121212) else Color(0xFFF5F5F5); val tc = if (isDark) Color.White else Color.Black; val cc = if (isDark) Color(0xFF1E1E1E) else Color.White
    val errColor = if (isDark) Color(0xFFFF6B6B) else Color.Red
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    var showAccentPicker by remember { mutableStateOf(false) }; var showLogoutConfirm by remember { mutableStateOf(false) }
    var showLangPicker by remember { mutableStateOf(false) }; var showPasswordChange by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }; var isDeleting by remember { mutableStateOf(false) }
    var syncEnabled by remember { mutableStateOf(storage.getSyncEnabled()) }
    val user = FirebaseAuth.getInstance().currentUser
    BackHandler { onBack() }

    // Dil secici
    if (showLangPicker) AlertDialog(onDismissRequest = { showLangPicker = false }, title = { Text(Lang.get("language", lang)) },
        text = { Column { listOf("en" to "English", "tr" to "Turkce", "es" to "Espanol", "fr" to "Francais", "de" to "Deutsch").forEach { (code, name) ->
            Row(Modifier.fillMaxWidth().clickable { onLangChange(code); showLangPicker = false }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = lang == code, onClick = null); Spacer(Modifier.width(12.dp)); Text(name, fontSize = 16.sp, color = tc) }
        } } }, confirmButton = {}, dismissButton = { TextButton(onClick = { showLangPicker = false }) { Text(Lang.get("cancel", lang)) } })

    // Accent secici
    if (showAccentPicker) AlertDialog(onDismissRequest = { showAccentPicker = false }, title = { Text(Lang.get("theme_color", lang)) },
        text = { Column { AccentColors.forEach { (cv, name) -> Row(Modifier.fillMaxWidth().clickable { onAccentChange(cv); showAccentPicker = false }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(Color(cv)).border(BorderStroke(if (accent == Color(cv)) 3.dp else 0.dp, if (isDark) Color.White else Color.Black), CircleShape)); Spacer(Modifier.width(16.dp))
            Text(name, fontSize = 16.sp, color = tc, fontWeight = if (accent == Color(cv)) FontWeight.Bold else FontWeight.Normal); if (accent == Color(cv)) { Spacer(Modifier.weight(1f)); Icon(Icons.Filled.Check, null, tint = Color(cv)) }
        } } } }, confirmButton = {}, dismissButton = { TextButton(onClick = { showAccentPicker = false }) { Text(Lang.get("cancel", lang)) } })

    // Sifre degistir
    if (showPasswordChange) {
        var currentPass by remember { mutableStateOf("") }; var newPass by remember { mutableStateOf("") }; var confirmPass by remember { mutableStateOf("") }; var errorMsg by remember { mutableStateOf("") }; var isLoading by remember { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { showPasswordChange = false }, title = { Text(Lang.get("change_password", lang)) },
            text = { Column {
                OutlinedTextField(value = currentPass, onValueChange = { currentPass = it; errorMsg = "" }, label = { Text(Lang.get("current_password", lang)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = newPass, onValueChange = { newPass = it; errorMsg = "" }, label = { Text(Lang.get("new_password", lang)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = confirmPass, onValueChange = { confirmPass = it; errorMsg = "" }, label = { Text(Lang.get("confirm_password", lang)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                if (errorMsg.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text(errorMsg, color = errColor, fontSize = 13.sp) }
            } },
            confirmButton = { Button(onClick = {
                if (newPass.length < 4) { errorMsg = Lang.get("password_min", lang); return@Button }
                if (newPass != confirmPass) { errorMsg = Lang.get("passwords_not_match", lang); return@Button }
                isLoading = true
                scope.launch {
                    try {
                        val profile = CloudSync.getProfile()!!
                        val oldSalt = Base64.decode(profile["salt"] as String, Base64.NO_WRAP)
                        val oldKey = CryptoManager.deriveKey(currentPass, oldSalt)
                        if (CryptoManager.hashKey(oldKey) != profile["keyHash"]) { errorMsg = Lang.get("wrong_password", lang); isLoading = false; return@launch }
                        // Yeni key olustur
                        val newSalt = CryptoManager.generateSalt(); val newKey = CryptoManager.deriveKey(newPass, newSalt)
                        // Tum notlari yeni key ile yeniden sifrele
                        val notes = CloudSync.downloadNotes(oldKey)
                        CloudSync.saveProfile(mapOf("salt" to Base64.encodeToString(newSalt, Base64.NO_WRAP), "keyHash" to CryptoManager.hashKey(newKey)))
                        CloudSync.uploadAllNotes(notes, newKey)
                        Toast.makeText(context, Lang.get("password_changed", lang), Toast.LENGTH_SHORT).show()
                        showPasswordChange = false
                    } catch (e: Exception) { errorMsg = "Hata: ${e.message}"; isLoading = false }
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = accent), enabled = !isLoading) {
                if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White) else Text(Lang.get("save", lang))
            } },
            dismissButton = { TextButton(onClick = { showPasswordChange = false }) { Text(Lang.get("cancel", lang)) } })
    }

    // Hesap sil
    if (showDeleteAccount) AlertDialog(onDismissRequest = { if (!isDeleting) showDeleteAccount = false }, title = { Text(Lang.get("delete_account", lang)) },
        text = { if (isDeleting) { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(24.dp), color = errColor); Spacer(Modifier.width(12.dp)); Text(Lang.get("deleting", lang)) } } else Text(Lang.get("delete_account_confirm", lang)) },
        confirmButton = { if (!isDeleting) Button(onClick = {
            isDeleting = true
            scope.launch {
                try {
                    val uid = user?.uid ?: return@launch
                    // 1. Firebase'den tum notlari ve profili sil
                    CloudSync.deleteAllUserData()
                    // 2. Lokal verileri sil (hem mevcut prefs hem de static cleanup)
                    storage.clearAll()
                    LocalStorage.deleteUserData(appContext, uid)
                    // 3. Firebase Auth'dan kullaniciyi sil
                    user.delete().await()
                    // 4. Cikis
                    showDeleteAccount = false; isDeleting = false; onLogout()
                } catch (e: Exception) {
                    Toast.makeText(context, "Hata: ${e.message}", Toast.LENGTH_SHORT).show(); isDeleting = false
                }
            }
        }, colors = ButtonDefaults.buttonColors(containerColor = errColor)) { Text(Lang.get("delete", lang)) } },
        dismissButton = { if (!isDeleting) TextButton(onClick = { showDeleteAccount = false }) { Text(Lang.get("cancel", lang)) } })

    // Cikis
    if (showLogoutConfirm) AlertDialog(onDismissRequest = { showLogoutConfirm = false }, title = { Text(Lang.get("logout", lang)) },
        text = { Text(Lang.get("logout_confirm", lang)) },
        confirmButton = { Button(onClick = { showLogoutConfirm = false; onLogout() }, colors = ButtonDefaults.buttonColors(containerColor = errColor)) { Text(Lang.get("logout", lang)) } },
        dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text(Lang.get("cancel", lang)) } })

    Scaffold(topBar = { TopAppBar(title = { Text(Lang.get("settings", lang), color = tc) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, null) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = if (isDark) Color(0xFF212121) else Color(0xFFEEEEEE))) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().background(bgc).padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Hesap bilgisi
            item { Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cc)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.AccountCircle, null, Modifier.size(48.dp), tint = accent); Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) { Text(user?.displayName ?: "User", fontWeight = FontWeight.Bold, color = tc); Text(user?.email ?: "", fontSize = 12.sp, color = Color.Gray); Text("AES-256 Encryption", fontSize = 11.sp, color = accent) }
                    Icon(Icons.Filled.VerifiedUser, null, tint = accent, modifier = Modifier.size(20.dp)) }
            } }
            item { Text(Lang.get("appearance", lang), fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Bold) }
            // Tema rengi
            item { Card(Modifier.fillMaxWidth().clickable { showAccentPicker = true }, colors = CardDefaults.cardColors(containerColor = cc)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(24.dp).clip(CircleShape).background(accent)); Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f)) { Text(Lang.get("theme_color", lang), color = tc, fontSize = 15.sp); Text(Lang.get("change_accent", lang), color = Color.Gray, fontSize = 12.sp) }; Icon(Icons.Filled.ChevronRight, null, tint = Color.Gray) }
            } }
            // Dil
            item { Card(Modifier.fillMaxWidth().clickable { showLangPicker = true }, colors = CardDefaults.cardColors(containerColor = cc)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Language, null, tint = Color.Gray, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f)) { Text(Lang.get("language", lang), color = tc, fontSize = 15.sp); Text(lang.uppercase(), color = Color.Gray, fontSize = 12.sp) }; Icon(Icons.Filled.ChevronRight, null, tint = Color.Gray) }
            } }
            // Guvenlik
            item { Spacer(Modifier.height(4.dp)); Text(Lang.get("security", lang), fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Bold) }
            item { Card(Modifier.fillMaxWidth().clickable { showPasswordChange = true }, colors = CardDefaults.cardColors(containerColor = cc)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Lock, null, tint = Color.Gray, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f)) { Text(Lang.get("change_password", lang), color = tc, fontSize = 15.sp); Text(Lang.get("encryption_info", lang), color = Color.Gray, fontSize = 12.sp) }; Icon(Icons.Filled.ChevronRight, null, tint = Color.Gray) }
            } }
            // Sync
            item { Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cc)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.CloudDone, null, tint = Color.Gray, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) { Text(Lang.get("cloud_sync", lang), color = tc, fontSize = 15.sp); Text(if (syncEnabled) Lang.get("sync_enabled", lang) else Lang.get("sync_disabled", lang), color = Color.Gray, fontSize = 12.sp) }
                    Switch(checked = syncEnabled, onCheckedChange = { syncEnabled = it; storage.saveSyncEnabled(it); if (it) scope.launch { try { val notes = storage.getNotes(); val merged = CloudSync.syncNotes(notes, masterKey); storage.saveNotes(merged); CloudSync.uploadSettings(storage); Toast.makeText(context, Lang.get("synced", lang), Toast.LENGTH_SHORT).show() } catch (_: Exception) {} } }, colors = SwitchDefaults.colors(checkedTrackColor = accent)) }
            } }
            // Hesap
            item { Spacer(Modifier.height(4.dp)); Text(Lang.get("account", lang), fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Bold) }
            item { Card(Modifier.fillMaxWidth().clickable { showDeleteAccount = true }, colors = CardDefaults.cardColors(containerColor = cc)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.DeleteForever, null, tint = errColor, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp)); Text(Lang.get("delete_account", lang), color = errColor, fontSize = 15.sp) }
            } }
            item { Card(Modifier.fillMaxWidth().clickable { showLogoutConfirm = true }, colors = CardDefaults.cardColors(containerColor = cc)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Filled.Logout, null, tint = errColor, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp)); Text(Lang.get("logout", lang), color = errColor, fontSize = 15.sp) }
            } }
            // Hakkinda
            item { Spacer(Modifier.height(4.dp)); Text(Lang.get("about", lang), fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Bold) }
            item { SettingsRow(Icons.Filled.Info, "NoteChain v4.0", "AES-256 + Multi-lang + Cloud Sync", cc, tc) }
        }
    }
}

@Composable
fun SettingsRow(icon: ImageVector, title: String, subtitle: String, cc: Color, tc: Color) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cc)) {
        Row(Modifier.fillMaxWidth().clickable { }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Color.Gray, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp)); Column { Text(title, color = tc, fontSize = 15.sp); Text(subtitle, color = Color.Gray, fontSize = 12.sp) } }
    }
}

// ========================== DRAWER ==========================

@Composable
fun DrawerItem(icon: ImageVector, label: String, sel: Boolean, badge: Int = 0, isDark: Boolean, accent: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(if (sel) accent.copy(alpha = 0.15f) else Color.Transparent).clickable { onClick() }.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, label, tint = if (sel) accent else Color.Gray, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(16.dp))
        Text(label, color = if (sel) accent else if (isDark) Color.White else Color.Black, fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (badge > 0) Text("$badge", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
fun DrawerColorItem(color: Color, label: String, count: Int, sel: Boolean, isDark: Boolean, accent: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(if (sel) accent.copy(alpha = 0.15f) else Color.Transparent).clickable { onClick() }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(color).border(1.dp, Color.Gray, CircleShape)); Spacer(Modifier.width(16.dp))
        Text(label, color = if (sel) accent else if (isDark) Color.White else Color.Black, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text("$count", color = Color.Gray, fontSize = 12.sp)
    }
}
