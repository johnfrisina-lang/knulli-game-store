package app.retrobox

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

private val Ink = Color(0xFF090B18)
private val Panel = Color(0xFF111220)
private val PanelRaised = Color(0xFF17182B)
private val Cyan = Color(0xFF00EBFF)
private val Magenta = Color(0xFFFF28BE)
private val Purple = Color(0xFF8246FF)
private val Yellow = Color(0xFFFFDC28)
private val Green = Color(0xFF50FF8C)
private val Muted = Color(0xFF9297B5)
private val White = Color(0xFFF0F0FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RetroBoxApp() }
    }
}

private enum class Section(val label: String) {
    COLLECTION("COLLECTION"), TRANSFER("TRANSFER"), DEVICE("DEVICE")
}

private data class Recommendation(
    val title: String, val platform: String, val reason: String,
    val ownership: String = "IN COLLECTION", val description: String = "", val score: Int = 0
)

private data class PhoneDownload(val name: String, val path: String, val uri: Uri, val size: Long)

private data class InventoryGame(
    val title: String, val platforms: String, val genres: String, val rating: String,
    val hasArtwork: Boolean, val hasVideo: Boolean, val editionCount: String,
    val description: String = "", val releaseDate: String = "", val ratingScore: Float = 0f
)

private val starterRecommendations = listOf(
    Recommendation("Blade Runner", "SCUMMVM", "Story-rich sci-fi detective adventure, branching investigations and a distinctive atmosphere."),
    Recommendation("Broken Sword: The Shadow of the Templars", "PLAYSTATION", "A classic point-and-click mystery with memorable characters and clever puzzles."),
    Recommendation("Chrono Trigger", "SNES", "A landmark narrative RPG built around time travel and a memorable party."),
    Recommendation("EarthBound", "SNES", "An unusual, funny and heartfelt RPG with a world unlike anything else."),
    Recommendation("Terranigma", "SNES", "A remarkable action-RPG about exploration and the restoration of a world."),
    Recommendation("Illusion of Gaia", "SNES", "Story-led action-RPG with historical locations and a strong sense of adventure."),
    Recommendation("Radical Dreamers", "SNES", "A text-led narrative adventure and Chrono Trigger companion."),
    Recommendation("Clock Tower", "SNES", "Atmospheric survival horror built around vulnerability and exploration."),
    Recommendation("Metal Gear", "MSX", "An early stealth-action adventure with an involved military conspiracy."),
    Recommendation("Beneath a Steel Sky", "SCUMMVM", "A cyberpunk point-and-click adventure with a compelling setting.")
)

@Composable
private fun RetroBoxApp() {
    var selected by remember { mutableStateOf(Section.COLLECTION) }
    var inventory by remember { mutableStateOf(emptyList<InventoryGame>()) }
    var importMessage by remember { mutableStateOf("IMPORT A CSV OR SYNC DIRECTLY FROM YOUR ANBERNIC.") }
    var deviceSyncBusy by remember { mutableStateOf(false) }
    var stagedFiles by remember { mutableStateOf(emptyList<PhoneDownload>()) }
    val context = LocalContext.current
    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) runCatching {
            val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not open selected file")
            val parsed = parseInventoryCsv(csv)
            require(parsed.isNotEmpty()) { "No game rows found. Select KNULLI_Unique_Games.csv." }
            inventory = parsed
            importMessage = "IMPORTED ${parsed.size} TITLE RECORDS."
        }.onFailure { importMessage = "IMPORT FAILED: ${it.message ?: "UNKNOWN ERROR"}" }
    }
    val importAction = { csvPicker.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel")) }
    val deviceSyncAction = {
        if (!deviceSyncBusy) {
            deviceSyncBusy = true
            importMessage = "READING GAME FILES FROM KNULLI…"
        }
    }
    LaunchedEffect(deviceSyncBusy) {
        if (deviceSyncBusy) {
            val result = withContext(Dispatchers.IO) { runCatching { scanKnulliCollection(context) } }
            result.onSuccess { found ->
                inventory = found
                importMessage = "SYNC COMPLETE: ${found.size} GAME FILES READ FROM KNULLI."
            }.onFailure { error ->
                importMessage = "DEVICE SYNC FAILED: ${error.message ?: error.javaClass.simpleName}"
            }
            deviceSyncBusy = false
        }
    }


    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, surfaceVariant = PanelRaised,
        primary = Cyan, secondary = Magenta, tertiary = Yellow,
        onBackground = White, onSurface = White, onSurfaceVariant = Muted
    ), typography = Typography(
        headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black),
        titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
        titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
        labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    )) {
        Column(Modifier.fillMaxSize().background(Ink).statusBarsPadding().navigationBarsPadding()) {
            HeaderBar()
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Section.entries.forEach { section ->
                    RetroTab(section.label, selected == section, { selected = section })
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (selected) {
                    Section.COLLECTION -> LibraryScreen(inventory, importMessage, importAction, deviceSyncBusy, deviceSyncAction)
                    Section.TRANSFER -> TransferScreen(stagedFiles, { file -> if (stagedFiles.none { it.uri == file.uri }) stagedFiles = stagedFiles + file }, { file -> stagedFiles = stagedFiles.filterNot { it.uri == file.uri } })
                    Section.DEVICE -> InstallScreen()
                }
            }
            FooterBar()
        }
    }
}

@Composable
private fun HeaderBar() {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("RETRO", color = Cyan, fontSize = 23.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            Text("BOX", color = Magenta, fontSize = 23.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.weight(1f))
            Text("GAME DISCOVERY SYSTEM", color = Muted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Cyan.copy(alpha = .65f)))
        Text("DISCOVER IT. GET IT. PLAY IT.", color = Yellow, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 7.dp))
    }
}

@Composable
private fun RetroTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, color = if (selected) Color(0xFF19344A) else Panel,
        shape = RoundedCornerShape(3.dp),
        modifier = Modifier.border(1.dp, if (selected) Yellow else Color(0xFF34364F), RoundedCornerShape(3.dp))
    ) {
        Text(label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            color = if (selected) Yellow else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun FooterBar() {
    Column(Modifier.fillMaxWidth().background(Color(0xFF0D1020)).padding(horizontal = 14.dp, vertical = 9.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Purple.copy(alpha = .7f)))
        Spacer(Modifier.height(6.dp))
        Text("RETROBOX  //  ANDROID COMPANION  //  KNULLI", color = Muted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun ScreenHeading(kicker: String, title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Text(kicker, color = Cyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        Text(title, color = White, fontSize = 19.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        if (subtitle != null) Text(subtitle, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun DiscoverScreen(inventory: List<InventoryGame>, onOpenCollection: () -> Unit) {
    var view by remember { mutableStateOf("FOR YOU") }
    var selectedGame by remember { mutableStateOf<Recommendation?>(null) }
    var weights by remember { mutableStateOf(tasteWeights) }
    var searchText by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        ScreenHeading("DISCOVER / RECOMMENDATIONS", "PICKED FOR YOUR LIBRARY",
            if (inventory.isEmpty()) "Your starter picks are a preview. Import your KNULLI catalogue to rank your own games against the taste settings."
            else rankingDescription(weights))
        RetroActionButton("MY COLLECTION  //  ${inventory.size} TITLES", Cyan, onOpenCollection)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("FOR YOU", "BROWSE A-Z", "MY TASTE").forEachIndexed { i, label ->
                RetroTab(label, view == label) { view = label }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (view == "MY TASTE") {
            TastePanel(weights = weights, onWeightsChange = { weights = it })
        } else if (view == "BROWSE A-Z") {
            if (inventory.isEmpty()) {
                InfoPanel("YOUR LIBRARY IS EMPTY", "Sync your Anbernic from MY COLLECTION first. Your installed games will appear here.")
            } else {
                androidx.compose.material3.OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("SEARCH YOUR INSTALLED GAMES") }
                )
                val sortedGames = remember(inventory, searchText) {
                    inventory.filter { game -> searchText.isBlank() || game.title.contains(searchText, ignoreCase = true) || game.platforms.contains(searchText, ignoreCase = true) }
                        .sortedWith(compareBy<InventoryGame> { it.title.lowercase() }.thenBy { it.platforms.lowercase() })
                }
                Text("${sortedGames.size} OF ${inventory.size} INSTALLED GAMES  //  A-Z", color = Yellow, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 8.dp))
                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sortedGames) { game -> InventoryCard(game) }
                }
            }
        } else {
            val ranked = remember(inventory, weights) { rankRecommendations(inventory, weights) }
            Text(if (ranked.isNotEmpty()) "YOUR RANKING  //  ${ranked.size} MATCHES" else "STARTER SET  //  10 EXAMPLE PICKS",
                color = Yellow, fontSize = 9.sp, fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 9.dp))
            val cards = if (ranked.isNotEmpty()) ranked else starterRecommendations
            cards.take(60).forEachIndexed { index, game ->
                RecommendationCard(game, index, selectedGame == game, { selectedGame = if (selectedGame == game) null else game })
                if (selectedGame == game) {
                    Spacer(Modifier.height(2.dp))
                    GameDetailPanel(game)
                    Spacer(Modifier.height(12.dp))
                }
            }
            if (ranked.isEmpty()) Text("IMPORT YOUR UNIQUE-GAMES CSV TO PERSONALISE THESE PICKS FROM YOUR FULL LIBRARY.",
                color = Yellow, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 8.dp))
            Text("GRIM FANDANGO IS EXCLUDED FROM UNPLAYED RECOMMENDATIONS — ALREADY PLAYED.", color = Muted, fontSize = 9.sp,
                fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 12.dp))
        }
    }
}

@Composable
private fun RecommendationCard(game: Recommendation, index: Int, expanded: Boolean, onClick: () -> Unit) {
    val accent = when (index % 3) { 0 -> Cyan; 1 -> Magenta; else -> Purple }
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
        .clip(RoundedCornerShape(3.dp)).background(Panel)
        .border(1.dp, if (expanded) Yellow else accent.copy(alpha = .75f), RoundedCornerShape(3.dp))
        .padding(11.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.width(94.dp).height(112.dp).background(Color(0xFF171A31)).border(1.dp, accent.copy(alpha = .7f)),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("R", color = accent, fontSize = 34.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                    Text("NO ART", color = Muted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("#${(index + 1).toString().padStart(2, '0')}  //  MATCH", color = Yellow, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                Text(game.title, color = White, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(game.platform, color = Cyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                Text(game.ownership + if (game.score > 0) "  •  ${game.score}% MATCH" else "", color = Green, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.height(8.dp))
                RetroActionButton(if (expanded) "CLOSE DETAILS" else "VIEW GAME", accent, onClick)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(game.reason, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun GameDetailPanel(game: Recommendation) {
    InfoPanel("GAME DETAILS  //  ${game.title.uppercase()}", "${game.platform}  •  ${game.ownership}  •  MATCH ${game.score}%\n\nWHY IT MATCHES\n${game.reason}\n\n${game.description.ifBlank { "No description in the imported metadata." }}\n\nArtwork and gameplay media will populate after live KNULLI media sync is implemented.")
}

@Composable
private fun TastePanel(weights: List<Float>, onWeightsChange: (List<Float>) -> Unit) {
    val labels = listOf("ADVENTURE", "STORY / NARRATIVE", "PUZZLE / MYSTERY", "SCI-FI / SPECULATIVE", "CLASSIC / RETRO")
    val accents = listOf(Cyan, Magenta, Purple, Green, Yellow)
    Text("ADJUST WHAT MATTERS TO YOU. CHANGES RE-RANK THE RECOMMENDATIONS.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
    labels.forEachIndexed { i, label ->
        Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = accents[i], fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.weight(1f))
                Text("${weights[i].toInt()}%", color = accents[i], fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = weights[i],
                onValueChange = { value -> onWeightsChange(weights.toMutableList().also { it[i] = value }) },
                valueRange = 0f..100f,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = accents[i],
                    activeTrackColor = accents[i],
                    inactiveTrackColor = Color(0xFF34364F),
                    activeTickColor = Ink,
                    inactiveTickColor = Muted
                )
            )
        }
    }
    Text("YOUR SETTINGS APPLY IMMEDIATELY. SAVING THEM BETWEEN APP SESSIONS WILL COME WITH PROFILE STORAGE.", color = Muted, fontSize = 9.sp, lineHeight = 14.sp)
}

@Composable
private fun LibraryScreen(games: List<InventoryGame>, importMessage: String, onImport: () -> Unit,
                          syncing: Boolean, onDeviceSync: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        ScreenHeading("COLLECTION / KNULLI", "YOUR GAME LIBRARY",
            "Sync installed games directly from your Anbernic, or import a prepared CSV catalogue.")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatCard(games.size.toString(), "LOADED TITLES", Cyan, Modifier.weight(1f))
            StatCard(games.map { it.platforms }.distinct().size.toString(), "PLATFORMS", Magenta, Modifier.weight(1f))
            StatCard(games.sumOf { it.editionCount.toIntOrNull() ?: 1 }.toString(), "EDITIONS", Purple, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        RetroActionButton(if (syncing) "READING KNULLI…" else "SYNC GAME LIST FROM DEVICE", Green, onDeviceSync, enabled = !syncing)
        Spacer(Modifier.height(7.dp))
        RetroActionButton("IMPORT GAME LIST (CSV)", Cyan, onImport)
        Text(importMessage, color = Yellow, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(vertical = 8.dp))
        if (games.isEmpty()) {
            InfoPanel("LIVE DEVICE SYNC", "Connect your Anbernic in DEVICE, then use SYNC GAME LIST FROM DEVICE. CSV import remains available as an alternative.")
        } else {
            Text("${games.size} GAME RECORDS LOADED", color = Green, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(games) { InventoryCard(it) }
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel).border(1.dp, accent.copy(alpha = .7f)).padding(8.dp)) {
        Text(value, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
        Text(label, color = Muted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun TransferScreen(stagedFiles: List<PhoneDownload>, onStage: (PhoneDownload) -> Unit, onRemove: (PhoneDownload) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var romFolders by remember { mutableStateOf(emptyList<String>()) }
    var selectedPlatform by remember { mutableStateOf("") }
    var platformMenu by remember { mutableStateOf(false) }
    var transferBusy by remember { mutableStateOf(false) }
    var transferMessage by remember { mutableStateOf("CONNECT YOUR ANBERNIC IN DEVICE, THEN SELECT A TARGET PLATFORM.") }
    var transferProgress by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var downloadFiles by remember { mutableStateOf(emptyList<PhoneDownload>()) }
    var folderUri by remember { mutableStateOf<Uri?>(null) }
    var scanMessage by remember { mutableStateOf("CHOOSE YOUR PHONE'S DOWNLOADS FOLDER TO INDEX GAME FILES.") }
    var scanning by remember { mutableStateOf(false) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                context.getSharedPreferences("retrobox_local", android.content.Context.MODE_PRIVATE)
                    .edit().putString("downloads_tree_uri", uri.toString()).apply()
                folderUri = uri
                scanMessage = "FOLDER SELECTED. SCAN TO INDEX GAME FILES."
            }.onFailure { scanMessage = "FOLDER ACCESS FAILED: ${it.message}" }
        }
    }
    LaunchedEffect(Unit) {
        val saved = context.getSharedPreferences("retrobox_local", android.content.Context.MODE_PRIVATE)
            .getString("downloads_tree_uri", null)
        folderUri = saved?.let(Uri::parse)
    }
    val downloadMatches = remember(query, downloadFiles) {
        if (query.isBlank()) downloadFiles else downloadFiles.filter { it.name.contains(query, true) || it.path.contains(query, true) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        ScreenHeading("TRANSFER / PHONE → KNULLI", "STAGE & TRANSFER GAMES",
            "Choose a folder on your phone, scan game files, stage what you want, then send them to your connected Anbernic.")
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("GAME TITLE OR FILE NAME") }, singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = Muted,
                focusedTextColor = White, unfocusedTextColor = White, focusedLabelColor = Cyan, unfocusedLabelColor = Muted))
        Spacer(Modifier.height(10.dp))
        InfoPanel("PHONE DOWNLOADS", scanMessage)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            RetroActionButton("CHOOSE DOWNLOADS FOLDER", Cyan, { folderPicker.launch(folderUri) })
            RetroActionButton(if (scanning) "SCANNING…" else "SCAN FILES", Green, {
                val selectedFolder = folderUri
                if (selectedFolder != null && !scanning) {
                    scanning = true
                    scanMessage = "SCANNING SELECTED FOLDER…"
                }
            }, enabled = folderUri != null && !scanning)
        }
        LaunchedEffect(scanning) {
            if (scanning) {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val root = DocumentFile.fromTreeUri(context, folderUri ?: error("Choose a folder first"))
                            ?: error("Folder is unavailable")
                        val found = mutableListOf<PhoneDownload>()
                        val extensions = setOf("zip","7z","rar","iso","chd","cue","bin","nes","sfc","smc","gba","gbc","gb","nds","md","gen","sms","a26","a78","adf","d64","tap","dsk","cso","pbp","img","ccd","sub")
                        fun walk(dir: DocumentFile, relative: String, depth: Int) {
                            if (depth > 5) return
                            dir.listFiles().forEach { file ->
                                val name = file.name ?: return@forEach
                                val path = if (relative.isBlank()) name else "$relative/$name"
                                if (file.isDirectory) walk(file, path, depth + 1)
                                else {
                                    val ext = name.substringAfterLast('.', "").lowercase()
                                    if (ext in extensions) found.add(PhoneDownload(name, path, file.uri, file.length()))
                                }
                            }
                        }
                        walk(root, "", 0)
                        found.sortedBy { it.name.lowercase() }
                    }
                }
                downloadFiles = result.getOrElse { emptyList() }
                scanMessage = result.fold(
                    { "FOUND ${it.size} POTENTIAL GAME FILES. FOLDER ACCESS IS READ-ONLY." },
                    { "SCAN FAILED: ${it.message ?: "UNKNOWN ERROR"}" }
                )
                scanning = false
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RetroActionButton("LOAD ROM FOLDERS", Cyan, {
                if (!transferBusy) scope.launch {
                    transferBusy = true
                    transferMessage = "READING DESTINATION FOLDERS FROM KNULLI…"
                    val result = withContext(Dispatchers.IO) { runCatching { listKnulliRomFolders(context) } }
                    result.onSuccess { folders ->
                        romFolders = folders
                        if (selectedPlatform !in folders) selectedPlatform = folders.firstOrNull().orEmpty()
                        transferMessage = if (folders.isEmpty()) "NO PLATFORM FOLDERS FOUND. CHECK THE DEVICE CONNECTION." else "FOUND ${folders.size} DESTINATION FOLDERS."
                    }.onFailure { transferMessage = "DEVICE NOT READY: ${it.message ?: it.javaClass.simpleName}" }
                    transferBusy = false
                }
            }, enabled = !transferBusy)
            Box {
                RetroActionButton(if (selectedPlatform.isBlank()) "SELECT PLATFORM" else selectedPlatform.uppercase(), Yellow, { platformMenu = true }, enabled = romFolders.isNotEmpty())
                DropdownMenu(expanded = platformMenu, onDismissRequest = { platformMenu = false }) {
                    romFolders.forEach { folder -> DropdownMenuItem(text = { Text(folder) }, onClick = { selectedPlatform = folder; platformMenu = false }) }
                }
            }
        }
        InfoPanel("DEVICE TRANSFER", transferMessage + if (transferProgress.isNotBlank()) "\\n$transferProgress" else "")
        RetroActionButton(if (transferBusy) "TRANSFERRING…" else "SEND STAGED FILES TO KNULLI", Green, {
            if (!transferBusy && stagedFiles.isNotEmpty() && selectedPlatform.isNotBlank()) scope.launch {
                transferBusy = true
                transferMessage = "COPYING FILES TO /userdata/roms/$selectedPlatform/"
                val result = withContext(Dispatchers.IO) { runCatching { copyStagedFilesToKnulli(context, stagedFiles, selectedPlatform) } }
                result.onSuccess { copied ->
                    copied.forEach(onRemove)
                    transferMessage = "TRANSFER COMPLETE. COPIED AND VERIFIED ${copied.size} FILES."
                    transferProgress = copied.joinToString("\\n") { "✓ ${it.name}" }
                }.onFailure { error ->
                    transferMessage = "TRANSFER STOPPED: ${error.message ?: error.javaClass.simpleName}. Existing files were not overwritten."
                }
                transferBusy = false
            }
        }, enabled = !transferBusy && stagedFiles.isNotEmpty() && selectedPlatform.isNotBlank())
        Spacer(Modifier.height(8.dp))
        Text("TRANSFER QUEUE  //  ${stagedFiles.size} FILES  •  ${stagedFiles.sumOf { it.size } / (1024 * 1024)} MB",
            color = Yellow, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        if (stagedFiles.isEmpty()) {
            Text("No files staged yet. Add files below to prepare them for your Anbernic.", color = Muted, fontSize = 10.sp)
        } else {
            stagedFiles.forEach { file ->
                Row(Modifier.fillMaxWidth().padding(bottom = 5.dp).background(Panel).border(1.dp, Cyan.copy(alpha = .6f)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(file.name, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(file.path, color = Muted, fontSize = 8.sp)
                    }
                    RetroActionButton("REMOVE", Magenta, { onRemove(file) })
                }
            }
        }
        Text("AVAILABLE PHONE FILES  //  ${downloadMatches.size} FILES",
            color = Green, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        if (downloadMatches.isEmpty()) Text(
            if (downloadFiles.isEmpty()) "Choose the Downloads folder and scan to find game files." else "NO DOWNLOADED FILES MATCH YOUR SEARCH.",
            color = Muted, fontSize = 10.sp
        ) else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(downloadMatches, key = { it.uri.toString() }) { file ->
                Column(Modifier.fillMaxWidth().background(Panel).border(1.dp, Green.copy(alpha = .6f)).padding(10.dp)) {
                    Text(file.name, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("DOWNLOADED FILE  •  ${file.path}", color = Green, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text(if (file.size > 0) "${file.size / 1024} KB  •  READY FOR PLATFORM CHECK" else "SIZE UNKNOWN  •  READY FOR PLATFORM CHECK",
                        color = Muted, fontSize = 9.sp)
                    Spacer(Modifier.height(7.dp))
                    val queued = stagedFiles.any { it.uri == file.uri }
                    RetroActionButton(if (queued) "ADDED TO TRANSFER" else "ADD TO TRANSFER", if (queued) Yellow else Cyan,
                        { onStage(file) }, enabled = !queued)
                }
            }
        }
    }
}


@Composable
private fun InventoryCard(game: InventoryGame) {
    Column(Modifier.fillMaxWidth().background(Panel).border(1.dp, Purple.copy(alpha = .6f)).padding(10.dp)) {
        Text(game.title, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(game.platforms.uppercase(), color = Cyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        if (game.genres.isNotBlank()) Text(game.genres, color = Muted, fontSize = 10.sp)
        Text("EDITIONS ${game.editionCount}  •  RATING ${game.rating.ifBlank { "N/A" }}  •  ART ${if (game.hasArtwork) "YES" else "NO"}  •  VIDEO ${if (game.hasVideo) "YES" else "NO"}",
            color = Muted, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun InstallScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("retrobox_device", android.content.Context.MODE_PRIVATE) }
    var host by remember { mutableStateOf(prefs.getString("host", "KNULLI.local") ?: "KNULLI.local") }
    var username by remember { mutableStateOf(prefs.getString("username", "root") ?: "root") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("CHECKING FOR YOUR SAVED KNULLI DEVICE…") }
    var connected by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var folders by remember { mutableStateOf(emptyList<String>()) }
    var lastScan by remember { mutableStateOf("") }
    var autoReconnect by remember { mutableStateOf(true) }

    suspend fun connectDevice(saveCredentials: Boolean) {
        if (busy) return
        busy = true
        status = "CONNECTING TO KNULLI SMB SHARE…"
        val savedPassword = if (password.isNotBlank()) password else runCatching {
            DeviceSecretStore(context).read("smb_password")
        }.getOrNull().orEmpty()
        val target = host.trim().ifBlank { "KNULLI.local" }
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val props = java.util.Properties().apply {
                    setProperty("jcifs.smb.client.minVersion", "SMB202")
                    setProperty("jcifs.smb.client.maxVersion", "SMB210")
                    setProperty("jcifs.smb.client.connTimeout", "4500")
                    setProperty("jcifs.smb.client.responseTimeout", "4500")
                    setProperty("jcifs.smb.client.soTimeout", "4500")
                }
                val config = jcifs.config.PropertyConfiguration(props)
                val base = jcifs.context.BaseContext(config)
                val auth = jcifs.smb.NtlmPasswordAuthenticator("", username.trim(), savedPassword)
                val smbContext = base.withCredentials(auth)
                val root = jcifs.smb.SmbFile("smb://$target/share/roms/", smbContext)
                root.listFiles().map { file ->
                    val label = file.name.trimEnd('/')
                    if (file.isDirectory) "$label/" else label
                }.sortedBy { it.lowercase() }
            }
        }
        result.onSuccess { items ->
            connected = true
            folders = items
            lastScan = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            status = "CONNECTED  •  SMB SHARE /share/roms"
            if (saveCredentials) {
                prefs.edit().putString("host", target).putString("username", username.trim()).apply()
                if (password.isNotBlank()) runCatching { DeviceSecretStore(context).write("smb_password", password) }
                    .onFailure { status = "CONNECTED, BUT SECURE PASSWORD STORAGE FAILED: ${it.message}" }
            }
            password = ""
        }.onFailure { error ->
            connected = false
            folders = emptyList()
            status = when {
                error is jcifs.smb.SmbAuthException -> "LOGIN FAILED. CHECK YOUR KNULLI USERNAME AND PASSWORD."
                error.message?.contains("UnknownHost", true) == true -> "KNULLI NOT FOUND. CHECK WI-FI OR ENTER ITS IP ADDRESS."
                else -> "CONNECTION FAILED: ${error.message ?: error.javaClass.simpleName}"
            }
        }
        busy = false
    }

    LaunchedEffect(Unit) {
        val secret = runCatching { DeviceSecretStore(context).read("smb_password") }.getOrNull()
        if (!secret.isNullOrBlank()) {
            password = secret
            connectDevice(false)
        } else {
            status = "PAIR YOUR DEVICE. ENABLE SAMBA IN KNULLI SYSTEM SETTINGS → SERVICES."
        }
    }
    LaunchedEffect(autoReconnect, host, username) {
        if (autoReconnect) {
            while (true) {
                kotlinx.coroutines.delay(20000)
                if (!busy && (connected || runCatching { DeviceSecretStore(context).read("smb_password") }.getOrNull() != null)) {
                    connectDevice(false)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp)) {
        ScreenHeading("DEVICE / WIRELESS LINK", "YOUR ANBERNIC", "Pair once. RetroBox remembers your device and retries automatically while the app is open.")
        InfoPanel("CONNECTION", status)
        Spacer(Modifier.height(10.dp))
        RetroField(host, { host = it }, "DEVICE NAME OR IP ADDRESS", "KNULLI.local / 192.168.1.42")
        RetroField(username, { username = it }, "SMB USERNAME", "root")
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            label = { Text("SMB PASSWORD", fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = Muted,
                focusedTextColor = White, unfocusedTextColor = White, focusedLabelColor = Cyan, unfocusedLabelColor = Muted)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = autoReconnect, onCheckedChange = { autoReconnect = it }, colors = CheckboxDefaults.colors(checkedColor = Cyan))
            Text("AUTOMATIC RECONNECTION", color = Cyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
        RetroActionButton(if (busy) "CONNECTING…" else "PAIR / CONNECT", Cyan, {
            scope.launch { connectDevice(true) }
        }, enabled = !busy && host.isNotBlank() && username.isNotBlank() && (password.isNotBlank() || prefs.contains("host")))
        Spacer(Modifier.height(10.dp))
        Text("KNULLI SETUP: ENABLE SAMBA IN SYSTEM SETTINGS → SERVICES. Use the root password configured in KNULLI Security settings.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(12.dp))
        InfoPanel("ROM DIRECTORIES  •  ${folders.size} FOUND", if (connected) folders.joinToString("\n").ifBlank { "No platform folders found in /userdata/roms." } else "Connect to display the folders under /userdata/roms.")
        if (connected) Text("LAST SCAN  $lastScan", color = Green, fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(12.dp))
        InfoPanel("NEXT STEP", "This milestone validates the Wi-Fi connection and reads the KNULLI ROM folders. Actual game copying and transfer verification will follow once the connection is tested against your RG35XX H.")
    }
}

private fun knulliSmbContext(context: android.content.Context): Pair<String, jcifs.CIFSContext> {
    val prefs = context.getSharedPreferences("retrobox_device", android.content.Context.MODE_PRIVATE)
    val host = prefs.getString("host", null)?.trim().orEmpty()
    val username = prefs.getString("username", "root") ?: "root"
    require(host.isNotBlank()) { "Pair your Anbernic in DEVICE first." }
    val password = DeviceSecretStore(context).read("smb_password")
    require(!password.isNullOrBlank()) { "No saved SMB password. Pair your device in DEVICE." }
    val props = java.util.Properties().apply {
        setProperty("jcifs.smb.client.minVersion", "SMB202")
        setProperty("jcifs.smb.client.maxVersion", "SMB210")
        setProperty("jcifs.smb.client.connTimeout", "7000")
        setProperty("jcifs.smb.client.responseTimeout", "7000")
        setProperty("jcifs.smb.client.soTimeout", "7000")
    }
    val base = jcifs.context.BaseContext(jcifs.config.PropertyConfiguration(props))
    return host to base.withCredentials(jcifs.smb.NtlmPasswordAuthenticator("", username, password))
}

private fun listKnulliRomFolders(context: android.content.Context): List<String> {
    val (host, smb) = knulliSmbContext(context)
    val root = jcifs.smb.SmbFile("smb://$host/share/roms/", smb)
    return root.listFiles().filter { it.isDirectory }.map { it.name.trimEnd('/') }.sortedBy { it.lowercase() }
}

private fun copyStagedFilesToKnulli(
    context: android.content.Context,
    files: List<PhoneDownload>,
    platform: String
): List<PhoneDownload> {
    require(platform.isNotBlank() && !platform.contains('/') && !platform.contains('\\\\')) { "Invalid destination platform." }
    val (host, smb) = knulliSmbContext(context)
    val destinationRoot = jcifs.smb.SmbFile("smb://$host/share/roms/$platform/", smb)
    require(destinationRoot.exists() && destinationRoot.isDirectory) { "Destination platform folder does not exist." }
    val targets = files.map { source ->
        val segments = source.path.replace('\\\\', '/').split('/').filter { it.isNotBlank() && it != "." }
        require(segments.isNotEmpty() && segments.none { it == ".." }) { "Unsafe source path: ${source.path}" }
        var parent = destinationRoot
        segments.dropLast(1).forEach { segment ->
            val child = jcifs.smb.SmbFile(parent, "$segment/")
            if (!child.exists()) child.mkdirs()
            require(child.isDirectory) { "Could not create destination folder: $segment" }
            parent = child
        }
        source to jcifs.smb.SmbFile(parent, segments.last())
    }
    targets.forEach { (source, target) ->
        require(!target.exists()) { "File already exists on KNULLI: ${source.path}. Nothing was copied." }
    }
    val completed = mutableListOf<Pair<PhoneDownload, jcifs.smb.SmbFile>>()
    try {
        targets.forEach { (source, target) ->
            val input = context.contentResolver.openInputStream(source.uri)
                ?: error("Cannot read phone file: ${source.name}")
            val sourceDigest = java.security.MessageDigest.getInstance("SHA-256")
            try {
                target.outputStream.use { output ->
                    input.use { stream ->
                        val buffer = ByteArray(256 * 1024)
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            sourceDigest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                        }
                    }
                }
            } finally {
                runCatching { input.close() }
            }
            require(target.length() == source.size || source.size <= 0L) {
                "Size verification failed for ${source.name}: expected ${source.size}, received ${target.length()}"
            }
            val remoteDigest = java.security.MessageDigest.getInstance("SHA-256")
            target.inputStream.use { stream ->
                val buffer = ByteArray(256 * 1024)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    remoteDigest.update(buffer, 0, count)
                }
            }
            require(sourceDigest.digest().contentEquals(remoteDigest.digest())) {
                "SHA-256 verification failed for ${source.name}"
            }
            completed.add(source to target)
        }
    } catch (error: Throwable) {
        completed.asReversed().forEach { (_, target) -> runCatching { target.delete() } }
        throw error
    }
    return completed.map { it.first }
}

// Read installed ROM filenames from the connected KNULLI SMB share.
private fun scanKnulliCollection(context: android.content.Context): List<InventoryGame> {
    val prefs = context.getSharedPreferences("retrobox_device", android.content.Context.MODE_PRIVATE)
    val host = prefs.getString("host", null)?.trim().orEmpty()
    val username = prefs.getString("username", "root") ?: "root"
    require(host.isNotBlank()) { "Pair your Anbernic in DEVICE before syncing." }
    val password = DeviceSecretStore(context).read("smb_password")
    require(!password.isNullOrBlank()) { "No saved SMB password. Pair again in DEVICE." }
    val props = java.util.Properties().apply {
        setProperty("jcifs.smb.client.minVersion", "SMB202")
        setProperty("jcifs.smb.client.maxVersion", "SMB210")
        setProperty("jcifs.smb.client.connTimeout", "7000")
        setProperty("jcifs.smb.client.responseTimeout", "7000")
        setProperty("jcifs.smb.client.soTimeout", "7000")
    }
    val config = jcifs.config.PropertyConfiguration(props)
    val base = jcifs.context.BaseContext(config)
    val auth = jcifs.smb.NtlmPasswordAuthenticator("", username, password)
    val smb = base.withCredentials(auth)
    val root = jcifs.smb.SmbFile("smb://$host/share/roms/", smb)
    val extensions = setOf("zip","7z","rar","iso","chd","cue","bin","nes","sfc","smc","gba","gbc","gb","nds","md","gen","sms","a26","a78","adf","d64","tap","dsk","cso","pbp","img","ccd","sub","z64","n64","v64","rom","pce","32x","gdi","cdi","wad","dol","elf","scummvm")
    val games = linkedMapOf<String, InventoryGame>()
    root.listFiles().filter { it.isDirectory }.forEach { systemDir ->
        val platform = systemDir.name.trimEnd('/')
        systemDir.listFiles().filter { it.isFile }.forEach { file ->
            val name = file.name
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext in extensions) {
                val title = name.substringBeforeLast('.').replace('_', ' ').replace('.', ' ').trim()
                if (title.isNotBlank()) games.putIfAbsent("$platform|$title".lowercase(),
                    InventoryGame(title, platform, "", "", false, false, "1"))
            }
        }
    }
    return games.values.sortedWith(compareBy<InventoryGame> { it.platforms.lowercase() }.thenBy { it.title.lowercase() })
}

private class DeviceSecretStore(private val context: android.content.Context) {
    private val alias = "retrobox_smb_secret_key"
    private val prefs = context.getSharedPreferences("retrobox_secure", android.content.Context.MODE_PRIVATE)

    private fun key(): java.security.Key {
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(alias, null)
        if (existing != null) return existing
        val generator = javax.crypto.KeyGenerator.getInstance("AES", "AndroidKeyStore")
        val spec = android.security.keystore.KeyGenParameterSpec.Builder(
            alias, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun write(name: String, value: String) {
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key())
        val packed = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(name, android.util.Base64.encodeToString(packed, android.util.Base64.NO_WRAP)).apply()
    }

    fun read(name: String): String? {
        val packed = prefs.getString(name, null) ?: return null
        val bytes = android.util.Base64.decode(packed, android.util.Base64.NO_WRAP)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key(), javax.crypto.spec.GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        return cipher.doFinal(bytes.copyOfRange(12, bytes.size)).toString(Charsets.UTF_8)
    }
}
@Composable
private fun RetroField(value: String, onValueChange: (String) -> Unit, label: String, placeholder: String) {
    OutlinedTextField(value, onValueChange, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        label = { Text(label, fontSize = 9.sp, fontFamily = FontFamily.Monospace) },
        placeholder = { Text(placeholder, color = Muted) }, singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = Muted,
            focusedTextColor = White, unfocusedTextColor = White, focusedLabelColor = Cyan, unfocusedLabelColor = Muted))
}

@Composable
private fun RetroActionButton(label: String, accent: Color, onClick: () -> Unit, enabled: Boolean = true) {
    Surface(onClick = onClick, enabled = enabled, color = if (enabled) Color(0xFF18283A) else Panel,
        shape = RoundedCornerShape(2.dp), modifier = Modifier.border(1.dp, accent.copy(alpha = if (enabled) 1f else .3f), RoundedCornerShape(2.dp))) {
        Text(label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            color = if (enabled) accent else Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun InfoPanel(title: String, body: String) {
    Column(Modifier.fillMaxWidth().background(Panel).border(1.dp, Purple.copy(alpha = .7f)).padding(14.dp)) {
        Text(title, color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(7.dp))
        Text(body, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        ScreenHeading("RETROBOX / LIBRARY SERVICES", title)
        InfoPanel(title, description)
    }
}

private val tasteTerms = listOf(
    listOf("adventure", "quest", "exploration", "role-playing", "role playing", "rpg", "metroidvania", "point-and-click", "point and click"),
    listOf("story", "narrative", "visual novel", "interactive fiction", "dialogue", "character-driven", "plot", "cinematic", "story-rich"),
    listOf("puzzle", "mystery", "detective", "investigation", "logic", "riddle", "brain teaser", "escape room", "hidden object"),
    listOf("sci-fi", "sci fi", "science fiction", "space", "cyberpunk", "futuristic", "alien", "robot", "mecha", "time travel", "post-apocalyptic", "future"),
    listOf("classic", "retro", "arcade", "8-bit", "16-bit", "coin-op", "coin op", "old-school", "old school")
)
private val tasteNames = listOf("ADVENTURE", "STORY / NARRATIVE", "PUZZLE / MYSTERY", "SCI-FI", "CLASSIC / RETRO")
private val tasteWeights = listOf(78f, 64f, 52f, 82f, 70f)


private fun rankingDescription(weights: List<Float>): String {
    val active = weights.mapIndexedNotNull { index, weight ->
        if (weight > 0.5f) index to weight else null
    }.sortedByDescending { it.second }
    if (active.isEmpty()) {
        return "All taste sliders are off, so games are ranked by catalogue rating alone. Raise a slider to make your preferences drive the order."
    }
    val names = active.take(3).map { tasteNames[it.first].replace(" / ", " and ").lowercase() }
    val preferenceText = when (names.size) {
        1 -> names[0]
        2 -> "${names[0]} and ${names[1]}"
        else -> "${names[0]}, ${names[1]} and ${names[2]}"
    }
    val total = active.sumOf { it.second.toDouble() }.toFloat()
    val strongest = active.take(3).joinToString(", ") { (index, weight) ->
        "${tasteNames[index]} ${(weight / total * 100f).toInt()}%"
    }
    val remaining = if (active.size > 3) " Other enabled preferences also contribute." else ""
    return "Ranked by how closely each game's genre, description and title match your sliders. Your strongest preferences are $strongest. Taste match drives 95% of the score; catalogue rating contributes 5% as a quality tie-breaker.$remaining"
}

private fun parseRating(raw: String): Float {
    val values = raw.split(';', '|').mapNotNull { it.trim().toFloatOrNull() }
    if (values.isEmpty()) return 0f
    // KNULLI exports ratings on a 0.0–1.0 scale; tolerate percentage-style values too.
    return (values.average().toFloat() / if (values.average() > 1.0) 100f else 1f).coerceIn(0f, 1f)
}

private fun rankRecommendations(games: List<InventoryGame>, weights: List<Float> = tasteWeights): List<Recommendation> =
    games.mapNotNull { game ->
        val title = game.title.lowercase()
        if (title == "grim fandango") return@mapNotNull null
        val genre = game.genres.lowercase()
        val desc = game.description.lowercase()
        val fits = tasteTerms.map { terms ->
            val gh = terms.count { genre.contains(it) }
            val dh = terms.count { desc.contains(it) }
            val nh = terms.count { title.contains(it) }
            var fit = if (gh > 0) .78f + minOf(.16f, .05f * (gh - 1)) else 0f
            fit = maxOf(fit, minOf(.62f, .25f * dh))
            maxOf(fit, minOf(.45f, .22f * nh))
        }.toMutableList()
        val year = game.releaseDate.take(4).toIntOrNull() ?: 0
        if (year in 1..1999) fits[4] = maxOf(fits[4], .95f)
        else if (year in 2000..2009) fits[4] = maxOf(fits[4], .58f)
        val activeWeights = weights.map { it.coerceIn(0f, 100f) }
        val total = activeWeights.sum().coerceAtLeast(1f)
        val fitScore = fits.indices.sumOf { (activeWeights[it] * fits[it]).toDouble() }.toFloat() / total
        val rating = (game.ratingScore / 100f).coerceIn(0f, 1f)
        // Taste fit is deliberately dominant; catalogue rating is only a small quality tie-breaker.
        val score = (95f * fitScore + 5f * rating).coerceIn(0f, 100f)
        if (score < 18f || fitScore < .12f) return@mapNotNull null
        val reason = fits.indices.sortedByDescending { fits[it] * activeWeights[it] }
            .filter { fits[it] * activeWeights[it] >= 8f }.take(2).joinToString(" + ") { tasteNames[it] }
            .ifBlank { "MATCHES YOUR PROFILE" }
        Recommendation(game.title, game.platforms.uppercase(), reason, "IN COLLECTION", game.description, score.toInt())
    }.sortedByDescending { it.score }

private fun parseInventoryCsv(csv: String): List<InventoryGame> {
    val rows = parseCsvRows(csv)
    if (rows.isEmpty()) return emptyList()
    val header = rows.first().map { it.trim().removePrefix("\uFEFF") }
    fun index(name: String) = header.indexOf(name)
    require(index("GameTitle") >= 0) { "Missing GameTitle column" }
    fun value(row: List<String>, column: String): String {
        val i = index(column)
        return if (i >= 0 && i < row.size) row[i].trim() else ""
    }
    return rows.drop(1).mapNotNull { row ->
        val title = value(row, "GameTitle")
        if (title.isBlank()) null else InventoryGame(title, value(row, "Platforms"), value(row, "Genres"),
            value(row, "Ratings"), value(row, "HasArtwork").equals("true", true),
            value(row, "HasVideo").equals("true", true), value(row, "EditionCount").ifBlank { "1" },
            value(row, "Descriptions"), value(row, "ReleaseDates"), parseRating(value(row, "Ratings")))
    }
}

private fun parseCsvRows(input: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var i = 0
    while (i < input.length) {
        val c = input[i]
        when {
            c == '"' && quoted && i + 1 < input.length && input[i + 1] == '"' -> { field.append('"'); i++ }
            c == '"' -> quoted = !quoted
            c == ',' && !quoted -> { row.add(field.toString()); field.setLength(0) }
            (c == '\n' || c == '\r') && !quoted -> {
                if (c == '\r' && i + 1 < input.length && input[i + 1] == '\n') i++
                row.add(field.toString()); field.setLength(0)
                if (row.any { it.isNotBlank() }) rows.add(row)
                row = mutableListOf()
            }
            else -> field.append(c)
        }
        i++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) {
        row.add(field.toString())
        if (row.any { it.isNotBlank() }) rows.add(row)
    }
    return rows
}
