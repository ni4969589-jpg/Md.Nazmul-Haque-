package com.example.data

import kotlin.math.log2

/**
 * ============================================================================
 * 1. FIREBASE/FIRESTORE DATA MODELS
 * ============================================================================
 * 
 * These data classes are fully optimized for Firebase Firestore. They include
 * default values for all properties, satisfying Firestore's requirement of 
 * having a public no-argument constructor during deserialization via:
 * document.toObject(FirebaseUser::class.java)
 */

data class FirebaseUser(
    val id: String = "",
    val name: String = "",
    val uid: String = "",
    val walletBalance: Double = 0.0
)

data class FirebaseTournament(
    val id: String = "",
    val title: String = "",
    val mode: String = "Lone Wolf (1v1)", // "Lone Wolf (1v1)" or "CS Rank (4v4)"
    val totalSlots: Int = 8, // 8, 16, or 32 slots
    val filledSlots: Int = 0,
    val entryFee: Double = 0.0,
    val prize: Double = 0.0,
    val status: String = "Upcoming" // "Upcoming", "Ongoing", "Completed"
)

data class FirebaseMatchPair(
    val matchId: String = "",
    val tournamentId: String = "",
    val roundNumber: Int = 0, // 0 is initial, incrementing towards the grand final
    val roundName: String = "", // e.g. "Round of 32", "Round of 16", "Quarter-Finals", "Semi-Finals", "Final"
    val matchIndexInRound: Int = 0, // position in the round (0 to numMatches-1)
    val player1Id: String? = null,
    val player2Id: String? = null,
    val player1Claim: String? = null, // "Won" or "Lost"
    val player2Claim: String? = null, // "Won" or "Lost"
    val screenshot1Url: String? = null,
    val screenshot2Url: String? = null,
    val winnerId: String? = null,
    val status: String = "Pending" // "Pending", "Completed", "Dispute"
)


/**
 * ============================================================================
 * FIREBASE BACKEND SIMULATOR & SERVICES ENGINE
 * ============================================================================
 * 
 * This engine automates bracket pairing and provides the anti-cheat matching logic
 * requested by the user. It can be called in your cloud functions or backend controllers.
 */
class FirebaseBackendService {

    // Simulating database storage for Firebase
    private val tournamentsDb = mutableMapOf<String, FirebaseTournament>()
    private val usersDb = mutableMapOf<String, FirebaseUser>()
    private val matchesDb = mutableMapOf<String, FirebaseMatchPair>()
    private val adminNotifications = mutableListOf<String>()

    /**
     * Add seed data helper
     */
    fun seedData(
        users: List<FirebaseUser>,
        tournaments: List<FirebaseTournament>
    ) {
        users.forEach { usersDb[it.id] = it }
        tournaments.forEach { tournamentsDb[it.id] = it }
    }

    fun getTournament(id: String): FirebaseTournament? = tournamentsDb[id]
    fun getUser(id: String): FirebaseUser? = usersDb[id]
    fun getMatch(matchId: String): FirebaseMatchPair? = matchesDb[matchId]
    fun getMatchesForTournament(tournamentId: String): List<FirebaseMatchPair> {
        return matchesDb.values.filter { it.tournamentId == tournamentId }
            .sortedWith(compareBy({ it.roundNumber }, { it.matchIndexInRound }))
    }
    fun getAdminNotifications(): List<String> = adminNotifications

    /**
     * ============================================================================
     * 2. KNOCKOUT BRACKET LOGIC
     * ============================================================================
     * 
     * Automatically called when filledSlots == totalSlots.
     * Pairs all registered users randomly in Round 0 (initial round)
     * and pre-generates the placeholder slots for semi-finals, finals, etc.
     * dynamically scaling for 8, 16, or 32 players!
     * 
     * - For 8 players: Round 0 has 4 matches, Round 1 (Semi-Finals) has 2 matches, Round 2 (Final) has 1 match.
     * - For 16 players: Round 0 has 8 matches, Round 1 (Quarter-Finals) has 4 matches, Round 2 (Semi) has 2, Round 3 (Final) has 1.
     * - For 32 players: Round 0 has 16 matches, Round 1 has 8, Round 2 has 4, Round 3 has 2, Round 4 (Final) has 1.
     */
    fun automateKnockoutPairing(
        tournamentId: String,
        playerIds: List<String>,
        totalSlots: Int
    ): List<FirebaseMatchPair> {
        if (playerIds.size != totalSlots) {
            throw IllegalArgumentException("Player count (${playerIds.size}) must match total slots ($totalSlots)")
        }

        val shuffledPlayers = playerIds.shuffled()
        val numRounds = log2(totalSlots.toDouble()).toInt()
        val generatedMatches = mutableListOf<FirebaseMatchPair>()

        // 1. Generate Round 0 (The Initial Round)
        val matchesInRound0 = totalSlots / 2
        for (i in 0 until matchesInRound0) {
            val p1 = shuffledPlayers.getOrNull(i * 2)
            val p2 = shuffledPlayers.getOrNull(i * 2 + 1)
            
            val matchId = "${tournamentId}_R0_M$i"
            val match = FirebaseMatchPair(
                matchId = matchId,
                tournamentId = tournamentId,
                roundNumber = 0,
                roundName = getRoundName(0, numRounds),
                matchIndexInRound = i,
                player1Id = p1,
                player2Id = p2,
                status = "Pending"
            )
            generatedMatches.add(match)
            matchesDb[matchId] = match
        }

        // 2. Pre-generate subsequent knockout rounds with empty player slots
        var matchesInPrevRound = matchesInRound0
        for (round in 1 until numRounds) {
            val matchesInThisRound = matchesInPrevRound / 2
            for (i in 0 until matchesInThisRound) {
                val matchId = "${tournamentId}_R${round}_M$i"
                val match = FirebaseMatchPair(
                    matchId = matchId,
                    tournamentId = tournamentId,
                    roundNumber = round,
                    roundName = getRoundName(round, numRounds),
                    matchIndexInRound = i,
                    player1Id = null, // Will be filled dynamically by the winner of Round (round-1) Match (2i)
                    player2Id = null, // Will be filled dynamically by the winner of Round (round-1) Match (2i + 1)
                    status = "Pending"
                )
                generatedMatches.add(match)
                matchesDb[matchId] = match
            }
            matchesInPrevRound = matchesInThisRound
        }

        // Update tournament status in mock database
        val tour = tournamentsDb[tournamentId]
        if (tour != null) {
            tournamentsDb[tournamentId] = tour.copy(
                filledSlots = totalSlots,
                status = "Ongoing"
            )
        }

        return generatedMatches
    }

    /**
     * Helper to get Material-3 aesthetic round labels
     */
    private fun getRoundName(roundNumber: Int, totalRounds: Int): String {
        return when (totalRounds - 1 - roundNumber) {
            0 -> "Final"
            1 -> "Semi-Finals"
            2 -> "Quarter-Finals"
            3 -> "Round of 16"
            4 -> "Round of 32"
            else -> "Round ${roundNumber + 1}"
        }
    }


    /**
     * ============================================================================
     * 3. RESULT & ANTI-CHEAT LOGIC
     * ============================================================================
     * 
     * Submits a match result claim for a specific player, evaluates the anti-cheat
     * conditions, automatically advances winners, and triggers disputes when cheat 
     * attempts are detected (both claim they won).
     */
    fun submitResult(
        matchId: String,
        playerId: String,
        claim: String, // "Won" or "Lost"
        screenshotUrl: String
    ): FirebaseMatchPair {
        val match = matchesDb[matchId] ?: throw IllegalArgumentException("Match not found: $matchId")
        
        val isPlayer1 = match.player1Id == playerId
        val isPlayer2 = match.player2Id == playerId

        if (!isPlayer1 && !isPlayer2) {
            throw IllegalArgumentException("Player $playerId is not registered in match $matchId")
        }

        // Update the claim & screenshot url for the player
        val updatedMatch = if (isPlayer1) {
            match.copy(player1Claim = claim, screenshot1Url = screenshotUrl)
        } else {
            match.copy(player2Claim = claim, screenshot2Url = screenshotUrl)
        }

        // Evaluate claim combinations to trigger anti-cheat logic
        val evaluatedMatch = evaluateAntiCheat(updatedMatch)
        matchesDb[matchId] = evaluatedMatch

        // If the match gets resolved and completed, advance the winner to the next round!
        if (evaluatedMatch.status == "Completed" && evaluatedMatch.winnerId != null) {
            advanceWinnerToNextRound(evaluatedMatch)
        }

        return evaluatedMatch
    }

    /**
     * Core Anti-Cheat claim evaluation rules
     */
    private fun evaluateAntiCheat(match: FirebaseMatchPair): FirebaseMatchPair {
        val c1 = match.player1Claim
        val c2 = match.player2Claim

        // 1. If only one player has submitted so far
        if (c1 == null || c2 == null) {
            // Instant resolution if someone admits defeat!
            if (c1 == "Lost") {
                return match.copy(status = "Completed", winnerId = match.player2Id)
            }
            if (c2 == "Lost") {
                return match.copy(status = "Completed", winnerId = match.player1Id)
            }
            return match // Still pending other player's claim
        }

        // 2. Both players have submitted - apply cheat checks
        return when {
            // Clear Case A: P1 won, P2 lost
            c1 == "Won" && c2 == "Lost" -> {
                match.copy(status = "Completed", winnerId = match.player1Id)
            }
            // Clear Case B: P1 lost, P2 won
            c1 == "Lost" && c2 == "Won" -> {
                match.copy(status = "Completed", winnerId = match.player2Id)
            }
            // Anti-Cheat Trigger: Both claimed "Won"! Send to Admin panel
            c1 == "Won" && c2 == "Won" -> {
                val disputeMsg = "DISPUTE ALERT in Match ${match.matchId}: Both Player 1 (${match.player1Id}) and Player 2 (${match.player2Id}) claimed 'Won'. Manual screenshot check required!"
                adminNotifications.add(disputeMsg)
                match.copy(status = "Dispute")
            }
            // Anomaly Case: Both claimed "Lost".
            c1 == "Lost" && c2 == "Lost" -> {
                // If both claim they lost, default winner is Player 1 to prevent gridlock,
                // or mark as Completed with no winner (or let admin intervene).
                // Here we assign Player 1 as a fallback.
                match.copy(status = "Completed", winnerId = match.player1Id)
            }
            else -> match
        }
    }

    /**
     * Auto-advances winner of a completed match to the appropriate slot in the next round
     */
    private fun advanceWinnerToNextRound(completedMatch: FirebaseMatchPair) {
        val winnerId = completedMatch.winnerId ?: return
        val tournamentId = completedMatch.tournamentId
        val currentRound = completedMatch.roundNumber
        val currentIndexInRound = completedMatch.matchIndexInRound

        val tournament = tournamentsDb[tournamentId] ?: return
        val numRounds = log2(tournament.totalSlots.toDouble()).toInt()

        // If this was the Grand Final, declare the tournament champion!
        if (currentRound == numRounds - 1) {
            tournamentsDb[tournamentId] = tournament.copy(
                status = "Completed"
            )
            // Reward the champion with the prize pool
            val winnerUser = usersDb[winnerId]
            if (winnerUser != null) {
                usersDb[winnerId] = winnerUser.copy(
                    walletBalance = winnerUser.walletBalance + tournament.prize
                )
            }
            return
        }

        // Otherwise, advance them to the next round match index
        val nextRound = currentRound + 1
        val nextMatchIndex = currentIndexInRound / 2
        val isP1InNextMatch = currentIndexInRound % 2 == 0

        val nextMatchId = "${tournamentId}_R${nextRound}_M$nextMatchIndex"
        val nextMatch = matchesDb[nextMatchId]

        if (nextMatch != null) {
            val updatedNextMatch = if (isP1InNextMatch) {
                nextMatch.copy(player1Id = winnerId)
            } else {
                nextMatch.copy(player2Id = winnerId)
            }
            matchesDb[nextMatchId] = updatedNextMatch
        }
    }

    /**
     * Manual Admin resolution for Disputes
     */
    fun resolveDispute(matchId: String, winnerId: String) {
        val match = matchesDb[matchId] ?: return
        if (match.status != "Dispute") return

        if (match.player1Id != winnerId && match.player2Id != winnerId) {
            throw IllegalArgumentException("Winner must be a participant of the match.")
        }

        val resolvedMatch = match.copy(
            status = "Completed",
            winnerId = winnerId
        )
        matchesDb[matchId] = resolvedMatch
        advanceWinnerToNextRound(resolvedMatch)
    }
}
