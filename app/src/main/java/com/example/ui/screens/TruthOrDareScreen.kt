package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TruthOrDarePromptEntity
import com.example.data.remote.TruthOrDareActiveState
import com.example.ui.components.ButterflyDivider
import com.example.ui.components.SenderAvatar
import com.example.ui.components.royalTextFieldColors
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme

private enum class DeckFilter {
    ALL,
    TRUTH,
    DARE
}

private enum class PlayMode(val label: String, val tag: String) {
    TRUTH_OR_DARE("Truth or Dare", "play_mode_tod"),
    QUIZ("Quiz", "play_mode_quiz"),
    NEVER_HAVE_I_EVER("Never Have I Ever", "play_mode_nhie"),
    DAILY_QUESTION("Daily Question", "play_mode_daily")
}

private val QuizPrompts = listOf(
    "What is my go-to comfort snack when I'm missing you?",
    "Where did Rick & Lizz first share quick hellos and small talk?",
    "Which date marks the exact day Rick & Lizz made it official?",
    "What color butterfly always reminds us of our quiet love story?"
)

private val NeverHaveIEverPrompts = listOf(
    "Never have I ever re-read our old messages with a huge smile.",
    "Never have I ever stayed on a call past midnight just hearing the other breathe.",
    "Never have I ever smiled at my phone in public because of a text from you.",
    "Never have I ever planned our reunion hug down to the exact second."
)

private val DailyQuestionPrompts = listOf(
    "What small detail about today made you think of your partner?",
    "If we had one free evening together right now, how would we spend it?",
    "What song lyric best describes your mood toward us today?",
    "What is one promise you want to keep for next month?"
)

@Composable
fun TruthOrDareScreen(
    prompts: List<TruthOrDarePromptEntity>,
    activeState: TruthOrDareActiveState,
    activeSender: String,
    onSelectSender: (String) -> Unit,
    onPickTruth: () -> Unit,
    onPickDare: () -> Unit,
    onSelectSpecificPrompt: (TruthOrDarePromptEntity) -> Unit,
    onAddCustomPrompt: (type: String, prompt: String) -> Unit,
    onDeletePrompt: (Int) -> Unit,
    onOpenChat: () -> Unit = {},
    onStartCall: () -> Unit = {},
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalUsAppTheme.current
    var customType by remember { mutableStateOf(TruthOrDareActiveState.TYPE_TRUTH) }
    var customPromptText by remember { mutableStateOf("") }
    var deckFilter by remember { mutableStateOf(DeckFilter.ALL) }
    var selectedPlayMode by remember { mutableStateOf(PlayMode.TRUTH_OR_DARE) }
    var bonusPromptIndex by remember { mutableIntStateOf(0) }

    val truthCount = remember(prompts) { prompts.count { it.type == TruthOrDareActiveState.TYPE_TRUTH } }
    val dareCount = remember(prompts) { prompts.count { it.type == TruthOrDareActiveState.TYPE_DARE } }
    val filteredPrompts = remember(prompts, deckFilter) {
        when (deckFilter) {
            DeckFilter.ALL -> prompts
            DeckFilter.TRUTH -> prompts.filter { it.type == TruthOrDareActiveState.TYPE_TRUTH }
            DeckFilter.DARE -> prompts.filter { it.type == TruthOrDareActiveState.TYPE_DARE }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .testTag("truth_or_dare_screen")
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 660.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Play Together",
                            style = MaterialTheme.typography.displayMedium,
                            color = appTheme.textPrimary
                        )
                        Text(
                            text = "Synced live for Rick & Lizz",
                            style = MaterialTheme.typography.bodyMedium,
                            color = appTheme.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = appTheme.container,
                        border = BorderStroke(1.dp, appTheme.highlight.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = null,
                                tint = appTheme.highlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${prompts.size} cards",
                                style = MaterialTheme.typography.labelMedium,
                                color = appTheme.textPrimary
                            )
                        }
                    }
                }

                // Mode pills row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("play_mode_pills"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayMode.entries.forEach { mode ->
                        val isSelected = selectedPlayMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPlayMode = mode },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = appTheme.container,
                                selectedLabelColor = appTheme.highlight,
                                containerColor = appTheme.surface,
                                labelColor = appTheme.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = appTheme.outline,
                                selectedBorderColor = appTheme.glowBorder
                            ),
                            modifier = Modifier.testTag(mode.tag)
                        )
                    }
                }

                // Player identity toggle synced across chat & Play
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Rick", "Lizz").forEachIndexed { index, person ->
                        SegmentedButton(
                            selected = activeSender == person,
                            onClick = { onSelectSender(person) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = appTheme.container,
                                activeContentColor = appTheme.highlight,
                                inactiveContainerColor = appTheme.surfaceHigh,
                                inactiveContentColor = appTheme.textSecondary
                            ),
                            icon = {
                                SenderAvatar(sender = person, size = 18.dp)
                            },
                            modifier = Modifier.testTag("tod_player_$person")
                        ) {
                            Text("Playing as $person")
                        }
                    }
                }
            }
        }

        // Active Play Card
        item {
            val isDare = activeState.activeType == TruthOrDareActiveState.TYPE_DARE
            val hasActivePrompt = activeState.activePromptText.isNotBlank()
            val modeList = when (selectedPlayMode) {
                PlayMode.QUIZ -> QuizPrompts
                PlayMode.NEVER_HAVE_I_EVER -> NeverHaveIEverPrompts
                PlayMode.DAILY_QUESTION -> DailyQuestionPrompts
                PlayMode.TRUTH_OR_DARE -> emptyList()
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = appTheme.surface,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = if (isDare && hasActivePrompt && selectedPlayMode == PlayMode.TRUTH_OR_DARE) {
                            listOf(appTheme.highlight, appTheme.primary)
                        } else {
                            listOf(appTheme.glowBorder, appTheme.outline)
                        }
                    )
                ),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 660.dp)
                    .testTag("tod_active_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDare && hasActivePrompt && selectedPlayMode == PlayMode.TRUTH_OR_DARE) {
                                appTheme.primary
                            } else {
                                appTheme.container
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDare && selectedPlayMode == PlayMode.TRUTH_OR_DARE) {
                                        Icons.Filled.LocalFireDepartment
                                    } else {
                                        Icons.Filled.Favorite
                                    },
                                    contentDescription = null,
                                    tint = appTheme.textPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when (selectedPlayMode) {
                                        PlayMode.QUIZ -> "COUPLE QUIZ"
                                        PlayMode.NEVER_HAVE_I_EVER -> "NEVER HAVE I EVER"
                                        PlayMode.DAILY_QUESTION -> "DAILY QUESTION"
                                        PlayMode.TRUTH_OR_DARE -> when {
                                            !hasActivePrompt -> "TRUTH OR DARE"
                                            isDare -> "DARE"
                                            else -> "TRUTH"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = appTheme.textPrimary,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SenderAvatar(sender = activeSender, size = 22.dp)
                            if (activeState.roundCount > 0L) {
                                Text(
                                    text = "Round ${activeState.roundCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = appTheme.textSecondary
                                )
                            }
                        }
                    }

                    ButterflyDivider()

                    val activeDisplayText = if (selectedPlayMode == PlayMode.TRUTH_OR_DARE) {
                        if (hasActivePrompt) {
                            activeState.activePromptText
                        } else {
                            "Tap Truth or Dare below to draw a card — it appears live on both phones!"
                        }
                    } else {
                        modeList[bonusPromptIndex % modeList.size]
                    }

                    Text(
                        text = activeDisplayText,
                        style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 28.sp),
                        color = appTheme.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    if (selectedPlayMode == PlayMode.TRUTH_OR_DARE && hasActivePrompt) {
                        Text(
                            text = "Picked by ${activeState.pickedBy} • Added by ${activeState.activeAddedBy}",
                            style = MaterialTheme.typography.labelMedium,
                            color = appTheme.highlight
                        )
                    }

                    // Streak & deck stats row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayStatPill(
                            label = "Rounds: ${activeState.roundCount}",
                            modifier = Modifier.weight(1f)
                        )
                        PlayStatPill(
                            label = "$truthCount Truths",
                            modifier = Modifier.weight(1f)
                        )
                        PlayStatPill(
                            label = "$dareCount Dares",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (selectedPlayMode == PlayMode.TRUTH_OR_DARE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onPickTruth,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appTheme.container,
                                    contentColor = appTheme.textPrimary
                                ),
                                border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("tod_pick_truth_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = appTheme.highlight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Truth", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = onPickDare,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appTheme.primary,
                                    contentColor = appTheme.textPrimary
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("tod_pick_dare_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Dare", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    } else {
                        Button(
                            onClick = { bonusPromptIndex += 1 },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = appTheme.primary,
                                contentColor = appTheme.textPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("tod_next_mode_prompt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Next ${selectedPlayMode.label} Card")
                        }
                    }

                    // Answer in Call / Answer in Chat / Skip / Reroll quick actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onStartCall,
                            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tod_answer_in_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = null,
                                tint = appTheme.highlight,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Answer in Call", style = MaterialTheme.typography.labelSmall, color = appTheme.highlight)
                        }

                        OutlinedButton(
                            onClick = onOpenChat,
                            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tod_answer_in_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = null,
                                tint = appTheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Answer in Chat", style = MaterialTheme.typography.labelSmall, color = appTheme.textPrimary)
                        }

                        OutlinedButton(
                            onClick = {
                                if (selectedPlayMode == PlayMode.TRUTH_OR_DARE) {
                                    if (isDare) onPickDare() else onPickTruth()
                                } else {
                                    bonusPromptIndex += 1
                                }
                            },
                            border = BorderStroke(1.dp, appTheme.outline),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp)
                                .testTag("tod_skip_reroll_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Skip or reroll prompt",
                                tint = appTheme.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reroll", style = MaterialTheme.typography.labelSmall, color = appTheme.textSecondary)
                        }
                    }
                }
            }
        }

        // Add Custom Truth / Dare Form
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = appTheme.surface,
                border = BorderStroke(1.dp, appTheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 660.dp)
                    .testTag("tod_custom_form_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = appTheme.highlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add Custom Truth / Dare",
                            style = MaterialTheme.typography.titleMedium,
                            color = appTheme.textPrimary
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val options = listOf(
                            TruthOrDareActiveState.TYPE_TRUTH to "Truth",
                            TruthOrDareActiveState.TYPE_DARE to "Dare"
                        )
                        options.forEachIndexed { index, (value, label) ->
                            SegmentedButton(
                                selected = customType == value,
                                onClick = { customType = value },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = appTheme.container,
                                    activeContentColor = appTheme.highlight,
                                    inactiveContainerColor = appTheme.surfaceHigh,
                                    inactiveContentColor = appTheme.textSecondary
                                ),
                                modifier = Modifier.testTag("tod_custom_type_$value")
                            ) {
                                Text(label)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customPromptText,
                        onValueChange = { customPromptText = it },
                        label = { Text("Your custom prompt") },
                        placeholder = { Text("Write a custom truth question or fun dare...") },
                        minLines = 2,
                        maxLines = 4,
                        colors = royalTextFieldColors(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tod_custom_input")
                    )

                    Button(
                        onClick = {
                            val trimmed = customPromptText.trim()
                            if (trimmed.isNotEmpty()) {
                                onAddCustomPrompt(customType, trimmed)
                                customPromptText = ""
                            }
                        },
                        enabled = customPromptText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = appTheme.primary,
                            contentColor = appTheme.textPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tod_add_custom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save to Shared Deck", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Deck Filter Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 660.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Shared Deck",
                    style = MaterialTheme.typography.titleMedium,
                    color = appTheme.textPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(DeckFilter.ALL, "All (${prompts.size})", "tod_filter_all"),
                        Triple(DeckFilter.TRUTH, "Truths ($truthCount)", "tod_filter_truth"),
                        Triple(DeckFilter.DARE, "Dares ($dareCount)", "tod_filter_dare")
                    ).forEach { (filter, label, tag) ->
                        val selected = deckFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { deckFilter = filter },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = appTheme.container,
                                selectedLabelColor = appTheme.highlight,
                                containerColor = appTheme.surface,
                                labelColor = appTheme.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = appTheme.outline,
                                selectedBorderColor = appTheme.glowBorder
                            ),
                            modifier = Modifier.testTag(tag)
                        )
                    }
                }
            }
        }

        items(
            items = filteredPrompts,
            key = { it.id }
        ) { item ->
            val isDareItem = item.type == TruthOrDareActiveState.TYPE_DARE
            Surface(
                onClick = { onSelectSpecificPrompt(item) },
                shape = RoundedCornerShape(18.dp),
                color = appTheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (item.remoteId == activeState.activePromptId && activeState.activePromptText.isNotBlank()) {
                        appTheme.highlight
                    } else {
                        appTheme.outline
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 660.dp)
                    .testTag("tod_deck_item_${item.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDareItem) appTheme.primary.copy(alpha = 0.85f) else appTheme.container
                            ) {
                                Text(
                                    text = if (isDareItem) "DARE" else "TRUTH",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = appTheme.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = if (item.isDefault) "Classic" else "Custom • ${item.addedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isDefault) appTheme.textSecondary else appTheme.highlight
                            )
                        }
                        Text(
                            text = item.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appTheme.textPrimary
                        )
                    }

                    if (!item.isDefault) {
                        IconButton(
                            onClick = { onDeletePrompt(item.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete custom prompt",
                                tint = ErrorBlush.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayStatPill(
    label: String,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalUsAppTheme.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = appTheme.surfaceHigh,
        border = BorderStroke(1.dp, appTheme.outline),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = appTheme.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}
