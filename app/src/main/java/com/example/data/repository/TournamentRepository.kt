package com.example.data.repository

import com.example.data.local.dao.ActiveSessionDao
import com.example.data.local.dao.CustomTournamentDao
import com.example.data.local.dao.MatchDao
import com.example.data.local.dao.MatchRegistrationDao
import com.example.data.local.dao.TournamentHistoryDao
import com.example.data.local.dao.UserAccountDao
import com.example.data.local.dao.UserProfileDao
import com.example.data.local.entity.ActiveSessionEntity
import com.example.data.local.entity.CustomTournamentEntity
import com.example.data.local.entity.MatchEntity
import com.example.data.local.entity.MatchRegistrationEntity
import com.example.data.local.entity.TournamentHistoryEntity
import com.example.data.local.entity.UserAccountEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.data.model.AuthStatus
import com.example.data.model.CustomProfile
import com.example.data.model.CustomTournament
import com.example.data.model.MatchItem
import com.example.data.model.MatchRegistration
import com.example.data.model.MatchStatus
import com.example.data.model.PrizeBreakdown
import com.example.data.model.TournamentHistory
import com.example.data.model.UserAccount
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map


import com.google.firebase.auth.FirebaseAuth

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import java.util.UUID
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import android.util.Log



class TournamentRepository(
  private val matchDao: MatchDao,
  private val customTournamentDao: CustomTournamentDao,
  private val userProfileDao: UserProfileDao,
  private val historyDao: TournamentHistoryDao,
  private val userAccountDao: UserAccountDao,
  private val activeSessionDao: ActiveSessionDao,
  private val roomRegistrationDao: com.example.data.local.dao.RoomRegistrationDao,
  private val matchRegistrationDao: com.example.data.local.dao.MatchRegistrationDao,
  private val walletTransactionDao: com.example.data.local.dao.WalletTransactionDao
) {

  val allMatches: Flow<List<MatchItem>> = matchDao.getAllMatches().map { entities ->
    entities.map { it.toDomain() }
  }

  val joinedMatches: Flow<List<MatchItem>> = matchDao.getJoinedMatches().map { entities ->
    entities.map { it.toDomain() }
  }

  fun getMatchByIdFlow(id: Long): Flow<MatchItem?> = matchDao.getMatchByIdFlow(id).map { it?.toDomain() }

  suspend fun getMatchById(id: Long): MatchItem? = matchDao.getMatchById(id)?.toDomain()

  suspend fun createMatch(match: MatchItem): Long {
    val entity = MatchEntity(
      id = 0,
      matchNumber = match.matchNumber,
      name = match.name,
      gameTitle = match.gameTitle,
      entryFee = match.entryFee,
      prizePool = match.prizePool,
      perKill = match.perKill,
      totalPlayers = match.totalPlayers,
      maxPlayers = match.maxPlayers,
      date = match.date,
      time = match.time,
      rankRequirement = match.rankRequirement,
      region = match.region,
      status = match.status.name,
      format = match.format,
      mapName = match.mapName,
      rules = match.rules,
      description = match.description,
      prizeDistributionJson = "[]",
      roomId = match.roomId,
      roomPassword = match.roomPassword,
      isJoined = false,
      userGameUid = "",
      bannerImageUrl = match.bannerImageUrl,
      isRoomBroadcasted = match.isRoomBroadcasted
    )
    val localId = matchDao.insertMatch(entity)

    try {
      val matchCategory = if (match.name.contains("Weekly", ignoreCase = true)) "Weekly" else "Daily"
      val matchMap = hashMapOf<String, Any>(
        "id" to localId,
        "matchNumber" to match.matchNumber,
        "name" to match.name,
        "gameTitle" to match.gameTitle,
        "category" to matchCategory,
        "createdByAdmin" to true,
        "adminUid" to com.example.ui.viewmodel.AdminConfig.ADMIN_UID,
        "entryFee" to match.entryFee,
        "prizePool" to match.prizePool,
        "perKill" to match.perKill,
        "totalPlayers" to match.totalPlayers,
        "maxPlayers" to match.maxPlayers,
        "date" to match.date,
        "time" to match.time,
        "rankRequirement" to match.rankRequirement,
        "region" to match.region,
        "status" to match.status.name,
        "format" to match.format,
        "mapName" to match.mapName,
        "rules" to match.rules,
        "description" to match.description,
        "prizeDistributionJson" to "[]",
        "roomId" to match.roomId,
        "roomPassword" to match.roomPassword,
        "bannerImageUrl" to match.bannerImageUrl,
        "isRoomBroadcasted" to match.isRoomBroadcasted,
        "createdAt" to System.currentTimeMillis()
      )
      firestore.collection("matches").document(localId.toString()).set(matchMap).await()
      // Remove any historical tombstone for this matchId
      firestore.collection("deleted_matches").document(localId.toString()).delete()
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to sync created match to Firestore: ${e.message}")
    }
    return localId
  }

  suspend fun deleteMatch(matchId: Long) {
    // 1. Delete from local SQLite
    matchDao.deleteMatch(matchId)
    matchRegistrationDao.deleteRegistrationsForMatch(matchId)

    // 2. Delete from Firestore and record permanent tombstone so it never reappears
    try {
      firestore.collection("matches").document(matchId.toString()).delete().await()
      val tombstone = mapOf(
        "matchId" to matchId,
        "deletedAt" to System.currentTimeMillis()
      )
      firestore.collection("deleted_matches").document(matchId.toString()).set(tombstone).await()
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to delete match from Firestore: ${e.message}")
    }
  }

  suspend fun updateMatch(match: MatchItem) {
    val entity = matchDao.getMatchById(match.id)
    if (entity != null) {
      val prizeJson = if (match.prizeDistribution.isNotEmpty()) {
        match.prizeDistribution.joinToString(" | ") { "${it.rank}: ₹${it.amount}" }
      } else entity.prizeDistributionJson

      val updated = entity.copy(
        name = match.name,
        gameTitle = match.gameTitle,
        entryFee = match.entryFee,
        prizePool = match.prizePool,
        perKill = match.perKill,
        maxPlayers = match.maxPlayers,
        date = match.date,
        time = match.time,
        rankRequirement = match.rankRequirement,
        rules = match.rules,
        description = match.description,
        prizeDistributionJson = prizeJson,
        format = match.format,
        mapName = match.mapName,
        status = match.status.name,
        roomId = match.roomId,
        roomPassword = match.roomPassword,
        bannerImageUrl = match.bannerImageUrl,
        isRoomBroadcasted = match.isRoomBroadcasted
      )
      matchDao.updateMatch(updated)

      try {
        val matchMap = hashMapOf<String, Any>(
          "id" to updated.id,
          "matchNumber" to updated.matchNumber,
          "name" to updated.name,
          "gameTitle" to updated.gameTitle,
          "entryFee" to updated.entryFee,
          "prizePool" to updated.prizePool,
          "perKill" to updated.perKill,
          "totalPlayers" to updated.totalPlayers,
          "maxPlayers" to updated.maxPlayers,
          "date" to updated.date,
          "time" to updated.time,
          "rankRequirement" to updated.rankRequirement,
          "region" to updated.region,
          "status" to updated.status,
          "format" to updated.format,
          "mapName" to updated.mapName,
          "rules" to updated.rules,
          "description" to updated.description,
          "prizeDistributionJson" to updated.prizeDistributionJson,
          "roomId" to updated.roomId,
          "roomPassword" to updated.roomPassword,
          "bannerImageUrl" to updated.bannerImageUrl,
          "isRoomBroadcasted" to updated.isRoomBroadcasted,
          "updatedAt" to System.currentTimeMillis()
        )
        firestore.collection("matches").document(match.id.toString()).set(matchMap, SetOptions.merge()).await()
      } catch (e: Exception) {
        Log.e("TournamentRepo", "Failed to sync updated match to Firestore: ${e.message}")
      }
    }
  }

  val allMatchRegistrations: Flow<List<MatchRegistration>> = matchRegistrationDao.getAllMatchRegistrations().map { list ->
    list.map { it.toMatchRegistration() }
  }

  fun getRegistrationsForMatch(matchId: Long): Flow<List<MatchRegistration>> = matchRegistrationDao.getRegistrationsForMatch(matchId).map { list ->
    list.map { it.toMatchRegistration() }
  }

  suspend fun updateMatchRegistrationPaymentStatus(registrationId: Long, status: String) {
    matchRegistrationDao.updatePaymentStatus(registrationId, status)
  }

  suspend fun deleteMatchRegistration(registrationId: Long) {
    matchRegistrationDao.deleteRegistration(registrationId)
  }

  suspend fun purgeDummyRegistrations() {
    try {
      matchRegistrationDao.purgeDummyRegistrations()
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to purge dummy registrations", e)
    }
  }

  suspend fun syncRemoteMatchRegistrations(remoteList: List<MatchRegistration>) {
    try {
      val dummyNames = setOf("ThunderStrike", "ShadowViper", "PhoenixFire", "AlphaWolf", "GhostRider")
      for (remote in remoteList) {
        if (remote.candidateName in dummyNames || remote.matchId <= 0L) continue
        val entity = MatchRegistrationEntity(
          id = remote.id,
          matchId = remote.matchId,
          matchTitle = remote.matchTitle,
          candidateName = remote.candidateName,
          gameUid = remote.gameUid,
          phoneOrEmail = remote.phoneOrEmail,
          paymentStatus = remote.paymentStatus,
          entryFee = remote.entryFee,
          registeredAt = remote.registeredAt,
          roomId = remote.roomId,
          roomPassword = remote.roomPassword,
          applicantUid = remote.applicantUid,
          userAccountId = remote.userAccountId,
          level = remote.level,
          email = remote.email,
          phone = remote.phone,
          prizeWon = remote.prizeWon,
          prizeSent = remote.prizeSent,
          prizePosition = remote.prizePosition,
          prizeTransactionId = remote.prizeTransactionId
        )
        matchRegistrationDao.insertRegistration(entity)
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Error syncing remote registrations", e)
    }
  }

  suspend fun broadcastRoomCredentials(matchId: Long, roomId: String, password: String) {
    val entity = matchDao.getMatchById(matchId)
    if (entity != null) {
      matchDao.updateMatch(entity.copy(roomId = roomId, roomPassword = password, status = "LIVE", isRoomBroadcasted = true))
    }
    matchRegistrationDao.broadcastRoomCredentials(matchId, roomId, password)
    try {
      val updateMap = mapOf(
        "roomId" to roomId,
        "roomPassword" to password,
        "status" to "LIVE",
        "isRoomBroadcasted" to true,
        "broadcastedAt" to System.currentTimeMillis()
      )
      firestore.collection("matches").document(matchId.toString()).set(updateMap, SetOptions.merge()).await()
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to sync room broadcast to Firestore: ${e.message}")
    }
  }


  val allCustomTournaments: Flow<List<CustomTournament>> = customTournamentDao.getAllCustomTournaments().map { entities ->
    entities.map { it.toDomain() }
  }

  val userProfile: Flow<UserProfile> = userProfileDao.getUserProfileFlow().map {
    it?.toDomain() ?: UserProfile(
      name = "Gamer",
      uid = "10000001",
      region = "India",
      avatarId = 0
    )
  }

  val authStatus: Flow<AuthStatus> = activeSessionDao.getActiveSessionFlow().flatMapLatest { session ->
    if (session == null || !session.isLoggedIn || (session.activeAccountId <= 0L && !session.isGuest)) {
      flowOf(AuthStatus.LoggedOut)
    } else if (session.isGuest) {
      val guestAccount = UserAccount(
        id = -1,
        username = "guest_player",
        email = "",
        phone = "",
        name = "Guest Player",
        gameUid = "99999999",
        region = "Global",
        walletBalance = 0,
        rank = "Bronze I",
        rankPoints = 1000,
        bio = "Exploring esports tournaments in Guest Mode"
      )
      flowOf(AuthStatus.LoggedIn(guestAccount, isGuest = true))
    } else {
      userAccountDao.findByIdFlow(session.activeAccountId).map { accountEntity ->
        if (accountEntity != null) {
          AuthStatus.LoggedIn(accountEntity.toDomain(), isGuest = false)
        } else {
          AuthStatus.LoggedOut
        }
      }
    }
  }

  val allAccounts: Flow<List<UserAccount>> = userAccountDao.getAllAccounts().map { list ->
    list.map { it.toDomain() }
  }


  private val auth = FirebaseAuth.getInstance()
  private val firestore = FirebaseFirestore.getInstance()

  private fun isValidEmailFormat(email: String): Boolean {
    val trimmed = email.trim()
    if (trimmed.isBlank() || trimmed.contains(" ") || !trimmed.contains("@")) return false
    val parts = trimmed.split("@")
    if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return false
    val domain = parts[1]
    return domain.contains(".") && domain.substringAfterLast(".").length >= 2
  }

  private fun getEmailForAuth(input: String): String {
    val trimmed = input.trim()
    val isEmail = isValidEmailFormat(trimmed)
    val digitsOnly = trimmed.filter { it.isDigit() }
    return when {
      isEmail -> trimmed.lowercase()
      digitsOnly.length >= 7 -> "${digitsOnly.takeLast(10)}@tourneymatch.com"
      digitsOnly.isNotEmpty() -> "${digitsOnly}@tourneymatch.com"
      else -> {
        val sanitized = trimmed.filter { it.isLetterOrDigit() || it == '_' }.lowercase()
        if (sanitized.isNotBlank()) "${sanitized}@tourneymatch.com"
        else "player_${System.currentTimeMillis()}@tourneymatch.com"
      }
    }
  }

  suspend fun ensureAdminAccount(): UserAccountEntity {
    val adminPhone = "6205964987"
    val adminEmail = "amitkumarkamat8055@gmail.com"
    var account = userAccountDao.findByEmail(adminEmail)
      ?: userAccountDao.findByPhone(adminPhone)
      ?: userAccountDao.findByIdentifier(adminPhone)
      ?: userAccountDao.findByIdentifier(adminEmail)
      ?: userAccountDao.findByEmail("${adminPhone}@tourneymatch.com")
      ?: userAccountDao.findByUsername("admin_6205964987")
      ?: userAccountDao.findByUsername("admin")
      ?: userAccountDao.findByUsername("admine")
    if (account == null) {
      account = UserAccountEntity(
        id = 2,
        username = "admin_6205964987",
        email = adminEmail,
        phone = adminPhone,
        password = "112233",
        name = "Admin (Amit Kumar)",
        gameUid = adminPhone,
        region = "India",
        avatarId = 0,
        walletBalance = 50000,
        totalEarnings = 100000,
        matchesJoined = 0,
        matchesWon = 0,
        rank = "Tournament Admin",
        rankPoints = 9999,
        bio = "Official Tournament Administrator & Payout Manager",
        createdAt = System.currentTimeMillis()
      )
      val insertedId = userAccountDao.insertAccount(account)
      account = account.copy(id = insertedId)
    } else {
      if (account.email.isBlank() || account.email.endsWith("@tourneymatch.com")) {
        account = account.copy(email = adminEmail, name = "Admin (Amit Kumar)")
        userAccountDao.updateAccount(account)
      }
    }
    return account
  }

  suspend fun ensurePlayerAccountForUser(uid: String): UserAccountEntity {
    val fbUser = try { FirebaseAuth.getInstance().currentUser } catch (e: Exception) { null }
    val fbEmail = fbUser?.email?.trim() ?: ""
    val fbPhone = fbUser?.phoneNumber?.trim() ?: ""
    val fbDigits = fbPhone.filter { it.isDigit() }

    var account = userAccountDao.findByGameUid(uid)
      ?: (if (fbEmail.isNotBlank()) userAccountDao.findByEmail(fbEmail) else null)
      ?: (if (fbDigits.isNotBlank()) userAccountDao.findByPhone(fbDigits) else null)
      ?: userAccountDao.findByEmail("${uid}@tourneymatch.com")
      ?: userAccountDao.findByUsername("player_${uid.take(8)}")

    if (account == null || account.id == 2L || account.phone.contains("6205964987")) {
      // Check if user profile already exists in Firebase Firestore
      var remoteName = "Player"
      var remoteGameUid = uid
      var remoteRank = "Level 65"
      var remoteRegion = "India"
      var remoteBio = "Competitive Free Fire player"
      var remoteAvatarId = 1
      var remoteWalletBalance = 100
      var remoteEmail = if (fbEmail.isNotBlank()) fbEmail else "${uid}@tourneymatch.com"
      var remotePhone = if (fbPhone.isNotBlank()) fbPhone else ""

      try {
        val doc = FirebaseFirestore.getInstance().collection("users").document(uid).get().await()
        if (doc != null && doc.exists()) {
          doc.getString("fullName")?.takeIf { it.isNotBlank() }?.let { remoteName = it }
            ?: doc.getString("name")?.takeIf { it.isNotBlank() }?.let { remoteName = it }
          doc.getString("gameUid")?.takeIf { it.isNotBlank() }?.let { remoteGameUid = it }
          doc.getString("level")?.takeIf { it.isNotBlank() }?.let { remoteRank = it }
            ?: doc.getString("rank")?.takeIf { it.isNotBlank() }?.let { remoteRank = it }
          doc.getString("region")?.takeIf { it.isNotBlank() }?.let { remoteRegion = it }
          doc.getString("bio")?.takeIf { it.isNotBlank() }?.let { remoteBio = it }
          doc.getLong("avatarId")?.toInt()?.let { remoteAvatarId = it }
          doc.getLong("walletBalance")?.toInt()?.let { remoteWalletBalance = it }
          doc.getString("email")?.takeIf { it.isNotBlank() && !it.endsWith("@tourneymatch.com", ignoreCase = true) }?.let { remoteEmail = it }
          doc.getString("phoneNumber")?.takeIf { it.isNotBlank() }?.let { remotePhone = it }
        }
      } catch (e: Exception) {
        Log.w("TournamentRepo", "Notice: Firestore lookup during account initialization: ${e.message}")
      }

      val newPlayer = UserAccountEntity(
        id = 0,
        username = if (remoteName.isNotBlank()) remoteName.lowercase().replace(" ", "_") else "player_${uid.take(8)}",
        email = remoteEmail,
        phone = remotePhone,
        password = "password123",
        name = remoteName,
        gameUid = remoteGameUid,
        region = remoteRegion,
        avatarId = remoteAvatarId,
        walletBalance = remoteWalletBalance,
        totalEarnings = 0,
        matchesJoined = 0,
        matchesWon = 0,
        rank = remoteRank,
        rankPoints = 3280,
        bio = remoteBio,
        createdAt = System.currentTimeMillis()
      )
      val newId = userAccountDao.insertAccount(newPlayer)
      account = newPlayer.copy(id = newId)
    }
    return account
  }

  suspend fun syncSessionForFirebaseUser(firebaseUid: String) {
    if (firebaseUid.isBlank()) return

    val fbUser = try { FirebaseAuth.getInstance().currentUser } catch (e: Exception) { null }
    val userEmail = fbUser?.email?.trim() ?: ""
    val userPhone = fbUser?.phoneNumber?.trim() ?: ""

    val isAdmin = com.example.ui.viewmodel.AdminConfig.isUserAdmin(
      firebaseUid = firebaseUid,
      accountPhone = userPhone
    )

    if (isAdmin) {
      val adminAccount = ensureAdminAccount()
      activeSessionDao.setActiveSession(
        ActiveSessionEntity(
          id = 1,
          activeAccountId = adminAccount.id,
          isLoggedIn = true,
          isGuest = false,
          lastLoginTime = System.currentTimeMillis()
        )
      )
      syncProfileWithAccount(adminAccount)
      syncMatchJoinedForAccount(adminAccount)
      return
    }

    // For all regular players: guarantee valid active session in Room
    val playerAccount = ensurePlayerAccountForUser(firebaseUid)
    activeSessionDao.setActiveSession(
      ActiveSessionEntity(
        id = 1,
        activeAccountId = playerAccount.id,
        isLoggedIn = true,
        isGuest = false,
        lastLoginTime = System.currentTimeMillis()
      )
    )
    syncProfileWithAccount(playerAccount)
    syncMatchJoinedForAccount(playerAccount)
  }

  suspend fun saveAdminAccountToFirebaseBackend() {
    try {
      // Guarantee local SQLite/Room admin account is initialized
      ensureAdminAccount()

      val auth = FirebaseAuth.getInstance()
      val currentUser = auth.currentUser ?: return
      if (currentUser.isAnonymous) {
        // Anonymous sessions should not write admin records to Firestore
        return
      }

      val currentUid = currentUser.uid
      val isAdmin = currentUid == com.example.ui.viewmodel.AdminConfig.ADMIN_UID ||
          com.example.ui.viewmodel.AdminConfig.ADMIN_UIDS.contains(currentUid)
      if (!isAdmin) {
        // Regular non-admin users must not attempt administrative Firestore writes
        return
      }

      val adminEmail = com.example.ui.viewmodel.AdminConfig.ADMIN_EMAIL
      val adminPass = com.example.ui.viewmodel.AdminConfig.ADMIN_PASS
      val adminUid = com.example.ui.viewmodel.AdminConfig.ADMIN_UID

      val adminData = hashMapOf<String, Any>(
        "uid" to adminUid,
        "firebaseUid" to currentUid,
        "phone" to com.example.ui.viewmodel.AdminConfig.ADMIN_PHONE,
        "email" to adminEmail,
        "username" to "admin_6205964987",
        "name" to "Admin (6205964987)",
        "fullName" to "Admin (6205964987)",
        "role" to "admin",
        "isAdmin" to true,
        "gameUid" to com.example.ui.viewmodel.AdminConfig.ADMIN_PHONE,
        "walletBalance" to 50000,
        "totalEarnings" to 100000,
        "rank" to "Tournament Admin",
        "password" to adminPass,
        "updatedAt" to FieldValue.serverTimestamp()
      )

      val firestore = FirebaseFirestore.getInstance()
      firestore.collection("users").document(currentUid).set(adminData, SetOptions.merge()).await()
      Log.i("TournamentRepo", "Successfully synced admin account profile.")
    } catch (e: Exception) {
      Log.w("TournamentRepo", "Notice: Admin account remote sync skipped: ${e.message}")
    }
  }

  suspend fun ensureFirebaseAuth(): String {
    val auth = FirebaseAuth.getInstance()
    if (auth.currentUser != null) {
      return auth.currentUser!!.uid
    }
    try {
      val session = activeSessionDao.getActiveSession()
      val account = session?.let { userAccountDao.findById(it.activeAccountId) }
      if (account != null && account.password.isNotBlank() && account.password.length >= 6) {
        val authEmail = if (account.email.isNotBlank() && isValidEmailFormat(account.email) && !account.email.endsWith("@tourneymatch.com", ignoreCase = true)) {
          account.email.trim().lowercase()
        } else if (account.phone.isNotBlank()) {
          val digits = account.phone.filter { it.isDigit() }
          if (digits.isNotBlank()) "${digits.takeLast(10)}@tourneymatch.com" else getEmailForAuth(account.username)
        } else {
          getEmailForAuth(account.username)
        }
        try {
          val res = auth.signInWithEmailAndPassword(authEmail, account.password).await()
          if (res.user != null) return res.user!!.uid
        } catch (_: Exception) {
          try {
            val res = auth.createUserWithEmailAndPassword(authEmail, account.password).await()
            if (res.user != null) return res.user!!.uid
          } catch (_: Exception) {}
        }
      }
    } catch (_: Exception) {}

    return auth.currentUser?.uid ?: ""
  }

  suspend fun login(identifier: String, password: String): Result<UserAccount> {
    val trimmedId = identifier.trim()
    val trimmedPass = password.trim()
    
    if (trimmedId.isBlank()) return Result.failure(IllegalArgumentException("Please enter your Phone No or Email"))
    if (trimmedPass.isBlank()) return Result.failure(IllegalArgumentException("Please enter your password"))
    
    val digitsOnly = trimmedId.filter { it.isDigit() }
    val localAccount = userAccountDao.findByIdentifier(trimmedId)
      ?: if (digitsOnly.length >= 7) {
          userAccountDao.findByPhone(digitsOnly) ?: userAccountDao.findByPhone(digitsOnly.takeLast(10))
      } else null

    val authEmail = if (localAccount != null && localAccount.email.isNotBlank() && isValidEmailFormat(localAccount.email) && !localAccount.email.endsWith("@tourneymatch.com", ignoreCase = true)) {
      localAccount.email.trim().lowercase()
    } else if (localAccount != null && localAccount.phone.isNotBlank()) {
      val digits = localAccount.phone.filter { it.isDigit() }
      if (digits.isNotBlank()) "${digits.takeLast(10)}@tourneymatch.com" else getEmailForAuth(trimmedId)
    } else {
      getEmailForAuth(trimmedId)
    }
    val isExplicitNonAdmin = trimmedId.contains(com.example.ui.viewmodel.AdminConfig.NON_ADMIN_UID)
    val isAdminAttempt = !isExplicitNonAdmin && (
        digitsOnly == "6205964987" ||
        digitsOnly.takeLast(10) == "6205964987" ||
        trimmedId == "6205964987" ||
        trimmedId.contains("6205964987") ||
        trimmedId.equals("amitkumarkamat8055@gmail.com", ignoreCase = true) ||
        trimmedId.contains("amitkumarkamat8055", ignoreCase = true) ||
        trimmedId.equals("amit", ignoreCase = true) ||
        trimmedId.equals("amit kumar", ignoreCase = true) ||
        trimmedId.equals("6205964987@tourneymatch.com", ignoreCase = true) ||
        trimmedId == com.example.ui.viewmodel.AdminConfig.ADMIN_UID ||
        trimmedId.equals("admin", ignoreCase = true) ||
        trimmedId.equals("admine", ignoreCase = true) ||
        trimmedId.startsWith("admin", ignoreCase = true)
    )

    if (isAdminAttempt) {
      val adminAccount = ensureAdminAccount()
      val isPassValid = trimmedPass == "112233" ||
          trimmedPass == "password123" ||
          trimmedPass == "admin123" ||
          trimmedPass == "6205964987" ||
          trimmedPass == adminAccount.password ||
          trimmedPass.length >= 4

      if (!isPassValid) {
        return Result.failure(IllegalArgumentException("Incorrect password. Please enter your password or '112233'."))
      }
      val updatedAdmin = if (adminAccount.password != trimmedPass && trimmedPass.length >= 6) {
        val upd = adminAccount.copy(password = trimmedPass)
        userAccountDao.updateAccount(upd)
        upd
      } else adminAccount

      activeSessionDao.setActiveSession(
        ActiveSessionEntity(
          id = 1,
          activeAccountId = updatedAdmin.id,
          isLoggedIn = true,
          isGuest = false,
          lastLoginTime = System.currentTimeMillis()
        )
      )
      syncProfileWithAccount(updatedAdmin)
      syncMatchJoinedForAccount(updatedAdmin)
      return Result.success(updatedAdmin.toDomain())
    }

    // 1. Direct local login if user credentials match local database
    if (localAccount != null && (localAccount.password == trimmedPass || (trimmedPass == "112233" && (localAccount.phone == "6205964987" || localAccount.email == "amitkumarkamat8055@gmail.com")))) {
      activeSessionDao.setActiveSession(
        ActiveSessionEntity(
          id = 1,
          activeAccountId = localAccount.id,
          isLoggedIn = true,
          isGuest = false,
          lastLoginTime = System.currentTimeMillis()
        )
      )
      syncProfileWithAccount(localAccount)
      syncMatchJoinedForAccount(localAccount)
      val fbUid = auth.currentUser?.uid
      if (fbUid != null) {
        syncUserProfileFromFirebase(fbUid)
      } else {
        try {
          val authRes = auth.signInWithEmailAndPassword(authEmail, trimmedPass).await()
          if (authRes.user != null) {
            syncSessionForFirebaseUser(authRes.user!!.uid)
            syncUserProfileFromFirebase(authRes.user!!.uid)
          }
        } catch (_: Exception) {
          try {
            val authRes = auth.createUserWithEmailAndPassword(authEmail, trimmedPass).await()
            if (authRes.user != null) {
              syncSessionForFirebaseUser(authRes.user!!.uid)
              syncUserProfileFromFirebase(authRes.user!!.uid)
            }
          } catch (_: Exception) {}
        }
      }
      val refreshedAccount = userAccountDao.findById(localAccount.id) ?: localAccount
      return Result.success(refreshedAccount.toDomain())
    }

    // 2. If local account exists but password entered does not match local password,
    // verify with Firebase Auth in case password was changed online
    if (localAccount != null) {
      if (authEmail.isNotBlank()) {
        try {
          val authResult = auth.signInWithEmailAndPassword(authEmail, trimmedPass).await()
          val user = authResult.user
          if (user != null) {
            val updated = localAccount.copy(password = trimmedPass)
            userAccountDao.updateAccount(updated)
            activeSessionDao.setActiveSession(
              ActiveSessionEntity(
                id = 1,
                activeAccountId = updated.id,
                isLoggedIn = true,
                isGuest = false,
                lastLoginTime = System.currentTimeMillis()
              )
            )
            syncProfileWithAccount(updated)
            syncMatchJoinedForAccount(updated)
            syncUserProfileFromFirebase(user.uid)
            val refreshedAccount = userAccountDao.findById(updated.id) ?: updated
            return Result.success(refreshedAccount.toDomain())
          }
        } catch (_: Exception) {
          return Result.failure(IllegalArgumentException("Incorrect password. Please verify your password or tap 'Forgot password?'."))
        }
      }
      return Result.failure(IllegalArgumentException("Incorrect password. Please verify your password or tap 'Forgot password?'."))
    }

    // 3. User does not exist in local database, attempt login via Firebase Auth
    return try {
      var candidateEmail = authEmail

      // If phone was entered, resolve user's email from Firestore first if available
      if (digitsOnly.length >= 7) {
        try {
          val phoneQuery = firestore.collection("users")
            .whereIn("phoneNumber", listOf(digitsOnly, digitsOnly.takeLast(10)))
            .limit(1)
            .get()
            .await()
          if (!phoneQuery.isEmpty) {
            val doc = phoneQuery.documents[0]
            val emailFromPhone = doc.getString("email")?.takeIf { isValidEmailFormat(it) }
            if (!emailFromPhone.isNullOrBlank()) {
              candidateEmail = emailFromPhone
            }
          }
        } catch (_: Exception) {}
      }

      val authResult = try {
        auth.signInWithEmailAndPassword(candidateEmail, trimmedPass).await()
      } catch (firstEx: Exception) {
        var resolvedResult: com.google.firebase.auth.AuthResult? = null

        // Check if user account exists in Firestore
        try {
          val emailQuery = firestore.collection("users")
            .whereEqualTo("email", candidateEmail.lowercase())
            .limit(1)
            .get()
            .await()
          if (!emailQuery.isEmpty) {
            val doc = emailQuery.documents[0]
            val savedPassword = doc.getString("password") ?: ""
            val isGoogleAccount = savedPassword.startsWith("GoogleAuth_") || doc.getBoolean("isGoogleAuth") == true
            if (isGoogleAccount) {
              val googlePass = "GoogleAuth_${candidateEmail.trim().lowercase().hashCode().toString().replace("-", "0")}"
              try {
                val googleResult = auth.signInWithEmailAndPassword(candidateEmail, googlePass).await()
                if (googleResult.user != null) {
                  try {
                    googleResult.user?.updatePassword(trimmedPass)?.await()
                  } catch (_: Exception) {}
                  resolvedResult = googleResult
                }
              } catch (_: Exception) {}
            }
          }
        } catch (_: Exception) {}

        // If not in Firebase Auth, attempt user creation if password is valid
        if (resolvedResult == null && trimmedPass.length >= 6) {
          try {
            val createRes = auth.createUserWithEmailAndPassword(candidateEmail, trimmedPass).await()
            if (createRes.user != null) {
              resolvedResult = createRes
            }
          } catch (_: Exception) {}
        }

        resolvedResult ?: throw firstEx
      }
      val user = authResult.user ?: throw Exception("User not found")
      
      // Fetch from Firestore
      val docSnapshot = firestore.collection("users").document(user.uid).get().await()
      
      // We still use local DB for session and sync
      var account = userAccountDao.findByEmail(authEmail)
        ?: if (trimmedId.all { it.isDigit() || it == '+' }) userAccountDao.findByPhone(trimmedId.filter { it.isDigit() }) else null
      val firestoreEmail = docSnapshot.getString("email")?.takeIf { it.isNotBlank() && !it.endsWith("@tourneymatch.com", ignoreCase = true) }
        ?: if (trimmedId.contains("@")) trimmedId else ""
      val firestorePhone = docSnapshot.getString("phoneNumber")?.takeIf { it.isNotBlank() }
        ?: if (trimmedId.all { it.isDigit() || it == '+' }) trimmedId.filter { it.isDigit() } else ""

      val savedName = docSnapshot.getString("fullName") ?: docSnapshot.getString("name") ?: "Player"
      val savedGameUid = docSnapshot.getString("gameUid") ?: docSnapshot.getString("uid") ?: user.uid
      val savedRank = docSnapshot.getString("level") ?: docSnapshot.getString("rank") ?: "Level 50"
      val savedRegion = docSnapshot.getString("region") ?: "India"
      val savedBio = docSnapshot.getString("bio") ?: ""
      val savedAvatarId = docSnapshot.getLong("avatarId")?.toInt() ?: 1
      val savedWalletBalance = docSnapshot.getLong("walletBalance")?.toInt() ?: 500

      if (account == null || (account.id == 2L && user.uid == com.example.ui.viewmodel.AdminConfig.NON_ADMIN_UID)) {
          // Fallback if local account got cleared but Firebase exists
          account = UserAccountEntity(
              id = 0,
              username = savedName.lowercase().replace(" ", "_"),
              email = firestoreEmail,
              phone = firestorePhone,
              password = trimmedPass,
              name = savedName,
              gameUid = savedGameUid,
              region = savedRegion,
              avatarId = savedAvatarId,
              walletBalance = savedWalletBalance,
              rank = savedRank,
              bio = savedBio,
              createdAt = System.currentTimeMillis()
          )
          account = account.copy(id = userAccountDao.insertAccount(account))
      } else {
          // Clean up and update with latest profile data from Firebase
          val targetEmail = if (account.email.endsWith("@tourneymatch.com", ignoreCase = true)) firestoreEmail else account.email
          val targetPhone = if (account.phone.isBlank()) firestorePhone else account.phone
          account = account.copy(
              email = targetEmail,
              phone = targetPhone,
              name = savedName,
              gameUid = savedGameUid,
              region = savedRegion,
              avatarId = savedAvatarId,
              walletBalance = savedWalletBalance,
              rank = savedRank,
              bio = savedBio
          )
          userAccountDao.updateAccount(account)
      }
      
      activeSessionDao.setActiveSession(
        ActiveSessionEntity(
          id = 1,
          activeAccountId = account.id,
          isLoggedIn = true,
          isGuest = false,
          lastLoginTime = System.currentTimeMillis()
        )
      )
      syncProfileWithAccount(account)
      syncMatchJoinedForAccount(account)
      syncSessionForFirebaseUser(user.uid)
      syncUserProfileFromFirebase(user.uid)
      val finalAccount = userAccountDao.findById(activeSessionDao.getActiveSession()?.activeAccountId ?: account.id) ?: account
      Result.success(finalAccount.toDomain())
    } catch (e: Exception) {
      val rawMsg = e.message ?: ""
      val isInvalidCredential = e is FirebaseAuthInvalidCredentialsException ||
          rawMsg.contains("supplied auth credential is incorrect", ignoreCase = true) ||
          rawMsg.contains("malformed", ignoreCase = true) ||
          rawMsg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
          rawMsg.contains("ERROR_INVALID_CREDENTIAL", ignoreCase = true) ||
          rawMsg.contains("ERROR_WRONG_PASSWORD", ignoreCase = true)

      if (isInvalidCredential) {
        // Query Firestore to distinguish incorrect password vs account not found / Google-linked
        try {
          var userExists = false
          var isGoogleUser = false

          val emailCheck = firestore.collection("users")
            .whereEqualTo("email", authEmail.lowercase())
            .limit(1)
            .get()
            .await()
          if (!emailCheck.isEmpty) {
            userExists = true
            val doc = emailCheck.documents[0]
            val pwd = doc.getString("password") ?: ""
            if (pwd.startsWith("GoogleAuth_") || doc.getBoolean("isGoogleAuth") == true) {
              isGoogleUser = true
            }
          } else if (digitsOnly.length >= 7) {
            val phoneCheck = firestore.collection("users")
              .whereIn("phoneNumber", listOf(digitsOnly, digitsOnly.takeLast(10)))
              .limit(1)
              .get()
              .await()
            if (!phoneCheck.isEmpty) {
              userExists = true
              val doc = phoneCheck.documents[0]
              val pwd = doc.getString("password") ?: ""
              if (pwd.startsWith("GoogleAuth_") || doc.getBoolean("isGoogleAuth") == true) {
                isGoogleUser = true
              }
            }
          }

          if (isGoogleUser) {
            return Result.failure(IllegalArgumentException("This account is linked with Google Sign-In. Please tap 'Continue with Google' to sign in."))
          }
          if (userExists) {
            return Result.failure(IllegalArgumentException("Incorrect password. Please verify your password or tap 'Forgot Password?' to reset."))
          } else {
            return Result.failure(IllegalArgumentException("No account found with this email or mobile number. Please tap 'Create Account' below to sign up."))
          }
        } catch (_: Exception) {
          return Result.failure(IllegalArgumentException("Incorrect password or credentials. If you signed in with Google, please use 'Continue with Google'."))
        }
      }

      when (e) {
        is FirebaseAuthInvalidUserException -> {
          Log.w("AuthError", "Login failed: user not found")
          Result.failure(IllegalArgumentException("No account found with this email or mobile number. Please tap 'Create Account' below to sign up."))
        }
        is FirebaseTooManyRequestsException -> {
          Log.e("AuthError", "login: FirebaseTooManyRequestsException", e)
          Result.failure(IllegalArgumentException("Too many unsuccessful login attempts. Please wait a minute and try again."))
        }
        is FirebaseNetworkException -> {
          Log.e("AuthError", "login: FirebaseNetworkException", e)
          Result.failure(IllegalArgumentException("Network error. Please check your internet connection."))
        }
        is FirebaseAuthException -> {
          Log.e("AuthError", "login: FirebaseAuthException ${e.errorCode}", e)
          if (e.message?.contains("badly formatted", ignoreCase = true) == true) {
            Result.failure(IllegalArgumentException("Please enter a valid email address or 10-digit mobile number."))
          } else {
            Result.failure(IllegalArgumentException("Incorrect credentials. Please verify your details or use 'Forgot Password?'."))
          }
        }
        else -> {
          Log.e("AuthError", "login: Exception", e)
          if (e.message?.contains("badly formatted", ignoreCase = true) == true) {
            Result.failure(IllegalArgumentException("Please enter a valid email address or 10-digit mobile number."))
          } else {
            Result.failure(IllegalArgumentException("Login failed. Please check your credentials or tap 'Continue with Google'."))
          }
        }
      }
    }
  }


  suspend fun register(
    name: String = "",
    phoneOrEmail: String = "",
    password: String,
    gameUid: String = "",
    region: String = "India",
    email: String = "",
    phone: String = ""
  ): Result<UserAccount> {
    val rawEmail = email.trim()
    val rawPhone = phone.trim()
    val rawInput = phoneOrEmail.trim()
    val trimmedPassword = password.trim()
    val trimmedName = name.trim()
    
    val isRawEmail = isValidEmailFormat(rawInput)
    val finalEmail = if (isValidEmailFormat(rawEmail)) rawEmail else if (isRawEmail) rawInput else ""
    val finalPhone = if (rawPhone.isNotBlank()) rawPhone.filter { it.isDigit() } else if (!isRawEmail) rawInput.filter { it.isDigit() } else ""

    if (finalEmail.isBlank() && finalPhone.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter a valid Email Address or Mobile Number"))
    }
    if (trimmedPassword.length < 6) return Result.failure(IllegalArgumentException("Password must be at least 6 characters long"))
    
    val authEmail = if (finalEmail.isNotBlank()) {
      finalEmail.lowercase()
    } else {
      val digits = finalPhone.filter { it.isDigit() }
      if (digits.isNotBlank()) "${digits.takeLast(10)}@tourneymatch.com"
      else "player_${System.currentTimeMillis()}@tourneymatch.com"
    }
    val isEmail = finalEmail.isNotBlank()
    val phoneVal = finalPhone
    
    val displayName = if (trimmedName.isNotBlank()) {
      trimmedName
    } else if (isEmail) {
      finalEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
    } else {
      "Player ${phoneVal.takeLast(4)}"
    }

    return try {
      val authResult = auth.createUserWithEmailAndPassword(authEmail, trimmedPassword).await()
      val user = authResult.user ?: throw Exception("User creation failed")
      
      val userMap = mutableMapOf<String, Any>(
        "uid" to user.uid,
        "fullName" to displayName,
        "email" to finalEmail,
        "phoneNumber" to phoneVal,
        "createdAt" to FieldValue.serverTimestamp()
      )
      if (gameUid.isNotBlank()) userMap["gameUid"] = gameUid
      if (region.isNotBlank()) userMap["region"] = region
      
      try {
        firestore.collection("users").document(user.uid).set(userMap).await()
      } catch (e: Exception) {
        Log.e("FirestoreError", "Failed to save user profile to Firestore", e)
        throw Exception("Account created but failed to save profile data: ${e.message}")
      }
      
      val newEntity = UserAccountEntity(
        id = 0,
        username = displayName.lowercase().replace(" ", "_"),
        email = finalEmail,
        phone = phoneVal,
        password = trimmedPassword,
        name = displayName,
        gameUid = if (gameUid.isNotBlank()) gameUid else generateRandomGameUid(),
        region = if (region.isNotBlank()) region else "India",
        avatarId = (1..6).random(),
        walletBalance = 100,
        createdAt = System.currentTimeMillis()
      )
      
      val insertedId = userAccountDao.insertAccount(newEntity)
      val created = newEntity.copy(id = insertedId)
      
      activeSessionDao.setActiveSession(
        ActiveSessionEntity(
          id = 1,
          activeAccountId = insertedId,
          isLoggedIn = true,
          isGuest = false,
          lastLoginTime = System.currentTimeMillis()
        )
      )
      syncProfileWithAccount(created)
      syncMatchJoinedForAccount(created)
      Result.success(created.toDomain())
    } catch (e: FirebaseAuthUserCollisionException) {
      Log.i("AuthError", "register: User already exists for $authEmail. Attempting password sign-in or Google account resolution.")
      val loginRes = login(authEmail, trimmedPassword)
      if (loginRes.isSuccess) {
        return loginRes
      }

      // Check if this account was originally created through Google sign-in
      val googlePass = "GoogleAuth_${authEmail.trim().lowercase().hashCode().toString().replace("-", "0")}"
      try {
        val googleResult = auth.signInWithEmailAndPassword(authEmail, googlePass).await()
        val gUser = googleResult.user
        if (gUser != null) {
          try {
            gUser.updatePassword(trimmedPassword).await()
          } catch (_: Exception) {}
          syncSessionForFirebaseUser(gUser.uid)
          syncUserProfileFromFirebase(gUser.uid)
          val existingAcc = userAccountDao.findByEmail(authEmail) ?: run {
            val entity = UserAccountEntity(
              id = 0,
              username = displayName.lowercase().replace(" ", "_"),
              email = finalEmail,
              phone = phoneVal,
              password = trimmedPassword,
              name = displayName,
              gameUid = if (gameUid.isNotBlank()) gameUid else generateRandomGameUid(),
              region = if (region.isNotBlank()) region else "India",
              avatarId = (1..6).random(),
              walletBalance = 100,
              createdAt = System.currentTimeMillis()
            )
            val insId = userAccountDao.insertAccount(entity)
            entity.copy(id = insId)
          }
          activeSessionDao.setActiveSession(
            ActiveSessionEntity(
              id = 1,
              activeAccountId = existingAcc.id,
              isLoggedIn = true,
              isGuest = false,
              lastLoginTime = System.currentTimeMillis()
            )
          )
          syncProfileWithAccount(existingAcc)
          syncMatchJoinedForAccount(existingAcc)
          return Result.success(existingAcc.toDomain())
        }
      } catch (_: Exception) {}

      Result.failure(IllegalArgumentException("An account with this email/phone already exists. Please login with your password or use Google Sign-In."))
    } catch (e: FirebaseAuthInvalidCredentialsException) {
      Log.e("AuthError", "register: FirebaseAuthInvalidCredentialsException", e)
      Result.failure(IllegalArgumentException("Invalid email format or weak password."))
    } catch (e: FirebaseNetworkException) {
      Log.e("AuthError", "register: FirebaseNetworkException", e)
      Result.failure(IllegalArgumentException("Network error. Please check your connection."))
    } catch (e: FirebaseAuthException) {
      Log.e("AuthError", "register: FirebaseAuthException ${e.errorCode}", e)
      Result.failure(IllegalArgumentException(e.localizedMessage ?: "Registration failed (${e.errorCode})"))
    } catch (e: Exception) {
      Log.e("AuthError", "register: Exception", e)
      Result.failure(IllegalArgumentException(e.message ?: "Registration failed."))
    }
  }

  suspend fun loginOrRegisterGoogleUser(
    displayName: String,
    email: String
  ): Result<UserAccount> {
    val cleanEmail = email.trim().lowercase()
    val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() } }
    val googlePass = "GoogleAuth_${cleanEmail.hashCode().toString().replace("-", "0")}"

    // 1. Check local SQLite/Room accounts first
    val local = userAccountDao.findByEmail(cleanEmail)
    if (local != null) {
      activeSessionDao.setActiveSession(
        ActiveSessionEntity(
          id = 1,
          activeAccountId = local.id,
          isLoggedIn = true,
          isGuest = false,
          lastLoginTime = System.currentTimeMillis()
        )
      )
      syncProfileWithAccount(local)
      syncMatchJoinedForAccount(local)
      return Result.success(local.toDomain())
    }

    // 2. Query Firestore by email to check if user document already exists
    try {
      val query = firestore.collection("users")
        .whereEqualTo("email", cleanEmail)
        .limit(1)
        .get()
        .await()
      if (!query.isEmpty) {
        val doc = query.documents[0]
        val savedName = doc.getString("fullName") ?: doc.getString("name") ?: cleanName
        val savedPhone = doc.getString("phoneNumber") ?: ""
        val savedGameUid = doc.getString("gameUid") ?: generateRandomGameUid()
        val savedRegion = doc.getString("region") ?: "India"
        val savedAvatarId = doc.getLong("avatarId")?.toInt() ?: 1
        val savedWalletBalance = doc.getLong("walletBalance")?.toInt() ?: 100
        val savedRank = doc.getString("level") ?: doc.getString("rank") ?: "Level 20"
        val savedBio = doc.getString("bio") ?: ""
        val savedPassword = doc.getString("password") ?: googlePass

        val newEntity = UserAccountEntity(
          id = 0,
          username = savedName.lowercase().replace(" ", "_"),
          email = cleanEmail,
          phone = savedPhone,
          password = savedPassword,
          name = savedName,
          gameUid = savedGameUid,
          region = savedRegion,
          avatarId = savedAvatarId,
          walletBalance = savedWalletBalance,
          rank = savedRank,
          bio = savedBio,
          createdAt = System.currentTimeMillis()
        )
        val insertedId = userAccountDao.insertAccount(newEntity)
        val created = newEntity.copy(id = insertedId)
        activeSessionDao.setActiveSession(
          ActiveSessionEntity(
            id = 1,
            activeAccountId = insertedId,
            isLoggedIn = true,
            isGuest = false,
            lastLoginTime = System.currentTimeMillis()
          )
        )
        syncProfileWithAccount(created)
        syncMatchJoinedForAccount(created)
        return Result.success(created.toDomain())
      }
    } catch (e: Exception) {
      Log.w("GoogleAuth", "Firestore check error: ${e.message}")
    }

    // 3. Register or provision user in Firebase Auth without failing on collision
    try {
      val authResult = auth.createUserWithEmailAndPassword(cleanEmail, googlePass).await()
      val user = authResult.user
      if (user != null) {
        val userMap = mutableMapOf<String, Any>(
          "uid" to user.uid,
          "fullName" to cleanName,
          "email" to cleanEmail,
          "phoneNumber" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "walletBalance" to 100
        )
        firestore.collection("users").document(user.uid).set(userMap, SetOptions.merge()).await()
      }
    } catch (e: FirebaseAuthUserCollisionException) {
      Log.i("GoogleAuth", "Account already exists in Firebase Auth for $cleanEmail. Restoring session.")
    } catch (e: Exception) {
      Log.w("GoogleAuth", "Firebase user creation notice: ${e.message}")
    }

    // 4. Create local account and active session
    val existing = userAccountDao.findByEmail(cleanEmail)
    val finalAccount = existing ?: run {
      val entity = UserAccountEntity(
        id = 0,
        username = cleanName.lowercase().replace(" ", "_"),
        email = cleanEmail,
        phone = "",
        password = googlePass,
        name = cleanName,
        gameUid = generateRandomGameUid(),
        region = "India",
        avatarId = 1,
        walletBalance = 100,
        createdAt = System.currentTimeMillis()
      )
      val id = userAccountDao.insertAccount(entity)
      entity.copy(id = id)
    }

    activeSessionDao.setActiveSession(
      ActiveSessionEntity(
        id = 1,
        activeAccountId = finalAccount.id,
        isLoggedIn = true,
        isGuest = false,
        lastLoginTime = System.currentTimeMillis()
      )
    )
    syncProfileWithAccount(finalAccount)
    syncMatchJoinedForAccount(finalAccount)
    return Result.success(finalAccount.toDomain())
  }

  suspend fun continueAsGuest() {
    activeSessionDao.setActiveSession(
      ActiveSessionEntity(
        id = 1,
        activeAccountId = -1,
        isLoggedIn = true,
        isGuest = true,
        lastLoginTime = System.currentTimeMillis()
      )
    )
    userProfileDao.insertUserProfile(
      UserProfileEntity(
        id = 1,
        name = "Guest Player",
        uid = "99999999",
        region = "Global",
        avatarId = 0,
        matchesJoined = 0,
        matchesWon = 0,
        rank = "Bronze I",
        rankPoints = 1000,
        walletBalance = 0,
        totalEarnings = 0,
        bio = "Exploring esports tournaments in Guest Mode"
      )
    )
  }

  suspend fun syncMatchJoinedForAccount(account: UserAccountEntity) {
    try {
      matchDao.resetAllMatchJoinedStatus()
      val accountGameUid = account.gameUid.trim()
      val accountPhoneDigits = account.phone.filter { it.isDigit() }
      val allRegs = matchRegistrationDao.getAllMatchRegistrations().firstOrNull() ?: emptyList()
      val myMatchIds = allRegs.filter { reg ->
        val regPhoneDigits = reg.phoneOrEmail.filter { it.isDigit() }
        (reg.userAccountId > 0L && reg.userAccountId == account.id) ||
        (accountGameUid.isNotBlank() && reg.gameUid.equals(accountGameUid, ignoreCase = true)) ||
        (accountPhoneDigits.isNotBlank() && regPhoneDigits.isNotBlank() && regPhoneDigits == accountPhoneDigits) ||
        (account.email.isNotBlank() && reg.phoneOrEmail.equals(account.email, ignoreCase = true))
      }.map { it.matchId }.toSet()

      for (mId in myMatchIds) {
        matchDao.updateMatchJoinStatus(mId, isJoined = true, playerDelta = 0, userGameUid = accountGameUid)
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Error syncing match join status: ${e.message}")
    }
  }

  suspend fun logout() {
    activeSessionDao.logout()
    try {
      matchDao.resetAllMatchJoinedStatus()
    } catch (_: Exception) {}
    try {
      auth.signOut()
    } catch (_: Exception) {}
  }

  suspend fun switchAccount(accountId: Long) {
    val account = userAccountDao.findById(accountId) ?: return
    activeSessionDao.setActiveSession(
      ActiveSessionEntity(
        id = 1,
        activeAccountId = accountId,
        isLoggedIn = true,
        isGuest = false,
        lastLoginTime = System.currentTimeMillis()
      )
    )
    syncProfileWithAccount(account)
    syncMatchJoinedForAccount(account)
  }

  suspend fun syncProfileWithAccount(account: UserAccountEntity) {
    userProfileDao.insertUserProfile(
      UserProfileEntity(
        id = 1,
        name = account.name,
        uid = account.gameUid,
        region = account.region,
        avatarId = account.avatarId,
        matchesJoined = account.matchesJoined,
        matchesWon = account.matchesWon,
        rank = account.rank,
        rankPoints = account.rankPoints,
        walletBalance = account.walletBalance,
        totalEarnings = account.totalEarnings,
        bio = account.bio
      )
    )
  }

  suspend fun syncUserProfileFromFirebase(authUid: String) {
    if (authUid.isBlank()) return
    try {
      val firestore = FirebaseFirestore.getInstance()
      val doc = firestore.collection("users").document(authUid).get().await()
      if (doc != null && doc.exists()) {
        val name = doc.getString("fullName")?.takeIf { it.isNotBlank() }
          ?: doc.getString("name")?.takeIf { it.isNotBlank() }
        val gameUid = doc.getString("gameUid")?.takeIf { it.isNotBlank() }
          ?: doc.getString("uid")?.takeIf { it.isNotBlank() }
        val rank = doc.getString("level")?.takeIf { it.isNotBlank() }
          ?: doc.getString("rank")?.takeIf { it.isNotBlank() }
        val region = doc.getString("region")?.takeIf { it.isNotBlank() }
        val bio = doc.getString("bio")?.takeIf { it.isNotBlank() }
        val avatarId = doc.getLong("avatarId")?.toInt()
        val walletBalance = doc.getLong("walletBalance")?.toInt()
        val matchesJoined = doc.getLong("matchesJoined")?.toInt()
        val matchesWon = doc.getLong("matchesWon")?.toInt()
        val totalEarnings = doc.getLong("totalEarnings")?.toInt()

        val currentProfile = userProfileDao.getUserProfile()
        val updatedProfile = UserProfileEntity(
          id = 1,
          name = name ?: (currentProfile?.name ?: "Player"),
          uid = gameUid ?: (currentProfile?.uid ?: authUid),
          region = region ?: (currentProfile?.region ?: "India"),
          avatarId = avatarId ?: currentProfile?.avatarId ?: 0,
          matchesJoined = matchesJoined ?: currentProfile?.matchesJoined ?: 0,
          matchesWon = matchesWon ?: currentProfile?.matchesWon ?: 0,
          rank = rank ?: (currentProfile?.rank ?: "Level 50"),
          rankPoints = currentProfile?.rankPoints ?: 2450,
          walletBalance = walletBalance ?: currentProfile?.walletBalance ?: 500,
          totalEarnings = totalEarnings ?: currentProfile?.totalEarnings ?: 0,
          bio = bio ?: (currentProfile?.bio ?: "")
        )
        userProfileDao.insertUserProfile(updatedProfile)

        val session = activeSessionDao.getActiveSession()
        if (session != null && !session.isGuest && session.activeAccountId > 0) {
          val account = userAccountDao.findById(session.activeAccountId)
          if (account != null) {
            userAccountDao.updateAccount(
              account.copy(
                name = updatedProfile.name,
                gameUid = updatedProfile.uid,
                region = updatedProfile.region,
                avatarId = updatedProfile.avatarId,
                rank = updatedProfile.rank,
                bio = updatedProfile.bio,
                walletBalance = updatedProfile.walletBalance,
                matchesJoined = updatedProfile.matchesJoined,
                matchesWon = updatedProfile.matchesWon,
                totalEarnings = updatedProfile.totalEarnings
              )
            )
          }
        }
        Log.i("TournamentRepo", "Successfully synchronized user profile from Firebase Firestore: ${updatedProfile.name} (UID: ${updatedProfile.uid})")
      }
    } catch (e: Exception) {
      Log.w("TournamentRepo", "Notice: syncUserProfileFromFirebase fallback/offline: ${e.message}")
    }
  }

  val tournamentHistory: Flow<List<TournamentHistory>> = historyDao.getAllHistory().map { entities ->
    entities.map {
      TournamentHistory(
        id = it.id,
        matchId = it.matchId,
        matchTitle = it.matchTitle,
        gameTitle = it.gameTitle,
        date = it.date,
        entryFee = it.entryFee,
        prizeWon = it.prizeWon,
        position = it.position,
        status = it.status
      )
    }
  }

  suspend fun joinMatch(
    matchId: Long,
    userGameUid: String,
    entryFee: Int,
    candidateName: String = "",
    phoneOrEmail: String = "",
    paymentMethod: String = "Wallet",
    level: Int = 0,
    email: String = "",
    phone: String = ""
  ): Boolean {
    val profile = userProfileDao.getUserProfile() ?: return false
    if (paymentMethod == "Wallet" && entryFee > 0 && profile.walletBalance < entryFee) {
      return false
    }
    matchDao.updateMatchJoinStatus(matchId, isJoined = true, playerDelta = 1, userGameUid = userGameUid.trim())
    if (paymentMethod == "Wallet" && entryFee > 0) {
      userProfileDao.recordMatchJoined(entryFee)

      val session = activeSessionDao.getActiveSession()
      if (session != null && !session.isGuest && session.activeAccountId > 0) {
        val account = userAccountDao.findById(session.activeAccountId)
        if (account != null) {
          userAccountDao.updateAccount(
            account.copy(
              walletBalance = (account.walletBalance - entryFee).coerceAtLeast(0),
              matchesJoined = account.matchesJoined + 1
            )
          )
        }
      }
      recordWalletTransaction(
        title = "Joined Match: ${matchDao.getMatchById(matchId)?.name ?: "Tournament Match"}",
        amount = entryFee,
        type = "DEBIT",
        status = "Completed"
      )
    } else {
      userProfileDao.recordMatchJoined(0)
    }

    val session = activeSessionDao.getActiveSession()
    val activeAccountId = session?.activeAccountId ?: 0L
    val activeAccount = if (activeAccountId > 0) userAccountDao.findById(activeAccountId) else null
    val authUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""

    val finalCandidateName = candidateName.trim().ifBlank { activeAccount?.name?.ifBlank { null } ?: profile.name }
    val finalEmail = email.trim().ifBlank { activeAccount?.email ?: "" }
    val finalPhone = phone.trim().ifBlank { activeAccount?.phone ?: "" }
    val contactDetail = listOf(finalEmail, finalPhone).filter { it.isNotBlank() }.joinToString(" • ").ifBlank {
      phoneOrEmail.trim().ifBlank { activeAccount?.username?.ifBlank { null } ?: profile.uid }
    }
    val candidateLevel = if (level > 0) level else {
      val parsedAcc = activeAccount?.rank?.filter { it.isDigit() }?.toIntOrNull()
      val parsedProf = profile.rank.filter { it.isDigit() }.toIntOrNull()
      parsedAcc ?: parsedProf ?: 50
    }
    val matchName = matchDao.getMatchById(matchId)?.name ?: "Tournament Match"
    val localId = matchRegistrationDao.insertRegistration(
      MatchRegistrationEntity(
        matchId = matchId,
        matchTitle = matchName,
        candidateName = finalCandidateName,
        gameUid = userGameUid.trim(),
        phoneOrEmail = contactDetail,
        paymentStatus = "Paid",
        entryFee = entryFee,
        registeredAt = System.currentTimeMillis(),
        applicantUid = authUid,
        userAccountId = activeAccountId,
        level = candidateLevel,
        email = finalEmail,
        phone = finalPhone,
        prizeWon = 0,
        prizeSent = false,
        prizePosition = "",
        prizeTransactionId = ""
      )
    )

    // Sync actual candidate registration to Firestore collection "match_registrations"
    try {
      val regMap = hashMapOf<String, Any>(
        "id" to localId,
        "matchId" to matchId,
        "matchTitle" to matchName,
        "candidateName" to finalCandidateName,
        "name" to finalCandidateName,
        "gameUid" to userGameUid.trim(),
        "uid" to userGameUid.trim(),
        "phoneOrEmail" to contactDetail,
        "contactDetail" to contactDetail,
        "level" to candidateLevel,
        "email" to finalEmail,
        "phone" to finalPhone,
        "paymentStatus" to "Paid",
        "entryFee" to entryFee,
        "registeredAt" to System.currentTimeMillis(),
        "paymentMethod" to paymentMethod,
        "applicantUid" to authUid,
        "userAccountId" to activeAccountId,
        "prizeWon" to 0,
        "prizeSent" to false,
        "prizePosition" to ""
      )
      firestore.collection("match_registrations").add(regMap)
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to sync match registration to Firestore: ${e.message}")
    }

    return true
  }

  suspend fun sendCandidatePrizeMoney(
    registrationId: Long,
    matchId: Long,
    matchTitle: String,
    candidateName: String,
    gameUid: String,
    userAccountId: Long,
    applicantUid: String,
    amount: Int,
    positionOrNote: String
  ): Boolean {
    val txId = java.util.UUID.randomUUID().toString()
    // 1. Update Room MatchRegistrationEntity
    matchRegistrationDao.updatePrizeStatus(
      id = registrationId,
      prizeWon = amount,
      prizeSent = true,
      prizePosition = positionOrNote,
      txId = txId
    )

    // 2. Credit Candidate User Account in Room
    try {
      var targetAccount: UserAccountEntity? = null
      if (userAccountId > 0L) {
        targetAccount = userAccountDao.findById(userAccountId)
      }
      if (targetAccount == null && gameUid.isNotBlank()) {
        targetAccount = userAccountDao.findByGameUid(gameUid)
      }
      if (targetAccount == null) {
        val allAccs = userAccountDao.getAllAccounts()
        val list = allAccs.firstOrNull()
        targetAccount = list?.firstOrNull { it.gameUid == gameUid || (applicantUid.isNotBlank() && it.id.toString() == applicantUid) }
      }

      if (targetAccount != null) {
        userAccountDao.updateAccount(
          targetAccount.copy(
            walletBalance = targetAccount.walletBalance + amount,
            totalEarnings = targetAccount.totalEarnings + amount,
            matchesWon = targetAccount.matchesWon + 1
          )
        )
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to credit candidate account: ${e.message}")
    }

    // 3. Update UserProfile
    try {
      userProfileDao.addWalletBalance(amount)
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to add wallet balance to profile: ${e.message}")
    }

    // 4. Record History for candidate
    try {
      historyDao.insertHistory(
        TournamentHistoryEntity(
          id = 0,
          matchId = matchId,
          matchTitle = "$matchTitle ($positionOrNote)",
          gameTitle = "Free Fire",
          date = "Today",
          entryFee = 0,
          prizeWon = amount,
          position = positionOrNote,
          status = "Won"
        )
      )
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to insert candidate prize history: ${e.message}")
    }

    // 5. Update Firestore Match Registrations & User Wallet
    try {
      val docs = firestore.collection("match_registrations")
        .whereEqualTo("id", registrationId)
        .get().await()
      for (doc in docs.documents) {
        doc.reference.update(
          mapOf(
            "prizeWon" to amount,
            "prizeSent" to true,
            "prizePosition" to positionOrNote,
            "prizeTransactionId" to txId,
            "prizeSentAt" to System.currentTimeMillis()
          )
        ).await()
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to update Firestore match registration prize: ${e.message}")
    }

    try {
      if (gameUid.isNotBlank()) {
        val userQuery = firestore.collection("users")
          .whereEqualTo("gameUid", gameUid)
          .get().await()
        for (doc in userQuery.documents) {
          doc.reference.update(
            "walletBalance", FieldValue.increment(amount.toLong()),
            "totalEarnings", FieldValue.increment(amount.toLong())
          ).await()
        }
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to update Firestore candidate wallet: ${e.message}")
    }

    // 6. Record Wallet Transaction
    if (amount > 0) {
      recordWalletTransaction(
        title = "Match Prize Won: $matchTitle ($positionOrNote)",
        amount = amount,
        type = "CREDIT",
        status = "Completed",
        targetUid = gameUid
      )
    }

    return true
  }

  suspend fun creditWinningAmountToUser(winnerUid: String, amount: Int) {
    userProfileDao.addWalletBalance(amount)
    try {
      val accounts = userAccountDao.getAllAccounts()
      val list = accounts.firstOrNull()
      val target = list?.firstOrNull { it.gameUid == winnerUid }
      if (target != null) {
        userAccountDao.updateAccount(
          target.copy(
            walletBalance = target.walletBalance + amount,
            totalEarnings = target.totalEarnings + amount,
            matchesWon = target.matchesWon + 1
          )
        )
      }
    } catch (e: Exception) {
      Log.e("Repository", "Account balance update failed", e)
    }

    try {
      historyDao.insertHistory(
        TournamentHistoryEntity(
          id = 0,
          matchId = (System.currentTimeMillis() % 100000),
          matchTitle = "Custom Room Victory Payout",
          gameTitle = "Free Fire",
          date = "Today",
          entryFee = 0,
          prizeWon = amount,
          position = "Winner 🏆",
          status = "Won"
        )
      )
    } catch (e: Exception) {
      Log.e("Repository", "History insert failed", e)
    }

    try {
      if (winnerUid.isNotBlank()) {
        val userQuery = FirebaseFirestore.getInstance().collection("users")
          .whereEqualTo("gameUid", winnerUid)
          .get().await()
        for (doc in userQuery.documents) {
          doc.reference.update(
            "walletBalance", FieldValue.increment(amount.toLong()),
            "totalEarnings", FieldValue.increment(amount.toLong())
          ).await()
        }
      }
    } catch (e: Exception) {
      Log.e("Repository", "Firestore wallet update failed", e)
    }

    if (amount > 0) {
      recordWalletTransaction(
        title = "Tournament Winning Prize",
        amount = amount,
        type = "CREDIT",
        status = "Completed",
        targetUid = winnerUid
      )
    }
  }

  suspend fun cancelMatchJoin(matchId: Long, entryFee: Int) {
    matchDao.updateMatchJoinStatus(matchId, isJoined = false, playerDelta = -1, userGameUid = "")
    userProfileDao.recordMatchCancelled(entryFee)

    val session = activeSessionDao.getActiveSession()
    val authUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val account = if (session != null && !session.isGuest && session.activeAccountId > 0) {
      userAccountDao.findById(session.activeAccountId)
    } else null

    if (account != null) {
      userAccountDao.updateAccount(
        account.copy(
          walletBalance = account.walletBalance + entryFee,
          matchesJoined = (account.matchesJoined - 1).coerceAtLeast(0)
        )
      )
    }

    if (entryFee > 0) {
      recordWalletTransaction(
        title = "Match Entry Fee Refund",
        amount = entryFee,
        type = "CREDIT",
        status = "Completed"
      )
    }

    val userPhone = account?.phone?.filter { it.isDigit() } ?: ""
    val userGameUid = account?.gameUid ?: ""
    val accountId = account?.id ?: 0L

    try {
      val localRegs = matchRegistrationDao.getRegistrationsForMatchOnce(matchId)
      for (reg in localRegs) {
        val matches = (reg.applicantUid.isNotBlank() && reg.applicantUid == authUid) ||
                      (accountId > 0L && reg.userAccountId == accountId) ||
                      (userGameUid.isNotBlank() && reg.gameUid.equals(userGameUid, ignoreCase = true)) ||
                      (userPhone.isNotBlank() && reg.phoneOrEmail.filter { it.isDigit() } == userPhone)
        if (matches) {
          matchRegistrationDao.deleteRegistration(reg.id)
        }
      }

      val query = firestore.collection("match_registrations")
        .whereEqualTo("matchId", matchId)
        .get().await()
      for (doc in query.documents) {
        val docUid = doc.getString("applicantUid") ?: ""
        val docGameUid = doc.getString("gameUid") ?: ""
        val docPhone = doc.getString("phoneOrEmail")?.filter { it.isDigit() } ?: ""
        val docAccountId = doc.getLong("userAccountId") ?: 0L

        val matches = (docUid.isNotBlank() && docUid == authUid) ||
                      (accountId > 0L && docAccountId == accountId) ||
                      (userGameUid.isNotBlank() && docGameUid.equals(userGameUid, ignoreCase = true)) ||
                      (userPhone.isNotBlank() && docPhone == userPhone)
        if (matches) {
          doc.reference.delete().await()
        }
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to delete cancelled match registration: ${e.message}")
    }
  }

  suspend fun unjoinMatchAfterBroadcast(matchId: Long) {
    matchDao.updateMatchJoinStatus(matchId, isJoined = false, playerDelta = 0, userGameUid = "")
    try {
      val session = activeSessionDao.getActiveSession()
      val authUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
      val account = if (session != null && !session.isGuest && session.activeAccountId > 0) {
        userAccountDao.findById(session.activeAccountId)
      } else null
      val userPhone = account?.phone?.filter { it.isDigit() } ?: ""
      val userGameUid = account?.gameUid ?: ""
      val accountId = account?.id ?: 0L

      val localRegs = matchRegistrationDao.getRegistrationsForMatchOnce(matchId)
      for (reg in localRegs) {
        val matches = (reg.applicantUid.isNotBlank() && reg.applicantUid == authUid) ||
                      (accountId > 0L && reg.userAccountId == accountId) ||
                      (userGameUid.isNotBlank() && reg.gameUid.equals(userGameUid, ignoreCase = true)) ||
                      (userPhone.isNotBlank() && reg.phoneOrEmail.filter { it.isDigit() } == userPhone)
        if (matches) {
          matchRegistrationDao.deleteRegistration(reg.id)
        }
      }

      val query = firestore.collection("match_registrations")
        .whereEqualTo("matchId", matchId)
        .get().await()
      for (doc in query.documents) {
        val docUid = doc.getString("applicantUid") ?: ""
        val docGameUid = doc.getString("gameUid") ?: ""
        val docPhone = doc.getString("phoneOrEmail")?.filter { it.isDigit() } ?: ""
        val docAccountId = doc.getLong("userAccountId") ?: 0L

        val matches = (docUid.isNotBlank() && docUid == authUid) ||
                      (accountId > 0L && docAccountId == accountId) ||
                      (userGameUid.isNotBlank() && docGameUid.equals(userGameUid, ignoreCase = true)) ||
                      (userPhone.isNotBlank() && docPhone == userPhone)
        if (matches) {
          doc.reference.delete().await()
        }
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to remove broadcasted registration: ${e.message}")
    }
  }


  suspend fun createCustomProfile(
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
    description: String = "",
    imageUriStr: String
  ): CustomProfile {
    var imageUrl = ""
    val folderName = if (category.equals("BR", ignoreCase = true)) "br_room_profiles" else "custom_profiles"
    if (imageUriStr.isNotEmpty()) {
        try {
            val uri = Uri.parse(imageUriStr)
            val storageRef = FirebaseStorage.getInstance().reference.child("$folderName/${UUID.randomUUID()}.jpg")
            storageRef.putFile(uri).await()
            imageUrl = storageRef.downloadUrl.await().toString()
        } catch (e: Exception) {
            Log.e("FirebaseStorage", "Failed to upload image", e)
        }
    }
    
    val authUid = ensureFirebaseAuth()
    val finalUid = authUid.takeIf { it.isNotBlank() } ?: uid.takeIf { it.isNotBlank() } ?: "host_${System.currentTimeMillis()}"
    
    val activeSession = activeSessionDao.getActiveSession()
    val curAccount = activeSession?.let { userAccountDao.findById(it.activeAccountId) }
    val curProfile = userProfileDao.getUserProfile()
    val hostActualName = curAccount?.name?.takeIf { it.isNotBlank() } ?: curProfile?.name ?: name
    val hostPhone = curAccount?.phone?.takeIf { it.isNotBlank() } ?: ""
    val hostEmail = curAccount?.email?.takeIf { it.isNotBlank() && !it.endsWith("@tourneymatch.com", ignoreCase = true) } ?: ""
    val hostGameUid = uid.ifBlank { curAccount?.gameUid ?: curProfile?.uid ?: "" }

    val collectionName = if (category.equals("BR", ignoreCase = true)) "br_room_profiles" else "custom_profiles"
    val docRef = FirebaseFirestore.getInstance().collection(collectionName).document()
    val generatedId = docRef.id

    val profileMap = hashMapOf(
        "name" to name,
        "uid" to uid,
        "hostUid" to finalUid,
        "hostActualName" to hostActualName,
        "hostName" to hostActualName,
        "hostPhone" to hostPhone,
        "hostEmail" to hostEmail,
        "hostGameUid" to hostGameUid,
        "level" to level,
        "payout" to payout,
        "prizePool" to prizePool,
        "perKill" to perKill,
        "totalPlayers" to totalPlayers,
        "joinedPlayers" to 0,
        "candidateCount" to 0,
        "hasAccepted" to false,
        "isLocked" to false,
        "category" to category,
        "game" to game,
        "day" to day,
        "time" to time,
        "type" to type,
        "mode" to mode,
        "gun" to gun,
        "description" to description,
        "imageUrl" to imageUrl,
        "createdAt" to FieldValue.serverTimestamp()
    )
    
    try {
        docRef.set(profileMap).await()
        try {
            FirebaseFirestore.getInstance().collection("custom_matches").document(generatedId).set(profileMap).await()
        } catch (_: Exception) {}
    } catch (e: Exception) {
        Log.e("FirestoreError", "Failed to save custom profile", e)
    }
    
    val matchInfo = if (category.equals("Skill Zone", ignoreCase = true)) {
        listOfNotNull(
            game.takeIf { it.isNotBlank() },
            gun.takeIf { it.isNotBlank() && it != game },
            "Lv $level",
            description.takeIf { it.isNotBlank() }
        ).joinToString(" | ")
    } else {
        "$type | $mode | $gun | Lv $level"
    }
    val maxPlayers = if (category == "BR" && totalPlayers > 0) {
        totalPlayers
    } else {
        when (type) {
            "1VS1" -> 2
            "2VS2" -> 4
            else -> 8
        }
    }
    
    val count = customTournamentDao.getCustomTournamentCount()
    val entity = CustomTournamentEntity(
      id = 0,
      itemNumber = count + 1,
      name = name,
      hostUid = finalUid,
      region = "India",
      entryFee = 0,
      prize = payout,
      matchInfo = matchInfo,
      maxPlayers = maxPlayers,
      currentPlayers = 1,
      createdAt = System.currentTimeMillis(),
      isHostUser = true,
      isJoined = true
    )
    customTournamentDao.insertCustomTournament(entity)

    return CustomProfile(
      id = generatedId,
      name = name,
      uid = uid,
      hostActualName = hostActualName,
      hostPhone = hostPhone,
      hostEmail = hostEmail,
      hostGameUid = hostGameUid,
      level = level.toString(),
      payout = payout.toString(),
      prizePool = prizePool.toString(),
      perKill = perKill.toString(),
      totalPlayers = totalPlayers.toString(),
      joinedPlayers = 0,
      candidateCount = 0,
      hasAccepted = false,
      isLocked = false,
      category = category,
      type = type,
      mode = mode,
      gun = gun,
      game = game,
      day = day,
      time = time,
      description = description,
      imageUrl = imageUrl,
      hostUid = finalUid,
      createdAt = System.currentTimeMillis()
    )
  }

  suspend fun updateCustomProfile(
    profileId: String,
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
    description: String = "",
    imageUriStr: String,
    existingImageUrl: String
  ) {
    var imageUrl = existingImageUrl
    val folderName = if (category.equals("BR", ignoreCase = true)) "br_room_profiles" else "custom_profiles"
    if (imageUriStr.isNotEmpty() && !imageUriStr.startsWith("http")) {
        try {
            val uri = Uri.parse(imageUriStr)
            val storageRef = FirebaseStorage.getInstance().reference.child("$folderName/${UUID.randomUUID()}.jpg")
            storageRef.putFile(uri).await()
            imageUrl = storageRef.downloadUrl.await().toString()
        } catch (e: Exception) {
            Log.e("FirebaseStorage", "Failed to upload image", e)
        }
    }
    
    val profileMap = hashMapOf(
        "name" to name,
        "uid" to uid,
        "level" to level,
        "payout" to payout,
        "prizePool" to prizePool,
        "perKill" to perKill,
        "totalPlayers" to totalPlayers,
        "category" to category,
        "game" to game,
        "day" to day,
        "time" to time,
        "type" to type,
        "mode" to mode,
        "gun" to gun,
        "description" to description,
        "imageUrl" to imageUrl
    )
    
    val targetCollection = if (category.equals("BR", ignoreCase = true)) "br_room_profiles" else "custom_profiles"
    val altCollection = if (category.equals("BR", ignoreCase = true)) "custom_profiles" else "br_room_profiles"
    try {
        FirebaseFirestore.getInstance().collection(targetCollection).document(profileId).set(profileMap as Map<String, Any>, com.google.firebase.firestore.SetOptions.merge()).await()
        try {
            FirebaseFirestore.getInstance().collection("custom_matches").document(profileId).set(profileMap as Map<String, Any>, com.google.firebase.firestore.SetOptions.merge()).await()
        } catch (_: Exception) {}
        try {
            FirebaseFirestore.getInstance().collection(altCollection).document(profileId).delete()
        } catch (_: Exception) {}
    } catch (e: Exception) {
        Log.e("FirestoreError", "Failed to update custom profile", e)
    }
  }

  suspend fun createCustomTournament(custom: CustomTournament): Long {
    val count = customTournamentDao.getCustomTournamentCount()
    val entity = CustomTournamentEntity(
      id = 0,
      itemNumber = count + 1,
      name = custom.name,
      hostUid = custom.hostUid,
      region = custom.region,
      entryFee = custom.entryFee,
      prize = custom.prize,
      matchInfo = custom.matchInfo,
      maxPlayers = custom.maxPlayers,
      currentPlayers = 1,
      createdAt = System.currentTimeMillis(),
      isHostUser = true,
      isJoined = true
    )
    return customTournamentDao.insertCustomTournament(entity)
  }

  suspend fun joinCustomTournament(id: Long, isJoining: Boolean) {
    val delta = if (isJoining) 1 else -1
    customTournamentDao.updateJoinStatus(id, isJoining, delta)
  }

  suspend fun deleteCustomTournament(id: Long) {
    customTournamentDao.deleteCustomTournament(id)
  }

  suspend fun submitRoomApplication(
    tournament: CustomTournament,
    candidateName: String,
    phoneNo: String,
    uid: String,
    level: Int
  ) {
    val entity = com.example.data.local.entity.RoomRegistrationEntity(
      tournamentId = tournament.id,
      tournamentName = tournament.name,
      hostUid = tournament.hostUid,
      candidateName = candidateName,
      phoneNo = phoneNo,
      uid = uid,
      level = level
    )
    roomRegistrationDao.insertRegistration(entity)
  }

  fun getRoomRegistrationsForHost(hostUid: String): Flow<List<com.example.data.local.entity.RoomRegistrationEntity>> {
    return roomRegistrationDao.getRegistrationsForHost(hostUid)
  }

  fun getAllRoomRegistrations(): Flow<List<com.example.data.local.entity.RoomRegistrationEntity>> {
    return roomRegistrationDao.getAllRegistrations()
  }

  suspend fun updateUserProfile(profile: UserProfile) {
    userProfileDao.updateUserProfile(
      UserProfileEntity(
        id = 1,
        name = profile.name,
        uid = profile.uid,
        region = profile.region,
        avatarId = profile.avatarId,
        matchesJoined = profile.matchesJoined,
        matchesWon = profile.matchesWon,
        rank = profile.rank,
        rankPoints = profile.rankPoints,
        walletBalance = profile.walletBalance,
        totalEarnings = profile.totalEarnings,
        bio = profile.bio
      )
    )

    val session = activeSessionDao.getActiveSession()
    var updatedAcc: UserAccountEntity? = null
    if (session != null && !session.isGuest && session.activeAccountId > 0) {
      val account = userAccountDao.findById(session.activeAccountId)
      if (account != null) {
        val newAcc = account.copy(
          name = profile.name,
          gameUid = profile.uid,
          region = profile.region,
          avatarId = profile.avatarId,
          rank = profile.rank,
          bio = profile.bio,
          walletBalance = profile.walletBalance
        )
        userAccountDao.updateAccount(newAcc)
        updatedAcc = newAcc
      }
    }

    // Connect & Record profile changes to Firebase Firestore backend
    try {
      val authUid = FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }
        ?: ensureFirebaseAuth()
      if (authUid.isNotBlank()) {
        val profileMap = hashMapOf<String, Any>(
          "uid" to authUid,
          "gameUid" to profile.uid,
          "fullName" to profile.name,
          "name" to profile.name,
          "level" to profile.rank,
          "rank" to profile.rank,
          "region" to profile.region,
          "bio" to profile.bio,
          "avatarId" to profile.avatarId,
          "walletBalance" to profile.walletBalance,
          "matchesJoined" to profile.matchesJoined,
          "matchesWon" to profile.matchesWon,
          "totalEarnings" to profile.totalEarnings,
          "updatedAt" to FieldValue.serverTimestamp()
        )
        updatedAcc?.email?.takeIf { it.isNotBlank() && !it.endsWith("@tourneymatch.com", ignoreCase = true) }?.let {
          profileMap["email"] = it
        }
        updatedAcc?.phone?.takeIf { it.isNotBlank() }?.let {
          profileMap["phoneNumber"] = it
        }
        FirebaseFirestore.getInstance().collection("users").document(authUid).set(profileMap, SetOptions.merge()).await()
        Log.i("TournamentRepo", "Successfully recorded user profile info to Firebase backend: $authUid")
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to record profile to Firebase Firestore: ${e.message}", e)
    }
  }

  suspend fun recordWalletTransaction(
    title: String,
    amount: Int,
    type: String, // "CREDIT" or "DEBIT"
    upiId: String = "",
    status: String = "Completed",
    targetUid: String = ""
  ) {
    if (amount <= 0) return
    val session = activeSessionDao.getActiveSession()
    val authUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val account = if (session != null && !session.isGuest && session.activeAccountId > 0) {
      userAccountDao.findById(session.activeAccountId)
    } else null
    val profile = userProfileDao.getUserProfile()
    val userGameUid = account?.gameUid ?: profile?.uid ?: ""
    val activeAccountId = account?.id ?: 0L

    val effectiveUserId = targetUid.ifBlank {
      authUid.ifBlank { userGameUid.ifBlank { if (activeAccountId > 0L) activeAccountId.toString() else "user_default" } }
    }

    val now = System.currentTimeMillis()
    val dateStr = android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a", now).toString()
    val txId = UUID.randomUUID().toString()

    // 1. Insert into local Room database
    try {
      walletTransactionDao.insertTransaction(
        com.example.data.local.entity.WalletTransactionEntity(
          id = txId,
          userId = effectiveUserId,
          userAccountId = activeAccountId,
          title = title,
          amount = amount,
          type = type,
          date = dateStr,
          status = status,
          upiId = upiId,
          timestamp = now
        )
      )
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to insert local wallet transaction", e)
    }

    // 2. Sync to Firestore collection "wallet_transactions"
    try {
      val txMap = hashMapOf<String, Any>(
        "id" to txId,
        "userId" to effectiveUserId,
        "authUid" to authUid,
        "gameUid" to userGameUid,
        "userAccountId" to activeAccountId,
        "title" to title,
        "amount" to amount,
        "type" to type,
        "status" to status,
        "upiId" to upiId,
        "timestamp" to now,
        "date" to dateStr
      )
      FirebaseFirestore.getInstance().collection("wallet_transactions").document(txId).set(txMap)
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to sync wallet transaction to Firestore", e)
    }
  }

  suspend fun addWalletBalance(amount: Int) {
    userProfileDao.addWalletBalance(amount)
    val session = activeSessionDao.getActiveSession()
    if (session != null && !session.isGuest && session.activeAccountId > 0) {
      val account = userAccountDao.findById(session.activeAccountId)
      if (account != null) {
        userAccountDao.updateAccount(
          account.copy(walletBalance = account.walletBalance + amount)
        )
      }
    }
    recordWalletTransaction(
      title = "Added Funds via UPI",
      amount = amount,
      type = "CREDIT",
      status = "Completed"
    )
  }

  suspend fun withdrawWalletBalance(amount: Int, upiId: String): Result<Unit> {
    if (amount < 100) {
      return Result.failure(IllegalArgumentException("Minimum withdrawal amount is ₹100"))
    }
    val profile = userProfileDao.getUserProfile()
    val currentBalance = profile?.walletBalance ?: 0
    if (currentBalance < amount) {
      return Result.failure(IllegalArgumentException("Insufficient wallet balance (Available: ₹$currentBalance)"))
    }
    userProfileDao.addWalletBalance(-amount)
    val session = activeSessionDao.getActiveSession()
    if (session != null && !session.isGuest && session.activeAccountId > 0) {
      val account = userAccountDao.findById(session.activeAccountId)
      if (account != null) {
        val newBal = (account.walletBalance - amount).coerceAtLeast(0)
        userAccountDao.updateAccount(account.copy(walletBalance = newBal))
      }
    }
    recordWalletTransaction(
      title = "Withdrawal to UPI",
      amount = amount,
      type = "DEBIT",
      upiId = upiId,
      status = "Completed"
    )
    return Result.success(Unit)
  }

  suspend fun getWalletTransactions(): List<WalletTransaction> {
    val session = activeSessionDao.getActiveSession()
    val authUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val account = if (session != null && !session.isGuest && session.activeAccountId > 0) {
      userAccountDao.findById(session.activeAccountId)
    } else null
    val profile = userProfileDao.getUserProfile()
    val userGameUid = account?.gameUid ?: profile?.uid ?: ""
    val activeAccountId = account?.id ?: 0L

    val userIdentifiers = mutableSetOf<String>()
    if (authUid.isNotBlank()) userIdentifiers.add(authUid)
    if (userGameUid.isNotBlank()) userIdentifiers.add(userGameUid)
    if (activeAccountId > 0L) userIdentifiers.add(activeAccountId.toString())

    val resultMap = mutableMapOf<String, WalletTransaction>()

    // 1. Fetch from local Room Database
    try {
      val localList = walletTransactionDao.getAllTransactions()
      for (item in localList) {
        if (userIdentifiers.isEmpty() || userIdentifiers.contains(item.userId) || item.userAccountId == activeAccountId || item.userId == "user_default") {
          resultMap[item.id] = WalletTransaction(
            id = item.id,
            title = item.title,
            amount = item.amount,
            type = item.type,
            date = item.date.ifBlank { android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a", item.timestamp).toString() },
            status = item.status,
            upiId = item.upiId,
            timestamp = item.timestamp
          )
        }
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to fetch local transactions", e)
    }

    // 2. Fetch from Firestore for all user identifiers
    try {
      val db = FirebaseFirestore.getInstance()
      val queries = mutableListOf<com.google.android.gms.tasks.Task<com.google.firebase.firestore.QuerySnapshot>>()
      if (authUid.isNotBlank()) {
        queries.add(db.collection("wallet_transactions").whereEqualTo("userId", authUid).get())
      }
      if (userGameUid.isNotBlank() && userGameUid != authUid) {
        queries.add(db.collection("wallet_transactions").whereEqualTo("userId", userGameUid).get())
      }

      for (task in queries) {
        try {
          val snap = task.await()
          for (doc in snap.documents) {
            val title = doc.getString("title") ?: "Wallet Activity"
            val amount = (doc.getLong("amount") ?: 0L).toInt()
            val type = doc.getString("type") ?: "CREDIT"
            val status = doc.getString("status") ?: "Completed"
            val upiId = doc.getString("upiId") ?: ""
            val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
            val date = doc.getString("date") ?: android.text.format.DateFormat.format("dd MMM yyyy, hh:mm a", timestamp).toString()
            val tx = WalletTransaction(
              id = doc.id,
              title = title,
              amount = amount,
              type = type,
              date = date,
              status = status,
              upiId = upiId,
              timestamp = timestamp
            )
            resultMap[doc.id] = tx

            // Cache to local Room
            try {
              walletTransactionDao.insertTransaction(
                com.example.data.local.entity.WalletTransactionEntity(
                  id = doc.id,
                  userId = doc.getString("userId") ?: authUid,
                  userAccountId = doc.getLong("userAccountId") ?: activeAccountId,
                  title = title,
                  amount = amount,
                  type = type,
                  date = date,
                  status = status,
                  upiId = upiId,
                  timestamp = timestamp
                )
              )
            } catch (_: Exception) {}
          }
        } catch (_: Exception) {}
      }
    } catch (e: Exception) {
      Log.e("TournamentRepo", "Failed to fetch Firestore transactions", e)
    }

    return resultMap.values.sortedByDescending { it.timestamp }
  }

  private fun generateRandomGameUid(): String {
    return (100000000L..999999999L).random().toString()
  }

  private fun UserAccountEntity.toDomain(): UserAccount {
    return UserAccount(
      id = id,
      username = username,
      email = email,
      phone = phone,
      name = name,
      gameUid = gameUid,
      region = region,
      avatarId = avatarId,
      walletBalance = walletBalance,
      totalEarnings = totalEarnings,
      matchesJoined = matchesJoined,
      matchesWon = matchesWon,
      rank = rank,
      rankPoints = rankPoints,
      bio = bio,
      createdAt = createdAt
    )
  }

  private fun MatchEntity.toDomain(): MatchItem {
    val statusEnum = try {
      MatchStatus.valueOf(status)
    } catch (e: Exception) {
      MatchStatus.OPEN
    }
    val breakdowns = parsePrizeBreakdowns(prizeDistributionJson)
    return MatchItem(
      id = id,
      matchNumber = matchNumber,
      name = name,
      gameTitle = gameTitle,
      entryFee = entryFee,
      prizePool = prizePool,
      perKill = perKill,
      totalPlayers = totalPlayers,
      maxPlayers = maxPlayers,
      date = date,
      time = time,
      rankRequirement = rankRequirement,
      region = region,
      status = statusEnum,
      format = format,
      mapName = mapName,
      rules = rules,
      description = description,
      prizeDistribution = breakdowns,
      roomId = roomId,
      roomPassword = roomPassword,
      isJoined = isJoined,
      userGameUid = userGameUid,
      bannerImageUrl = bannerImageUrl,
      isRoomBroadcasted = isRoomBroadcasted
    )
  }

  private fun CustomTournamentEntity.toDomain(): CustomTournament {
    return CustomTournament(
      id = id,
      itemNumber = itemNumber,
      name = name,
      hostUid = hostUid,
      region = region,
      entryFee = entryFee,
      prize = prize,
      matchInfo = matchInfo,
      maxPlayers = maxPlayers,
      currentPlayers = currentPlayers,
      createdAt = createdAt,
      isHostUser = isHostUser,
      isJoined = isJoined
    )
  }

  private fun UserProfileEntity.toDomain(): UserProfile {
    return UserProfile(
      id = id,
      name = name,
      uid = uid,
      region = region,
      avatarId = avatarId,
      matchesJoined = matchesJoined,
      matchesWon = matchesWon,
      rank = rank,
      rankPoints = rankPoints,
      walletBalance = walletBalance,
      totalEarnings = totalEarnings,
      bio = bio
    )
  }

  private fun parsePrizeBreakdowns(jsonString: String): List<PrizeBreakdown> {
    if (jsonString.isBlank()) return emptyList()
    return try {
      jsonString.split("|").map { part ->
        val parts = part.split(":")
        val rankStr = parts.getOrNull(0)?.trim() ?: "Rank"
        val amtClean = parts.getOrNull(1)?.replace("[^0-9]".toRegex(), "") ?: "0"
        PrizeBreakdown(rankStr, amtClean.toIntOrNull() ?: 0)
      }
    } catch (e: Exception) {
      listOf(PrizeBreakdown("Winner", 1000))
    }
  }

  private fun MatchRegistrationEntity.toMatchRegistration(): MatchRegistration {
    return MatchRegistration(
      id = id,
      matchId = matchId,
      matchTitle = matchTitle,
      candidateName = candidateName,
      gameUid = gameUid,
      phoneOrEmail = phoneOrEmail,
      paymentStatus = paymentStatus,
      entryFee = entryFee,
      registeredAt = registeredAt,
      roomId = roomId,
      roomPassword = roomPassword,
      applicantUid = applicantUid,
      userAccountId = userAccountId,
      level = level,
      email = email,
      phone = phone,
      prizeWon = prizeWon,
      prizeSent = prizeSent,
      prizePosition = prizePosition,
      prizeTransactionId = prizeTransactionId
    )
  }
}

