package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.components.royalTextFieldColors
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.RoyalAmethystSurfaceHigh
import com.example.ui.theme.RoyalOutline
import com.example.ui.theme.RoyalVioletContainer
import com.example.ui.theme.SoftLilacText

private enum class DeckFilter {
    ALL,
    TRUTH,
    DARE
}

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
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var customType by remember { mutableStateOf(TruthOrDareActiveState.TYPE_TRUTH) }
    var customPromptText by remember { mutableStateOf("") }
    var deckFilter by remember { mutableStateOf(DeckFilter.ALL) }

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
            top = contentPadding.calculateTopPadding() + 16.dp,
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
                            text = "Truth or Dare",
                            style = MaterialTheme.typography.displayMedium,
                            color = CrispWhiteText
                        )
                        Text(
                            text = "Synced live for Rick & Lizz",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftLilacText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalVioletContainer,
                        border = BorderStroke(1.dp, LavenderPinkHighlight.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = null,
                                tint = LavenderPinkHighlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${prompts.size} cards",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrispWhiteText
                            )
                        }
                    }
                }

                // Player identity toggle synced across chat & Truth or Dare
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Rick", "Lizz").forEachIndexed { index, person ->
                        SegmentedButton(
                            selected = activeSender == person,
                            onClick = { onSelectSender(person) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = RoyalVioletContainer,
                                activeContentColor = LavenderPinkHighlight,
                                inactiveContainerColor = RoyalAmethystSurfaceHigh,
                                inactiveContentColor = SoftLilacText
                            ),
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("tod_player_$person")
                        ) {
                            Text("Playing as $person")
                        }
                    }
                }
            }
        }

        // Synced Live Active Card
        item {
            val isDare = activeState.activeType == TruthOrDareActiveState.TYPE_DARE
            val hasActivePrompt = activeState.activePromptText.isNotBlank()
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = RoyalAmethystSurface,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = if (isDare && hasActivePrompt) {
                            listOf(LavenderPinkHighlight, OrchidPrimary)
                        } else {
                            listOf(ElectricLavender, RoyalOutline)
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
                            color = if (isDare && hasActivePrompt) OrchidPrimary else RoyalVioletContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDare) Icons.Filled.LocalFireDepartment else Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = CrispWhiteText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when {
                                        !hasActivePrompt -> "READY TO PLAY"
                                        isDare -> "DARE"
                                        else -> "TRUTH"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CrispWhiteText,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        if (activeState.roundCount > 0L) {
                            Text(
                                text = "Round ${activeState.roundCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftLilacText
                            )
                        }
                    }

                    ButterflyDivider()

                    Text(
                        text = if (hasActivePrompt) {
                            activeState.activePromptText
                        } else {
                            "Tap Truth or Dare below to draw a card — it appears live on both phones!"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 28.sp),
                        color = CrispWhiteText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    if (hasActivePrompt) {
                        Text(
                            text = "Picked by ${activeState.pickedBy} • Added by ${activeState.activeAddedBy}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LavenderPinkHighlight
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onPickTruth,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalVioletContainer,
                                contentColor = CrispWhiteText
                            ),
                            border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("tod_pick_truth_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = LavenderPinkHighlight,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Truth", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = onPickDare,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrchidPrimary,
                                contentColor = CrispWhiteText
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
                }
            }
        }

        // Add Custom Truth / Dare Form
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RoyalAmethystSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, RoyalOutline),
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
                            tint = LavenderPinkHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Add Custom Truth / Dare",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhiteText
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
                                    activeContainerColor = RoyalVioletContainer,
                                    activeContentColor = LavenderPinkHighlight,
                                    inactiveContainerColor = RoyalAmethystSurfaceHigh,
                                    inactiveContentColor = SoftLilacText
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
                            containerColor = OrchidPrimary,
                            contentColor = CrispWhiteText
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
                    color = CrispWhiteText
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
                                selectedContainerColor = RoyalVioletContainer,
                                selectedLabelColor = LavenderPinkHighlight,
                                containerColor = RoyalAmethystSurfaceHigh,
                                labelColor = SoftLilacText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = RoyalOutline,
                                selectedBorderColor = ElectricLavender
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
                color = RoyalAmethystSurface.copy(alpha = 0.88f),
                border = BorderStroke(
                    1.dp,
                    if (item.remoteId == activeState.activePromptId && activeState.activePromptText.isNotBlank()) {
                        LavenderPinkHighlight
                    } else {
                        RoyalOutline.copy(alpha = 0.75f)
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
                                color = if (isDareItem) OrchidPrimary.copy(alpha = 0.85f) else RoyalVioletContainer
                            ) {
                                Text(
                                    text = if (isDareItem) "DARE" else "TRUTH",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CrispWhiteText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = if (item.isDefault) "Classic" else "Custom • ${item.addedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isDefault) SoftLilacText else LavenderPinkHighlight
                            )
                        }
                        Text(
                            text = item.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhiteText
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
