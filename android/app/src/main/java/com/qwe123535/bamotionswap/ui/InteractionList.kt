package com.qwe123535.bamotionswap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qwe123535.bamotionswap.interaction.Interaction
import com.qwe123535.bamotionswap.interaction.VictoryGroup

private sealed class InteractionRow {
    abstract val title: String
    abstract val subtitle: String

    /** [iconAsset] 为空表示这件家具没有图标（少数活动家具 SchaleDB 没有图），只显示文字。 */
    class Cafe(
        override val title: String,
        override val subtitle: String,
        val interaction: Interaction,
        val iconAsset: String,
    ) : InteractionRow()

    class Victory(
        override val title: String,
        override val subtitle: String,
        val group: VictoryGroup,
    ) : InteractionRow()
}

@Composable
fun InteractionListPane(vm: ViewerViewModel, onPickCafe: (Interaction) -> Unit, onPickVictory: (VictoryGroup) -> Unit) {
    val cafe = vm.cafeData
    val furnitureNames = vm.furnitureNames()
    var query by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(0) } // 0 = 全部, 1 = 家具互动, 2 = 胜利动作

    val rows = remember(cafe, vm.victoryGroups, furnitureNames, query, mode) {
        val q = query.trim().lowercase()
        val list = ArrayList<InteractionRow>()
        if (mode != 2) {
            cafe?.interactions?.sortedBy { it.furnitureId }?.forEach { it ->
                val title = it.displayName(furnitureNames)
                if (q.isNotEmpty() && !title.lowercase().contains(q) && !it.furnitureId.lowercase().contains(q)) return@forEach
                list.add(
                    InteractionRow.Cafe(
                        title = title,
                        subtitle = "家具互动 · " + it.participantCount + " 人 · " + String.format("%.1f", it.duration) + "s",
                        interaction = it,
                        iconAsset = "icons/furniture/" + it.furnitureId + ".webp",
                    )
                )
            }
        }
        if (mode != 1) {
            vm.victoryGroups.forEach { group ->
                val title = "胜利动作 · " + group.slots.joinToString(" / ") { s -> s.model }
                if (q.isNotEmpty() && !title.lowercase().contains(q)) return@forEach
                list.add(InteractionRow.Victory(title, "胜利动作 · " + group.slots.size + " 人", group))
            }
        }
        list
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("搜索家具 / 胜利动作", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        }
                        inner()
                    },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("全部") })
            FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("家具互动") })
            FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("胜利动作") })
        }

        Text(
            text = "互动场景：家具 " + (cafe?.interactions?.size ?: 0) + " 个 · 胜利 " + vm.victoryGroups.size +
                " 组" + if (rows.size != (cafe?.interactions?.size ?: 0) + vm.victoryGroups.size) " · 筛出 ${rows.size}" else "",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(rows) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable {
                            when (row) {
                                is InteractionRow.Cafe -> onPickCafe(row.interaction)
                                is InteractionRow.Victory -> onPickVictory(row.group)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (row is InteractionRow.Cafe) {
                        ModelIconFromAssets(row.iconAsset, size = 40)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2)
                        Text(row.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
