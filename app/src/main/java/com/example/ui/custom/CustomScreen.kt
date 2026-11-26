package com.example.ui.custom
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.LocalConfiguration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Public
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.OutlinedTextField
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.auth.FirebaseAuth
import com.example.data.model.CustomTournament
import com.example.data.model.CustomProfile
import com.example.data.model.CustomProfileApplication
import com.example.data.model.formatMatchDisplayDate
import com.example.ui.components.AppHeader
import com.example.ui.components.AppSearchBar
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.RuleHighlightRedDark
import com.example.ui.theme.RuleHighlightRedLight
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TrophyGold
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import com.example.data.model.MatchScheduleUtils
import com.example.data.model.isAcceptedByHost
import com.example.data.model.isHostedBy
import com.example.ui.viewmodel.TournamentViewModel
import com.example.worker.NotificationManagerHelper

fun isProfileExpired(
  day: String,
  time: String,
  nowMillis: Long = System.currentTimeMillis()
): Boolean {
  return MatchScheduleUtils.isCustomProfileExpired(day, time, nowMillis)
}

@Composable
fun CustomScreen(
  viewModel: TournamentViewModel,
  onProfileClick: () -> Unit,
  onWalletClick: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val customTournaments by viewModel.filteredCustomTournaments.collectAsStateWithLifecycle()
  val firestoreProfiles by viewModel.firestoreCustomProfiles.collectAsStateWithLifecycle()
  val searchQuery by viewModel.customSearchQuery.collectAsStateWithLifecycle()
  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val myAppliedCustomProfiles by viewModel.myAppliedCustomProfiles.collectAsStateWithLifecycle()
  val myCustomProfileApplications by viewModel.myCustomProfileApplications.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val allAdminApps by viewModel.allCustomProfileApplicationsForAdmin.collectAsStateWithLifecycle()
  val authStatus by viewModel.authStatus.collectAsStateWithLifecycle()
  val activeAccount = (authStatus as? com.example.data.model.AuthStatus.LoggedIn)?.account
  val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()

  var showCreateDialog by remember { mutableStateOf(false) }
  var profileToDelete by remember { mutableStateOf<CustomProfile?>(null) }
  var profileToEdit by remember { mutableStateOf<CustomProfile?>(null) }
  var profileToSubmit by remember { mutableStateOf<CustomProfile?>(null) }
  var profileToJoin by remember { mutableStateOf<CustomProfile?>(null) }
  var selectedRoomForCandidates by remember { mutableStateOf<CustomProfile?>(null) }
  var selectedRoomForSendingCredentials by remember { mutableStateOf<CustomProfile?>(null) }
  var profileToShowDetails by remember { mutableStateOf<CustomProfile?>(null) }
  var expiredProfileToManage by remember { mutableStateOf<CustomProfile?>(null) }
  var adminInspectionCandidatesProfile by remember { mutableStateOf<CustomProfile?>(null) }
  var adminInspectionResultsProfile by remember { mutableStateOf<CustomProfile?>(null) }
  var showAdminDashboard by remember { mutableStateOf(false) }
  var appForCandidateChat by remember { mutableStateOf<CustomProfileApplication?>(null) }
  val activeChatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
  
  var selectedFreeFireFilter by remember { mutableStateOf("Custom") }
  var myRoomSelectedTab by remember { androidx.compose.runtime.mutableIntStateOf(0) }
  
  val currentAuthUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
  val context = androidx.compose.ui.platform.LocalContext.current

  var currentTimeMillis by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
  androidx.compose.runtime.LaunchedEffect(Unit) {
    while (true) {
      kotlinx.coroutines.delay(15_000L)
      currentTimeMillis = System.currentTimeMillis()
    }
  }

  fun isProfileHost(profile: CustomProfile): Boolean {
    return profile.isHostedBy(currentAuthUid, activeAccount, userProfile)
  }

  val myExpiredProfiles = remember(firestoreProfiles, currentAuthUid, userProfile, activeAccount, currentTimeMillis) {
    firestoreProfiles.filter { profile ->
      !profile.id.startsWith("demo_") && !profile.id.startsWith("sample_") && !profile.id.startsWith("fake_") && !profile.id.startsWith("room_") &&
      isProfileHost(profile) &&
      isProfileExpired(profile.day, profile.time, currentTimeMillis)
    }
  }

  val filteredProfiles = remember(firestoreProfiles, searchQuery, selectedFreeFireFilter, currentAuthUid, userProfile, activeAccount, myRoomSelectedTab, isAdmin, currentTimeMillis) {
    var result = firestoreProfiles.filter { 
      !it.id.startsWith("demo_") && !it.id.startsWith("sample_") && !it.id.startsWith("fake_") && !it.id.startsWith("room_")
    }
    
    if (searchQuery.isNotBlank()) {
      result = result.filter { 
         it.name.contains(searchQuery, ignoreCase = true) || 
         it.uid.contains(searchQuery, ignoreCase = true) 
      }
    }
    
    when (selectedFreeFireFilter) {
       "Custom" -> result = result.filter {
         (it.category.isBlank() || it.category.equals("Custom", ignoreCase = true)) &&
         !isProfileExpired(it.day, it.time, currentTimeMillis)
       }
       "Skill Zone" -> result = result.filter {
         it.category.equals("Skill Zone", ignoreCase = true) &&
         !isProfileExpired(it.day, it.time, currentTimeMillis)
       }
       "My Room" -> {
           result = result.filter { isProfileHost(it) }
           when (myRoomSelectedTab) {
               1 -> result = result.filter { it.category.isBlank() || it.category.equals("Custom", ignoreCase = true) }
               2 -> result = result.filter { it.category.equals("Skill Zone", ignoreCase = true) }
               else -> { /* 0 = All rooms hosted by user */ }
           }
       }
    }
    
    result
  }

  var dismissedExpiredAlertKeys by remember { mutableStateOf(setOf<String>()) }

  androidx.compose.runtime.LaunchedEffect(myExpiredProfiles, showCreateDialog, dismissedExpiredAlertKeys) {
    myExpiredProfiles.forEach { profile ->
      val key = "expired_room_${profile.id}_${profile.day}_${profile.time}"
      NotificationManagerHelper.showImmediateNotificationOnce(
        context = context,
        key = key,
        title = "Room Schedule Completed: ${profile.name}",
        message = "Your custom room '${profile.name}' (${formatMatchDisplayDate(profile.day).ifBlank { profile.day }} at ${profile.time}) has expired and is hidden from the Custom filter. Edit date & time to republish, or delete it."
      )
    }

    if (expiredProfileToManage == null && !showCreateDialog && profileToEdit == null) {
      val nextExpired = myExpiredProfiles.firstOrNull { profile ->
        "${profile.id}_${profile.day}_${profile.time}" !in dismissedExpiredAlertKeys
      }
      if (nextExpired != null) {
        expiredProfileToManage = nextExpired
      }
    }
  }

  androidx.compose.runtime.LaunchedEffect(Unit) {
    viewModel.fetchCustomProfiles()
  }

  androidx.compose.runtime.LaunchedEffect(isAdmin) {
    if (isAdmin) {
      viewModel.fetchAllCustomProfileApplicationsForAdmin()
    }
  }

  Scaffold(
    floatingActionButton = {
      Box(
        modifier = Modifier
          .padding(bottom = 60.dp)
          .size(56.dp)
          .clip(CircleShape)
          .background(
            Brush.linearGradient(
              listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
            )
          )
          .clickable { showCreateDialog = true }
          .testTag("custom_tab_fab_add"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Create Custom Profile",
          tint = Color.White,
          modifier = Modifier.size(28.dp)
        )
      }
    },
    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
  ) { innerPadding ->
    Column(
      modifier = modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .displayCutoutPadding()
        .background(MaterialTheme.colorScheme.background)
    ) {
      // Top section matching Sketch: CUSTOM TAB Title
      AppHeader(
        title = "Custom Rooms",
        subtitle = "Community hosted custom rooms & profiles",
        walletBalance = userProfile.walletBalance,
        onProfileClick = onProfileClick,
        onWalletClick = onWalletClick
      )

      // Admin Mode Banner for Admin User (RdLDfdXOeEazslnOpYWQLNpmKag1)
      if (isAdmin) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { showAdminDashboard = true },
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.AdminPanelSettings,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "ADMIN PANEL CONTROL",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                  color = MaterialTheme.colorScheme.primary
                )
                Text(
                  text = "Admin: RdLDfdXOeEazslnOpYWQLNpmKag1",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.clickable { showAdminDashboard = true }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = "OPEN PANEL",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = Color.White
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Default.PlayArrow,
                  contentDescription = "Open Admin Panel",
                  tint = Color.White,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }
        }
      }

      // Search Bar
      AppSearchBar(
        query = searchQuery,
        onQueryChange = { viewModel.setCustomSearchQuery(it) },
        placeholder = "Search custom profile, UID, skill zone...",
        modifier = Modifier.padding(bottom = 6.dp)
      )

      // Filters
      val screenWidth = LocalConfiguration.current.screenWidthDp
      val filterHorizontalPadding = when {
        screenWidth >= 840 -> 24.dp
        screenWidth >= 600 -> 20.dp
        else -> 16.dp
      }

      Column {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = filterHorizontalPadding, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            androidx.compose.material3.FilterChip(
              selected = selectedFreeFireFilter == "Custom",
              onClick = { selectedFreeFireFilter = "Custom" },
              label = { Text("Custom") },
              colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                 containerColor = MaterialTheme.colorScheme.surfaceVariant,
                 selectedContainerColor = SuccessGreen,
                 selectedLabelColor = Color.White
              ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.testTag("filter_chip_custom")
            )
            androidx.compose.material3.FilterChip(
              selected = selectedFreeFireFilter == "Skill Zone",
              onClick = { selectedFreeFireFilter = "Skill Zone" },
              label = { Text("Skill Zone") },
              colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                 containerColor = MaterialTheme.colorScheme.surfaceVariant,
                 selectedContainerColor = SuccessGreen,
                 selectedLabelColor = Color.White
              ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.testTag("filter_chip_skill_zone")
            )
            androidx.compose.material3.FilterChip(
              selected = selectedFreeFireFilter == "My Room",
              onClick = { selectedFreeFireFilter = "My Room" },
              label = { Text("My Room") },
              colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                 containerColor = MaterialTheme.colorScheme.surfaceVariant,
                 selectedContainerColor = SuccessGreen,
                 selectedLabelColor = Color.White
              ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.testTag("filter_chip_my_room")
            )
          }
      }

      if (selectedFreeFireFilter == "My Room") {
        androidx.compose.material3.TabRow(
          selectedTabIndex = myRoomSelectedTab,
          containerColor = MaterialTheme.colorScheme.background,
          contentColor = MaterialTheme.colorScheme.primary,
          indicator = { tabPositions ->
            androidx.compose.material3.TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[myRoomSelectedTab]),
              color = MaterialTheme.colorScheme.primary
            )
          }
        ) {
          androidx.compose.material3.Tab(
            selected = myRoomSelectedTab == 0,
            onClick = { myRoomSelectedTab = 0 },
            text = { Text("All", style = MaterialTheme.typography.labelLarge) }
          )
          androidx.compose.material3.Tab(
            selected = myRoomSelectedTab == 1,
            onClick = { myRoomSelectedTab = 1 },
            text = { Text("Custom", style = MaterialTheme.typography.labelLarge) }
          )
          androidx.compose.material3.Tab(
            selected = myRoomSelectedTab == 2,
            onClick = { myRoomSelectedTab = 2 },
            text = { Text("Skill Zone", style = MaterialTheme.typography.labelLarge) }
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      if (myExpiredProfiles.isNotEmpty()) {
        val firstExpired = myExpiredProfiles.first()
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = AlertRed.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.45f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("expired_room_creator_banner")
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Expired Room Alert",
                tint = AlertRed,
                modifier = Modifier.size(20.dp)
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (myExpiredProfiles.size == 1) {
                    "\"${firstExpired.name}\" schedule completed"
                  } else {
                    "${myExpiredProfiles.size} room schedules completed"
                  },
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = AlertRed
                )
                Text(
                  text = "Hidden from Custom filter after scheduled date & time. Edit date & time to republish, or delete.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = {
                  profileToEdit = firstExpired
                  showCreateDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f).testTag("banner_edit_expired_room")
              ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit Date & Time", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              }
              if (myExpiredProfiles.size == 1) {
                OutlinedButton(
                  onClick = { profileToDelete = firstExpired },
                  border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("banner_delete_expired_room")
                ) {
                  Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Delete", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              } else {
                OutlinedButton(
                  onClick = { selectedFreeFireFilter = "My Room" },
                  border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.testTag("banner_view_my_rooms")
                ) {
                  Text("Manage (${myExpiredProfiles.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // Custom Profile Cards
      if (filteredProfiles.isEmpty()) {
        EmptyCustomTournamentsView(
          isFiltered = searchQuery.isNotBlank(),
          selectedFilter = selectedFreeFireFilter,
          onCreateClick = { showCreateDialog = true }
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .testTag("custom_tournaments_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          itemsIndexed(
            items = filteredProfiles,
            key = { _, item -> item.id }
          ) { _, profile ->
            AnimatedVisibility(
              visible = true,
              enter = fadeIn(tween(durationMillis = 250)) +
                  slideInVertically(initialOffsetY = { it / 4 })
            ) {
              val isMyRoomFilter = selectedFreeFireFilter == "My Room"
              val isUserHost = isProfileHost(profile)
              // Delete and Edit icons should appear in My Room filter for host, or anytime for Admin
              val showEditAndDelete = (isMyRoomFilter && isUserHost) || isAdmin
              val canManageBRAsHost = isUserHost && (isMyRoomFilter || profile.category == "BR")
              val isHostOwnRoom = (isMyRoomFilter && isUserHost) || (canManageBRAsHost && !isAdmin)

              val roomApplications = remember(allAdminApps, myCustomProfileApplications, myAppliedCustomProfiles, profile.id) {
                (allAdminApps + myCustomProfileApplications + myAppliedCustomProfiles).distinctBy { it.id }.filter { it.profileId == profile.id }
              }
              val acceptedCandidate = remember(roomApplications) {
                roomApplications.firstOrNull {
                  it.status.equals("Accepted", ignoreCase = true) ||
                  it.status.equals("Paid", ignoreCase = true) ||
                  it.status.equals("Result Submitted", ignoreCase = true) ||
                  it.status.startsWith("Prize Sent", ignoreCase = true)
                }
              }
              val hasSubmittedResult = remember(roomApplications) {
                roomApplications.any { it.isResultSubmitted || it.resultScreenshot.isNotBlank() }
              }
              val hasSubmittedReport = remember(roomApplications) {
                roomApplications.any { it.isReported || it.reportReason.isNotBlank() || it.reportDescription.isNotBlank() }
              }
              val isRoomJoined = myAppliedCustomProfiles.any { it.profileId == profile.id } || viewModel.hasAppliedToCustomProfile(profile.id)

              val isSkillZoneProfile = profile.category.equals("Skill Zone", ignoreCase = true)
              val onCardJoinClick: () -> Unit = {
                  if (isHostOwnRoom && isMyRoomFilter) {
                      selectedFreeFireFilter = "My Room"
                  } else {
                      profileToShowDetails = profile
                  }
              }
              if (isSkillZoneProfile) {
                SkillZoneProfileCard(
                  profile = profile,
                  onJoinClick = onCardJoinClick,
                  onViewCandidatesClick = if (canManageBRAsHost && !isAdmin) { { selectedRoomForCandidates = profile } } else null,
                  onSendCredentialsClick = if (canManageBRAsHost && !isAdmin) { { selectedRoomForSendingCredentials = profile } } else null,
                  onSubmit = if (canManageBRAsHost && !isAdmin) { { profileToSubmit = profile } } else null,
                  onEdit = if (showEditAndDelete) { { profileToEdit = profile; showCreateDialog = true } } else null,
                  onDelete = if (showEditAndDelete) { { profileToDelete = profile } } else null,
                  isJoined = isRoomJoined,
                  isOwnRoom = isHostOwnRoom,
                  isHostUser = isUserHost,
                  isAdmin = isAdmin,
                  isExpired = isProfileExpired(profile.day, profile.time, currentTimeMillis),
                  nowMillis = currentTimeMillis,
                  candidateCountBadge = roomApplications.size,
                  acceptedCandidateName = acceptedCandidate?.candidateName,
                  hasSubmittedResult = hasSubmittedResult,
                  hasSubmittedReport = hasSubmittedReport,
                  onAdminViewCandidates = if (isAdmin) { { adminInspectionCandidatesProfile = profile } } else null,
                  onAdminViewResultsAndReports = if (isAdmin) { { adminInspectionResultsProfile = profile } } else null
                )
              } else {
                CustomProfileCard(
                  profile = profile,
                  onJoinClick = onCardJoinClick,
                  onViewCandidatesClick = if (canManageBRAsHost && !isAdmin) { { selectedRoomForCandidates = profile } } else null,
                  onSendCredentialsClick = if (canManageBRAsHost && !isAdmin) { { selectedRoomForSendingCredentials = profile } } else null,
                  onSubmit = if (canManageBRAsHost && !isAdmin) { { profileToSubmit = profile } } else null,
                  onEdit = if (showEditAndDelete) { { profileToEdit = profile; showCreateDialog = true } } else null,
                  onDelete = if (showEditAndDelete) { { profileToDelete = profile } } else null,
                  isJoined = isRoomJoined,
                  isOwnRoom = isHostOwnRoom,
                  isHostUser = isUserHost,
                  isAdmin = isAdmin,
                  isExpired = isProfileExpired(profile.day, profile.time, currentTimeMillis),
                  nowMillis = currentTimeMillis,
                  candidateCountBadge = roomApplications.size,
                  acceptedCandidateName = acceptedCandidate?.candidateName,
                  hasSubmittedResult = hasSubmittedResult,
                  hasSubmittedReport = hasSubmittedReport,
                  onAdminViewCandidates = if (isAdmin) { { adminInspectionCandidatesProfile = profile } } else null,
                  onAdminViewResultsAndReports = if (isAdmin) { { adminInspectionResultsProfile = profile } } else null
                )
              }
            }
          }
        }
      }
    }
  }

  // Match Details Dialog (BR Room Info)
  if (profileToShowDetails != null) {
      val userApp = myAppliedCustomProfiles.find { it.profileId == profileToShowDetails!!.id }
          ?: allAdminApps.find { it.profileId == profileToShowDetails!!.id && (it.uid == userProfile.uid || it.applicantUid == currentAuthUid) }
      MatchDetailsDialog(
          profile = profileToShowDetails!!,
          isAdmin = isAdmin,
          userApplication = userApp,
          onChatClick = if (userApp != null && userApp.isAcceptedByHost()) {
              { appForCandidateChat = userApp }
          } else null,
          onDismiss = { profileToShowDetails = null },
          onProceed = { 
              profileToJoin = profileToShowDetails
              profileToShowDetails = null 
          }
      )
  }

  // Join Room Dialog
  if (profileToJoin != null) {
    ApplyCandidateDialog(
      profile = profileToJoin!!,
      defaultName = activeAccount?.username?.takeIf { it.isNotBlank() } ?: userProfile.name,
      defaultUid = activeAccount?.gameUid?.takeIf { it.isNotBlank() } ?: userProfile.uid,
      defaultPhone = activeAccount?.phone?.takeIf { it.isNotBlank() } ?: activeAccount?.email ?: "",
      onDismiss = { profileToJoin = null },
      onSubmit = { name, phone, uid, level, rank ->
        viewModel.submitCustomProfileApplication(profileToJoin!!, name, phone, uid, level, rank)
        profileToJoin = null
      }
    )
  }

  // Create Profile / Tournament Modal
  if (showCreateDialog) {
    CreateProfileTournamentDialog(
      defaultUid = userProfile.uid,
      defaultRegion = userProfile.region,
      defaultCategory = if (selectedFreeFireFilter == "Skill Zone") "Skill Zone" else "Custom",
      profileToEdit = profileToEdit,
      onDismiss = { 
          showCreateDialog = false 
          profileToEdit = null
      },
      onCreate = { name, uid, level, payout, prizePool, perKill, totalPlayers, category, game, day, time, type, mode, gun, description, imageUriStr ->
        if (profileToEdit != null) {
            viewModel.updateCustomProfile(
              profileId = profileToEdit!!.id,
              name = name,
              uid = uid,
              level = level,
              payout = payout,
              prizePool = prizePool,
              perKill = perKill,
              totalPlayers = totalPlayers,
              category = category,
              game = game,
              day = day,
              time = time,
              type = type,
              mode = mode,
              gun = gun,
              description = description,
              imageUriStr = imageUriStr,
              existingImageUrl = profileToEdit!!.imageUrl,
              onSuccess = { 
                  showCreateDialog = false 
                  profileToEdit = null
              }
            )
        } else {
            viewModel.createCustomProfile(
              name = name,
              uid = uid,
              level = level,
              payout = payout,
              prizePool = prizePool,
              perKill = perKill,
              totalPlayers = totalPlayers,
              category = category,
              game = game,
              day = day,
              time = time,
              type = type,
              mode = mode,
              gun = gun,
              description = description,
              imageUriStr = imageUriStr,
              onSuccess = { 
                  showCreateDialog = false
                  viewModel.fetchCustomProfiles()
              }
            )
        }
      }
    )
  }

  // Delete Tournament Confirmation
  profileToDelete?.let { profile ->
    AlertDialog(
      onDismissRequest = { profileToDelete = null },
      title = { Text("Delete Custom Profile") },
      text = { Text("Are you sure you want to remove \"${profile.name}\"?") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteCustomProfile(profile.id)
            profileToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
          modifier = Modifier.testTag("confirm_delete_custom_button")
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { profileToDelete = null }) {
          Text("Cancel")
        }
      }
    )
  }

  // Expired Profile Management Dialog
  expiredProfileToManage?.let { profile ->
    val scheduleText = "${formatMatchDisplayDate(profile.day).ifBlank { profile.day }} • ${profile.time}"
    val alertKey = "${profile.id}_${profile.day}_${profile.time}"
    AlertDialog(
      onDismissRequest = {
        dismissedExpiredAlertKeys = dismissedExpiredAlertKeys + alertKey
        expiredProfileToManage = null
      },
      icon = {
        Icon(
          imageVector = Icons.Default.Schedule,
          contentDescription = "Schedule Completed",
          tint = AlertRed,
          modifier = Modifier.size(30.dp)
        )
      },
      title = {
        Text(
          text = "Room Schedule Completed",
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Text(
          text = "Your custom room \"${profile.name}\" ($scheduleText) has passed its scheduled date and time and is no longer shown on the Custom filter.\n\nPlease edit the date and time to republish it, otherwise delete it."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            dismissedExpiredAlertKeys = dismissedExpiredAlertKeys + alertKey
            profileToEdit = profile
            showCreateDialog = true
            expiredProfileToManage = null
          },
          modifier = Modifier.testTag("expired_dialog_edit_button")
        ) {
          Text("Edit Date & Time")
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = {
              dismissedExpiredAlertKeys = dismissedExpiredAlertKeys + alertKey
              expiredProfileToManage = null
            }
          ) {
            Text("Later")
          }
          TextButton(
            onClick = {
              viewModel.deleteCustomProfile(profile.id)
              expiredProfileToManage = null
            },
            modifier = Modifier.testTag("expired_dialog_delete_button")
          ) {
            Text("Delete", color = AlertRed, fontWeight = FontWeight.Bold)
          }
        }
      }
    )
  }

  if (profileToSubmit != null) {
      if (profileToSubmit!!.category == "BR") {
          val context = androidx.compose.ui.platform.LocalContext.current
          val targetProfile = profileToSubmit!!
          val roomApps = (allAdminApps + myCustomProfileApplications + myAppliedCustomProfiles)
              .distinctBy { it.id }
              .filter { it.profileId == targetProfile.id }
          BRMatchResultDialog(
              profile = targetProfile,
              onDismiss = { profileToSubmit = null },
              onSubmit = { photoUri, first, second, third, kills ->
                  val photoStr = photoUri?.toString() ?: ""
                  if (roomApps.isNotEmpty()) {
                      roomApps.forEach { app ->
                          viewModel.submitMatchResult(
                              applicationId = app.id,
                              screenshotUri = photoStr,
                              winnerName = first.name,
                              winnerUid = first.uid,
                              submittedBy = "Host"
                          )
                      }
                  } else {
                      viewModel.submitMatchResult(
                          applicationId = targetProfile.id,
                          screenshotUri = photoStr,
                          winnerName = first.name,
                          winnerUid = first.uid,
                          submittedBy = "Host"
                      )
                  }
                  android.widget.Toast.makeText(
                      context,
                      "BR Match Result submitted for ${first.name} (UID: ${first.uid})!",
                      android.widget.Toast.LENGTH_LONG
                  ).show()
                  profileToSubmit = null
              }
          )
      } else {
          SubmitSummaryDialog(
              profile = profileToSubmit!!,
              onDismiss = { profileToSubmit = null }
          )
      }
  }

  if (selectedRoomForCandidates != null) {
      val appsForRoom = remember(allAdminApps, myCustomProfileApplications, myAppliedCustomProfiles, selectedRoomForCandidates) {
          (allAdminApps + myCustomProfileApplications + myAppliedCustomProfiles).distinctBy { it.id }.filter { it.profileId == selectedRoomForCandidates!!.id }
      }
      com.example.ui.user.RoomCandidatesDialog(
          profile = selectedRoomForCandidates!!,
          applications = appsForRoom,
          allAccounts = allAccounts,
          chatMessages = activeChatMessages,
          onStartChat = { appId -> viewModel.startObservingApplicationChat(appId) },
          onStopChat = { viewModel.stopObservingApplicationChat() },
          onSendChatMessage = { app, text -> viewModel.sendApplicationChatMessage(app, "Host", text) },
          onDismiss = { selectedRoomForCandidates = null },
          onUpdateStatus = { appId, profileId, status -> viewModel.updateApplicationStatus(appId, profileId, status) },
          onUpdateStatusWithSchedule = { appId, profileId, status, date, time -> viewModel.updateApplicationStatus(appId, profileId, status, date, time) },
          onDelete = { appId -> viewModel.deleteCustomProfileApplication(appId) },
          onSendCandidateCredentials = { appId, rId, rPass -> viewModel.sendCandidateCredentials(appId, rId, rPass) },
          onHostPay = { appId -> viewModel.updateHostPayment(appId, true) },
          onSubmitResult = { appId, sUri, wName, wUid -> viewModel.submitMatchResult(appId, sUri, wName, wUid, "Host") },
          onSubmitReport = { appId, rReasons, rDesc, mUri -> viewModel.submitMatchReport(appId, rReasons, rDesc, mUri, "Host") }
      )
  }

  if (appForCandidateChat != null) {
      val targetChatApp = appForCandidateChat!!
      ApplicationChatDialog(
          application = targetChatApp,
          currentUserRole = "Candidate",
          messages = activeChatMessages,
          onStartChat = { viewModel.startObservingApplicationChat(targetChatApp.id) },
          onStopChat = { viewModel.stopObservingApplicationChat() },
          onSendMessage = { text -> viewModel.sendApplicationChatMessage(targetChatApp, "Candidate", text) },
          onDismiss = { appForCandidateChat = null }
      )
  }

  if (adminInspectionCandidatesProfile != null) {
      val roomApps = (allAdminApps + myCustomProfileApplications + myAppliedCustomProfiles)
          .distinctBy { it.id }
          .filter { it.profileId == adminInspectionCandidatesProfile!!.id }
      AdminCandidatesInspectionDialog(
          profile = adminInspectionCandidatesProfile!!,
          applications = roomApps,
          onDismiss = { adminInspectionCandidatesProfile = null },
          onUpdateStatus = { appId, profileId, status ->
              viewModel.updateApplicationStatus(appId, profileId, status)
          },
          onUpdateStatusWithSchedule = { appId, profileId, status, date, time ->
              viewModel.updateApplicationStatus(appId, profileId, status, date, time)
          },
          onDelete = { appId ->
              viewModel.deleteCustomProfileApplication(appId)
          },
          onSendCredentials = { appId, rId, rPass ->
              viewModel.sendCandidateCredentials(appId, rId, rPass)
          },
          onUpdateHostPayment = { appId, paid ->
              viewModel.updateHostPayment(appId, paid)
          },
          onUpdateCandidatePayment = { appId, profileId, status ->
              viewModel.updateApplicationStatus(appId, profileId, status)
          }
      )
  }

  if (adminInspectionResultsProfile != null) {
      val roomApps = (allAdminApps + myCustomProfileApplications + myAppliedCustomProfiles)
          .distinctBy { it.id }
          .filter { it.profileId == adminInspectionResultsProfile!!.id }
      AdminResultsAndReportsDialog(
          profile = adminInspectionResultsProfile!!,
          applications = roomApps,
          onDismiss = { adminInspectionResultsProfile = null },
          onSendWinningAmount = { app, winnerUid, amount ->
              viewModel.sendCustomRoomWinningAmount(app, winnerUid, amount)
          },
          onDismissReport = { app ->
              viewModel.submitMatchReport(app.id, "", "", "")
          },
          onRefundOrCredit = { targetUid, amount, reason ->
              viewModel.creditOrRefundCustomRoomAmount(targetUid, amount, reason)
          },
          onUpdateHostPayment = { appId, paid ->
              viewModel.updateHostPayment(appId, paid)
          }
      )
  }

  if (showAdminDashboard) {
    Dialog(
      onDismissRequest = { showAdminDashboard = false },
      properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(MaterialTheme.colorScheme.surface)
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { showAdminDashboard = false }) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Admin Management System",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
              )
            }
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(8.dp)
            ) {
              Text(
                text = "SYSTEM ACTIVE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
          com.example.ui.admin.AdminDashboardScreen(
            viewModel = viewModel,
            modifier = Modifier.weight(1f)
          )
        }
      }
    }
  }

  if (selectedRoomForSendingCredentials != null) {
      val credentialsKeyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
      val credentialsFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
      var roomIdInput by remember { mutableStateOf("") }
      var roomPassInput by remember { mutableStateOf("") }
      androidx.compose.material3.AlertDialog(
          onDismissRequest = {
              credentialsKeyboardController?.hide()
              credentialsFocusManager.clearFocus()
              selectedRoomForSendingCredentials = null
          },
          title = { Text("Send Room Details") },
          text = {
              Column {
                  Text("Enter Room ID and Password to send to all Accepted candidates.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(16.dp))
                  OutlinedTextField(
                      value = roomIdInput,
                      onValueChange = { roomIdInput = it },
                      label = { Text("Room ID") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth()
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  OutlinedTextField(
                      value = roomPassInput,
                      onValueChange = { roomPassInput = it },
                      label = { Text("Password") },
                      singleLine = true,
                      modifier = Modifier.fillMaxWidth()
                  )
              }
          },
          confirmButton = {
              Button(
                  onClick = {
                      if (roomIdInput.isNotBlank() && roomPassInput.isNotBlank()) {
                          credentialsKeyboardController?.hide()
                          credentialsFocusManager.clearFocus()
                          viewModel.sendRoomCredentials(
                              profileId = selectedRoomForSendingCredentials!!.id,
                              roomId = roomIdInput,
                              roomPassword = roomPassInput
                          )
                          selectedRoomForSendingCredentials = null
                      }
                  },
                  enabled = roomIdInput.isNotBlank() && roomPassInput.isNotBlank()
              ) {
                  Text("Send")
              }
          },
          dismissButton = {
              androidx.compose.material3.TextButton(
                  onClick = {
                      credentialsKeyboardController?.hide()
                      credentialsFocusManager.clearFocus()
                      selectedRoomForSendingCredentials = null
                  }
              ) {
                  Text("Cancel")
              }
          }
      )
  }
}

@Composable
fun CustomTournamentCard(
  tournament: CustomTournament,
  cardIndex: Int,
  onJoinToggle: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("custom_card_$cardIndex"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    border = BorderStroke(
      1.dp,
      if (tournament.isJoined) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp)
    ) {
      // Header: Number Badge (1, 2, 3...) & Region/Host
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          // Circular Card Number Badge as in hand-drawn design
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                )
              ),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "$cardIndex",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Black,
                color = Color.White
              )
            )
          }

          Spacer(modifier = Modifier.width(10.dp))

          Column {
            Text(
              text = tournament.name,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
              ),
              color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp)
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = "UID: ${tournament.hostUid}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.width(4.dp))
              IconButton(
                  onClick = {
                      clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(tournament.hostUid))
                      android.widget.Toast.makeText(context, "UID copied", android.widget.Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.size(16.dp)
              ) {
                  Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy UID", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }

        if (tournament.isHostUser) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier
              .size(32.dp)
              .testTag("delete_custom_$cardIndex")
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete Tournament",
              tint = AlertRed.copy(alpha = 0.8f),
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Custom Profile Info Grid
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp, horizontal = 8.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Region
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Region",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = tournament.region,
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = NeonCyan
              ),
              maxLines = 1
            )
          }

          Box(
            modifier = Modifier
              .width(1.dp)
              .height(24.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
          )

          // Entry Fee
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Entry Fee",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = if (tournament.entryFee == 0) "FREE" else "₹${tournament.entryFee}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Black,
                color = if (tournament.entryFee == 0) SuccessGreen else MaterialTheme.colorScheme.onSurface
              )
            )
          }

          Box(
            modifier = Modifier
              .width(1.dp)
              .height(24.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
          )

          // Prize
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "Prize",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "₹${tournament.prize}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Black,
                color = TrophyGold
              )
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Match Info Description
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Default.Info,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = tournament.matchInfo,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Action Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Groups,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${tournament.currentPlayers}/${tournament.maxPlayers} Joined",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Button(
          onClick = onJoinToggle,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (tournament.isJoined) SuccessGreen else MaterialTheme.colorScheme.primary,
            contentColor = Color.White
          ),
          modifier = Modifier.testTag("custom_join_button_$cardIndex")
        ) {
          if (tournament.isJoined) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("JOINED", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          } else {
            Text("JOIN ROOM", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          }
        }
      }
    }
  }
}

@Composable
fun EmptyCustomTournamentsView(
  isFiltered: Boolean,
  selectedFilter: String = "Custom",
  onCreateClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val emptyTitle = when {
    isFiltered -> "No Matching Rooms"
    selectedFilter == "Skill Zone" -> "No Skill Zone Rooms Created"
    selectedFilter == "My Room" -> "No Hosted Rooms Yet"
    else -> "No Custom Profiles Created"
  }
  val emptySubtitle = when {
    isFiltered -> "Try another search term."
    selectedFilter == "Skill Zone" -> "Tap the '+' floating button below to host your own Skill Zone tournament card!"
    selectedFilter == "My Room" -> "Tap the '+' floating button below to create your own Custom or Skill Zone room!"
    else -> "Tap the '+' floating button below to host your own custom tournament card!"
  }
  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier
        .size(68.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Default.MilitaryTech,
        contentDescription = emptyTitle,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(36.dp)
      )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = emptyTitle,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = emptySubtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
    Spacer(modifier = Modifier.height(20.dp))
    Button(
      onClick = onCreateClick,
      shape = RoundedCornerShape(12.dp),
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      modifier = Modifier.testTag("empty_state_create_custom_button")
    ) {
      Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("CREATE PROFILE")
    }
  }
}

@Composable
fun JoinRoomDialog(
  tournament: CustomTournament,
  onDismiss: () -> Unit,
  onSubmit: (phone: String, uid: String, level: Int) -> Unit
) {
  var phone by remember { mutableStateOf("") }
  var uid by remember { mutableStateOf("") }
  var level by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { 
      Text(
        text = "Join ${tournament.name}",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      ) 
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Please fill out candidate information to apply.", style = MaterialTheme.typography.bodySmall)
        
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone No.") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("join_room_phone")
        )
        OutlinedTextField(
          value = uid,
          onValueChange = { uid = it },
          label = { Text("In-Game UID") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("join_room_uid")
        )
        OutlinedTextField(
          value = level,
          onValueChange = { level = it },
          label = { Text("Player Level (Min 51)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("join_room_level")
        )
        
        if (error != null) {
          Text(text = error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val lvl = level.toIntOrNull() ?: 0
          if (lvl < 51) {
            error = "Level must be 51 or above to participate."
          } else if (phone.isBlank() || uid.isBlank()) {
            error = "All fields are required."
          } else {
            error = null
            onSubmit(phone, uid, lvl)
          }
        },
        modifier = Modifier.testTag("join_room_submit")
      ) {
        Text("Submit")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    }
  )
}


@Composable
fun ApplyCandidateDialog(
  profile: CustomProfile,
  defaultName: String = "",
  defaultUid: String = "",
  defaultPhone: String = "",
  onDismiss: () -> Unit,
  onSubmit: (name: String, phone: String, uid: String, level: String, rank: String) -> Unit
) {
  val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
  val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
  val safeDismiss = {
    keyboardController?.hide()
    focusManager.clearFocus()
    onDismiss()
  }

  var name by remember(defaultName) { mutableStateOf(defaultName) }
  var uid by remember(defaultUid) { mutableStateOf(defaultUid) }
  var level by remember { mutableStateOf("55") }
  var ruleAccepted by remember { mutableStateOf(true) }
  var error by remember { mutableStateOf<String?>(null) }
  val isLocked = profile.candidateCount >= 7

  AlertDialog(
    onDismissRequest = safeDismiss,
    properties = DialogProperties(decorFitsSystemWindows = false),
    title = { 
      Column {
        Text(
          text = "Join Room Registration",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "${profile.name} (${profile.category})",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (isLocked) {
          androidx.compose.material3.Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Candidate limit (7/7) has been reached. Registrations are closed.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
        
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Name -") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("apply_candidate_name")
        )
        
        val lvl = level.toIntOrNull() ?: 0
        val isLevelError = level.isNotBlank() && lvl < 51
        OutlinedTextField(
          value = level,
          onValueChange = { level = it },
          label = { Text("Lvl - (minimum 51 will accept)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          isError = isLevelError,
          modifier = Modifier.fillMaxWidth().testTag("apply_candidate_level")
        )
        
        OutlinedTextField(
          value = uid,
          onValueChange = { uid = it },
          label = { Text("UID -") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("apply_candidate_uid")
        )
        Text(
            text = "Rule info:\nPlayer must use the same UID that was submitted in the registration form. If a different UID is used during the match the player will be disqualified.",
            style = MaterialTheme.typography.bodySmall,
            color = if (ruleAccepted) SuccessGreen else MaterialTheme.colorScheme.error
        )
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            androidx.compose.material3.Checkbox(
                checked = ruleAccepted,
                onCheckedChange = { ruleAccepted = it }
            )
            Text("I agree to the rules", style = MaterialTheme.typography.bodyMedium)
        }
        
        if (error != null) {
            Text(text = error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
      }
    },
    confirmButton = {
      val lvl = level.toIntOrNull() ?: 0
      val isFormValid = name.isNotBlank() && uid.isNotBlank() && level.isNotBlank() && lvl >= 51
      
      Button(
        onClick = {
          if (name.isBlank() || uid.isBlank() || level.isBlank()) {
              error = "All fields are required"
          } else if (lvl < 51) {
              error = "Level must be 51 or above"
          } else {
              error = null
              keyboardController?.hide()
              focusManager.clearFocus()
              onSubmit(name, defaultPhone, uid, level, "")
          }
        },
        enabled = ruleAccepted && isFormValid && !isLocked,
        modifier = Modifier.testTag("submit_application_button")
      ) {
        Text(if (isLocked) "Registration Locked" else "Confirm & Join Room")
      }
    },
    dismissButton = {
      TextButton(onClick = safeDismiss) {
        Text("Cancel")
      }
    }
  )
}

@Composable
fun CustomProfileCard(
  profile: CustomProfile,
  onJoinClick: () -> Unit,
  onSubmit: (() -> Unit)? = null,
  onEdit: (() -> Unit)? = null,
  onDelete: (() -> Unit)? = null,
  onViewCandidatesClick: (() -> Unit)? = null,
  onSendCredentialsClick: (() -> Unit)? = null,
  isJoined: Boolean = false,
  isOwnRoom: Boolean = false,
  isHostUser: Boolean = false,
  isAdmin: Boolean = false,
  isExpired: Boolean = false,
  candidateCountBadge: Int = 0,
  acceptedCandidateName: String? = null,
  hasSubmittedResult: Boolean = false,
  hasSubmittedReport: Boolean = false,
  onAdminViewCandidates: (() -> Unit)? = null,
  onAdminViewResultsAndReports: (() -> Unit)? = null,
  nowMillis: Long = System.currentTimeMillis(),
  modifier: Modifier = Modifier
) {
  val dayDisplay = formatMatchDisplayDate(profile.day, nowMillis).ifBlank { profile.day }
  
  val timeDisplay = profile.time.ifBlank { "TBA" }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable { onJoinClick() },
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
      val context = androidx.compose.ui.platform.LocalContext.current

      // Top Row: Avatar, Name, Day, Time, Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        coil.compose.AsyncImage(
          model = profile.imageUrl,
          contentDescription = "Avatar",
          contentScale = androidx.compose.ui.layout.ContentScale.Crop,
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = profile.name.uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
          )

          if (isAdmin) {
              val hostDisplayName = profile.hostActualName.ifBlank { profile.name }
              val hostPhoneOrEmail = profile.hostPhone.ifBlank { profile.hostEmail }
              if (hostDisplayName.isNotBlank() || hostPhoneOrEmail.isNotBlank()) {
                  Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                      Text(
                          text = "Host: $hostDisplayName",
                          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                          color = MaterialTheme.colorScheme.primary,
                          maxLines = 1,
                          overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                      )
                      if (hostPhoneOrEmail.isNotBlank()) {
                          Text(
                              text = "• $hostPhoneOrEmail",
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                              maxLines = 1,
                              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                          )
                      }
                  }
              }
          } else if (isOwnRoom && isHostUser) {
              Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                  Text(
                      text = "Host: You",
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                  )
              }
          }

          Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.horizontalScroll(rememberScrollState())
          ) {
              val aestheticColor = if (isExpired) AlertRed else SuccessGreen
              if (profile.category.equals("Skill Zone", ignoreCase = true)) {
                  androidx.compose.material3.Surface(
                      color = ElectricIndigo.copy(alpha = 0.16f),
                      shape = RoundedCornerShape(4.dp),
                      border = androidx.compose.foundation.BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.45f))
                  ) {
                      Text(
                          text = "SKILL ZONE",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                          color = ElectricIndigo,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
              }
              if (isExpired) {
                  androidx.compose.material3.Surface(
                      color = AlertRed.copy(alpha = 0.18f),
                      shape = RoundedCornerShape(4.dp),
                      border = androidx.compose.foundation.BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f))
                  ) {
                      Text(
                          text = "EXPIRED",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                          color = AlertRed,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
              }
              androidx.compose.material3.Surface(
                  color = aestheticColor.copy(alpha = 0.15f),
                  shape = RoundedCornerShape(4.dp),
                  border = androidx.compose.foundation.BorderStroke(1.dp, aestheticColor.copy(alpha = 0.3f))
              ) {
                  Text(
                      text = "Day - $dayDisplay", 
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), 
                      color = aestheticColor,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
              }
              Spacer(modifier = Modifier.width(8.dp))
              androidx.compose.material3.Surface(
                  color = aestheticColor.copy(alpha = 0.15f),
                  shape = RoundedCornerShape(4.dp),
                  border = androidx.compose.foundation.BorderStroke(1.dp, aestheticColor.copy(alpha = 0.3f))
              ) {
                  Text(
                      text = "Time - $timeDisplay", 
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), 
                      color = aestheticColor,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
              }
          }
        }
        
        if (isOwnRoom || isAdmin) {
          Row {
            if (onEdit != null) {
              IconButton(onClick = onEdit) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
              }
            }
            if (onDelete != null) {
              IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = AlertRed)
              }
            }
          }
        }
      }
      
      Spacer(modifier = Modifier.height(16.dp))
      
      // Middle Row: UID & Lv, Gun
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(text = "UID - ${profile.uid}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                  Spacer(modifier = Modifier.width(4.dp))
                  IconButton(
                      onClick = {
                          clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(profile.uid))
                          android.widget.Toast.makeText(context, "UID copied", android.widget.Toast.LENGTH_SHORT).show()
                      },
                      modifier = Modifier.size(24.dp)
                  ) {
                      Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy UID", modifier = Modifier.size(16.dp))
                  }
              }
              Text(text = "L.v. - ${profile.level}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
          }
          
          if (profile.category == "BR" && profile.perKill.isNotBlank() && profile.perKill != "0") {
              Text(text = "Per Kill - ₹${profile.perKill}", style = MaterialTheme.typography.bodyMedium, color = TrophyGold, fontWeight = FontWeight.Bold)
          } else if (profile.category.equals("Skill Zone", ignoreCase = true)) {
              if (profile.gun.isNotBlank()) {
                  Text(text = "Gun - ${profile.gun}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
              }
          } else if (profile.category.isBlank() || profile.category.equals("Custom", ignoreCase = true) || (profile.category == "BR" && profile.gun != "All" && profile.gun.isNotBlank())) {
              val displayText = if (profile.gun == "Lone Wolf") "Game - Lone Wolf" else "Gun - ${profile.gun}"
              Text(text = displayText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
          }
      }
      
      Spacer(modifier = Modifier.height(16.dp))
      
      val singleEntry = profile.payout.toIntOrNull() ?: 0
      val multiplier = when (profile.type) { "2VS2" -> 4; "4VS4" -> 8; else -> 2 }
      val totalPrizePool = if (profile.prizePool.isNotBlank() && profile.prizePool != "0") {
          profile.prizePool.toIntOrNull() ?: (singleEntry * multiplier)
      } else {
          singleEntry * multiplier
      }
      val isSkillZoneCard = profile.category.equals("Skill Zone", ignoreCase = true)
      val isSkillZoneNoPayout = isSkillZoneCard && singleEntry == 0 && totalPrizePool == 0

      // Info Row: (Skill Zone: Min Level | Entry | Game) or (Custom/BR: Entry Fee | Prize Payout | Type | Mode)
      Row(
         modifier = Modifier
             .fillMaxWidth()
             .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
             .padding(vertical = 12.dp),
         horizontalArrangement = Arrangement.SpaceEvenly,
         verticalAlignment = Alignment.CenterVertically
      ) {
          if (isSkillZoneCard) {
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                  Text("Min Level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  androidx.compose.material3.Surface(
                      color = ElectricIndigo.copy(alpha = 0.15f),
                      shape = RoundedCornerShape(4.dp),
                      border = androidx.compose.foundation.BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.35f))
                  ) {
                      Text(
                          text = "LV ${profile.level.ifBlank { "51" }}",
                          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                          color = ElectricIndigo,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                  }
              }
              androidx.compose.material3.VerticalDivider(
                  modifier = Modifier.height(32.dp),
                  color = MaterialTheme.colorScheme.outlineVariant
              )
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                  Text("Entry", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  androidx.compose.material3.Surface(
                      color = SuccessGreen.copy(alpha = 0.15f),
                      shape = RoundedCornerShape(4.dp),
                      border = androidx.compose.foundation.BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f))
                  ) {
                      Text(
                          text = if (isSkillZoneNoPayout) "Free" else "₹${profile.payout}",
                          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                          color = SuccessGreen,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                      )
                  }
              }
              androidx.compose.material3.VerticalDivider(
                  modifier = Modifier.height(32.dp),
                  color = MaterialTheme.colorScheme.outlineVariant
              )
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                  Text("Game", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                      text = profile.game.ifBlank { "Custom" },
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onSurface
                  )
              }
          } else {
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                  Text("Entry Fee", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  androidx.compose.material3.Surface(
                      color = SuccessGreen.copy(alpha = 0.15f),
                      shape = RoundedCornerShape(4.dp),
                      border = androidx.compose.foundation.BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f))
                  ) {
                      Text(
                          text = "₹${profile.payout}",
                          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                          color = SuccessGreen,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                  }
              }
              androidx.compose.material3.VerticalDivider(
                  modifier = Modifier.height(32.dp),
                  color = MaterialTheme.colorScheme.outlineVariant
              )
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                  Text(if (profile.category == "BR") "Prize Pool" else "Prize Payout", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  androidx.compose.material3.Surface(
                      color = TrophyGold.copy(alpha = 0.15f),
                      shape = RoundedCornerShape(4.dp),
                      border = androidx.compose.foundation.BorderStroke(1.dp, TrophyGold.copy(alpha = 0.3f))
                  ) {
                      Text(
                          text = "₹$totalPrizePool",
                          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                          color = TrophyGold,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                  }
              }
              androidx.compose.material3.VerticalDivider(
                  modifier = Modifier.height(32.dp),
                  color = MaterialTheme.colorScheme.outlineVariant
              )
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                  Text("Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                      text = profile.type,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onSurface
                  )
              }
              androidx.compose.material3.VerticalDivider(
                  modifier = Modifier.height(32.dp),
                  color = MaterialTheme.colorScheme.outlineVariant
              )
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                  Text("Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                      text = profile.mode,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onSurface
                  )
              }
          }
      }

      if (isSkillZoneCard && profile.description.isNotBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          androidx.compose.material3.Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
              shape = RoundedCornerShape(8.dp),
              border = androidx.compose.foundation.BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth()
          ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                  Text(
                      text = "Description",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = ElectricIndigo
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                      text = profile.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface
                  )
              }
          }
      }
      
      Spacer(modifier = Modifier.height(16.dp))
      
      val effectiveCandidates = maxOf(profile.candidateCount, candidateCountBadge)
      val totalPlayersCount = profile.totalPlayers.toIntOrNull() ?: 0
      val isCandidateLimitReached = effectiveCandidates >= 7
      val isRoomLocked = isCandidateLimitReached
      val isRoomFull = if (profile.category == "BR") {
          (totalPlayersCount > 0 && profile.joinedPlayers >= totalPlayersCount) || isRoomLocked
      } else {
          isRoomLocked
      }
      val buttonEnabled = !isJoined && !isRoomFull && !isRoomLocked

      // Candidates Count and Lockout Status Row
      Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
      ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                  imageVector = Icons.Default.Groups,
                  contentDescription = null,
                  tint = if (isCandidateLimitReached) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                  text = "Candidates: ${effectiveCandidates}/7",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = if (isCandidateLimitReached) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
              )
          }
          if (isCandidateLimitReached) {
              androidx.compose.material3.Surface(
                  color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                  shape = RoundedCornerShape(4.dp),
                  border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
              ) {
                  Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  ) {
                      Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(12.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                          text = "FULL (7/7)",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = MaterialTheme.colorScheme.error
                      )
                  }
              }
          }
      }

      if (profile.category == "BR" && profile.totalPlayers.isNotBlank() && profile.totalPlayers != "0") {
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
          ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                      imageVector = Icons.Default.Groups,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                      text = "${profile.joinedPlayers}/$totalPlayersCount Joined",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
              }
              
              val progress = if (totalPlayersCount > 0) profile.joinedPlayers.toFloat() / totalPlayersCount.toFloat() else 0f
              androidx.compose.material3.LinearProgressIndicator(
                  progress = { progress.coerceIn(0f, 1f) },
                  modifier = Modifier.weight(1f).padding(start = 12.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                  color = SuccessGreen,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant
              )
          }
          Spacer(modifier = Modifier.height(12.dp))
      }

      // Admin Management Buttons: View Candidates & Match Results/Reports across ALL categories
      if (isAdmin) {
          Row(
              modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
          ) {
              // 1. View Candidates Button with eye icon
              Button(
                  onClick = { onAdminViewCandidates?.invoke() },
                  modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight()
                      .testTag("admin_view_candidates_${profile.id}"),
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.buttonColors(
                      containerColor = if (acceptedCandidateName != null) SuccessGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                      contentColor = if (acceptedCandidateName != null) SuccessGreen else MaterialTheme.colorScheme.onSurface
                  ),
                  border = BorderStroke(
                      1.dp,
                      if (acceptedCandidateName != null) SuccessGreen.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                  ),
                  contentPadding = PaddingValues(horizontal = 8.dp)
              ) {
                  Icon(
                      imageVector = Icons.Default.Visibility,
                      contentDescription = "View Candidates",
                      modifier = Modifier.size(18.dp),
                      tint = if (acceptedCandidateName != null) SuccessGreen else MaterialTheme.colorScheme.primary
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Column(horizontalAlignment = Alignment.Start) {
                      Text(
                          text = "Candidates ($candidateCountBadge)",
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                          maxLines = 1
                      )
                      Text(
                          text = if (acceptedCandidateName != null) "✓ Acc: $acceptedCandidateName" else "Pending Host",
                          style = MaterialTheme.typography.labelSmall.copy(
                              fontSize = 10.sp,
                              fontWeight = if (acceptedCandidateName != null) FontWeight.Bold else FontWeight.Normal,
                              color = if (acceptedCandidateName != null) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                          ),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                      )
                  }
              }

              // 2. Results & Reports Button with score/flag icon
              Button(
                  onClick = { onAdminViewResultsAndReports?.invoke() },
                  modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight()
                      .testTag("admin_results_reports_${profile.id}"),
                  shape = RoundedCornerShape(8.dp),
                  colors = ButtonDefaults.buttonColors(
                      containerColor = when {
                          hasSubmittedReport -> AlertRed.copy(alpha = 0.18f)
                          hasSubmittedResult -> TrophyGold.copy(alpha = 0.18f)
                          else -> MaterialTheme.colorScheme.surfaceVariant
                      },
                      contentColor = when {
                          hasSubmittedReport -> AlertRed
                          hasSubmittedResult -> TrophyGold
                          else -> MaterialTheme.colorScheme.onSurface
                      }
                  ),
                  border = BorderStroke(
                      1.dp,
                      when {
                          hasSubmittedReport -> AlertRed.copy(alpha = 0.7f)
                          hasSubmittedResult -> TrophyGold.copy(alpha = 0.7f)
                          else -> MaterialTheme.colorScheme.outlineVariant
                      }
                  ),
                  contentPadding = PaddingValues(horizontal = 8.dp)
              ) {
                  val resultIcon = when {
                      hasSubmittedReport -> Icons.Default.Flag
                      hasSubmittedResult -> Icons.Default.EmojiEvents
                      else -> Icons.Default.Assessment
                  }
                  Icon(
                      imageVector = resultIcon,
                      contentDescription = "Match Result & Reports",
                      modifier = Modifier.size(18.dp),
                      tint = when {
                          hasSubmittedReport -> AlertRed
                          hasSubmittedResult -> TrophyGold
                          else -> MaterialTheme.colorScheme.onSurfaceVariant
                      }
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Column(horizontalAlignment = Alignment.Start) {
                      Text(
                          text = "Match Results",
                          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                          maxLines = 1
                      )
                      val statusText = when {
                          hasSubmittedReport -> "Dispute Report!"
                          hasSubmittedResult -> "Results Ready"
                          else -> "Host & Candidate"
                      }
                      Text(
                          text = statusText,
                          style = MaterialTheme.typography.labelSmall.copy(
                              fontSize = 10.sp,
                              fontWeight = if (hasSubmittedReport || hasSubmittedResult) FontWeight.Bold else FontWeight.Normal,
                              color = when {
                                  hasSubmittedReport -> AlertRed
                                  hasSubmittedResult -> TrophyGold
                                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                              }
                          ),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                      )
                  }
              }
          }
      } else if (isHostUser && (isOwnRoom || profile.category == "BR")) {
          if (isExpired && isOwnRoom) {
              Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = AlertRed.copy(alpha = 0.12f),
                  border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
                  modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
              ) {
                  Column(
                      modifier = Modifier.padding(10.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                          Icon(
                              imageVector = Icons.Default.Schedule,
                              contentDescription = null,
                              tint = AlertRed,
                              modifier = Modifier.size(16.dp)
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(
                              text = "Schedule completed — hidden from Custom filter. Edit date & time to republish, or delete.",
                              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                              color = AlertRed
                          )
                      }
                      Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                          if (onEdit != null) {
                              Button(
                                  onClick = onEdit,
                                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                  shape = RoundedCornerShape(8.dp),
                                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                  modifier = Modifier.weight(1f)
                              ) {
                                  Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                  Spacer(modifier = Modifier.width(4.dp))
                                  Text("Edit Date & Time", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                              }
                          }
                          if (onDelete != null) {
                              OutlinedButton(
                                  onClick = onDelete,
                                  border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                                  colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                                  shape = RoundedCornerShape(8.dp),
                                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                              ) {
                                  Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                  Spacer(modifier = Modifier.width(4.dp))
                                  Text("Delete", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                              }
                          }
                      }
                  }
              }
          }
          // Host Management for My Room filter & Custom Room profiles: View Candidates only
          Button(
              onClick = { onViewCandidatesClick?.invoke() },
              modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("host_view_candidates_${profile.id}"),
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant,
                  contentColor = MaterialTheme.colorScheme.onSurface
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              contentPadding = PaddingValues(horizontal = 12.dp)
          ) {
              Icon(
                  imageVector = Icons.Default.Groups,
                  contentDescription = "View Candidates",
                  modifier = Modifier.size(18.dp),
                  tint = MaterialTheme.colorScheme.primary
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                  text = "Candidates ($candidateCountBadge)",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
              )
          }
      } else if (!isOwnRoom) {
          val isHostViewingInBrowse = isHostUser && !isOwnRoom
          val effectiveEnabled = if (isHostViewingInBrowse || isJoined) true else buttonEnabled
          val effectiveContainerColor = when {
              isHostViewingInBrowse -> MaterialTheme.colorScheme.surfaceVariant
              isJoined -> SuccessGreen
              else -> SuccessGreen
          }
          val effectiveTextColor = when {
              isHostViewingInBrowse -> MaterialTheme.colorScheme.onSurface
              isJoined -> Color.White
              buttonEnabled -> Color.White
              isRoomLocked -> MaterialTheme.colorScheme.error
              else -> MaterialTheme.colorScheme.onSurfaceVariant
          }
          Button(
            onClick = onJoinClick,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("join_match_${profile.id}"),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = effectiveContainerColor,
                contentColor = effectiveTextColor,
                disabledContainerColor = if (isRoomLocked) MaterialTheme.colorScheme.error.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = if (isRoomLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            ),
            enabled = effectiveEnabled
          ) {
            val buttonText = when {
                isHostViewingInBrowse -> "MY ROOM"
                isJoined -> "JOINED ✓"
                isCandidateLimitReached -> "ROOM FULL (7/7)"
                isRoomFull -> "ROOM FULL"
                else -> "JOIN ROOM"
            }
            if (isRoomLocked && !isJoined && !isHostViewingInBrowse) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(6.dp))
            } else if (isJoined) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(buttonText, fontWeight = FontWeight.Bold, color = effectiveTextColor, style = MaterialTheme.typography.labelLarge)
          }
      }
    }
  }
}

@Composable
fun MatchDetailsDialog(
  profile: CustomProfile,
  isAdmin: Boolean = false,
  userApplication: CustomProfileApplication? = null,
  onChatClick: (() -> Unit)? = null,
  onDismiss: () -> Unit,
  onProceed: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .fillMaxHeight(0.9f),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.background
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = profile.name.ifBlank { "${profile.game} Room" }.uppercase(),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${profile.game} • ${profile.category} Custom Room",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }

        // Scrollable Content
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          val isSkillZoneRoom = profile.category.equals("Skill Zone", ignoreCase = true)

          if (isSkillZoneRoom && profile.imageUrl.isNotBlank()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
              coil.compose.AsyncImage(
                model = profile.imageUrl,
                contentDescription = "${profile.name} photo banner",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
              )
            }
          }

          // Tags
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            SmallTag(icon = Icons.Default.SportsEsports, text = profile.game)
            if (profile.category.isNotBlank()) {
              SmallTag(icon = Icons.Default.MilitaryTech, text = profile.category)
            }
            if (!isSkillZoneRoom && profile.mode.isNotBlank()) {
              SmallTag(icon = Icons.Default.Public, text = profile.mode)
            }
            if (!isSkillZoneRoom && profile.type.isNotBlank()) {
              SmallTag(icon = Icons.Default.Groups, text = profile.type)
            }
          }

          val ruleHighlightRed = if (isSystemInDarkTheme()) RuleHighlightRedDark else RuleHighlightRedLight

          // Tournament Rules & Policy (Shown first before other room info)
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, ruleHighlightRed.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("custom_room_rules_card")
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.Shield,
                  contentDescription = null,
                  tint = ruleHighlightRed,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Custom Room Rules & Regulations",
                  fontWeight = FontWeight.Bold,
                  style = MaterialTheme.typography.titleMedium,
                  color = ruleHighlightRed
                )
              }

              Text(
                text = "Mandatory fair play and tournament guidelines for all participants:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

              CustomRoomRuleRow(
                icon = Icons.Default.SportsEsports,
                title = "1. Exact Game UID Required",
                desc = "You must enter and play with the exact Free Fire UID submitted during registration. Playing with an alternate or unverified account results in immediate disqualification with no refund."
              )

              CustomRoomRuleRow(
                icon = Icons.Default.VerifiedUser,
                title = "2. Strict Fair Play & Anti-Cheat",
                desc = "Zero tolerance for aimbots, scripts, config modding, speed hacks, macros, or PC emulator tools. Violations result in an immediate permanent ban and forfeiture of entry fee."
              )

              CustomRoomRuleRow(
                icon = Icons.Default.AccessTime,
                title = "3. Timely Room Entry",
                desc = "Room ID and Password will be provided by the host. Players must join within 10 minutes of schedule. Late or absent players forfeit their registered slot."
              )

              CustomRoomRuleRow(
                icon = Icons.Default.CheckCircle,
                title = "4. Scoreboard Screenshot Mandatory",
                desc = "Both players/teams must capture a clear uncropped screenshot of the post-match summary scoreboard (showing kills, placement, and UIDs) for winner payout and dispute verification."
              )

              CustomRoomRuleRow(
                icon = Icons.Default.Lock,
                title = "5. Escrow Protection & Guaranteed Payout",
                desc = "All entry fees are held securely in tournament escrow. Payouts are credited directly to winners upon match completion and automated/admin verification."
              )

              CustomRoomRuleRow(
                icon = Icons.Default.Public,
                title = "6. Network & Fair Play Policy",
                desc = "Players are responsible for their network connection. Matches will not be replayed or refunded due to personal device or internet disconnection."
              )
            }
          }

          // Room Information
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("custom_room_info_card")
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
               Row(
                 verticalAlignment = Alignment.CenterVertically,
                 modifier = Modifier.padding(bottom = 12.dp)
               ) {
                 Icon(
                   Icons.Default.Info,
                   contentDescription = null,
                   tint = MaterialTheme.colorScheme.primary,
                   modifier = Modifier.size(20.dp)
                 )
                 Spacer(modifier = Modifier.width(8.dp))
                 Text(
                   text = "Room Information",
                   fontWeight = FontWeight.Bold,
                   style = MaterialTheme.typography.titleMedium,
                   color = MaterialTheme.colorScheme.onSurface
                 )
               }
               HorizontalDivider(
                 color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                 modifier = Modifier.padding(bottom = 8.dp)
               )
               MatchDetailRow("Room Name", profile.name.ifBlank { "Custom Room" })
               val hostDisplay = profile.hostActualName.ifBlank { profile.name }
               MatchDetailRow("Host", hostDisplay)
               if (!isSkillZoneRoom && profile.type.isNotBlank()) {
                 MatchDetailRow("Type", profile.type)
               }
               if (!isSkillZoneRoom && profile.mode.isNotBlank()) {
                 MatchDetailRow("Mode", profile.mode)
               }
               if (!isSkillZoneRoom || profile.gun.isNotBlank()) {
                 MatchDetailRow(
                   label = when {
                     isSkillZoneRoom -> "Gun Name"
                     profile.gun == "Lone Wolf" -> "Game"
                     else -> "Gun Rules"
                   },
                   value = profile.gun.ifBlank { "Any" }
                 )
               }
               MatchDetailRow("Level Required", "Min ${profile.level.ifBlank { "51" }} (Minimum 51 required)")
               MatchDetailRow("Schedule", "${formatMatchDisplayDate(profile.day).ifBlank { profile.day }} at ${profile.time}")
               val totalSlots = if (profile.totalPlayers.isNotBlank()) profile.totalPlayers else "7"
               MatchDetailRow("Players / Slots", "${profile.candidateCount} / $totalSlots Players")
               if (profile.description.isNotBlank()) {
                 Spacer(modifier = Modifier.height(8.dp))
                 HorizontalDivider(
                   color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                   modifier = Modifier.padding(bottom = 8.dp)
                 )
                 Text(
                   text = "Description",
                   style = MaterialTheme.typography.labelMedium,
                   color = MaterialTheme.colorScheme.onSurfaceVariant
                 )
                 Spacer(modifier = Modifier.height(4.dp))
                 Text(
                   text = profile.description,
                   style = MaterialTheme.typography.bodyMedium,
                   color = MaterialTheme.colorScheme.onSurface
                 )
               }
            }
          }

          // Prize Distribution
          val singleEntry = profile.payout.toIntOrNull() ?: 0
          val multiplier = when (profile.type) { "2VS2" -> 4; "4VS4" -> 8; else -> 2 }
          val totalPrizePool = if (profile.prizePool.isNotBlank() && profile.prizePool != "0") {
              profile.prizePool.toIntOrNull() ?: (singleEntry * multiplier)
          } else {
              singleEntry * multiplier
          }

          val isSkillZoneNoPayout = profile.category.equals("Skill Zone", ignoreCase = true) && singleEntry == 0 && totalPrizePool == 0

          if (!isSkillZoneNoPayout && (totalPrizePool > 0 || (profile.prizePool.isNotBlank() && profile.prizePool != "0") || singleEntry > 0)) {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("custom_room_prize_card")
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = TrophyGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Prize Distribution", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                  }
                  Text("Pool: ₹$totalPrizePool", fontWeight = FontWeight.Bold, color = TrophyGold, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Entry Fee", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(if (profile.payout == "0" || profile.payout.isBlank()) "Free" else "₹${profile.payout}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                }
                if (profile.perKill.isNotBlank() && profile.perKill != "0") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Per Kill Bounty", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("₹${profile.perKill}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  "All entry fees and prizes are held securely in tournament escrow and distributed to winners upon match completion and screenshot verification.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }

          // Candidate Registered Status & Room Credentials (if already joined)
          if (userApplication != null) {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth().testTag("custom_room_joined_status_card")
            ) {
              val context = androidx.compose.ui.platform.LocalContext.current
              val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Joined as Candidate", fontWeight = FontWeight.Bold, color = SuccessGreen)
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    if (onChatClick != null) {
                      Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                          .size(28.dp)
                          .clip(androidx.compose.foundation.shape.CircleShape)
                          .clickable { onChatClick() }
                          .testTag("details_candidate_chat_button_${userApplication.id}")
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Chat with Host",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                          )
                        }
                      }
                    }
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = SuccessGreen.copy(alpha = 0.2f)
                    ) {
                      Text(
                        text = userApplication.status.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SuccessGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Name: ${userApplication.candidateName} • UID: ${userApplication.uid}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface
                )
                if (!userApplication.roomId.isNullOrBlank() && !userApplication.roomPassword.isNullOrBlank()) {
                  Spacer(modifier = Modifier.height(10.dp))
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                  Spacer(modifier = Modifier.height(10.dp))
                  Text("Room Credentials Broadcasted:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                  Spacer(modifier = Modifier.height(6.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Surface(
                      modifier = Modifier
                        .weight(1f)
                        .clickable {
                          userApplication.roomId?.let { id ->
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(id))
                            android.widget.Toast.makeText(context, "Room ID copied", android.widget.Toast.LENGTH_SHORT).show()
                          }
                        },
                      shape = RoundedCornerShape(8.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                      Column(modifier = Modifier.padding(8.dp)) {
                        Text("Room ID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(userApplication.roomId ?: "", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                      }
                    }
                    Surface(
                      modifier = Modifier
                        .weight(1f)
                        .clickable {
                          userApplication.roomPassword?.let { pw ->
                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(pw))
                            android.widget.Toast.makeText(context, "Password copied", android.widget.Toast.LENGTH_SHORT).show()
                          }
                        },
                      shape = RoundedCornerShape(8.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                      Column(modifier = Modifier.padding(8.dp)) {
                        Text("Password", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(userApplication.roomPassword ?: "", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                      }
                    }
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
        }

        // Bottom Sticky Bar
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth()
        ) {
          val singleEntry = profile.payout.toIntOrNull() ?: 0
          val multiplier = when (profile.type) { "2VS2" -> 4; "4VS4" -> 8; else -> 2 }
          val totalPrizePool = if (profile.prizePool.isNotBlank() && profile.prizePool != "0") {
              profile.prizePool.toIntOrNull() ?: (singleEntry * multiplier)
          } else {
              singleEntry * multiplier
          }

          val isSkillZoneNoPayoutBar = profile.category.equals("Skill Zone", ignoreCase = true) && singleEntry == 0 && totalPrizePool == 0

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              if (isSkillZoneNoPayoutBar) {
                Text(
                  text = "Min Level: LV ${profile.level.ifBlank { "51" }}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = profile.game.ifBlank { "Skill Zone" },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = ElectricIndigo
                )
              } else {
                Text(
                  text = "Entry Fee: ${if (profile.payout == "0" || profile.payout.isBlank()) "Free" else "₹${profile.payout}"}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = "Prize Payout: ₹$totalPrizePool",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = TrophyGold
                )
              }
            }
            if (isAdmin) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "ADMINISTRATOR VIEW",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            } else {
              val isLocked = profile.candidateCount >= 7
              val isJoined = userApplication != null
              val buttonText = when {
                  isJoined -> "JOINED ✓"
                  profile.candidateCount >= 7 -> "ROOM FULL (7/7)"
                  else -> "JOIN ROOM"
              }
              Button(
                onClick = onProceed,
                enabled = !isLocked && !isJoined,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SuccessGreen,
                    disabledContainerColor = if (isJoined) SuccessGreen else if (isLocked) MaterialTheme.colorScheme.error.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = if (isJoined) Color.White else if (isLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.testTag("dialog_join_room_button")
              ) {
                Icon(
                  if (isJoined) Icons.Default.CheckCircle else if (isLocked) Icons.Default.Lock else Icons.Default.SportsEsports,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(buttonText, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SmallTag(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
  Row(
    modifier = Modifier
      .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
      .padding(horizontal = 8.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.width(4.dp))
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
fun InfoCard(
  modifier: Modifier = Modifier,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  value1: String,
  value2: String
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    shape = RoundedCornerShape(12.dp)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(value1, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
      Spacer(modifier = Modifier.height(2.dp))
      Text(value2, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
fun CustomRoomRuleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    val highlightRed = if (isSystemInDarkTheme()) RuleHighlightRedDark else RuleHighlightRedLight
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(highlightRed.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = highlightRed,
                modifier = Modifier.size(15.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = highlightRed
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MatchDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value, 
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), 
            color = MaterialTheme.colorScheme.onSurface, 
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

@Composable
fun SubmitSummaryDialog(
    profile: CustomProfile,
    onDismiss: () -> Unit
) {
    val entryFee = profile.payout.toIntOrNull() ?: 0
    val totalFund = profile.joinedPlayers * entryFee
    val prizePool = profile.prizePool.toIntOrNull() ?: 0
    val perKillStr = profile.perKill.trim()
    val hasPerKill = perKillStr.isNotEmpty() && perKillStr != "0" && perKillStr.toIntOrNull() != 0
    
    val perKillAllocation = if (hasPerKill) (totalFund * 0.20).toInt() else 0
    val profit = totalFund - prizePool - perKillAllocation

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Match Financial Summary", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Room: ${profile.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(16.dp))
                
                MatchDetailRow("Entry Fee", "₹$entryFee")
                MatchDetailRow("Joined Players", "${profile.joinedPlayers} / ${profile.totalPlayers}")
                androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Collected Fund", fontWeight = FontWeight.Bold)
                    Text("₹$totalFund", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Prize Pool Set", color = AlertRed)
                    Text("- ₹$prizePool", color = AlertRed, fontWeight = FontWeight.SemiBold)
                }
                
                if (hasPerKill) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Per Kill (20% of Fund)", color = AlertRed)
                        Text("- ₹$perKillAllocation", color = AlertRed, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Paid according to player kills",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                
                androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                val profitColor = if (profit >= 0) SuccessGreen else AlertRed
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net Profit", fontWeight = FontWeight.Bold, color = profitColor)
                    Text("₹$profit", fontWeight = FontWeight.Bold, color = profitColor)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
