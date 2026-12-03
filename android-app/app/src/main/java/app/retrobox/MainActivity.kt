package app.retrobox

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RetroBoxApp() }
    }
}

private enum class Section(val label: String) {
    LIBRARY("Collection"), DISCOVER("Discover"), FIND("Find"),
    DOWNLOADS("Downloads"), INSTALL("Install"), WISHLIST("Wishlist")
}

private data class Recommendation(
    val title: String,
    val platform: String,
    val reason: String,
    val ownership: String = "In current KNULLI snapshot"
)

private data class InventoryGame(
    val title: String,
    val platforms: String,
    val genres: String,
    val rating: String,
    val hasArtwork: Boolean,
    val hasVideo: Boolean,
    val editionCount: String
)

private val starterRecommendations = listOf(
    Recommendation("Blade Runner", "ScummVM", "Story-rich sci-fi detective adventure; branching investigations and a strong atmosphere."),
    Recommendation("Broken Sword: The Shadow of the Templars", "PlayStation", "A proper point-and-click mystery with memorable characters, globe-spanning locations and puzzle solving."),
    Recommendation("Chrono Trigger", "SNES", "One of the strongest narrative RPGs in the collection, built around time travel and meaningful party journeys."),
    Recommendation("EarthBound", "SNES", "An unusual, funny and heartfelt modern-world RPG with a distinctive story and characters."),
    Recommendation("Terranigma", "SNES", "An unusual action-RPG with a large-scale story about the restoration of the world."),
    Recommendation("Illusion of Gaia", "SNES", "A story-led action-RPG with historical locations, exploration and a strong sense of adventure."),
    Recommendation("Radical Dreamers", "SNES", "A text-led narrative adventure and Chrono Trigger spin-off; a good change of pace if story is the priority."),
    Recommendation("Clock Tower", "SNES", "A tense survival-horror adventure that leans on atmosphere, vulnerability and exploration."),
    Recommendation("Metal Gear", "MSX", "An early stealth-action adventure with a surprisingly involved military conspiracy premise."),
    Recommendation("Beneath a Steel Sky", "ScummVM", "A cyberpunk point-and-click adventure with a strong setting, social themes and classic puzzle design.")
)

@Composable
private fun RetroBoxApp() {
    var selected by remember { mutableStateOf(Section.DISCOVER) }
    var inventory by remember { mutableStateOf(emptyList<InventoryGame>()) }
    var importMessage by remember { mutableStateOf("Import your KNULLI_Unique_Games.csv export to load the full title list.") }
    val context = LocalContext.current
    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not open the selected file")
                val parsed = parseInventoryCsv(csv)
                require(parsed.isNotEmpty()) { "No game rows found. Select KNULLI_Unique_Games.csv." }
                inventory = parsed
                importMessage = "Imported ${parsed.size} title records from the selected CSV."
            }.onFailure { error ->
                importMessage = "Import failed: ${error.message ?: "unknown error"}"
            }
        }
    }
    val importAction = { csvPicker.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel")) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("RETROBOX", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                Text("Discover it. Get it. Play it.", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Section.entries.forEach { section ->
                        Button(onClick = { selected = section }) { Text(section.label) }
                    }
                }
                when (selected) {
                    Section.LIBRARY -> LibraryScreen(inventory, importMessage, importAction)
                    Section.DISCOVER -> DiscoverScreen()
                    Section.FIND -> FindScreen(inventory)
                    Section.DOWNLOADS -> PlaceholderScreen("Downloads", "Your download queue, source links, file checks and transfer history will appear here.")
                    Section.INSTALL -> InstallScreen()
                    Section.WISHLIST -> PlaceholderScreen("Wishlist", "Save games here. RetroBox will track whether each is installed, freely available or paid.")
                }
            }
        }
    }
}

@Composable
private fun DiscoverScreen() {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("PICKED FOR YOUR LIBRARY", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Recommendations balance game quality, your interest in strong stories and your existing collection.")
            Text("Starter set · 10 recommendations", style = MaterialTheme.typography.labelMedium)
        }
        items(starterRecommendations) { game ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(game.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(game.platform + "  ·  " + game.ownership, style = MaterialTheme.typography.labelMedium)
                    Text(game.reason, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { }) { Text("Details") }
                        Button(onClick = { }) { Text("Wishlist") }
                    }
                }
            }
        }
        item { Text("Grim Fandango is excluded from unplayed recommendations because it is already marked as played.") }
    }
}

@Composable
private fun LibraryScreen(games: List<InventoryGame>, importMessage: String, onImport: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("YOUR KNULLI COLLECTION", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Baseline export dated 1 December 2026. Import the unique-games CSV to browse and search all records.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard(if (games.isEmpty()) "2,547" else games.size.toString(), "Unique titles", Modifier.weight(1f))
            StatCard("2,991", "Edition records", Modifier.weight(1f))
            StatCard("32", "Platforms", Modifier.weight(1f))
        }
        Button(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Import KNULLI game list (CSV)") }
        Text(importMessage, style = MaterialTheme.typography.bodySmall)
        if (games.isNotEmpty()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(games) { game -> InventoryCard(game) }
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Live device sync", fontWeight = FontWeight.Bold)
                    Text("After CSV import, a live KNULLI scan will reconcile the list and refresh installed status and play history.")
                }
            }
        }
    }
}

@Composable
private fun FindScreen(games: List<InventoryGame>) {
    var query by remember { mutableStateOf("") }
    val matches = remember(query, games) {
        if (query.isBlank()) emptyList()
        else games.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.platforms.contains(query, ignoreCase = true) ||
                it.genres.contains(query, ignoreCase = true)
        }.take(100)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("FIND A GAME", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Game title, platform or genre") },
            singleLine = true
        )
        if (games.isEmpty()) {
            Text("Import KNULLI_Unique_Games.csv in Collection first. External catalogue search will be added separately.")
        } else if (query.isBlank()) {
            Text("${games.size} titles loaded. Search across title, platform and genre.")
        } else {
            Text("${matches.size} matches shown (maximum 100).")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(matches) { game -> InventoryCard(game) }
            }
        }
    }
}

@Composable
private fun InventoryCard(game: InventoryGame) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(game.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(game.platforms, style = MaterialTheme.typography.labelMedium)
            if (game.genres.isNotBlank()) Text(game.genres, style = MaterialTheme.typography.bodySmall)
            Text("Editions: ${game.editionCount} · Rating: ${game.rating.ifBlank { "Not rated" }} · Artwork: ${if (game.hasArtwork) "Yes" else "No"} · Video: ${if (game.hasVideo) "Yes" else "No"}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun InstallScreen() {
    var host by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("root") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("CONNECT TO YOUR ANBERNIC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Connect your phone and RG35XX H to the same Wi-Fi network. Enable SSH in KNULLI Services, then enter the device address.")
        OutlinedTextField(value = host, onValueChange = { host = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Anbernic IP address") }, placeholder = { Text("e.g. 192.168.1.42") }, singleLine = true)
        OutlinedTextField(value = username, onValueChange = { username = it }, modifier = Modifier.fillMaxWidth(), label = { Text("SSH username") }, singleLine = true)
        Button(onClick = { }, enabled = host.isNotBlank()) { Text("Connect to Anbernic") }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Connection status", fontWeight = FontWeight.Bold)
                Text("Not connected")
                Text("SFTP, host-key verification and secure credential storage remain to be implemented.")
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("INSTALL QUEUE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("No games queued.")
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(description)
            Text("Planned for a later milestone", style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun parseInventoryCsv(csv: String): List<InventoryGame> {
    val rows = parseCsvRows(csv)
    if (rows.isEmpty()) return emptyList()
    val header = rows.first().map { it.trim().removePrefix("\uFEFF") }
    fun index(name: String) = header.indexOf(name)
    val titleIndex = index("GameTitle")
    require(titleIndex >= 0) { "Missing GameTitle column" }
    fun value(row: List<String>, column: String): String {
        val i = index(column)
        return if (i >= 0 && i < row.size) row[i].trim() else ""
    }
    return rows.drop(1).mapNotNull { row ->
        val title = value(row, "GameTitle")
        if (title.isBlank()) null else InventoryGame(
            title = title,
            platforms = value(row, "Platforms"),
            genres = value(row, "Genres"),
            rating = value(row, "Ratings"),
            hasArtwork = value(row, "HasArtwork").equals("true", true),
            hasVideo = value(row, "HasVideo").equals("true", true),
            editionCount = value(row, "EditionCount").ifBlank { "1" }
        )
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
                row.add(field.toString())
                field.setLength(0)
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
