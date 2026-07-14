package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContainer(
    viewModel: TournamentViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isRegistered by viewModel.isUserRegisteredInApp.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    
    // UI Notification Message listener
    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    // Match push notification simulation
    var showActiveMatchNotification by remember { mutableStateOf<Tournament?>(null) }
    LaunchedEffect(viewModel.allTournaments) {
        viewModel.allTournaments.collect { tournaments ->
            val myTournament = tournaments.firstOrNull { t ->
                t.status == "Ongoing" && t.roomId != null
            }
            if (myTournament != null && showActiveMatchNotification == null) {
                // Simulate push notification 5 minutes before match starts
                showActiveMatchNotification = myTournament
            }
        }
    }

    if (!isRegistered) {
        RegistrationScreen(viewModel)
    } else {
        var currentTab by remember { mutableStateOf("home") }
        var selectedTournamentId by remember { mutableStateOf<Int?>(null) }
        var isAdminMode by remember { mutableStateOf(false) }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isAdminMode) "Admin Dashboard" else "FF Tournaments",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                    },
                    actions = {
                        // User balance capsule
                        if (!isAdminMode && currentUser != null) {
                            Card(
                                onClick = { currentTab = "wallet" },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "৳${String.format("%.1f", currentUser?.walletBalance ?: 0.0)}",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }

                        // Toggle user/admin dashboard
                        IconButton(
                            onClick = { 
                                isAdminMode = !isAdminMode
                                selectedTournamentId = null
                            },
                            modifier = Modifier.testTag("admin_toggle_button")
                        ) {
                            Icon(
                                if (isAdminMode) Icons.Default.Person else Icons.Default.AdminPanelSettings,
                                contentDescription = "Toggle Admin Mode",
                                tint = if (isAdminMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!isAdminMode && selectedTournamentId == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp
                    ) {
                        NavigationBarItem(
                            selected = currentTab == "home",
                            onClick = { currentTab = "home" },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("হোম") }
                        )
                        NavigationBarItem(
                            selected = currentTab == "wallet",
                            onClick = { currentTab = "wallet" },
                            icon = { Icon(Icons.Default.Wallet, contentDescription = "Wallet") },
                            label = { Text("ওয়ালেট") }
                        )
                        NavigationBarItem(
                            selected = currentTab == "profile",
                            onClick = { currentTab = "profile" },
                            icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Profile") },
                            label = { Text("প্রোফাইল") }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Main Content Router
                AnimatedContent(
                    targetState = Pair(isAdminMode, selectedTournamentId),
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "MainContentAnimation"
                ) { (admin, selectedId) ->
                    when {
                        admin -> {
                            AdminPanelScreen(viewModel = viewModel)
                        }
                        selectedId != null -> {
                            TournamentDetailsScreen(
                                tournamentId = selectedId,
                                viewModel = viewModel,
                                onBack = { selectedTournamentId = null }
                            )
                        }
                        else -> {
                            when (currentTab) {
                                "home" -> HomeScreen(
                                    viewModel = viewModel,
                                    onSelectTournament = { selectedTournamentId = it }
                                )
                                "wallet" -> WalletScreen(viewModel = viewModel)
                                "profile" -> ProfileScreen(viewModel = viewModel)
                            }
                        }
                    }
                }

                // Push Notification Simulated Alert Dialog
                showActiveMatchNotification?.let { tournament ->
                    AlertDialog(
                        onDismissRequest = { showActiveMatchNotification = null },
                        icon = {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        },
                        title = {
                            Text(
                                "ম্যাচ শুরু হতে ৫ মিনিট বাকি!",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        text = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    tournament.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "আপনার কাস্টম রুম তৈরি করা হয়েছে। রুমে প্রবেশ করে প্রস্তুত থাকুন।",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("Room ID: ${tournament.roomId}", fontWeight = FontWeight.Bold)
                                        Text("Password: ${tournament.roomPassword}", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showActiveMatchNotification = null
                                    selectedTournamentId = tournament.id
                                }
                            ) {
                                Text("রুম দেখুন")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showActiveMatchNotification = null }) {
                                Text("বন্ধ করুন")
                            }
                        }
                    )
                }
            }
        }
    }
}

// --- 1. REGISTRATION SCREEN ---
@Composable
fun RegistrationScreen(viewModel: TournamentViewModel) {
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var gameName by remember { mutableStateOf("") }
    var gameUid by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Brand Logo Header
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFF5D22).copy(alpha = 0.4f), Color.Transparent)
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(54.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "ফ্রি ফায়ার টুর্নামেন্ট",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "নিবন্ধন করে টুর্নামেন্ট খেলা শুরু করুন",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            // Input fields with rich aesthetics
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("আপনার নাম (Name)") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("reg_name_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it },
                label = { Text("মোবাইল নম্বর (bKash/Nagad)") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("reg_mobile_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = gameName,
                onValueChange = { gameName = it },
                label = { Text("ফ্রি ফায়ার গেম নাম (In-Game Name)") },
                leadingIcon = { Icon(Icons.Default.VideogameAsset, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("reg_gamename_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = gameUid,
                onValueChange = { gameUid = it },
                label = { Text("ফ্রি ফায়ার ইউআইডি (Free Fire UID)") },
                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .testTag("reg_uid_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = { viewModel.registerUser(name, mobile, gameName, gameUid) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("register_submit_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "নিবন্ধন করুন (Register)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// --- 2. HOME SCREEN ---
@Composable
fun HomeScreen(
    viewModel: TournamentViewModel,
    onSelectTournament: (Int) -> Unit
) {
    val tournaments by viewModel.allTournaments.collectAsStateWithLifecycle()
    val noticeBoard by viewModel.noticeBoard.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming & Notice board
        item {
            Spacer(modifier = Modifier.height(8.dp))
            NoticeBoardWidget(noticeBoard = noticeBoard)
        }

        // Support Redirection Widget
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "হেল্প এবং লাইভ সাপোর্ট",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "যেকোনো প্রয়োজনে আমাদের সাথে সরাসরি সামাজিক যোগাযোগ মাধ্যমে যুক্ত হোন।",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                val url = noticeBoard?.whatsAppLink ?: "https://wa.me/8801700000000"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("হোয়াটসঅ্যাপ", color = Color.White)
                        }

                        Button(
                            onClick = {
                                val url = noticeBoard?.messengerLink ?: "https://m.me/freefiretournaments"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF006AFF)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("মেসেঞ্জার", color = Color.White)
                        }
                    }
                }
            }
        }

        // Active/Upcoming Tournaments section
        item {
            Text(
                "চলমান এবং আসন্ন টুর্নামেন্ট",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        if (tournaments.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("বর্তমানে কোনো টুর্নামেন্ট নেই", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
            }
        } else {
            itemsIndexed(tournaments) { index, tournament ->
                if (index == 0) {
                    FeaturedTournamentCard(
                        tournament = tournament,
                        onClick = { onSelectTournament(tournament.id) }
                    )
                } else {
                    TournamentCard(
                        tournament = tournament,
                        onClick = { onSelectTournament(tournament.id) }
                    )
                }
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// Bengali Sliding Notice Board Widget
@Composable
fun NoticeBoardWidget(noticeBoard: NoticeBoard?) {
    val noticeText = noticeBoard?.noticeText ?: "ফ্রি ফায়ার টুর্নামেন্ট প্লাটফর্মে স্বাগতম!"

    Card(
        colors = CardDefaults.cardColors(
            containerColor = com.example.ui.theme.SoftGreyGreen
        ),
        border = BorderStroke(1.dp, Color(0xFFD1D4C6)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Notice header line with separator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "NOTICE",
                    color = com.example.ui.theme.NaturalOlive,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Divider(
                    color = Color(0xFFC5C8BA),
                    modifier = Modifier.weight(1f),
                    thickness = 1.dp
                )
            }
            
            Spacer(modifier = Modifier.height(6.dp))

            // Scrollable banner text container
            val scrollState = rememberScrollState()
            LaunchedEffect(Unit) {
                while (true) {
                    delay(30)
                    val maxScroll = scrollState.maxValue
                    if (maxScroll > 0) {
                        var next = scrollState.value + 2
                        if (next >= maxScroll) {
                            next = 0
                        }
                        scrollState.scrollTo(next)
                    } else {
                        break
                    }
                }
            }

            Text(
                text = noticeText,
                color = com.example.ui.theme.DeepDarkOlive,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                maxLines = 1
            )
        }
    }
}

@Composable
fun TournamentCard(
    tournament: Tournament,
    onClick: () -> Unit
) {
    val dateText = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(tournament.matchTime))
    
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_card_${tournament.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Header strip indicating game mode & status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (tournament.status == "Upcoming") MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.VideogameAsset,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        tournament.type,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when (tournament.status) {
                                "Upcoming" -> Color(0xFFE5A93C)
                                "Ongoing" -> Color(0xFF4CAF50)
                                else -> Color.Gray
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = when (tournament.status) {
                            "Upcoming" -> "আসন্ন"
                            "Ongoing" -> "চলমান"
                            else -> "সম্পন্ন"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            // Main Details
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    tournament.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Entry fee and prizes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("মোট পুরষ্কার (Prize Pool)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("৳${tournament.prizePool}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.secondary)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text("এন্ট্রি ফি (Entry Fee)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Text("৳${tournament.entryFee}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // Bottom slots & time info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            dateText,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.People,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "${tournament.currentRegisteredCount}/${tournament.playerSize} জন রেজিস্টার্ড",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// --- 2B. FEATURED TOURNAMENT CARD (Natural Tones design theme) ---
@Composable
fun FeaturedTournamentCard(
    tournament: Tournament,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("featured_tournament_card_${tournament.id}"),
        colors = CardDefaults.cardColors(
            containerColor = com.example.ui.theme.NaturalOlive
        ),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // Top section: Title & Prize
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1.0f)) {
                        Text(
                            text = "FEATURED MATCH",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = com.example.ui.theme.SoftPaleGreen,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tournament.title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${tournament.type} • Bermuda • Ranked",
                            fontSize = 13.sp,
                            color = com.example.ui.theme.SoftPaleGreen.copy(alpha = 0.9f)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))

                    // Prize pool badge
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.example.ui.theme.SoftPaleGreen)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "PRIZE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = com.example.ui.theme.NaturalOlive,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "৳${tournament.prizePool.toInt()}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = com.example.ui.theme.NaturalOlive
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom row: grid of Entry Fee and Slots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Entry fee pill
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ENTRY FEE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "৳${String.format("%.2f", tournament.entryFee)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // Slots pill
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SLOTS FILLED",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${tournament.currentRegisteredCount} / ${tournament.playerSize}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 3. TOURNAMENT DETAILS SCREEN ---
@Composable
fun TournamentDetailsScreen(
    tournamentId: Int,
    viewModel: TournamentViewModel,
    onBack: () -> Unit
) {
    val tournamentFlow = remember(tournamentId) { viewModel.getTournamentById(tournamentId) }
    val tournament by tournamentFlow.collectAsStateWithLifecycle(initialValue = null)

    val matchesFlow = remember(tournamentId) { viewModel.getMatchesForTournamentFlow(tournamentId) }
    val matches by matchesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("rules") } // "rules" or "bracket" or "room"
    
    // Bottom sheet state for Match Action Details
    var selectedMatchForDetails by remember { mutableStateOf<BracketMatch?>(null) }

    if (tournament == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val tour = tournament!!
    // Check if current user is registered in this tournament
    val isUserRegistered = matches.any { it.player1Id == 1 || it.player2Id == 1 }

    Column(modifier = Modifier.fillMaxSize()) {
        // Custom Natural Tones App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Back button with SoftPaleGreen background
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(com.example.ui.theme.SoftPaleGreen)
                        .clickable { onBack() }
                        .testTag("back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = com.example.ui.theme.DeepDarkOlive,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    tour.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = com.example.ui.theme.DarkCharcoalOlive
                )
            }
            
            // Wallet balance pill on the right
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(com.example.ui.theme.SoftGreyGreen)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(com.example.ui.theme.NaturalOlive)
                    )
                    Text(
                        text = "৳ ${String.format("%.2f", currentUser?.walletBalance ?: 0.0)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = com.example.ui.theme.DeepDarkOlive
                    )
                }
            }
        }

        // Horizontal Screen Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val hasRoomAccess = isUserRegistered && tour.roomId != null
            
            TabButton(
                text = "নিয়মাবলী",
                selected = activeTab == "rules",
                onClick = { activeTab = "rules" },
                modifier = Modifier.weight(1f)
            )
            TabButton(
                text = "ব্র্যাকেট (Bracket)",
                selected = activeTab == "bracket",
                onClick = { activeTab = "bracket" },
                modifier = Modifier.weight(1f)
            )
            if (hasRoomAccess) {
                TabButton(
                    text = "রুম কার্ড",
                    selected = activeTab == "room",
                    onClick = { activeTab = "room" },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Screen views
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                "rules" -> RulesTab(
                    tournament = tour,
                    isRegistered = isUserRegistered,
                    currentUserBalance = currentUser?.walletBalance ?: 0.0,
                    onJoin = { viewModel.joinTournament(tour.id) }
                )
                "bracket" -> BracketTab(
                    matches = matches,
                    allUsers = allUsers,
                    onMatchClick = { match ->
                        // Only allow main user to interact if they are in this match
                        if (match.player1Id == 1 || match.player2Id == 1) {
                            selectedMatchForDetails = match
                        } else {
                            // Show details but read-only
                            selectedMatchForDetails = match
                        }
                    }
                )
                "room" -> RoomCardTab(tournament = tour)
            }
        }
    }

    // Modal Action Sheet for Result Submissions & disputes
    selectedMatchForDetails?.let { match ->
        MatchDetailsBottomSheet(
            match = match,
            tournament = tour,
            allUsers = allUsers,
            viewModel = viewModel,
            onDismiss = { selectedMatchForDetails = null }
        )
    }
}

@Composable
fun TabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        Text(
            text,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

// --- 3A. RULES AND REGISTER TAB ---
@Composable
fun RulesTab(
    tournament: Tournament,
    isRegistered: Boolean,
    currentUserBalance: Double,
    onJoin: () -> Unit
) {
    val dateText = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()).format(Date(tournament.matchTime))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Quick visual parameters card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("এন্ট্রি ফি", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("৳${tournament.entryFee}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("পুরষ্কার", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("৳${tournament.prizePool}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.secondary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("মোট স্লট", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${tournament.playerSize} জন", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Rules Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("টুর্নামেন্টের নিয়মাবলী (Bengali)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
        ) {
            Text(
                text = tournament.rules,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Time schedule info
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("ম্যাচের সময়সূচী", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(dateText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Join / Registration action bar
        if (isRegistered) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50).copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF4CAF50).copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("আপনি এই টুর্নামেন্টে রেজিস্টার্ড আছেন!", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                }
            }
        } else {
            if (tournament.status == "Upcoming" && tournament.currentRegisteredCount < tournament.playerSize) {
                Button(
                    onClick = onJoin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("join_now_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("জয়েন করুন (৳${tournament.entryFee})", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Gray.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "রেজিস্ট্রেশন বন্ধ রয়েছে (টুর্নামেন্ট চলমান বা পূর্ণ)",
                        color = Color.Gray,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// --- 3B. INTERACTIVE KNOCKOUT BRACKET TAB ---
@Composable
fun BracketTab(
    matches: List<BracketMatch>,
    allUsers: List<User>,
    onMatchClick: (BracketMatch) -> Unit
) {
    if (matches.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("টুর্নামেন্ট শুরু হলে ব্র্যাকেট তৈরি হবে।", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        }
        return
    }

    // Group matches by roundIndex
    val rounds = matches.groupBy { it.roundIndex }.toSortedMap()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            rounds.forEach { (roundIdx, roundMatches) ->
                Column(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Round Name
                    val roundTitle = roundMatches.firstOrNull()?.roundName ?: "Round ${roundIdx + 1}"
                    Text(
                        text = roundTitle,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // Vertical layout with scroll for matches inside round
                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
                        ) {
                            roundMatches.forEach { match ->
                                BracketMatchCard(
                                    match = match,
                                    allUsers = allUsers,
                                    onClick = { onMatchClick(match) }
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
fun BracketMatchCard(
    match: BracketMatch,
    allUsers: List<User>,
    onClick: () -> Unit
) {
    val p1 = allUsers.firstOrNull { it.id == match.player1Id }
    val p2 = allUsers.firstOrNull { it.id == match.player2Id }

    val hasWinner = match.winnerId != null
    val p1IsWinner = match.winnerId == match.player1Id
    val p2IsWinner = match.winnerId == match.player2Id

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bracket_match_${match.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (match.status == "Disputed") MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (match.status == "Disputed") 1.5.dp else 1.dp,
            color = when (match.status) {
                "Disputed" -> MaterialTheme.colorScheme.tertiary
                "Completed" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
            }
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Match Status Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Match ${match.matchIndexInRound + 1}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )

                if (match.status == "Disputed") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.tertiary)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("বিরোধ (Disputed)", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (match.status == "Completed") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF4CAF50))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("সম্পন্ন", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Player 1 Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (p1IsWinner) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        else Color.Transparent
                    )
                    .padding(6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = p1?.gameName ?: "TBD (অপেক্ষমান)",
                    color = if (p1IsWinner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (p1IsWinner) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (p1IsWinner) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = "Winner",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Player 2 Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (p2IsWinner) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        else Color.Transparent
                    )
                    .padding(6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = p2?.gameName ?: "TBD (অপেক্ষমান)",
                    color = if (p2IsWinner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (p2IsWinner) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (p2IsWinner) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = "Winner",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

// --- 3C. ROOM CARD TAB ---
@Composable
fun RoomCardTab(tournament: Tournament) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "কাস্টম রুম ডিটেইলস",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "ম্যাচ শুরু হওয়ার ১৫ মিনিট আগে এই রুম আইডি এবং পাসওয়ার্ড দেওয়া হয়েছে।",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("ROOM ID", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            Text(tournament.roomId ?: "EMPTY", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("PASSWORD", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            Text(tournament.roomPassword ?: "EMPTY", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

// --- 4. MATCH DETAILS BOTTOM SHEET ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailsBottomSheet(
    match: BracketMatch,
    tournament: Tournament,
    allUsers: List<User>,
    viewModel: TournamentViewModel,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedResultClaim by remember { mutableStateOf<String?>(null) } // "Won" or "Lost"
    
    // Simulate preset screenshots
    var simulatedScreenshot by remember { mutableStateOf<String?>(null) }

    val p1 = allUsers.firstOrNull { it.id == match.player1Id }
    val p2 = allUsers.firstOrNull { it.id == match.player2Id }

    // Identify current user's role in the match
    val isUserP1 = match.player1Id == 1
    val isUserP2 = match.player2Id == 1
    val userClaim = if (isUserP1) match.player1Claim else if (isUserP2) match.player2Claim else null
    val opponentClaim = if (isUserP1) match.player2Claim else if (isUserP2) match.player1Claim else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "ম্যাচ অ্যাকশন ও সাবমিশন",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                match.roundName,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Players vs display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(p1?.gameName ?: "TBD", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Text("VS", fontWeight = FontWeight.Black, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(p2?.gameName ?: "TBD", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Interactive state resolver based on claims
            if (match.status == "Completed") {
                val winner = allUsers.firstOrNull { it.id == match.winnerId }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50).copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("ম্যাচ সম্পন্ন হয়েছে!", fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                        Text("বিজয়ী: ${winner?.gameName ?: "অজানা"}", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            } else if (match.player1Id == null || match.player2Id == null) {
                // Bracket not ready yet
                Text(
                    "উভয় প্লেয়ার প্রস্তুত হওয়া পর্যন্ত অপেক্ষা করুন।",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
            } else if (!isUserP1 && !isUserP2) {
                // Observer Mode
                Text(
                    "আপনি কেবল ব্র্যাকেট দেখছেন। এই ম্যাচের প্লেয়ারদের ফলাফল সাবমিশনের জন্য অপেক্ষা করুন।",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
            } else {
                // ACTIVE PLAYERS SUBMISSIONS FLOW
                if (userClaim != null) {
                    // Already submitted!
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("আপনি '${if (userClaim == "Won") "আমি জয়ী হয়েছি" else "আমি হেরে গেছি"}' দাবী করেছেন।", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("প্রতিপক্ষের সাবমিশন বা বিরোধ নিষ্পত্তির অপেক্ষা করুন।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp))
                        }
                    }

                    // Opponent Verification Prompt Simulator
                    if (opponentClaim == "Won" && userClaim == "Won") {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("প্রতিপক্ষও নিজেকে বিজয়ী দাবী করেছে!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                                Text("আপনি কি আপনার দাবি প্রত্যাহার করে প্রতিপক্ষকে বিজয়ী মানবেন?", fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                                
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.respondToOpponentClaim(match.id, acceptedLoss = true)
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("হ্যাঁ (হেরেছি)")
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.respondToOpponentClaim(match.id, acceptedLoss = false)
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("না (আমি জিতেছি)")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // SUBMIT RESULT FORM
                    Text("ম্যাচের ফলাফল সাবমিট করুন:", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.align(Alignment.Start))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            onClick = { selectedResultClaim = "Won" },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedResultClaim == "Won") MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = BorderStroke(1.5.dp, if (selectedResultClaim == "Won") MaterialTheme.colorScheme.primary else Color.Transparent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (selectedResultClaim == "Won") MaterialTheme.colorScheme.primary else Color.Gray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("আমি জিতেছি", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        Card(
                            onClick = { selectedResultClaim = "Lost" },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedResultClaim == "Lost") MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = BorderStroke(1.5.dp, if (selectedResultClaim == "Lost") MaterialTheme.colorScheme.primary else Color.Transparent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.SentimentDissatisfied, contentDescription = null, tint = if (selectedResultClaim == "Lost") MaterialTheme.colorScheme.primary else Color.Gray)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("আমি হেরেছি", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }

                    if (selectedResultClaim == "Won") {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("এন্ড-গেম স্ক্রিনশট আপলোড করুন:", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.align(Alignment.Start))
                        Spacer(modifier = Modifier.height(8.dp))

                        // Screenshot Simulator Box
                        Card(
                            onClick = {
                                simulatedScreenshot = "screenshot_${(1000..9999).random()}_victory.png"
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (simulatedScreenshot != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(32.dp))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(simulatedScreenshot!!, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF4CAF50))
                                        Text("আরেকটি নির্বাচন করতে ট্যাপ করুন", fontSize = 10.sp, color = Color.Gray)
                                    }
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(36.dp))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("ফাইল থেকে সিলেক্ট করুন (Simulate)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            val claim = selectedResultClaim
                            if (claim == null) {
                                Toast.makeText(viewModel.getApplication(), "দয়া করে জয়ী বা পরাজয়ী নির্বাচন করুন।", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (claim == "Won" && simulatedScreenshot == null) {
                                Toast.makeText(viewModel.getApplication(), "জয়ী হলে অবশ্যই স্ক্রিনশট আপলোড করতে হবে।", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.submitMatchResult(match.id, claim, simulatedScreenshot)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("match_submit_result_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("ফলাফল সাবমিট করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// --- 5. WALLET & PAYMENTS (bKash & Nagad) ---
@Composable
fun WalletScreen(viewModel: TournamentViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val transactions by viewModel.getTransactionsForUser(1).collectAsStateWithLifecycle(initialValue = emptyList())

    var activeWalletTab by remember { mutableStateOf("deposit") } // "deposit" or "withdraw" or "history"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Balances Banner
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("আপনার বর্তমান ব্যালেন্স", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                Text(
                    "৳${String.format("%.1f", currentUser?.walletBalance ?: 0.0)}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp,
                    color = Color.White,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Text("সহজে bKash এবং Nagad দিয়ে লেনদেন করুন", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Wallet Navigation Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabButton(
                text = "টাকা ডিপোজিট",
                selected = activeWalletTab == "deposit",
                onClick = { activeWalletTab = "deposit" },
                modifier = Modifier.weight(1f)
            )
            TabButton(
                text = "টাকা উত্তোলন",
                selected = activeWalletTab == "withdraw",
                onClick = { activeWalletTab = "withdraw" },
                modifier = Modifier.weight(1f)
            )
            TabButton(
                text = "ইতিহাস",
                selected = activeWalletTab == "history",
                onClick = { activeWalletTab = "history" },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tab views
        Box(modifier = Modifier.weight(1f)) {
            when (activeWalletTab) {
                "deposit" -> DepositTab(viewModel)
                "withdraw" -> WithdrawTab(viewModel)
                "history" -> HistoryTab(transactions)
            }
        }
    }
}

@Composable
fun DepositTab(viewModel: TournamentViewModel) {
    var depositAmount by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("bKash") } // "bKash" or "Nagad"
    var senderNumber by remember { mutableStateOf("") }
    var txId by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("টাকা ডিপোজিট করার নিয়ম:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    "১. নিচে দেওয়া বিকাশ বা নগদ নম্বরে 'Send Money' করুন।\n২. বিকাশ/নগদ নম্বর: ০১৮১২৩৪৫৬৭৮\n৩. সেন্ড মানি করার পর প্রেরক নম্বর ও ট্রানজেকশন আইডি (TxID) দিয়ে আবেদন করুন।",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Select Payment Method
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaymentMethodCard(
                name = "bKash",
                selected = selectedMethod == "bKash",
                color = Color(0xFFD12053),
                onClick = { selectedMethod = "bKash" },
                modifier = Modifier.weight(1f)
            )

            PaymentMethodCard(
                name = "Nagad",
                selected = selectedMethod == "Nagad",
                color = Color(0xFFF15922),
                onClick = { selectedMethod = "Nagad" },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = depositAmount,
            onValueChange = { depositAmount = it },
            label = { Text("ডিপোজিট পরিমাণ (Amount in BDT)") },
            leadingIcon = { Icon(Icons.Default.MonetizationOn, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("deposit_amount_input"),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        OutlinedTextField(
            value = senderNumber,
            onValueChange = { senderNumber = it },
            label = { Text("প্রেরক নম্বর (Sender mobile)") },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("deposit_sender_input"),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        OutlinedTextField(
            value = txId,
            onValueChange = { txId = it },
            label = { Text("ট্রানজেকশন আইডি (TxID)") },
            leadingIcon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("deposit_txid_input"),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Button(
            onClick = {
                val amt = depositAmount.toDoubleOrNull() ?: 0.0
                viewModel.depositFunds(amt, selectedMethod, senderNumber, txId)
                depositAmount = ""
                senderNumber = ""
                txId = ""
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("deposit_submit_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("আবেদন জমা দিন (Submit Request)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun WithdrawTab(viewModel: TournamentViewModel) {
    var withdrawAmount by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("bKash") }
    var receiverNumber by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "উত্তোলনের নিয়মাবলী:\n১. ন্যূনতম উত্তোলন ৫০ টাকা।\n২. ৩ থেকে ৪ ঘন্টার মধ্যে ক্যাশ-আউট সম্পন্ন করা হবে।",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Select Payment Method
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaymentMethodCard(
                name = "bKash",
                selected = selectedMethod == "bKash",
                color = Color(0xFFD12053),
                onClick = { selectedMethod = "bKash" },
                modifier = Modifier.weight(1f)
            )

            PaymentMethodCard(
                name = "Nagad",
                selected = selectedMethod == "Nagad",
                color = Color(0xFFF15922),
                onClick = { selectedMethod = "Nagad" },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = withdrawAmount,
            onValueChange = { withdrawAmount = it },
            label = { Text("উত্তোলন পরিমাণ (Amount BDT)") },
            leadingIcon = { Icon(Icons.Default.MonetizationOn, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("withdraw_amount_input"),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        OutlinedTextField(
            value = receiverNumber,
            onValueChange = { receiverNumber = it },
            label = { Text("গ্রহীতা নম্বর (bKash/Nagad Personal)") },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("withdraw_receiver_input"),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Button(
            onClick = {
                val amt = withdrawAmount.toDoubleOrNull() ?: 0.0
                viewModel.withdrawFunds(amt, selectedMethod, receiverNumber)
                withdrawAmount = ""
                receiverNumber = ""
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("withdraw_submit_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("উত্তোলন অনুরোধ পাঠান", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun HistoryTab(transactions: List<WalletTransaction>) {
    if (transactions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("কোনো লেনদেনের ইতিহাস পাওয়া যায়নি।", color = Color.Gray, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(transactions) { tx ->
            val date = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(tx.timestamp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (tx.type == "Deposit") Icons.Default.AddCircle else Icons.Default.RemoveCircle,
                                contentDescription = null,
                                tint = if (tx.type == "Deposit") Color(0xFF4CAF50) else Color(0xFFFF5252),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (tx.type == "Deposit") "ডিপোজিট (${tx.method})" else "উত্তোলন (${tx.method})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text(date, fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
                        if (tx.txId.isNotBlank()) {
                            Text("TxID: ${tx.txId}", fontSize = 10.sp, color = Color.Gray, fontFamily = FontFamily.Monospace)
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${if (tx.type == "Deposit") "+" else "-"}৳${tx.amount}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = if (tx.type == "Deposit") Color(0xFF4CAF50) else Color(0xFFFF5252)
                        )

                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when (tx.status) {
                                        "Pending" -> Color(0xFFFFB300).copy(alpha = 0.15f)
                                        "Approved" -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                                        else -> Color.Gray.copy(alpha = 0.15f)
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = when (tx.status) {
                                    "Pending" -> "অপেক্ষমান"
                                    "Approved" -> "অনুমোদিত"
                                    else -> "প্রত্যাখ্যাত"
                                },
                                color = when (tx.status) {
                                    "Pending" -> Color(0xFFFFB300)
                                    "Approved" -> Color(0xFF4CAF50)
                                    else -> Color.Gray
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentMethodCard(
    name: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) color else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (selected) color else Color.Transparent)
                    .border(1.dp, color, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(name, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = if (selected) color else MaterialTheme.colorScheme.onSurface)
        }
    }
}

// --- 6. USER PROFILE SCREEN ---
@Composable
fun ProfileScreen(viewModel: TournamentViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    if (currentUser == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val user = currentUser!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // User Profile Avatar
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(user.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("মোবাইল: ${user.mobile}", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(top = 2.dp))

        Spacer(modifier = Modifier.height(24.dp))

        // In-game Credentials Details Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ফ্রি ফায়ার প্রোফাইল", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Divider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("গেম আইকন নাম (IGN):", fontSize = 13.sp, color = Color.Gray)
                    Text(user.gameName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("গেম ইউআইডি (UID):", fontSize = 13.sp, color = Color.Gray)
                    Text(user.gameUid, fontWeight = FontWeight.Bold, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick shortcut to trigger pre-seed testing
        Button(
            onClick = { viewModel.resetAppForTesting() },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("seed_test_data_button")
        ) {
            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("টেস্ট টুর্নামেন্ট ডাটা জেনারেট করুন", fontWeight = FontWeight.Bold)
        }
        Text(
            "ট্যাপ করলে সিমুলেশন ও ব্র্যাকেট টেস্টিংয়ের জন্য একটি নতুন ১০ মিনিট পরের ১ বনাম ১ ম্যাচ জেনারেট হবে।",
            fontSize = 10.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

// --- 7. ADMIN PANEL SCREEN ---
@Composable
fun AdminPanelScreen(viewModel: TournamentViewModel) {
    var adminActiveTab by remember { mutableStateOf("tournaments") } // "tournaments", "transactions", "disputes", "notice"

    Column(modifier = Modifier.fillMaxSize()) {
        // Admin Navigation Scrollable Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabButton(
                text = "তৈরি করুন",
                selected = adminActiveTab == "tournaments",
                onClick = { adminActiveTab = "tournaments" }
            )
            TabButton(
                text = "লেনদেন অনু.",
                selected = adminActiveTab == "transactions",
                onClick = { adminActiveTab = "transactions" }
            )
            TabButton(
                text = "বিরোধ নিষ্পত্তি",
                selected = adminActiveTab == "disputes",
                onClick = { adminActiveTab = "disputes" }
            )
            TabButton(
                text = "নোটিশ সম্পা.",
                selected = adminActiveTab == "notice",
                onClick = { adminActiveTab = "notice" }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            when (adminActiveTab) {
                "tournaments" -> AdminCreateTournamentTab(viewModel)
                "transactions" -> AdminTransactionsTab(viewModel)
                "disputes" -> AdminDisputesTab(viewModel)
                "notice" -> AdminNoticeTab(viewModel)
            }
        }
    }
}

@Composable
fun AdminCreateTournamentTab(viewModel: TournamentViewModel) {
    var title by remember { mutableStateOf("") }
    var rules by remember { mutableStateOf("১. কোনো হ্যাক ব্যবহার করা যাবে না।\n২. সঠিক সময়ে রুমে প্রবেশ করুন।") }
    var entryFee by remember { mutableStateOf("") }
    var prizePool by remember { mutableStateOf("") }
    var selectedPlayerSize by remember { mutableStateOf(8) } // 8, 16, 32
    var selectedType by remember { mutableStateOf("Lone Wolf (1v1)") } // "Lone Wolf (1v1)" or "CS Rank (4v4)"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("টুর্নামেন্টের টাইটেল (Title)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("admin_title_input"),
            shape = RoundedCornerShape(10.dp)
        )

        OutlinedTextField(
            value = rules,
            onValueChange = { rules = it },
            label = { Text("টুর্নামেন্টের নিয়মাবলী (Bengali)") },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(bottom = 12.dp)
                .testTag("admin_rules_input"),
            shape = RoundedCornerShape(10.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = entryFee,
                onValueChange = { entryFee = it },
                label = { Text("এন্ট্রি ফি") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_entry_input"),
                shape = RoundedCornerShape(10.dp)
            )

            OutlinedTextField(
                value = prizePool,
                onValueChange = { prizePool = it },
                label = { Text("পুরষ্কার (Prize Pool)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_prize_input"),
                shape = RoundedCornerShape(10.dp)
            )
        }

        // Bracket size select
        Text("ব্র্যাকেটের আকার (Player Size):", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(8, 16, 32).forEach { size ->
                Card(
                    onClick = { selectedPlayerSize = size },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedPlayerSize == size) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.5.dp, if (selectedPlayerSize == size) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "$size Players",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }
        }

        // Game mode select
        Text("ম্যাচের ধরন (Game Mode):", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("Lone Wolf (1v1)", "CS Rank (4v4)").forEach { type ->
                Card(
                    onClick = { selectedType = type },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedType == type) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.5.dp, if (selectedType == type) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        type,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Button(
            onClick = {
                val fee = entryFee.toDoubleOrNull() ?: 0.0
                val prize = prizePool.toDoubleOrNull() ?: 0.0
                viewModel.adminCreateTournament(
                    title, rules, fee, prize, selectedPlayerSize, selectedType,
                    matchTimeDelayMs = 3600 * 1000 * 2 // Match in 2 hours
                )
                title = ""
                entryFee = ""
                prizePool = ""
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_create_tournament_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("তৈরি করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun AdminTransactionsTab(viewModel: TournamentViewModel) {
    val pending by viewModel.pendingTransactions.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()

    if (pending.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("বর্তমানে কোনো অপেক্ষমান লেনদেন নেই।", color = Color.Gray, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(pending) { tx ->
            val user = allUsers.firstOrNull { it.id == tx.userId }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${tx.type} Request - ${tx.method}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (tx.type == "Deposit") Color(0xFF4CAF50) else Color(0xFFFF5252)
                        )
                        Text("৳${tx.amount}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("ব্যবহারকারী: ${user?.name ?: "অজানা"}", fontSize = 13.sp)
                    Text("মোবাইল: ${tx.senderNumber}", fontSize = 13.sp, color = Color.Gray)
                    if (tx.txId.isNotBlank()) {
                        Text("TxID: ${tx.txId}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.adminApproveTransaction(tx.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("অনুমোদন")
                        }

                        Button(
                            onClick = { viewModel.adminRejectTransaction(tx.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("বাতিল")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDisputesTab(viewModel: TournamentViewModel) {
    val disputes by viewModel.disputedMatches.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val tournaments by viewModel.allTournaments.collectAsStateWithLifecycle()

    if (disputes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("বর্তমানে কোনো বিরোধপূর্ণ ম্যাচ নেই।", color = Color.Gray, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(disputes) { match ->
            val tour = tournaments.firstOrNull { it.id == match.tournamentId }
            val p1 = allUsers.firstOrNull { it.id == match.player1Id }
            val p2 = allUsers.firstOrNull { it.id == match.player2Id }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(tour?.title ?: "টুর্নামেন্ট", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(match.roundName, fontSize = 11.sp, color = Color.Gray)
                    
                    Divider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                    // Player 1 section
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("প্লেয়ার ১: ${p1?.gameName ?: "TBD"}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("দাবি: ${match.player1Claim ?: "None"}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Text("স্ক্রিনশট: ${match.screenshot1 ?: "কোনো স্ক্রিনশট নেই"}", fontSize = 11.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.adminForceWinMatch(match.id, match.player1Id!!) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("বিজয় ঘোষণা", fontSize = 11.sp)
                            }
                            Button(
                                onClick = { viewModel.adminBanPlayer(match.player1Id!!) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("ব্যান প্লেয়ার", fontSize = 11.sp)
                            }
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                    // Player 2 section
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("প্লেয়ার ২: ${p2?.gameName ?: "TBD"}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("দাবি: ${match.player2Claim ?: "None"}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Text("স্ক্রিনশট: ${match.screenshot2 ?: "কোনো স্ক্রিনশট নেই"}", fontSize = 11.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.adminForceWinMatch(match.id, match.player2Id!!) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("বিজয় ঘোষণা", fontSize = 11.sp)
                            }
                            Button(
                                onClick = { viewModel.adminBanPlayer(match.player2Id!!) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("ব্যান প্লেয়ার", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNoticeTab(viewModel: TournamentViewModel) {
    val noticeBoard by viewModel.noticeBoard.collectAsStateWithLifecycle()

    var text by remember { mutableStateOf("") }
    var wa by remember { mutableStateOf("") }
    var fb by remember { mutableStateOf("") }

    LaunchedEffect(noticeBoard) {
        noticeBoard?.let {
            text = it.noticeText
            wa = it.whatsAppLink
            fb = it.messengerLink
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("নোটিশ বোর্ড টেক্সট (Bengali)") },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(bottom = 12.dp)
                .testTag("admin_notice_input"),
            shape = RoundedCornerShape(10.dp)
        )

        OutlinedTextField(
            value = wa,
            onValueChange = { wa = it },
            label = { Text("হোয়াটসঅ্যাপ লিংক (WhatsApp URL)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("admin_wa_input"),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        OutlinedTextField(
            value = fb,
            onValueChange = { fb = it },
            label = { Text("মেসেঞ্জার লিংক (Facebook Messenger URL)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .testTag("admin_fb_input"),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Button(
            onClick = { viewModel.adminUpdateNotice(text, wa, fb) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_notice_submit"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("আপডেট করুন", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Auto play / simulation tools
        Divider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
        Text("অটো-ম্যাচ সিমুলেশন টুল (Testing Tools):", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("আপনি চলমান টুর্নামেন্টের সমস্ত বট বনাম বট ম্যাচ স্বয়ংক্রিয়ভাবে প্লে করতে পারেন।", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 4.dp))
        
        val tournaments by viewModel.allTournaments.collectAsStateWithLifecycle()
        val ongoingTours = tournaments.filter { it.status == "Ongoing" }

        if (ongoingTours.isEmpty()) {
            Text("বর্তমানে কোনো চলমান টুর্নামেন্ট নেই যার ম্যাচ সিমুলেট করা যাবে।", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.Gray, modifier = Modifier.padding(vertical = 8.dp))
        } else {
            ongoingTours.forEach { tour ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tour.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Button(
                            onClick = { viewModel.adminSimulateBotMatches(tour.id) },
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("ম্যাচ সিমুলেট", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
