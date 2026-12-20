package app.myjournal2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.myjournal2.ui.JournalApp
import app.myjournal2.ui.JournalTheme

class MainActivity : ComponentActivity() {
    private val vm: JournalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // The plum bar sits behind the status bar in both themes, so keep its icons light.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent { JournalTheme { JournalApp(vm) } }
    }
}
