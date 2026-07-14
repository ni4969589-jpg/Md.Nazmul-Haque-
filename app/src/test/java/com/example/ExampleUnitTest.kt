package com.example

import com.example.data.*
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun test8PlayerBracketGeneration() {
        val service = FirebaseBackendService()
        val players = (1..8).map { "player_$it" }
        
        val matches = service.automateKnockoutPairing("T8", players, 8)
        
        // Total matches for 8 players should be: 4 (R0) + 2 (R1) + 1 (R2) = 7 matches
        assertEquals(7, matches.size)
        
        // Assert matches per round
        val round0 = matches.filter { it.roundNumber == 0 }
        val round1 = matches.filter { it.roundNumber == 1 }
        val round2 = matches.filter { it.roundNumber == 2 }
        
        assertEquals(4, round0.size)
        assertEquals(2, round1.size)
        assertEquals(1, round2.size)

        // Verify R0 matches have opponents paired
        round0.forEach { match ->
            assertNotNull(match.player1Id)
            assertNotNull(match.player2Id)
            assertEquals("Pending", match.status)
        }

        // Verify higher round matches start empty
        round1.forEach { match ->
            assertNull(match.player1Id)
            assertNull(match.player2Id)
        }
    }

    @Test
    fun test16PlayerBracketGeneration() {
        val service = FirebaseBackendService()
        val players = (1..16).map { "player_$it" }
        
        val matches = service.automateKnockoutPairing("T16", players, 16)
        
        // Total matches for 16 players: 8 (R0) + 4 (R1) + 2 (R2) + 1 (R3) = 15 matches
        assertEquals(15, matches.size)
        
        assertEquals(8, matches.filter { it.roundNumber == 0 }.size)
        assertEquals(4, matches.filter { it.roundNumber == 1 }.size)
        assertEquals(2, matches.filter { it.roundNumber == 2 }.size)
        assertEquals(1, matches.filter { it.roundNumber == 3 }.size)
    }

    @Test
    fun test32PlayerBracketGeneration() {
        val service = FirebaseBackendService()
        val players = (1..32).map { "player_$it" }
        
        val matches = service.automateKnockoutPairing("T32", players, 32)
        
        // Total matches for 32 players: 16 (R0) + 8 (R1) + 4 (R2) + 2 (R3) + 1 (R4) = 31 matches
        assertEquals(31, matches.size)
        
        assertEquals(16, matches.filter { it.roundNumber == 0 }.size)
        assertEquals(8, matches.filter { it.roundNumber == 1 }.size)
        assertEquals(4, matches.filter { it.roundNumber == 2 }.size)
        assertEquals(2, matches.filter { it.roundNumber == 3 }.size)
        assertEquals(1, matches.filter { it.roundNumber == 4 }.size)
    }

    @Test
    fun testSubmitResult_andAutoAdvance() {
        val service = FirebaseBackendService()
        
        // Seed some users and a tournament
        val users = (1..8).map { FirebaseUser(id = "U$it", name = "Player $it", walletBalance = 10.0) }
        val tournament = FirebaseTournament(id = "T_GOLD", title = "Gold Cup", totalSlots = 8, entryFee = 10.0, prize = 100.0)
        
        service.seedData(users, listOf(tournament))
        
        val players = users.map { it.id }
        val matches = service.automateKnockoutPairing("T_GOLD", players, 8)
        
        // Get the first match of Round 0 (R0_M0)
        val targetMatchId = "T_GOLD_R0_M0"
        val match = service.getMatch(targetMatchId)!!
        
        val p1 = match.player1Id!!
        val p2 = match.player2Id!!
        
        // 1. Submit Player 1 claim: Won
        val matchAfterP1 = service.submitResult(targetMatchId, p1, "Won", "http://screenshot.com/p1.png")
        assertEquals("Pending", matchAfterP1.status)
        assertNull(matchAfterP1.winnerId)
        
        // 2. Submit Player 2 claim: Lost
        val finalMatch = service.submitResult(targetMatchId, p2, "Lost", "http://screenshot.com/p2.png")
        
        // Check outcome
        assertEquals("Completed", finalMatch.status)
        assertEquals(p1, finalMatch.winnerId)
        
        // 3. Confirm Winner was automatically advanced to Round 1 Match 0, Slot 1 (since M0 is even)
        val round1Match = service.getMatch("T_GOLD_R1_M0")!!
        assertEquals(p1, round1Match.player1Id)
    }

    @Test
    fun testSubmitResult_AntiCheatDispute() {
        val service = FirebaseBackendService()
        
        val users = (1..8).map { FirebaseUser(id = "U$it", name = "Player $it") }
        val tournament = FirebaseTournament(id = "T_DUEL", title = "Duel Arena", totalSlots = 8)
        
        service.seedData(users, listOf(tournament))
        
        val players = users.map { it.id }
        service.automateKnockoutPairing("T_DUEL", players, 8)
        
        val targetMatchId = "T_DUEL_R0_M0"
        val match = service.getMatch(targetMatchId)!!
        
        val p1 = match.player1Id!!
        val p2 = match.player2Id!!
        
        // Both claim they "Won" (to cheat)
        service.submitResult(targetMatchId, p1, "Won", "p1_proof_url")
        val finalMatch = service.submitResult(targetMatchId, p2, "Won", "p2_proof_url")
        
        // Match status must become Dispute
        assertEquals("Dispute", finalMatch.status)
        assertNull(finalMatch.winnerId)
        
        // Dispute alert must be logged for admins
        assertTrue(service.getAdminNotifications().isNotEmpty())
        assertTrue(service.getAdminNotifications().first().contains("DISPUTE ALERT"))
    }
}
