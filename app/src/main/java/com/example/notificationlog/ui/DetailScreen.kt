package com.example.notificationlog.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.notificationlog.data.ExportBackupHelper
import com.example.notificationlog.data.MediaHelper
import com.example.notificationlog.model.NotificationItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val UrlPattern = Regex("(https?://\\S+|www\\.\\S+)")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    item: NotificationItem?,
    onBack: () -> Unit,
    onOpenImage: (String) -> Unit,
    onDelete: (Int) -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var copied by remember { mutableStateOf(false) }
    var showLinksDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل الإشعار", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (item == null) {
            Column(modifier = Modifier.padding(innerPadding).padding(16.dp)) {
                Text("هذا الإشعار غير موجود.")
            }
            return@Scaffold
        }

        val links = remember(item.fullText) {
            UrlPattern.findAll(item.fullText)
                .map { it.value.trimEnd('.', ',', ')', ']') }
                .distinct()
                .toList()
        }
        val appIconBmp = remember(item.appIconFile) { MediaHelper.decodeBitmap(context, item.appIconFile, 128) }
        val avatarBmp = remember(item.avatarFile) { MediaHelper.decodeBitmap(context, item.avatarFile, 128) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (appIconBmp != null) {
                        Image(
                            bitmap = appIconBmp.asImageBitmap(),
                            contentDescription = item.appName,
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.appName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Accent)
                        Text(
                            item.detailTime,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                }
            }

            if (item.hasPicture) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(item.pictureFiles, key = { it }) { fileName ->
                        val bmp = remember(fileName) { MediaHelper.decodeBitmap(context, fileName, 800) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(260.dp)
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onOpenImage(fileName) }
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.hasHeaderRow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (avatarBmp != null) {
                                Image(
                                    bitmap = avatarBmp.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            if (item.hasTitle) {
                                Text(item.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (item.hasText) {
                        SelectionContainer {
                            Text(item.fullText, fontSize = 16.sp, lineHeight = 24.sp)
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetaRow("الحزمة", item.packageName)
                    if (item.hasCategory) MetaRow("التصنيف", item.category)
                    if (item.hasSubText) MetaRow("النص الفرعي", item.subText)
                    MetaRow("طول النص", item.lengthText)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("notification", item.fullText))
                            scope.launch {
                                copied = true
                                delay(1200)
                                copied = false
                            }
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text(if (copied) "تم النسخ ✓" else "نسخ النص")
                    }

                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, item.appName)
                                putExtra(Intent.EXTRA_TEXT, item.toShareText())
                            }
                            context.startActivity(Intent.createChooser(intent, item.appName))
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("مشاركة النص")
                    }
                }

                if (item.hasPicture) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val files = item.pictureFiles.map { MediaHelper.file(context, it) }
                                ExportBackupHelper.shareMultipleImages(context, files, item.appName)
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Accent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent)
                        ) {
                            Text("مشاركة كل الصور")
                        }

                        OutlinedButton(
                            onClick = {
                                var saved = 0
                                for (f in item.pictureFiles) {
                                    if (MediaHelper.saveToGallery(context, MediaHelper.file(context, f))) saved++
                                }
                                scope.launch {
                                    val msg = if (saved > 0) "تم حفظ $saved صورة في معرض الصور." else "لم يتم حفظ الصور على هذا الجهاز."
                                    snackbarHostState.showSnackbar(msg)
                                }
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Accent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent)
                        ) {
                            Text("حفظ الصور في المعرض")
                        }
                    }
                }

                if (links.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            if (links.size == 1) {
                                openUrl(context, links[0]) {
                                    scope.launch { snackbarHostState.showSnackbar("لم يتمكن التطبيق من فتح هذا الرابط.") }
                                }
                            } else {
                                showLinksDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LinkCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LinkCyan)
                    ) {
                        val label = if (links.size > 1) "الروابط داخل النص (${links.size})" else "فتح الرابط الموجود في النص"
                        Text(label)
                    }
                }

                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Danger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger)
                ) {
                    Text("حذف الإشعار")
                }
            }
        }

        if (showLinksDialog) {
            Dialog(onDismissRequest = { showLinksDialog = false }) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("اختر رابطًا لفتحه", fontWeight = FontWeight.Bold)
                        links.forEach { link ->
                            TextButton(
                                onClick = {
                                    showLinksDialog = false
                                    openUrl(context, link) {
                                        scope.launch { snackbarHostState.showSnackbar("لم يتمكن التطبيق من فتح هذا الرابط.") }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(link, color = LinkCyan, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        TextButton(onClick = { showLinksDialog = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("إلغاء", color = Danger)
                        }
                    }
                }
            }
        }

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("تأكيد الحذف") },
                text = { Text("هل تريد حذف هذا الإشعار؟") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteDialog = false
                        onDelete(item.id)
                        onBack()
                    }) {
                        Text("حذف", color = Danger)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("إلغاء")
                    }
                }
            )
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.width(105.dp)
        )
        Text(text = value, fontSize = 13.sp, modifier = Modifier.weight(1f))
    }
}

private fun openUrl(context: Context, link: String, onError: () -> Unit) {
    val url = if (link.startsWith("http")) link else "https://$link"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        onError()
    }
}
