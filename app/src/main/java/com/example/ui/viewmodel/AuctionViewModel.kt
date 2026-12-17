package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AuctionMode
import com.example.data.model.AuctionPlayer
import com.example.data.model.AuctionResultEntry
import com.example.data.model.AuctionSettings
import com.example.data.model.AuctionState
import com.example.data.model.BidHistoryItem
import com.example.data.model.CurrentBidState
import com.example.data.model.SpinState
import com.example.data.model.StampState
import com.example.data.model.TeamAuctionStat
import com.example.data.model.TeamInfo
import com.example.data.model.shortTeamName
import com.example.data.repository.SrplRepository
import com.example.data.seed.SrplSeedData
import com.example.util.AuctionSoundEngine
import com.example.util.SrplFormatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LiveSyncStatus(val label: String) {
    IDLE("⚪ Live share ready"),
    NO_PASS("🟠 Live share: password dalo (Settings)"),
    SENDING("🟡 Captains ko bhej raha hai..."),
    OK("🟢 Captains ko live data ja raha hai"),
    LAG("🟠 Sheet me abhi nahi dikha (password check karo)"),
    ERROR("🔴 Live share error")
}

data class AuctionUiState(
    val mode: AuctionMode = AuctionMode.HUB,
    val isAuthenticated: Boolean = false,
    val loginError: String = "",
    val players: List<AuctionPlayer> = SrplSeedData.applyAuctionList(emptyList()),
    val teams: List<TeamInfo> = SrplSeedData.defaultTeams,
    val state: AuctionState = AuctionState(),
    val livePassword: String = "",
    val liveSyncStatus: LiveSyncStatus = LiveSyncStatus.IDLE,
    val selectedCaptainTeam: String = "",
    val captainLastOkMs: Long = 0L,
    val captainRemoteTs: Long = 0L,
    val spinDisplayName: String = "",
    val spinWon: Boolean = false,
    val isLoadingSheet: Boolean = false
) {
    val currentPlayer: AuctionPlayer?
        get() = state.cur?.let { c -> players.find { it.key == c.key } }

    val pendingPlayers: List<AuctionPlayer>
        get() = players.filter { !state.results.containsKey(it.key) }

    val soldCount: Int
        get() = state.results.values.count { it.status == "sold" }

    val unsoldCount: Int
        get() = state.results.values.count { it.status == "unsold" }

    fun slotList(): List<String> =
        players.map { it.slot }.distinct().sortedWith { a, b ->
            when {
                a.isEmpty() -> 1
                b.isEmpty() -> -1
                else -> a.compareTo(b)
            }
        }

    fun pendingIn(slot: String): List<AuctionPlayer> =
        players.filter { !state.results.containsKey(it.key) && it.slot == slot }

    fun activeSlot(): String? {
        val slots = slotList()
        val manual = state.slot
        if (manual != null && slots.contains(manual) && pendingIn(manual).isNotEmpty()) return manual
        val auto = state.autoSlot
        if (auto != null && slots.contains(auto) && pendingIn(auto).isNotEmpty()) return auto
        return null
    }

    fun activeSlotLabel(): String = activeSlot()?.ifEmpty { "Sab" } ?: "Random"

    fun teamStat(team: TeamInfo): TeamAuctionStat {
        val sold = state.results.entries
            .filter { it.value.status == "sold" && it.value.team == team.name }
            .map { (key, res) ->
                val player = players.find { it.key == key }
                    ?: AuctionPlayer(key, key, "", "", "", "", "", "")
                player to res.price
            }
        val spent = sold.sumOf { it.second }
        val st = state.settings
        val bal = st.purse - spent
        val slots = st.perTeam - sold.size
        val maxBid = if (slots <= 0) 0 else (bal - (slots - 1) * st.base).coerceAtLeast(0)
        return TeamAuctionStat(
            team = team,
            soldPlayers = sold,
            spent = spent,
            balance = bal,
            count = sold.size,
            remainingSlots = slots,
            maxBid = maxBid
        )
    }
}

class AuctionViewModel(application: Application) : AndroidViewModel(application) {
    val repository = SrplRepository(application.applicationContext)
    private val soundEngine = AuctionSoundEngine()

    private val _uiState = MutableStateFlow(AuctionUiState())
    val uiState: StateFlow<AuctionUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var pushDebounceJob: Job? = null
    private var spinJob: Job? = null
    private var pollingJob: Job? = null
    private var lastPushTs: Long = 0L

    private val spinN = 45
    private val spinCumMs: List<Long> = buildList {
        var t = 0.0
        for (i in 0 until spinN) {
            add(t.toLong())
            t += 30.0 + i * i * 0.12
        }
    }
    private val spinTotalMs: Long = spinCumMs.last()

    init {
        viewModelScope.launch {
            val saved = repository.loadAuctionState()
            if (saved != null) {
                val fixed = fixLegacySettings(saved)
                _uiState.update { it.copy(state = fixed) }
                val spin = fixed.spin
                if (spin != null && System.currentTimeMillis() - spin.ts > spinTotalMs + 2500L) {
                    pickPlayer(spin.key)
                }
            }
        }
        viewModelScope.launch {
            repository.isAuctionAuthenticatedFlow.collectLatest { ok ->
                _uiState.update { it.copy(isAuthenticated = ok) }
            }
        }
        viewModelScope.launch {
            repository.livePasswordFlow.collectLatest { pass ->
                _uiState.update {
                    it.copy(
                        livePassword = pass,
                        liveSyncStatus = if (pass.isBlank()) LiveSyncStatus.NO_PASS else LiveSyncStatus.IDLE
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.selectedCaptainTeamFlow.collectLatest { team ->
                _uiState.update { it.copy(selectedCaptainTeam = team) }
            }
        }
        reloadSheetData(showToast = false)
    }

    fun setMode(mode: AuctionMode) {
        _uiState.update { it.copy(mode = mode, loginError = "") }
        startPollingForMode(mode)
        if (mode == AuctionMode.CAPTAIN || mode == AuctionMode.SCREEN) {
            viewModelScope.launch { pullLive(force = true, showToast = false) }
        }
    }

    fun loginControl(id: String, password: String) {
        val raw = "srpl4|${id.trim()}|$password"
        val digest = SrplFormatters.sha256Hex(raw)
        if (digest == SrplSeedData.AUTH_HASH) {
            viewModelScope.launch { repository.setAuctionAuthenticated(true) }
            _uiState.update { it.copy(isAuthenticated = true, loginError = "") }
        } else {
            _uiState.update { it.copy(loginError = "ID ya password galat hai") }
        }
    }

    fun logoutControl() {
        viewModelScope.launch { repository.setAuctionAuthenticated(false) }
        _uiState.update { it.copy(isAuthenticated = false, mode = AuctionMode.HUB) }
        pollingJob?.cancel()
    }

    fun selectCaptainTeam(shortName: String) {
        viewModelScope.launch { repository.setSelectedCaptainTeam(shortName) }
        _uiState.update { it.copy(selectedCaptainTeam = shortName) }
    }

    fun reloadSheetData(showToast: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSheet = true) }
            val playersRes = repository.fetchAuctionPlayersOrFallback()
            val teamsRes = repository.fetchTeamsOrFallback()
            _uiState.update { cur ->
                cur.copy(
                    players = playersRes.getOrDefault(cur.players),
                    teams = teamsRes.getOrDefault(cur.teams),
                    isLoadingSheet = false
                )
            }
            if (showToast) {
                emitToast(if (playersRes.isSuccess) "Sheet se refresh ho gaya" else "Built-in data use ho raha hai")
            }
        }
    }

    fun setSlot(slot: String?) {
        updateAndSaveState { it.copy(slot = slot) }
    }

    fun setViewMode(view: String) {
        updateAndSaveState { it.copy(view = view) }
    }

    fun pickPlayer(key: String) {
        spinJob?.cancel()
        updateAndSaveState {
            it.copy(
                spin = null,
                cur = CurrentBidState(key = key, bid = 0, team = null, hist = emptyList()),
                stamp = null,
                view = "player"
            )
        }
        _uiState.update { it.copy(spinDisplayName = "", spinWon = false) }
    }

    fun randomNext() {
        val snapshot = _uiState.value
        if (snapshot.state.spin != null) return

        var slot = snapshot.activeSlot()
        var newAutoSlot = snapshot.state.autoSlot
        if (slot == null) {
            val openSlots = snapshot.slotList().filter { snapshot.pendingIn(it).isNotEmpty() }
            slot = openSlots.randomOrNull() ?: ""
            newAutoSlot = slot
            if (slot.isNotEmpty()) {
                emitToast("🎲 Random slot: Slot $slot")
            }
        }
        val pool = snapshot.pendingIn(slot)
        if (pool.isEmpty()) {
            emitToast("Koi player baaki nahi")
            return
        }

        val winner = pool.random()
        val seq = buildList {
            repeat(spinN - 1) { add(pool.random().name) }
            add(winner.name)
        }
        val spin = SpinState(
            ts = System.currentTimeMillis(),
            slot = slot,
            seq = seq,
            key = winner.key
        )
        updateAndSaveState {
            it.copy(
                autoSlot = newAutoSlot,
                lastSlot = slot,
                spin = spin,
                cur = null,
                stamp = null,
                view = "player"
            )
        }
        runLocalSpinAnimation(spin)
    }

    private fun runLocalSpinAnimation(spin: SpinState) {
        spinJob?.cancel()
        spinJob = viewModelScope.launch {
            _uiState.update { it.copy(spinWon = false, spinDisplayName = spin.seq.firstOrNull().orEmpty()) }
            for (i in spin.seq.indices) {
                val targetTime = spin.ts + spinCumMs.getOrElse(i) { spinTotalMs }
                val wait = (targetTime - System.currentTimeMillis()).coerceAtLeast(0L)
                if (wait > 0L) delay(wait)
                if (_uiState.value.state.spin?.key != spin.key) return@launch
                _uiState.update {
                    it.copy(
                        spinDisplayName = spin.seq[i],
                        spinWon = (i == spin.seq.lastIndex)
                    )
                }
                if (i < spin.seq.lastIndex) {
                    soundEngine.playSpinTick(i)
                } else {
                    soundEngine.playSpinWin()
                }
            }
            delay(1800L)
            if (_uiState.value.state.spin?.key == spin.key && _uiState.value.mode == AuctionMode.CONTROL) {
                pickPlayer(spin.key)
            }
        }
    }

    fun bidTeam(teamIndex: Int) {
        val snap = _uiState.value
        val team = snap.teams.getOrNull(teamIndex) ?: return
        val cur = snap.state.cur ?: return
        val st = snap.state.settings

        if (cur.team == team.name) {
            emitToast("${shortTeamName(team.name)} pehle se highest bidder hai")
            return
        }
        val nextBid = if (cur.team == null) st.base else cur.bid + SrplFormatters.stepAt(cur.bid, st.step)
        val maxBid = snap.teamStat(team).maxBid
        if (nextBid > maxBid) {
            emitToast("${shortTeamName(team.name)} ki limit ${SrplFormatters.formatInr(maxBid)} hai")
            return
        }
        updateAndSaveState { state ->
            val current = state.cur ?: return@updateAndSaveState state
            state.copy(
                cur = current.copy(
                    bid = nextBid,
                    team = team.name,
                    hist = current.hist + BidHistoryItem(current.bid, current.team)
                )
            )
        }
        soundEngine.playBidBeep()
    }

    fun undoBid() {
        updateAndSaveState { state ->
            val current = state.cur ?: return@updateAndSaveState state
            if (current.hist.isEmpty()) return@updateAndSaveState state
            val prev = current.hist.last()
            state.copy(
                cur = current.copy(
                    bid = prev.bid,
                    team = prev.team,
                    hist = current.hist.dropLast(1)
                )
            )
        }
    }

    fun setBidManual(amount: Int) {
        if (amount < 0) return
        updateAndSaveState { state ->
            val current = state.cur ?: return@updateAndSaveState state
            state.copy(
                cur = current.copy(
                    bid = amount,
                    hist = current.hist + BidHistoryItem(current.bid, current.team)
                )
            )
        }
    }

    fun sold() {
        val snap = _uiState.value
        val cur = snap.state.cur ?: return
        val teamName = cur.team
        if (teamName.isNullOrBlank()) {
            emitToast("Pehle koi team bid kare")
            return
        }
        val player = snap.currentPlayer
        updateAndSaveState { state ->
            state.copy(
                results = state.results + (cur.key to AuctionResultEntry("sold", teamName, cur.bid)),
                log = state.log + cur.key,
                stamp = StampState(
                    type = "sold",
                    name = player?.name ?: cur.key,
                    team = teamName,
                    price = cur.bid,
                    photo = player?.photo.orEmpty()
                ),
                cur = null
            )
        }
        soundEngine.playSoldHammer()
    }

    fun unsold() {
        val snap = _uiState.value
        val cur = snap.state.cur ?: return
        val player = snap.currentPlayer
        updateAndSaveState { state ->
            state.copy(
                results = state.results + (cur.key to AuctionResultEntry("unsold")),
                log = state.log + cur.key,
                stamp = StampState(
                    type = "unsold",
                    name = player?.name ?: cur.key,
                    photo = player?.photo.orEmpty()
                ),
                cur = null
            )
        }
        soundEngine.playUnsold()
    }

    fun undoLastResult() {
        val lastKey = _uiState.value.state.log.lastOrNull()
        if (lastKey == null) {
            emitToast("Undo ke liye kuch nahi")
            return
        }
        updateAndSaveState { state ->
            state.copy(
                results = state.results - lastKey,
                log = state.log.dropLast(1),
                cur = CurrentBidState(key = lastKey, bid = 0, team = null, hist = emptyList()),
                stamp = null,
                spin = null,
                view = "player"
            )
        }
    }

    fun reopenUnsold() {
        updateAndSaveState { state ->
            val unsoldKeys = state.results.filterValues { it.status == "unsold" }.keys
            state.copy(
                results = state.results - unsoldKeys,
                log = state.log.filterNot { it in unsoldKeys }
            )
        }
        emitToast("Unsold players wapas pool me")
    }

    fun resetAllAuction() {
        updateAndSaveState { state ->
            AuctionState(settings = state.settings)
        }
        emitToast("Auction reset ho gaya")
    }

    fun updateSettings(settings: AuctionSettings) {
        updateAndSaveState { it.copy(settings = settings) }
    }

    fun setLivePassword(pass: String) {
        viewModelScope.launch {
            repository.setLivePassword(pass)
            emitToast("Password save ho gaya")
            pushLiveNow()
        }
    }

    fun pullLiveManual() {
        viewModelScope.launch {
            val ok = pullLive(force = true, showToast = false)
            emitToast(if (ok) "Live data load ho gaya" else "Live data nahi mila")
        }
    }

    fun buildExportSummaryText(): String {
        val snap = _uiState.value
        val sb = StringBuilder("SRPL Season 4 – Auction Result\n")
        snap.teams.forEach { t ->
            val stat = snap.teamStat(t)
            sb.append("\n${shortTeamName(t.name)} (C: ${t.captain}) – bacha ${SrplFormatters.formatInr(stat.balance)}\n")
            stat.soldPlayers.forEachIndexed { idx, (player, price) ->
                sb.append("${idx + 1}. ${player.name} – ${SrplFormatters.formatInr(price)}\n")
            }
        }
        val unsold = snap.players.filter { snap.state.results[it.key]?.status == "unsold" }
        if (unsold.isNotEmpty()) {
            sb.append("\nUnsold: ${unsold.joinToString(", ") { it.name }}\n")
        }
        return sb.toString()
    }

    fun buildExportCsv(): String {
        val snap = _uiState.value
        val sb = StringBuilder("Player,Category,Team,Captain,Price\n")
        snap.teams.forEach { t ->
            snap.teamStat(t).soldPlayers.forEach { (player, price) ->
                sb.append("\"${player.name}\",\"${player.category}\",\"${t.name}\",\"${t.captain}\",$price\n")
            }
        }
        return sb.toString()
    }

    private fun updateAndSaveState(transform: (AuctionState) -> AuctionState) {
        val updated = transform(_uiState.value.state)
        _uiState.update { it.copy(state = updated) }
        viewModelScope.launch {
            repository.saveAuctionState(updated)
        }
        schedulePushLive()
    }

    private fun schedulePushLive() {
        if (_uiState.value.mode != AuctionMode.CONTROL) return
        pushDebounceJob?.cancel()
        pushDebounceJob = viewModelScope.launch {
            delay(400L)
            pushLiveNow()
        }
    }

    private suspend fun pushLiveNow() {
        val pass = _uiState.value.livePassword
        if (pass.isBlank()) {
            _uiState.update { it.copy(liveSyncStatus = LiveSyncStatus.NO_PASS) }
            return
        }
        val ts = System.currentTimeMillis()
        lastPushTs = ts
        val curState = _uiState.value.state
        val payloadState = curState.copy(
            ts = ts,
            log = curState.log.takeLast(150),
            syncTs = ts
        )
        _uiState.update {
            it.copy(
                state = payloadState,
                liveSyncStatus = LiveSyncStatus.SENDING
            )
        }
        repository.saveAuctionState(payloadState)
        val pushed = repository.pushLiveState(pass, payloadState)
        if (pushed.isFailure) {
            _uiState.update { it.copy(liveSyncStatus = LiveSyncStatus.ERROR) }
            return
        }
        delay(5000L)
        verifyLivePush(0)
    }

    private suspend fun verifyLivePush(attempt: Int) {
        val res = repository.fetchLiveState()
        val remote = res.getOrNull()
        if (res.isFailure || remote == null) {
            _uiState.update { it.copy(liveSyncStatus = LiveSyncStatus.ERROR) }
            return
        }
        if (remote.ts >= lastPushTs) {
            _uiState.update { it.copy(liveSyncStatus = LiveSyncStatus.OK) }
        } else {
            _uiState.update { it.copy(liveSyncStatus = LiveSyncStatus.LAG) }
            if (attempt < 2) {
                delay(6000L)
                verifyLivePush(attempt + 1)
            }
        }
    }

    private suspend fun pullLive(force: Boolean, showToast: Boolean): Boolean {
        val remote = repository.fetchLiveState().getOrNull() ?: return false
        val currentSync = _uiState.value.state.syncTs
        val shouldApply = force || (remote.ts > currentSync && remote.ts != lastPushTs)
        if (!shouldApply) return false

        val spinExpired = remote.spin != null && System.currentTimeMillis() - remote.spin.ts > spinTotalMs + 2500L
        val merged = fixLegacySettings(
            remote.copy(
                spin = if (spinExpired) null else remote.spin,
                syncTs = remote.ts
            )
        )
        _uiState.update {
            it.copy(
                state = merged,
                captainRemoteTs = remote.ts,
                captainLastOkMs = System.currentTimeMillis()
            )
        }
        repository.saveAuctionState(merged)
        val spin = merged.spin
        if (spin != null && _uiState.value.mode == AuctionMode.SCREEN) {
            runLocalSpinAnimation(spin)
        }
        if (showToast) emitToast("Live data updated")
        return true
    }

    private fun startPollingForMode(mode: AuctionMode) {
        pollingJob?.cancel()
        if (mode == AuctionMode.HUB) return
        val intervalMs = when (mode) {
            AuctionMode.SCREEN -> 3000L
            AuctionMode.CAPTAIN -> 4000L
            AuctionMode.CONTROL -> 6000L
            AuctionMode.HUB -> return
        }
        pollingJob = viewModelScope.launch {
            while (true) {
                delay(intervalMs)
                pullLive(force = mode == AuctionMode.CAPTAIN, showToast = false)
            }
        }
    }

    private fun fixLegacySettings(st: AuctionState): AuctionState {
        var s = st.settings
        if (s.perTeam == 6) s = s.copy(perTeam = 10)
        if (s.purse == 10000 && s.base == 100) s = s.copy(purse = 100000, base = 5000, step = 1000)
        return st.copy(settings = s)
    }

    private fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }
}
