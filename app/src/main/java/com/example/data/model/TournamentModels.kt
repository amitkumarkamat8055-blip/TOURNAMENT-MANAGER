package com.example.data.model

enum class MatchStatus(val label: String) {
  UPCOMING("Upcoming"),
  OPEN("Registration Open"),
  FAST_FILLING("Fast Filling"),
  LIVE("Live Now"),
  COMPLETED("Completed")
}

data class PrizeBreakdown(
  val rank: String,
  val amount: Int
)

data class MatchItem(
  val id: Long = 0,
  val matchNumber: Int,
  val name: String,
  val gameTitle: String,
  val entryFee: Int,
  val prizePool: Int,
  val perKill: Int = 0,
  val totalPlayers: Int,
  val maxPlayers: Int,
  val date: String,
  val time: String,
  val rankRequirement: String,
  val region: String,
  val status: MatchStatus,
  val format: String, // e.g. "Squad (TPP)", "Solo", "Duo"
  val mapName: String,
  val rules: String,
  val description: String,
  val prizeDistribution: List<PrizeBreakdown>,
  val roomId: String = "TBA",
  val roomPassword: String = "TBA",
  val isJoined: Boolean = false,
  val userGameUid: String = "",
  val bannerImageUrl: String = "",
  val isRoomBroadcasted: Boolean = false
)

val MatchItem.isDailyMatch: Boolean
  get() = name.contains("Daily", ignoreCase = true) || 
          (!name.contains("Weekly", ignoreCase = true) && !description.contains("Weekly", ignoreCase = true))

fun MatchItem.getEffectivePerKill(): Int {
  if (perKill > 0) return perKill
  val found = prizeDistribution.find { it.rank.contains("Per Kill", ignoreCase = true) }?.amount
  if (found != null && found > 0) return found
  return when {
    entryFee >= 100 -> 50
    entryFee >= 50 -> 25
    entryFee >= 40 -> 20
    entryFee >= 30 -> 15
    entryFee >= 20 -> 10
    entryFee > 0 -> (entryFee / 2).coerceAtLeast(5)
    else -> 5
  }
}

fun formatMatchDisplayDate(dateStr: String, nowMillis: Long = System.currentTimeMillis()): String {
  val trimmed = dateStr.trim()
  if (trimmed.isEmpty()) return ""
  val cal = MatchScheduleUtils.parseMatchDate(trimmed, nowMillis) ?: return trimmed
  val today = MatchScheduleUtils.appCalendar(nowMillis)
  val tomorrow = MatchScheduleUtils.appCalendar(nowMillis).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }
  val yesterday = MatchScheduleUtils.appCalendar(nowMillis).apply { add(java.util.Calendar.DAY_OF_YEAR, -1) }

  val dateFormat = MatchScheduleUtils.appDateFormat("d MMM")
  val dStr = dateFormat.format(cal.time)

  fun sameDay(a: java.util.Calendar, b: java.util.Calendar): Boolean =
    a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
      a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)

  return when {
    sameDay(cal, today) -> "Today, $dStr"
    sameDay(cal, tomorrow) -> "Tomorrow, $dStr"
    sameDay(cal, yesterday) -> "Yesterday, $dStr"
    else -> dStr
  }
}

val MatchItem.displayDate: String
  get() = formatMatchDisplayDate(date)

object MatchScheduleUtils {

  val APP_TIME_ZONE: java.util.TimeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")

  fun appCalendar(nowMillis: Long = System.currentTimeMillis()): java.util.Calendar {
    return java.util.Calendar.getInstance(APP_TIME_ZONE).apply {
      timeInMillis = nowMillis
    }
  }

  fun appDateFormat(pattern: String): java.text.SimpleDateFormat {
    return java.text.SimpleDateFormat(pattern, java.util.Locale.ENGLISH).apply {
      timeZone = APP_TIME_ZONE
    }
  }

  fun getCurrentDayKey(nowMillis: Long = System.currentTimeMillis()): String {
    return appDateFormat("yyyy-MM-dd").format(appCalendar(nowMillis).time)
  }

  fun getUpcomingDateOptions(days: Int = 12, nowMillis: Long = System.currentTimeMillis()): List<String> {
    val dateFormat = appDateFormat("d MMM")
    return (0 until days).map { offset ->
      val cal = appCalendar(nowMillis).apply {
        add(java.util.Calendar.DAY_OF_YEAR, offset)
      }
      val dStr = dateFormat.format(cal.time)
      when (offset) {
        0 -> "Today, $dStr"
        1 -> "Tomorrow, $dStr"
        else -> dStr
      }
    }
  }

  fun parseMatchTime(timeStr: String): Pair<Int, Int>? {
    val clean = timeStr.trim().replace("(?i)ist".toRegex(), "").trim()
    val amPmRegex = """(\d{1,2})(?::(\d{2}))?\s*([aApP][mM])""".toRegex()
    val amPmMatch = amPmRegex.find(clean)
    if (amPmMatch != null) {
      var hour = amPmMatch.groupValues[1].toIntOrNull() ?: return null
      val min = amPmMatch.groupValues[2].toIntOrNull() ?: 0
      val isPm = amPmMatch.groupValues[3].equals("pm", ignoreCase = true)
      if (isPm && hour < 12) hour += 12
      if (!isPm && hour == 12) hour = 0
      return Pair(hour, min)
    }

    val h24Regex = """(\d{1,2}):(\d{2})""".toRegex()
    val h24Match = h24Regex.find(clean)
    if (h24Match != null) {
      val hour = h24Match.groupValues[1].toIntOrNull() ?: return null
      val min = h24Match.groupValues[2].toIntOrNull() ?: return null
      return Pair(hour, min)
    }
    return null
  }

  fun parseMatchDate(dateStr: String, nowMillis: Long = System.currentTimeMillis()): java.util.Calendar? {
    val trimmed = dateStr.trim()
    if (trimmed.isEmpty()) return null

    val now = appCalendar(nowMillis)
    val todayYear = now.get(java.util.Calendar.YEAR)
    val todayMonth = now.get(java.util.Calendar.MONTH)

    // Remove leading prefix like "Today, ", "Tomorrow, ", "Yesterday, "
    val stripped = trimmed
      .replace("^(?i)(today|tomorrow|yesterday)[,\\s]*".toRegex(), "")
      .trim()

    if (stripped.isNotEmpty()) {
      val formats = listOf(
        "d MMM yyyy", "d MMMM yyyy", "d MMM", "d MMMM",
        "dd MMM yyyy", "dd MMMM yyyy", "dd MMM", "dd MMMM",
        "yyyy-MM-dd", "dd-MM-yyyy", "dd/MM/yyyy", "MM/dd/yyyy"
      )
      for (fmt in formats) {
        try {
          val sdf = appDateFormat(fmt)
          sdf.isLenient = false
          val d = sdf.parse(stripped) ?: continue
          val cal = appCalendar(nowMillis).apply {
            time = d
            if (!fmt.contains("y")) {
              set(java.util.Calendar.YEAR, todayYear)
              if (get(java.util.Calendar.MONTH) < todayMonth - 6) {
                set(java.util.Calendar.YEAR, todayYear + 1)
              }
            }
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
          }
          return cal
        } catch (_: Exception) {}
      }
    }

    // Relative fallback
    val lower = trimmed.lowercase()
    return when {
      lower.contains("today") -> {
        appCalendar(nowMillis).apply {
          set(java.util.Calendar.HOUR_OF_DAY, 0)
          set(java.util.Calendar.MINUTE, 0)
          set(java.util.Calendar.SECOND, 0)
          set(java.util.Calendar.MILLISECOND, 0)
        }
      }
      lower.contains("tomorrow") -> {
        appCalendar(nowMillis).apply {
          add(java.util.Calendar.DAY_OF_YEAR, 1)
          set(java.util.Calendar.HOUR_OF_DAY, 0)
          set(java.util.Calendar.MINUTE, 0)
          set(java.util.Calendar.SECOND, 0)
          set(java.util.Calendar.MILLISECOND, 0)
        }
      }
      lower.contains("yesterday") || lower.contains("ago") -> {
        appCalendar(nowMillis).apply {
          add(java.util.Calendar.DAY_OF_YEAR, -1)
          set(java.util.Calendar.HOUR_OF_DAY, 0)
          set(java.util.Calendar.MINUTE, 0)
          set(java.util.Calendar.SECOND, 0)
          set(java.util.Calendar.MILLISECOND, 0)
        }
      }
      else -> null
    }
  }

  fun isMatchDateToday(dateStr: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val cal = parseMatchDate(dateStr, nowMillis)
    if (cal != null) {
      val today = appCalendar(nowMillis)
      return cal.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) &&
             cal.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)
    }
    val trimmed = dateStr.trim().lowercase()
    return trimmed.contains("today")
  }

  fun isMatchDateTomorrowOrFuture(dateStr: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val cal = parseMatchDate(dateStr, nowMillis)
    if (cal != null) {
      val today = appCalendar(nowMillis)
      val todayYear = today.get(java.util.Calendar.YEAR)
      val todayDay = today.get(java.util.Calendar.DAY_OF_YEAR)
      val calYear = cal.get(java.util.Calendar.YEAR)
      val calDay = cal.get(java.util.Calendar.DAY_OF_YEAR)
      return calYear > todayYear || (calYear == todayYear && calDay > todayDay)
    }
    val trimmed = dateStr.trim().lowercase()
    return trimmed.contains("tomorrow")
  }

  fun isMatchPastDate(dateStr: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val cal = parseMatchDate(dateStr, nowMillis)
    if (cal != null) {
      val today = appCalendar(nowMillis)
      val todayYear = today.get(java.util.Calendar.YEAR)
      val todayDay = today.get(java.util.Calendar.DAY_OF_YEAR)
      val calYear = cal.get(java.util.Calendar.YEAR)
      val calDay = cal.get(java.util.Calendar.DAY_OF_YEAR)
      return calYear < todayYear || (calYear == todayYear && calDay < todayDay)
    }
    val trimmed = dateStr.trim().lowercase()
    return trimmed.contains("yesterday") || trimmed.contains("ago")
  }

  fun isMatchCompleted(match: MatchItem, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (match.status == MatchStatus.COMPLETED) return true
    if (match.status == MatchStatus.LIVE) return false
    if (isMatchPastDate(match.date, nowMillis)) return true

    // If date is today, check if scheduled time has passed (+ 45 min buffer for match in progress)
    if (isMatchDateToday(match.date, nowMillis)) {
      val timePair = parseMatchTime(match.time)
      if (timePair != null) {
        val now = appCalendar(nowMillis)
        val matchEndCal = appCalendar(nowMillis).apply {
          set(java.util.Calendar.HOUR_OF_DAY, timePair.first)
          set(java.util.Calendar.MINUTE, timePair.second)
          set(java.util.Calendar.SECOND, 0)
          set(java.util.Calendar.MILLISECOND, 0)
          add(java.util.Calendar.MINUTE, 45)
        }
        if (now.after(matchEndCal)) {
          return true
        }
      }
    }

    return false
  }

  fun isMatchOngoing(match: MatchItem, nowMillis: Long = System.currentTimeMillis()): Boolean {
    // If it completed its date and time, it belongs in Completed, not Ongoing
    if (isMatchCompleted(match, nowMillis)) return false
    if (match.status == MatchStatus.LIVE) return true
    // When date becomes today's date, match automatically belongs in Ongoing
    return isMatchDateToday(match.date, nowMillis)
  }

  fun isCustomProfileExpired(day: String, time: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val dateCal = parseMatchDate(day, nowMillis) ?: return false
    val nowCal = appCalendar(nowMillis)
    val todayMonth = nowCal.get(java.util.Calendar.MONTH)
    val todayYear = nowCal.get(java.util.Calendar.YEAR)

    // If day didn't include an explicit 4-digit year and month is >6 months ahead (e.g. Dec checked in Jan), treat as previous year
    val hasExplicitYear = """\b\d{4}\b""".toRegex().containsMatchIn(day)
    if (!hasExplicitYear && dateCal.get(java.util.Calendar.MONTH) - todayMonth > 6) {
      dateCal.set(java.util.Calendar.YEAR, todayYear - 1)
    }

    val timePair = parseMatchTime(time)
    if (timePair != null) {
      dateCal.set(java.util.Calendar.HOUR_OF_DAY, timePair.first)
      dateCal.set(java.util.Calendar.MINUTE, timePair.second)
      dateCal.set(java.util.Calendar.SECOND, 0)
      dateCal.set(java.util.Calendar.MILLISECOND, 0)
      return dateCal.timeInMillis <= nowMillis
    }

    // If time cannot be parsed (e.g., blank or TBA), expire once the date itself is strictly in the past
    val calYear = dateCal.get(java.util.Calendar.YEAR)
    val calDay = dateCal.get(java.util.Calendar.DAY_OF_YEAR)
    val nowDay = nowCal.get(java.util.Calendar.DAY_OF_YEAR)
    return calYear < todayYear || (calYear == todayYear && calDay < nowDay)
  }

  fun isMatchUpcoming(match: MatchItem, nowMillis: Long = System.currentTimeMillis()): Boolean {
    // Matches that have arrived at today's date or are completed must NOT appear in Upcoming
    if (isMatchCompleted(match, nowMillis)) return false
    if (isMatchOngoing(match, nowMillis)) return false
    // Only strictly future scheduled matches (tomorrow or later) appear in Upcoming
    return isMatchDateTomorrowOrFuture(match.date, nowMillis)
  }

  fun getMatchTimestamp(match: MatchItem, nowMillis: Long = System.currentTimeMillis()): Long {
    val cal = parseMatchDate(match.date, nowMillis) ?: appCalendar(nowMillis).apply {
      set(java.util.Calendar.YEAR, 2099)
    }
    val timePair = parseMatchTime(match.time)
    if (timePair != null) {
      cal.set(java.util.Calendar.HOUR_OF_DAY, timePair.first)
      cal.set(java.util.Calendar.MINUTE, timePair.second)
    } else {
      cal.set(java.util.Calendar.HOUR_OF_DAY, 12)
      cal.set(java.util.Calendar.MINUTE, 0)
    }
    return cal.timeInMillis
  }
}

val MatchItem.effectiveStatus: MatchStatus
  get() = when {
    this.status == MatchStatus.COMPLETED || MatchScheduleUtils.isMatchCompleted(this) -> MatchStatus.COMPLETED
    this.status == MatchStatus.LIVE -> MatchStatus.LIVE
    MatchScheduleUtils.isMatchDateToday(this.date) -> {
      if (this.status == MatchStatus.UPCOMING) MatchStatus.OPEN else this.status
    }
    MatchScheduleUtils.isMatchDateTomorrowOrFuture(this.date) -> {
      if (this.status == MatchStatus.OPEN) MatchStatus.UPCOMING else this.status
    }
    else -> this.status
  }

data class CustomTournament(
  val id: Long = 0,
  val itemNumber: Int = 1,
  val name: String,
  val hostUid: String,
  val region: String,
  val entryFee: Int,
  val prize: Int,
  val matchInfo: String,
  val maxPlayers: Int = 100,
  val currentPlayers: Int = 1,
  val createdAt: Long = System.currentTimeMillis(),
  val isHostUser: Boolean = false,
  val isJoined: Boolean = false
)

data class UserProfile(
  val id: Int = 1,
  val name: String,
  val uid: String,
  val region: String,
  val avatarId: Int = 0,
  val matchesJoined: Int = 0,
  val matchesWon: Int = 0,
  val rank: String = "Level 50",
  val rankPoints: Int = 2450,
  val walletBalance: Int = 500,
  val totalEarnings: Int = 1250,
  val bio: String = "Esports enthusiast & competitive player"
)

data class TournamentHistory(
  val id: Long = 0,
  val matchId: Long,
  val matchTitle: String,
  val gameTitle: String,
  val date: String,
  val entryFee: Int,
  val prizeWon: Int,
  val position: String,
  val status: String
)

data class UserAccount(
  val id: Long = 0,
  val username: String = "",
  val email: String = "",
  val phone: String = "",
  val name: String = "Player",
  val gameUid: String = "",
  val region: String = "Asia",
  val avatarId: Int = 1,
  val walletBalance: Int = 0,
  val totalEarnings: Int = 0,
  val matchesJoined: Int = 0,
  val matchesWon: Int = 0,
  val rank: String = "Level 15",
  val rankPoints: Int = 1000,
  val bio: String = "Esports tournament player",
  val createdAt: Long = System.currentTimeMillis()
)

sealed class AuthStatus {
  object Initializing : AuthStatus()
  object LoggedOut : AuthStatus()
  data class LoggedIn(val account: UserAccount, val isGuest: Boolean = false) : AuthStatus()
}



data class CustomProfile(
  val id: String = "",
  val name: String = "",
  val uid: String = "",
  val hostActualName: String = "",
  val hostPhone: String = "",
  val hostEmail: String = "",
  val hostGameUid: String = "",
  val level: String = "",
  val payout: String = "",
  val prizePool: String = "",
  val perKill: String = "",
  val totalPlayers: String = "",
  val joinedPlayers: Int = 0,
  val candidateCount: Int = 0,
  val hasAccepted: Boolean = false,
  val isLocked: Boolean = false,
  val category: String = "Custom", // "Custom" or "BR"
  val type: String = "",
  val mode: String = "",
  val gun: String = "",
  val game: String = "",
  val day: String = "",
  val time: String = "",
  val description: String = "",
  val imageUrl: String = "",
  val hostUid: String = "",
  val createdAt: Long = 0L
)

val CustomProfile.displayDay: String
  get() = formatMatchDisplayDate(day).ifBlank { day }

fun CustomProfile.isHostedBy(
  authUid: String,
  account: UserAccount?,
  userProfile: UserProfile
): Boolean {
  val activeGameUid = account?.gameUid?.trim()?.takeIf { it.isNotBlank() } ?: userProfile.uid.trim()
  val activePhone = account?.phone?.filter { it.isDigit() }?.takeIf { it.isNotBlank() } ?: ""
  val activeUsername = account?.username?.trim()?.takeIf { it.isNotBlank() } ?: userProfile.name.trim()
  val activeEmail = account?.email?.trim()?.takeIf { it.isNotBlank() } ?: ""

  if (authUid.isNotBlank() && hostUid.isNotBlank() && hostUid == authUid) return true
  if (activeEmail.isNotBlank() && hostEmail.isNotBlank() && hostEmail.equals(activeEmail, ignoreCase = true)) return true
  val hostPhoneDigits = hostPhone.filter { it.isDigit() }
  if (activePhone.isNotBlank() && hostPhoneDigits.isNotBlank() &&
      (hostPhoneDigits == activePhone ||
       (hostPhoneDigits.length >= 10 && activePhone.length >= 10 && hostPhoneDigits.takeLast(10) == activePhone.takeLast(10)))
  ) return true
  if (activeGameUid.isNotBlank() && (
      uid.equals(activeGameUid, ignoreCase = true) ||
      hostUid.equals(activeGameUid, ignoreCase = true) ||
      hostGameUid.equals(activeGameUid, ignoreCase = true)
    )
  ) return true
  if (activeUsername.isNotBlank() && (hostActualName.equals(activeUsername, ignoreCase = true) || name.equals(activeUsername, ignoreCase = true))) return true
  return false
}

data class CustomProfileApplication(
  val id: String = "",
  val profileId: String = "",
  val profileName: String = "",
  val hostUid: String = "",
  val candidateName: String = "",
  val phone: String = "",
  val email: String = "",
  val uid: String = "",
  val level: String = "",
  val rank: String = "",
  val status: String = "Pending",
  val appliedAt: Long = 0L,
  val roomId: String? = null,
  val roomPassword: String? = null,
  val hostPaid: Boolean = false,
  val payout: String = "",
  val applicantUid: String = "",
  val resultScreenshot: String = "",
  val winnerName: String = "",
  val winnerUid: String = "",
  val isResultSubmitted: Boolean = false,
  val resultSubmittedBy: String = "",
  val hostResultScreenshot: String = "",
  val hostWinnerName: String = "",
  val hostWinnerUid: String = "",
  val isHostResultSubmitted: Boolean = false,
  val candidateResultScreenshot: String = "",
  val candidateWinnerName: String = "",
  val candidateWinnerUid: String = "",
  val isCandidateResultSubmitted: Boolean = false,
  val reportReason: String = "",
  val reportDescription: String = "",
  val reportMediaUrl: String = "",
  val reportSubmittedBy: String = "",
  val isReported: Boolean = false,
  val winningAmountSent: Boolean = false,
  val winningAmountSentTo: String = "",
  val hostActualName: String = "",
  val hostPhone: String = "",
  val hostEmail: String = "",
  val hostGameUid: String = "",
  val scheduledDate: String = "",
  val scheduledTime: String = ""
)

fun CustomProfileApplication.isAcceptedByHost(): Boolean {
  val s = status.trim()
  return s.equals("Accepted", ignoreCase = true) ||
    s.equals("Paid", ignoreCase = true) ||
    s.equals("Result Submitted", ignoreCase = true) ||
    s.startsWith("Prize Sent", ignoreCase = true)
}

data class CustomRoomChatMessage(
  val id: String = "",
  val applicationId: String = "",
  val profileId: String = "",
  val senderRole: String = "",
  val senderUid: String = "",
  val senderName: String = "",
  val text: String = "",
  val timestamp: Long = 0L
)

fun getAvailableRescheduleDates(profileDay: String, nowMillis: Long = System.currentTimeMillis()): List<String> {
  val cleanDay = profileDay.trim().replace("(?i)(\\d+)(st|nd|rd|th)".toRegex(), "$1")
  val profileCal = MatchScheduleUtils.parseMatchDate(cleanDay, nowMillis) ?: return emptyList()
  val todayCal = MatchScheduleUtils.appCalendar(nowMillis).apply {
    set(java.util.Calendar.HOUR_OF_DAY, 0)
    set(java.util.Calendar.MINUTE, 0)
    set(java.util.Calendar.SECOND, 0)
    set(java.util.Calendar.MILLISECOND, 0)
  }
  profileCal.apply {
    set(java.util.Calendar.HOUR_OF_DAY, 0)
    set(java.util.Calendar.MINUTE, 0)
    set(java.util.Calendar.SECOND, 0)
    set(java.util.Calendar.MILLISECOND, 0)
  }

  val diffMillis = profileCal.timeInMillis - todayCal.timeInMillis
  val diffDays = (diffMillis / (24 * 60 * 60 * 1000L)).toInt()
  if (diffDays <= 0) return emptyList()

  val dateFormat = MatchScheduleUtils.appDateFormat("d MMM")
  val result = mutableListOf<String>()
  for (offset in 0 until diffDays) {
    val curCal = MatchScheduleUtils.appCalendar(todayCal.timeInMillis).apply {
      add(java.util.Calendar.DAY_OF_YEAR, offset)
    }
    val dStr = dateFormat.format(curCal.time)
    val formatted = when (offset) {
      0 -> "Today, $dStr"
      1 -> "Tomorrow, $dStr"
      else -> dStr
    }
    result.add(formatted)
  }
  return result
}

data class MatchRegistration(
  val id: Long = 0,
  val matchId: Long = 0L,
  val matchTitle: String = "",
  val candidateName: String = "",
  val gameUid: String = "",
  val phoneOrEmail: String = "",
  val paymentStatus: String = "Paid",
  val entryFee: Int = 0,
  val registeredAt: Long = System.currentTimeMillis(),
  val roomId: String = "",
  val roomPassword: String = "",
  val applicantUid: String = "",
  val userAccountId: Long = 0L,
  val level: Int = 1,
  val email: String = "",
  val phone: String = "",
  val prizeWon: Int = 0,
  val prizeSent: Boolean = false,
  val prizePosition: String = "",
  val prizeTransactionId: String = ""
)

data class WalletTransaction(
  val id: String = java.util.UUID.randomUUID().toString(),
  val title: String,
  val amount: Int,
  val type: String, // "CREDIT" or "DEBIT"
  val date: String = "Today",
  val status: String = "Completed",
  val upiId: String = "",
  val timestamp: Long = System.currentTimeMillis()
)

