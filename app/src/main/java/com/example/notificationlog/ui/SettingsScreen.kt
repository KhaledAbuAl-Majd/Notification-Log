package com.example.notificationlog.ui

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notificationlog.data.AppSettings
import com.example.notificationlog.data.DatabaseHelper
import com.example.notificationlog.data.ExportBackupHelper
import com.example.notificationlog.model.AppFilterRow
import com.example.notificationlog.model.ThemeMode
import com.example.notificationlog.service.ListenerAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    onDataChanged: () -> Unit
) {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    val db = remember { DatabaseHelper.getInstance(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var retentionText by remember { mutableStateOf(settings.retentionDays.toString()) }
    var autoDelete by remember { mutableStateOf(settings.retentionAuto) }
    var manualDaysText by remember { mutableStateOf("") }

    var fromDateMillis by remember { mutableLongStateOf(dayStart(System.currentTimeMillis() - 7 * 86_400_000L)) }
    var toDateMillis by remember { mutableLongStateOf(dayStart(System.currentTimeMillis())) }

    val recordFilterModes = listOf(
        "off" to "حفظ كل التطبيقات",
        "black" to "استثناء تطبيقات من الحفظ (قائمة سوداء)",
        "white" to "حفظ تطبيقات معيّنة فقط (قائمة بيضاء)"
    )
    var filterMode by remember { mutableStateOf(settings.filterMode) }
    val recordApps = remember { mutableStateListOf<AppFilterRow>() }

    val displayFilterModes = listOf(
        "off" to "عرض كل الإشعارات المحفوظة",
        "black" to "إخفاء تطبيقات معيّنة (قائمة سوداء)",
        "white" to "عرض تطبيقات معيّنة فقط (قائمة بيضاء)"
    )
    var displayFilterMode by remember { mutableStateOf(settings.displayFilterMode) }
    val displayApps = remember { mutableStateListOf<AppFilterRow>() }

    var confirmTitle by remember { mutableStateOf<String?>(null) }
    var confirmMessage by remember { mutableStateOf("") }
    var confirmAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun loadApps() {
        scope.launch {
            val (loadedRecord, loadedDisplay) = withContext(Dispatchers.IO) {
                val recSelected = settings.filterPackages
                val dispSelected = settings.displayFilterPackages
                val grouped = db.get(null, null)
                    .groupBy { it.packageName }
                    .map { (pkg, list) -> pkg to list.first().appName }
                    .sortedBy { it.second }
                val rec = grouped.map { (pkg, name) -> AppFilterRow(pkg, name, pkg in recSelected) }
                val disp = grouped.map { (pkg, name) -> AppFilterRow(pkg, name, pkg in dispSelected) }
                rec to disp
            }
            recordApps.clear()
            recordApps.addAll(loadedRecord)
            displayApps.clear()
            displayApps.addAll(loadedDisplay)
        }
    }

    LaunchedEffect(Unit) { loadApps() }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { ExportBackupHelper.importBackup(context, uri) }
                onDataChanged()
                loadApps()
                snackbarHostState.showSnackbar(
                    "تمت إضافة ${result.added} إشعارًا جديدًا، وتحديث ${result.updated}، ونسخ ${result.media} ملف وسائط."
                )
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("تعذّر استيراد الملف: ${e.message}")
            }
        }
    }

    val accessText = if (ListenerAccess.isEnabled(context)) "مفعّل ✅" else "غير مفعّل ⚠️"
    val batteryText = if (ListenerAccess.isBatteryUnrestricted(context)) "مفعّل ✅" else "غير مفعّل ⚠️"
    val lastConnected = settings.lastConnected.ifEmpty { "لا يوجد بعد" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsCard(title = "مظهر التطبيق") {
                Text(
                    "اختر المظهر المناسب: فاتح، داكن، أو اتباع وضع الهاتف تلقائيًا.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEach { option ->
                        val selected = themeMode == option
                        if (selected) {
                            Button(
                                onClick = { onThemeModeChange(option) },
                                modifier = Modifier.weight(1f).height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent)
                            ) {
                                Text(option.label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onThemeModeChange(option) },
                                modifier = Modifier.weight(1f).height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                border = BorderStroke(1.dp, Accent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent)
                            ) {
                                Text(option.label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            SettingsCard(title = "حالة خدمة التسجيل") {
                Text(
                    "إذن الإشعارات: $accessText\nاستثناء البطارية: $batteryText\nآخر اتصال للخدمة: $lastConnected",
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { ListenerAccess.openNotificationAccess(context) },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("إذن الإشعارات", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { ListenerAccess.requestUnrestrictedBattery(context) },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("استثناء البطارية", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { ListenerAccess.openAppInfo(context) },
                        modifier = Modifier.weight(1f).height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("معلومات التطبيق", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            SettingsCard(title = "مدة الاحتفاظ بالإشعارات") {
                Text(
                    "احذف تلقائيًا كل إشعار أقدم من عدد الأيام هذا. اتركه صفرًا لإيقاف الحذف التلقائي.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = retentionText,
                        onValueChange = { retentionText = it },
                        placeholder = { Text("عدد الأيام (0 = بدون حذف)", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val days = retentionText.toIntOrNull()
                            if (days == null || days < 0) {
                                scope.launch { snackbarHostState.showSnackbar("أدخل رقمًا صحيحًا 0 أو أكبر.") }
                            } else {
                                settings.retentionDays = days
                                scope.launch {
                                    val msg = if (days == 0) "تم إيقاف الحذف التلقائي."
                                    else "سيتم حذف كل ما هو أقدم من $days يومًا."
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("حفظ")
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Switch(
                        checked = autoDelete,
                        onCheckedChange = {
                            autoDelete = it
                            settings.retentionAuto = it
                        }
                    )
                    Text("احذف تلقائيًا دون سؤالي في كل مرة", fontSize = 13.sp)
                }
            }

            SettingsCard(title = "حذف يدوي") {
                Text("حذف كل ما هو أقدم من عدد أيام معيّن", fontSize = 13.sp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = manualDaysText,
                        onValueChange = { manualDaysText = it },
                        placeholder = { Text("مثلًا 30", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val days = manualDaysText.toIntOrNull()
                            if (days == null || days <= 0) {
                                scope.launch { snackbarHostState.showSnackbar("أدخل عدد أيام أكبر من صفر.") }
                                return@OutlinedButton
                            }
                            scope.launch {
                                val cutoff = System.currentTimeMillis() - days * 86_400_000L
                                val count = withContext(Dispatchers.IO) { db.countOlder(cutoff) }
                                if (count == 0) {
                                    snackbarHostState.showSnackbar("لا توجد إشعارات أقدم من هذه المدة.")
                                } else {
                                    confirmTitle = "تأكيد الحذف"
                                    confirmMessage = "سيتم حذف $count إشعارًا أقدم من $days يومًا. متابعة؟"
                                    confirmAction = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { db.deleteOlder(cutoff) }
                                            onDataChanged()
                                            loadApps()
                                            snackbarHostState.showSnackbar("تم الحذف.")
                                        }
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Danger),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("حذف")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text("حذف فترة تاريخ محددة", fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { pickDate(context, fromDateMillis) { fromDateMillis = it } },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(formatDate(fromDateMillis))
                    }
                    OutlinedButton(
                        onClick = { pickDate(context, toDateMillis) { toDateMillis = it } },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(formatDate(toDateMillis))
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (fromDateMillis > toDateMillis) {
                            scope.launch { snackbarHostState.showSnackbar("تاريخ البداية يجب أن يكون قبل تاريخ النهاية.") }
                            return@OutlinedButton
                        }
                        confirmTitle = "تأكيد الحذف"
                        confirmMessage = "سيتم حذف كل الإشعارات بين ${formatDate(fromDateMillis)} و ${formatDate(toDateMillis)}. متابعة؟"
                        confirmAction = {
                            scope.launch {
                                val toEnd = toDateMillis + 86_400_000L - 1
                                withContext(Dispatchers.IO) { db.deleteRange(fromDateMillis, toEnd) }
                                onDataChanged()
                                loadApps()
                                snackbarHostState.showSnackbar("تم حذف الفترة المحددة.")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Danger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger)
                ) {
                    Text("حذف هذه الفترة")
                }
            }

            AppFilterCard(
                title = "فلترة الحفظ (التطبيقات المسجَّلة)",
                description = "اختر وضع الفلترة للحفظ في الخلفية، ثم فعّل مفتاح كل تطبيق تريد استثناءه أو الاقتصار عليه.",
                modes = recordFilterModes,
                selectedMode = filterMode,
                apps = recordApps,
                onModeSelected = { key ->
                    filterMode = key
                    settings.filterMode = key
                },
                onToggleApp = { idx, checked ->
                    val app = recordApps[idx]
                    recordApps[idx] = app.copy(checked = checked)
                    val updated = settings.filterPackages.toMutableSet()
                    if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                    settings.filterPackages = updated
                }
            )

            AppFilterCard(
                title = "فلترة العرض (ما يظهر في القائمة)",
                description = "تتحكم في الإشعارات الظاهرة في الشاشة الرئيسية فقط، بينما يستمر الحفظ في الخلفية حسب إعدادات الحفظ.",
                modes = displayFilterModes,
                selectedMode = displayFilterMode,
                apps = displayApps,
                onModeSelected = { key ->
                    displayFilterMode = key
                    settings.displayFilterMode = key
                    onDataChanged()
                },
                onToggleApp = { idx, checked ->
                    val app = displayApps[idx]
                    displayApps[idx] = app.copy(checked = checked)
                    val updated = settings.displayFilterPackages.toMutableSet()
                    if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                    settings.displayFilterPackages = updated
                    onDataChanged()
                }
            )

            SettingsCard(title = "النسخ الاحتياطي ونقل البيانات") {
                Text(
                    "عند حذف التطبيق تُحذف قاعدة البيانات والصور معه، لكن التحديث العادي لا يمسح شيئًا. لنقل بياناتك إلى جهاز آخر: صدّرها هنا، وانقل الملف، ثم استوردها على الجهاز الجديد.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val file = withContext(Dispatchers.IO) { ExportBackupHelper.exportBackup(context) }
                                ExportBackupHelper.shareFile(context, file, "application/octet-stream", "نسخة احتياطية")
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("تعذّر إنشاء النسخة الاحتياطية: ${e.message}")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Text("تصدير نسخة احتياطية كاملة")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Accent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Accent)
                ) {
                    Text("استيراد نسخة احتياطية")
                }
                Text(
                    "الاستيراد يدمج مع البيانات الحالية: يضيف الإشعارات الجديدة ويحدّث المكرر، ولا يحذف شيئًا.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }

    confirmTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { confirmTitle = null },
            title = { Text(title) },
            text = { Text(confirmMessage) },
            confirmButton = {
                TextButton(onClick = {
                    confirmAction?.invoke()
                    confirmTitle = null
                }) {
                    Text("حذف", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmTitle = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun AppFilterCard(
    title: String,
    description: String,
    modes: List<Pair<String, String>>,
    selectedMode: String,
    apps: List<AppFilterRow>,
    onModeSelected: (String) -> Unit,
    onToggleApp: (Int, Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    SettingsCard(title = title) {
        Text(
            description,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Card(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, Accent),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = modes.firstOrNull { it.first == selectedMode }?.second ?: modes[0].second,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Accent)
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                modes.forEach { (key, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onModeSelected(key)
                            expanded = false
                        }
                    )
                }
            }
        }

        if (selectedMode == "off") {
            Text(
                "الوضع الحالي يشمل كل التطبيقات؛ اختر قائمة سوداء أو بيضاء لتحديد تطبيقات معيّنة.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        } else if (apps.isEmpty()) {
            Text(
                "ستظهر التطبيقات هنا بعد تسجيل إشعارات منها.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        } else {
            val listScrollState = rememberScrollState()
            val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            Text(
                "التطبيقات (${apps.size}) — المحدد: ${apps.count { it.checked }}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .drawWithContent {
                            drawContent()
                            val maxScroll = listScrollState.maxValue
                            if (maxScroll > 0) {
                                val barWidth = 4.dp.toPx()
                                val vPad = 8.dp.toPx()
                                val trackHeight = (size.height - vPad * 2f).coerceAtLeast(1f)
                                val barX = 4.dp.toPx()
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(barX, vPad),
                                    size = Size(barWidth, trackHeight),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                )
                                val visibleRatio = size.height / (size.height + maxScroll)
                                val thumbHeight = (trackHeight * visibleRatio).coerceIn(28.dp.toPx(), trackHeight)
                                val scrollFraction = listScrollState.value.toFloat() / maxScroll.toFloat()
                                val thumbY = vPad + (trackHeight - thumbHeight) * scrollFraction
                                drawRoundRect(
                                    color = Accent,
                                    topLeft = Offset(barX, thumbY),
                                    size = Size(barWidth, thumbHeight),
                                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                                )
                            }
                        }
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(listScrollState)
                            .padding(start = 12.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        apps.forEachIndexed { idx, app ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    app.name,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = app.checked,
                                    onCheckedChange = { checked -> onToggleApp(idx, checked) }
                                )
                            }
                            if (idx < apps.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

private fun dayStart(millis: Long): Long {
    val c = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return c.timeInMillis
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))

private fun pickDate(context: android.content.Context, initialMillis: Long, onPicked: (Long) -> Unit) {
    val c = Calendar.getInstance().apply { timeInMillis = initialMillis }
    DatePickerDialog(
        context,
        { _, y, m, d ->
            val picked = Calendar.getInstance().apply {
                set(y, m, d, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            onPicked(picked.timeInMillis)
        },
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH),
        c.get(Calendar.DAY_OF_MONTH)
    ).show()
}
