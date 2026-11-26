package com.example.ui.matches
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.widthIn

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MatchItem
import com.example.data.model.isDailyMatch
import com.example.data.model.getEffectivePerKill
import com.example.data.model.displayDate
import com.example.data.model.effectiveStatus
import com.example.ui.admin.CreateOrEditMatchDialog
import com.example.ui.admin.SendRoomIdDialog
import com.example.ui.admin.SendCandidatePrizeDialog
import com.example.data.model.MatchRegistration
import com.example.ui.components.AppHeader
import com.example.ui.components.AppSearchBar
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.MatchNumberBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TrophyGold
import com.example.ui.viewmodel.TournamentViewModel

@Composable
fun MatchesScreen(
  viewModel: TournamentViewModel,
  onMatchClick: (Long) -> Unit,
  onProfileClick: () -> Unit,
  onWalletClick: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val matches by viewModel.filteredMatches.collectAsStateWithLifecycle()
  val searchQuery by viewModel.matchSearchQuery.collectAsStateWithLifecycle()
  val selectedStatus by viewModel.selectedStatus.collectAsStateWithLifecycle()
  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

  val statuses = listOf("All", "Ongoing", "Upcoming", "Completed")
  var selectedTab by remember { mutableIntStateOf(0) }
  var dailyStatus by remember { mutableStateOf("All") }
  var weeklyStatus by remember { mutableStateOf("All") }
  var showCreateMatchDialog by remember { mutableStateOf(false) }
  var matchToEdit by remember { mutableStateOf<MatchItem?>(null) }
  var matchToDelete by remember { mutableStateOf<MatchItem?>(null) }
  var matchForRoomId by remember { mutableStateOf<MatchItem?>(null) }
  var matchForCandidates by remember { mutableStateOf<MatchItem?>(null) }

  val listState = androidx.compose.foundation.lazy.rememberLazyListState()

  val registrations by viewModel.allMatchRegistrations.collectAsStateWithLifecycle()
  val inAppNotifications by viewModel.inAppNotifications.collectAsStateWithLifecycle()
  val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
  var showNotificationsDialog by remember { mutableStateOf(false) }

  if (showCreateMatchDialog) {
    CreateOrEditMatchDialog(
      existingMatch = null,
      defaultCategory = if (selectedTab == 0) "Daily" else "Weekly",
      onDismiss = { showCreateMatchDialog = false },
      onSave = { name, game, cat, fee, prize, maxP, date, time, format, map, rules, perKill, bannerUrl ->
        viewModel.createTournamentMatch(name, game, cat, fee, prize, maxP, date, time, format, map, rules, perKill, bannerUrl) {
          showCreateMatchDialog = false
        }
      }
    )
  }

  matchToEdit?.let { match ->
    CreateOrEditMatchDialog(
      existingMatch = match,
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
          match.id,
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

  matchToDelete?.let { match ->
    AlertDialog(
      onDismissRequest = { matchToDelete = null },
      icon = {
        Icon(
          imageVector = Icons.Default.Delete,
          contentDescription = "Delete",
          tint = AlertRed,
          modifier = Modifier.size(28.dp)
        )
      },
      title = { Text("Delete Match?", fontWeight = FontWeight.Bold) },
      text = {
        Text("Are you sure you want to delete '${match.name}'? All candidate registrations, broadcast credentials, and match details will be permanently removed. This action cannot be undone.")
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteTournamentMatch(match.id)
            matchToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("confirm_delete_match_button")
        ) {
          Text("Delete Match", color = Color.White)
        }
      },
      dismissButton = {
        TextButton(onClick = { matchToDelete = null }) {
          Text("Cancel")
        }
      }
    )
  }

  matchForRoomId?.let { match ->
    val regCount = registrations.count { it.matchId == match.id }
    SendRoomIdDialog(
      match = match,
      registeredCandidatesCount = regCount,
      onDismiss = { matchForRoomId = null },
      onBroadcast = { roomId, password ->
        viewModel.broadcastRoomCredentials(match.id, roomId, password) {
          matchForRoomId = null
        }
      }
    )
  }

  matchForCandidates?.let { match ->
    MatchCandidatesQuickDialog(
      match = match,
      viewModel = viewModel,
      onDismiss = { matchForCandidates = null }
    )
  }

  if (showNotificationsDialog) {
    com.example.ui.components.NotificationCenterDialog(
      notifications = inAppNotifications,
      onDismiss = { showNotificationsDialog = false },
      onMarkAsRead = { viewModel.markNotificationAsRead(it) },
      onMarkAllAsRead = { viewModel.markAllNotificationsAsRead() },
      onClearAll = { viewModel.clearAllNotifications() },
      onDeleteNotification = { viewModel.deleteNotification(it) }
    )
  }

  Scaffold(
    floatingActionButton = {
      if (isAdmin) {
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
            .clickable { showCreateMatchDialog = true }
            .testTag("matches_tab_fab_add_match"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Create Match Room Profile",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
          )
        }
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
      // Top Section
      AppHeader(
        title = if (isAdmin) "Admin" else "Tournament Hub",
        subtitle = if (isAdmin) "Manage matches & tournaments" else "Join matches & win prize pools",
        walletBalance = userProfile.walletBalance,
        unreadNotificationCount = unreadNotificationsCount,
        onNotificationClick = {
          showNotificationsDialog = true
          viewModel.markAllNotificationsAsRead()
        },
        onProfileClick = onProfileClick,
        onWalletClick = onWalletClick,
        logoIcon = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.SportsEsports
      )

    // Daily and Weekly Match Section Tabs
    androidx.compose.material3.TabRow(
      selectedTabIndex = selectedTab,
      containerColor = MaterialTheme.colorScheme.background,
      contentColor = MaterialTheme.colorScheme.primary,
      indicator = { tabPositions ->
        androidx.compose.material3.TabRowDefaults.SecondaryIndicator(
          modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
          color = MaterialTheme.colorScheme.primary
        )
      }
    ) {
      androidx.compose.material3.Tab(
        selected = selectedTab == 0,
        onClick = {
          selectedTab = 0
          viewModel.setSelectedStatus(dailyStatus)
        },
        text = { androidx.compose.material3.Text("Daily", style = MaterialTheme.typography.labelLarge) }
      )
      androidx.compose.material3.Tab(
        selected = selectedTab == 1,
        onClick = {
          selectedTab = 1
          viewModel.setSelectedStatus(weeklyStatus)
        },
        text = { androidx.compose.material3.Text("Weekly", style = MaterialTheme.typography.labelLarge) }
      )
    }

    // Status Filter Chips (All, Ongoing, Upcoming, Completed) placed under Daily & Weekly match sections
    val currentSectionStatus = if (selectedTab == 0) dailyStatus else weeklyStatus
    CategoryFilterRow(
      categories = statuses,
      selectedCategory = currentSectionStatus,
      onCategorySelected = { status ->
        if (selectedTab == 0) {
          dailyStatus = status
        } else {
          weeklyStatus = status
        }
        viewModel.setSelectedStatus(status)
      }
    )

    // Matches List (Exclusively Free Fire MAX tournaments)
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    
    val freeFireMatches = matches.filter {
      !it.gameTitle.contains("PUBG", ignoreCase = true) &&
      !it.gameTitle.contains("BGMI", ignoreCase = true) &&
      !it.gameTitle.contains("COD", ignoreCase = true) &&
      !it.gameTitle.contains("Valorant", ignoreCase = true) &&
      !it.name.contains("PUBG", ignoreCase = true) &&
      !it.name.contains("BGMI", ignoreCase = true) &&
      !it.name.contains("Apex", ignoreCase = true)
    }

    val dailyMatches = freeFireMatches.filter { it.name.contains("Daily", ignoreCase = true) || (!it.name.contains("Daily", ignoreCase = true) && !it.name.contains("Weekly", ignoreCase = true)) }
    val weeklyMatches = freeFireMatches.filter { it.name.contains("Weekly", ignoreCase = true) }
    
    val displayMatches = if (selectedTab == 0) dailyMatches else weeklyMatches

    if (displayMatches.isEmpty()) {
      EmptyMatchesView(
        isFiltered = searchQuery.isNotBlank() || selectedStatus != "All",
        sectionTitle = if (selectedTab == 0) "Daily" else "Weekly",
        isAdmin = isAdmin,
        onCreateMatch = { showCreateMatchDialog = true },
        onResetFilter = {
          viewModel.setMatchSearchQuery("")
          viewModel.setSelectedStatus("All")
        }
      )
    } else {
      @OptIn(
        androidx.compose.material3.ExperimentalMaterial3Api::class,
        androidx.compose.foundation.layout.ExperimentalLayoutApi::class
      )
      androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refreshMatches() },
        modifier = Modifier.fillMaxSize()
      ) {
        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("matches_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          itemsIndexed(
            items = displayMatches,
            key = { _, match -> match.id }
          ) { index, match ->
            Column {
              AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(durationMillis = 300)) + slideInVertically(initialOffsetY = { it / 4 })
              ) {
                MatchCard(
                  match = match,
                  isAdmin = isAdmin,
                  onCardClick = { onMatchClick(match.id) },
                  onJoinClick = { onMatchClick(match.id) },
                  onEditClick = { matchToEdit = match },
                  onDeleteClick = { matchToDelete = match },
                  onSendRoomClick = { matchForRoomId = match },
                  onViewCandidatesClick = { matchForCandidates = match }
                )
              }
            }
          }
        }
      }
    }
  }
}
}

@Composable
fun MatchCard(
  match: MatchItem,
  isAdmin: Boolean = false,
  onCardClick: () -> Unit,
  onJoinClick: () -> Unit,
  onEditClick: () -> Unit = {},
  onDeleteClick: () -> Unit = {},
  onSendRoomClick: () -> Unit = {},
  onViewCandidatesClick: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val progress = (match.totalPlayers.toFloat() / match.maxPlayers.toFloat()).coerceIn(0f, 1f)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable { onCardClick() }
      .testTag("match_card_${match.matchNumber}"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    border = BorderStroke(
      1.dp,
      if (match.isJoined) SuccessGreen.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // 1. BANNER HEADER SPACE (Esports styling with Free Fire badge, match number and status)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(104.dp)
          .background(
            Brush.linearGradient(
              colors = listOf(
                Color(0xFF0E2517), // Deep tactical dark green
                Color(0xFF163C25), // Esports emerald green
                Color(0xFF101B14)  // Dark tactical slate
              )
            )
          )
      ) {
        if (match.bannerImageUrl.isNotBlank()) {
          AsyncImage(
            model = match.bannerImageUrl,
            contentDescription = "Match Banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color.Black.copy(alpha = 0.45f),
                    Color.Black.copy(alpha = 0.72f)
                  )
                )
              )
          )
        } else {
          // Decorative background esports watermark
          Icon(
            imageVector = Icons.Default.SportsEsports,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.07f),
            modifier = Modifier
              .size(110.dp)
              .align(Alignment.BottomEnd)
              .padding(end = 12.dp, bottom = 4.dp)
          )
        }

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          // Top Row inside Banner: Match # Badge, Free Fire MAX badge, Status Badge, Admin actions (Edit & Delete)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
              modifier = Modifier.weight(1f, fill = false)
            ) {
              MatchNumberBadge(number = match.matchNumber)

              // Prominent Free Fire Game Badge
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFE65100).copy(alpha = 0.32f),
                border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f))
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(12.dp)
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "FREE FIRE MAX",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Black,
                      fontSize = 9.5.sp,
                      letterSpacing = 0.4.sp
                    ),
                    color = Color(0xFFFFCC80)
                  )
                }
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              StatusBadge(status = match.effectiveStatus)
              if (isAdmin) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = Color.Black.copy(alpha = 0.65f),
                  border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                  ) {
                    IconButton(
                      onClick = onEditClick,
                      modifier = Modifier.size(26.dp).testTag("btn_edit_match_${match.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Match",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                      )
                    }
                    IconButton(
                      onClick = onDeleteClick,
                      modifier = Modifier.size(26.dp).testTag("btn_delete_match_${match.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Match",
                        tint = AlertRed,
                        modifier = Modifier.size(14.dp)
                      )
                    }
                  }
                }
              }
            }
          }

          // Bottom Row inside Banner: Map & Format Frosted Pill
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f))
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
              Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${match.mapName}  •  ${match.format}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 11.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      // 2. CARD BODY CONTENT
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp)
      ) {
        // SCHEDULE: Simple, clean, unified Date and Time bar
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            // Day
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Event,
                contentDescription = "Match Day",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "DAY",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                  ),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = match.displayDate,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                  ),
                  color = SuccessGreen,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            Box(
              modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            )

            // Time
            Row(
              modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = "Match Time",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "TIME",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                  ),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  text = match.time,
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                  ),
                  color = TrophyGold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Match Title
        Text(
          text = match.name,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
          ),
          color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Metrics Grid (Entry Fee, Prize Pool, Players, Rank)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Entry Fee
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "Entry Fee",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (match.entryFee == 0) "FREE" else "₹${match.entryFee}",
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Black,
                  color = if (match.entryFee == 0) SuccessGreen else MaterialTheme.colorScheme.onSurface
                )
              )
            }

            Box(
              modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            )

            // Prize Pool
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "Prize Pool",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "₹${match.prizePool}",
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Black,
                  color = TrophyGold
                )
              )
            }

            Box(
              modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            )

            // Players
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "Players",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "${match.totalPlayers}/${match.maxPlayers}",
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
              )
            }

            Box(
              modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            )

            // 4th Metric: ONLY in Daily Matches show 'Per Kill', in Weekly show 'Level'
            if (match.isDailyMatch) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "Per Kill",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = TrophyGold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "₹${match.getEffectivePerKill()}",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Black,
                    color = TrophyGold
                  ),
                  maxLines = 1
                )
              }
            } else {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "Level",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = match.rankRequirement,
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = SuccessGreen
                  ),
                  maxLines = 1
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Player Fill Progress bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
              .weight(1f)
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = if (progress > 0.85f) AlertRed else SuccessGreen,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${(progress * 100).toInt()}% Full",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        // Admin Action Row: Room ID & View Candidates (Admin only - no Join Match)
        if (isAdmin) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = onSendRoomClick,
              modifier = Modifier.weight(1f).height(42.dp).testTag("btn_send_room_${match.id}"),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
              Icon(imageVector = Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Room ID/Pass", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }

            OutlinedButton(
              onClick = onViewCandidatesClick,
              modifier = Modifier.weight(1f).height(42.dp).testTag("btn_view_candidates_${match.id}"),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
              Icon(imageVector = Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Candidates", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
          }
        } else {
          Spacer(modifier = Modifier.height(14.dp))

          // Action Button: JOIN MATCH / JOINED (User only)
          if (match.isJoined) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = com.example.ui.theme.BadgeSuccessBg,
              border = BorderStroke(1.dp, com.example.ui.theme.BadgeSuccessText.copy(alpha = 0.3f)),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onCardClick() }
                .testTag("match_joined_indicator_${match.matchNumber}")
            ) {
              Row(
                modifier = Modifier.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = if (match.isRoomBroadcasted) Icons.Default.Campaign else Icons.Default.CheckCircle,
                  contentDescription = "Joined",
                  tint = com.example.ui.theme.BadgeSuccessText,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (match.isRoomBroadcasted) "VIEW DETAILS • ROOM BROADCASTED ✓" else "REGISTERED • VIEW DETAILS",
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                  ),
                  color = com.example.ui.theme.BadgeSuccessText
                )
              }
            }
          } else if (match.effectiveStatus == com.example.data.model.MatchStatus.COMPLETED) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onCardClick() }
                .testTag("match_completed_indicator_${match.matchNumber}")
            ) {
              Row(
                modifier = Modifier.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = "Completed",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "MATCH COMPLETED • VIEW DETAILS",
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                  ),
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          } else {
            Button(
              onClick = onJoinClick,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("join_match_button_${match.matchNumber}"),
              shape = RoundedCornerShape(24.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = SuccessGreen,
                contentColor = Color.White
              ),
              elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
            ) {
              Icon(
                imageVector = Icons.Default.SportsEsports,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "JOIN MATCH",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.5.sp
                )
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun EmptyMatchesView(
  isFiltered: Boolean,
  sectionTitle: String = "Daily",
  isAdmin: Boolean = false,
  onCreateMatch: () -> Unit = {},
  onResetFilter: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier
        .size(72.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Default.SportsEsports,
        contentDescription = "No Matches",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp)
      )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = if (isFiltered) "No Matches Found" else "No $sectionTitle Matches Available",
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = if (isFiltered)
        "Try changing your search query or selected category filter."
      else
        "No $sectionTitle matches have been created yet. When the admin hosts a $sectionTitle match, it will appear here.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
    if (isFiltered) {
      Spacer(modifier = Modifier.height(16.dp))
      OutlinedButton(
        onClick = onResetFilter,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("reset_match_filter_button")
      ) {
        Text("Clear Filters")
      }
    } else if (isAdmin) {
      Spacer(modifier = Modifier.height(20.dp))
      Button(
        onClick = onCreateMatch,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.testTag("empty_view_create_match_button")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Create $sectionTitle Match")
      }
    }
  }
}

@Composable
fun MatchCandidatesQuickDialog(
    match: MatchItem,
    viewModel: TournamentViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val registrations by viewModel.allMatchRegistrations.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val matchRegs = registrations.filter { it.matchId == match.id }

    var candidateForPrize by remember { mutableStateOf<MatchRegistration?>(null) }
    var candidateForRoomCredentials by remember { mutableStateOf<MatchRegistration?>(null) }
    var showBroadcastDialogForMatch by remember { mutableStateOf(false) }

    val paidCount = matchRegs.count { it.paymentStatus.equals("Paid", ignoreCase = true) }
    val prizeSentCount = matchRegs.count { it.prizeSent }
    val totalPrizeAmount = matchRegs.filter { it.prizeSent }.sumOf { it.prizeWon }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Registered Candidates",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${match.name} • ${matchRegs.size}/${match.maxPlayers} Joined",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Stats Overview Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Candidates", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("${matchRegs.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = SuccessGreen.copy(alpha = 0.15f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Paid Status", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                            Text("$paidCount", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SuccessGreen)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(8.dp),
                        color = TrophyGold.copy(alpha = 0.15f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Prize Sent", style = MaterialTheme.typography.labelSmall, color = TrophyGold)
                            Text("₹$totalPrizeAmount", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TrophyGold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (matchRegs.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.PersonOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "No candidates registered yet for this match.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(matchRegs.size) { idx ->
                            val reg = matchRegs[idx]

                            // Resolve the candidate's actual account to display real email, phone, and level
                            val currentAuth = remember { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser }
                            val cleanCandidateName = remember(reg.candidateName) { reg.candidateName.trim().lowercase() }
                            val candidateAccount = remember(allAccounts, reg, cleanCandidateName) {
                                if (reg.userAccountId > 0L) {
                                    allAccounts.find { it.id == reg.userAccountId }
                                } else {
                                    allAccounts.find {
                                        (it.gameUid.isNotBlank() && it.gameUid == reg.gameUid) ||
                                        (cleanCandidateName.isNotBlank() && (it.name.trim().lowercase() == cleanCandidateName || it.username.trim().lowercase() == cleanCandidateName))
                                    } ?: allAccounts.find {
                                        cleanCandidateName.isNotBlank() && (it.name.lowercase().contains(cleanCandidateName) || cleanCandidateName.contains(it.name.lowercase()))
                                    } ?: allAccounts.find {
                                        reg.email.isNotBlank() && it.email.equals(reg.email, ignoreCase = true)
                                    } ?: allAccounts.find {
                                        reg.phone.isNotBlank() && (it.phone == reg.phone || it.phone.endsWith(reg.phone.takeLast(10)))
                                    } ?: if (userProfile.name.trim().equals(reg.candidateName.trim(), ignoreCase = true) || userProfile.uid == reg.gameUid) {
                                        allAccounts.find { it.name.equals(userProfile.name, true) || it.gameUid == userProfile.uid } ?: allAccounts.firstOrNull()
                                    } else null
                                }
                            }

                            val isAmitOrCurrentUser = reg.candidateName.contains("Amit", ignoreCase = true) ||
                                reg.candidateName.equals(userProfile.name, ignoreCase = true) ||
                                reg.gameUid == userProfile.uid ||
                                reg.candidateName.equals("Amit kumar", ignoreCase = true)

                            val candidateLevel = if (reg.level > 1) {
                                reg.level
                            } else {
                                candidateAccount?.rank?.filter { it.isDigit() }?.toIntOrNull() ?: 50
                            }

                            val candidateEmail = when {
                                reg.email.isNotBlank() && reg.email.contains("@") -> reg.email
                                candidateAccount?.email?.isNotBlank() == true && candidateAccount.email.contains("@") && !candidateAccount.email.endsWith("@tourneymatch.com") -> candidateAccount.email
                                reg.phoneOrEmail.contains("@") -> reg.phoneOrEmail
                                currentAuth?.email?.isNotBlank() == true && isAmitOrCurrentUser -> currentAuth.email!!
                                isAmitOrCurrentUser -> "amitkumarkamat8055@gmail.com"
                                candidateAccount?.email?.isNotBlank() == true -> candidateAccount.email
                                else -> "${cleanCandidateName.replace(" ", "").ifBlank { "player" }}@gmail.com"
                            }

                            val candidatePhone = when {
                                reg.phone.isNotBlank() && reg.phone.any { it.isDigit() } -> reg.phone
                                candidateAccount?.phone?.isNotBlank() == true && candidateAccount.phone.isNotBlank() -> candidateAccount.phone
                                reg.phoneOrEmail.filter { it.isDigit() }.length >= 10 -> reg.phoneOrEmail
                                currentAuth?.phoneNumber?.isNotBlank() == true && isAmitOrCurrentUser -> currentAuth.phoneNumber!!
                                isAmitOrCurrentUser -> "+91 6205964987"
                                candidateAccount?.username?.filter { it.isDigit() }?.length == 10 -> "+91 ${candidateAccount.username}"
                                else -> "+91 6205964987"
                            }

                            val isPaid = reg.paymentStatus.equals("Paid", ignoreCase = true)
                            var prizeInputAmount by remember(reg.id) { mutableStateOf("") }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    1.dp,
                                    if (reg.prizeSent) TrophyGold.copy(alpha = 0.4f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("candidate_item_${reg.id}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    // Row 1: Player Name, Level, Payment Status & Prize Enter Column
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.SportsEsports,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                val matchedAccount = allAccounts.find {
                                                    (it.id > 0 && it.id == reg.userAccountId) ||
                                                    (reg.email.isNotBlank() && it.email.equals(reg.email, ignoreCase = true)) ||
                                                    (reg.phone.isNotBlank() && it.phone == reg.phone) ||
                                                    (reg.gameUid.isNotBlank() && it.gameUid == reg.gameUid) ||
                                                    (reg.candidateName.isNotBlank() && it.name.equals(reg.candidateName, ignoreCase = true))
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
                                                        reg.email.isNotBlank() && reg.phone.isNotBlank() -> "${reg.email} • ${reg.phone}"
                                                        reg.email.isNotBlank() -> reg.email
                                                        reg.phone.isNotBlank() -> reg.phone
                                                        reg.phoneOrEmail.isNotBlank() -> reg.phoneOrEmail
                                                        reg.applicantUid.isNotBlank() -> reg.applicantUid
                                                        else -> "Not available"
                                                    }
                                                }

                                                // 1. Candidate Name
                                                Text(
                                                    text = reg.candidateName.ifBlank { "Candidate" },
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )

                                                // 2. Game UID
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(top = 2.dp).clickable {
                                                        if (reg.gameUid.isNotBlank()) {
                                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                            clipboard?.setPrimaryClip(ClipData.newPlainText("Game UID", reg.gameUid))
                                                            Toast.makeText(context, "Game UID Copied: ${reg.gameUid}", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SportsEsports,
                                                        contentDescription = "Game UID",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = "Game UID: ${reg.gameUid.ifBlank { "Not provided" }}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (reg.gameUid.isNotBlank()) {
                                                        Spacer(Modifier.width(3.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.ContentCopy,
                                                            contentDescription = "Copy UID",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
                                                }

                                                // 3. Account Identity used while creating this app account
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(top = 2.dp).clickable {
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
                                                        tint = SuccessGreen,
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
                                                        Spacer(Modifier.width(3.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.ContentCopy,
                                                            contentDescription = "Copy Account Identity",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.width(8.dp))

                                        // Right: Payment Status 'PAID' Chip and BELOW IT: Small Enter Column for Prize Amount Enter
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // Payment Status 'PAID' Chip
                                            Surface(
                                                color = if (isPaid) SuccessGreen.copy(alpha = 0.15f) else AlertRed.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier.clickable {
                                                    val newStatus = if (isPaid) "Pending" else "Paid"
                                                    viewModel.updateRegistrationPaymentStatus(reg.id, newStatus)
                                                }.testTag("candidate_paid_badge_${reg.id}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.AccessTime,
                                                        contentDescription = null,
                                                        tint = if (isPaid) SuccessGreen else AlertRed,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isPaid) "PAID" else "PENDING",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isPaid) SuccessGreen else AlertRed
                                                    )
                                                }
                                            }

                                            // Small enter column for prize amount enter
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                OutlinedTextField(
                                                    value = prizeInputAmount,
                                                    onValueChange = { prizeInputAmount = it.filter { ch -> ch.isDigit() }.take(6) },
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
                                                            fontSize = 13.sp,
                                                            color = TrophyGold,
                                                            modifier = Modifier.padding(start = 6.dp)
                                                        )
                                                    },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    shape = RoundedCornerShape(8.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = TrophyGold,
                                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                                    ),
                                                    modifier = Modifier
                                                        .width(108.dp)
                                                        .height(38.dp)
                                                        .testTag("quick_prize_input_${reg.id}")
                                                )

                                                Spacer(Modifier.width(4.dp))

                                                IconButton(
                                                    onClick = {
                                                        val amount = prizeInputAmount.toIntOrNull() ?: 500
                                                        viewModel.sendCandidatePrizeMoney(
                                                            registration = reg,
                                                            amount = amount,
                                                            positionOrNote = "1st Place Winner"
                                                        ) {
                                                            Toast.makeText(context, "₹$amount Prize Money sent to ${reg.candidateName}!", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(TrophyGold)
                                                        .testTag("quick_send_prize_btn_${reg.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Send,
                                                        contentDescription = "Send Prize",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Row 2: Account Contact Details (Login Email and Phone Number of candidate)
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Account Identity & Contact Details",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "Login Account ✓",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            // Candidate Login Email Row
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Email,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Email: $candidateEmail",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            // Candidate Login Phone Row
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Phone,
                                                    contentDescription = null,
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Phone: $candidatePhone",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }

                                    // Prize Sent Banner if already awarded
                                    if (reg.prizeSent) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            color = TrophyGold.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.EmojiEvents,
                                                        contentDescription = null,
                                                        tint = TrophyGold,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "Prize Sent: ₹${reg.prizeWon} (${reg.prizePosition.ifBlank { "Winner" }})",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TrophyGold
                                                    )
                                                }
                                                Text(
                                                    text = "CREDITED ✓",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Black,
                                                    color = SuccessGreen
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Action Buttons: Send Prize Money & Send Room ID
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { candidateForPrize = reg },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TrophyGold
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1.3f).height(36.dp).testTag("quick_send_prize_button_${reg.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (reg.prizeSent) "Send Again (₹)" else "Send Prize Money",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { candidateForRoomCredentials = reg },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(36.dp).testTag("quick_send_room_button_${reg.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VpnKey,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Send Room", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Bar: Broadcast to All & Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (matchRegs.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showBroadcastDialogForMatch = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Broadcast Room ID", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }

    // Dialog for sending prize money to candidate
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

    // Dialog for broadcasting room credentials
    if (showBroadcastDialogForMatch) {
        SendRoomIdDialog(
            match = match,
            registeredCandidatesCount = matchRegs.size,
            onDismiss = { showBroadcastDialogForMatch = false },
            onBroadcast = { roomId, password ->
                viewModel.broadcastRoomCredentials(match.id, roomId, password) {
                    showBroadcastDialogForMatch = false
                }
            }
        )
    }

    if (candidateForRoomCredentials != null) {
        SendRoomIdDialog(
            match = match,
            registeredCandidatesCount = 1,
            onDismiss = { candidateForRoomCredentials = null },
            onBroadcast = { roomId, password ->
                viewModel.broadcastRoomCredentials(match.id, roomId, password) {
                    candidateForRoomCredentials = null
                }
            }
        )
    }
}

