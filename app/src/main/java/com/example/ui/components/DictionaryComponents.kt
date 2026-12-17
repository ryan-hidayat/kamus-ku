package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.SearchDirection
import com.example.domain.model.SearchResultItem
import com.example.domain.model.ThemeMode
import com.example.domain.model.WordLanguage
import com.example.ui.theme.EditorialDisplayFontFamily
import com.example.ui.theme.PhoneticMonoFontFamily

@Composable
fun LanguageBadge(
    language: WordLanguage,
    modifier: Modifier = Modifier
) {
    val isIndonesian = language == WordLanguage.INDONESIAN
    Text(
        text = if (isIndonesian) {
            stringResource(R.string.lang_id_tag)
        } else {
            stringResource(R.string.lang_en_tag)
        },
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = if (isIndonesian) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondary
        },
        modifier = modifier
    )
}

@Composable
fun DirectionLabel(
    isEnToId: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = if (isEnToId) {
            stringResource(R.string.filter_en_id)
        } else {
            stringResource(R.string.filter_id_en)
        },
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = if (isEnToId) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.primary
        },
        modifier = modifier
    )
}

@Composable
fun PartOfSpeechBadge(
    partOfSpeech: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = partOfSpeech.lowercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = modifier
    )
}

@Composable
fun ThemeToggleButton(
    themeMode: ThemeMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, label) = when (themeMode) {
        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto to stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> Icons.Outlined.LightMode to stringResource(R.string.theme_light)
        ThemeMode.DARK -> Icons.Outlined.DarkMode to stringResource(R.string.theme_dark)
    }
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("theme_toggle_button")
    ) {
        AnimatedContent(
            targetState = icon,
            transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
            label = "theme_icon"
        ) { targetIcon ->
            Icon(
                imageVector = targetIcon,
                contentDescription = "${stringResource(R.string.cd_theme_toggle)}: $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

private fun rotatingSweepBrush(
    colors: List<Color>,
    angleDegrees: Float
): ShaderBrush = object : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val shader = SweepGradient(
            cx,
            cy,
            colors.map { it.toArgb() }.toIntArray(),
            null
        )
        val matrix = Matrix().apply {
            setRotate(angleDegrees, cx, cy)
        }
        shader.setLocalMatrix(matrix)
        return shader
    }
}

@Composable
fun UnifiedSearchPromptBox(
    query: String,
    selectedDirection: SearchDirection,
    playIntroGlow: Boolean,
    onIntroGlowFinished: () -> Unit,
    onQueryChange: (String) -> Unit,
    onDirectionChange: (SearchDirection) -> Unit,
    onSearchSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isSearchingActive = isFocused || query.isNotEmpty()

    val glowAlpha = remember { Animatable(0f) }
    val sweepAngle = remember { Animatable(0f) }

    LaunchedEffect(playIntroGlow) {
        if (playIntroGlow) {
            glowAlpha.animateTo(1f, animationSpec = tween(durationMillis = 320))
            val sweepJob = launch {
                sweepAngle.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 1900, easing = FastOutSlowInEasing)
                )
            }
            sweepJob.join()
            glowAlpha.animateTo(0f, animationSpec = tween(durationMillis = 480))
            onIntroGlowFinished()
        }
    }

    val iconTint by animateColorAsState(
        targetValue = if (isSearchingActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 220),
        label = "prompt_icon_tint"
    )

    val staticBorderColor by animateColorAsState(
        targetValue = if (isSearchingActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "prompt_static_border_color"
    )
    val staticBorderWidth by animateDpAsState(
        targetValue = if (isSearchingActive) 1.6.dp else 1.dp,
        animationSpec = tween(durationMillis = 220),
        label = "prompt_static_border_width"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val containerAccent = MaterialTheme.colorScheme.primaryContainer
    val surfaceFill = MaterialTheme.colorScheme.surfaceContainerLowest
    val cornerRadiusDp = 24.dp

    val directionOptions = listOf(
        Triple(SearchDirection.ALL, stringResource(R.string.filter_all), "filter_all_chip"),
        Triple(SearchDirection.ID_TO_EN, stringResource(R.string.filter_id_en), "filter_id_en_chip"),
        Triple(SearchDirection.EN_TO_ID, stringResource(R.string.filter_en_id), "filter_en_id_chip")
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val cornerPx = cornerRadiusDp.toPx()
                val activeGlow = glowAlpha.value
                val angle = sweepAngle.value

                drawRoundRect(
                    color = staticBorderColor,
                    cornerRadius = CornerRadius(cornerPx),
                    style = Stroke(width = staticBorderWidth.toPx())
                )

                if (activeGlow > 0.01f) {
                    val haloOuterBrush = rotatingSweepBrush(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.14f * activeGlow),
                            tertiaryColor.copy(alpha = 0.10f * activeGlow),
                            containerAccent.copy(alpha = 0.10f * activeGlow),
                            primaryColor.copy(alpha = 0.14f * activeGlow)
                        ),
                        angleDegrees = angle
                    )
                    drawRoundRect(
                        brush = haloOuterBrush,
                        topLeft = Offset(-4.dp.toPx(), -4.dp.toPx()),
                        size = Size(size.width + 8.dp.toPx(), size.height + 8.dp.toPx()),
                        cornerRadius = CornerRadius(cornerPx + 4.dp.toPx()),
                        style = Stroke(width = 8.dp.toPx())
                    )

                    val haloInnerBrush = rotatingSweepBrush(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.28f * activeGlow),
                            tertiaryColor.copy(alpha = 0.22f * activeGlow),
                            containerAccent.copy(alpha = 0.24f * activeGlow),
                            primaryColor.copy(alpha = 0.28f * activeGlow)
                        ),
                        angleDegrees = angle
                    )
                    drawRoundRect(
                        brush = haloInnerBrush,
                        topLeft = Offset(-1.5.dp.toPx(), -1.5.dp.toPx()),
                        size = Size(size.width + 3.dp.toPx(), size.height + 3.dp.toPx()),
                        cornerRadius = CornerRadius(cornerPx + 1.5.dp.toPx()),
                        style = Stroke(width = 3.5.dp.toPx())
                    )

                    val borderBrush = rotatingSweepBrush(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.95f * activeGlow),
                            tertiaryColor.copy(alpha = 0.85f * activeGlow),
                            containerAccent.copy(alpha = 0.90f * activeGlow),
                            primaryColor.copy(alpha = 0.95f * activeGlow)
                        ),
                        angleDegrees = angle
                    )
                    drawRoundRect(
                        brush = borderBrush,
                        cornerRadius = CornerRadius(cornerPx),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }
            .clip(RoundedCornerShape(cornerRadiusDp))
            .background(surfaceFill)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
        ) {
            // Top row inside unified prompt box: search icon + borderless input + clear button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search_icon),
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                        interactionSource = interactionSource,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { onSearchSubmit() }
                        )
                    )
                }
                AnimatedVisibility(
                    visible = query.isNotEmpty(),
                    enter = fadeIn(spring()) + scaleIn(spring()),
                    exit = fadeOut(spring()) + scaleOut(spring())
                ) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Bottom row inside the same prompt box: integrated language switcher pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                directionOptions.forEach { (direction, label, tag) ->
                    val isSelected = selectedDirection == direction
                    val chipContainerColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "prompt_chip_bg"
                    )
                    val chipTextColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "prompt_chip_text"
                    )
                    val chipInteraction = remember { MutableInteractionSource() }
                    val isPressed by chipInteraction.collectIsPressedAsState()
                    val chipScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.95f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "prompt_chip_scale"
                    )

                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .graphicsLayer {
                                scaleX = chipScale
                                scaleY = chipScale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = chipInteraction,
                                indication = ripple(),
                                role = Role.Tab,
                                onClick = { onDirectionChange(direction) }
                            )
                            .testTag(tag),
                        shape = CircleShape,
                        color = chipContainerColor
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = chipTextColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DictionaryResultRow(
    item: SearchResultItem,
    isSpeaking: Boolean,
    showDivider: Boolean,
    onSpeakClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = item.entry
    val speakIconScale by animateFloatAsState(
        targetValue = if (isSpeaking) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "speak_scale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClick = onClick
            )
            .testTag("dictionary_entry_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DirectionLabel(isEnToId = item.isEnToIdDisplay)
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    PartOfSpeechBadge(partOfSpeech = entry.partOfSpeech)
                    if (!item.isEnToIdDisplay) {
                        Text(
                            text = entry.ipa,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = PhoneticMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = item.primaryText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = EditorialDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val inlineSynonyms = item.targetSynonyms.take(3)
                val primaryTransColor = MaterialTheme.colorScheme.onSurfaceVariant
                val synonymColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                Text(
                    text = buildAnnotatedString {
                        append(item.secondaryText)
                        if (inlineSynonyms.isNotEmpty()) {
                            withStyle(SpanStyle(color = synonymColor)) {
                                append(" · ${inlineSynonyms.joinToString(", ")}")
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = primaryTransColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val verb1 = entry.tenses.firstOrNull { it.label == "Verb 1" }?.form
                val verb2 = entry.tenses.firstOrNull { it.label == "Verb 2" }?.form
                val verb3 = entry.tenses.firstOrNull { it.label == "Verb 3" }?.form
                if (verb1 != null && verb2 != null && verb3 != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "V1 $verb1 · V2 $verb2 · V3 $verb3",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = PhoneticMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onSpeakClick,
                colors = if (isSpeaking) {
                    IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                },
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = speakIconScale
                        scaleY = speakIconScale
                    }
                    .testTag("speak_card_${entry.id}")
            ) {
                AnimatedContent(
                    targetState = isSpeaking,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "card_speak_icon"
                ) { speaking ->
                    Icon(
                        imageVector = if (speaking) {
                            Icons.Rounded.GraphicEq
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = stringResource(R.string.cd_pronounce_word),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        }
    }
}
