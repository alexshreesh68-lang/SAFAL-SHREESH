package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SocialPlatform
import com.example.model.StudioCatalog
import com.example.model.StudioContactInfo
import com.example.ui.components.GradientText
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioPrimaryButton
import com.example.ui.components.StudioSecondaryButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.UnifiedStudioPhoto
import com.example.ui.theme.StudioTheme
import com.example.viewmodel.BookingDraft
import com.example.viewmodel.StudioUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactScreen(
    uiState: StudioUiState,
    isExpanded: Boolean,
    contentPadding: PaddingValues,
    onCallStudio: () -> Unit,
    onEmailStudio: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onOpenMaps: () -> Unit,
    onCopyText: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveSocialLinks: (Map<SocialPlatform, String>) -> Unit,
    onUpdateBooking: ((BookingDraft) -> BookingDraft) -> Unit,
    onSubmitEmailBooking: () -> Unit,
    onSubmitWhatsAppBooking: () -> Unit,
    onOpenMixer: () -> Unit
) {
    val palette = StudioTheme.palette
    var showSocialSheet by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1280.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            StudioSectionHeader(
                kicker = stringResource(R.string.contact_kicker),
                title = stringResource(R.string.contact_title),
                subtitle = stringResource(R.string.contact_subtitle),
                kickerColor = palette.amber,
                titleColors = palette.heroGradient
            )

            Spacer(Modifier.height(14.dp))

            // Artist Identity Card on unified studio stage
            ArtistContactBanner(unifiedStage = uiState.unifiedStudioStage)

            Spacer(Modifier.height(16.dp))

            // Direct Contact Actions + Location Radar Card
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    DirectContactColumn(
                        onCallStudio = onCallStudio,
                        onEmailStudio = onEmailStudio,
                        onOpenWhatsApp = onOpenWhatsApp,
                        onCopyText = onCopyText,
                        modifier = Modifier.weight(1.1f)
                    )
                    LocationRadarCard(
                        onOpenMaps = onOpenMaps,
                        onCopyLocation = { onCopyText(StudioContactInfo.LOCATION) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                DirectContactColumn(
                    onCallStudio = onCallStudio,
                    onEmailStudio = onEmailStudio,
                    onOpenWhatsApp = onOpenWhatsApp,
                    onCopyText = onCopyText
                )
                Spacer(Modifier.height(12.dp))
                LocationRadarCard(
                    onOpenMaps = onOpenMaps,
                    onCopyLocation = { onCopyText(StudioContactInfo.LOCATION) }
                )
            }

            Spacer(Modifier.height(26.dp))

            // Social Media Hub
            StudioSectionHeader(
                kicker = stringResource(R.string.contact_social_kicker),
                title = stringResource(R.string.contact_social_title),
                kickerColor = palette.cyan,
                titleColors = palette.titleGradient,
                trailing = {
                    TextButton(
                        onClick = { showSocialSheet = true },
                        modifier = Modifier.testTag("contact_edit_social_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = palette.cyanBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.contact_social_edit),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.cyanBright
                        )
                    }
                }
            )
            Spacer(Modifier.height(12.dp))

            val socialCols = if (isExpanded) 3 else 2
            SocialPlatform.entries.chunked(socialCols).forEach { rowPlatforms ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPlatforms.forEach { platform ->
                        val raw = uiState.socialLinks[platform].orEmpty()
                        val resolved = platform.resolveUrl(raw)
                        SocialLinkTile(
                            platform = platform,
                            rawValue = raw,
                            isConnected = resolved.isNotBlank(),
                            onClick = {
                                if (resolved.isNotBlank()) onOpenUrl(resolved)
                                else showSocialSheet = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(socialCols - rowPlatforms.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(20.dp))

            // Studio Session Booking / Inquiry Form
            StudioSectionHeader(
                kicker = stringResource(R.string.booking_kicker),
                title = stringResource(R.string.booking_title),
                kickerColor = palette.violetSoft,
                titleColors = palette.warmGradient
            )
            Spacer(Modifier.height(12.dp))

            BookingInquiryCard(
                uiState = uiState,
                onUpdateBooking = onUpdateBooking,
                onSubmitEmail = onSubmitEmailBooking,
                onSubmitWhatsApp = onSubmitWhatsAppBooking
            )

            Spacer(Modifier.height(16.dp))

            // Pro Mixer Console shortcut card
            StudioGlassCard(
                accentColor = palette.cyan,
                onClick = onOpenMixer,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.testTag("contact_open_mixer_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.cyan.copy(alpha = 0.16f))
                                .border(1.dp, palette.cyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = null,
                                tint = palette.cyanBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.contact_mixer_card_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.contact_mixer_card_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    StudioPillBadge(
                        text = if (uiState.isAnyAudioPlaying) "LIVE" else stringResource(R.string.contact_mixer_card_cta).uppercase(),
                        color = if (uiState.isAnyAudioPlaying) palette.emerald else palette.cyanBright
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSocialSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSocialSheet = false },
            sheetState = sheetState,
            containerColor = palette.baseBg,
            contentColor = palette.textPrimary
        ) {
            ManageSocialLinksSheet(
                currentLinks = uiState.socialLinks,
                onOpenPlatformHome = onOpenUrl,
                onSave = { updated ->
                    onSaveSocialLinks(updated)
                    showSocialSheet = false
                }
            )
        }
    }
}

@Composable
private fun ArtistContactBanner(unifiedStage: Boolean) {
    val palette = StudioTheme.palette
    val whitePortrait = StudioCatalog.photos.first { it.id == "white_minimal" }
    StudioGlassCard(accentColor = palette.cyan, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            UnifiedStudioPhoto(
                photo = whitePortrait,
                unifiedStage = unifiedStage,
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(0.76f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(palette.cyan, palette.amber)),
                        RoundedCornerShape(14.dp)
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                GradientText(
                    text = stringResource(R.string.brand_artist_name),
                    style = MaterialTheme.typography.headlineLarge,
                    colors = palette.heroGradient
                )
                Spacer(Modifier.height(4.dp))
                StudioPillBadge(
                    text = stringResource(R.string.brand_studio_aka),
                    color = palette.amber,
                    icon = Icons.Rounded.GraphicEq
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.brand_location_full),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.cyanBright
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.brand_phone_intl),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun DirectContactColumn(
    onCallStudio: () -> Unit,
    onEmailStudio: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ContactActionRow(
            icon = Icons.Rounded.Call,
            label = stringResource(R.string.contact_call_label),
            value = stringResource(R.string.brand_phone_display),
            subValue = stringResource(R.string.brand_phone_intl),
            accent = palette.cyan,
            tag = "contact_call_row",
            onClick = onCallStudio,
            onCopy = { onCopyText(StudioContactInfo.PHONE_RAW) }
        )
        ContactActionRow(
            icon = Icons.Rounded.Email,
            label = stringResource(R.string.contact_email_label),
            value = stringResource(R.string.brand_email),
            subValue = "Direct studio inbox",
            accent = palette.amber,
            tag = "contact_email_row",
            onClick = onEmailStudio,
            onCopy = { onCopyText(StudioContactInfo.EMAIL) }
        )
        ContactActionRow(
            icon = Icons.Rounded.Chat,
            label = stringResource(R.string.contact_whatsapp_label),
            value = stringResource(R.string.brand_phone_intl),
            subValue = "Quick chat & session booking",
            accent = palette.whatsappGreen,
            tag = "contact_whatsapp_row",
            onClick = onOpenWhatsApp,
            onCopy = { onCopyText(StudioContactInfo.PHONE_E164) }
        )
    }
}

@Composable
private fun ContactActionRow(
    icon: ImageVector,
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    onCopy: () -> Unit
) {
    val palette = StudioTheme.palette
    StudioGlassCard(
        accentColor = accent,
        onClick = onClick,
        contentPadding = PaddingValues(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = accent
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = palette.textMuted,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("${tag}_copy")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.contact_copy_cd),
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LocationRadarCard(
    onOpenMaps: () -> Unit,
    onCopyLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    StudioGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = palette.cyan,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .background(palette.consoleWell)
                .clickable(onClick = onOpenMaps),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val grid = palette.cyan.copy(alpha = 0.08f)
                val step = 28.dp.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(grid, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
                listOf(28.dp, 54.dp, 84.dp).forEachIndexed { idx, r ->
                    drawCircle(
                        color = palette.cyan.copy(alpha = 0.30f - idx * 0.08f),
                        radius = r.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.cyan.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = 48.dp.toPx()
                    ),
                    radius = 48.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(palette.cyan, palette.amber)))
                    .border(2.dp, palette.voidBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = palette.voidBg,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = stringResource(R.string.brand_coordinates),
                style = MaterialTheme.typography.labelSmall,
                color = palette.cyanBright,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.contact_location_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = palette.cyanBright
                    )
                    Text(
                        text = stringResource(R.string.brand_location_full),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                IconButton(onClick = onCopyLocation) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.contact_copy_cd),
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            StudioSecondaryButton(
                text = stringResource(R.string.contact_open_maps),
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                accentColor = palette.cyan,
                onClick = onOpenMaps,
                tag = "contact_open_maps_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SocialLinkTile(
    platform: SocialPlatform,
    rawValue: String,
    isConnected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val color = socialColor(platform)
    val icon = socialIcon(platform)
    val subtitle = when {
        platform == SocialPlatform.WHATSAPP -> StudioContactInfo.PHONE_RAW
        rawValue.isNotBlank() -> rawValue.removePrefix("https://").removePrefix("http://").removePrefix("www.")
        else -> stringResource(R.string.contact_social_setup)
    }

    StudioGlassCard(
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .testTag("social_tile_${platform.key}"),
        accentColor = if (isConnected) color else palette.hairline,
        shape = RoundedCornerShape(14.dp),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.16f))
                    .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = platform.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = palette.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = if (isConnected) color else palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isConnected) Icons.AutoMirrored.Rounded.OpenInNew else Icons.Rounded.Edit,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookingInquiryCard(
    uiState: StudioUiState,
    onUpdateBooking: ((BookingDraft) -> BookingDraft) -> Unit,
    onSubmitEmail: () -> Unit,
    onSubmitWhatsApp: () -> Unit
) {
    val palette = StudioTheme.palette
    val draft = uiState.booking
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.cyan,
        unfocusedBorderColor = palette.hairline,
        focusedLabelColor = palette.cyanBright,
        unfocusedLabelColor = palette.textMuted,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = palette.cyan,
        focusedContainerColor = palette.consoleWell.copy(alpha = 0.65f),
        unfocusedContainerColor = palette.consoleWell.copy(alpha = 0.45f),
        errorBorderColor = palette.crimson,
        errorLabelColor = palette.crimson
    )

    StudioGlassCard(accentColor = palette.violet, contentPadding = PaddingValues(16.dp)) {
        Text(
            text = stringResource(R.string.booking_service_label).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = palette.violetSoft
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioCatalog.services.forEach { svc ->
                val selected = draft.selectedServiceTitle == svc.title
                FilterChip(
                    selected = selected,
                    onClick = { onUpdateBooking { it.copy(selectedServiceTitle = svc.title) } },
                    label = { Text(svc.title, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.consoleWell,
                        labelColor = palette.textSecondary,
                        selectedContainerColor = palette.amber.copy(alpha = 0.22f),
                        selectedLabelColor = palette.amberBright
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = palette.hairline,
                        selectedBorderColor = palette.amber
                    ),
                    modifier = Modifier.testTag("booking_service_${svc.id}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.name,
            onValueChange = { v -> onUpdateBooking { it.copy(name = v, nameError = false) } },
            label = { Text(stringResource(R.string.booking_name_label)) },
            isError = draft.nameError,
            supportingText = if (draft.nameError) {
                { Text(stringResource(R.string.booking_error_name), color = palette.crimson) }
            } else null,
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_name_input")
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = draft.senderContact,
            onValueChange = { v -> onUpdateBooking { it.copy(senderContact = v) } },
            label = { Text(stringResource(R.string.booking_contact_label)) },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_contact_input")
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = draft.message,
            onValueChange = { v -> onUpdateBooking { it.copy(message = v, messageError = false) } },
            label = { Text(stringResource(R.string.booking_message_label)) },
            isError = draft.messageError,
            supportingText = if (draft.messageError) {
                { Text(stringResource(R.string.booking_error_message), color = palette.crimson) }
            } else null,
            minLines = 3,
            maxLines = 5,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_message_input")
        )

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onUpdateBooking { it.copy(includeMixerVibe = !it.includeMixerVibe) } }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = draft.includeMixerVibe,
                onCheckedChange = { checked -> onUpdateBooking { it.copy(includeMixerVibe = checked) } },
                colors = CheckboxDefaults.colors(
                    checkedColor = palette.cyan,
                    checkmarkColor = palette.voidBg,
                    uncheckedColor = palette.textMuted
                ),
                modifier = Modifier.testTag("booking_include_vibe_checkbox")
            )
            Column {
                Text(
                    text = stringResource(R.string.booking_include_vibe),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "${uiState.groove.title} · ${uiState.bpm} BPM · ${uiState.groove.keyLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.cyanBright
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioPrimaryButton(
                text = stringResource(R.string.booking_send_email),
                icon = Icons.AutoMirrored.Rounded.Send,
                onClick = onSubmitEmail,
                tag = "booking_send_email_button",
                modifier = Modifier.weight(1f)
            )
            StudioSecondaryButton(
                text = stringResource(R.string.booking_send_whatsapp),
                icon = Icons.Rounded.Chat,
                accentColor = palette.whatsappGreen,
                onClick = onSubmitWhatsApp,
                tag = "booking_send_whatsapp_button",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ManageSocialLinksSheet(
    currentLinks: Map<SocialPlatform, String>,
    onOpenPlatformHome: (String) -> Unit,
    onSave: (Map<SocialPlatform, String>) -> Unit
) {
    val palette = StudioTheme.palette
    val edits = remember {
        mutableStateMapOf<SocialPlatform, String>().apply { putAll(currentLinks) }
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.cyan,
        unfocusedBorderColor = palette.hairline,
        focusedLabelColor = palette.cyanBright,
        unfocusedLabelColor = palette.textMuted,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = palette.cyan
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        GradientText(
            text = stringResource(R.string.contact_social_sheet_title),
            style = MaterialTheme.typography.headlineLarge,
            colors = palette.titleGradient
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.contact_social_sheet_desc),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(14.dp))

        SocialPlatform.entries.forEach { platform ->
            val accent = socialColor(platform)
            val currentVal = edits[platform].orEmpty()
            OutlinedTextField(
                value = currentVal,
                onValueChange = { edits[platform] = it },
                label = { Text(platform.displayName) },
                placeholder = {
                    Text(
                        text = if (platform == SocialPlatform.WHATSAPP) StudioContactInfo.PHONE_E164
                        else stringResource(R.string.contact_social_placeholder),
                        color = palette.textMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = socialIcon(platform),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    TextButton(
                        onClick = {
                            val target = platform.resolveUrl(currentVal).ifBlank { platform.homeUrl }
                            onOpenPlatformHome(target)
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.contact_social_open_platform),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("social_input_${platform.key}")
            )
        }

        Spacer(Modifier.height(6.dp))
        StudioPrimaryButton(
            text = stringResource(R.string.contact_social_save),
            onClick = { onSave(edits.toMap()) },
            tag = "social_save_button",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun socialColor(platform: SocialPlatform): Color {
    val palette = StudioTheme.palette
    return when (platform) {
        SocialPlatform.WHATSAPP -> palette.whatsappGreen
        SocialPlatform.YOUTUBE -> palette.youtubeRed
        SocialPlatform.INSTAGRAM -> palette.instagramPink
        SocialPlatform.TIKTOK -> palette.tiktokCyan
        SocialPlatform.FACEBOOK -> palette.facebookBlue
        SocialPlatform.SPOTIFY -> palette.spotifyGreen
        SocialPlatform.SOUNDCLOUD -> palette.soundcloudOrange
    }
}

private fun socialIcon(platform: SocialPlatform): ImageVector = when (platform) {
    SocialPlatform.WHATSAPP -> Icons.Rounded.Chat
    SocialPlatform.YOUTUBE -> Icons.Rounded.PlayCircle
    SocialPlatform.INSTAGRAM -> Icons.Rounded.CameraAlt
    SocialPlatform.TIKTOK -> Icons.Rounded.MusicNote
    SocialPlatform.FACEBOOK -> Icons.Rounded.Public
    SocialPlatform.SPOTIFY -> Icons.Rounded.GraphicEq
    SocialPlatform.SOUNDCLOUD -> Icons.Rounded.CloudQueue
}
