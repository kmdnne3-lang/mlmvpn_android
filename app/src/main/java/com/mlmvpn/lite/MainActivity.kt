package com.mlmvpn.lite

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---- brand palette (matches the user's logo: dark navy + electric blue) ----
val Bg = Color(0xFF0A0F1C)
val Surface2 = Color(0xFF101A2E)
val Surface3 = Color(0xFF16233B)
val Accent = Color(0xFF38A0FF)
val AccentDim = Color(0xFF1E5E9E)
val TextMain = Color(0xFFEDF3FF)
val TextSub = Color(0xFF8FA3C4)
val Ok = Color(0xFF34C759)
val Bad = Color(0xFFFF453A)

class MainActivity : ComponentActivity() {

    private var pendingProfileId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MlmTheme { HomeScreen(this) }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == Activity.RESULT_OK) {
            pendingProfileId?.let { LiteVpnService.connect(this, it) }
            pendingProfileId = null
        }
    }

    fun requestVpnAndConnect(profileId: String) {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            pendingProfileId = profileId
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 42)
        } else {
            LiteVpnService.connect(this, profileId)
        }
    }
}

@Composable
fun MlmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Bg,
            surface = Surface2,
            onBackground = TextMain,
            onSurface = TextMain,
            onSurfaceVariant = TextSub,
        ),
        content = content,
    )
}

// ------------------------------------------------------------------ home

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(activity: MainActivity) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val phase by LiteVpnService.phaseFlow.collectAsStateWithLifecycle()
    val activeName by LiteVpnService.activeProfileNameFlow.collectAsStateWithLifecycle()
    val connectedSince by LiteVpnService.connectedSinceFlow.collectAsStateWithLifecycle()
    val speed by LiteVpnService.speedBytesPerSec.collectAsStateWithLifecycle()
    val totalBytes by LiteVpnService.totalBytes.collectAsStateWithLifecycle()
    val failReason by LiteVpnService.failReasonFlow.collectAsStateWithLifecycle()

    val profiles = remember { mutableStateOf(ProfileStore.all(ctx)) }
    val selectedId = remember { mutableStateOf(ProfileStore.lastUsedId(ctx) ?: profiles.value.firstOrNull()?.id) }
    val selected = profiles.value.firstOrNull { it.id == selectedId.value }

    var showSheet by remember { mutableStateOf(false) }
    var showSubDialog by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun refreshProfiles() { profiles.value = ProfileStore.all(ctx) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1220), Bg, Color(0xFF060A12))))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ---- header ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painterResource(R.drawable.logo_mark),
                    contentDescription = null,
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("MLM VPN", color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("پیشرفته، سریع، امن", color = TextSub, fontSize = 12.sp)
                }
                TextButton(onClick = { showLog = true }) {
                    Text("گزارش", color = Accent, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---- connect button ----
            Box(contentAlignment = Alignment.Center) {
                val ringColor = when (phase) {
                    LiteVpnService.Phase.CONNECTED -> Ok
                    LiteVpnService.Phase.CONNECTING -> AccentDim
                    LiteVpnService.Phase.FAILED -> Bad
                    else -> Accent
                }
                if (phase == LiteVpnService.Phase.CONNECTING) {
                    CircularProgressIndicator(
                        color = Accent, strokeWidth = 3.dp, modifier = Modifier.size(216.dp)
                    )
                }
                Box(
                    Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(ringColor.copy(alpha = 0.22f), Color.Transparent), radius = 320f
                            )
                        )
                        .border(3.dp, ringColor, CircleShape)
                        .clickable {
                            when (phase) {
                                LiteVpnService.Phase.IDLE, LiteVpnService.Phase.FAILED -> {
                                    val id = selected?.id
                                    if (id == null) {
                                        Toast.makeText(ctx, "اول یک سرور اضافه کنید", Toast.LENGTH_SHORT).show()
                                    } else {
                                        activity.requestVpnAndConnect(id)
                                    }
                                }
                                LiteVpnService.Phase.CONNECTING -> LiteVpnService.disconnect(ctx)
                                LiteVpnService.Phase.CONNECTED -> LiteVpnService.disconnect(ctx)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(R.drawable.logo_splash),
                        contentDescription = "MLM VPN",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(150.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            val statusText = when (phase) {
                LiteVpnService.Phase.IDLE -> "قطع است"
                LiteVpnService.Phase.CONNECTING -> "در حال اتصال…"
                LiteVpnService.Phase.CONNECTED -> "متصل است"
                LiteVpnService.Phase.FAILED -> "اتصال ناموفق"
            }
            val statusColor = when (phase) {
                LiteVpnService.Phase.CONNECTED -> Ok
                LiteVpnService.Phase.FAILED -> Bad
                LiteVpnService.Phase.CONNECTING -> Accent
                else -> TextSub
            }
            Text(statusText, color = statusColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)

            if (phase == LiteVpnService.Phase.FAILED && !failReason.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(failReason!!, color = Bad, fontSize = 12.sp, textAlign = TextAlign.Center)
            }

            if (phase == LiteVpnService.Phase.CONNECTED) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "زمان اتصال: ${elapsed(connectedSince)}",
                    color = TextSub, fontSize = 13.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoChip("سرعت", humanBytes(speed) + "/ثانیه")
                    InfoChip("کل", humanBytes(totalBytes))
                }
            }

            Spacer(Modifier.height(18.dp))

            // ---- server card ----
            Card(
                onClick = { showSheet = true },
                colors = CardDefaults.cardColors(containerColor = Surface2),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_stat_shield),
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (phase == LiteVpnService.Phase.CONNECTED) activeName ?: "سرور" else "سرور",
                            color = TextSub, fontSize = 12.sp,
                        )
                        Text(
                            selected?.name?.ifBlank { "انتخاب سرور" } ?: "انتخاب سرور",
                            color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    Text("تغییر ▾", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth().padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionButton("از کلیپ‌بورد", Modifier.weight(1f)) {
                    val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                    val text = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.text?.toString().orEmpty()
                    val parsed = ConfigParser.parseMany(text)
                    if (parsed.isEmpty()) {
                        Toast.makeText(ctx, "لینک کانفیگ پیدا نشد", Toast.LENGTH_SHORT).show()
                    } else {
                        ProfileStore.addMany(ctx, parsed)
                        refreshProfiles()
                        Toast.makeText(ctx, "${parsed.size} کانفیگ اضافه شد", Toast.LENGTH_SHORT).show()
                    }
                }
                ActionButton("اشتراک", Modifier.weight(1f)) { showSubDialog = true }
            }
        }

        // ---- profiles bottom sheet ----
        if (showSheet) {
            ModalBottomSheet(onDismissRequest = { showSheet = false }, containerColor = Surface2) {
                Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("سرورها", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                refreshing = true
                                scope.launch {
                                    var okCount = 0
                                    for (sub in ProfileStore.subs(ctx)) {
                                        val r = ProfileStore.fetchSubscription(sub.url)
                                        r.getOrNull()?.let { list ->
                                            okCount += ProfileStore.addMany(ctx, list)
                                        }
                                    }
                                    refreshProfiles()
                                    refreshing = false
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(ctx, "$okCount کانفیگ جدید از اشتراک‌ها", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !refreshing && ProfileStore.subs(ctx).isNotEmpty(),
                        ) { Text(if (refreshing) "…" else "بروزرسانی", color = Accent) }
                        TextButton(onClick = { showSubDialog = true }) { Text("+ اشتراک", color = Accent) }
                    }
                    if (profiles.value.isEmpty()) {
                        Text(
                            "هیچ سروری ندارید.\nاز کلیپ‌بورد لینک کانفیگ (vless/vmess/trojan/ss) را اضافه کنید یا یک اشتراک ثبت کنید.",
                            color = TextSub, fontSize = 14.sp, lineHeight = 22.sp,
                            modifier = Modifier.padding(vertical = 28.dp),
                        )
                    } else {
                        LazyColumn(Modifier.height(420.dp)) {
                            items(profiles.value, key = { it.id }) { p ->
                                var testing by remember(p.id) { mutableStateOf(false) }
                                var ping by remember(p.id) { mutableStateOf<Long?>(null) }
                                var failed by remember(p.id) { mutableStateOf(false) }
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedId.value = p.id
                                            showSheet = false
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(p.name, color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text("${p.kind.uppercase()} · ${p.host}:${p.port}", color = TextSub, fontSize = 11.sp, maxLines = 1)
                                    }
                                    // ping test
                                    TextButton(
                                        onClick = {
                                            testing = true; ping = null; failed = false
                                            scope.launch {
                                                val ms = withContext(Dispatchers.IO) {
                                                    XrayEngine.measureDelay(
                                                        ctx,
                                                        XrayConfig.build(p, includeTun = false),
                                                        "https://www.gstatic.com/generate_204",
                                                    )
                                                }
                                                testing = false
                                                if (ms != null) ping = ms else failed = true
                                            }
                                        },
                                        enabled = !testing && phase != LiteVpnService.Phase.CONNECTED,
                                    ) {
                                        Text(
                                            when {
                                                testing -> "…"
                                                ping != null -> "${ping}ms"
                                                failed -> "ناموفق"
                                                else -> "تست"
                                            },
                                            color = if (ping != null) Ok else if (failed) Bad else Accent,
                                            fontSize = 12.sp,
                                        )
                                    }
                                    TextButton(onClick = {
                                        ProfileStore.remove(ctx, p.id)
                                        refreshProfiles()
                                        if (selectedId.value == p.id) selectedId.value = null
                                    }) { Text("حذف", color = Bad, fontSize = 12.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- subscription dialog ----
        if (showSubDialog) {
            var url by remember { mutableStateOf("") }
            var name by remember { mutableStateOf("") }
            var busy by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { if (!busy) showSubDialog = false },
                containerColor = Surface2,
                title = { Text("افزودن اشتراک", color = TextMain, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = name, onValueChange = { name = it },
                            label = { Text("نام (اختیاری)", color = TextSub) },
                            colors = textFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = url, onValueChange = { url = it },
                            label = { Text("آدرس اشتراک", color = TextSub) },
                            colors = textFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !busy && url.isNotBlank(),
                        onClick = {
                            busy = true
                            scope.launch {
                                val r = ProfileStore.fetchSubscription(url.trim())
                                val list = r.getOrNull()
                                if (list != null && list.isNotEmpty()) {
                                    ProfileStore.addSub(ctx, url.trim(), name.trim().ifBlank { "اشتراک" })
                                    ProfileStore.addMany(ctx, list)
                                    refreshProfiles()
                                    showSubDialog = false
                                    Toast.makeText(ctx, "${list.size} سرور اضافه شد", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(
                                        ctx,
                                        "خطا: " + (r.exceptionOrNull()?.message ?: "پاسخ خالی"),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                                busy = false
                            }
                        },
                    ) { Text(if (busy) "در حال دریافت…" else "افزودن", color = Accent) }
                },
                dismissButton = {
                    TextButton(onClick = { if (!busy) showSubDialog = false }) { Text("انصراف", color = TextSub) }
                },
            )
        }

        // ---- log sheet ----
        if (showLog) {
            val logs = remember { XrayEngine.snapshotLog() }
            ModalBottomSheet(onDismissRequest = { showLog = false }, containerColor = Surface2) {
                Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
                    Text("گزارش موتور", color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (logs.isEmpty()) {
                        Text("تا اینجا چیزی ثبت نشده.", color = TextSub, fontSize = 13.sp)
                    } else {
                        LazyColumn(Modifier.height(420.dp)) {
                            items(logs.asReversed()) { line ->
                                Text(
                                    line,
                                    color = TextSub,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(vertical = 2.dp),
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
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Accent,
    unfocusedBorderColor = Surface3,
    cursorColor = Accent,
    focusedTextColor = TextMain,
    unfocusedTextColor = TextMain,
)

@Composable
fun InfoChip(label: String, value: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$label: ", color = TextSub, fontSize = 12.sp)
        Text(value, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ActionButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMain),
        border = androidx.compose.foundation.BorderStroke(1.dp, Surface3),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(48.dp),
    ) { Text(text, fontSize = 14.sp) }
}

private fun elapsed(since: Long?): String {
    if (since == null) return "۰"
    val s = ((System.currentTimeMillis() - since) / 1000).coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return "%02d:%02d:%02d".format(h, m, sec)
}

private fun humanBytes(b: Long): String {
    val kb = 1024.0
    val v = b.toDouble()
    return when {
        v < kb -> "${b}B"
        v < kb * kb -> "%.1fKB".format(v / kb)
        v < kb * kb * kb -> "%.2fMB".format(v / (kb * kb))
        else -> "%.2fGB".format(v / (kb * kb * kb))
    }
}
