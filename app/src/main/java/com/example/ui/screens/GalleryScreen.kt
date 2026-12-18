package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.PhotoCategory
import com.example.model.StudioCatalog
import com.example.model.StudioPhoto
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.UnifiedStudioPhoto
import com.example.ui.theme.StudioTheme
import com.example.viewmodel.StudioUiState

@Composable
fun GalleryScreen(
    uiState: StudioUiState,
    isExpanded: Boolean,
    isWide: Boolean = false,
    contentPadding: PaddingValues,
    onSelectCategory: (PhotoCategory) -> Unit,
    onToggleUnifiedStage: (Boolean) -> Unit,
    onOpenLightbox: (String) -> Unit
) {
    val palette = StudioTheme.palette
    val filteredPhotos = remember(uiState.selectedCategory) {
        if (uiState.selectedCategory == PhotoCategory.ALL) StudioCatalog.photos
        else StudioCatalog.photos.filter { it.category == uiState.selectedCategory }
    }
    val columns = when {
        isExpanded -> 4
        isWide -> 3
        else -> 2
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(columns) }) {
                Column {
                    StudioSectionHeader(
                        kicker = stringResource(R.string.gallery_kicker),
                        title = stringResource(R.string.gallery_title),
                        subtitle = stringResource(R.string.gallery_subtitle),
                        kickerColor = palette.violetSoft,
                        titleColors = palette.heroGradient
                    )
                    Spacer(Modifier.height(14.dp))

                    // Unified Studio Background toggle card
                    StudioGlassCard(
                        accentColor = if (uiState.unifiedStudioStage) palette.cyan else palette.amber,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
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
                                Icon(
                                    imageVector = if (uiState.unifiedStudioStage) Icons.Rounded.AutoAwesome else Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = if (uiState.unifiedStudioStage) palette.cyanBright else palette.amberBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (uiState.unifiedStudioStage) {
                                            stringResource(R.string.gallery_toggle_unified)
                                        } else {
                                            stringResource(R.string.gallery_toggle_original)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "All ${StudioCatalog.photos.size} photos ready · Tap any to zoom & swipe",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.unifiedStudioStage,
                                onCheckedChange = onToggleUnifiedStage,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.voidBg,
                                    checkedTrackColor = palette.cyan,
                                    uncheckedThumbColor = palette.textMuted,
                                    uncheckedTrackColor = palette.consoleTrack
                                ),
                                modifier = Modifier.testTag("gallery_unified_bg_switch")
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Category filters
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val categories = listOf(
                            PhotoCategory.ALL to R.string.gallery_filter_all,
                            PhotoCategory.STUDIO to R.string.gallery_filter_studio,
                            PhotoCategory.PORTRAIT to R.string.gallery_filter_portrait,
                            PhotoCategory.STYLE to R.string.gallery_filter_style,
                            PhotoCategory.ART to R.string.gallery_filter_art
                        )
                        categories.forEach { (cat, labelRes) ->
                            val selected = uiState.selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = palette.glassSurface,
                                    labelColor = palette.textSecondary,
                                    selectedContainerColor = palette.cyan.copy(alpha = 0.22f),
                                    selectedLabelColor = palette.cyanBright
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = palette.hairline,
                                    selectedBorderColor = palette.cyan
                                ),
                                modifier = Modifier.testTag("gallery_filter_${cat.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            items(filteredPhotos, key = { it.id }) { photo ->
                GalleryPhotoTile(
                    photo = photo,
                    unifiedStage = uiState.unifiedStudioStage,
                    onClick = { onOpenLightbox(photo.id) }
                )
            }

            item(span = { GridItemSpan(columns) }) {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun GalleryPhotoTile(
    photo: StudioPhoto,
    unifiedStage: Boolean,
    onClick: () -> Unit
) {
    val palette = StudioTheme.palette
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.74f)
            .clip(shape)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        palette.cyan.copy(alpha = 0.45f),
                        palette.hairline.copy(alpha = 0.6f),
                        palette.amber.copy(alpha = 0.32f)
                    )
                ),
                shape
            )
            .testTag("gallery_tile_${photo.id}")
            .clickable(onClick = onClick)
    ) {
        UnifiedStudioPhoto(
            photo = photo,
            unifiedStage = unifiedStage,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.58f to Color.Transparent,
                        1.0f to palette.voidBg.copy(alpha = 0.92f)
                    )
                )
        )
        StudioPillBadge(
            text = if (unifiedStage || photo.isCutout) "STAGE" else "RAW",
            color = if (unifiedStage || photo.isCutout) palette.cyanBright else palette.amberBright,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = photo.category.name,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = palette.amberBright
            )
            Text(
                text = photo.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = photo.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PhotoLightboxDialog(
    initialPhotoId: String,
    unifiedStage: Boolean,
    onToggleUnifiedStage: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = StudioTheme.palette
    val photos = StudioCatalog.photos
    val initialIndex = remember(initialPhotoId) {
        photos.indexOfFirst { it.id == initialPhotoId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { photos.size })
    val currentPhoto = photos.getOrElse(pagerState.currentPage) { photos.first() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.voidBg)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val photo = photos[page]
                UnifiedStudioPhoto(
                    photo = photo,
                    unifiedStage = unifiedStage,
                    fitOriginalInLightbox = !unifiedStage && !photo.isCutout,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(
                        Brush.verticalGradient(listOf(palette.voidBg.copy(alpha = 0.85f), Color.Transparent))
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.glassElevated)
                        .border(1.dp, palette.hairline, CircleShape)
                        .testTag("lightbox_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.gallery_close_cd),
                        tint = palette.textPrimary
                    )
                }

                FilterChip(
                    selected = unifiedStage,
                    onClick = { onToggleUnifiedStage(!unifiedStage) },
                    label = {
                        Text(
                            text = if (unifiedStage) {
                                stringResource(R.string.gallery_mode_studio_badge)
                            } else {
                                stringResource(R.string.gallery_mode_original_badge)
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (unifiedStage) Icons.Rounded.AutoAwesome else Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.glassElevated,
                        labelColor = palette.amberBright,
                        iconColor = palette.amberBright,
                        selectedContainerColor = palette.cyan.copy(alpha = 0.25f),
                        selectedLabelColor = palette.cyanBright,
                        selectedLeadingIconColor = palette.cyanBright
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = unifiedStage,
                        borderColor = palette.amber.copy(alpha = 0.6f),
                        selectedBorderColor = palette.cyan
                    ),
                    modifier = Modifier.testTag("lightbox_toggle_stage")
                )
            }

            // Bottom caption & page indicator
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, palette.voidBg.copy(alpha = 0.94f)))
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentPhoto.category.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.cyanBright
                        )
                        Text(
                            text = currentPhoto.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = currentPhoto.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Text(
                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.amberBright
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    photos.forEachIndexed { idx, _ ->
                        val active = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(4.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.cyan else palette.hairline)
                        )
                    }
                }
            }
        }
    }
}
