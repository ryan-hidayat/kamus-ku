package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DictionaryEntry
import com.example.domain.model.WordLanguage
import com.example.ui.components.DirectionLabel
import com.example.ui.components.PartOfSpeechBadge
import com.example.ui.theme.EditorialDisplayFontFamily
import com.example.ui.theme.PhoneticMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryDetailScreen(
    entry: DictionaryEntry?,
    reverseToEnId: Boolean,
    activeSpeechId: String?,
    onBack: () -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onSpeak: (String, String, WordLanguage) -> Unit,
    modifier: Modifier = Modifier,
    focusWord: String? = null,
    targetSynonyms: List<String> = emptyList(),
    sourceSynonyms: List<String> = emptyList()
) {
    val bookmarkScale by animateFloatAsState(
        targetValue = if (entry?.isBookmarked == true) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "bookmark_scale"
    )

    val isEnToIdDisplay = reverseToEnId || entry?.language == WordLanguage.ENGLISH
    val primaryHeadline = if (entry != null) {
        if (reverseToEnId && entry.language == WordLanguage.INDONESIAN) {
            focusWord ?: entry.translation.substringBefore(";").substringBefore(",").trim()
        } else {
            entry.word
        }
    } else ""
    val secondaryTranslation = if (entry != null) {
        if (reverseToEnId && entry.language == WordLanguage.INDONESIAN) {
            entry.word
        } else {
            entry.translation.substringBefore(";").substringBefore(",").trim()
        }
    } else ""
    val primaryLanguage = if (isEnToIdDisplay) WordLanguage.ENGLISH else WordLanguage.INDONESIAN
    val secondaryLanguage = if (primaryLanguage == WordLanguage.ENGLISH) WordLanguage.INDONESIAN else WordLanguage.ENGLISH

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    if (entry != null) {
                        DirectionLabel(isEnToId = isEnToIdDisplay)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    if (entry != null) {
                        IconButton(
                            onClick = { onToggleBookmark(entry.id) },
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = bookmarkScale
                                    scaleY = bookmarkScale
                                }
                                .testTag("bookmark_toggle_button")
                        ) {
                            AnimatedContent(
                                targetState = entry.isBookmarked,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "bookmark_icon"
                            ) { isSaved ->
                                Icon(
                                    imageVector = if (isSaved) {
                                        Icons.Rounded.Bookmark
                                    } else {
                                        Icons.Outlined.BookmarkBorder
                                    },
                                    contentDescription = if (isSaved) {
                                        stringResource(R.string.cd_bookmark_remove)
                                    } else {
                                        stringResource(R.string.cd_bookmark_add)
                                    },
                                    tint = if (isSaved) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (entry != null) {
                val primarySpeechId = "detail_word_${entry.id}"
                val secondarySpeechId = "detail_trans_${entry.id}"
                val cleanPrimaryForSpeech = primaryHeadline
                    .substringBefore(";")
                    .substringBefore(",")
                    .trim()
                val cleanSecondaryForSpeech = secondaryTranslation
                    .substringBefore(";")
                    .substringBefore(",")
                    .trim()
                val isPrimarySpeaking = activeSpeechId == primarySpeechId
                val isSecondarySpeaking = activeSpeechId == secondarySpeechId
                val secondaryLangLabel = if (secondaryLanguage == WordLanguage.ENGLISH) {
                    stringResource(R.string.lang_en_tag)
                } else {
                    stringResource(R.string.lang_id_tag)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onSpeak(primarySpeechId, cleanPrimaryForSpeech, primaryLanguage)
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("speak_word_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPrimarySpeaking) {
                                        Icons.Rounded.GraphicEq
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isPrimarySpeaking) {
                                        stringResource(R.string.action_speaking)
                                    } else {
                                        stringResource(R.string.action_listen)
                                    }
                                )
                            }

                            FilledTonalButton(
                                onClick = {
                                    onSpeak(
                                        secondarySpeechId,
                                        cleanSecondaryForSpeech,
                                        secondaryLanguage
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("speak_translation_button")
                            ) {
                                Icon(
                                    imageVector = if (isSecondarySpeaking) {
                                        Icons.Rounded.GraphicEq
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        R.string.action_listen_translation,
                                        secondaryLangLabel
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (entry == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.entry_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 6.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Clean Editorial Headword Hero
                    item(key = "hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DirectionLabel(isEnToId = isEnToIdDisplay)
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                PartOfSpeechBadge(partOfSpeech = entry.partOfSpeech)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = primaryHeadline,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = EditorialDisplayFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = secondaryTranslation,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // How to Spell & Pronounce
                    item(key = "spelling") {
                        DetailSectionCard(
                            title = stringResource(R.string.section_spelling),
                            icon = Icons.Rounded.RecordVoiceOver
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.label_ipa),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = entry.ipa,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = PhoneticMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.label_syllables),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = entry.syllableSpelling,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.label_letter_spelling),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    text = entry.letterSpelling,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = PhoneticMonoFontFamily,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    // Explanation
                    item(key = "explanation") {
                        DetailSectionCard(
                            title = stringResource(R.string.section_explanation),
                            icon = Icons.Rounded.Info
                        ) {
                            Text(
                                text = entry.explanation,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Relevant Synonyms (Target & Source languages)
                    if (targetSynonyms.isNotEmpty() || sourceSynonyms.isNotEmpty()) {
                        item(key = "synonyms") {
                            DetailSectionCard(
                                title = stringResource(R.string.section_synonyms),
                                icon = Icons.Rounded.SwapHoriz
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (targetSynonyms.isNotEmpty()) {
                                        val targetLangTitle = if (isEnToIdDisplay) {
                                            stringResource(R.string.lang_indonesian)
                                        } else {
                                            stringResource(R.string.lang_english)
                                        }
                                        Text(
                                            text = targetLangTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            targetSynonyms.forEach { syn ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                ) {
                                                    Text(
                                                        text = syn,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (sourceSynonyms.isNotEmpty()) {
                                        val sourceLangTitle = if (isEnToIdDisplay) {
                                            stringResource(R.string.lang_english)
                                        } else {
                                            stringResource(R.string.lang_indonesian)
                                        }
                                        Text(
                                            text = sourceLangTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            sourceSynonyms.forEach { syn ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                    border = BorderStroke(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                                    )
                                                ) {
                                                    Text(
                                                        text = syn,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Tenses & Word Forms
                    if (entry.tenses.isNotEmpty()) {
                        val verbForms = entry.tenses.filter {
                            it.label == "Verb 1" || it.label == "Verb 2" || it.label == "Verb 3"
                        }
                        val otherForms = entry.tenses.filterNot {
                            it.label == "Verb 1" || it.label == "Verb 2" || it.label == "Verb 3"
                        }
                        item(key = "tenses") {
                            DetailSectionCard(
                                title = stringResource(R.string.section_tenses),
                                icon = Icons.Rounded.Rule
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (verbForms.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            verbForms.forEach { tense ->
                                                val verbSpeechId = "verb_${entry.id}_${tense.label}"
                                                val isVerbSpeaking = activeSpeechId == verbSpeechId
                                                val speakText = tense.form.substringBefore("/").trim()
                                                Surface(
                                                    onClick = {
                                                        onSpeak(verbSpeechId, speakText, WordLanguage.ENGLISH)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("verb_form_${tense.label.lowercase().replace(" ", "_")}"),
                                                    shape = MaterialTheme.shapes.medium,
                                                    color = if (isVerbSpeaking) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    border = BorderStroke(
                                                        width = 1.dp,
                                                        color = if (isVerbSpeaking) {
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                                        } else {
                                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                                        }
                                                    )
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = tense.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontWeight = FontWeight.Bold
                                                                ),
                                                                color = MaterialTheme.colorScheme.primary,
                                                                maxLines = 1
                                                            )
                                                            Icon(
                                                                imageVector = if (isVerbSpeaking) {
                                                                    Icons.Rounded.GraphicEq
                                                                } else {
                                                                    Icons.AutoMirrored.Rounded.VolumeUp
                                                                },
                                                                contentDescription = stringResource(R.string.cd_pronounce_word),
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = tense.form,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontFamily = PhoneticMonoFontFamily,
                                                                fontWeight = FontWeight.SemiBold
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (tense.note.isNotBlank()) {
                                                            Text(
                                                                text = tense.note,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (verbForms.isNotEmpty() && otherForms.isNotEmpty()) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                    }

                                    otherForms.forEachIndexed { index, tense ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tense.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (tense.note.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = tense.note,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceContainerLow
                                            ) {
                                                Text(
                                                    text = tense.form,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = PhoneticMonoFontFamily,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Grammatical Examples
                    if (entry.examples.isNotEmpty()) {
                        item(key = "examples") {
                            DetailSectionCard(
                                title = stringResource(R.string.section_examples),
                                icon = Icons.Rounded.FormatQuote
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    entry.examples.forEachIndexed { index, example ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            )
                                        }
                                        val exampleSpeechId = "example_${entry.id}_$index"
                                        val isSpeaking = activeSpeechId == exampleSpeechId
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = example.sentence,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = example.translation,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = example.grammarNote,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            IconButton(
                                                onClick = {
                                                    onSpeak(
                                                        exampleSpeechId,
                                                        example.sentence,
                                                        entry.language
                                                    )
                                                },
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
                                                modifier = Modifier.testTag("speak_example_$index")
                                            ) {
                                                AnimatedContent(
                                                    targetState = isSpeaking,
                                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                                    label = "example_speak_icon"
                                                ) { speaking ->
                                                    Icon(
                                                        imageVector = if (speaking) {
                                                            Icons.Rounded.GraphicEq
                                                        } else {
                                                            Icons.AutoMirrored.Rounded.VolumeUp
                                                        },
                                                        contentDescription = stringResource(R.string.cd_pronounce_example),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
