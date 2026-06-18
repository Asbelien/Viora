package com.tecsup.viora.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.border
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tecsup.viora.ui.auth.AuthViewModel
import com.tecsup.viora.ui.components.VioraAvatar
import com.tecsup.viora.ui.components.VioraStatusBadge
import com.tecsup.viora.ui.components.VioraErrorBanner
import com.tecsup.viora.ui.components.VioraTopBar
import com.tecsup.viora.ui.profile.NutritionViewModel
import com.tecsup.viora.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToProfile: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    nutritionViewModel: NutritionViewModel = hiltViewModel()
) {
    val user by authViewModel.user.collectAsState()
    val profile by nutritionViewModel.profile.collectAsState()
    val pushEnabled by settingsViewModel.pushNotificationsEnabled.collectAsState()
    val systemEnabled by settingsViewModel.systemNotificationsEnabled.collectAsState()
    val mealRemindersEnabled by settingsViewModel.mealRemindersEnabled.collectAsState()
    val motivationEnabled by settingsViewModel.motivationEnabled.collectAsState()
    val permissionGranted by settingsViewModel.notificationsPermissionGranted.collectAsState()
    val actionMessage by settingsViewModel.actionMessage.collectAsState()
    val isLoggingOut by settingsViewModel.isLoggingOut.collectAsState()
    val isLoading by authViewModel.isLoading.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var photoMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrDefault("1.0")
    }

    LaunchedEffect(user) {
        user?.let { nutritionViewModel.loadProfile(it.id) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        settingsViewModel.refreshNotificationPermission()
    }

    LaunchedEffect(Unit) {
        settingsViewModel.refreshNotificationPermission()
    }

    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            delay(3500)
            settingsViewModel.clearActionMessage()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes != null) {
            authViewModel.updateProfilePhoto(bytes) { error ->
                photoMessage = error ?: "Foto de perfil actualizada"
            }
        } else {
            photoMessage = "No se pudo leer la imagen"
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoggingOut) showLogoutDialog = false },
            title = {
                Text(
                    "Cerrar sesión",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = VioraBlack
                )
            },
            text = {
                Text(
                    "¿Seguro que quieres salir de tu cuenta? Tendrás que iniciar sesión de nuevo para usar Viora.",
                    color = VioraTextGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsViewModel.logout()
                        showLogoutDialog = false
                    },
                    enabled = !isLoggingOut
                ) {
                    if (isLoggingOut) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Cerrar sesión", color = VioraErrorText, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }, enabled = !isLoggingOut) {
                    Text("Cancelar", color = VioraBlack)
                }
            },
            containerColor = VioraWhite
        )
    }

    Scaffold(
        containerColor = VioraGray,
        topBar = { VioraTopBar(title = "Configuración", onNavigateBack = onNavigateBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AccountCard(
                name = user?.name?.takeIf { it.isNotBlank() } ?: "Usuario",
                email = user?.email ?: "",
                photoUrl = user?.photoUrl,
                isUploading = isLoading,
                onChangePhoto = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )

            photoMessage?.let { message ->
                val isError = message.contains("No se pudo", ignoreCase = true) ||
                    message.contains("error", ignoreCase = true)
                if (isError) {
                    VioraErrorBanner(message)
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = VioraGreenMuted
                    ) {
                        Text(message, modifier = Modifier.padding(12.dp), color = VioraBlack)
                    }
                }
            }

            actionMessage?.let { message ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = VioraGreenMuted
                ) {
                    Text(message, modifier = Modifier.padding(12.dp), color = VioraBlack)
                }
            }

            SettingsSection(title = "Tu perfil") {
                SettingsItem(
                    icon = Icons.Default.Person,
                    title = "Datos nutricionales",
                    subtitle = profile?.takeIf { it.isComplete }?.let {
                        "${it.targetCalories} kcal al día · ${it.goal}"
                    } ?: "Completa tu información para personalizar Viora",
                    onClick = onNavigateToProfile
                )
            }

            SettingsSection(title = "Notificaciones") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Permisos del teléfono", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (permissionGranted) "Puedes recibir avisos" else "Actívalas para no perderte recordatorios",
                            style = MaterialTheme.typography.bodySmall,
                            color = VioraTextGray
                        )
                    }
                    VioraStatusBadge(
                        text = if (permissionGranted) "Activas" else "Inactivas",
                        positive = permissionGranted
                    )
                }
                if (!permissionGranted) {
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) { Text("Activar") }
                        }
                        OutlinedButton(
                            onClick = { settingsViewModel.openSystemNotificationSettings() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Ajustes") }
                    }
                }
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Default.Notifications,
                    title = "Alertas y novedades",
                    subtitle = "Avisos importantes sobre tu plan y la app",
                    checked = pushEnabled,
                    onCheckedChange = settingsViewModel::setPushNotificationsEnabled
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Default.Alarm,
                    title = "Recordatorios",
                    subtitle = "Avisos en tu teléfono para mantener tus hábitos",
                    checked = systemEnabled,
                    onCheckedChange = settingsViewModel::setSystemNotificationsEnabled
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Default.Restaurant,
                    title = "Recordatorio de comidas",
                    subtitle = "Te avisamos para registrar desayuno, almuerzo y cena",
                    checked = mealRemindersEnabled,
                    enabled = systemEnabled,
                    onCheckedChange = settingsViewModel::setMealRemindersEnabled
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Default.EmojiEvents,
                    title = "Mensajes motivacionales",
                    subtitle = "Consejos breves para seguir con tu meta",
                    checked = motivationEnabled,
                    enabled = systemEnabled,
                    onCheckedChange = settingsViewModel::setMotivationEnabled
                )
            }

            SettingsSection(title = "Acerca de") {
                SettingsItem(
                    icon = Icons.Default.Favorite,
                    title = "Viora",
                    subtitle = "Tu compañera para comer mejor y alcanzar tus metas",
                    onClick = null
                )
                SettingsDivider()
                SettingsItem(
                    icon = Icons.Default.Info,
                    title = "Versión",
                    subtitle = appVersion ?: "1.0",
                    onClick = null
                )
            }

            OutlinedButton(
                onClick = { showLogoutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = VioraErrorText)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Cerrar sesión",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AccountCard(
    name: String,
    email: String,
    photoUrl: String?,
    isUploading: Boolean,
    onChangePhoto: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.linearGradient(listOf(VioraGreenMuted, VioraGreenSoft)),
                    RoundedCornerShape(24.dp)
                )
                .border(1.dp, VioraGreen.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                VioraAvatar(
                    name = name,
                    email = email,
                    photoUrl = photoUrl,
                    size = 72.dp,
                    showEditBadge = true,
                    onClick = onChangePhoto
                )
                if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(72.dp),
                        color = VioraGreen,
                        strokeWidth = 3.dp
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = VioraBlack
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VioraTextGray
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Toca la foto para cambiarla",
                    style = MaterialTheme.typography.labelSmall,
                    color = VioraTextGray
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = VioraTextGray,
            modifier = Modifier.padding(start = 4.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = VioraWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
private fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(VioraGreenMuted, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = VioraBlack, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = VioraBlack
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VioraTextGray
            )
        }
        if (onClick != null) {
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = VioraTextMuted)
        }
    }
}

@Composable
private fun SettingsToggleItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(VioraGreenMuted, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = VioraBlack, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = VioraBlack
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VioraTextGray
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = VioraGreen,
                checkedThumbColor = VioraBlack,
                uncheckedTrackColor = VioraGray,
                uncheckedThumbColor = VioraTextMuted
            )
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = VioraGray
    )
}
