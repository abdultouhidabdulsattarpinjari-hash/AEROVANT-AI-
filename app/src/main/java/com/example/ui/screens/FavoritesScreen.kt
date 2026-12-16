package com.example.ui.screens

import com.example.ui.theme.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ToolRegistry
import com.example.model.ToolDefinition
import com.example.ui.components.ToolSharedElementKey
import com.example.ui.components.ToolSharedElementPart
import com.example.ui.components.sharedToolBounds
import com.example.ui.components.sharedToolTitle
import com.example.ui.components.springPressScale
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet

@Composable
fun FavoritesScreen(
    favoriteToolIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onNavigateToTools: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val favoritedTools = remember(favoriteToolIds, searchQuery) {
        ToolRegistry.allTools.filter { tool ->
            tool.id in favoriteToolIds &&
                (searchQuery.isBlank() ||
                    tool.name.contains(searchQuery, ignoreCase = true) ||
                    tool.description.contains(searchQuery, ignoreCase = true) ||
                    tool.category.displayName.contains(searchQuery, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AerovantDeepNavy),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "FAVORITE AI TOOLS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantCyan,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your Bookmarked Studio Power",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AerovantViolet.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${favoriteToolIds.size} Saved",
                                style = MaterialTheme.typography.labelMedium,
                                color = AerovantViolet,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search your favorites...", color = AerovantTextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AerovantCyan) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorites_search_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AerovantNavyCard,
                        unfocusedContainerColor = AerovantNavyCard,
                        disabledContainerColor = AerovantNavyCard,
                        focusedBorderColor = AerovantCyan,
                        unfocusedBorderColor = AerovantNavyBorder,
                        focusedTextColor = AerovantTextPrimary,
                        unfocusedTextColor = AerovantTextPrimary
                    ),
                    singleLine = true
                )
            }
        }

        if (favoritedTools.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    border = BorderStroke(1.dp, AerovantNavyBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AerovantCyan.copy(alpha = 0.12f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = AerovantCyan,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "No Favorite Tools Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Tap the heart icon on any tool card in AI Tools directory or Dashboard to pin it here for instant access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AerovantTextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AerovantElectricBlue,
                            modifier = Modifier
                                .clickable { onNavigateToTools() }
                                .testTag("explore_tools_empty_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Explore All 100 AI Tools", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            items(favoritedTools, key = { it.id }) { tool ->
                val interactionSource = remember(tool.id) { MutableInteractionSource() }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .springPressScale(interactionSource)
                        .sharedToolBounds(ToolSharedElementKey(tool.id, ToolSharedElementPart.CONTAINER))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple()
                        ) { onOpenTool(tool) }
                        .testTag("favorite_tool_card_${tool.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    border = BorderStroke(1.dp, AerovantNavyBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AerovantNavySurface,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = AerovantCyan,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = tool.category.displayName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantTextMuted,
                                        fontSize = 10.sp,
                                        modifier = Modifier.sharedToolBounds(
                                            ToolSharedElementKey(tool.id, ToolSharedElementPart.CATEGORY_BADGE)
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AerovantAmber.copy(alpha = 0.16f),
                                        modifier = Modifier.sharedToolBounds(
                                            ToolSharedElementKey(tool.id, ToolSharedElementPart.CREDIT_PILL)
                                        )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Default.Bolt, contentDescription = null, tint = AerovantAmber, modifier = Modifier.size(10.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "${tool.creditCost} cr",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AerovantAmber,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = tool.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AerovantTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.sharedToolTitle(
                                        ToolSharedElementKey(tool.id, ToolSharedElementPart.TITLE)
                                    )
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = tool.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AerovantTextSecondary,
                                    maxLines = 2,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        IconButton(
                            onClick = { onToggleFavorite(tool.id) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("favorite_toggle_${tool.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Remove from Favorites",
                                tint = AerovantViolet
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }
}
