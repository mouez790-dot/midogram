package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgMagenta
import com.example.ui.theme.IgOrange
import com.example.ui.theme.IgPurple

// 10 Exclusive Plus Icons
enum class PlusIconOption(
    val id: String,
    val arabicLabel: String,
    val icon: ImageVector,
    val colors: List<Color>
) {
    CROWN("CROWN", "تاج الملك", Icons.Filled.WorkspacePremium, listOf(Color(0xFFFDE047), Color(0xFFF59E0B))),
    DIAMOND("DIAMOND", "الماسة", Icons.Filled.Diamond, listOf(Color(0xFF22D3EE), Color(0xFF3B82F6))),
    FLAME("FLAME", "شعلة VIP", Icons.Filled.LocalFireDepartment, listOf(Color(0xFFF97316), Color(0xFFEF4444))),
    STAR("STAR", "النجم الساطع", Icons.Filled.AutoAwesome, listOf(Color(0xFFFACC15), Color(0xFFF97316))),
    BOLT("BOLT", "صاعقة التيربو", Icons.Filled.Bolt, listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6))),
    HEART("HEART", "قلب بلس", Icons.Filled.Favorite, listOf(Color(0xFFEC4899), Color(0xFFF43F5E))),
    ROCKET("ROCKET", "الصاروخ", Icons.Filled.RocketLaunch, listOf(Color(0xFFA855F7), Color(0xFFEC4899))),
    SHIELD("SHIELD", "درع النخبة", Icons.Filled.Shield, listOf(Color(0xFF34D399), Color(0xFF059669))),
    MOON("MOON", "الهلال السحري", Icons.Filled.NightsStay, listOf(Color(0xFF818CF8), Color(0xFFC084FC))),
    INFINITY("INFINITY", "اللانهاية", Icons.Filled.AllInclusive, listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF0095F6)));

    companion object {
        fun fromId(id: String?): PlusIconOption? {
            if (id.isNullOrBlank() || id == "NONE") return null
            return entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
        }
    }
}

// 10 Exclusive Avatar Frames
enum class PlusFrameOption(
    val id: String,
    val arabicLabel: String,
    val colors: List<Color>,
    val borderWidth: Dp = 3.5.dp
) {
    GOLD_CROWN("GOLD_CROWN", "الذهب الملكي", listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFB45309))),
    NEON_CYBER("NEON_CYBER", "نيون سايبر", listOf(Color(0xFF00F5D4), Color(0xFF00BBF9), Color(0xFF9B5DE5))),
    FIRE_AURA("FIRE_AURA", "هالة اللهب", listOf(Color(0xFFFF4D00), Color(0xFFFF9E00), Color(0xFFFF0054))),
    ROYAL_PURPLE("ROYAL_PURPLE", "الأرجواني الفاخر", listOf(Color(0xFFC084FC), Color(0xFF9333EA), Color(0xFFEC4899))),
    EMERALD_LUX("EMERALD_LUX", "الزمرد الفاخر", listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF06B6D4))),
    ROSE_DIAMOND("ROSE_DIAMOND", "الألماس الوردي", listOf(Color(0xFFFDA4AF), Color(0xFFFB7185), Color(0xFFFDE047))),
    ARCTIC_ICE("ARCTIC_ICE", "الجليد القطبي", listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0284C7))),
    RAINBOW_PRISM("RAINBOW_PRISM", "طيف البلس", listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF0095F6), Color(0xFF10B981))),
    OBSIDIAN_GOLD("OBSIDIAN_GOLD", "الأسود والذهب", listOf(Color(0xFF27272A), Color(0xFFFACC15), Color(0xFF18181B), Color(0xFFF59E0B))),
    SUNSET_GLOW("SUNSET_GLOW", "توهج الغروب", listOf(Color(0xFFFB7185), Color(0xFFF97316), Color(0xFFFACC15)));

    companion object {
        fun fromId(id: String?): PlusFrameOption? {
            if (id.isNullOrBlank() || id == "NONE") return null
            return entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
        }
    }
}

// Profile Decoration Banners
enum class PlusBannerOption(
    val id: String,
    val arabicLabel: String,
    val colors: List<Color>,
    val accentDotColor: Color
) {
    NONE("NONE", "عادي", emptyList(), Color.Transparent),
    GOLD_PALACE("GOLD_PALACE", "القصر الذهبي", listOf(Color(0xFF2A1F0A), Color(0xFF78350F), Color(0xFFD97706)), Color(0xFFFDE047)),
    AURORA_NIGHT("AURORA_NIGHT", "شفق القطب", listOf(Color(0xFF0F172A), Color(0xFF0E7490), Color(0xFF6D28D9)), Color(0xFF5EEAD4)),
    CHERRY_BLOOM("CHERRY_BLOOM", "زهر الكرز", listOf(Color(0xFF4A044E), Color(0xFFBE185D), Color(0xFFFB7185)), Color(0xFFFBCFE8)),
    CYBER_GRID("CYBER_GRID", "نيون المستقبل", listOf(Color(0xFF090D16), Color(0xFF1D4ED8), Color(0xFF7C3AED)), Color(0xFF38BDF8)),
    EMERALD_SILK("EMERALD_SILK", "حرير الزمرد", listOf(Color(0xFF022C22), Color(0xFF047857), Color(0xFF0D9488)), Color(0xFF6EE7B7)),
    COSMIC_NEBULA("COSMIC_NEBULA", "سديم المجرة", listOf(Color(0xFF1E1B4B), Color(0xFF7E22CE), Color(0xFFDB2777)), Color(0xFFF0ABFC)),
    SUNSET_SILK("SUNSET_SILK", "غروب فاخر", listOf(Color(0xFF431407), Color(0xFFEA580C), Color(0xFFDB2777)), Color(0xFFFDBA74));

    companion object {
        fun fromId(id: String?): PlusBannerOption {
            if (id.isNullOrBlank()) return NONE
            return entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: NONE
        }
    }
}

// Profile Name Colors
enum class PlusNameColorOption(
    val id: String,
    val arabicLabel: String,
    val color: Color?
) {
    DEFAULT("DEFAULT", "افتراضي", null),
    GOLD("GOLD", "ذهبي", Color(0xFFEAB308)),
    CYBER("CYBER", "سماوي نيون", Color(0xFF06B6D4)),
    ROSE("ROSE", "وردي ملكي", Color(0xFFEC4899)),
    EMERALD("EMERALD", "زمردي", Color(0xFF10B981)),
    VIOLET("VIOLET", "بنفسجي", Color(0xFF8B5CF6)),
    FIRE("FIRE", "ناري", Color(0xFFF97316)),
    CRIMSON("CRIMSON", "ياقوتي", Color(0xFFEF4444));

    companion object {
        fun fromId(id: String?): PlusNameColorOption {
            if (id.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: DEFAULT
        }
    }
}

// Chat Bubble Gradient Styles
enum class PlusChatBubbleOption(
    val id: String,
    val arabicLabel: String,
    val colors: List<Color>
) {
    DEFAULT("DEFAULT", "افتراضي midogram", listOf(IgPurple, Color(0xFF5851DB), IgBlue)),
    GOLD_ROYAL("GOLD_ROYAL", "الذهب الملكي", listOf(Color(0xFFB45309), Color(0xFFD97706), Color(0xFFF59E0B))),
    CYBER_NEON("CYBER_NEON", "نيون سايبر", listOf(Color(0xFF0284C7), Color(0xFF06B6D4), Color(0xFF7C3AED))),
    SUNSET_BLAZE("SUNSET_BLAZE", "غروب متوهج", listOf(Color(0xFFDB2777), Color(0xFFF43F5E), Color(0xFFF97316))),
    EMERALD_MINT("EMERALD_MINT", "زمرد هادئ", listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF0D9488))),
    MIDNIGHT_ROSE("MIDNIGHT_ROSE", "ورد الليل", listOf(Color(0xFF311042), Color(0xFF9333EA), Color(0xFFEC4899))),
    PRISM_VIP("PRISM_VIP", "طيف VIP", listOf(IgOrange, IgMagenta, IgPurple, IgBlue));

    companion object {
        fun fromId(id: String?): PlusChatBubbleOption {
            if (id.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: DEFAULT
        }
    }
}

// App Accent Palette
enum class PlusAppAccentOption(
    val id: String,
    val arabicLabel: String,
    val primaryColor: Color
) {
    DEFAULT("DEFAULT", "الأزرق الكلاسيكي", IgBlue),
    GOLD("GOLD", "الذهب الملكي", Color(0xFFD97706)),
    VIOLET("VIOLET", "البنفسجي الفاخر", Color(0xFF7C3AED)),
    EMERALD("EMERALD", "الأخضر الزمردي", Color(0xFF059669)),
    ROSE("ROSE", "الوردي النابض", Color(0xFFDB2777));

    companion object {
        fun fromId(id: String?): PlusAppAccentOption {
            if (id.isNullOrBlank()) return DEFAULT
            return entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: DEFAULT
        }
    }
}

val PlusSuggestedTitles = listOf(
    "عضو midogram+",
    "صانع محتوى VIP",
    "نجم متألق ✨",
    "أسطورة الدردشة",
    "نخبة المطور 👑"
)

fun formatPlusRemainingArabic(
    profile: UserProfile,
    isDeveloper: Boolean = false,
    nowMillis: Long = System.currentTimeMillis()
): String {
    if (isDeveloper) return "مملوكة للمطور (دائمة)"
    if (!profile.plusActive) return "غير مفعّلة"
    val expiry = profile.plusExpiresAt
    if (expiry == null || expiry <= 0L) return "عضوية دائمة بلا انتهاء"
    val remaining = expiry - nowMillis
    if (remaining <= 0L) return "منتهية الصلاحية"
    val totalMinutes = remaining / 60_000L
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val mins = totalMinutes % 60L
    return when {
        days >= 1L && hours > 0L -> "متبقي $days يوم و $hours ساعة"
        days >= 1L -> "متبقي $days يوم"
        hours >= 1L -> "متبقي $hours ساعة و $mins دقيقة"
        else -> "متبقي ${mins.coerceAtLeast(1L)} دقيقة"
    }
}

@Composable
fun PlusIconBadge(
    iconId: String?,
    modifier: Modifier = Modifier,
    size: Dp = 17.dp
) {
    val option = PlusIconOption.fromId(iconId) ?: return
    Icon(
        imageVector = option.icon,
        contentDescription = "أيقونة بلس: ${option.arabicLabel}",
        tint = option.colors.first(),
        modifier = modifier
            .size(size)
            .graphicsLayer(alpha = 0.99f)
            .drawWithCache {
                val brush = Brush.linearGradient(option.colors)
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
                }
            }
    )
}

@Composable
fun PlusMembershipPill(
    label: String = "midogram+",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF8B5CF6))
                )
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlusProfileDecorationBanner(
    bannerId: String?,
    titleTag: String?,
    remainingLabel: String?,
    isOwnProfile: Boolean,
    onCustomizeClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val banner = PlusBannerOption.fromId(bannerId)
    if (banner == PlusBannerOption.NONE && titleTag.isNullOrBlank() && !isOwnProfile) return

    val gradientColors = if (banner.colors.isNotEmpty()) {
        banner.colors
    } else {
        listOf(Color(0xFF1F1638), Color(0xFF5B21B6), Color(0xFFD97706))
    }
    val dotColor = if (banner.accentDotColor != Color.Transparent) {
        banner.accentDotColor
    } else {
        Color(0xFFFDE047)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradientColors))
            .then(
                if (onCustomizeClick != null) Modifier.clickable(onClick = onCustomizeClick) else Modifier
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = dotColor.copy(alpha = 0.14f),
                radius = h * 0.72f,
                center = Offset(w * 0.88f, h * 0.25f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = h * 0.48f,
                center = Offset(w * 0.14f, h * 0.85f)
            )
            val starPoints = listOf(
                Offset(w * 0.2f, h * 0.28f),
                Offset(w * 0.52f, h * 0.22f),
                Offset(w * 0.76f, h * 0.72f),
                Offset(w * 0.36f, h * 0.68f),
                Offset(w * 0.92f, h * 0.56f)
            )
            starPoints.forEachIndexed { idx, pt ->
                drawCircle(
                    color = dotColor.copy(alpha = if (idx % 2 == 0) 0.75f else 0.42f),
                    radius = (2.5f + (idx % 3) * 1.4f),
                    center = pt
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = dotColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleTag?.takeIf { it.isNotBlank() } ?: "عضو midogram Plus المميز",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!remainingLabel.isNullOrBlank()) {
                    Text(
                        text = remainingLabel,
                        color = Color.White.copy(alpha = 0.84f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isOwnProfile && onCustomizeClick != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = "تخصيص بلس",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlusCustomizationSheet(
    profile: UserProfile,
    isDeveloper: Boolean,
    isSubmitting: Boolean,
    onSave: (
        iconId: String?,
        frameId: String?,
        bannerId: String?,
        nameColorId: String?,
        titleTag: String?,
        chatBubbleId: String?,
        appAccentId: String?,
        stealthMode: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedIconId by remember(profile.plusIconId) { mutableStateOf(profile.plusIconId ?: "CROWN") }
    var selectedFrameId by remember(profile.plusFrameId) { mutableStateOf(profile.plusFrameId ?: "GOLD_CROWN") }
    var selectedBannerId by remember(profile.plusBannerId) { mutableStateOf(profile.plusBannerId ?: "GOLD_PALACE") }
    var selectedNameColorId by remember(profile.plusNameColorId) { mutableStateOf(profile.plusNameColorId ?: "DEFAULT") }
    var titleTag by remember(profile.plusTitleTag) { mutableStateOf(profile.plusTitleTag.orEmpty()) }
    var selectedChatBubbleId by remember(profile.plusChatBubbleId) { mutableStateOf(profile.plusChatBubbleId ?: "DEFAULT") }
    var selectedAppAccentId by remember(profile.plusAppAccentId) { mutableStateOf(profile.plusAppAccentId ?: "DEFAULT") }
    var stealthMode by remember(profile.plusStealthMode) { mutableStateOf(profile.plusStealthMode) }
    var activeSection by remember { mutableIntStateOf(0) } // 0: Icons, 1: Frames, 2: Profile Decor, 3: Chat & Extra

    val remainingLabel = formatPlusRemainingArabic(profile, isDeveloper)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Preview Header
            PlusProfileDecorationBanner(
                bannerId = selectedBannerId,
                titleTag = titleTag.ifBlank { "معاينة مظهر بلس الخاص بك" },
                remainingLabel = remainingLabel,
                isOwnProfile = false
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                UserAvatar(
                    photoUrl = profile.photoUrl,
                    displayName = profile.displayName,
                    size = 54.dp,
                    plusFrameId = selectedFrameId,
                    isOnline = !stealthMode
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val previewColor = PlusNameColorOption.fromId(selectedNameColorId).color
                            ?: MaterialTheme.colorScheme.onSurface
                        Text(
                            text = profile.displayName.ifBlank { "حسابك" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = previewColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selectedIconId != "NONE") {
                            Spacer(modifier = Modifier.width(6.dp))
                            PlusIconBadge(iconId = selectedIconId, size = 18.dp)
                        }
                    }
                    Text(
                        text = "@${profile.username} · ${if (stealthMode) "وضع الشبح مفعل" else "متصل"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Section Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "10 أيقونات بلس",
                    1 to "10 إطارات صورة",
                    2 to "تزيين البروفايل",
                    3 to "مزايا الدردشة والثيم"
                ).forEach { (idx, label) ->
                    FilterChip(
                        selected = activeSection == idx,
                        onClick = { activeSection = idx },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("plus_studio_tab_$idx")
                    )
                }
            }

            when (activeSection) {
                0 -> {
                    Text(
                        text = "اختر أيقونة بلس تظهر بجانب اسمك (10 أيقونات حصرية):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PlusIconOption.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { opt ->
                                val selected = selectedIconId == opt.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) opt.colors.first().copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 0.5.dp,
                                        color = if (selected) opt.colors.first() else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedIconId = opt.id }
                                        .testTag("plus_icon_${opt.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PlusIconBadge(iconId = opt.id, size = 22.dp)
                                        Text(
                                            text = opt.arabicLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selected) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = opt.colors.first(), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { selectedIconId = "NONE" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("إخفاء الأيقونة")
                    }
                }

                1 -> {
                    Text(
                        text = "اختر إطاراً مميزاً لصورة البروفايل (10 إطارات):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PlusFrameOption.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { frame ->
                                val selected = selectedFrameId == frame.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) frame.colors.first().copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 0.5.dp,
                                        color = if (selected) frame.colors.first() else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedFrameId = frame.id }
                                        .testTag("plus_frame_${frame.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Brush.sweepGradient(frame.colors + frame.colors.first()))
                                                .padding(3.5.dp)
                                                .background(MaterialTheme.colorScheme.surface, CircleShape)
                                        )
                                        Text(
                                            text = frame.arabicLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { selectedFrameId = "NONE" },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("بدون إطار")
                    }
                }

                2 -> {
                    Text(
                        text = "غلاف وزخرفة أعلى البروفايل:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlusBannerOption.entries.forEach { banner ->
                            val selected = selectedBannerId == banner.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 0.5.dp,
                                    color = if (selected) IgBlue else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .width(116.dp)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedBannerId = banner.id }
                                    .testTag("plus_banner_${banner.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (banner.colors.isNotEmpty()) {
                                                Modifier.background(Brush.linearGradient(banner.colors))
                                            } else {
                                                Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = banner.arabicLabel,
                                        color = if (banner.colors.isNotEmpty()) Color.White else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "لون الاسم في البروفايل:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlusNameColorOption.entries.forEach { opt ->
                            val selected = selectedNameColorId == opt.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedNameColorId = opt.id },
                                label = {
                                    Text(
                                        text = opt.arabicLabel,
                                        color = opt.color ?: MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.testTag("plus_name_color_${opt.id}")
                            )
                        }
                    }

                    Text(
                        text = "لقب ووسام البروفايل:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlusSuggestedTitles.forEach { preset ->
                            FilterChip(
                                selected = titleTag == preset,
                                onClick = { titleTag = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = titleTag,
                        onValueChange = { if (it.length <= 28) titleTag = it },
                        label = { Text("لقب مخصص (حتى 28 حرف)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plus_title_tag_input")
                    )
                }

                else -> {
                    Text(
                        text = "لون فقاعات رسائلك في الدردشة:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    PlusChatBubbleOption.entries.forEach { bubble ->
                        val selected = selectedChatBubbleId == bubble.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 0.5.dp,
                                color = if (selected) bubble.colors.last() else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedChatBubbleId = bubble.id }
                                .testTag("plus_chat_bubble_${bubble.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(Brush.linearGradient(bubble.colors))
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bubble.arabicLabel,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "لون سمة التطبيق المخصص:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlusAppAccentOption.entries.forEach { accent ->
                            val selected = selectedAppAccentId == accent.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedAppAccentId = accent.id },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(accent.primaryColor)
                                    )
                                },
                                label = { Text(accent.arabicLabel) },
                                modifier = Modifier.testTag("plus_accent_${accent.id}")
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "وضع الشبح (إخفاء نقطة متصل الآن)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "تصفح التطبيق والدردشات دون إظهار أنك متصل حالياً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = stealthMode,
                                onCheckedChange = { stealthMode = it },
                                modifier = Modifier.testTag("plus_stealth_switch")
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        selectedIconId,
                        selectedFrameId,
                        selectedBannerId,
                        selectedNameColorId,
                        titleTag,
                        selectedChatBubbleId,
                        selectedAppAccentId,
                        stealthMode
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_plus_customization_button")
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("حفظ تخصيصات بلس", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class PlusDurationPreset(
    val id: String,
    val label: String,
    val durationMillis: Long? // null = permanent
)

private val plusDurationPresets = listOf(
    PlusDurationPreset("1h", "ساعة واحدة", 60L * 60L * 1000L),
    PlusDurationPreset("24h", "24 ساعة", 24L * 60L * 60L * 1000L),
    PlusDurationPreset("3d", "3 أيام", 3L * 24L * 60L * 60L * 1000L),
    PlusDurationPreset("7d", "أسبوع", 7L * 24L * 60L * 60L * 1000L),
    PlusDurationPreset("30d", "شهر (30 يوم)", 30L * 24L * 60L * 60L * 1000L),
    PlusDurationPreset("90d", "3 أشهر", 90L * 24L * 60L * 60L * 1000L),
    PlusDurationPreset("365d", "سنة كاملة", 365L * 24L * 60L * 60L * 1000L),
    PlusDurationPreset("perm", "دائم بلا انتهاء", null)
)

@Composable
fun DeveloperPlusGrantDialog(
    targetUser: UserProfile,
    isSubmitting: Boolean,
    onGrant: (durationMillis: Long?, durationLabel: String) -> Unit,
    onRevoke: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPresetId by remember { mutableStateOf("7d") }
    var useCustom by remember { mutableStateOf(false) }
    var customAmount by remember { mutableStateOf("5") }
    var customUnitDays by remember { mutableStateOf(true) }

    val hasPlusNow = targetUser.hasActivePlus()
    val statusText = formatPlusRemainingArabic(targetUser)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color(0xFFF59E0B))
                Text(
                    text = "منح ميزات بلس لـ ${targetUser.displayName}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasPlusNow) Color(0xFFF59E0B).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = if (hasPlusNow) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "الحالة الحالية: $statusText",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasPlusNow) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "اختر مدة بقاء ميزات بلس لدى المستخدم:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                plusDurationPresets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { preset ->
                            val selected = !useCustom && selectedPresetId == preset.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    useCustom = false
                                    selectedPresetId = preset.id
                                },
                                label = {
                                    Text(
                                        text = preset.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("plus_duration_${preset.id}")
                            )
                        }
                    }
                }

                FilterChip(
                    selected = useCustom,
                    onClick = { useCustom = true },
                    label = { Text("تحديد مدة مخصصة") },
                    modifier = Modifier.testTag("plus_duration_custom_toggle")
                )

                if (useCustom) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customAmount,
                            onValueChange = { input ->
                                customAmount = input.filter { it.isDigit() }.take(4)
                            },
                            label = { Text("المدة") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("plus_custom_amount_input")
                        )
                        FilterChip(
                            selected = !customUnitDays,
                            onClick = { customUnitDays = false },
                            label = { Text("ساعات") }
                        )
                        FilterChip(
                            selected = customUnitDays,
                            onClick = { customUnitDays = true },
                            label = { Text("أيام") }
                        )
                    }
                }

                if (hasPlusNow) {
                    OutlinedButton(
                        onClick = onRevoke,
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = IgHeartRed),
                        border = BorderStroke(1.dp, IgHeartRed.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("revoke_plus_button")
                    ) {
                        Text("إلغاء ميزات بلس عن الحساب", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            val parsedAmount = customAmount.toLongOrNull() ?: 0L
            val canConfirm = !isSubmitting && (!useCustom || parsedAmount > 0L)
            Button(
                onClick = {
                    if (useCustom) {
                        val unitMs = if (customUnitDays) 24L * 60L * 60L * 1000L else 60L * 60L * 1000L
                        val unitLabel = if (customUnitDays) "يوم" else "ساعة"
                        onGrant(parsedAmount * unitMs, "$parsedAmount $unitLabel")
                    } else {
                        val preset = plusDurationPresets.first { it.id == selectedPresetId }
                        onGrant(preset.durationMillis, preset.label)
                    }
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                modifier = Modifier.testTag("confirm_grant_plus_button")
            ) {
                Text("تفعيل بلس", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("إلغاء")
            }
        }
    )
}
