package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.MarketplaceItem
import com.example.data.MarketplaceOrder
import com.example.data.ModerationReport
import com.example.data.PlatformConfig
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.data.formatCompactCount
import com.example.data.formatPrice
import java.util.Currency
import com.example.ui.components.GlassCard
import com.example.ui.components.DeerNativeAdCard
import com.example.BuildConfig
import com.example.ui.components.MetricPill
import com.example.ui.components.NeonAvatar
import com.example.ui.components.PrimaryNeonButton
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.posterDrawableForPreset
import com.example.ui.theme.DeerAmber
import com.example.ui.theme.DeerBorder
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerEmerald
import com.example.ui.theme.DeerObsidian
import com.example.ui.theme.DeerOnAccent
import com.example.ui.theme.DeerRose
import com.example.ui.theme.DeerSurface
import com.example.ui.theme.DeerSurfaceElevated
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.example.ui.theme.DeerViolet

@Composable
fun CreatorToolsScreen(
    myVideos: List<VideoPost>,
    followersCount: Long,
    onBack: () -> Unit,
    onOpenUpload: () -> Unit,
    onToggleStatus: (VideoPost) -> Unit,
    onDeleteVideo: (String) -> Unit
) {
    BackHandler { onBack() }

    val totalLikes = myVideos.sumOf { it.likesCount }
    val totalComments = myVideos.sumOf { it.commentsCount }
    val totalShares = myVideos.sumOf { it.sharesCount }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(DeerObsidian).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeerTextPrimary)
                    }
                    Text("Creator Studio", style = MaterialTheme.typography.headlineMedium, color = DeerTextPrimary)
                }
                Button(
                    onClick = onOpenUpload,
                    colors = ButtonDefaults.buttonColors(containerColor = DeerCyan, contentColor = DeerOnAccent)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Create")
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill("Followers", formatCompactCount(followersCount), DeerCyan, Modifier.weight(1f))
                MetricPill("Likes", formatCompactCount(totalLikes), DeerRose, Modifier.weight(1f))
                MetricPill("Comments", formatCompactCount(totalComments), DeerViolet, Modifier.weight(1f))
                MetricPill("Shares", formatCompactCount(totalShares), DeerEmerald, Modifier.weight(1f))
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Engagement Pulse", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                    val bars = remember(myVideos) {
                        if (myVideos.isEmpty()) listOf(0.2f, 0.35f, 0.5f, 0.4f, 0.65f, 0.8f)
                        else myVideos.take(6).map { (it.likesCount + it.commentsCount + it.sharesCount + 1L).toFloat() }
                    }
                    val maxBar = (bars.maxOrNull() ?: 1f).coerceAtLeast(1f)
                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val slot = size.width / bars.size.coerceAtLeast(1)
                        val barW = slot * 0.54f
                        bars.forEachIndexed { idx, v ->
                            val frac = (v / maxBar).coerceIn(0.1f, 1f)
                            val h = size.height * frac
                            val x = idx * slot + (slot - barW) / 2f
                            val y = size.height - h
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(DeerCyan, DeerViolet)),
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                    Text(
                        if (myVideos.isEmpty()) "Publish reels to track live Firestore engagement." else "Real-time engagement across your latest ${myVideos.take(6).size} reels",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeerTextSecondary
                    )
                }
            }
        }

        item {
            Text("Manage Reels (${myVideos.size})", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
        }

        if (myVideos.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No reels yet. Tap Create to publish your first video.", color = DeerTextSecondary, modifier = Modifier.padding(20.dp))
                }
            }
        } else {
            items(myVideos, key = { it.id }) { video ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(posterDrawableForPreset(video.posterPreset)),
                            contentDescription = video.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(62.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.caption, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${video.status.uppercase()} · ${video.likesCount} likes · ${video.commentsCount} comments",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (video.status == "active") DeerCyan else DeerAmber
                            )
                        }
                        if (video.status != "removed") {
                            IconButton(onClick = { onToggleStatus(video) }) {
                                Icon(
                                    if (video.status == "active") Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = "Toggle publish status",
                                    tint = DeerCyan
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteVideo(video.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete reel", tint = DeerRose)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarketplaceScreen(
    items: List<MarketplaceItem>,
    myOrders: List<MarketplaceOrder>,
    sellerOrders: List<MarketplaceOrder> = emptyList(),
    currentUserId: String,
    marketplaceEnabled: Boolean,
    nativeAdsEnabled: Boolean = true,
    onBack: () -> Unit = {},
    onCreateListing: (title: String, desc: String, category: String, price: Double, currencyCode: String, preset: String, images: List<Uri>, location: String, contact: String, stockQuantity: Long) -> Unit,
    onPlaceOrder: (MarketplaceItem) -> Unit,
    onFulfillOrder: (MarketplaceOrder) -> Unit = {},
    onReportListing: (MarketplaceItem) -> Unit
) {
    BackHandler { onBack() }
    var selectedCategory by remember { mutableStateOf("All") }
    var tab by remember { mutableStateOf("browse") }
    var showCreateDialog by remember { mutableStateOf(false) }
    val marketplaceUriHandler = LocalUriHandler.current

    val categories = listOf("All", "LUTs", "Audio", "Presets", "Merch", "3D Assets")
    val filtered = remember(items, selectedCategory) {
        if (selectedCategory == "All") items else items.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(DeerObsidian).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeerTextPrimary)
                    }
                    Text("Marketplace", style = MaterialTheme.typography.headlineLarge, color = DeerTextPrimary)
                }
                Button(
                    onClick = { showCreateDialog = true },
                    enabled = marketplaceEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = DeerCyan, contentColor = DeerOnAccent),
                    modifier = Modifier.testTag("new_listing_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sell Drop")
                }
            }
        }

        if (!marketplaceEnabled) {
            item {
                GlassCard(borderColor = DeerRose.copy(alpha = 0.5f)) {
                    Text(
                        "Marketplace is temporarily paused by admins.",
                        color = DeerRose,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == "browse", onClick = { tab = "browse" }, label = { Text("Browse Drops") })
                FilterChip(selected = tab == "orders", onClick = { tab = "orders" }, label = { Text("My Orders (${myOrders.size})") })
                FilterChip(selected = tab == "sales", onClick = { tab = "sales" }, label = { Text("Sales (${sellerOrders.size})") })
            }
        }

        if (tab == "orders" || tab == "sales") {
            val displayOrders = if (tab == "sales") sellerOrders else myOrders
            if (displayOrders.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = DeerViolet, modifier = Modifier.size(38.dp))
                            Text("No orders yet", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                        }
                    }
                }
            } else {
                items(displayOrders, key = { it.id }) { ord ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ord.itemTitle, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                                Text(if (tab == "sales") "Buyer @${ord.buyerHandle} · ${ord.status.uppercase()}" else "Seller @${ord.sellerHandle} · ${ord.status.uppercase()}", style = MaterialTheme.typography.labelSmall, color = DeerCyan)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(formatPrice(ord.priceCents, ord.currencyCode), style = MaterialTheme.typography.titleMedium, color = DeerEmerald)
                                if (tab == "sales" && ord.status == "requested") {
                                    TextButton(onClick = { onFulfillOrder(ord) }) { Text("Mark sold") }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { c ->
                        FilterChip(selected = selectedCategory == c, onClick = { selectedCategory = c }, label = { Text(c) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, tint = DeerCyan, modifier = Modifier.size(40.dp))
                            Text("Launch the first creator drop", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                            Text("Sell LUT packs, synth loops, camera presets, or limited techwear merch.", style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary)
                        }
                    }
                }
            } else {
                itemsIndexed(filtered, key = { _, item -> item.id }) { index, item ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                                if (item.imageUrls.isNotEmpty() || item.imageUrl.isNotBlank()) {
                                    val gallery = item.imageUrls.ifEmpty { listOf(item.imageUrl) }
                                    LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        items(gallery) { photo -> AsyncImage(model = photo, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillParentMaxWidth().height(150.dp)) }
                                    }
                                } else {
                                    Image(
                                        painter = painterResource(posterDrawableForPreset(item.posterPreset)),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Surface(
                                    color = DeerObsidian.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, DeerCyan.copy(alpha = 0.5f)),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                                ) {
                                    Text(
                                        formatPrice(item.priceCents, item.currencyCode),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DeerCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                if (item.sellerId != currentUserId) {
                                    IconButton(
                                        onClick = { onReportListing(item) },
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        Icon(Icons.Filled.Flag, contentDescription = "Report listing", tint = DeerTextPrimary)
                                    }
                                }
                            }
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
                                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary, maxLines = 3)
                                if (item.location.isNotBlank()) Text("⌖  " + item.location, style = MaterialTheme.typography.labelMedium, color = DeerTextSecondary)
                                if (item.contactNumber.isNotBlank()) {
                                    TextButton(onClick = {
                                        val digits = item.contactNumber.filter { it.isDigit() }
                                        if (digits.length >= 7) runCatching { marketplaceUriHandler.openUri("https://wa.me/" + digits) }
                                    }) { Text("WhatsApp seller · " + item.contactNumber, color = Color(0xFF25D366)) }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("@${item.sellerHandle} · ${item.category}", style = MaterialTheme.typography.labelSmall, color = DeerViolet)
                                        val available = (item.stockQuantity - item.soldCount - item.reservedCount).coerceAtLeast(0L)
                                        Text("Quantity: ${item.stockQuantity} · Sold: ${item.soldCount} · Available: ${available}", style = MaterialTheme.typography.labelSmall, color = if (available > 0) DeerTextSecondary else DeerRose)
                                    }
                                    Button(
                                        onClick = { onPlaceOrder(item) },
                                        enabled = item.sellerId != currentUserId && marketplaceEnabled && (item.stockQuantity - item.soldCount - item.reservedCount) > 0L,
                                        colors = ButtonDefaults.buttonColors(containerColor = DeerCyan, contentColor = DeerOnAccent),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(if (item.sellerId == currentUserId) "Yours" else if ((item.stockQuantity - item.soldCount - item.reservedCount) <= 0L) "Sold Out" else "Request Drop")
                                    }
                                }
                            }
                        }
                    }
                    if ((index + 1) % 8 == 0 && nativeAdsEnabled) {
                        DeerNativeAdCard(adUnitId = BuildConfig.ADMOB_NATIVE_MARKETPLACE_UNIT_ID)
                    }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateListingDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, desc, cat, price, currencyCode, preset, image, location, contact, stockQuantity ->
                onCreateListing(title, desc, cat, price, currencyCode, preset, image, location, contact, stockQuantity)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateListingDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Double, String, String, List<Uri>, String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("LUTs") }
    var priceText by remember { mutableStateOf("14.99") }
    var currencyCode by remember { mutableStateOf("LKR") }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    val currencies = remember { Currency.getAvailableCurrencies().filter { it.currencyCode.length == 3 }.sortedBy { it.currencyCode } }
    var preset by remember { mutableStateOf("holo_deer") }
    var imageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var location by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var stockQuantityText by remember { mutableStateOf("1") }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { imageUris = it.take(5) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = DeerSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, DeerBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.82f).dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("New Marketplace Drop", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
                OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(500) }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageUris.isEmpty()) "Add product photos (up to 5)" else "${imageUris.size}/5 product photos selected")
                }
                if (imageUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(imageUris) { uri -> AsyncImage(model = uri, contentDescription = "Product photo preview", contentScale = ContentScale.Crop, modifier = Modifier.size(104.dp).clip(RoundedCornerShape(12.dp))) }
                    }
                }
                OutlinedTextField(value = location, onValueChange = { location = it.take(100) }, label = { Text("Location / City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it.filter { ch -> ch.isDigit() || ch == '+' }.take(20) }, label = { Text("WhatsApp / Contact number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stockQuantityText, onValueChange = { stockQuantityText = it.filter(Char::isDigit).take(7) }, label = { Text("Product quantity / stock") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(14) }, label = { Text("Price ($currencyCode)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { currencyMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Currency: $currencyCode  ▾")
                    }
                    DropdownMenu(expanded = currencyMenuExpanded, onDismissRequest = { currencyMenuExpanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
                        currencies.forEach { currency ->
                            DropdownMenuItem(
                                text = { Text("${currency.currencyCode} — ${currency.getDisplayName(java.util.Locale.ENGLISH)}") },
                                onClick = { currencyCode = currency.currencyCode; currencyMenuExpanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LUTs", "Audio", "Presets", "Merch").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, maxLines = 1) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("holo_deer" to "Deer", "cyber_city" to "City", "drift_tunnel" to "Auto").forEach { (k, l) ->
                        FilterChip(selected = preset == k, onClick = { preset = k }, label = { Text(l) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = DeerTextSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(title, desc, category, priceText.toDoubleOrNull() ?: 0.0, currencyCode, preset, imageUris, location, contact, stockQuantityText.toLongOrNull() ?: 1L) },
                        enabled = title.trim().length >= 2 && desc.trim().length >= 4 && (stockQuantityText.toLongOrNull() ?: 0L) in 1L..1_000_000L,
                        colors = ButtonDefaults.buttonColors(containerColor = DeerCyan, contentColor = DeerOnAccent)
                    ) {
                        Text("Publish")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    reports: List<ModerationReport>,
    profiles: List<UserProfile>,
    videos: List<VideoPost>,
    platformConfig: PlatformConfig,
    onBack: () -> Unit,
    onModerateReport: (ModerationReport, decision: String, note: String, removeContent: Boolean) -> Unit,
    onToggleUserVerify: (UserProfile) -> Unit,
    onToggleUserSuspend: (UserProfile) -> Unit,
    onSetVideoStatus: (VideoPost, String) -> Unit,
    onSaveConfig: (announcement: String, uploadsEnabled: Boolean, marketplaceEnabled: Boolean, maintenanceMode: Boolean) -> Unit
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Box(modifier = Modifier.fillMaxSize().background(DeerObsidian), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = DeerRose, modifier = Modifier.size(48.dp))
                Text("Admin Access Required", style = MaterialTheme.typography.headlineMedium, color = DeerTextPrimary)
                OutlinedButton(onClick = onBack) { Text("Go Back", color = DeerCyan) }
            }
        }
        return
    }

    var section by remember { mutableStateOf("reports") }
    var announcement by remember(platformConfig.announcement) { mutableStateOf(platformConfig.announcement) }
    var uploadsEnabled by remember(platformConfig.uploadsEnabled) { mutableStateOf(platformConfig.uploadsEnabled) }
    var marketplaceEnabled by remember(platformConfig.marketplaceEnabled) { mutableStateOf(platformConfig.marketplaceEnabled) }
    var maintenanceMode by remember(platformConfig.maintenanceMode) { mutableStateOf(platformConfig.maintenanceMode) }

    val pendingReports = reports.count { it.status == "pending" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(DeerObsidian).statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeerTextPrimary)
                }
                Text("Admin Console", style = MaterialTheme.typography.headlineMedium, color = DeerTextPrimary)
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPill("Users", profiles.size.toString(), DeerCyan, Modifier.weight(1f))
                MetricPill("Videos", videos.size.toString(), DeerViolet, Modifier.weight(1f))
                MetricPill("Pending", pendingReports.toString(), if (pendingReports > 0) DeerRose else DeerEmerald, Modifier.weight(1f))
            }
        }

        item {
            val sections = listOf("reports" to "Moderation", "users" to "Users", "videos" to "Reels", "config" to "Platform")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections) { (k, l) ->
                    FilterChip(selected = section == k, onClick = { section = k }, label = { Text(l) })
                }
            }
        }

        when (section) {
            "reports" -> {
                if (reports.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Moderation queue is clear.", color = DeerEmerald, modifier = Modifier.padding(20.dp))
                        }
                    }
                } else {
                    items(reports, key = { it.id }) { rep ->
                        GlassCard(
                            borderColor = if (rep.status == "pending") DeerRose.copy(alpha = 0.45f) else DeerBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Flag, contentDescription = null, tint = DeerRose, modifier = Modifier.size(16.dp))
                                        Text("${rep.targetType.uppercase()} · ${rep.reason}", style = MaterialTheme.typography.labelMedium, color = DeerRose)
                                    }
                                    Text(rep.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = DeerCyan)
                                }
                                Text(rep.targetLabel, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                                if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary)
                                Text("Reported by @${rep.reporterHandle}", style = MaterialTheme.typography.labelSmall, color = DeerTextSecondary)
                                if (rep.status == "pending") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onModerateReport(rep, "dismissed", "No violation found", false) },
                                            border = BorderStroke(1.dp, DeerBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Dismiss", color = DeerTextPrimary)
                                        }
                                        Button(
                                            onClick = { onModerateReport(rep, "actioned", "Content removed by moderator", true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = DeerRose, contentColor = DeerTextPrimary),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Remove")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "users" -> {
                items(profiles, key = { it.userId }) { u ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonAvatar(u.displayName, u.accentPreset, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("@${u.handle}", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                                    if (u.verified) VerifiedBadge(14.dp)
                                }
                                Text(u.accountStatus.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (u.accountStatus == "active") DeerEmerald else DeerRose)
                            }
                            IconButton(onClick = { onToggleUserVerify(u) }) {
                                Icon(Icons.Filled.Verified, contentDescription = "Toggle verify", tint = if (u.verified) DeerCyan else DeerTextSecondary)
                            }
                            IconButton(onClick = { onToggleUserSuspend(u) }) {
                                Icon(
                                    if (u.accountStatus == "active") Icons.Filled.Block else Icons.Filled.CheckCircle,
                                    contentDescription = "Toggle suspend",
                                    tint = if (u.accountStatus == "active") DeerRose else DeerEmerald
                                )
                            }
                        }
                    }
                }
            }
            "videos" -> {
                items(videos, key = { it.id }) { v ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(posterDrawableForPreset(v.posterPreset)),
                                contentDescription = v.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.caption, style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("@${v.creatorHandle} · ${v.status.uppercase()}", style = MaterialTheme.typography.labelSmall, color = DeerCyan)
                            }
                            TextButton(
                                onClick = { onSetVideoStatus(v, if (v.status == "removed") "active" else "removed") }
                            ) {
                                Text(if (v.status == "removed") "Restore" else "Remove", color = if (v.status == "removed") DeerEmerald else DeerRose)
                            }
                        }
                    }
                }
            }
            "config" -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Platform Feature Flags", style = MaterialTheme.typography.titleMedium, color = DeerTextPrimary)
                            OutlinedTextField(
                                value = announcement,
                                onValueChange = { announcement = it.take(240) },
                                label = { Text("Global Announcement") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeerCyan, unfocusedBorderColor = DeerBorder)
                            )
                            FlagRow("Allow Video Uploads", uploadsEnabled) { uploadsEnabled = it }
                            FlagRow("Enable Marketplace", marketplaceEnabled) { marketplaceEnabled = it }
                            FlagRow("Maintenance Banner", maintenanceMode) { maintenanceMode = it }
                            PrimaryNeonButton(
                                text = "Save Settings",
                                onClick = { onSaveConfig(announcement, uploadsEnabled, marketplaceEnabled, maintenanceMode) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlagRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = DeerTextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = DeerOnAccent, checkedTrackColor = DeerCyan)
        )
    }
}
