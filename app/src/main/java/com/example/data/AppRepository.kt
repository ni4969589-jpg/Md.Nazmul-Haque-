package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlin.math.log2

sealed class JoinResult {
    object Success : JoinResult()
    data class Error(val message: String) : JoinResult()
}

class AppRepository(private val appDao: AppDao) {

    val allTournaments: Flow<List<Tournament>> = appDao.getTournaments()
    val noticeBoard: Flow<NoticeBoard?> = appDao.getNoticeBoard()
    val allUsers: Flow<List<User>> = appDao.getAllUsers()
    val pendingTransactions: Flow<List<WalletTransaction>> = appDao.getPendingTransactions()
    val disputedMatches: Flow<List<BracketMatch>> = appDao.getDisputedMatches()

    fun getTournamentById(id: Int): Flow<Tournament?> = appDao.getTournamentById(id)
    fun getMatchesForTournament(tournamentId: Int): Flow<List<BracketMatch>> = appDao.getMatchesForTournament(tournamentId)
    fun getTransactionsForUser(userId: Int): Flow<List<WalletTransaction>> = appDao.getTransactionsForUser(userId)
    fun getUserById(userId: Int): Flow<User?> = appDao.getUserById(userId)

    suspend fun getUserByIdSuspend(userId: Int): User? = appDao.getUserByIdSuspend(userId)

    suspend fun insertUser(user: User): Long = appDao.insertUser(user)

    // --- INITIALIZATION / SEEDING ---
    suspend fun seedInitialData() {
        // 1. Seed Notice Board
        val currentNotice = appDao.getNoticeBoardSuspend()
        if (currentNotice == null) {
            appDao.insertNoticeBoard(
                NoticeBoard(
                    id = 1,
                    noticeText = "ফ্রি ফায়ার টুর্নামেন্ট প্লাটফর্মে আপনাকে স্বাগতম! এখানে আপনি প্রতিদিন অসংখ্য টুর্নামেন্ট খেলে হাজার হাজার টাকা জিতে নিতে পারেন। কোনো সমস্যার সম্মুখীন হলে আমাদের হোয়াটসঅ্যাপ অথবা ফেসবুক মেসেঞ্জারে যোগাযোগ করুন।",
                    whatsAppLink = "https://wa.me/8801700000000",
                    messengerLink = "https://m.me/freefiretournaments"
                )
            )
        }

        // 2. Seed Users if empty
        val existingUsers = appDao.getAllUsers().first()
        if (existingUsers.isEmpty()) {
            // Main User
            appDao.insertUser(
                User(
                    name = "Mamba Gamer",
                    mobile = "01712345678",
                    gameName = "MAMBA_YT",
                    gameUid = "552391048",
                    walletBalance = 500.0
                )
            )

            // 40 Bot/Dummy Users to support bracket pairings
            val botNames = listOf(
                "Sniper_King", "Headshot_Pro", "NoobGamer", "Viper_FF", "Tornado", "Alpha_Gamer",
                "Dynamo", "Krish_YT", "Killer_Instinct", "Zero_Death", "Shadow_Ninja", "Dark_Knight",
                "Ghost_Rider", "Cyber_Samurai", "Bullet_Storm", "Fire_Soul", "Lethal_Weapon",
                "Doom_Bringer", "Reaper", "Frost_Bite", "Apex_Predator", "Thunder_Bolt", "Wild_Fire",
                "Raging_Bull", "Iron_Man_FF", "Venom", "Spider_Gamer", "Captain_FF", "Wolf_Pack",
                "Solo_Hunter", "Silent_Killer", "Pixel_Master", "Titan_Gamer", "Phoenix", "Blaze",
                "Raptor", "Slayer", "Odin_FF", "Thor_YT", "Loki_Gamer"
            )

            botNames.forEachIndexed { index, name ->
                appDao.insertUser(
                    User(
                        name = name.replace("_", " "),
                        mobile = "018${1000000 + index}",
                        gameName = name,
                        gameUid = "${100000000 + index * 3421}",
                        walletBalance = 50.0
                    )
                )
            }
        }

        // 3. Seed some default tournaments to make the app look dynamic right away
        val existingTournaments = appDao.getTournaments().first()
        if (existingTournaments.isEmpty()) {
            val now = System.currentTimeMillis()
            appDao.insertTournament(
                Tournament(
                    title = "Lone Wolf (1v1) - Weekly Cup",
                    rules = "১. কোনো প্রকার হ্যাক বা থার্ড পার্টি অ্যাপ ব্যবহার করা যাবে না।\n২. রুম আইডি পাসওয়ার্ড ম্যাচ শুরু হওয়ার ১৫ মিনিট আগে দেওয়া হবে।\n৩. ম্যাচ শেষে স্ক্রিনশট আপলোড করা বাধ্যতামূলক।\n৪. কোনো বিরোধ সৃষ্টি হলে এডমিনের সিদ্ধান্তই চূড়ান্ত বলে গণ্য হবে।",
                    entryFee = 50.0,
                    prizePool = 350.0,
                    playerSize = 8,
                    type = "Lone Wolf (1v1)",
                    status = "Upcoming",
                    matchTime = now + 3600 * 1000 * 2 // 2 hours from now
                )
            )

            appDao.insertTournament(
                Tournament(
                    title = "CS Rank (4v4) - Showdown",
                    rules = "১. টুর্নামেন্টটি কেবল ৪ বনাম ৪ স্কোয়াড আকারে খেলা হবে।\n২. সব খেলোয়াড়কে অবশ্যই রেজিস্টার্ড নাম দিয়ে রুমে প্রবেশ করতে হবে।\n৩. কোনো ধরনের অশোভন আচরণ বা হ্যাক ব্যবহার করলে দল ডিসকোয়ালিফাই হবে।\n৪. স্ক্রিনশট সঠিক সময়ে আপলোড করুন।",
                    entryFee = 100.0,
                    prizePool = 1500.0,
                    playerSize = 16,
                    type = "CS Rank (4v4)",
                    status = "Upcoming",
                    matchTime = now + 3600 * 1000 * 24 // 1 day from now
                )
            )

            appDao.insertTournament(
                Tournament(
                    title = "CS Rank (4v4) - Beginner Friendly",
                    rules = "নতুন প্লেয়ারদের জন্য বিশেষ টুর্নামেন্ট।\nপ্রাইজ পুল ও সম্মান দুই-ই থাকছে। হ্যাকিং নিষিদ্ধ।",
                    entryFee = 20.0,
                    prizePool = 300.0,
                    playerSize = 16,
                    type = "CS Rank (4v4)",
                    status = "Upcoming",
                    matchTime = now + 1800 * 1000 // 30 mins from now
                )
            )
        }
    }

    // --- RE-SEED / RESET ACTION ---
    suspend fun resetAndReSeed() {
        // Insert preset tournaments for test coverage
        val now = System.currentTimeMillis()
        val appUser = appDao.getAllUsers().first().firstOrNull { !it.isBanned } ?: return
        
        val tId = appDao.insertTournament(
            Tournament(
                title = "1v1 Quick Clash",
                rules = "১. দ্রুত খেলুন এবং স্ক্রিনশট জমা দিন।",
                entryFee = 10.0,
                prizePool = 150.0,
                playerSize = 8,
                type = "Lone Wolf (1v1)",
                status = "Upcoming",
                matchTime = now + 600 * 1000 // 10 minutes from now
            )
        )
    }

    // --- WALLET OPERATIONS ---
    suspend fun depositFunds(userId: Int, amount: Double, method: String, senderNumber: String, txId: String) {
        val transaction = WalletTransaction(
            userId = userId,
            type = "Deposit",
            amount = amount,
            method = method,
            senderNumber = senderNumber,
            txId = txId,
            status = "Pending"
        )
        appDao.insertTransaction(transaction)
    }

    suspend fun withdrawFunds(userId: Int, amount: Double, method: String, receiverNumber: String): JoinResult {
        val user = appDao.getUserByIdSuspend(userId) ?: return JoinResult.Error("User not found")
        if (user.isBanned) {
            return JoinResult.Error("You are banned and cannot withdraw funds.")
        }
        if (user.walletBalance < amount) {
            return JoinResult.Error("Insufficient balance for withdrawal.")
        }

        // Deduct balance instantly
        val updatedUser = user.copy(walletBalance = user.walletBalance - amount)
        appDao.updateUser(updatedUser)

        val transaction = WalletTransaction(
            userId = userId,
            type = "Withdraw",
            amount = amount,
            method = method,
            senderNumber = receiverNumber,
            txId = "", // No TxId initially for cashout requests
            status = "Pending"
        )
        appDao.insertTransaction(transaction)
        return JoinResult.Success
    }

    suspend fun approveTransaction(transactionId: Int): Boolean {
        val tx = appDao.getTransactionByIdSuspend(transactionId) ?: return false
        if (tx.status != "Pending") return false

        val updatedTx = tx.copy(status = "Approved")
        appDao.updateTransaction(updatedTx)

        if (tx.type == "Deposit") {
            // Add funds to user
            val user = appDao.getUserByIdSuspend(tx.userId)
            if (user != null) {
                appDao.updateUser(user.copy(walletBalance = user.walletBalance + tx.amount))
            }
        }
        // Withdraw already deducted balance from the user at submission time
        return true
    }

    suspend fun rejectTransaction(transactionId: Int): Boolean {
        val tx = appDao.getTransactionByIdSuspend(transactionId) ?: return false
        if (tx.status != "Pending") return false

        val updatedTx = tx.copy(status = "Rejected")
        appDao.updateTransaction(updatedTx)

        if (tx.type == "Withdraw") {
            // Refund the user since it was rejected
            val user = appDao.getUserByIdSuspend(tx.userId)
            if (user != null) {
                appDao.updateUser(user.copy(walletBalance = user.walletBalance + tx.amount))
            }
        }
        return true
    }

    // --- REGISTRATION & BRACKET AUTO-PAIRING ---
    suspend fun joinTournament(userId: Int, tournamentId: Int): JoinResult {
        val user = appDao.getUserByIdSuspend(userId) ?: return JoinResult.Error("User not found")
        if (user.isBanned) {
            return JoinResult.Error("You are banned and cannot register.")
        }
        val tournament = appDao.getTournamentByIdSuspend(tournamentId) ?: return JoinResult.Error("Tournament not found")
        
        if (tournament.status != "Upcoming") {
            return JoinResult.Error("Registration is closed or tournament has already started.")
        }

        // Check if already registered
        val registrations = appDao.getRegistrationsForTournamentSuspend(tournamentId)
        if (registrations.any { it.userId == userId }) {
            return JoinResult.Error("You are already registered for this tournament.")
        }

        if (registrations.size >= tournament.playerSize) {
            return JoinResult.Error("Tournament is already full.")
        }

        if (user.walletBalance < tournament.entryFee) {
            return JoinResult.Error("Insufficient balance. Please deposit funds first.")
        }

        // Deduct entry fee
        val updatedUser = user.copy(walletBalance = user.walletBalance - tournament.entryFee)
        appDao.updateUser(updatedUser)

        // Add registration
        appDao.insertRegistration(Registration(tournamentId = tournamentId, userId = userId))

        // Update count
        val newCount = registrations.size + 1
        val updatedTournament = tournament.copy(currentRegisteredCount = newCount)
        appDao.updateTournament(updatedTournament)

        // Auto generate bracket if it's now full
        if (newCount >= tournament.playerSize) {
            autoFillAndGenerateBracket(tournamentId)
        }

        return JoinResult.Success
    }

    // Seeding remaining slots with bot players so we can simulate/test brackets easily
    suspend fun autoFillAndGenerateBracket(tournamentId: Int) {
        val tournament = appDao.getTournamentByIdSuspend(tournamentId) ?: return
        val currentRegistrations = appDao.getRegistrationsForTournamentSuspend(tournamentId)
        val needed = tournament.playerSize - currentRegistrations.size

        val registeredUserIds = currentRegistrations.map { it.userId }.toMutableList()

        if (needed > 0) {
            // Get bots that are not currently registered to fill remaining slots
            val allUsersList = appDao.getAllUsers().first()
            val bots = allUsersList.filter { it.id != 1 && !it.isBanned && it.id !in registeredUserIds }
            val filledBots = bots.take(needed)

            for (bot in filledBots) {
                appDao.insertRegistration(Registration(tournamentId = tournamentId, userId = bot.id))
                registeredUserIds.add(bot.id)
            }
        }

        // Update tournament state
        appDao.updateTournament(
            tournament.copy(
                currentRegisteredCount = tournament.playerSize,
                status = "Ongoing",
                roomId = "ROOM-${100000 + (Math.random() * 900000).toInt()}",
                roomPassword = "${1000 + (Math.random() * 9000).toInt()}"
            )
        )

        // Generate the bracket matches
        generateBracketsForPlayers(tournamentId, tournament.playerSize, registeredUserIds)
    }

    private suspend fun generateBracketsForPlayers(tournamentId: Int, playerSize: Int, playerIds: List<Int>) {
        val shuffledPlayers = playerIds.shuffled()
        val numRounds = log2(playerSize.toDouble()).toInt()
        
        // Delete any existing matches just in case
        val matchesToInsert = mutableListOf<BracketMatch>()

        // Generate Round 0 (Quarter-Finals/Round of 16/Round of 32 etc.)
        val matchesInRound0 = playerSize / 2
        for (i in 0 until matchesInRound0) {
            val p1 = shuffledPlayers.getOrNull(i * 2)
            val p2 = shuffledPlayers.getOrNull(i * 2 + 1)
            
            matchesToInsert.add(
                BracketMatch(
                    tournamentId = tournamentId,
                    roundIndex = 0,
                    roundName = getRoundNameForIndex(0, numRounds),
                    matchIndexInRound = i,
                    player1Id = p1,
                    player2Id = p2,
                    status = "Pending"
                )
            )
        }

        // Generate Subsequent Rounds (initially empty)
        var matchesInPrevRound = matchesInRound0
        for (round in 1 until numRounds) {
            val matchesInThisRound = matchesInPrevRound / 2
            for (i in 0 until matchesInThisRound) {
                matchesToInsert.add(
                    BracketMatch(
                        tournamentId = tournamentId,
                        roundIndex = round,
                        roundName = getRoundNameForIndex(round, numRounds),
                        matchIndexInRound = i,
                        player1Id = null,
                        player2Id = null,
                        status = "Pending"
                    )
                )
            }
            matchesInPrevRound = matchesInThisRound
        }

        appDao.insertBracketMatches(matchesToInsert)
    }

    fun getRoundNameForIndex(roundIndex: Int, totalRounds: Int): String {
        return when (totalRounds - 1 - roundIndex) {
            0 -> "Final"
            1 -> "Semi-Finals"
            2 -> "Quarter-Finals"
            3 -> "Round of 16"
            4 -> "Round of 32"
            else -> "Round ${roundIndex + 1}"
        }
    }

    // --- RESULT SUBMISSION AND DISPUTES ---
    suspend fun submitMatchResult(matchId: Int, userId: Int, claim: String, screenshot: String?): JoinResult {
        val match = appDao.getMatchByIdSuspend(matchId) ?: return JoinResult.Error("Match not found")
        val isPlayer1 = match.player1Id == userId
        val isPlayer2 = match.player2Id == userId

        if (!isPlayer1 && !isPlayer2) {
            return JoinResult.Error("You are not a player in this match.")
        }

        val updatedMatch = if (isPlayer1) {
            match.copy(player1Claim = claim, screenshot1 = screenshot)
        } else {
            match.copy(player2Claim = claim, screenshot2 = screenshot)
        }

        // Evaluate claim combinations
        val resolvedMatch = evaluateClaims(updatedMatch)
        appDao.updateBracketMatch(resolvedMatch)

        // If the match got completed, advance the winner
        if (resolvedMatch.status == "Completed" && resolvedMatch.winnerId != null) {
            advanceWinner(resolvedMatch)
        }

        return JoinResult.Success
    }

    // Evaluate claim states:
    // P1 Claims "Won", P2 Claims "Lost" -> P1 Wins
    // P1 Claims "Lost", P2 Claims "Won" -> P2 Wins
    // P1 Claims "Lost", P2 Claims "Lost" -> Trigger Admin dispute or auto resolved? Usually we make opponent win.
    // P1 Claims "Won", P2 Claims "Won" -> Disputed
    private fun evaluateClaims(match: BracketMatch): BracketMatch {
        val c1 = match.player1Claim
        val c2 = match.player2Claim

        // If only one claim submitted so far
        if (c1 == null || c2 == null) {
            // If someone claimed Lost, we can auto-declare the other as Winner immediately
            if (c1 == "Lost") {
                return match.copy(status = "Completed", winnerId = match.player2Id)
            }
            if (c2 == "Lost") {
                return match.copy(status = "Completed", winnerId = match.player1Id)
            }
            return match // Keep pending
        }

        // Both claims submitted
        return when {
            c1 == "Won" && c2 == "Lost" -> {
                match.copy(status = "Completed", winnerId = match.player1Id)
            }
            c1 == "Lost" && c2 == "Won" -> {
                match.copy(status = "Completed", winnerId = match.player2Id)
            }
            c1 == "Won" && c2 == "Won" -> {
                match.copy(status = "Disputed", isDisputed = true)
            }
            c1 == "Lost" && c2 == "Lost" -> {
                // If both claim they lost, default to some arbitrary winner (e.g. player 1) or let admin resolve.
                // Let's mark it Completed with player1Id to keep it simple, or make it pending. Let's make it Completed with player1Id.
                match.copy(status = "Completed", winnerId = match.player1Id)
            }
            else -> match
        }
    }

    private suspend fun advanceWinner(completedMatch: BracketMatch) {
        val winnerId = completedMatch.winnerId ?: return
        val tournamentId = completedMatch.tournamentId
        val currentRound = completedMatch.roundIndex
        val currentMatchIndex = completedMatch.matchIndexInRound

        val tournament = appDao.getTournamentByIdSuspend(tournamentId) ?: return
        val numRounds = log2(tournament.playerSize.toDouble()).toInt()

        // Check if this was the Final match
        if (currentRound == numRounds - 1) {
            // Tournament completed!
            appDao.updateTournament(
                tournament.copy(
                    status = "Completed",
                    winnerId = winnerId
                )
            )
            return
        }

        // Otherwise, advance to next round
        val nextRoundIndex = currentRound + 1
        val nextMatchIndex = currentMatchIndex / 2
        val isP1SlotInNextRound = currentMatchIndex % 2 == 0

        // Find the match in next round
        val allMatches = appDao.getMatchesForTournamentSuspend(tournamentId)
        val nextMatch = allMatches.firstOrNull { 
            it.roundIndex == nextRoundIndex && it.matchIndexInRound == nextMatchIndex 
        }

        if (nextMatch != null) {
            val updatedNextMatch = if (isP1SlotInNextRound) {
                nextMatch.copy(player1Id = winnerId)
            } else {
                nextMatch.copy(player2Id = winnerId)
            }
            appDao.updateBracketMatch(updatedNextMatch)
        }
    }

    // --- ADMIN MATCH DISPUTE RESOLUTION ---
    suspend fun resolveDispute(matchId: Int, winnerUserId: Int) {
        val match = appDao.getMatchByIdSuspend(matchId) ?: return
        
        // Confirm winnerUserId is one of the players
        if (match.player1Id != winnerUserId && match.player2Id != winnerUserId) return

        val updatedMatch = match.copy(
            status = "Completed",
            winnerId = winnerUserId,
            isDisputed = false
        )
        appDao.updateBracketMatch(updatedMatch)
        advanceWinner(updatedMatch)
    }

    suspend fun banPlayer(userId: Int) {
        val user = appDao.getUserByIdSuspend(userId) ?: return
        val bannedUser = user.copy(
            isBanned = true,
            walletBalance = 0.0 // Forfeit balance on ban as requested
        )
        appDao.updateUser(bannedUser)
    }

    // --- ADMIN SETTINGS & NOTICE ---
    suspend fun updateNoticeBoard(text: String, whatsApp: String, messenger: String) {
        appDao.insertNoticeBoard(
            NoticeBoard(
                id = 1,
                noticeText = text,
                whatsAppLink = whatsApp,
                messengerLink = messenger
            )
        )
    }

    // --- ADMIN TOURNAMENT CREATION ---
    suspend fun createTournament(title: String, rules: String, entryFee: Double, prizePool: Double, playerSize: Int, type: String, matchTime: Long) {
        val newTournament = Tournament(
            title = title,
            rules = rules,
            entryFee = entryFee,
            prizePool = prizePool,
            playerSize = playerSize,
            type = type,
            status = "Upcoming",
            matchTime = matchTime
        )
        appDao.insertTournament(newTournament)
    }

    // Simulate system bot progression for background matches
    suspend fun simulateBotMatches(tournamentId: Int) {
        val matches = appDao.getMatchesForTournamentSuspend(tournamentId)
        for (match in matches) {
            // Only auto-resolve if both players are bots (not User 1) and status is Pending and both slots filled
            if (match.status == "Pending" && match.player1Id != null && match.player2Id != null) {
                if (match.player1Id != 1 && match.player2Id != 1) {
                    // Randomly choose a winner between the two bots
                    val winnerId = if (Math.random() > 0.5) match.player1Id else match.player2Id
                    val resolved = match.copy(
                        status = "Completed",
                        winnerId = winnerId,
                        player1Claim = if (winnerId == match.player1Id) "Won" else "Lost",
                        player2Claim = if (winnerId == match.player2Id) "Won" else "Lost"
                    )
                    appDao.updateBracketMatch(resolved)
                    advanceWinner(resolved)
                }
            }
        }
    }
}
