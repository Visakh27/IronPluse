package com.ironpulse.fitness.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ironpulse.fitness.ui.theme.IronPulseTheme

class HealthPermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IronPulseTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Fitbit Air & Health Connect",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "IronPulse requests read-only access to Health Connect so it can display your daily fitness data synced from your Fitbit Air via Google Health.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Data read on-device only:\n" +
                                "• Steps (daily & 7-day trend)\n" +
                                "• Heart rate & resting heart rate\n" +
                                "• Active & total calories burned\n" +
                                "• Sleep duration\n" +
                                "• Body weight & recent exercise sessions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "IronPulse never modifies or writes data back to Health Connect and never uploads your health data to any external server.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { finish() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Got it")
                        }
                    }
                }
            }
        }
    }
}
