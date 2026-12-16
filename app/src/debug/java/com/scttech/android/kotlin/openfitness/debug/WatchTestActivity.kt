package com.scttech.android.kotlin.openfitness.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.KeepScreenOn
import com.scttech.android.kotlin.openfitness.ui.theme.OpenFitnessTheme
import java.io.IOException

/** Debug-only check that the watch app can fetch a workout from this phone over Bluetooth. */
class WatchTestActivity : ComponentActivity() {

    private var server: WatchTestServer? = null
    private var served by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val failure = try {
            val workout = assets.open("watch_test.fit").use { it.readBytes() }
            server = WatchTestServer(workout) { runOnUiThread { served++ } }
            null
        } catch (e: IOException) {
            e.message.orEmpty()
        }
        setContent {
            OpenFitnessTheme {
                KeepScreenOn()
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(stringResource(R.string.watch_test_title), style = MaterialTheme.typography.headlineSmall)
                        if (failure == null) {
                            Text(stringResource(R.string.watch_test_instructions))
                            Text(pluralStringResource(R.plurals.watch_test_requests, served, served))
                        } else {
                            Text(stringResource(R.string.watch_test_server_failed, failure))
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        server?.close()
        super.onDestroy()
    }
}
