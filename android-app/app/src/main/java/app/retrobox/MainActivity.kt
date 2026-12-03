package app.retrobox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RetroBoxApp() }
    }
}

private enum class Section(val label: String) {
    LIBRARY("Library"), DISCOVER("Discover"), DOWNLOADS("Downloads"),
    INSTALL("Install"), WISHLIST("Wishlist")
}

@Composable
private fun RetroBoxApp() {
    var selected by remember { mutableStateOf(Section.INSTALL) }
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("RETROBOX", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                Text("Your games. Your handheld. One place.", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Section.entries.forEach { section ->
                        Button(onClick = { selected = section }) {
                            Text(section.label)
                        }
                    }
                }
                when (selected) {
                    Section.INSTALL -> InstallScreen()
                    Section.LIBRARY -> PlaceholderScreen("Game Library", "Your installed games will appear here.")
                    Section.DISCOVER -> PlaceholderScreen("Discover Games", "Search supported game sources and inspect availability.")
                    Section.DOWNLOADS -> PlaceholderScreen("Downloads", "Download queue and transfer history will appear here.")
                    Section.WISHLIST -> PlaceholderScreen("Wishlist", "Keep track of games you want to play.")
                }
            }
        }
    }
}

@Composable
private fun InstallScreen() {
    var host by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("root") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("CONNECT TO YOUR ANBERNIC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Connect the phone and RG35XX H to the same Wi-Fi network. Enable SSH in KNULLI Services, then enter the device address.")
        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Anbernic IP address") },
            placeholder = { Text("e.g. 192.168.1.42") },
            singleLine = true
        )
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("SSH username") },
            singleLine = true
        )
        Button(onClick = { /* Connection flow is implemented in the next milestone. */ }, enabled = host.isNotBlank()) {
            Text("Connect to Anbernic")
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Connection status", fontWeight = FontWeight.Bold)
                Text("Not connected")
                Text("SFTP connection and secure credential storage are the next implementation step.",
                    style = MaterialTheme.typography.bodySmall)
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
