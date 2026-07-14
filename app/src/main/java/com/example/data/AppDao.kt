package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // --- USER QUERIES ---
    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserById(id: Int): Flow<User?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserByIdSuspend(id: Int): User?

    @Query("SELECT * FROM users WHERE id IN (:ids)")
    fun getUsersByIds(ids: List<Int>): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id IN (:ids)")
    suspend fun getUsersByIdsSuspend(ids: List<Int>): List<User>

    @Query("SELECT * FROM users ORDER BY id DESC")
    fun getAllUsers(): Flow<List<User>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long

    @Update
    suspend fun updateUser(user: User)

    // --- TOURNAMENT QUERIES ---
    @Query("SELECT * FROM tournaments ORDER BY matchTime ASC")
    fun getTournaments(): Flow<List<Tournament>>

    @Query("SELECT * FROM tournaments WHERE id = :id")
    fun getTournamentById(id: Int): Flow<Tournament?>

    @Query("SELECT * FROM tournaments WHERE id = :id")
    suspend fun getTournamentByIdSuspend(id: Int): Tournament?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournament(tournament: Tournament): Long

    @Update
    suspend fun updateTournament(tournament: Tournament)

    // --- REGISTRATION QUERIES ---
    @Query("SELECT * FROM registrations WHERE tournamentId = :tournamentId")
    fun getRegistrationsForTournament(tournamentId: Int): Flow<List<Registration>>

    @Query("SELECT * FROM registrations WHERE tournamentId = :tournamentId")
    suspend fun getRegistrationsForTournamentSuspend(tournamentId: Int): List<Registration>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRegistration(registration: Registration)

    @Delete
    suspend fun deleteRegistration(registration: Registration)

    // --- BRACKET MATCH QUERIES ---
    @Query("SELECT * FROM bracket_matches WHERE tournamentId = :tournamentId ORDER BY roundIndex ASC, matchIndexInRound ASC")
    fun getMatchesForTournament(tournamentId: Int): Flow<List<BracketMatch>>

    @Query("SELECT * FROM bracket_matches WHERE tournamentId = :tournamentId ORDER BY roundIndex ASC, matchIndexInRound ASC")
    suspend fun getMatchesForTournamentSuspend(tournamentId: Int): List<BracketMatch>

    @Query("SELECT * FROM bracket_matches WHERE id = :id")
    fun getMatchById(id: Int): Flow<BracketMatch?>

    @Query("SELECT * FROM bracket_matches WHERE id = :id")
    suspend fun getMatchByIdSuspend(id: Int): BracketMatch?

    @Query("SELECT * FROM bracket_matches WHERE status = 'Disputed'")
    fun getDisputedMatches(): Flow<List<BracketMatch>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBracketMatch(match: BracketMatch): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBracketMatches(matches: List<BracketMatch>)

    @Update
    suspend fun updateBracketMatch(match: BracketMatch)

    // --- WALLET TRANSACTION QUERIES ---
    @Query("SELECT * FROM wallet_transactions ORDER BY timestamp DESC")
    fun getTransactions(): Flow<List<WalletTransaction>>

    @Query("SELECT * FROM wallet_transactions WHERE userId = :userId ORDER BY timestamp DESC")
    fun getTransactionsForUser(userId: Int): Flow<List<WalletTransaction>>

    @Query("SELECT * FROM wallet_transactions WHERE status = 'Pending' ORDER BY timestamp DESC")
    fun getPendingTransactions(): Flow<List<WalletTransaction>>

    @Query("SELECT * FROM wallet_transactions WHERE id = :id")
    suspend fun getTransactionByIdSuspend(id: Int): WalletTransaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: WalletTransaction): Long

    @Update
    suspend fun updateTransaction(transaction: WalletTransaction)

    // --- NOTICE BOARD QUERIES ---
    @Query("SELECT * FROM notice_board WHERE id = 1")
    fun getNoticeBoard(): Flow<NoticeBoard?>

    @Query("SELECT * FROM notice_board WHERE id = 1")
    suspend fun getNoticeBoardSuspend(): NoticeBoard?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoticeBoard(noticeBoard: NoticeBoard)
}
