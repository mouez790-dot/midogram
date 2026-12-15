package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPreferencesRepository
import com.example.data.AppSettingsState
import com.example.data.AppThemeMode
import com.example.data.ImageEncodingHelper
import com.example.data.model.LoginEvent
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.notifications.NotificationHelper
import com.example.ui.MainViewModel
import com.example.ui.auth.signOutUser
import com.example.ui.components.BadgeColorPickerSheet
import com.example.ui.components.ErrorStateView
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatRelativeArabicTime
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    prefsRepo: AppPreferencesRepository,
    onOpenSavedPosts: () -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val personalProfile by viewModel.personalProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val managedAccounts by viewModel.managedAccounts.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val isDeveloper by viewModel.isDeveloper.collectAsStateWithLifecycle()
    val developerUsersState by viewModel.developerUsersState.collectAsStateWithLifecycle()
    val loginEventsState by viewModel.loginEventsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val settingsState by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettingsState())

    var passcodeInput by remember { mutableStateOf("") }
    var passcodeError by remember { mutableStateOf<String?>(null) }
    var developerTab by remember { mutableIntStateOf(0) } // 0: Accounts, 1: Online, 2: Login Logs
    var isUpdatingPhoto by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var badgeTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        }
    )

    val isActingManaged = activeAccountId != viewModel.personalUserId
    val isSelfVerified = currentProfile.verified || verifiedUserIds.contains(activeAccountId)
    val selfBadgeColor = verifiedBadgeColors[activeAccountId] ?: currentProfile.verifiedColor

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                isUpdatingPhoto = true
                scope.launch {
                    val result = ImageEncodingHelper.encodeAvatarToBase64(context, uri)
                    isUpdatingPhoto = false
                    result.onSuccess { encoded ->
                        viewModel.updateProfilePhoto(encoded)
                    }
                }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Text(
                        text = "الإعدادات والنشاط",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Account Section Card (Instagram Account Center style)
            item(key = "account_card") {
                SettingsSectionCard(title = "حسابك") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(
                            photoUrl = currentProfile.photoUrl,
                            displayName = currentProfile.displayName,
                            size = 56.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = currentProfile.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isSelfVerified) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    VerifiedBadge(size = 15.dp, colorKey = selfBadgeColor)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "@${currentProfile.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isActingManaged) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = IgBlue.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "حساب رسمي مُدار",
                                            color = IgBlue,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isUpdatingPhoto && !isSubmitting,
                            modifier = Modifier.testTag("settings_change_photo_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isUpdatingPhoto) "جارٍ..." else "تغيير الصورة")
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsNavigationRow(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = "العناصر المحفوظة",
                        subtitle = "عرض المنشورات التي قمت بحفظها في حسابك",
                        onClick = onOpenSavedPosts,
                        modifier = Modifier.testTag("settings_saved_posts_row")
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.Visibility,
                        title = "ظهور الحساب في الاستكشاف",
                        subtitle = "السماح للآخرين بالعثور على حسابك ومراسلتك",
                        checked = currentProfile.discoverable,
                        onCheckedChange = { checked ->
                            viewModel.updateProfile(
                                displayName = currentProfile.displayName,
                                username = currentProfile.username,
                                bio = currentProfile.bio.orEmpty(),
                                discoverable = checked
                            )
                        },
                        testTag = "settings_discoverable_switch"
                    )
                }
            }

            // 2. Privacy & Activity Section
            item(key = "privacy_card") {
                SettingsSectionCard(title = "الخصوصية والنشاط") {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Wifi,
                        title = "إظهار حالة الاتصال (متصل الآن)",
                        subtitle = "عرض حالتك النشطة أثناء استخدام التطبيق",
                        checked = settingsState.showOnlineStatus,
                        onCheckedChange = { checked ->
                            scope.launch { prefsRepo.setShowOnlineStatus(checked) }
                            viewModel.setPresenceOnline(checked)
                        },
                        testTag = "settings_online_status_switch"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.History,
                        title = "حفظ القصص تلقائياً في الأرشيف",
                        subtitle = "الاحتفاظ بنسخة من قصصك بعد انتهائها",
                        checked = settingsState.autoSaveStories,
                        onCheckedChange = { checked ->
                            scope.launch { prefsRepo.setAutoSaveStories(checked) }
                        },
                        testTag = "settings_story_archive_switch"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Filled.Lock,
                        title = "منع لقطات الشاشة في المحادثات الخاصة",
                        subtitle = "عند التفعيل، لا يمكن للطرف الآخر أخذ لقطة شاشة في محادثتك الخاصة معه",
                        checked = settingsState.preventChatScreenshots || currentProfile.preventChatScreenshots,
                        onCheckedChange = { checked ->
                            scope.launch { prefsRepo.setPreventChatScreenshots(checked) }
                            if (currentProfile.username.isNotBlank() && currentProfile.displayName.isNotBlank()) {
                                viewModel.updateProfile(
                                    displayName = currentProfile.displayName,
                                    username = currentProfile.username,
                                    bio = currentProfile.bio.orEmpty(),
                                    preventChatScreenshots = checked
                                )
                            }
                        },
                        testTag = "settings_prevent_screenshots_switch"
                    )
                }
            }

            // 3. Notifications Section
            item(key = "notifications_card") {
                SettingsSectionCard(title = "الإشعارات") {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                        SettingsNavigationRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "تفعيل إذن إشعارات النظام",
                            subtitle = "اسمح للتطبيق بإرسال تنبيهات الرسائل ونشاط من تتابعهم",
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.testTag("settings_request_notifications_button")
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    SettingsSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "إشعارات الإعجابات ومن تتابعهم",
                        subtitle = "تنبيهات المنشورات والريلز والقصص الجديدة لمن تتابعهم",
                        checked = settingsState.notifyLikesAndComments,
                        onCheckedChange = { checked ->
                            scope.launch { prefsRepo.setNotifyLikesAndComments(checked) }
                        },
                        testTag = "settings_notify_interactions_switch"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.Chat,
                        title = "إشعارات الرسائل المباشرة",
                        subtitle = "تنبيهات الرسائل الواردة وغرف النقاش",
                        checked = settingsState.notifyDirectMessages,
                        onCheckedChange = { checked ->
                            scope.launch { prefsRepo.setNotifyDirectMessages(checked) }
                        },
                        testTag = "settings_notify_messages_switch"
                    )
                }
            }

            // 4. Appearance & Media Section
            item(key = "appearance_media_card") {
                SettingsSectionCard(title = "المظهر والوسائط") {
                    Text(
                        text = "سمة التطبيق",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settingsState.themeMode == AppThemeMode.SYSTEM,
                            onClick = { scope.launch { prefsRepo.setThemeMode(AppThemeMode.SYSTEM) } },
                            label = { Text("تلقائي") },
                            leadingIcon = {
                                Icon(Icons.Filled.SettingsBrightness, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_chip_system")
                        )
                        FilterChip(
                            selected = settingsState.themeMode == AppThemeMode.LIGHT,
                            onClick = { scope.launch { prefsRepo.setThemeMode(AppThemeMode.LIGHT) } },
                            label = { Text("فاتح") },
                            leadingIcon = {
                                Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_chip_light")
                        )
                        FilterChip(
                            selected = settingsState.themeMode == AppThemeMode.DARK,
                            onClick = { scope.launch { prefsRepo.setThemeMode(AppThemeMode.DARK) } },
                            label = { Text("داكن") },
                            leadingIcon = {
                                Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_chip_dark")
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = "التحميل بأعلى جودة",
                        subtitle = "نشر الصور والفيديوهات بأفضل وضوح متاح",
                        checked = settingsState.highQualityUploads,
                        onCheckedChange = { checked ->
                            scope.launch { prefsRepo.setHighQualityUploads(checked) }
                        },
                        testTag = "settings_high_quality_switch"
                    )
                }
            }

            // 5. About & Help Section
            item(key = "about_card") {
                SettingsSectionCard(title = "مزيد من المعلومات والدعم") {
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Info,
                        title = "حول midogram والمساعدة",
                        subtitle = "معلومات التطبيق، التوثيق والخصوصية",
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.testTag("settings_about_button")
                    )
                }
            }

            // 6. Developer Section Header / Unlock Card
            item(key = "developer_section_header") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("developer_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isDeveloper) Icons.Filled.AdminPanelSettings else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = IgBlue
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "قسم المطور",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isDeveloper) {
                                        "وضع المطور مفعّل — إدارة التوثيق والحظر والمتصلين وسجل الدخول"
                                    } else {
                                        "أدخل كلمة مرور قسم المطور للوصول إلى أدوات الإدارة"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!isDeveloper) {
                            OutlinedTextField(
                                value = passcodeInput,
                                onValueChange = {
                                    passcodeInput = it
                                    passcodeError = null
                                },
                                label = { Text("كلمة مرور المطور") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                isError = passcodeError != null,
                                supportingText = passcodeError?.let { err -> { Text(err) } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("developer_passcode_input")
                            )
                            Button(
                                onClick = {
                                    viewModel.unlockDeveloperMode(passcodeInput) { success, errMsg ->
                                        if (success) {
                                            passcodeInput = ""
                                            passcodeError = null
                                        } else {
                                            passcodeError = errMsg
                                        }
                                    }
                                },
                                enabled = passcodeInput.isNotBlank() && !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("developer_unlock_button")
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("فتح قسم المطور", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            val users = (developerUsersState as? UiState.Success)?.data.orEmpty()
                            val onlineCount = users.count { it.online }
                            val verifiedCount = users.count { it.verified }
                            val bannedCount = users.count { it.banned }
                            val loginsCount = (loginEventsState as? UiState.Success)?.data?.size ?: 0

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DevMetricPill("المستخدمون", "${users.size}", IgBlue, Modifier.weight(1f))
                                DevMetricPill("متصلون", "$onlineCount", Color(0xFF10B981), Modifier.weight(1f))
                                DevMetricPill("موثقون", "$verifiedCount", Color(0xFF2563EB), Modifier.weight(1f))
                                DevMetricPill("محظورون", "$bannedCount", IgHeartRed, Modifier.weight(1f))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = developerTab == 0,
                                    onClick = { developerTab = 0 },
                                    label = { Text("الحسابات") },
                                    leadingIcon = { Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("dev_tab_accounts")
                                )
                                FilterChip(
                                    selected = developerTab == 1,
                                    onClick = { developerTab = 1 },
                                    label = { Text("المتصلون ($onlineCount)") },
                                    leadingIcon = { Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("dev_tab_online")
                                )
                                FilterChip(
                                    selected = developerTab == 2,
                                    onClick = { developerTab = 2 },
                                    label = { Text("الدخول ($loginsCount)") },
                                    leadingIcon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("dev_tab_logins")
                                )
                            }
                        }
                    }
                }
            }

            if (isDeveloper) {
                item(key = "dev_managed_accounts_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("dev_managed_accounts_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.SwapHoriz,
                                    contentDescription = null,
                                    tint = IgBlue
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "حسابات إدارة midogram الرسمية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "تبديل الهوية الفوري للنشر والرد والتواصل باسم التطبيق",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            ManagedAccountSwitcherRow(
                                profile = personalProfile,
                                subtitleLabel = "@${personalProfile.username} · حسابك الشخصي",
                                isVerified = personalProfile.verified || verifiedUserIds.contains(personalProfile.userId),
                                badgeColor = verifiedBadgeColors[personalProfile.userId] ?: personalProfile.verifiedColor,
                                isActive = activeAccountId == personalProfile.userId,
                                inactiveButtonText = "العودة لحسابي",
                                testTag = "dev_switch_personal",
                                onSelect = { viewModel.switchActingAccount(null) }
                            )

                            if (managedAccounts.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "جارٍ تجهيز حسابات الإدارة الرسمية (@midogram)...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                managedAccounts.forEach { officialAccount ->
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                    ManagedAccountSwitcherRow(
                                        profile = officialAccount,
                                        subtitleLabel = "@${officialAccount.username} · ${officialAccount.bio.orEmpty().ifBlank { "حساب إدارة رسمي" }}",
                                        isVerified = officialAccount.verified || verifiedUserIds.contains(officialAccount.userId),
                                        badgeColor = verifiedBadgeColors[officialAccount.userId] ?: officialAccount.verifiedColor,
                                        isActive = activeAccountId == officialAccount.userId,
                                        inactiveButtonText = "استخدام الحساب",
                                        testTag = "dev_switch_${officialAccount.userId}",
                                        onSelect = {
                                            viewModel.switchActingAccount(
                                                targetUserId = officialAccount.userId,
                                                label = "@${officialAccount.username}"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                when (developerTab) {
                    0, 1 -> {
                        when (val uState = developerUsersState) {
                            is UiState.Loading -> {
                                item(key = "dev_users_loading") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                            is UiState.Error -> {
                                item(key = "dev_users_error") {
                                    ErrorStateView(message = uState.message)
                                }
                            }
                            is UiState.Success -> {
                                val displayed = if (developerTab == 1) {
                                    uState.data.filter { it.online }
                                } else {
                                    uState.data
                                }
                                if (displayed.isEmpty()) {
                                    item(key = "dev_users_empty") {
                                        Text(
                                            text = if (developerTab == 1) "لا يوجد مستخدمون متصلون بالإنترنت حالياً." else "لا توجد حسابات مسجلة بعد.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                } else {
                                    items(displayed, key = { "dev_u_${it.userId}" }) { user ->
                                        DeveloperUserRow(
                                            user = user,
                                            badgeColor = verifiedBadgeColors[user.userId] ?: user.verifiedColor,
                                            isSelf = user.userId == viewModel.personalUserId,
                                            onOpenProfile = { onOpenUserProfile(user.userId) },
                                            onChooseBadge = { badgeTargetUser = user },
                                            onToggleBan = { viewModel.setUserBanned(user.userId, !user.banned) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        when (val lState = loginEventsState) {
                            is UiState.Loading -> {
                                item(key = "dev_logins_loading") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                            is UiState.Error -> {
                                item(key = "dev_logins_error") {
                                    ErrorStateView(message = lState.message)
                                }
                            }
                            is UiState.Success -> {
                                if (lState.data.isEmpty()) {
                                    item(key = "dev_logins_empty") {
                                        Text(
                                            text = "لا توجد عمليات تسجيل دخول مسجلة حتى الآن.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                } else {
                                    items(lState.data, key = { "login_${it.id}" }) { event ->
                                        LoginEventRow(
                                            event = event,
                                            onOpenProfile = { onOpenUserProfile(event.userId) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Sign Out Footer
            item(key = "sign_out_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Button(
                            onClick = { signOutUser(credentialManager, scope) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IgHeartRed.copy(alpha = 0.12f),
                                contentColor = IgHeartRed
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تسجيل الخروج", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("حول midogram", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("منصة midogram للمشاركات البصرية والقصص والمحادثات الفورية.")
                    Text(
                        text = "• علامة التوثيق الزرقاء تظهر أمام اسم المستخدم لجميع الأعضاء بمجرد توثيق الحساب من قسم المطور.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• يمكنك التحكم بالخصوصية، حالة الاتصال، الإشعارات ومظهر التطبيق في أي وقت من هنا.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("حسناً")
                }
            }
        )
    }

    val targetBadgeUser = badgeTargetUser
    if (targetBadgeUser != null && isDeveloper) {
        BadgeColorPickerSheet(
            targetDisplayName = targetBadgeUser.displayName,
            isCurrentlyVerified = targetBadgeUser.verified || verifiedUserIds.contains(targetBadgeUser.userId),
            currentColorKey = verifiedBadgeColors[targetBadgeUser.userId] ?: targetBadgeUser.verifiedColor,
            onSelectBadgeColor = { style ->
                viewModel.setUserVerified(targetBadgeUser.userId, true, style.key)
                badgeTargetUser = null
            },
            onRemoveVerification = {
                viewModel.setUserVerified(targetBadgeUser.userId, false, null)
                badgeTargetUser = null
            },
            onDismiss = { badgeTargetUser = null }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DevMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.1f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun ManagedAccountSwitcherRow(
    profile: UserProfile,
    subtitleLabel: String,
    isVerified: Boolean,
    badgeColor: String?,
    isActive: Boolean,
    inactiveButtonText: String,
    testTag: String,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            photoUrl = profile.photoUrl,
            displayName = profile.displayName,
            size = 44.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isVerified) {
                    Spacer(modifier = Modifier.width(4.dp))
                    VerifiedBadge(size = 14.dp, colorKey = badgeColor)
                }
            }
            Text(
                text = subtitleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (isActive) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF10B981).copy(alpha = 0.14f),
                modifier = Modifier.testTag("${testTag}_active")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF059669),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "نشط الآن",
                        color = Color(0xFF059669),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Button(
                onClick = onSelect,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
                Spacer(modifier = Modifier.width(4.dp))
                Text(inactiveButtonText, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DeveloperUserRow(
    user: UserProfile,
    badgeColor: String?,
    isSelf: Boolean,
    onOpenProfile: () -> Unit,
    onChooseBadge: () -> Unit,
    onToggleBan: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenProfile)
                    .padding(vertical = 2.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    UserAvatar(
                        photoUrl = user.photoUrl,
                        displayName = user.displayName,
                        size = 46.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (user.online) Color(0xFF10B981) else Color(0xFF9CA3AF))
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (user.verified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            VerifiedBadge(size = 15.dp, colorKey = badgeColor)
                        }
                        if (user.banned) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = IgHeartRed.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "محظور",
                                    color = IgHeartRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "@${user.username} · ${if (user.online) "متصل بالنت الآن" else "آخر نشاط: ${formatRelativeArabicTime(user.lastActiveAt)}"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (user.online) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user.lastLoginAt != null) {
                        Text(
                            text = "آخر دخول: ${formatExactArabicTimestamp(user.lastLoginAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onChooseBadge,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dev_verify_${user.userId}")
                ) {
                    VerifiedBadge(
                        size = 16.dp,
                        colorKey = if (user.verified) badgeColor else "BLUE"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (user.verified) "شارات التوثيق" else "توثيق بشارة")
                }

                Button(
                    onClick = onToggleBan,
                    enabled = !isSelf,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (user.banned) Color(0xFF10B981) else IgHeartRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dev_ban_${user.userId}")
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isSelf -> "حسابك"
                            user.banned -> "رفع الحظر"
                            else -> "حظر الحساب"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginEventRow(
    event: LoginEvent,
    onOpenProfile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenProfile)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                photoUrl = event.photoUrl,
                displayName = event.displayName,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "@${event.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatExactArabicTimestamp(event.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = IgBlue
            )
        }
    }
}

private fun formatExactArabicTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return "الآن"
    val formatter = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}
