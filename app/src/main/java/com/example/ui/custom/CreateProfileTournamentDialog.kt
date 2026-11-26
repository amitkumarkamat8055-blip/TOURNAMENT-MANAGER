
package com.example.ui.custom

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.InlineDropdownSelector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProfileTournamentDialog(
  defaultUid: String,
  defaultRegion: String,
  defaultCategory: String = "Custom",
  profileToEdit: com.example.data.model.CustomProfile? = null,
  onDismiss: () -> Unit,
  onCreate: (
    name: String,
    uid: String,
    level: Int,
    payout: Int,
    prizePool: Int,
    perKill: Int,
    totalPlayers: Int,
    category: String,
    game: String,
    day: String,
    time: String,
    type: String,
    mode: String,
    gun: String,
    description: String,
    imageUriStr: String
  ) -> Unit
) {
  val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
  val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

  var name by remember { mutableStateOf(profileToEdit?.name ?: "") }
  var uid by remember { mutableStateOf(profileToEdit?.uid ?: defaultUid) }
  var levelStr by remember { mutableStateOf(profileToEdit?.level?.toString() ?: "") }
  var payoutStr by remember { mutableStateOf(profileToEdit?.payout?.toString() ?: "") }
  var prizePoolStr by remember { mutableStateOf(profileToEdit?.prizePool?.toString() ?: "") }
  var perKillYesNo by remember { mutableStateOf(if (profileToEdit?.category == "BR" && (profileToEdit.perKill.isNotBlank() && profileToEdit.perKill != "0")) "Yes" else "No") }
  var perKillStr by remember { mutableStateOf(if (profileToEdit?.perKill != "0") profileToEdit?.perKill ?: "" else "") }
  var totalPlayersStr by remember { mutableStateOf(if (profileToEdit?.totalPlayers != "0") profileToEdit?.totalPlayers ?: "" else "") }
  
  var category by remember { mutableStateOf(if (profileToEdit?.category?.isNotBlank() == true) profileToEdit.category else defaultCategory) }
  
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
      while (true) {
          kotlinx.coroutines.delay(15_000L)
          nowMillis = System.currentTimeMillis()
      }
  }
  val currentDayKey = com.example.data.model.MatchScheduleUtils.getCurrentDayKey(nowMillis)
  val dayOptions = remember(currentDayKey) {
      com.example.data.model.MatchScheduleUtils.getUpcomingDateOptions(12, nowMillis)
  }
  
  val timeOptions = remember {
      listOf(
          "10:00 AM", "11:00 AM", "12:00 PM", "1:00 PM", "2:00 PM",
          "3:00 PM", "4:00 PM", "5:00 PM", "6:00 PM", "7:00 PM",
          "8:00 PM", "9:00 PM", "10:00 PM", "10:30 PM", "11:00 PM", "11:30 PM"
      )
  }
  val defaultSchedule = remember(currentDayKey) {
      val todayOpt = dayOptions.first()
      val nextTodayTime = timeOptions.firstOrNull {
          !com.example.data.model.MatchScheduleUtils.isCustomProfileExpired(todayOpt, it, nowMillis)
      }
      if (nextTodayTime != null) {
          todayOpt to nextTodayTime
      } else {
          (dayOptions.getOrNull(1) ?: todayOpt) to timeOptions.first()
      }
  }

  val skillZoneGameOptions = listOf("Guild Test", "Gun Trial", "Zone Pusher")
  val customGameOptions = listOf("Lone Wolf", "Custom")

  var game by remember {
      val initialCat = if (profileToEdit?.category?.isNotBlank() == true) profileToEdit.category else defaultCategory
      val existingGame = profileToEdit?.game?.trim().orEmpty()
      val initialGame = if (initialCat.equals("Skill Zone", ignoreCase = true)) {
          if (existingGame in skillZoneGameOptions) existingGame else "Guild Test"
      } else {
          if (existingGame in customGameOptions) existingGame else "Lone Wolf"
      }
      mutableStateOf(initialGame)
  }
  var day by remember { 
      mutableStateOf(
          if (profileToEdit?.day?.isNotBlank() == true) {
              com.example.data.model.formatMatchDisplayDate(profileToEdit.day, nowMillis).ifBlank { profileToEdit.day.trim() }
          } else defaultSchedule.first
      ) 
  }
  LaunchedEffect(currentDayKey) {
      val refreshed = com.example.data.model.formatMatchDisplayDate(day, nowMillis)
      if (refreshed.isNotBlank() && refreshed != day) {
          day = refreshed
      }
  }
  var time by remember { mutableStateOf(if (profileToEdit?.time?.isNotBlank() == true) profileToEdit.time else defaultSchedule.second) }
  var type by remember { mutableStateOf(if (profileToEdit?.type?.isNotBlank() == true) profileToEdit.type else "1VS1") }
  var mode by remember { mutableStateOf(
      if (profileToEdit?.category == "BR") {
          if (profileToEdit.mode.startsWith("Specific Mode")) "Specific Mode" else "Esports Mode"
      } else {
          if (profileToEdit?.mode?.isNotBlank() == true) profileToEdit.mode else "Body"
      }
  ) }
  var hpStr by remember { mutableStateOf(
      if (profileToEdit?.category == "BR" && profileToEdit.mode.contains("HP")) {
          profileToEdit.mode.substringAfterLast("| ").substringBefore(" HP")
      } else ""
  ) }
  var specificGunYesNo by remember { mutableStateOf(
      if (profileToEdit?.category == "BR" && profileToEdit.mode.startsWith("Specific Mode")) {
          if (profileToEdit.gun == "Body" || profileToEdit.gun == "Headshot" || profileToEdit.gun == "All") "No" else "Yes"
      } else "No"
  ) }
  var gunName by remember { mutableStateOf(
      if (profileToEdit?.category == "BR" && profileToEdit.gun != "Body" && profileToEdit.gun != "Headshot" && profileToEdit.gun != "All") {
          if (profileToEdit.gun.contains("|")) profileToEdit.gun.substringBefore(" |") else profileToEdit.gun
      } else ""
  ) }
  var bodyHeadshot by remember { mutableStateOf(
      if (profileToEdit?.category == "BR") {
          if (profileToEdit.gun.contains("| ")) profileToEdit.gun.substringAfter("| ")
          else if (profileToEdit.gun == "Body" || profileToEdit.gun == "Headshot") profileToEdit.gun
          else "Body"
      } else "Body"
  ) }
  var gun by remember { mutableStateOf(if (profileToEdit?.gun?.isNotBlank() == true) profileToEdit.gun else "UMP") }
  var skillZoneGunName by remember {
      val existingGun = if (profileToEdit?.category?.equals("Skill Zone", ignoreCase = true) == true &&
          profileToEdit.gun !in listOf("All", "Lone Wolf")
      ) {
          profileToEdit.gun
      } else {
          ""
      }
      mutableStateOf(existingGun)
  }
  var description by remember { mutableStateOf(profileToEdit?.description ?: "") }
  
  var imageUri by remember { mutableStateOf<Uri?>(if (profileToEdit?.imageUrl?.isNotBlank() == true) Uri.parse(profileToEdit.imageUrl) else null) }
  
  val gameOptions = if (category == "Skill Zone") skillZoneGameOptions else customGameOptions
  val typeOptions = if (category == "BR") listOf("Solo", "Duo") else listOf("1VS1", "2VS2", "4VS4")
  val modeOptions = if (category == "BR") listOf("Esports Mode", "Specific Mode") else listOf("Body", "Headshot")
  val gunOptions = listOf("UMP", "All", "Headshot Gun")
  val specificGunOptions = listOf("Yes", "No")
  val bodyHeadshotOptions = listOf("Body", "Headshot")
  
  var activeSelector by remember { mutableStateOf<String?>(null) }
  
  val context = androidx.compose.ui.platform.LocalContext.current
  val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
      imageUri = uri
  }
  
  val safeDismiss = {
    keyboardController?.hide()
    focusManager.clearFocus()
    onDismiss()
  }

  AlertDialog(
    onDismissRequest = safeDismiss,
    properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = false),
    title = {
      Text(
        text = when {
          profileToEdit != null && category == "Skill Zone" -> "Edit Skill Zone Profile"
          category == "Skill Zone" -> "Create Skill Zone Profile"
          profileToEdit != null -> "Edit Custom Profile"
          else -> "Create Custom Profile"
        },
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Photo Banner (Skill Zone) or Profile Avatar (Custom)
        if (category == "Skill Zone") {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  Brush.linearGradient(
                    colors = listOf(Color(0xFF151935), Color(0xFF232B5C), Color(0xFF112329))
                  )
                )
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .clickable { launcher.launch("image/*") }
                .testTag("skill_zone_banner_picker"),
              contentAlignment = Alignment.Center
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Photo Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Change Banner", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.AddPhotoAlternate,
                            contentDescription = "Add Photo Banner",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Tap to Add Photo Banner",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            Box(
              modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Color.DarkGray)
                .clickable { launcher.launch("image/*") },
              contentAlignment = Alignment.Center
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Profile Picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Add Photo", tint = Color.White)
                }
            }
        }
        
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        
        OutlinedTextField(
          value = uid,
          onValueChange = { uid = it },
          label = { Text("UID") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        
        // Category Selection
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { 
                    category = "Custom"
                    if (game !in customGameOptions) game = "Lone Wolf"
                    if (type !in listOf("1VS1", "2VS2", "4VS4")) type = "1VS1"
                    if (mode !in listOf("Body", "Headshot")) mode = "Body"
                    activeSelector = null
                },
                modifier = Modifier.weight(1f).testTag("category_chip_custom"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (category == "Custom") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (category == "Custom") Color.White else MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Custom")
            }
            Button(
                onClick = { 
                    category = "Skill Zone"
                    if (game !in skillZoneGameOptions) game = "Guild Test"
                    activeSelector = null
                },
                modifier = Modifier.weight(1f).testTag("category_chip_skill_zone"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (category == "Skill Zone") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (category == "Skill Zone") Color.White else MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Skill Zone")
            }
        }
        
        if (category == "Skill Zone") {
            OutlinedTextField(
                value = levelStr,
                onValueChange = { levelStr = it },
                label = { Text("LV (Min 51)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("skill_zone_level_input"),
                isError = levelStr.isNotEmpty() && (levelStr.toIntOrNull() ?: 0) < 51
            )
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = payoutStr,
                  onValueChange = { payoutStr = it },
                  label = { Text(if (category == "BR") "Entry Fee (₹)" else "Payout / Entry Fee (₹)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("custom_payout_input")
                )
            }

            if (category != "BR") {
                val single = payoutStr.toIntOrNull() ?: 0
                val multiplier = when (type) {
                    "2VS2" -> 4
                    "4VS4" -> 8
                    else -> 2
                }
                val totalPrize = single * multiplier
                if (single > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Prize Payout: ₹$totalPrize (Sum of both payout amounts: ₹$single + ₹$single = ₹$totalPrize)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        
        if (category == "BR") {
            OutlinedTextField(
              value = prizePoolStr,
              onValueChange = { prizePoolStr = it },
              label = { Text("Prize Pool (₹)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            
            OutlinedTextField(
              value = totalPlayersStr,
              onValueChange = { totalPlayersStr = it },
              label = { Text("Total Players") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("Per Kill?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = perKillYesNo == "Yes", onClick = { perKillYesNo = "Yes" })
                    Text("Yes", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = perKillYesNo == "No", onClick = { perKillYesNo = "No"; perKillStr = "" })
                    Text("No", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (perKillYesNo == "Yes") {
                OutlinedTextField(
                    value = perKillStr,
                    onValueChange = { perKillStr = it },
                    label = { Text("Per Kill Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Match Schedule: Date & Time Vertical Column Selectors
        InlineDropdownSelector(
            value = day,
            label = "DATE",
            expanded = activeSelector == "day",
            onExpandedChange = { activeSelector = if (it) "day" else null },
            options = dayOptions,
            onSelect = { day = it }
        )

        InlineDropdownSelector(
            value = time,
            label = "TIME",
            expanded = activeSelector == "time",
            onExpandedChange = { activeSelector = if (it) "time" else null },
            options = timeOptions,
            onSelect = { time = it }
        )

        val isScheduleInPast = com.example.data.model.MatchScheduleUtils.isCustomProfileExpired(day, time, nowMillis)
        if (isScheduleInPast) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scheduled date & time has already passed. Choose a future date & time to publish on the Custom filter.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        
        Text("Match Settings", fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start), color = MaterialTheme.colorScheme.primary)
        
        if (category != "Skill Zone") {
            OutlinedTextField(
                value = levelStr,
                onValueChange = { levelStr = it },
                label = { Text("LV (Min 51)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_level_input"),
                isError = levelStr.isNotEmpty() && (levelStr.toIntOrNull() ?: 0) < 51
            )
        }
        
        // Game / Mode Selector (Top)
        if (category != "BR") {
            InlineDropdownSelector(
                value = game,
                label = "GAME",
                expanded = activeSelector == "game",
                onExpandedChange = { activeSelector = if (it) "game" else null },
                options = gameOptions,
                onSelect = { game = it }
            )
        } else {
            InlineDropdownSelector(
                value = mode,
                label = "MODE",
                expanded = activeSelector == "mode",
                onExpandedChange = { activeSelector = if (it) "mode" else null },
                options = modeOptions,
                onSelect = { mode = it }
            )
        }

        // Type Selector (not shown for Skill Zone)
        if (category != "Skill Zone") {
            InlineDropdownSelector(
                value = type,
                label = if (category == "BR") "FORMAT (TYPE)" else "TYPE",
                expanded = activeSelector == "type",
                onExpandedChange = { activeSelector = if (it) "type" else null },
                options = typeOptions,
                onSelect = { type = it }
            )
        }
        
        if (category == "BR" && mode == "Specific Mode") {
            OutlinedTextField(
                value = hpStr,
                onValueChange = { hpStr = it },
                label = { Text("HP") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            
            InlineDropdownSelector(
                value = specificGunYesNo,
                label = "Specific Gun",
                expanded = activeSelector == "specificGun",
                onExpandedChange = { activeSelector = if (it) "specificGun" else null },
                options = specificGunOptions,
                onSelect = { specificGunYesNo = it }
            )
            
            if (specificGunYesNo == "Yes") {
                OutlinedTextField(
                    value = gunName,
                    onValueChange = { gunName = it },
                    label = { Text("Gun Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            InlineDropdownSelector(
                value = bodyHeadshot,
                label = "Body / Headshot",
                expanded = activeSelector == "bodyHeadshot",
                onExpandedChange = { activeSelector = if (it) "bodyHeadshot" else null },
                options = bodyHeadshotOptions,
                onSelect = { bodyHeadshot = it }
            )
        }
        
        if (category != "BR" && category != "Skill Zone") {
            InlineDropdownSelector(
                value = mode,
                label = "MODE",
                expanded = activeSelector == "mode",
                onExpandedChange = { activeSelector = if (it) "mode" else null },
                options = modeOptions,
                onSelect = { mode = it }
            )
        }
        
        if (category != "BR" && category != "Skill Zone" && game != "Lone Wolf") {
            InlineDropdownSelector(
                value = gun,
                label = "GUN",
                expanded = activeSelector == "gun",
                onExpandedChange = { activeSelector = if (it) "gun" else null },
                options = gunOptions,
                onSelect = { gun = it }
            )
        }

        if (category == "Skill Zone" && game == "Gun Trial") {
            OutlinedTextField(
                value = skillZoneGunName,
                onValueChange = { skillZoneGunName = it },
                label = { Text("Gun Name") },
                placeholder = { Text("Enter gun name (e.g. UMP, M1887, Desert Eagle)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("skill_zone_gun_name_input")
            )
        }

        if (category == "Skill Zone") {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                placeholder = { Text("Write match rules, details, or instructions...") },
                minLines = 3,
                maxLines = 5,
                singleLine = false,
                modifier = Modifier.fillMaxWidth().testTag("skill_zone_description_input")
            )
        }
      }
    },
    confirmButton = {
      val lv = levelStr.toIntOrNull() ?: 0
      val isSkillZone = category == "Skill Zone"
      val isScheduleInPast = com.example.data.model.MatchScheduleUtils.isCustomProfileExpired(day, time, nowMillis)
      val isFormValid = name.isNotBlank() && uid.isNotBlank() && levelStr.isNotBlank() &&
                        (isSkillZone || payoutStr.isNotBlank()) &&
                        (!isSkillZone || game != "Gun Trial" || skillZoneGunName.isNotBlank()) &&
                        !isScheduleInPast &&
                        (category != "BR" || (prizePoolStr.isNotBlank() && totalPlayersStr.isNotBlank() && (perKillYesNo == "No" || perKillStr.isNotBlank()))) && lv >= 51

      Button(
        onClick = {
            val typeToSave = if (isSkillZone) "" else type
            val modeToSave = if (isSkillZone) {
                ""
            } else if (category == "BR" && mode == "Specific Mode") {
                if (hpStr.isNotBlank()) "Specific Mode | $hpStr HP" else "Specific Mode"
            } else {
                mode
            }
            val gunToSave = if (isSkillZone) {
                if (game == "Gun Trial") skillZoneGunName.trim() else ""
            } else if (category == "BR") {
                if (mode == "Specific Mode") {
                    if (specificGunYesNo == "Yes") {
                        if (gunName.isNotBlank()) "$gunName | $bodyHeadshot" else bodyHeadshot
                    } else {
                        bodyHeadshot
                    }
                } else {
                    "All"
                }
            } else {
                if (game == "Lone Wolf") "Lone Wolf" else gun
            }
            val descriptionToSave = if (isSkillZone) description.trim() else ""
            
            val singlePayout = if (isSkillZone) 0 else (payoutStr.toIntOrNull() ?: 0)
            val multiplier = when (type) {
                "2VS2" -> 4
                "4VS4" -> 8
                else -> 2
            }
            val computedPrize = if (isSkillZone) 0 else if (category != "BR") (singlePayout * multiplier) else (prizePoolStr.toIntOrNull() ?: 0)
            
            keyboardController?.hide()
            focusManager.clearFocus()
            onCreate(
                name, uid, lv, singlePayout, computedPrize, 
                perKillStr.toIntOrNull() ?: 0, totalPlayersStr.toIntOrNull() ?: 0, category,
                game, day, time, typeToSave, modeToSave, gunToSave, descriptionToSave, imageUri?.toString() ?: ""
            )
        },
        enabled = isFormValid,
        contentPadding = PaddingValues(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              if (isFormValid) {
                  Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                  )
              } else {
                  Brush.linearGradient(
                    listOf(Color.Gray, Color.DarkGray)
                  )
              }
            )
            .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(if (profileToEdit != null) "Update & Publish" else "Create & Publish", fontWeight = FontWeight.Bold, color = Color.White)
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = {
          keyboardController?.hide()
          focusManager.clearFocus()
          onDismiss()
        }
      ) {
        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  )
}
