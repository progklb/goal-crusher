package app.myjournal2

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import app.myjournal2.data.Dates
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.myjournal2.ui.JournalApp
import app.myjournal2.ui.JournalTheme

class MainActivity : ComponentActivity() {
    private val vm: JournalViewModel by viewModels()
    private var openLetters by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Debug builds only: `adb shell am start -n app.myjournal2/.MainActivity --es today 2027-12-31`
        // pretends it's that day (until the app restarts), to test sealed letters and year ends.
        if (BuildConfig.DEBUG) intent.getStringExtra("today")?.let { Dates.debugToday = java.time.LocalDate.parse(it) }
        if (intent.getBooleanExtra(OPEN_LETTERS, false)) openLetters++
        // The plum bar sits behind the status bar in both themes, so keep its icons light.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent { JournalTheme { JournalApp(vm, openLetters) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(OPEN_LETTERS, false)) openLetters++
    }

    companion object { const val OPEN_LETTERS = "openLetters" }
}
