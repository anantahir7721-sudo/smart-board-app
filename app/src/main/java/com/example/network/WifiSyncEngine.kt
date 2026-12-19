package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Base64
import com.example.data.BoardBackground
import com.example.data.BoardPageData
import com.example.data.GridPattern
import com.example.data.PageSerializer
import com.example.data.ShapeElement
import com.example.data.StampElement
import com.example.data.StickyNoteElement
import com.example.data.StrokeElement
import com.example.data.TextElement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.random.Random

enum class WifiSyncRole {
    IDLE,
    HOSTING_PANEL,
    CONNECTED_COMPANION,
}

data class DiscoveredBoard(
    val id: String,
    val name: String,
    val hostIp: String,
    val port: Int,
    val lastSeenMs: Long = System.currentTimeMillis(),
)

data class ConnectedPeer(
    val id: String,
    val name: String,
    val ip: String,
)

data class WifiSyncState(
    val role: WifiSyncRole = WifiSyncRole.IDLE,
    val isConnecting: Boolean = false,
    val localIp: String = "0.0.0.0",
    val port: Int = WifiSyncEngine.DEFAULT_TCP_PORT,
    val pairingPin: String = "",
    val hostBoardTitle: String = "",
    val connectedPeers: List<ConnectedPeer> = emptyList(),
    val discoveredBoards: List<DiscoveredBoard> = emptyList(),
    val statusMessage: String = "Ready to connect over local Wi-Fi",
    val errorMessage: String? = null,
    val remoteControllerActive: Boolean = false,
    val latencyMs: Int = 0,
    val bytesTransferred: Long = 0L,
)

sealed interface SyncEvent {
    data class AddStroke(val pageIndex: Int, val stroke: StrokeElement) : SyncEvent
    data class AddShape(val pageIndex: Int, val shape: ShapeElement) : SyncEvent
    data class AddNote(val pageIndex: Int, val note: StickyNoteElement) : SyncEvent
    data class AddText(val pageIndex: Int, val text: TextElement) : SyncEvent
    data class AddStamp(val pageIndex: Int, val stamp: StampElement) : SyncEvent
    data class DeleteElement(val pageIndex: Int, val elementId: String) : SyncEvent
    data class ClearPage(val pageIndex: Int) : SyncEvent
    data class SetBackground(val pageIndex: Int, val bg: BoardBackground) : SyncEvent
    data class SetGrid(val pageIndex: Int, val grid: GridPattern) : SyncEvent
    data class Undo(val pageIndex: Int) : SyncEvent
    data class Redo(val pageIndex: Int) : SyncEvent
    data class SwitchPage(val pageIndex: Int) : SyncEvent
    data object AddPage : SyncEvent
    data class Laser(val x: Float, val y: Float, val color: Long) : SyncEvent
    data class Spotlight(val enabled: Boolean, val x: Float, val y: Float) : SyncEvent
    data class PushImage(val pageIndex: Int, val localPath: String, val width: Float, val height: Float) : SyncEvent
    data class FullState(
        val boardTitle: String,
        val activePageIndex: Int,
        val pages: List<BoardPageData>,
    ) : SyncEvent
    data object RequestFullState : SyncEvent
}

/**
 * Pure local Wi-Fi LAN synchronization engine (Zero cloud, zero login, ultra-low RAM).
 * - Host Mode (Smart Panel): opens TCP ServerSocket + broadcasts UDP beacon + registers NSD service.
 * - Companion Mode (Smartphone): discovers boards via UDP + NSD, connects via TCP Socket with 4-digit PIN.
 */
class WifiSyncEngine(private val context: Context) {
    companion object {
        const val DEFAULT_TCP_PORT = 47890
        const val DISCOVERY_UDP_PORT = 47891
        const val SERVICE_TYPE = "_boardsync._tcp."
        private const val BEACON_PREFIX = "BOARDSYNC_BEACON:"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(WifiSyncState(localIp = getLocalIpv4Address()))
    val state: StateFlow<WifiSyncState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SyncEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<SyncEvent> = _events.asSharedFlow()

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var beaconJob: Job? = null
    private var discoveryJob: Job? = null
    private var pingJob: Job? = null
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private var clientReadJob: Job? = null
    private var nsdManager: NsdManager? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private data class HostClientHandle(
        val peer: ConnectedPeer,
        val socket: Socket,
        val writer: BufferedWriter,
    )

    private val hostClients = CopyOnWriteArrayList<HostClientHandle>()

    val deviceDisplayName: String
        get() {
            val model = Build.MODEL?.trim().orEmpty().ifEmpty { "Android Device" }
            val manufacturer = Build.MANUFACTURER?.trim()?.replaceFirstChar { it.uppercase() }.orEmpty()
            return if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model".trim()
        }

    fun refreshLocalIp() {
        _state.update { it.copy(localIp = getLocalIpv4Address()) }
    }

    fun getLocalIpv4Address(): String {
        return runCatching {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            val candidates = mutableListOf<String>()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in Collections.list(intf.inetAddresses)) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val ip = addr.hostAddress ?: continue
                        if (intf.name.contains("wlan", ignoreCase = true) ||
                            intf.name.contains("eth", ignoreCase = true)
                        ) {
                            return ip
                        }
                        candidates.add(ip)
                    }
                }
            }
            candidates.firstOrNull() ?: "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }

    fun startHosting(boardTitle: String) {
        stopAll()
        val pin = Random.nextInt(1000, 10000).toString()
        val ip = getLocalIpv4Address()

        scope.launch {
            runCatching {
                val ss = try {
                    ServerSocket(DEFAULT_TCP_PORT)
                } catch (_: Exception) {
                    ServerSocket(0)
                }
                ss.reuseAddress = true
                serverSocket = ss
                val actualPort = ss.localPort
                _state.update {
                    it.copy(
                        role = WifiSyncRole.HOSTING_PANEL,
                        localIp = ip,
                        port = actualPort,
                        pairingPin = pin,
                        hostBoardTitle = boardTitle,
                        connectedPeers = emptyList(),
                        statusMessage = "Hosting on $ip:$actualPort • Waiting for phone",
                        errorMessage = null,
                    )
                }
                registerNsdService(boardTitle, actualPort)
                startUdpBeacon(boardTitle, actualPort, pin)
                acceptJob = scope.launch { acceptLoop(ss, pin, boardTitle) }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        role = WifiSyncRole.IDLE,
                        errorMessage = "Could not start Wi-Fi host: ${err.message ?: "Unknown error"}",
                    )
                }
            }
        }
    }

    private suspend fun acceptLoop(ss: ServerSocket, pin: String, boardTitle: String) {
        while (scope.isActive && !ss.isClosed) {
            val socket = runCatching { ss.accept() }.getOrNull() ?: break
            scope.launch {
                handleIncomingClient(socket, pin, boardTitle)
            }
        }
    }

    private suspend fun handleIncomingClient(socket: Socket, expectedPin: String, boardTitle: String) {
        var handle: HostClientHandle? = null
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = 0
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

            // Expect HELLO handshake with matching PIN
            val helloLine = reader.readLine() ?: run {
                socket.close()
                return
            }
            val hello = JSONObject(helloLine)
            if (hello.optString("type") != "HELLO" || hello.optString("pin") != expectedPin) {
                writer.write(JSONObject().apply {
                    put("type", "REJECT")
                    put("reason", "Invalid pairing PIN")
                }.toString() + "\n")
                writer.flush()
                socket.close()
                return
            }

            val peer = ConnectedPeer(
                id = hello.optString("id", UUID.randomUUID().toString()),
                name = hello.optString("deviceName", "Smartphone"),
                ip = socket.inetAddress?.hostAddress ?: "LAN",
            )
            writer.write(JSONObject().apply {
                put("type", "WELCOME")
                put("boardTitle", boardTitle)
                put("deviceName", deviceDisplayName)
            }.toString() + "\n")
            writer.flush()

            handle = HostClientHandle(peer, socket, writer)
            hostClients.add(handle)
            _state.update {
                it.copy(
                    connectedPeers = hostClients.map { c -> c.peer },
                    statusMessage = "${hostClients.size} device(s) connected over Wi-Fi",
                    errorMessage = null,
                )
            }
            // Ask ViewModel to push full current board state to connected peer(s)
            _events.emit(SyncEvent.RequestFullState)

            while (scope.isActive && !socket.isClosed) {
                val line = reader.readLine() ?: break
                addBytes(line.length.toLong())
                val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
                if (json.optString("type") == "PING") {
                    sendLine(writer, JSONObject().apply {
                        put("type", "PONG")
                        put("ts", json.optLong("ts"))
                    }.toString())
                    continue
                }
                parseAndEmitEvent(json)
                // Relay to other connected clients (exclude sender)
                val relay = line
                for (other in hostClients) {
                    if (other.peer.id != peer.id) {
                        sendLine(other.writer, relay)
                    }
                }
            }
        } catch (_: Exception) {
            // Client disconnected
        } finally {
            handle?.let {
                hostClients.remove(it)
                runCatching { it.socket.close() }
                _state.update { st ->
                    st.copy(
                        connectedPeers = hostClients.map { c -> c.peer },
                        statusMessage = if (hostClients.isEmpty()) {
                            "Hosting on ${st.localIp}:${st.port} • Waiting for phone"
                        } else {
                            "${hostClients.size} device(s) connected over Wi-Fi"
                        },
                    )
                }
            } ?: runCatching { socket.close() }
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        acquireMulticastLock()
        _state.update { it.copy(localIp = getLocalIpv4Address(), statusMessage = "Scanning local Wi-Fi...") }
        startNsdDiscovery()
        discoveryJob = scope.launch {
            var udpSocket: DatagramSocket? = null
            try {
                udpSocket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1500
                    bind(InetSocketAddress(DISCOVERY_UDP_PORT))
                }
                val buf = ByteArray(1024)
                while (isActive && _state.value.role == WifiSyncRole.IDLE) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        udpSocket.receive(packet)
                        val msg = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        if (msg.startsWith(BEACON_PREFIX)) {
                            val obj = JSONObject(msg.removePrefix(BEACON_PREFIX))
                            val hostIp = packet.address?.hostAddress ?: obj.optString("ip")
                            val port = obj.optInt("port", DEFAULT_TCP_PORT)
                            val name = obj.optString("name", "Smart Board")
                            val id = obj.optString("id", "$hostIp:$port")
                            upsertDiscoveredBoard(DiscoveredBoard(id, name, hostIp, port))
                        }
                    } catch (_: Exception) {
                        // Timeout tick; prune stale entries
                        val cutoff = System.currentTimeMillis() - 9000L
                        _state.update { st ->
                            st.copy(discoveredBoards = st.discoveredBoards.filter { it.lastSeenMs >= cutoff })
                        }
                    }
                }
            } catch (_: Exception) {
                // Socket busy or unavailable
            } finally {
                runCatching { udpSocket?.close() }
            }
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        nsdDiscoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        nsdDiscoveryListener = null
    }

    private fun upsertDiscoveredBoard(board: DiscoveredBoard) {
        _state.update { st ->
            val updated = st.discoveredBoards.filterNot { it.hostIp == board.hostIp && it.port == board.port } + board
            st.copy(discoveredBoards = updated.sortedBy { it.name })
        }
    }

    fun connectToHost(hostIp: String, port: Int, pin: String) {
        val cleanIp = hostIp.trim()
        val cleanPin = pin.trim()
        if (cleanIp.isEmpty() || cleanPin.length != 4) {
            _state.update { it.copy(errorMessage = "Enter a valid IP address and 4-digit PIN") }
            return
        }
        stopDiscovery()
        closeClientSocket()
        _state.update {
            it.copy(
                isConnecting = true,
                errorMessage = null,
                statusMessage = "Connecting to $cleanIp:$port...",
            )
        }

        clientReadJob = scope.launch {
            try {
                val socket = Socket()
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(cleanIp, port), 5000)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

                val hello = JSONObject().apply {
                    put("type", "HELLO")
                    put("id", UUID.randomUUID().toString())
                    put("pin", cleanPin)
                    put("deviceName", deviceDisplayName)
                }
                writer.write(hello.toString() + "\n")
                writer.flush()

                val respLine = reader.readLine() ?: throw Exception("Host closed connection")
                val resp = JSONObject(respLine)
                if (resp.optString("type") != "WELCOME") {
                    socket.close()
                    throw Exception(resp.optString("reason", "Wrong PIN or rejected"))
                }

                clientSocket = socket
                clientWriter = writer
                val boardName = resp.optString("boardTitle", "Smart Board")
                _state.update {
                    it.copy(
                        role = WifiSyncRole.CONNECTED_COMPANION,
                        isConnecting = false,
                        hostBoardTitle = boardName,
                        pairingPin = cleanPin,
                        remoteControllerActive = true,
                        connectedPeers = listOf(ConnectedPeer("host", boardName, cleanIp)),
                        statusMessage = "Synced with $boardName ($cleanIp)",
                        errorMessage = null,
                    )
                }
                startPingLoop(writer)

                while (isActive && !socket.isClosed) {
                    val line = reader.readLine() ?: break
                    addBytes(line.length.toLong())
                    val json = runCatching { JSONObject(line) }.getOrNull() ?: continue
                    if (json.optString("type") == "PONG") {
                        val rtt = (System.currentTimeMillis() - json.optLong("ts")).toInt().coerceAtLeast(1)
                        _state.update { it.copy(latencyMs = rtt) }
                        continue
                    }
                    parseAndEmitEvent(json)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        role = WifiSyncRole.IDLE,
                        isConnecting = false,
                        connectedPeers = emptyList(),
                        errorMessage = "Connection failed: ${e.message ?: "Unreachable host"}",
                        statusMessage = "Disconnected",
                    )
                }
            } finally {
                closeClientSocket()
                if (_state.value.role == WifiSyncRole.CONNECTED_COMPANION) {
                    _state.update {
                        it.copy(
                            role = WifiSyncRole.IDLE,
                            isConnecting = false,
                            connectedPeers = emptyList(),
                            remoteControllerActive = false,
                            statusMessage = "Disconnected from board",
                        )
                    }
                }
            }
        }
    }

    fun setRemoteControllerMode(enabled: Boolean) {
        _state.update { it.copy(remoteControllerActive = enabled) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startPingLoop(writer: BufferedWriter) {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (isActive && _state.value.role == WifiSyncRole.CONNECTED_COMPANION) {
                delay(4000)
                sendLine(writer, JSONObject().apply {
                    put("type", "PING")
                    put("ts", System.currentTimeMillis())
                }.toString())
            }
        }
    }

    private fun startUdpBeacon(boardTitle: String, port: Int, pin: String) {
        beaconJob?.cancel()
        beaconJob = scope.launch {
            val socket = runCatching {
                DatagramSocket().apply { broadcast = true }
            }.getOrNull() ?: return@launch
            try {
                val id = UUID.randomUUID().toString()
                val ip = getLocalIpv4Address()
                val payload = (BEACON_PREFIX + JSONObject().apply {
                    put("id", id)
                    put("name", boardTitle.ifBlank { deviceDisplayName })
                    put("ip", ip)
                    put("port", port)
                }.toString()).toByteArray(Charsets.UTF_8)
                val bcastAddr = InetAddress.getByName("255.255.255.255")
                while (isActive && _state.value.role == WifiSyncRole.HOSTING_PANEL) {
                    runCatching {
                        socket.send(DatagramPacket(payload, payload.size, bcastAddr, DISCOVERY_UDP_PORT))
                    }
                    delay(2000)
                }
            } finally {
                runCatching { socket.close() }
            }
        }
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wm?.createMulticastLock("boardsync_mdns")?.apply { setReferenceCounted(false) }
            }
            if (multicastLock?.isHeld == false) multicastLock?.acquire()
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
    }

    private fun registerNsdService(boardTitle: String, port: Int) {
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val info = NsdServiceInfo().apply {
                serviceName = "BoardSync-${boardTitle.take(18)}"
                serviceType = SERVICE_TYPE
                setPort(port)
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            }
            nsdRegistrationListener = listener
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun startNsdDiscovery() {
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) = Unit
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (service.serviceType.contains("_boardsync")) {
                        runCatching {
                            mgr.resolveService(service, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val ip = serviceInfo.host?.hostAddress ?: return
                                    upsertDiscoveredBoard(
                                        DiscoveredBoard(
                                            id = "$ip:${serviceInfo.port}",
                                            name = serviceInfo.serviceName.removePrefix("BoardSync-"),
                                            hostIp = ip,
                                            port = serviceInfo.port,
                                        )
                                    )
                                }
                            })
                        }
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            }
            nsdDiscoveryListener = listener
            mgr.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun parseAndEmitEvent(o: JSONObject) {
        scope.launch {
            val idx = o.optInt("pg", 0)
            val event: SyncEvent? = when (o.optString("type")) {
                "ADD_STROKE" -> o.optJSONObject("d")?.let {
                    SyncEvent.AddStroke(idx, PageSerializer.strokeFromJson(it))
                }
                "ADD_SHAPE" -> o.optJSONObject("d")?.let {
                    SyncEvent.AddShape(idx, PageSerializer.shapeFromJson(it))
                }
                "ADD_NOTE" -> o.optJSONObject("d")?.let {
                    SyncEvent.AddNote(idx, PageSerializer.noteFromJson(it))
                }
                "ADD_TEXT" -> o.optJSONObject("d")?.let {
                    SyncEvent.AddText(idx, PageSerializer.textFromJson(it))
                }
                "ADD_STAMP" -> o.optJSONObject("d")?.let {
                    SyncEvent.AddStamp(idx, PageSerializer.stampFromJson(it))
                }
                "DEL_EL" -> SyncEvent.DeleteElement(idx, o.optString("id"))
                "CLEAR_PAGE" -> SyncEvent.ClearPage(idx)
                "SET_BG" -> SyncEvent.SetBackground(
                    idx,
                    runCatching { BoardBackground.valueOf(o.optString("bg")) }.getOrDefault(BoardBackground.WHITE)
                )
                "SET_GRID" -> SyncEvent.SetGrid(
                    idx,
                    runCatching { GridPattern.valueOf(o.optString("gp")) }.getOrDefault(GridPattern.GRID)
                )
                "UNDO" -> SyncEvent.Undo(idx)
                "REDO" -> SyncEvent.Redo(idx)
                "SWITCH_PAGE" -> SyncEvent.SwitchPage(idx)
                "ADD_PAGE" -> SyncEvent.AddPage
                "LASER" -> SyncEvent.Laser(
                    o.optDouble("x", 0.0).toFloat(),
                    o.optDouble("y", 0.0).toFloat(),
                    o.optLong("c", 0xFFEF4444),
                )
                "SPOTLIGHT" -> SyncEvent.Spotlight(
                    o.optBoolean("on", false),
                    o.optDouble("x", 400.0).toFloat(),
                    o.optDouble("y", 300.0).toFloat(),
                )
                "PUSH_IMAGE" -> {
                    val b64 = o.optString("b64", "")
                    if (b64.isNotEmpty()) {
                        val file = File(context.cacheDir, "sync_img_${UUID.randomUUID()}.jpg")
                        runCatching {
                            file.writeBytes(Base64.decode(b64, Base64.NO_WRAP))
                            SyncEvent.PushImage(
                                pageIndex = idx,
                                localPath = file.absolutePath,
                                width = o.optDouble("w", 320.0).toFloat(),
                                height = o.optDouble("h", 240.0).toFloat(),
                            )
                        }.getOrNull()
                    } else null
                }
                "FULL_STATE" -> {
                    val pagesArr = o.optJSONArray("pages") ?: JSONArray()
                    val pages = mutableListOf<BoardPageData>()
                    for (i in 0 until pagesArr.length()) {
                        val pObj = pagesArr.optJSONObject(i) ?: continue
                        val pid = pObj.optString("id", UUID.randomUUID().toString())
                        val payload = pObj.optString("json", "")
                        pages.add(PageSerializer.deserializePage(pid, i, payload))
                    }
                    if (pages.isNotEmpty()) {
                        SyncEvent.FullState(
                            boardTitle = o.optString("title", "Smart Board"),
                            activePageIndex = o.optInt("active", 0),
                            pages = pages,
                        )
                    } else null
                }
                else -> null
            }
            if (event != null) _events.emit(event)
        }
    }

    fun sendFullState(boardTitle: String, activePageIndex: Int, pages: List<BoardPageData>) {
        if (_state.value.role != WifiSyncRole.HOSTING_PANEL || hostClients.isEmpty()) return
        val pagesArr = JSONArray()
        pages.forEachIndexed { idx, page ->
            pagesArr.put(JSONObject().apply {
                put("id", page.pageId)
                put("json", PageSerializer.serializePage(page.copy(pageIndex = idx)))
            })
        }
        broadcastJson(JSONObject().apply {
            put("type", "FULL_STATE")
            put("title", boardTitle)
            put("active", activePageIndex)
            put("pages", pagesArr)
        })
    }

    fun sendStroke(pageIndex: Int, stroke: StrokeElement) = broadcastJson(
        JSONObject().apply {
            put("type", "ADD_STROKE")
            put("pg", pageIndex)
            put("d", PageSerializer.strokeToJson(stroke))
        }
    )

    fun sendShape(pageIndex: Int, shape: ShapeElement) = broadcastJson(
        JSONObject().apply {
            put("type", "ADD_SHAPE")
            put("pg", pageIndex)
            put("d", PageSerializer.shapeToJson(shape))
        }
    )

    fun sendNote(pageIndex: Int, note: StickyNoteElement) = broadcastJson(
        JSONObject().apply {
            put("type", "ADD_NOTE")
            put("pg", pageIndex)
            put("d", PageSerializer.noteToJson(note))
        }
    )

    fun sendText(pageIndex: Int, text: TextElement) = broadcastJson(
        JSONObject().apply {
            put("type", "ADD_TEXT")
            put("pg", pageIndex)
            put("d", PageSerializer.textToJson(text))
        }
    )

    fun sendStamp(pageIndex: Int, stamp: StampElement) = broadcastJson(
        JSONObject().apply {
            put("type", "ADD_STAMP")
            put("pg", pageIndex)
            put("d", PageSerializer.stampToJson(stamp))
        }
    )

    fun sendDeleteElement(pageIndex: Int, elementId: String) = broadcastJson(
        JSONObject().apply {
            put("type", "DEL_EL")
            put("pg", pageIndex)
            put("id", elementId)
        }
    )

    fun sendClearPage(pageIndex: Int) = broadcastJson(
        JSONObject().apply {
            put("type", "CLEAR_PAGE")
            put("pg", pageIndex)
        }
    )

    fun sendSetBackground(pageIndex: Int, bg: BoardBackground) = broadcastJson(
        JSONObject().apply {
            put("type", "SET_BG")
            put("pg", pageIndex)
            put("bg", bg.name)
        }
    )

    fun sendSetGrid(pageIndex: Int, grid: GridPattern) = broadcastJson(
        JSONObject().apply {
            put("type", "SET_GRID")
            put("pg", pageIndex)
            put("gp", grid.name)
        }
    )

    fun sendUndo(pageIndex: Int) = broadcastJson(
        JSONObject().apply {
            put("type", "UNDO")
            put("pg", pageIndex)
        }
    )

    fun sendRedo(pageIndex: Int) = broadcastJson(
        JSONObject().apply {
            put("type", "REDO")
            put("pg", pageIndex)
        }
    )

    fun sendSwitchPage(pageIndex: Int) = broadcastJson(
        JSONObject().apply {
            put("type", "SWITCH_PAGE")
            put("pg", pageIndex)
        }
    )

    fun sendAddPage() = broadcastJson(
        JSONObject().apply { put("type", "ADD_PAGE") }
    )

    fun sendLaser(x: Float, y: Float, color: Long) = broadcastJson(
        JSONObject().apply {
            put("type", "LASER")
            put("x", Math.round(x * 10.0) / 10.0)
            put("y", Math.round(y * 10.0) / 10.0)
            put("c", color)
        }
    )

    fun sendSpotlight(enabled: Boolean, x: Float, y: Float) = broadcastJson(
        JSONObject().apply {
            put("type", "SPOTLIGHT")
            put("on", enabled)
            put("x", Math.round(x * 10.0) / 10.0)
            put("y", Math.round(y * 10.0) / 10.0)
        }
    )

    fun sendImageBytes(pageIndex: Int, jpegBytes: ByteArray, width: Float, height: Float) {
        if (_state.value.role == WifiSyncRole.IDLE) return
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        broadcastJson(JSONObject().apply {
            put("type", "PUSH_IMAGE")
            put("pg", pageIndex)
            put("b64", b64)
            put("w", width.toDouble())
            put("h", height.toDouble())
        })
    }

    private fun broadcastJson(json: JSONObject) {
        val role = _state.value.role
        if (role == WifiSyncRole.IDLE) return
        val line = json.toString()
        scope.launch {
            when (role) {
                WifiSyncRole.HOSTING_PANEL -> {
                    for (c in hostClients) {
                        sendLine(c.writer, line)
                    }
                }
                WifiSyncRole.CONNECTED_COMPANION -> {
                    clientWriter?.let { sendLine(it, line) }
                }
                WifiSyncRole.IDLE -> Unit
            }
        }
    }

    private fun sendLine(writer: BufferedWriter, line: String) {
        runCatching {
            synchronized(writer) {
                writer.write(line)
                writer.write("\n")
                writer.flush()
            }
            addBytes(line.length.toLong())
        }
    }

    private fun addBytes(delta: Long) {
        _state.update { it.copy(bytesTransferred = it.bytesTransferred + delta) }
    }

    private fun closeClientSocket() {
        pingJob?.cancel()
        pingJob = null
        runCatching { clientSocket?.close() }
        clientSocket = null
        clientWriter = null
    }

    fun stopAll() {
        stopDiscovery()
        beaconJob?.cancel()
        beaconJob = null
        acceptJob?.cancel()
        acceptJob = null
        clientReadJob?.cancel()
        clientReadJob = null
        closeClientSocket()
        nsdRegistrationListener?.let { listener ->
            runCatching { nsdManager?.unregisterService(listener) }
        }
        nsdRegistrationListener = null
        for (c in hostClients) {
            runCatching { c.socket.close() }
        }
        hostClients.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        releaseMulticastLock()
        _state.update {
            WifiSyncState(
                localIp = getLocalIpv4Address(),
                statusMessage = "Ready to connect over local Wi-Fi",
            )
        }
    }
}
