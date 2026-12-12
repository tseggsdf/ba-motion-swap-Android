package com.qwe123535.bamotionswap.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 3D 环境选择：把互动数据里的一件游戏家具当场景摆在角色身后。
 * 家具 GLB 从模型仓库按 `furniture/<id>.glb` 拉取，下载后进本机缓存。
 */
@Composable
fun EnvironmentDialog(vm: ViewerViewModel, onDismiss: () -> Unit) {
    val names = vm.furnitureNames()
    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.importEnvironment(uri)
            onDismiss()
        }
    }
    val ids = remember(vm.cafeData) {
        vm.cafeData?.interactions?.map { it.furnitureId }?.distinct()?.sorted() ?: emptyList()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("3D 环境") },
        text = {
            Column {
                Text(
                    "把一件游戏家具当场景摆在角色身后（首次使用会下载并缓存）。共 ${ids.size} 件可选。",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { modelPicker.launch(arrayOf("*/*")) }) {
                        Text("导入自定义模型…")
                    }
                    if (vm.customEnvironment != null) {
                        Text("当前：${vm.customEnvironment}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .padding(top = 8.dp),
                ) {
                    items(ids, key = { it }) { id ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.setEnvironment(id)
                                    onDismiss()
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ModelIconFromAssets("icons/furniture/" + id + ".webp", size = 34)
                            Text(names[id] ?: id, fontSize = 13.sp, maxLines = 2)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.clearEnvironment()
                onDismiss()
            }) { Text("无环境") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}
