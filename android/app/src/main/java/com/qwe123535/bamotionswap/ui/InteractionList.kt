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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
    val rows = remember(cafe, vm.victoryGroups, furnitureNames) {
        val list = ArrayList<InteractionRow>()
        cafe?.interactions?.sortedBy { it.furnitureId }?.forEach { it ->
            list.add(
                InteractionRow.Cafe(
                    title = it.displayName(furnitureNames),
                    subtitle = "家具互动 · " + it.participantCount + " 人 · " + String.format("%.1f", it.duration) + "s",
                    interaction = it,
                    iconAsset = "icons/furniture/" + it.furnitureId + ".webp",
                )
            )
        }
        vm.victoryGroups.forEach { list.add(InteractionRow.Victory("胜利动作 · " + it.slots.joinToString(" / ") { s -> s.model }, "胜利动作 · " + it.slots.size + " 人", it)) }
        list
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "互动场景：家具 " + (cafe?.interactions?.size ?: 0) + " 个 · 胜利 " + vm.victoryGroups.size + " 组",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
