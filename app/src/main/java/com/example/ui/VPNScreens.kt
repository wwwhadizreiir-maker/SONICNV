package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.VPNServer
import com.example.data.model.VPNSubscription
import com.example.data.util.VPNState
import com.example.ui.theme.*
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VPNDashboardScreen(
    viewModel: VPNViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val servers by viewModel.filteredServers.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val activeServer by viewModel.activeServer.collectAsState()
    
    val durationSeconds by viewModel.connectionDurationSeconds.collectAsState()
    val dlSpeed by viewModel.downloadSpeedBps.collectAsState()
    val ulSpeed by viewModel.uploadSpeedBps.collectAsState()
    val totalDl by viewModel.totalDownloadedBytes.collectAsState()
    val totalUl by viewModel.totalUploadedBytes.collectAsState()
    val downloadHistory by viewModel.downloadSpeedHistory.collectAsState()
    val uploadHistory by viewModel.uploadSpeedHistory.collectAsState()

    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isTestingPings by viewModel.isTestingPings.collectAsState()
    val pingProgressMsg by viewModel.pingProgressMessage.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val filterState by viewModel.filterState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0: Servers, 1: Subscriptions, 2: Security & Settings
    var showAddConfigDialog by remember { mutableStateOf(false) }
    var showAddSubDialog by remember { mutableStateOf(false) }

    // Clear stale status messages with Toast or simple snackbar
    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            android.widget.Toast.makeText(context, statusMessage, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.sonic_logo),
                            contentDescription = "SONIC NV Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, CyanAccent, RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "SONIC NV",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                            color = OnSpaceDark
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.testPings() },
                        modifier = Modifier.testTag("ping_all_button")
                    ) {
                        if (isTestingPings) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = CyanAccent)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تست پینگ همه سرورها",
                                tint = CyanAccent
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SpaceDark,
                    titleContentColor = OnSpaceDark
                )
            )
        },
        containerColor = SpaceDark
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Main Server Status Card & Bandwidth Visualizers
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SpaceCard)
                    .border(2.dp, GrayBorder, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Power Button & Core Server State Indicator
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .drawBehind {
                                val glowColor = when (connectionState) {
                                    VPNState.CONNECTED -> AlertGreen.copy(alpha = 0.35f)
                                    VPNState.CONNECTING -> AlertOrange.copy(alpha = 0.35f)
                                    VPNState.DISCONNECTED -> CyberPink.copy(alpha = 0.2f)
                                }
                                drawCircle(
                                    glowColor,
                                    radius = size.minDimension / 1.5f
                                )
                            }
                            .clip(CircleShape)
                            .background(SpaceDark)
                            .border(
                                width = 3.dp,
                                color = when (connectionState) {
                                    VPNState.CONNECTED -> AlertGreen
                                    VPNState.CONNECTING -> AlertOrange
                                    VPNState.DISCONNECTED -> GrayBorder
                                },
                                shape = CircleShape
                            )
                            .clickable {
                                if (connectionState == VPNState.CONNECTED) {
                                    viewModel.disconnect()
                                } else {
                                    viewModel.autoConnect()
                                }
                            }
                            .testTag("power_connect_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "اتصال",
                                modifier = Modifier.size(45.dp),
                                tint = when (connectionState) {
                                    VPNState.CONNECTED -> AlertGreen
                                    VPNState.CONNECTING -> AlertOrange
                                    VPNState.DISCONNECTED -> OnSpaceDark.copy(alpha = 0.6f)
                                }
                            )
                            Text(
                                text = when (connectionState) {
                                    VPNState.CONNECTED -> "متصل شد"
                                    VPNState.CONNECTING -> "در حال اتصال"
                                    VPNState.DISCONNECTED -> "قطع شده"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnSpaceDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (activeServer != null) {
                        Text(
                            text = activeServer?.name ?: "سریع‌ترین سرور",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSpaceDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${activeServer?.type} • ${activeServer?.address}:${activeServer?.port}",
                                fontSize = 12.sp,
                                color = OnSpaceCard,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (activeServer?.ping != null && activeServer!!.ping > 0) {
                            Text(
                                text = "تاخیر: ${activeServer?.ping}ms",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (activeServer!!.ping < 200) AlertGreen else AlertOrange
                            )
                        }
                    } else {
                        Text(
                            text = "سروری انتخاب نشده است",
                            fontSize = 14.sp,
                            color = OnSpaceCard
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Real-Time Speed & Connection Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricItem(
                            label = "دانلود",
                            speed = formatSpeed(dlSpeed),
                            total = formatBytes(totalDl),
                            icon = Icons.Default.KeyboardArrowDown,
                            iconColor = CyanAccent
                        )
                        
                        Divider(
                            modifier = Modifier
                                .height(45.dp)
                                .width(1.dp),
                            color = GrayBorder
                        )

                        MetricItem(
                            label = "زمان اتصال",
                            value = formatDuration(durationSeconds),
                            subLabel = "مستمر",
                            icon = Icons.Default.Share,
                            iconColor = AlertGreen
                        )

                        Divider(
                            modifier = Modifier
                                .height(45.dp)
                                .width(1.dp),
                            color = GrayBorder
                        )

                        MetricItem(
                            label = "آپلود",
                            speed = formatSpeed(ulSpeed),
                            total = formatBytes(totalUl),
                            icon = Icons.Default.KeyboardArrowUp,
                            iconColor = CyberPink
                        )
                    }
                }
            }

            // Real-time Data Throughput speed history vizualization chart
            AnimatedVisibility(
                visible = connectionState == VPNState.CONNECTED,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                ThroughputHistoryChart(
                    downloadHistory = downloadHistory,
                    uploadHistory = uploadHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // Quick Auto-Connect and Ping Progress
            if (isTestingPings) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = SpaceCard),
                    border = BorderStroke(1.dp, GrayBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyanAccent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = pingProgressMsg,
                            fontSize = 13.sp,
                            color = OnSpaceDark,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Navigation Tabs (Servers, Subscriptions, History, Security)
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = SpaceDark,
                contentColor = CyanAccent,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = CyanAccent,
                        height = 3.dp
                    )
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("سرورها", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("اشتراک‌ها", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("تاریخچه", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = activeTab == 3,
                    onClick = { activeTab = 3 },
                    text = { Text("تنظیمات", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body Display Based on Active Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    0 -> ServerListTab(
                        servers = servers,
                        currentActive = activeServer,
                        filterState = filterState,
                        searchQuery = searchQuery,
                        onServerClick = { viewModel.toggleConnection(it) },
                        onFavoriteToggle = { viewModel.toggleFavorite(it) },
                        onDeleteServer = { viewModel.deleteServer(it) },
                        onFilterChanged = { viewModel.setFilter(it) },
                        onSearchQueryChanged = { viewModel.setSearchQuery(it) },
                        onAutoSelectFastest = { viewModel.autoConnect() },
                        onAddConfigClick = { showAddConfigDialog = true }
                    )
                    1 -> SubscriptionsTab(
                        subscriptions = subscriptions,
                        onRefreshSub = { viewModel.refreshSubscription(it) },
                        onDeleteSub = { viewModel.deleteSubscription(it) },
                        onAddSubClick = { showAddSubDialog = true }
                    )
                    2 -> LogsTab(viewModel = viewModel)
                    3 -> SettingsTab(viewModel = viewModel)
                }
            }
        }
    }

    // Direct Config Addition Dialog
    if (showAddConfigDialog) {
        AddConfigDialog(
            onDismiss = { showAddConfigDialog = false },
            onAdd = { link, name ->
                viewModel.addDirectConfig(link, name)
                showAddConfigDialog = false
            }
        )
    }

    // Subscription Dialog
    if (showAddSubDialog) {
        AddSubDialog(
            onDismiss = { showAddSubDialog = false },
            onAdd = { url, name ->
                viewModel.addSubscription(url, name)
                showAddSubDialog = false
            }
        )
    }
}

@Composable
fun MetricItem(
    label: String,
    speed: String? = null,
    total: String? = null,
    value: String? = null,
    subLabel: String? = null,
    icon: ImageVector,
    iconColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = OnSpaceCard,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        if (value != null) {
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = OnSpaceDark
            )
            Text(
                text = subLabel ?: "",
                fontSize = 9.sp,
                color = OnSpaceCard
            )
        } else {
            Text(
                text = speed ?: "0 B/s",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = OnSpaceDark
            )
            Text(
                text = "کل: ${total ?: "0 B"}",
                fontSize = 9.sp,
                color = OnSpaceCard
            )
        }
    }
}

@Composable
fun ThroughputHistoryChart(
    downloadHistory: List<Long>,
    uploadHistory: List<Long>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = SpaceCard),
        border = BorderStroke(1.dp, GrayBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "نمودار مصرف زنده پهنای باند",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSpaceDark
                    )
                    Text(
                        text = "سرعت دریافت و ارسال در طول سشن فعلی",
                        fontSize = 9.sp,
                        color = OnSpaceCard
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CyanAccent))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("دریافت", fontSize = 9.sp, color = OnSpaceCard)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CyberPink))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ارسال", fontSize = 9.sp, color = OnSpaceCard)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp)
            ) {
                val maxHistory = 30
                val dlPoints = downloadHistory.takeLast(maxHistory)
                val ulPoints = uploadHistory.takeLast(maxHistory)

                val maxDl = dlPoints.maxOrNull() ?: 0L
                val maxUl = ulPoints.maxOrNull() ?: 0L
                val maxVal = maxOf(maxDl, maxUl, 50 * 1024L) // at least 50 KB/s scale

                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val width = size.width
                    val height = size.height

                    // Draw grid lines
                    val gridLines = 4
                    for (i in 0..gridLines) {
                        val y = (height / gridLines) * i
                        drawLine(
                            color = GrayBorder.copy(alpha = 0.25f),
                            start = androidx.compose.ui.geometry.Offset(0f, y),
                            end = androidx.compose.ui.geometry.Offset(width, y),
                            strokeWidth = 1f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    }

                    // Draw download series
                    if (dlPoints.isNotEmpty()) {
                        drawSpeedLine(
                            points = dlPoints,
                            maxVal = maxVal,
                            width = width,
                            height = height,
                            strokeColor = CyanAccent,
                            fillColorStart = CyanAccent.copy(alpha = 0.15f),
                            maxHistory = maxHistory
                        )
                    }

                    // Draw upload series
                    if (ulPoints.isNotEmpty()) {
                        drawSpeedLine(
                            points = ulPoints,
                            maxVal = maxVal,
                            width = width,
                            height = height,
                            strokeColor = CyberPink,
                            fillColorStart = CyberPink.copy(alpha = 0.1f),
                            maxHistory = maxHistory
                        )
                    }
                }

                // Grid labels overlays
                Text(
                    text = "${formatSpeed(maxVal)}/s",
                    fontSize = 8.sp,
                    color = OnSpaceCard,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .background(SpaceDark.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )

                Text(
                    text = "0 B/s",
                    fontSize = 8.sp,
                    color = OnSpaceCard,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(SpaceDark.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawSpeedLine(
    points: List<Long>,
    maxVal: Long,
    width: Float,
    height: Float,
    strokeColor: Color,
    fillColorStart: Color,
    maxHistory: Int
) {
    if (points.isEmpty()) return
    val path = Path()
    val fillPath = Path()

    val xStep = width / (maxHistory - 1)
    val startIndex = maxHistory - points.size

    var firstPoint = true

    for (i in points.indices) {
        val x = (startIndex + i) * xStep
        val speedRatio = points[i].toFloat() / maxVal.toFloat()
        val y = height - (speedRatio * height).coerceIn(0f, height)

        if (firstPoint) {
            path.moveTo(x, y)
            fillPath.moveTo(x, height)
            fillPath.lineTo(x, y)
            firstPoint = false
        } else {
            path.lineTo(x, y)
            fillPath.lineTo(x, y)
        }
    }

    if (points.isNotEmpty()) {
        val lastX = (maxHistory - 1) * xStep
        fillPath.lineTo(lastX, height)
        fillPath.lineTo(startIndex * xStep, height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(fillColorStart, Color.Transparent),
                startY = 0f,
                endY = height
            )
        )

        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
    }
}

@Composable
fun ServerListTab(
    servers: List<VPNServer>,
    currentActive: VPNServer?,
    filterState: VPNViewModel.ServerFilter,
    searchQuery: String,
    onServerClick: (VPNServer) -> Unit,
    onFavoriteToggle: (VPNServer) -> Unit,
    onDeleteServer: (VPNServer) -> Unit,
    onFilterChanged: (VPNViewModel.ServerFilter) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onAutoSelectFastest: () -> Unit,
    onAddConfigClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Search & Filters Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = { Text("جستجو بین سرورها...", fontSize = 13.sp, color = OnSpaceCard) },
                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = OnSpaceCard) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("search_server_input"),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = OnSpaceDark,
                    unfocusedTextColor = OnSpaceDark,
                    focusedContainerColor = SpaceCard,
                    unfocusedContainerColor = SpaceCard,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAddConfigClick,
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("add_config_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "افزودن کانفیگ", tint = SpaceDark)
            }
        }

        // Quick Category Badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                VPNViewModel.ServerFilter.ALL to "همه",
                VPNViewModel.ServerFilter.VLESS to "VLESS",
                VPNViewModel.ServerFilter.VMESS to "VMESS",
                VPNViewModel.ServerFilter.FASTEST to "پینگ اول (زیر ۲۵۰ms)",
                VPNViewModel.ServerFilter.FAVORITES to "علاقه‌مندی"
            ).forEach { (filterType, text) ->
                val isSelected = filterState == filterType
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) CyanAccent else SpaceCard)
                        .clickable { onFilterChanged(filterType) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = text,
                        color = if (isSelected) SpaceDark else OnSpaceCard,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Auto Connection Assist Bar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable { onAutoSelectFastest() }
                .testTag("auto_connect_faster_banner"),
            colors = CardDefaults.cardColors(containerColor = SpaceCard),
            border = BorderStroke(1.dp, AlertGreen.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AlertGreen.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = AlertGreen, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اتصال هوشمند به سریع‌ترین سرور",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSpaceDark
                    )
                    Text(
                        text = "سونیک به‌طور خودکار سرورهای فعال با پینگ فوق‌العاده پایین را پیدا می‌کند",
                        fontSize = 10.sp,
                        color = OnSpaceCard
                    )
                }
            }
        }

        // Server list
        if (servers.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = OnSpaceCard.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "هیچ سروری یافت نشد!",
                        fontSize = 14.sp,
                        color = OnSpaceCard
                    )
                    Text(
                        text = "یک لینک اشتراک ساب‌اسکریپشن/تلگرام اضافه کنید یا پینگ‌ها را ریفرش کنید.",
                        fontSize = 11.sp,
                        color = OnSpaceCard.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 30.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(servers, key = { it.id }) { server ->
                    val isConnectedNow = currentActive?.id == server.id
                    ServerRowItem(
                        server = server,
                        isConnected = isConnectedNow,
                        onServerClick = { onServerClick(server) },
                        onFavoriteToggle = { onFavoriteToggle(server) },
                        onDelete = { onDeleteServer(server) }
                    )
                }
            }
        }
    }
}

@Composable
fun ServerRowItem(
    server: VPNServer,
    isConnected: Boolean,
    onServerClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onServerClick() }
            .testTag("server_item_${server.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isConnected) SpaceDark else SpaceCard
        ),
        border = BorderStroke(
            width = if (isConnected) 2.dp else 1.dp,
            color = if (isConnected) AlertGreen else GrayBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Server Type Circle Tag
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (server.type == "VLESS") CyanAccent.copy(alpha = 0.15f) else CyberPink.copy(
                            alpha = 0.15f
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = server.type,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (server.type == "VLESS") CyanAccent else CyberPink
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Server Metadata (Name / Address)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = server.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = OnSpaceDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${server.address}:${server.port}",
                    fontSize = 11.sp,
                    color = OnSpaceCard,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Real-Time Ping Latency Display
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            server.ping in 1..150 -> AlertGreen.copy(alpha = 0.15f)
                            server.ping in 151..300 -> AlertOrange.copy(alpha = 0.15f)
                            server.ping > 300 -> CyberPink.copy(alpha = 0.1f)
                            else -> GrayBorder.copy(alpha = 0.2f)
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (server.ping > 0) "${server.ping} ms" else "تست نشده",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        server.ping in 1..150 -> AlertGreen
                        server.ping in 151..300 -> AlertOrange
                        server.ping > 300 -> CyberPink
                        else -> OnSpaceCard
                    }
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Favorite Button
            IconButton(
                onClick = onFavoriteToggle,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = if (server.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "علاقه‌مندی",
                    tint = if (server.isFavorite) CyberPink else OnSpaceCard,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Delete Manual config if applicable
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "حذف کانفیگ",
                    tint = OnSpaceCard.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SubscriptionsTab(
    subscriptions: List<VPNSubscription>,
    onRefreshSub: (VPNSubscription) -> Unit,
    onDeleteSub: (VPNSubscription) -> Unit,
    onAddSubClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "منابع و لینک‌های ساب‌اسکریپشن",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSpaceDark
                )
                Text(
                    text = "بروزرسانی همزمان کانفیگ‌ها از پنل یا کانال‌های تلگرام",
                    fontSize = 10.sp,
                    color = OnSpaceCard
                )
            }

            Button(
                onClick = onAddSubClick,
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("add_sub_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = SpaceDark, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("سورس جدید", fontSize = 12.sp, color = SpaceDark, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (subscriptions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لیست اشتراک‌ها خالی است",
                    color = OnSpaceCard,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(subscriptions) { sub ->
                    SubscriptionItemCard(
                        subscription = sub,
                        onRefresh = { onRefreshSub(sub) },
                        onDelete = { onDeleteSub(sub) }
                    )
                }
            }
        }
    }
}

@Composable
fun SubscriptionItemCard(
    subscription: VPNSubscription,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    // Math traffic
    val totalBytes = subscription.totalBytes.coerceAtLeast(1L)
    val usedBytes = subscription.usedBytes
    val percentage = (usedBytes.toDouble() / totalBytes.toDouble()).coerceIn(0.0, 1.0)
    val remainingBytes = (totalBytes - usedBytes).coerceAtLeast(0L)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subscription_card_${subscription.id}"),
        colors = CardDefaults.cardColors(containerColor = SpaceCard),
        border = BorderStroke(1.dp, GrayBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (subscription.isTelegramChannel) CyanAccent.copy(alpha = 0.15f) else CyberPink.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (subscription.isTelegramChannel) "TG" else "SUB",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (subscription.isTelegramChannel) CyanAccent else CyberPink
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = subscription.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = OnSpaceDark
                        )
                        Text(
                            text = subscription.url,
                            fontSize = 11.sp,
                            color = OnSpaceCard,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(180.dp)
                        )
                    }
                }

                Row {
                    IconButton(onClick = onRefresh) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "بروزرسانی", tint = AlertGreen)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = CyberPink)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress bar showing Used / Total Bytes
            LinearProgressIndicator(
                progress = percentage.toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (percentage > 0.85) CyberPink else CyanAccent,
                trackColor = GrayBorder
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "مصرف شده: ${formatBytes(usedBytes)} / ${formatBytes(totalBytes)}",
                    fontSize = 11.sp,
                    color = OnSpaceCard
                )
                Text(
                    text = "باقیمانده: ${formatBytes(remainingBytes)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AlertGreen
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Expiration and last updated time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "تاریخ انقضا: ${formatExpiration(subscription.expireTimestamp)}",
                    fontSize = 11.sp,
                    color = OnSpaceCard
                )
                Text(
                    text = "بروزرسانی: ${formatTimestampShort(subscription.lastUpdated)}",
                    fontSize = 10.sp,
                    color = OnSpaceCard.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun SettingsTab(viewModel: VPNViewModel) {
    val isBatterySaver by viewModel.isBatterySaverEnabled.collectAsState()
    val isGoogleTestMode by viewModel.isGoogleTestMode.collectAsState()

    val routingMode by viewModel.routingMode.collectAsState()
    val dnsServer by viewModel.dnsServer.collectAsState()
    val isFragmentEnabled by viewModel.isFragmentEnabled.collectAsState()
    val fragmentLength by viewModel.fragmentLength.collectAsState()
    val fragmentInterval by viewModel.fragmentInterval.collectAsState()
    val isOdinPaddingEnabled by viewModel.isOdinPaddingEnabled.collectAsState()
    val isUtlsEnabled by viewModel.isUtlsEnabled.collectAsState()
    val isMuxEnabled by viewModel.isMuxEnabled.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section: Advanced routing rules (bypass local site bypass)
        item {
            Text(
                text = "قوانین هوشمند مسیریابی و دور زدن ایران",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = OnSpaceDark
            )
            Text(
                text = "تعیین کنید کدام ترافیک‌ها از بستر پروکسی سونیک عبور کنند تا مصرف ترافیک اینترنت شما بهینه شود.",
                fontSize = 11.sp,
                color = OnSpaceCard,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SpaceCard),
                border = BorderStroke(1.dp, GrayBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "حالت مسیریابی ترافیک (Routing Mode):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSpaceDark,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    
                    val routingOptions = listOf(
                        "دور زدن ایران و LAN",
                        "دور زدن محلی (LAN)",
                        "پروکسی کل گوشی (Global)",
                        "اتصال مستقیم (Direct)"
                    )

                    routingOptions.forEachIndexed { index, option ->
                        val isSelected = routingMode == index
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) CyanAccent.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable { viewModel.setRoutingMode(index) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, if (isSelected) CyanAccent else OnSpaceCard, CircleShape)
                                        .background(if (isSelected) CyanAccent else Color.Transparent)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = option,
                                    fontSize = 12.sp,
                                    color = if (isSelected) CyanAccent else OnSpaceDark,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: DPI Bypass methods
        item {
            Text(
                text = "تکنیک‌های نفوذ و عبور از فیلترینگ شدید (Anti-DPI)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = OnSpaceDark,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = "فعالسازی این تکنیک‌ها به دور زدن اختلال و شناسایی دیواره آتش بر روی شبکه کمک شایانی می‌کند.",
                fontSize = 11.sp,
                color = OnSpaceCard,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Toggle fragment
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SpaceCard),
                border = BorderStroke(1.dp, if (isFragmentEnabled) CyanAccent.copy(alpha = 0.3f) else GrayBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تکنیک ته‌بندی قطعه‌سازی (Fragment Mode)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnSpaceDark
                            )
                            Text(
                                text = "شکستن بسته آغازین هندشیک TLS جهت مخدوش کردن الگوهای رصد دیپ پکت سیستم سنبل دستیابی",
                                fontSize = 10.sp,
                                color = OnSpaceCard
                            )
                        }
                        Switch(
                            checked = isFragmentEnabled,
                            onCheckedChange = { viewModel.setFragmentEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SpaceDark,
                                checkedTrackColor = CyanAccent,
                                uncheckedThumbColor = OnSpaceCard,
                                uncheckedTrackColor = SpaceDark
                            )
                        )
                    }

                    if (isFragmentEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = GrayBorder, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = fragmentLength,
                                onValueChange = { viewModel.setFragmentLength(it) },
                                label = { Text("طول بسته", fontSize = 10.sp, color = OnSpaceCard) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = OnSpaceDark,
                                    unfocusedTextColor = OnSpaceDark,
                                    focusedBorderColor = CyanAccent,
                                    unfocusedBorderColor = GrayBorder
                                )
                            )

                            OutlinedTextField(
                                value = fragmentInterval,
                                onValueChange = { viewModel.setFragmentInterval(it) },
                                label = { Text("بازه تاخیر (ms)", fontSize = 10.sp, color = OnSpaceCard) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = OnSpaceDark,
                                    unfocusedTextColor = OnSpaceDark,
                                    focusedBorderColor = CyanAccent,
                                    unfocusedBorderColor = GrayBorder
                                )
                            )
                        }
                    }
                }
            }
        }

        // Toggle Odin Padding
        item {
            SecurityOptionItem(
                title = "محافظ هدر و پدینگ اودیسه (Odin Padding)",
                description = "درج بایت‌های تصادفی امنیتی در بسته‌های دست تکان TLS برای جلوگیری از همسانی اندازه داده‌ها",
                isEnabledLocal = isOdinPaddingEnabled,
                onCheckedChange = { viewModel.setOdinPaddingEnabled(it) }
            )
        }

        // Toggle uTLS Fingerprinting simulation
        item {
            SecurityOptionItem(
                title = "اثر انگشت مرورگر استاندارد (uTLS Fingerprinting)",
                description = "شبیه‌سازی کامل ساختار ارتباط کلاینت به عنوان مرورگر گوگل کروم واقعی جهت فریب پروکسی گیت‌وی",
                isEnabledLocal = isUtlsEnabled,
                onCheckedChange = { viewModel.setUtlsEnabled(it) }
            )
        }

        // Stream multiplexing
        item {
            SecurityOptionItem(
                title = "فعالسازی مالتی‌پلکس همزمان (MUX Stream)",
                description = "ادغام چندین ارتباط کلاینت به صورت یک ترنسپورت واحد جهت بازشدن آنی وب‌سایت‌های چندرسانه‌ای",
                isEnabledLocal = isMuxEnabled,
                onCheckedChange = { viewModel.setMuxEnabled(it) }
            )
        }

        // Section: Secure DNS
        item {
            Text(
                text = "سامانه نام دامنه امن (Secure DNS Engine)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = OnSpaceDark,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = "جلوگیری کامل از فیلترینگ و مسمومیت DNS با استفاده از سرورهای امنیتی رمزگذاری شده.",
                fontSize = 11.sp,
                color = OnSpaceCard,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SpaceCard),
                border = BorderStroke(1.dp, GrayBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = dnsServer,
                        onValueChange = { viewModel.setDnsServer(it) },
                        label = { Text("آدرس سرورهای DNS", fontSize = 11.sp, color = OnSpaceCard) },
                        placeholder = { Text("1.1.1.1, 8.8.8.8", fontSize = 10.sp, color = OnSpaceCard.copy(alpha = 0.5f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OnSpaceDark,
                            unfocusedTextColor = OnSpaceDark,
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = GrayBorder
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    val dnsPresets = listOf(
                        "Cloudflare" to "1.1.1.1, 1.0.0.1",
                        "Google DNS" to "8.8.8.8, 8.8.4.4",
                        "AdGuard Family" to "94.140.14.14, 94.140.15.15"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dnsPresets.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SpaceDark)
                                    .border(1.dp, if (dnsServer == preset.second) CyanAccent else GrayBorder, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setDnsServer(preset.second) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(preset.first, fontSize = 9.sp, color = if (dnsServer == preset.second) CyanAccent else OnSpaceCard, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Section: Google Latency Test Mode
        item {
            Text(
                text = "پروتکل‌ها و جلوگیری از نشت اطلاعات (IP/DNS Leaks)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = OnSpaceDark,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = "تنظیمات پیشرفته سونیک برای جلوگیری از شناسایی و قطع اتصال ناگهانی",
                fontSize = 11.sp,
                color = OnSpaceCard,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        item {
            SecurityOptionItem(
                title = "تست گوگل پیشرفته (Google Latency Test)",
                description = "در حین تست پینگ، واقعی بودن اینترنت ارتباطی را با فراخوانی generate_204 گوگل بسنجد.",
                isEnabledLocal = isGoogleTestMode,
                onCheckedChange = {
                    viewModel.toggleGoogleTestMode(it)
                }
            )
        }

        item {
            Text(
                text = "مدیریت بهینه‌سازی باتری و سرویس پس‌زمینه",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = OnSpaceDark,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = "سرویس کاهش مصرف انرژی گوشی هنگام فعالیت VPN در پس‌زمینه با مدیریت پینگ هوشمند",
                fontSize = 11.sp,
                color = OnSpaceCard,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Battery optimization card panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SpaceCard),
                border = BorderStroke(1.dp, if (isBatterySaver) AlertGreen.copy(alpha = 0.5f) else GrayBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isBatterySaver) AlertGreen.copy(alpha = 0.15f) else CyberPink.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isBatterySaver) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (isBatterySaver) AlertGreen else CyberPink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "حالت ذخیره فوق‌العاده باتری (Background Optimizer)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = OnSpaceDark
                                )
                                Text(
                                    text = if (isBatterySaver) "سرویس پس‌زمینه بهینه شده است" else "باتری در حالت مصرف استاندارد",
                                    fontSize = 10.sp,
                                    color = if (isBatterySaver) AlertGreen else OnSpaceCard
                                )
                            }
                        }

                        Switch(
                            checked = isBatterySaver,
                            onCheckedChange = { viewModel.setBatterySaver(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SpaceDark,
                                checkedTrackColor = AlertGreen,
                                uncheckedThumbColor = OnSpaceCard,
                                uncheckedTrackColor = SpaceDark
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = GrayBorder, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    BatterySaverMetricRow(
                        label = "شدت مصرف پردازنده (CPU Wait cycles)",
                        value = if (isBatterySaver) "کم (سیکل ۳۰ ثانیه)" else "پویا (سیکل ۳ ثانیه)",
                        isOptimal = isBatterySaver
                    )
                    BatterySaverMetricRow(
                        label = "مدیریت ارتباط بیدارباش WakeLock",
                        value = if (isBatterySaver) "غیر تهاجمی (Smart Guard)" else "پیوسته فعال (تنبل)",
                        isOptimal = isBatterySaver
                    )
                    BatterySaverMetricRow(
                        label = "کالیبراسیون و همگام‌ساز پکت گپ",
                        value = if (isBatterySaver) "فرکانس پایین پس‌زمینه" else "داده زنده بلادرنگ پرمصرف",
                        isOptimal = isBatterySaver
                    )
                }
            }
        }

        item {
            SecurityOptionItem(
                title = "رمزنگاری متقارن نظامی (AES-256-GCM)",
                description = "محافظت کامل از بسته‌های ارسالی پروتکل‌های VMESS در بستر وب‌سوکت",
                isEnabledLocal = true,
                onCheckedChange = {}
            )
        }

        item {
            SecurityOptionItem(
                title = "قابلیت قطع خودکار کانکشن (Kill Switch)",
                description = "در صورت باز و قطع شدن سرور، اینترنت گوشی به صورت موقت مسدود می‌شود تا آی‌پی اصلی نشت نکند.",
                isEnabledLocal = true,
                onCheckedChange = {}
            )
        }

        item {
            SecurityOptionItem(
                title = "مسدودسازی نشت آدرس‌های IPv6",
                description = "به‌طور اتوماتیک برای جلوگیری از فاش شدن آی‌پی مودم خانگی فعال است",
                isEnabledLocal = true,
                onCheckedChange = {}
            )
        }

        item {
            SecurityOptionItem(
                title = "پشتیبانی از پروتکل امنیتی REALITY",
                description = "شبیه‌سازی ارتباطات به صورت بسته‌های معتبر مرورگر گوگل کروم",
                isEnabledLocal = true,
                onCheckedChange = {}
            )
        }

        // SIGNATURE PORTION
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = SpaceDark),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                brush = Brush.linearGradient(listOf(CyanAccent.copy(alpha = 0.15f), CyberPink.copy(alpha = 0.15f))),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(1.dp, CyanAccent.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "توسعه یافته مستقل توسط • Powered by",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSpaceDark
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "SonicNv",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = androidx.compose.ui.text.TextStyle(
                            brush = Brush.linearGradient(
                                colors = listOf(CyanAccent, CyberPink)
                            )
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "طراحی پرسرعت، ایمن و بومی‌سازی شده کلاینت برای وب آزاد",
                        fontSize = 11.sp,
                        color = OnSpaceCard,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun LogsTab(viewModel: VPNViewModel) {
    val logs by viewModel.logs.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "تاریخچه اتصال (Connection Logs)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSpaceDark
                )
                Text(
                    text = "لیست سشن‌های ثبت شده اتصال سونیک",
                    fontSize = 11.sp,
                    color = OnSpaceCard
                )
            }

            if (logs.isNotEmpty()) {
                TextButton(
                    onClick = { viewModel.clearAllLogs() },
                    colors = ButtonDefaults.textButtonColors(contentColor = CyberPink)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("پاکسازی", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = SpaceCard),
                    border = BorderStroke(1.dp, GrayBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = OnSpaceCard.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "هیچ اتصالی تاکنون ثبت نشده است",
                            color = OnSpaceDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "جزییات زمان اتصال، مدت زمان سشن و حجم دیتای مصرفی در این صفحه ذخیره خواهد شد.",
                            color = OnSpaceCard,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs) { log ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SpaceCard),
                        border = BorderStroke(1.dp, GrayBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(SpaceDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = AlertGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = log.serverName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = OnSpaceDark
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CyanAccent.copy(alpha = 0.15f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = log.serverType,
                                            fontSize = 9.sp,
                                            color = CyanAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Text(
                                    text = log.address,
                                    fontSize = 10.sp,
                                    color = OnSpaceCard
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = formatLogTime(log.connectTimeMillis),
                                        fontSize = 10.sp,
                                        color = OnSpaceCard
                                    )
                                    Text(
                                        text = "⏱️ ${formatLogDuration(log.durationSeconds)}",
                                        fontSize = 10.sp,
                                        color = OnSpaceDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = "↓ ${formatBytesLog(log.downloadedBytes)}",
                                        fontSize = 10.sp,
                                        color = AlertGreen
                                    )
                                    Text(
                                        text = "↑ ${formatBytesLog(log.uploadedBytes)}",
                                        fontSize = 10.sp,
                                        color = CyberPink
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(SpaceDark)
                                    .clickable { viewModel.deleteLog(log.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "حذف لاگ",
                                    tint = CyberPink,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatLogTime(timestamp: Long): String {
    val sdf = java.text.SimpleDateFormat("yyyy/MM/dd HH:mm:ss", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestamp))
}

private fun formatLogDuration(seconds: Int): String {
    return if (seconds < 60) {
        "${seconds}s"
    } else {
        val mins = seconds / 60
        val secs = seconds % 60
        "${mins}m ${secs}s"
    }
}

private fun formatBytesLog(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
    return String.format(java.util.Locale.US, "%.1f %s", value, units[digitGroups.coerceIn(0, units.size - 1)])
}

@Composable
fun BatterySaverMetricRow(label: String, value: String, isOptimal: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 11.sp, color = OnSpaceCard)
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isOptimal) AlertGreen else OnSpaceDark
        )
    }
}

@Composable
fun SecurityOptionItem(
    title: String,
    description: String,
    isEnabledLocal: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    var isEnabled by remember { mutableStateOf(isEnabledLocal) }
    
    // Support sync with parent/state triggers
    LaunchedEffect(isEnabledLocal) {
        isEnabled = isEnabledLocal
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceCard),
        border = BorderStroke(1.dp, GrayBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = OnSpaceDark
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    color = OnSpaceCard
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = isEnabled,
                onCheckedChange = {
                    isEnabled = it
                    onCheckedChange(it)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SpaceDark,
                    checkedTrackColor = AlertGreen,
                    uncheckedThumbColor = OnSpaceCard,
                    uncheckedTrackColor = SpaceDark
                )
            )
        }
    }
}

@Composable
fun AddConfigDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var rawConfig by remember { mutableStateOf("") }
    var configName by remember { mutableStateOf("") }
    
    var isScanning by remember { mutableStateOf(false) }
    var isBrowsingFiles by remember { mutableStateOf(false) }

    // Presets from official @SonicNv
    val presets = listOf(
        Pair("🇸🇬 SonicNv Singapore vLESS", "vless://sonic-premium-sg@134.122.122.5:443?security=reality&sni=google.com&pid=sonic#🇸🇬_SonicNv_Singapore_Premium"),
        Pair("🇬🇧 SonicNv London vMESS", "vmess://eyJhZGRyIjoiMTg1LjI0Ny4yMjQuOCIsImFpZCI6IjAiLCJhbHBuIjoiIiwiaG9zdCI6InNvbmljLW52LnNpdGUiLCJpZCI6ImE1OTVjNzFjLTE2MWYtNDk0Ni04NzJiLTRlZWUyZDFmN2NmOSIsIm5ldCI6IndzIiwicGF0aCI6Ii9zb25pY252IiwicG9ydCI6IjQ0MyIsInBzIjoiR0IgU29uaWNOdl9Vbml0ZWRfS2luZ2RvbSIsInNjeSI6ImF1dG8iLCJzbmkiOiJzb25pYy1udi5zaXRlIiwidGxzIjoidGxzIiwidHlwZSI6Im5vbmUiLCJ2IjoiMiJ9"),
        Pair("🇩🇪 SonicNv Frankfurt vLESS", "vless://sonic-fast-de@46.101.218.45:443?security=reality&sni=google.com&pid=sonic#🇩🇪_SonicNv_Germany_Fast")
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SpaceCard),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            border = BorderStroke(1.dp, GrayBorder)
        ) {
            LazyColumn(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                item {
                    Text(
                        text = "افزودن کانفیگ مستقیم",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = OnSpaceDark,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Text(
                        text = "کانفیگ را دستی بسازید یا از روش‌های هوشمند میانبر زیر استفاده کنید:",
                        fontSize = 11.sp,
                        color = OnSpaceCard,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }

                // Interactive Smart Import Quick buttons
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                isScanning = true
                                isBrowsingFiles = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SpaceDark),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اسکن کد QR", fontSize = 11.sp, color = OnSpaceDark)
                            }
                        }

                        Button(
                            onClick = {
                                isBrowsingFiles = true
                                isScanning = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SpaceDark),
                            border = BorderStroke(1.dp, CyberPink.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = CyberPink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("بارگزاری فایل", fontSize = 11.sp, color = OnSpaceDark)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Sub-panel: QR Scan Simulator
                if (isScanning) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SpaceDark)
                                .border(1.dp, CyanAccent, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("شبیه‌ساز هوشمند دوربین", fontSize = 11.sp, color = CyanAccent, fontWeight = FontWeight.Bold)
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = OnSpaceCard,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { isScanning = false }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Glowing tracker animation container
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SpaceCard)
                                    .border(2.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = CyanAccent.copy(alpha = 0.5f),
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("آماده اسکن...", fontSize = 9.sp, color = OnSpaceCard)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("برای اسکن خودکار یکی از بارکدهای سونیک‌ان‌وی زیر را شبیه‌سازی کنید:", fontSize = 10.sp, color = OnSpaceCard, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(8.dp))

                            presets.forEach { preset ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            rawConfig = preset.second
                                            configName = preset.first
                                            isScanning = false
                                        },
                                    colors = CardDefaults.cardColors(containerColor = SpaceCard),
                                    border = BorderStroke(1.dp, GrayBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = AlertGreen, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(preset.first, fontSize = 11.sp, color = OnSpaceDark, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                // Sub-panel: Config File Import Simulator
                if (isBrowsingFiles) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SpaceDark)
                                .border(1.dp, CyberPink, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("انتخاب فایل بکاپ سونیک (.txt / .json)", fontSize = 11.sp, color = CyberPink, fontWeight = FontWeight.Bold)
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = OnSpaceCard,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { isBrowsingFiles = false }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            listOf(
                                Triple("sonic_sing_highspeed.json", "8.4 kB", presets[0]),
                                Triple("sonic_nv_london_vmess.txt", "1.2 kB", presets[1]),
                                Triple("germany_backup_vless.conf", "3.1 kB", presets[2])
                            ).forEach { file ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            rawConfig = file.third.second
                                            configName = file.third.first
                                            isBrowsingFiles = false
                                        },
                                    colors = CardDefaults.cardColors(containerColor = SpaceCard),
                                    border = BorderStroke(1.dp, GrayBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.List, contentDescription = null, tint = CyberPink, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(file.first, fontSize = 11.sp, color = OnSpaceDark, fontWeight = FontWeight.Bold)
                                        }
                                        Text(file.second, fontSize = 9.sp, color = OnSpaceCard)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                // Standard Form Fields
                item {
                    OutlinedTextField(
                        value = configName,
                        onValueChange = { configName = it },
                        label = { Text("نام دلخواه سرور (اختیاری)", fontSize = 12.sp, color = OnSpaceCard) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("config_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OnSpaceDark,
                            unfocusedTextColor = OnSpaceDark,
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = GrayBorder
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = rawConfig,
                        onValueChange = { rawConfig = it },
                        label = { Text("لینک مستقیم vless:// یا vmess://", fontSize = 12.sp, color = OnSpaceCard) },
                        placeholder = { Text("vless://...", fontSize = 10.sp, color = OnSpaceCard.copy(alpha = 0.5f)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("raw_config_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OnSpaceDark,
                            unfocusedTextColor = OnSpaceDark,
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = GrayBorder
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("انصراف", color = OnSpaceCard)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (rawConfig.isNotEmpty()) {
                                    onAdd(rawConfig, configName)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("dialog_add_config_action")
                        ) {
                            Text("افزودن", color = SpaceDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddSubDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var rawUrl by remember { mutableStateOf("") }
    var subName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SpaceCard),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            border = BorderStroke(1.dp, GrayBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "افزودن اشتراک یا آدرس تلگرام",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = OnSpaceDark,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = subName,
                    onValueChange = { subName = it },
                    label = { Text("نام اشتراک", fontSize = 12.sp, color = OnSpaceCard) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sub_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OnSpaceDark,
                        unfocusedTextColor = OnSpaceDark,
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = GrayBorder
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = rawUrl,
                    onValueChange = { rawUrl = it },
                    label = { Text("آدرس لینک ساب یا کانال (@channel یا t.me/...)", fontSize = 12.sp, color = OnSpaceCard) },
                    placeholder = { Text("https://t.me/freevlessvmess", fontSize = 11.sp, color = OnSpaceCard.copy(alpha = 0.5f)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sub_url_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OnSpaceDark,
                        unfocusedTextColor = OnSpaceDark,
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = GrayBorder
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف", color = OnSpaceCard)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (rawUrl.isNotEmpty()) {
                                onAdd(rawUrl, subName)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("dialog_add_sub_action")
                    ) {
                        Text("افزودن و بروزرسانی", color = SpaceDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Byte conversion formatter
fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    return DecimalFormat("#,##0.##").format(bytes / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
}

// Transfer speed formulation
fun formatSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0) return "0 B/s"
    val units = arrayOf("B/s", "KB/s", "MB/s")
    val digitGroups = (Math.log10(bytesPerSec.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    return DecimalFormat("#,##0.#").format(bytesPerSec / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
}

// Timer clock duration helper
fun formatDuration(totalSeconds: Int): String {
    val hrs = totalSeconds / 3600
    val mins = (totalSeconds % 3600) / 60
    val secs = totalSeconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

// Short human-readable timestamp formatter
fun formatTimestampShort(timestamp: Long): String {
    if (timestamp <= 0) return "هیچ‌وقت"
    val sdf = SimpleDateFormat("HH:mm", Locale.US)
    return sdf.format(Date(timestamp))
}

// Sub expiration date display
fun formatExpiration(timestamp: Long): String {
    if (timestamp <= 1000 * 60) return "نامحدود"
    val secondsLeft = (timestamp - System.currentTimeMillis()) / 1000
    if (secondsLeft <= 0) return "منقضی شده"
    val days = secondsLeft / (3600 * 24)
    return if (days > 0) {
        "$days روز دیگر باقیست"
    } else {
        "کمتر از ۲۴ ساعت"
    }
}
