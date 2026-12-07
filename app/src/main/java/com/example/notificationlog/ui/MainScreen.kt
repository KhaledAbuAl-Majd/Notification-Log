package com.example.notificationlog.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.notificationlog.data.ExportBackupHelper
import com.example.notificationlog.data.MediaHelper
import com.example.notificationlog.model.AppRow
import com.example.notificationlog.model.DayRow
import com.example.notificationlog.model.ItemRow
import com.example.notificationlog.model.NotificationItem
import com.example.notificationlog.model.ThemeMode
import com.example.notificationlog.service.ListenerAccess
import com.example.notificationlog.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenDetail: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val dark = LocalAppDarkTheme.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showExportDialog by remember { mutableStateOf(false) }
    var deleteDialogTitle by remember { mutableStateOf<String?>(null) }
    var deleteDialogMessage by remember { mutableStateOf("") }
    var deleteAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val themeButtonText = when (viewModel.themeMode) {
        ThemeMode.LIGHT -> "☀️ فاتح"
        ThemeMode.DARK -> "🌙 داكن"
        ThemeMode.SYSTEM -> "📱 الهاتف"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("سجل الإشعارات", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    TextButton(
                        onClick = { viewModel.cycleThemeMode() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(themeButtonText, color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = onOpenSettings,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = Accent)
                        Spacer(Modifier.width(4.dp))
                        Text("الإعدادات", color = Accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!viewModel.hasAccess) {
                BannerCard(
                    text = "يحتاج التطبيق إلى إذن الوصول إلى الإشعارات ليبدأ التسجيل.",
                    buttonText = "منح الإذن",
                    bg = if (dark) Color(0xFF3A2F10) else Color(0xFFFFF4D6),
                    fg = if (dark) Color(0xFFFFE9A8) else Color(0xFF5C4300),
                    onClick = { ListenerAccess.openNotificationAccess(context) }
                )
            }

            if (viewModel.batteryRestricted) {
                BannerCard(
                    text = "لضمان التسجيل الدائم حتى بعد إعادة التشغيل، استثنِ التطبيق من توفير البطارية.",
                    buttonText = "استثناء من توفير البطارية",
                    bg = if (dark) Color(0xFF0F2A3A) else Color(0xFFE0F2FE),
                    fg = if (dark) Color(0xFFBAE6FD) else Color(0xFF0C4A6E),
                    onClick = { ListenerAccess.requestUnrestrictedBattery(context) }
                )
            }

            OutlinedTextField(
                value = viewModel.search,
                onValueChange = { viewModel.onSearchChange(it) },
                placeholder = { Text("ابحث في العنوان أو النص أو اسم التطبيق", fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = Color.Transparent
                ),
                trailingIcon = {
                    if (viewModel.search.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = viewModel.summary,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.cycleDisplayFilterMode() },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        border = BorderStroke(
                            width = if (viewModel.isDisplayFiltered) 1.5.dp else 1.dp,
                            color = if (viewModel.isDisplayFiltered) Accent else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (viewModel.isDisplayFiltered) Accent else MaterialTheme.colorScheme.onBackground
                        )
                    ) {
                        Text(viewModel.displayFilterLabel, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { viewModel.cycleMode() },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text(viewModel.mode.label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (!viewModel.selectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showExportDialog = true },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("تصدير ومشاركة")
                    }
                    OutlinedButton(
                        onClick = {
                            deleteDialogTitle = viewModel.deleteAllText
                            deleteDialogMessage = when {
                                viewModel.isSearching ->
                                    "سيتم حذف ${viewModel.total} إشعارًا مطابقًا للبحث فقط، وستبقى باقي الإشعارات. هل أنت متأكد؟"
                                viewModel.isDisplayFiltered ->
                                    "سيتم حذف ${viewModel.total} إشعارًا ظاهرًا حسب فلتر العرض فقط، وستبقى الإشعارات المخفية محفوظة. هل أنت متأكد؟"
                                else ->
                                    "سيتم حذف جميع الإشعارات والصور المسجلة. هل أنت متأكد؟"
                            }
                            deleteAction = { viewModel.deleteAll() }
                        },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Danger),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger)
                    ) {
                        Text(viewModel.deleteAllText)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.endSelection() },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Accent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent)
                    ) {
                        Text("إلغاء التحديد")
                    }
                    Button(
                        onClick = {
                            if (viewModel.selectedIds.isNotEmpty()) {
                                deleteDialogTitle = "حذف المحدد"
                                deleteDialogMessage = "سيتم حذف ${viewModel.selectedIds.size} إشعارًا. متابعة؟"
                                deleteAction = { viewModel.deleteSelected() }
                            }
                        },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Danger)
                    ) {
                        Text(viewModel.selectedText)
                    }
                }
            }

            if (viewModel.rows.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔔", fontSize = 44.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (viewModel.isDisplayFiltered) "لا توجد إشعارات مطابقة لفلتر العرض الحالي"
                            else "لا توجد إشعارات مسجلة بعد",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (viewModel.isDisplayFiltered) "يمكنك تعديل فلتر العرض من الزر أعلاه أو من الإعدادات"
                            else "ستظهر هنا الإشعارات الجديدة تلقائيًا",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(viewModel.rows, key = { it.rowKey }) { row ->
                        when (row) {
                            is DayRow -> DayHeaderRow(
                                row = row,
                                onDelete = {
                                    deleteDialogTitle = "حذف اليوم"
                                    deleteDialogMessage = "سيتم حذف ${row.items.size} إشعارًا من \"${row.title}\". متابعة؟"
                                    deleteAction = { viewModel.deleteGroup(row.items) }
                                }
                            )
                            is AppRow -> AppHeaderRow(
                                row = row,
                                onDelete = {
                                    deleteDialogTitle = "حذف المجموعة"
                                    deleteDialogMessage = "سيتم حذف ${row.items.size} إشعارًا من \"${row.name}\". متابعة؟"
                                    deleteAction = { viewModel.deleteGroup(row.items) }
                                }
                            )
                            is ItemRow -> NotificationCard(
                                item = row.item,
                                selectionMode = viewModel.selectionMode,
                                isSelected = row.item.id in viewModel.selectedIds,
                                onClick = {
                                    if (viewModel.selectionMode) viewModel.toggleSelect(row.item.id)
                                    else onOpenDetail(row.item.id)
                                },
                                onLongOrDoubleClick = {
                                    if (!viewModel.selectionMode) viewModel.startSelection(row.item.id)
                                    else viewModel.toggleSelect(row.item.id)
                                }
                            )
                        }
                    }

                    if (viewModel.hasMore) {
                        item(key = "load_more") {
                            OutlinedButton(
                                onClick = { viewModel.loadMore() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Accent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent)
                            ) {
                                Text("عرض المزيد")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        ExportDialog(
            onDismiss = { showExportDialog = false },
            onSelectFormat = { format ->
                showExportDialog = false
                viewModel.export(format) { file, mime ->
                    ExportBackupHelper.shareFile(context, file, mime, "تصدير الإشعارات")
                }
            },
            onBackup = {
                showExportDialog = false
                viewModel.exportBackup(
                    onReady = { file ->
                        ExportBackupHelper.shareFile(context, file, "application/octet-stream", "نسخة احتياطية")
                    },
                    onError = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }
        )
    }

    deleteDialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { deleteDialogTitle = null },
            title = { Text(title) },
            text = { Text(deleteDialogMessage) },
            confirmButton = {
                TextButton(onClick = {
                    deleteAction?.invoke()
                    deleteDialogTitle = null
                }) {
                    Text("حذف", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialogTitle = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (viewModel.retentionPromptCount > 0) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissRetentionPrompt() },
            title = { Text("تنظيف الإشعارات القديمة") },
            text = { Text("يوجد ${viewModel.retentionPromptCount} إشعارًا قديمًا. هل تريد حذفها؟") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmRetentionDelete() }) {
                    Text("حذف", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissRetentionPrompt() }) {
                    Text("لاحقًا")
                }
            }
        )
    }
}

@Composable
private fun BannerCard(
    text: String,
    buttonText: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text, color = fg, fontSize = 13.sp)
            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) {
                Text(buttonText)
            }
        }
    }
}

@Composable
private fun DayHeaderRow(row: DayRow, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(row.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(
            row.countText,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
        TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("حذف اليوم", fontSize = 12.sp, color = Danger)
        }
    }
}

@Composable
private fun AppHeaderRow(row: AppRow, onDelete: () -> Unit) {
    val context = LocalContext.current
    val bmp = remember(row.iconFile) { MediaHelper.decodeBitmap(context, row.iconFile, 96) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = row.name,
                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit
            )
        }
        Text(
            row.name,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("حذف", fontSize = 12.sp, color = Danger)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationCard(
    item: NotificationItem,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongOrDoubleClick: () -> Unit
) {
    val context = LocalContext.current
    val iconBmp = remember(item.appIconFile) { MediaHelper.decodeBitmap(context, item.appIconFile, 128) }
    val avatarBmp = remember(item.avatarFile) { MediaHelper.decodeBitmap(context, item.avatarFile, 128) }
    val picBmp = remember(item.pictureFile) {
        item.pictureFiles.firstOrNull()?.let { MediaHelper.decodeBitmap(context, it, 640) }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (isSelected) BorderStroke(1.5.dp, Accent) else null,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongOrDoubleClick,
                onDoubleClick = onLongOrDoubleClick
            )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() }
                )
            }

            if (iconBmp != null) {
                Image(
                    bitmap = iconBmp.asImageBitmap(),
                    contentDescription = item.appName,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.appName.take(1), fontWeight = FontWeight.Bold, color = Accent)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = item.appName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.hasRepeat) {
                        Surface(
                            color = Accent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = item.repeatText,
                                color = Color.White,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = item.timeText,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                if (item.hasHeaderRow) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (avatarBmp != null) {
                            Image(
                                bitmap = avatarBmp.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(26.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        if (item.hasTitle) {
                            Text(
                                text = item.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (item.hasText) {
                    Text(
                        text = item.fullText,
                        fontSize = 14.sp,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }

                if (picBmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            bitmap = picBmp.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        if (item.hasMultiplePictures) {
                            Surface(
                                color = Color(0xB0000000),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                            ) {
                                Text(
                                    text = item.pictureCountText,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportDialog(
    onDismiss: () -> Unit,
    onSelectFormat: (String) -> Unit,
    onBackup: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تصدير النتائج الحالية", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                TextButton(onClick = { onSelectFormat("csv") }, modifier = Modifier.fillMaxWidth()) {
                    Text("ملف CSV (يفتح في إكسل)", modifier = Modifier.fillMaxWidth())
                }
                TextButton(onClick = { onSelectFormat("json") }, modifier = Modifier.fillMaxWidth()) {
                    Text("ملف JSON", modifier = Modifier.fillMaxWidth())
                }
                TextButton(onClick = { onSelectFormat("txt") }, modifier = Modifier.fillMaxWidth()) {
                    Text("ملف نصي TXT", modifier = Modifier.fillMaxWidth())
                }
                TextButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
                    Text("نسخة احتياطية كاملة (بالصور)", color = Accent, modifier = Modifier.fillMaxWidth())
                }
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("إلغاء", color = Danger)
                }
            }
        }
    }
}
