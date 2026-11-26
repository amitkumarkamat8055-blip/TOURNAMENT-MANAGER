package com.example.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.InlineDropdownSelector
import coil.compose.AsyncImage
import com.example.data.model.CustomProfileApplication
import com.example.data.model.MatchItem
import com.example.data.model.displayDate
import com.example.data.model.effectiveStatus
import com.example.data.model.MatchRegistration
import com.example.data.model.MatchStatus
import com.example.data.model.UserAccount
import com.example.ui.viewmodel.TournamentViewModel
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val AdminPrimary = Color(0xFF1E88E5)
private val AdminSuccess = Color(0xFF2E7D32)
private val AdminAlert = Color(0xFFC62828)
private val AdminGold = Color(0xFFD97706)
private val AdminOrange = Color(0xFFE65100)

private fun openMediaInSystem(context: Context, mediaUrl: String, isVideo: Boolean) {
    try {
        val uri = Uri.parse(mediaUrl)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            if (isVideo) {
                setDataAndType(uri, "video/*")
            } else {
                setDataAndType(uri, "image/*")
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(mediaUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        } catch (err: Exception) {
            Toast.makeText(context, "Unable to open media: ${err.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: TournamentViewModel,
    modifier: Modifier = Modifier
) {
    var selectedAdminTab by remember { mutableIntStateOf(0) }
    var candidateMatchFilterId by remember { mutableLongStateOf(0L) }
    val adminTabs = listOf("Matches", "Candidates", "Custom Rooms & Payouts", "Users")

    val matches by viewModel.allMatches.collectAsStateWithLifecycle()
    val matchRegistrations by viewModel.allMatchRegistrations.collectAsStateWithLifecycle()
    val customApplications by viewModel.allCustomProfileApplicationsForAdmin.collectAsStateWithLifecycle()
    val users by viewModel.adminUsersList.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.fetchAdminUsers()
        viewModel.fetchAllCustomProfileApplicationsForAdmin()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Admin Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Admin Management Panel",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tournaments, Candidates & Payouts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "ADMIN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                ScrollableTabRow(
                    selectedTabIndex = selectedAdminTab,
                    edgePadding = 0.dp,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {}
                ) {
                    adminTabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedAdminTab == index,
                            onClick = { selectedAdminTab = index },
                            text = {
                                val badgeCount = when (index) {
                                    0 -> matches.size
                                    1 -> matchRegistrations.size
                                    2 -> customApplications.count { it.isResultSubmitted || it.isReported }
                                    3 -> users.size
                                    else -> 0
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = title,
                                        fontWeight = if (selectedAdminTab == index) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                    if (badgeCount > 0) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            color = if (selectedAdminTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "$badgeCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selectedAdminTab == index) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedAdminTab) {
                0 -> AdminMatchesTab(
                    matches = matches,
                    registrations = matchRegistrations,
                    viewModel = viewModel,
                    onViewCandidatesForMatch = { matchId ->
                        candidateMatchFilterId = matchId
                        selectedAdminTab = 1
                    }
                )
                1 -> AdminCandidatesTab(
                    matches = matches,
                    registrations = matchRegistrations,
                    viewModel = viewModel,
                    initialSelectedMatchId = candidateMatchFilterId
                )
                2 -> AdminCustomRoomsTab(
                    applications = customApplications,
                    viewModel = viewModel
                )
                3 -> AdminUsersTab(
                    users = users,
                    viewModel = viewModel
                )
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 0: MATCHES (DAILY & WEEKLY MANAGEMENT)
// -------------------------------------------------------------
@Composable
fun AdminMatchesTab(
    matches: List<MatchItem>,
    registrations: List<MatchRegistration>,
    viewModel: TournamentViewModel,
    onViewCandidatesForMatch: (Long) -> Unit = {}
) {
    var matchFilter by remember { mutableStateOf("All") }
    var statusFilter by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var matchToEdit by remember { mutableStateOf<MatchItem?>(null) }
    var matchForRoomCredentials by remember { mutableStateOf<MatchItem?>(null) }
    var matchToDelete by remember { mutableStateOf<MatchItem?>(null) }

    val filteredMatches = remember(matches, matchFilter, statusFilter) {
        val filtered = matches.filter { match ->
            val matchesCategory = when (matchFilter) {
                "Daily" -> match.name.contains("Daily", ignoreCase = true)
                "Weekly" -> match.name.contains("Weekly", ignoreCase = true)
                else -> true
            }
            val matchesStatus = when (statusFilter) {
                "All" -> true
                "Ongoing" -> com.example.data.model.MatchScheduleUtils.isMatchOngoing(match)
                "Upcoming" -> com.example.data.model.MatchScheduleUtils.isMatchUpcoming(match)
                "Completed" -> com.example.data.model.MatchScheduleUtils.isMatchCompleted(match)
                else -> true
            }
            matchesCategory && matchesStatus
        }
        when (statusFilter) {
            "Upcoming" -> filtered.sortedBy { com.example.data.model.MatchScheduleUtils.getMatchTimestamp(it) }
            "Completed" -> filtered.sortedByDescending { com.example.data.model.MatchScheduleUtils.getMatchTimestamp(it) }
            else -> filtered.sortedBy { com.example.data.model.MatchScheduleUtils.getMatchTimestamp(it) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Daily", "Weekly").forEach { category ->
                    FilterChip(
                        selected = matchFilter == category,
                        onClick = { matchFilter = category },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("admin_create_match_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Match", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Status Filter Chips (All, Ongoing, Upcoming, Completed)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Ongoing", "Upcoming", "Completed").forEach { status ->
                FilterChip(
                    selected = statusFilter == status,
                    onClick = { statusFilter = status },
                    label = { Text(status) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (status == "Ongoing") AdminSuccess.copy(alpha = 0.2f)
                            else if (status == "Completed") Color(0xFF37474F)
                            else MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = if (status == "Ongoing") AdminSuccess
                            else if (status == "Completed") Color(0xFFCFD8DC)
                            else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredMatches.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.SportsEsports,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No matches found in this category",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredMatches, key = { it.id }) { match ->
                    val candidateCount = registrations.count { it.matchId == match.id }
                    AdminMatchCard(
                        match = match,
                        candidateCount = candidateCount,
                        onEdit = { matchToEdit = match },
                        onSendRoomId = { matchForRoomCredentials = match },
                        onDelete = { matchToDelete = match },
                        onViewCandidates = { onViewCandidatesForMatch(match.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateOrEditMatchDialog(
            existingMatch = null,
            onDismiss = { showCreateDialog = false },
            onSave = { name, game, cat, fee, prize, maxP, date, time, format, map, rules, perKill, bannerUrl ->
                viewModel.createTournamentMatch(name, game, cat, fee, prize, maxP, date, time, format, map, rules, perKill, bannerUrl) {
                    showCreateDialog = false
                }
            }
        )
    }

    if (matchToEdit != null) {
        CreateOrEditMatchDialog(
            existingMatch = matchToEdit,
            onDismiss = { matchToEdit = null },
            onSave = { name, game, cat, fee, prize, maxP, date, time, format, map, rules, perKill, bannerUrl ->
                val finalName = if (cat.equals("Weekly", ignoreCase = true) && !name.contains("Weekly", ignoreCase = true)) {
                    "Weekly $name"
                } else if (cat.equals("Daily", ignoreCase = true) && !name.contains("Daily", ignoreCase = true)) {
                    "Daily $name"
                } else {
                    name
                }
                viewModel.updateMatchDetails(
                    matchToEdit!!.id,
                    fee,
                    prize,
                    maxP,
                    date,
                    time,
                    rules,
                    perKill,
                    bannerUrl,
                    name = finalName,
                    gameTitle = game,
                    format = format,
                    mapName = map
                )
                matchToEdit = null
            }
        )
    }

    if (matchForRoomCredentials != null) {
        SendRoomIdDialog(
            match = matchForRoomCredentials!!,
            registeredCandidatesCount = registrations.count { it.matchId == matchForRoomCredentials!!.id },
            onDismiss = { matchForRoomCredentials = null },
            onBroadcast = { roomId, password ->
                viewModel.broadcastRoomCredentials(matchForRoomCredentials!!.id, roomId, password) {
                    matchForRoomCredentials = null
                }
            }
        )
    }

    if (matchToDelete != null) {
        AlertDialog(
            onDismissRequest = { matchToDelete = null },
            title = { Text("Delete Tournament Match?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '${matchToDelete!!.name}'? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTournamentMatch(matchToDelete!!.id)
                        matchToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminAlert)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { matchToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AdminMatchCard(
    match: MatchItem,
    candidateCount: Int,
    onEdit: () -> Unit,
    onSendRoomId: () -> Unit,
    onDelete: () -> Unit,
    onViewCandidates: () -> Unit = {}
) {
    val isDaily = match.name.contains("Daily", ignoreCase = true)
    val isWeekly = match.name.contains("Weekly", ignoreCase = true)
    val categoryLabel = if (isDaily) "Daily Match" else if (isWeekly) "Weekly Match" else "Tournament"

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth().testTag("admin_match_card_${match.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (isDaily) AdminPrimary.copy(alpha = 0.15f) else AdminGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDaily) AdminPrimary else AdminGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = when (match.effectiveStatus) {
                            MatchStatus.COMPLETED -> Color(0xFF37474F)
                            MatchStatus.LIVE -> AdminAlert.copy(alpha = 0.2f)
                            MatchStatus.UPCOMING -> AdminPrimary.copy(alpha = 0.15f)
                            else -> AdminSuccess.copy(alpha = 0.15f)
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = match.effectiveStatus.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (match.effectiveStatus) {
                                MatchStatus.COMPLETED -> Color(0xFFB0BEC5)
                                MatchStatus.LIVE -> AdminAlert
                                MatchStatus.UPCOMING -> AdminPrimary
                                else -> AdminSuccess
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = match.gameTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Match", tint = AdminPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Match", tint = AdminAlert.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = match.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Entry Fee", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${match.entryFee}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Column {
                    Text("Prize Pool", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${match.prizePool}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = AdminGold)
                }
                Column {
                    Text("Registered", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$candidateCount / ${match.maxPlayers}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text("Timing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${match.displayDate} ${match.time}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (match.roomId.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VpnKey, contentDescription = null, tint = AdminSuccess, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Room: ${match.roomId} | Pass: ${match.roomPassword}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AdminSuccess
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Room ID not broadcasted yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onViewCandidates,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(28.dp).testTag("admin_match_view_candidates_${match.id}")
                        ) {
                            Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Players ($candidateCount)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        OutlinedButton(
                            onClick = onSendRoomId,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (match.roomId.isNotBlank()) "Update Room" else "Send Room ID",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 1: CANDIDATES MANAGEMENT (REGISTERED CANDIDATES & PAYMENT STATUS)
// -------------------------------------------------------------
@Composable
fun AdminCandidatesTab(
    matches: List<MatchItem>,
    registrations: List<MatchRegistration>,
    viewModel: TournamentViewModel,
    initialSelectedMatchId: Long = 0L
) {
    val context = LocalContext.current
    var selectedMatchId by remember(initialSelectedMatchId) { mutableLongStateOf(initialSelectedMatchId) }
    var searchQuery by remember { mutableStateOf("") }
    var prizeStatusFilter by remember { mutableStateOf("All") }
    var candidateForPrize by remember { mutableStateOf<MatchRegistration?>(null) }
    var candidateForRoomCredentials by remember { mutableStateOf<MatchRegistration?>(null) }
    var showBroadcastDialogForMatch by remember { mutableStateOf<MatchItem?>(null) }

    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val filteredRegistrations = remember(registrations, selectedMatchId, searchQuery, prizeStatusFilter) {
        registrations.filter { reg ->
            val matchMatches = if (selectedMatchId == 0L) true else reg.matchId == selectedMatchId
            val queryMatches = if (searchQuery.isBlank()) true else {
                reg.candidateName.contains(searchQuery, ignoreCase = true) ||
                reg.gameUid.contains(searchQuery, ignoreCase = true) ||
                reg.level.toString().contains(searchQuery, ignoreCase = true) ||
                reg.email.contains(searchQuery, ignoreCase = true) ||
                reg.phone.contains(searchQuery, ignoreCase = true) ||
                reg.phoneOrEmail.contains(searchQuery, ignoreCase = true) ||
                reg.matchTitle.contains(searchQuery, ignoreCase = true)
            }
            val prizeMatches = when (prizeStatusFilter) {
                "Prize Sent" -> reg.prizeSent
                "Prize Pending" -> !reg.prizeSent
                "Paid" -> reg.paymentStatus.equals("Paid", ignoreCase = true)
                else -> true
            }
            matchMatches && queryMatches && prizeMatches
        }
    }

    val totalCandidatesCount = registrations.size
    val paidCandidatesCount = registrations.count { it.paymentStatus.equals("Paid", ignoreCase = true) }
    val totalPrizeDistributed = registrations.filter { it.prizeSent }.sumOf { it.prizeWon }
    val prizeSentCount = registrations.count { it.prizeSent }
    val prizePendingCount = registrations.count { !it.prizeSent }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Stats Overview Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Total Players",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "$totalCandidatesCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = AdminSuccess.copy(alpha = 0.15f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Status: Paid",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminSuccess
                    )
                    Text(
                        text = "$paidCandidatesCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminSuccess
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1.2f),
                shape = RoundedCornerShape(10.dp),
                color = AdminGold.copy(alpha = 0.15f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Prize Sent",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminGold
                    )
                    Text(
                        text = "₹$totalPrizeDistributed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminGold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by player name, Game UID, level, email, phone...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("admin_candidate_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Match Filter Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = selectedMatchId == 0L,
                    onClick = { selectedMatchId = 0L },
                    label = { Text("All Matches ($totalCandidatesCount)") }
                )
            }
            items(matches, key = { it.id }) { match ->
                val count = registrations.count { it.matchId == match.id }
                FilterChip(
                    selected = selectedMatchId == match.id,
                    onClick = { selectedMatchId = match.id },
                    label = { Text("${match.name} ($count)") }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Status Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(
                "All" to "All ($totalCandidatesCount)",
                "Paid" to "Paid ($paidCandidatesCount)",
                "Prize Sent" to "Prize Sent ($prizeSentCount)",
                "Prize Pending" to "Prize Pending ($prizePendingCount)"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = prizeStatusFilter == key,
                    onClick = { prizeStatusFilter = key },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (key == "Prize Sent") AdminGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedMatchId != 0L) {
            val selectedMatch = matches.find { it.id == selectedMatchId }
            if (selectedMatch != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Broadcast Room ID & Password",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Send Free Fire credentials to all ${filteredRegistrations.size} registered players for this match.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Button(
                            onClick = { showBroadcastDialogForMatch = selectedMatch },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Send to All", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        if (filteredRegistrations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PersonOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No registered candidates found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredRegistrations, key = { it.id }) { reg ->
                    AdminCandidateCard(
                        registration = reg,
                        allAccounts = allAccounts,
                        onTogglePayment = {
                            val newStatus = if (reg.paymentStatus.equals("Paid", ignoreCase = true)) "Pending" else "Paid"
                            viewModel.updateRegistrationPaymentStatus(reg.id, newStatus)
                        },
                        onSendRoomId = {
                            candidateForRoomCredentials = reg
                        },
                        onSendPrize = {
                            candidateForPrize = reg
                        },
                        onQuickSendPrize = { amount ->
                            viewModel.sendCandidatePrizeMoney(
                                registration = reg,
                                amount = amount,
                                positionOrNote = "Match Prize"
                            )
                        }
                    )
                }
            }
        }
    }

    if (candidateForPrize != null) {
        SendCandidatePrizeDialog(
            candidate = candidateForPrize!!,
            onDismiss = { candidateForPrize = null },
            onSendPrize = { amount, positionOrNote ->
                viewModel.sendCandidatePrizeMoney(
                    registration = candidateForPrize!!,
                    amount = amount,
                    positionOrNote = positionOrNote
                ) {
                    candidateForPrize = null
                }
            }
        )
    }

    if (showBroadcastDialogForMatch != null) {
        SendRoomIdDialog(
            match = showBroadcastDialogForMatch!!,
            registeredCandidatesCount = registrations.count { it.matchId == showBroadcastDialogForMatch!!.id },
            onDismiss = { showBroadcastDialogForMatch = null },
            onBroadcast = { roomId, password ->
                viewModel.broadcastRoomCredentials(showBroadcastDialogForMatch!!.id, roomId, password) {
                    showBroadcastDialogForMatch = null
                }
            }
        )
    }

    if (candidateForRoomCredentials != null) {
        val targetMatch = matches.find { it.id == candidateForRoomCredentials!!.matchId }
        val dummyMatch = targetMatch ?: MatchItem(
            id = candidateForRoomCredentials!!.matchId,
            matchNumber = 1,
            name = candidateForRoomCredentials!!.matchTitle,
            gameTitle = "Free Fire",
            entryFee = candidateForRoomCredentials!!.entryFee,
            prizePool = 1000,
            totalPlayers = 1,
            maxPlayers = 48,
            date = "Today",
            time = "Now",
            rankRequirement = "None",
            region = "India",
            status = MatchStatus.OPEN,
            format = "Solo",
            mapName = "Bermuda",
            rules = "Standard",
            description = "",
            prizeDistribution = emptyList(),
            roomId = candidateForRoomCredentials!!.roomId,
            roomPassword = candidateForRoomCredentials!!.roomPassword,
            isJoined = true,
            userGameUid = candidateForRoomCredentials!!.gameUid
        )

        SendRoomIdDialog(
            match = dummyMatch,
            registeredCandidatesCount = 1,
            onDismiss = { candidateForRoomCredentials = null },
            onBroadcast = { roomId, password ->
                viewModel.broadcastRoomCredentials(candidateForRoomCredentials!!.matchId, roomId, password) {
                    candidateForRoomCredentials = null
                }
            }
        )
    }
}

@Composable
fun AdminCandidateCard(
    registration: MatchRegistration,
    onTogglePayment: () -> Unit,
    onSendRoomId: () -> Unit,
    onSendPrize: () -> Unit,
    onQuickSendPrize: (Int) -> Unit = {},
    allAccounts: List<UserAccount> = emptyList()
) {
    val context = LocalContext.current
    val isPaid = registration.paymentStatus.equals("Paid", ignoreCase = true)

    val matchedAccount = allAccounts.find {
        (it.id > 0 && it.id == registration.userAccountId) ||
        (registration.email.isNotBlank() && it.email.equals(registration.email, ignoreCase = true)) ||
        (registration.phone.isNotBlank() && it.phone == registration.phone) ||
        (registration.gameUid.isNotBlank() && it.gameUid == registration.gameUid) ||
        (registration.candidateName.isNotBlank() && it.name.equals(registration.candidateName, ignoreCase = true))
    }

    val accountIdentity = matchedAccount?.let { acc ->
        when {
            acc.email.isNotBlank() && acc.phone.isNotBlank() -> "${acc.email} • ${acc.phone}"
            acc.email.isNotBlank() -> acc.email
            acc.phone.isNotBlank() -> acc.phone
            acc.username.isNotBlank() -> acc.username
            else -> ""
        }
    }?.ifBlank { null } ?: run {
        when {
            registration.email.isNotBlank() && registration.phone.isNotBlank() -> "${registration.email} • ${registration.phone}"
            registration.email.isNotBlank() -> registration.email
            registration.phone.isNotBlank() -> registration.phone
            registration.phoneOrEmail.isNotBlank() -> registration.phoneOrEmail
            registration.applicantUid.isNotBlank() -> registration.applicantUid
            else -> "Not available"
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (registration.prizeSent) AdminGold.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("admin_candidate_card_${registration.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Only Candidate Name, Game UID, and Account Identity used while creating this app account
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        // 1. Name of Candidate
                        Text(
                            text = registration.candidateName.ifBlank { "Candidate" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // 2. Game UID
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .clickable {
                                    if (registration.gameUid.isNotBlank()) {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Game UID", registration.gameUid))
                                        Toast.makeText(context, "Game UID Copied: ${registration.gameUid}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        ) {
                            Icon(
                                Icons.Default.SportsEsports,
                                contentDescription = "Game UID",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Game UID: ${registration.gameUid.ifBlank { "Not provided" }}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (registration.gameUid.isNotBlank()) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy UID",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        // 3. Account Identity used while creating this app account
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .clickable {
                                    if (accountIdentity.isNotBlank() && accountIdentity != "Not available") {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("Account Identity", accountIdentity))
                                        Toast.makeText(context, "Account Identity Copied: $accountIdentity", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = if (accountIdentity.contains("@")) Icons.Default.Email else if (accountIdentity.any { it.isDigit() }) Icons.Default.Phone else Icons.Default.AccountCircle,
                                contentDescription = "Account Identity",
                                tint = AdminSuccess,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Account: $accountIdentity",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (accountIdentity.isNotBlank() && accountIdentity != "Not available") {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy Account Identity",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }

                // Right Column: Payment Status 'PAID' Chip and BELOW IT: Small Enter Column for Prize Amount Enter
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Payment Status: 'PAID' / 'PENDING'
                    Surface(
                        color = if (isPaid) AdminSuccess.copy(alpha = 0.15f) else AdminAlert.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { onTogglePayment() }.testTag("candidate_payment_status_${registration.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.Pending,
                                contentDescription = null,
                                tint = if (isPaid) AdminSuccess else AdminAlert,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isPaid) "PAID" else "PENDING",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isPaid) AdminSuccess else AdminAlert
                            )
                        }
                    }

                    // BELOW THE PAID: Small Enter Column for Prize Amount Enter
                    var quickPrizeAmount by remember(registration.id, registration.prizeWon) {
                        mutableStateOf(if (registration.prizeWon > 0) registration.prizeWon.toString() else "")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedTextField(
                            value = quickPrizeAmount,
                            onValueChange = { quickPrizeAmount = it.filter { ch -> ch.isDigit() }.take(6) },
                            placeholder = {
                                Text(
                                    "Prize ₹",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            },
                            leadingIcon = {
                                Text(
                                    text = "₹",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = AdminGold,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AdminGold,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .width(96.dp)
                                .height(38.dp)
                                .testTag("quick_prize_input_${registration.id}")
                        )

                        Spacer(Modifier.width(4.dp))

                        IconButton(
                            onClick = {
                                val amount = quickPrizeAmount.toIntOrNull() ?: 500
                                onQuickSendPrize(amount)
                                Toast.makeText(context, "₹$amount Prize Money sent to ${registration.candidateName}!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .background(AdminGold, shape = RoundedCornerShape(8.dp))
                                .testTag("quick_send_prize_btn_${registration.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send Prize",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (registration.prizeSent) {
                        Surface(
                            color = AdminGold.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Sent: ₹${registration.prizeWon} ✓",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = AdminGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Prize Money Status Banner
            if (registration.prizeSent) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = AdminGold.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AdminGold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = AdminGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Prize Sent: ₹${registration.prizeWon} (${registration.prizePosition.ifBlank { "Winner" }})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = AdminGold
                            )
                        }
                        Text(
                            text = "CREDITED ✓",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = AdminSuccess
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Room Credentials Status Row
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (registration.roomId.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = AdminSuccess, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Room: ${registration.roomId} | Pass: ${registration.roomPassword}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AdminSuccess,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = "Room credentials pending",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(
                        onClick = onTogglePayment,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(
                            if (isPaid) "Mark Pending" else "Mark Paid",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons: Send Prize Money & Send Room ID
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Send Prize Money Feature Button
                Button(
                    onClick = onSendPrize,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (registration.prizeSent) AdminGold.copy(alpha = 0.85f) else AdminGold
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1.3f).height(38.dp).testTag("send_prize_money_button_${registration.id}")
                ) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (registration.prizeSent) "Send Again (₹)" else "Send Prize Money",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                // Send Room Credentials Button
                OutlinedButton(
                    onClick = onSendRoomId,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(38.dp).testTag("send_room_credentials_button_${registration.id}")
                ) {
                    Icon(
                        Icons.Default.VpnKey,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Send Room", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun SendCandidatePrizeDialog(
    candidate: MatchRegistration,
    onDismiss: () -> Unit,
    onSendPrize: (amount: Int, positionOrNote: String) -> Unit
) {
    var amountInput by remember { mutableStateOf("100") }
    var selectedPosition by remember { mutableStateOf("1st Place Winner 🥇") }
    var noteInput by remember { mutableStateOf("Match Prize Payout") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val presetAmounts = listOf(50, 100, 200, 500, 1000)
    val positionOptions = listOf(
        "1st Place Winner 🥇",
        "2nd Place 🥈",
        "3rd Place 🥉",
        "Top Fragger / MVP 🎯",
        "Participation Reward 🎖️"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = AdminGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Send Prize Money",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Target Candidate Info Summary
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = candidate.candidateName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Level ${candidate.level}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Game UID: ${candidate.gameUid}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (candidate.email.isNotBlank()) {
                            Text(
                                text = "Email: ${candidate.email}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (candidate.phone.isNotBlank()) {
                            Text(
                                text = "Phone: ${candidate.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (candidate.email.isBlank() && candidate.phone.isBlank() && candidate.phoneOrEmail.isNotBlank()) {
                            Text(
                                text = "Contact: ${candidate.phoneOrEmail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Match: ${candidate.matchTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Prize Amount Selection
                Text(
                    text = "Select Prize Amount (₹):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presetAmounts) { amt ->
                        FilterChip(
                            selected = amountInput == amt.toString(),
                            onClick = {
                                amountInput = amt.toString()
                                errorMessage = null
                            },
                            label = { Text("₹$amt") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminGold.copy(alpha = 0.25f)
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it.filter { ch -> ch.isDigit() }
                        errorMessage = null
                    },
                    label = { Text("Prize Amount (₹)") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                        else Text("Amount will be directly credited to player's wallet balance")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("prize_amount_input")
                )

                // Winning Position
                Text(
                    text = "Winning Position / Category:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    positionOptions.forEach { opt ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedPosition == opt) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.dp,
                                if (selectedPosition == opt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPosition = opt }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedPosition == opt,
                                    onClick = { selectedPosition = opt }
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (selectedPosition == opt) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                // Custom Note
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Remarks / Transaction Note") },
                    placeholder = { Text("e.g. Free Fire Bermuda Solo Match Prize") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("prize_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountInput.toIntOrNull() ?: 0
                    if (amt <= 0) {
                        errorMessage = "Please enter a valid amount greater than 0"
                        return@Button
                    }
                    onSendPrize(amt, selectedPosition)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminGold),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_send_prize_button")
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Credit ₹${amountInput.ifBlank { "0" }} to Wallet",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// -------------------------------------------------------------
// TAB 2: CUSTOM ROOMS & PAYOUTS MANAGEMENT
// -------------------------------------------------------------
@Composable
fun AdminCustomRoomsTab(
    applications: List<CustomProfileApplication>,
    viewModel: TournamentViewModel
) {
    var roomFilter by remember { mutableStateOf("All") }
    var selectedAppForPayout by remember { mutableStateOf<CustomProfileApplication?>(null) }
    var selectedAppForRefund by remember { mutableStateOf<CustomProfileApplication?>(null) }
    var selectedScreenshotForPreview by remember { mutableStateOf<String?>(null) }

    val filteredApps = remember(applications, roomFilter) {
        when (roomFilter) {
            "Results" -> applications.filter { it.isResultSubmitted }
            "Reported" -> applications.filter { it.isReported }
            "Payouts" -> applications.filter { it.winningAmountSent }
            "Pending Review" -> applications.filter { it.isResultSubmitted && !it.winningAmountSent }
            else -> applications
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Pending Review", "Results", "Reported", "Payouts")) { filter ->
                    FilterChip(
                        selected = roomFilter == filter,
                        onClick = { roomFilter = filter },
                        label = { Text(filter) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No custom profile rooms match this filter",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredApps, key = { it.id }) { app ->
                    AdminCustomRoomCard(
                        application = app,
                        onPreviewScreenshot = { selectedScreenshotForPreview = it },
                        onSendWinningAmount = { selectedAppForPayout = app },
                        onRefund = { selectedAppForRefund = app },
                        onDismissReport = {
                            viewModel.submitMatchReport(app.id, "", "", "")
                        }
                    )
                }
            }
        }
    }

    if (selectedAppForPayout != null) {
        SendWinningAmountDialog(
            application = selectedAppForPayout!!,
            onDismiss = { selectedAppForPayout = null },
            onSend = { winnerUid, amount ->
                viewModel.sendCustomRoomWinningAmount(selectedAppForPayout!!, winnerUid, amount) {
                    selectedAppForPayout = null
                }
            }
        )
    }

    if (selectedAppForRefund != null) {
        AdminRefundDialog(
            application = selectedAppForRefund!!,
            onDismiss = { selectedAppForRefund = null },
            onRefund = { targetUid, amount, reason ->
                viewModel.refundCustomRoomEntryFee(selectedAppForRefund!!, targetUid, amount, reason) {
                    selectedAppForRefund = null
                }
            }
        )
    }

    if (selectedScreenshotForPreview != null) {
        AlertDialog(
            onDismissRequest = { selectedScreenshotForPreview = null },
            title = { Text("Result / Report Proof Preview", fontWeight = FontWeight.Bold) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                ) {
                    AsyncImage(
                        model = selectedScreenshotForPreview,
                        contentDescription = "Full Proof Screenshot",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            },
            confirmButton = {
                Button(onClick = { selectedScreenshotForPreview = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun AdminCustomRoomCard(
    application: CustomProfileApplication,
    onPreviewScreenshot: (String) -> Unit,
    onSendWinningAmount: () -> Unit,
    onRefund: () -> Unit,
    onDismissReport: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val resultPhoto = application.resultScreenshot.ifBlank { application.candidateResultScreenshot.ifBlank { application.hostResultScreenshot } }
    val reportMedia = application.reportMediaUrl
    val isReportVideo = reportMedia.isNotBlank() && (
        reportMedia.endsWith(".mp4", ignoreCase = true) ||
        reportMedia.endsWith(".mkv", ignoreCase = true) ||
        reportMedia.endsWith(".mov", ignoreCase = true) ||
        reportMedia.endsWith(".3gp", ignoreCase = true) ||
        reportMedia.contains("video", ignoreCase = true)
    )
    val winnerName = application.winnerName.ifBlank { application.candidateWinnerName.ifBlank { application.hostWinnerName.ifBlank { application.candidateName } } }
    val winnerUid = application.winnerUid.ifBlank { application.candidateWinnerUid.ifBlank { application.hostWinnerUid.ifBlank { application.uid } } }
    val singleEntry = application.payout.replace("[^0-9]".toRegex(), "").toIntOrNull() ?: 45
    val totalPrizePayout = singleEntry * 2
    val payoutStr = totalPrizePayout.toString()
    val entryFeeStr = singleEntry.toString()

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (application.isReported) 1.5.dp else 1.dp,
            color = if (application.isReported) AdminAlert.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("admin_custom_room_card_${application.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Room Name, Host Details & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = application.profileName.ifBlank { "Custom Room Match" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val hostName = application.hostActualName.ifBlank { "Host" }
                    val hostContact = application.hostPhone.ifBlank { application.hostEmail }
                    val hostGameUid = application.hostGameUid.ifBlank { application.uid }
                    Text(
                        text = "Host: $hostName" + 
                            (if (hostContact.isNotBlank()) " | Phone: $hostContact" else "") + 
                            (if (hostGameUid.isNotBlank()) " | UID: $hostGameUid" else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = when {
                        application.winningAmountSent -> AdminSuccess.copy(alpha = 0.15f)
                        application.status.startsWith("Refunded", ignoreCase = true) -> AdminOrange.copy(alpha = 0.15f)
                        application.isReported -> AdminAlert.copy(alpha = 0.15f)
                        application.isResultSubmitted -> AdminGold.copy(alpha = 0.2f)
                        application.status == "Paid" -> AdminPrimary.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = when {
                            application.winningAmountSent -> "PRIZE PAID ✓"
                            application.status.startsWith("Refunded", ignoreCase = true) -> "REFUNDED"
                            application.isReported -> "REPORTED ⚠️"
                            application.isResultSubmitted -> "RESULT READY"
                            else -> application.status.uppercase()
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            application.winningAmountSent -> AdminSuccess
                            application.status.startsWith("Refunded", ignoreCase = true) -> AdminOrange
                            application.isReported -> AdminAlert
                            application.isResultSubmitted -> AdminGold
                            application.status == "Paid" -> AdminPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Player Candidate Details
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Candidate Player", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${application.candidateName} (UID: ${application.uid})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Entry Fee: ₹$entryFeeStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Prize Payout / Level", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "₹$payoutStr (₹$entryFeeStr + ₹$entryFeeStr)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminGold
                        )
                        Text(
                            text = "Lv. ${application.level}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // -------------------------------------------------------------
            // SEPARATE SECTION 1: MATCH RESULT INFO (WITH PHOTO PROOF)
            // -------------------------------------------------------------
            if (application.isResultSubmitted || resultPhoto.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = AdminGold.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, AdminGold.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_match_result_section_${application.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AdminGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Match Result Info (Photo Proof)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminGold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = AdminGold.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "By " + (if (application.resultSubmittedBy.isNotBlank()) application.resultSubmittedBy else "Candidate"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = AdminGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Declared Winner: ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$winnerName (UID: $winnerUid)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Winner UID", winnerUid))
                                    Toast.makeText(context, "Winner UID copied: $winnerUid", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy UID", modifier = Modifier.size(14.dp), tint = AdminGold)
                            }
                        }

                        if (resultPhoto.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "📸 Match Result Screenshot Proof:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .clickable { onPreviewScreenshot(resultPhoto) }
                            ) {
                                AsyncImage(
                                    model = resultPhoto,
                                    contentDescription = "Match Result Screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Black.copy(alpha = 0.75f),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        Text("Tap to Zoom Photo", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // SEPARATE SECTION 2: DISPUTE & REPORT INFO (WITH PHOTO & VIDEO)
            // -------------------------------------------------------------
            if (application.isReported || application.reportReason.isNotBlank() || application.reportDescription.isNotBlank() || reportMedia.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = AdminAlert.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, AdminAlert.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_report_section_${application.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AdminAlert, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Dispute & Report Info (Photo & Video)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminAlert
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = AdminAlert.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "DISPUTE FILED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = AdminAlert,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (application.reportReason.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AdminAlert.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Reason: ${application.reportReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AdminAlert,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        if (application.reportDescription.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Description: ${application.reportDescription}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Video or Photo Evidence for Report
                        if (reportMedia.isNotBlank() && reportMedia != resultPhoto) {
                            Spacer(modifier = Modifier.height(8.dp))
                            if (isReportVideo) {
                                Text(
                                    text = "🎥 Report Video Evidence Proof:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, AdminPrimary.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { openMediaInSystem(context, reportMedia, true) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircle,
                                            contentDescription = "Play Video",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "🎬 Watch Dispute Evidence Video",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Tap to open and play video evidence",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.LightGray
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "📸 Report Photo Evidence Proof (Click to zoom):",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .clickable { onPreviewScreenshot(reportMedia) }
                                ) {
                                    AsyncImage(
                                        model = reportMedia,
                                        contentDescription = "Report Proof Photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.Black.copy(alpha = 0.75f),
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            Text("Tap to Zoom Photo", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // SEPARATE SECTION 3: IN THE LAST -> GIVE OPTION REFUND & PAY PRIZE FULLY
            // -------------------------------------------------------------
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Settlement & Action Options:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (application.winningAmountSent) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AdminSuccess.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AdminSuccess, modifier = Modifier.size(18.dp))
                        Text(
                            text = "✅ Prize of ₹$payoutStr Fully Paid to Winner (UID: ${application.winningAmountSentTo.ifBlank { winnerUid }})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = AdminSuccess
                        )
                    }
                }
            } else if (application.status.startsWith("Refunded", ignoreCase = true)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AdminOrange.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = AdminOrange, modifier = Modifier.size(18.dp))
                        Text(
                            text = "🔄 Entry Fee Refund Processed for this Match (${application.status})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = AdminOrange
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Option 1: Pay Prize Fully to Winner
                    Button(
                        onClick = onSendWinningAmount,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminSuccess),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_pay_prize_fully_button_${application.id}")
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pay Prize Fully (₹$payoutStr) to Winner", fontWeight = FontWeight.Bold)
                    }

                    // Option 2: Refund Entry Fee to Player
                    Button(
                        onClick = onRefund,
                        colors = ButtonDefaults.buttonColors(containerColor = AdminOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_refund_button_${application.id}")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refund Entry Fee (₹$entryFeeStr)", fontWeight = FontWeight.Bold)
                    }

                    if (application.isReported) {
                        OutlinedButton(
                            onClick = onDismissReport,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_dismiss_report_button_${application.id}")
                        ) {
                            Text("Dismiss Report / Mark Resolved", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 3: REGISTERED USERS LIST
// -------------------------------------------------------------
@Composable
fun AdminUsersTab(
    users: List<Map<String, Any>>,
    viewModel: TournamentViewModel
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Registered Players & Users (${users.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (users.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(users) { userMap ->
                    AdminUserCard(userMap)
                }
            }
        }
    }
}

@Composable
fun AdminUserCard(userMap: Map<String, Any>) {
    val email = userMap["email"] as? String ?: "No Email"
    val name = userMap["fullName"] as? String ?: userMap["name"] as? String ?: "Unknown User"

    val createdAtTimestamp = userMap["createdAt"] as? Timestamp
    val createdAtStr = if (createdAtTimestamp != null) {
        val date = createdAtTimestamp.toDate()
        SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(date)
    } else {
        "Recent"
    }

    val walletBalance = (userMap["walletBalance"] as? Number)?.toLong() ?: 0L
    val matchesJoined = (userMap["matchesJoined"] as? Number)?.toLong() ?: 0L
    val gameUid = userMap["gameUid"] as? String ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    color = AdminSuccess.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "₹$walletBalance",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminSuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (gameUid.isNotBlank()) {
                    Text(text = "Game UID: $gameUid", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(text = "Joined: $createdAtStr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(text = "Matches Joined: $matchesJoined", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

// -------------------------------------------------------------
// DIALOGS
// -------------------------------------------------------------

@Composable
fun CreateOrEditMatchDialog(
    existingMatch: MatchItem?,
    defaultCategory: String = "Daily",
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        game: String,
        category: String,
        entryFee: Int,
        prizePool: Int,
        maxPlayers: Int,
        date: String,
        time: String,
        format: String,
        map: String,
        rules: String,
        perKill: Int,
        bannerImageUrl: String
    ) -> Unit
) {
    val isEdit = existingMatch != null

    val currentDayKey = com.example.data.model.MatchScheduleUtils.getCurrentDayKey()
    val dateOptions = remember(currentDayKey) {
        com.example.data.model.MatchScheduleUtils.getUpcomingDateOptions(12)
    }
    val timeOptions = remember {
        listOf(
            "10:00 AM", "11:00 AM", "12:00 PM", "1:00 PM", "2:00 PM",
            "3:00 PM", "4:00 PM", "5:00 PM", "6:00 PM", "7:00 PM",
            "8:00 PM", "9:00 PM", "10:00 PM", "10:30 PM", "11:00 PM", "11:30 PM"
        )
    }

    var dateExpanded by remember { mutableStateOf(false) }
    var timeExpanded by remember { mutableStateOf(false) }
    var formatExpanded by remember { mutableStateOf(false) }
    val formatOptions = remember { listOf("Solo", "Duo") }

    var category by remember { mutableStateOf(if (existingMatch?.name?.contains("Weekly", ignoreCase = true) == true) "Weekly" else if (existingMatch != null) "Daily" else defaultCategory) }
    var matchName by remember { mutableStateOf(existingMatch?.name?.replace("Daily ", "")?.replace("Weekly ", "") ?: "Clash Squad Blitz") }
    var gameTitle by remember { mutableStateOf(existingMatch?.gameTitle ?: "Free Fire MAX") }
    var entryFeeStr by remember { mutableStateOf(existingMatch?.entryFee?.toString() ?: "30") }
    var prizePoolStr by remember { mutableStateOf(existingMatch?.prizePool?.toString() ?: "1000") }
    var perKillStr by remember { mutableStateOf(existingMatch?.perKill?.takeIf { it > 0 }?.toString() ?: "15") }
    var maxPlayersStr by remember { mutableStateOf(existingMatch?.maxPlayers?.toString() ?: "48") }
    var dateStr by remember {
        mutableStateOf(
            if (existingMatch?.date?.isNotBlank() == true) {
                com.example.data.model.formatMatchDisplayDate(existingMatch.date).ifBlank { existingMatch.date.trim() }
            } else dateOptions.first()
        )
    }
    var timeStr by remember { mutableStateOf(existingMatch?.time ?: "08:00 PM") }
    var formatStr by remember {
        mutableStateOf(
            when (existingMatch?.format?.trim()?.lowercase()) {
                "duo" -> "Duo"
                else -> "Solo"
            }
        )
    }
    var mapStr by remember { mutableStateOf(existingMatch?.mapName ?: "Bermuda") }
    var rulesStr by remember { mutableStateOf(existingMatch?.rules ?: "No Emotes, No Grenades, Classic Battle Royale rules apply.") }
    var bannerUriStr by remember { mutableStateOf(existingMatch?.bannerImageUrl ?: "") }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val safeDismiss = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onDismiss()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            bannerUriStr = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = safeDismiss,
        title = {
            Text(
                text = if (isEdit) "Edit Tournament Match" else "Create Tournament Match",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Match Type", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Daily", "Weekly").forEach { cat ->
                        val isSelected = category == cat
                        Button(
                            onClick = { category = cat },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("$cat Match")
                        }
                    }
                }

                // Match Profile Banner Upload
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Match Profile Banner",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (bannerUriStr.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = bannerUriStr,
                                contentDescription = "Match Banner Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { bannerUriStr = "" },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove Banner",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_upload_banner_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (bannerUriStr.isBlank()) Icons.Default.AddPhotoAlternate else Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (bannerUriStr.isBlank()) "Upload Match Banner" else "Change Banner Image")
                    }
                }

                OutlinedTextField(
                    value = matchName,
                    onValueChange = { matchName = it },
                    label = { Text("Match Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_match_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryFeeStr,
                        onValueChange = { entryFeeStr = it },
                        label = { Text("Entry Fee (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_entry_fee_input")
                    )
                    OutlinedTextField(
                        value = prizePoolStr,
                        onValueChange = { prizePoolStr = it },
                        label = { Text("Prize Pool (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_prize_pool_input")
                    )
                }

                // Per Kill input: Strictly ONLY for Daily Matches
                if (category == "Daily") {
                    OutlinedTextField(
                        value = perKillStr,
                        onValueChange = { perKillStr = it },
                        label = { Text("Per Kill Bounty (₹) - Daily Only") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_per_kill_input")
                    )
                }

                // Format Selection: In-layout selector (Solo / Duo)
                InlineDropdownSelector(
                    value = formatStr,
                    label = "MATCH FORMAT",
                    placeholder = "Select Solo or Duo",
                    expanded = formatExpanded,
                    onExpandedChange = {
                        formatExpanded = it
                        if (it) {
                            dateExpanded = false
                            timeExpanded = false
                        }
                    },
                    options = formatOptions,
                    onSelect = { formatStr = it },
                    fieldTestTag = "admin_format_select",
                    optionTestTagPrefix = "admin_format_option_",
                    leadingIconForOption = { option ->
                        if (option == "Solo") Icons.Default.Person else Icons.Default.Group
                    }
                )

                OutlinedTextField(
                    value = maxPlayersStr,
                    onValueChange = { maxPlayersStr = it },
                    label = { Text("Max Players") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_max_players_input")
                )

                // Match Schedule: Date & Time Vertical Column Selectors
                InlineDropdownSelector(
                    value = dateStr,
                    label = "DATE",
                    expanded = dateExpanded,
                    onExpandedChange = {
                        dateExpanded = it
                        if (it) {
                            timeExpanded = false
                            formatExpanded = false
                        }
                    },
                    options = dateOptions,
                    onSelect = { dateStr = it },
                    fieldTestTag = "admin_date_select"
                )
                InlineDropdownSelector(
                    value = timeStr,
                    label = "TIME",
                    expanded = timeExpanded,
                    onExpandedChange = {
                        timeExpanded = it
                        if (it) {
                            dateExpanded = false
                            formatExpanded = false
                        }
                    },
                    options = timeOptions,
                    onSelect = { timeStr = it },
                    fieldTestTag = "admin_time_select"
                )

                // Schedule Filter Preview (Shows user exactly where the match will be visible)
                val isTodaySchedule = com.example.data.model.MatchScheduleUtils.isMatchDateToday(dateStr)
                val isUpcomingSchedule = com.example.data.model.MatchScheduleUtils.isMatchDateTomorrowOrFuture(dateStr)
                Surface(
                    color = if (isTodaySchedule) AdminSuccess.copy(alpha = 0.12f) else AdminPrimary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isTodaySchedule) AdminSuccess.copy(alpha = 0.3f) else AdminPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isTodaySchedule) Icons.Default.PlayCircle else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (isTodaySchedule) AdminSuccess else AdminPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTodaySchedule) "Visible in: 'All' and 'Ongoing' filters (moves to 'Completed' when match time passes)"
                                   else if (isUpcomingSchedule) "Visible in: 'All' and 'Upcoming' filters"
                                   else "Visible in: 'All' filter",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = if (isTodaySchedule) AdminSuccess else AdminPrimary
                        )
                    }
                }

                OutlinedTextField(
                    value = mapStr,
                    onValueChange = { mapStr = it },
                    label = { Text("Map Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = rulesStr,
                    onValueChange = { rulesStr = it },
                    label = { Text("Rules & Guidelines") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    val fee = entryFeeStr.toIntOrNull() ?: 0
                    val prize = prizePoolStr.toIntOrNull() ?: 0
                    val maxP = maxPlayersStr.toIntOrNull() ?: 48
                    val pKill = if (category == "Daily") (perKillStr.toIntOrNull() ?: 0) else 0
                    onSave(matchName, gameTitle, category, fee, prize, maxP, dateStr, timeStr, formatStr, mapStr, rulesStr, pKill, bannerUriStr)
                },
                enabled = matchName.isNotBlank()
            ) {
                Text(if (isEdit) "Update Match" else "Create Match")
            }
        },
        dismissButton = {
            TextButton(onClick = safeDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SendRoomIdDialog(
    match: MatchItem,
    registeredCandidatesCount: Int,
    onDismiss: () -> Unit,
    onBroadcast: (roomId: String, password: String) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val safeDismiss = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onDismiss()
    }

    var roomId by remember { mutableStateOf(match.roomId) }
    var password by remember { mutableStateOf(match.roomPassword) }

    AlertDialog(
        onDismissRequest = safeDismiss,
        title = {
            Text("Send Room ID & Password", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = match.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sending credentials to $registeredCandidatesCount registered candidate(s).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = roomId,
                    onValueChange = { roomId = it },
                    label = { Text("Custom Room ID") },
                    placeholder = { Text("e.g. 5829104") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_room_id_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Room Password") },
                    placeholder = { Text("e.g. 1234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_room_password_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onBroadcast(roomId, password)
                },
                enabled = roomId.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AdminSuccess),
                modifier = Modifier.testTag("admin_broadcast_room_confirm")
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Broadcast to All")
            }
        },
        dismissButton = {
            TextButton(onClick = safeDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SendWinningAmountDialog(
    application: CustomProfileApplication,
    onDismiss: () -> Unit,
    onSend: (winnerUid: String, amount: Int) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val safeDismiss = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onDismiss()
    }

    val initialWinnerUid = application.winnerUid.ifBlank { application.candidateWinnerUid.ifBlank { application.hostWinnerUid.ifBlank { application.uid } } }
    val singleEntry = application.payout.replace("[^0-9]".toRegex(), "").toIntOrNull() ?: 45
    val totalPrizePayout = singleEntry * 2
    val initialAmount = totalPrizePayout.toString()

    var winnerUid by remember { mutableStateOf(initialWinnerUid) }
    var winnerName by remember { mutableStateOf(application.winnerName.ifBlank { application.candidateWinnerName.ifBlank { application.hostWinnerName.ifBlank { application.candidateName } } }) }
    var amountStr by remember { mutableStateOf(initialAmount) }

    AlertDialog(
        onDismissRequest = safeDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AdminGold, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pay Prize Fully to Winner", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = AdminGold.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Room: ${application.profileName.ifBlank { "Custom Room Match" }}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AdminGold
                        )
                        Text(
                            text = "Full Prize Payout: ₹$totalPrizePayout (Sum of both entry payouts: ₹$singleEntry + ₹$singleEntry = ₹$totalPrizePayout)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = AdminGold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Disburse full winning prize to verified winner's in-app wallet balance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = winnerName,
                    onValueChange = { winnerName = it },
                    label = { Text("Winner Player Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = winnerUid,
                    onValueChange = { winnerUid = it },
                    label = { Text("Winner Game UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_winner_uid_input")
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Full Prize Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_winning_amount_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    val amount = amountStr.toIntOrNull() ?: 0
                    onSend(winnerUid.trim(), amount)
                },
                enabled = winnerUid.isNotBlank() && (amountStr.toIntOrNull() ?: 0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = AdminSuccess),
                modifier = Modifier.testTag("admin_confirm_send_winning_amount")
            ) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm & Pay Prize Fully (₹$amountStr)")
            }
        },
        dismissButton = {
            TextButton(onClick = safeDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminRefundDialog(
    application: CustomProfileApplication,
    onDismiss: () -> Unit,
    onRefund: (targetUid: String, amount: Int, reason: String) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val safeDismiss = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onDismiss()
    }

    val singleEntry = application.payout.replace("[^0-9]".toRegex(), "").toIntOrNull() ?: 45
    val defaultAmount = singleEntry.toString()
    var targetUid by remember { mutableStateOf(application.uid) }
    var amountStr by remember { mutableStateOf(defaultAmount) }
    var refundReason by remember { mutableStateOf(if (application.isReported) "Dispute Approved - Entry Fee Refund" else "Match Entry Fee Refund") }

    AlertDialog(
        onDismissRequest = safeDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = AdminOrange, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("Process Entry Fee Refund", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = AdminOrange.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Refund to Candidate: ${application.candidateName} (₹$singleEntry)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AdminOrange
                        )
                        Text(
                            text = "Refund entry fee (₹$singleEntry) directly to player wallet balance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = targetUid,
                    onValueChange = { targetUid = it },
                    label = { Text("Player Free Fire UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_refund_uid_input")
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Refund Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_refund_amount_input")
                )

                OutlinedTextField(
                    value = refundReason,
                    onValueChange = { refundReason = it },
                    label = { Text("Refund Reason / Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_refund_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    val amount = amountStr.toIntOrNull() ?: 0
                    onRefund(targetUid.trim(), amount, refundReason.trim())
                },
                enabled = targetUid.isNotBlank() && (amountStr.toIntOrNull() ?: 0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = AdminOrange),
                modifier = Modifier.testTag("admin_confirm_refund_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm & Refund (₹$amountStr)")
            }
        },
        dismissButton = {
            TextButton(onClick = safeDismiss) { Text("Cancel") }
        }
    )
}
