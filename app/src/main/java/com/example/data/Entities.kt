package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val mobile: String,
    val gameName: String,
    val gameUid: String,
    val walletBalance: Double = 0.0,
    val isBanned: Boolean = false
)

@Entity(tableName = "tournaments")
data class Tournament(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val rules: String, // In Bengali
    val entryFee: Double,
    val prizePool: Double,
    val playerSize: Int, // 8, 16, 32
    val type: String, // "Lone Wolf (1v1)" or "CS Rank (4v4)"
    val status: String, // "Upcoming", "Ongoing", "Completed"
    val roomId: String? = null,
    val roomPassword: String? = null,
    val matchTime: Long, // timestamp
    val currentRegisteredCount: Int = 0,
    val winnerId: Int? = null
)

@Entity(tableName = "registrations", primaryKeys = ["tournamentId", "userId"])
data class Registration(
    val tournamentId: Int,
    val userId: Int
)

@Entity(tableName = "bracket_matches")
data class BracketMatch(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tournamentId: Int,
    val roundIndex: Int, // 0 for Round of 32/16/8, incrementing towards Final
    val roundName: String, // "Round of 32", "Round of 16", "Quarter-Finals", "Semi-Finals", "Final"
    val matchIndexInRound: Int, // 0 to (numMatchesInRound - 1)
    val player1Id: Int?,
    val player2Id: Int?,
    val player1Score: Int? = null,
    val player2Score: Int? = null,
    val winnerId: Int? = null,
    val isDisputed: Boolean = false,
    val player1Claim: String? = null, // "Won" or "Lost"
    val player2Claim: String? = null, // "Won" or "Lost"
    val screenshot1: String? = null, // simulated screenshot content (Base64 or description text)
    val screenshot2: String? = null, // simulated screenshot content (Base64 or description text)
    val status: String = "Pending" // "Pending", "Completed", "Disputed"
)

@Entity(tableName = "wallet_transactions")
data class WalletTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val type: String, // "Deposit" or "Withdraw"
    val amount: Double,
    val method: String, // "bKash" or "Nagad"
    val senderNumber: String,
    val txId: String, // empty for withdraw
    val status: String, // "Pending", "Approved", "Rejected"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notice_board")
data class NoticeBoard(
    @PrimaryKey(autoGenerate = true) val id: Int = 1,
    val noticeText: String, // Bengali notice text
    val whatsAppLink: String,
    val messengerLink: String
)
