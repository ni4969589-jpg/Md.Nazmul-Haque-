package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TournamentViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = AppRepository(database.appDao())

    // --- STATES ---
    val allTournaments: StateFlow<List<Tournament>> = repository.allTournaments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noticeBoard: StateFlow<NoticeBoard?> = repository.noticeBoard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingTransactions: StateFlow<List<WalletTransaction>> = repository.pendingTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val disputedMatches: StateFlow<List<BracketMatch>> = repository.disputedMatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage = _uiMessage.asSharedFlow()

    private val _isUserRegisteredInApp = MutableStateFlow(false)
    val isUserRegisteredInApp: StateFlow<Boolean> = _isUserRegisteredInApp.asStateFlow()

    init {
        viewModelScope.launch {
            // Seed database
            repository.seedInitialData()
            
            // Check if main user exists
            repository.getUserById(1).collect { user ->
                if (user != null) {
                    _currentUser.value = user
                    _isUserRegisteredInApp.value = true
                } else {
                    _currentUser.value = null
                    _isUserRegisteredInApp.value = false
                }
            }
        }
    }

    // --- RE-SEED ACTION FOR TESTING ---
    fun resetAppForTesting() {
        viewModelScope.launch {
            repository.resetAndReSeed()
            _uiMessage.emit("Preset test tournament generated!")
        }
    }

    // --- USER ACTIONS ---
    fun registerUser(name: String, mobile: String, gameName: String, gameUid: String) {
        viewModelScope.launch {
            if (name.isBlank() || mobile.isBlank() || gameName.isBlank() || gameUid.isBlank()) {
                _uiMessage.emit("সবগুলো ঘর সঠিকভাবে পূরণ করুন।")
                return@launch
            }
            val newUser = User(
                id = 1, // Fix main user as ID = 1
                name = name,
                mobile = mobile,
                gameName = gameName,
                gameUid = gameUid,
                walletBalance = 150.0 // Give starting balance of 150 BDT to facilitate testing!
            )
            repository.insertUser(newUser)
            _uiMessage.emit("নিবন্ধন সফল হয়েছে! ১৫০ টাকা বোনাস ব্যালেন্স দেওয়া হয়েছে।")
        }
    }

    fun depositFunds(amount: Double, method: String, senderNumber: String, txId: String) {
        viewModelScope.launch {
            if (amount <= 0 || senderNumber.isBlank() || txId.isBlank()) {
                _uiMessage.emit("সবগুলো তথ্য সঠিকভাবে পূরণ করুন।")
                return@launch
            }
            repository.depositFunds(1, amount, method, senderNumber, txId)
            _uiMessage.emit("আমানত অনুরোধ জমা দেওয়া হয়েছে। এডমিন অনুমোদনের অপেক্ষা করুন।")
        }
    }

    fun withdrawFunds(amount: Double, method: String, receiverNumber: String) {
        viewModelScope.launch {
            if (amount <= 0 || receiverNumber.isBlank()) {
                _uiMessage.emit("সবগুলো তথ্য সঠিকভাবে পূরণ করুন।")
                return@launch
            }
            val result = repository.withdrawFunds(1, amount, method, receiverNumber)
            when (result) {
                is JoinResult.Success -> {
                    _uiMessage.emit("টাকা তোলার অনুরোধ সফলভাবে জমা হয়েছে।")
                }
                is JoinResult.Error -> {
                    _uiMessage.emit(result.message)
                }
            }
        }
    }

    fun joinTournament(tournamentId: Int) {
        viewModelScope.launch {
            val result = repository.joinTournament(1, tournamentId)
            when (result) {
                is JoinResult.Success -> {
                    _uiMessage.emit("টুর্নামেন্টে সফলভাবে জয়েন করেছেন!")
                }
                is JoinResult.Error -> {
                    _uiMessage.emit(result.message)
                }
            }
        }
    }

    fun submitMatchResult(matchId: Int, claim: String, screenshot: String?) {
        viewModelScope.launch {
            val result = repository.submitMatchResult(matchId, 1, claim, screenshot)
            when (result) {
                is JoinResult.Success -> {
                    _uiMessage.emit("আপনার ম্যাচের ফলাফল সফলভাবে সাবমিট হয়েছে!")
                }
                is JoinResult.Error -> {
                    _uiMessage.emit(result.message)
                }
            }
        }
    }

    // Opponent verification prompt submission
    fun respondToOpponentClaim(matchId: Int, acceptedLoss: Boolean) {
        viewModelScope.launch {
            val match = database.appDao().getMatchByIdSuspend(matchId) ?: return@launch
            val claim = if (acceptedLoss) "Lost" else "Won"
            
            // Opponent is usually a bot, let's simulate the user's action for player 1, but wait:
            // if the main user is P1 or P2, let's submit result for the opponent to verify!
            // To simulate opponent's interaction: if user says "Opponent claimed Won, do you accept Loss?"
            // If user says "Yes" (acceptedLoss), we submit "Lost" for user (id = 1), meaning the bot wins!
            // If user says "No", we submit "Won" for user (id = 1), triggering a Dispute!
            val userResult = repository.submitMatchResult(matchId, 1, claim, "user_decision_screenshot")
            when (userResult) {
                is JoinResult.Success -> {
                    _uiMessage.emit("আপনার ভেরিফিকেশন জমা দেওয়া হয়েছে!")
                }
                is JoinResult.Error -> {
                    _uiMessage.emit(userResult.message)
                }
            }
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminCreateTournament(title: String, rules: String, entryFee: Double, prizePool: Double, playerSize: Int, type: String, matchTimeDelayMs: Long) {
        viewModelScope.launch {
            if (title.isBlank() || rules.isBlank() || entryFee < 0 || prizePool <= 0) {
                _uiMessage.emit("সবগুলো তথ্য সঠিকভাবে পূরণ করুন।")
                return@launch
            }
            val matchTime = System.currentTimeMillis() + matchTimeDelayMs
            repository.createTournament(title, rules, entryFee, prizePool, playerSize, type, matchTime)
            _uiMessage.emit("টুর্নামেন্টটি সফলভাবে তৈরি করা হয়েছে!")
        }
    }

    fun adminApproveTransaction(transactionId: Int) {
        viewModelScope.launch {
            val success = repository.approveTransaction(transactionId)
            if (success) {
                _uiMessage.emit("লেনদেনটি অনুমোদন করা হয়েছে।")
            } else {
                _uiMessage.emit("লেনদেন অনুমোদন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun adminRejectTransaction(transactionId: Int) {
        viewModelScope.launch {
            val success = repository.rejectTransaction(transactionId)
            if (success) {
                _uiMessage.emit("লেনদেনটি প্রত্যাখ্যান করা হয়েছে।")
            } else {
                _uiMessage.emit("লেনদেন প্রত্যাখ্যান ব্যর্থ হয়েছে।")
            }
        }
    }

    fun adminResolveDispute(matchId: Int, winnerUserId: Int) {
        viewModelScope.launch {
            repository.resolveDispute(matchId, winnerUserId)
            _uiMessage.emit("বিরোধ নিষ্পত্তি সফল হয়েছে। বিজয়ী ঘোষণা করা হয়েছে।")
        }
    }

    fun adminBanPlayer(userId: Int) {
        viewModelScope.launch {
            repository.banPlayer(userId)
            _uiMessage.emit("প্লেয়ারকে ব্যান করা হয়েছে এবং ব্যালেন্স বাজেয়াপ্ত করা হয়েছে।")
        }
    }

    fun adminUpdateNotice(text: String, whatsApp: String, messenger: String) {
        viewModelScope.launch {
            if (text.isBlank() || whatsApp.isBlank() || messenger.isBlank()) {
                _uiMessage.emit("সবগুলো তথ্য সঠিকভাবে দিন।")
                return@launch
            }
            repository.updateNoticeBoard(text, whatsApp, messenger)
            _uiMessage.emit("নোটিশ বোর্ড আপডেট করা হয়েছে।")
        }
    }

    // Admin helper to automatically play out bot-vs-bot matches to test the bracket visually!
    fun adminSimulateBotMatches(tournamentId: Int) {
        viewModelScope.launch {
            repository.simulateBotMatches(tournamentId)
            _uiMessage.emit("বট বনাম বট ম্যাচের সিমুলেশন সফলভাবে সম্পন্ন হয়েছে!")
        }
    }

    // Force progress/win for user in a match (to test winning brackets)
    fun adminForceWinMatch(matchId: Int, winnerId: Int) {
        viewModelScope.launch {
            repository.resolveDispute(matchId, winnerId)
            _uiMessage.emit("ম্যাচটি বিজয়ী দিয়ে সম্পন্ন করা হয়েছে!")
        }
    }

    fun getMatchesForTournamentFlow(tournamentId: Int): Flow<List<BracketMatch>> {
        return repository.getMatchesForTournament(tournamentId)
    }

    fun getUserFlow(userId: Int): Flow<User?> {
        return repository.getUserById(userId)
    }

    fun getTournamentById(id: Int): Flow<Tournament?> {
        return repository.getTournamentById(id)
    }

    fun getTransactionsForUser(userId: Int): Flow<List<WalletTransaction>> {
        return repository.getTransactionsForUser(userId)
    }
}
