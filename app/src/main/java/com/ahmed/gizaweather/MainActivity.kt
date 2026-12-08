package com.ahmed.gizaweather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.ahmed.gizaweather.data.conditionKind
import com.ahmed.gizaweather.data.outfitSuggestion
import com.ahmed.gizaweather.data.weatherDescription
import com.ahmed.gizaweather.ui.GizaWeatherTheme
import com.ahmed.gizaweather.ui.LocalPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var vm: WeatherViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm = ViewModelProvider(this)[WeatherViewModel::class.java]
        // Keep the widget fresh every hour, even when the app is closed.
        RefreshWorker.schedulePeriodic(this)
        setContent {
            GizaWeatherTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = LocalPalette.current.background,
                    ) {
                        WeatherScreen(vm)
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherScreen(vm: WeatherViewModel) {
    val state by vm.state.collectAsState()
    val palette = LocalPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Text("طقس الجيزة", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium, color = palette.text)
        Text("الجيزة، مصر", color = palette.muted)
        Spacer(Modifier.height(28.dp))

        when (val s = state) {
            is WeatherUiState.Loading -> {
                Box(Modifier.height(220.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            }
            is WeatherUiState.Error -> {
                Text(
                    s.message,
                    color = palette.warn,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 32.dp),
                )
            }
            is WeatherUiState.Ready -> {
                val snap = s.snapshot
                Text(
                    "${snap.temperature.roundToInt()}°",
                    style = androidx.compose.material3.MaterialTheme.typography.displayLarge,
                    color = palette.text,
                )
                Text(
                    weatherDescription(snap.weatherCode),
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    color = palette.accent,
                )
                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Umbrella,
                        title = "فرصة المطر",
                        value = "${snap.rainChance}٪",
                    )
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Air,
                        title = "الرياح",
                        value = "${snap.windSpeed.roundToInt()} كم/س",
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Cloud,
                        title = "العظمى",
                        value = "${snap.high.roundToInt()}°",
                    )
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Cloud,
                        title = "الصغرى",
                        value = "${snap.low.roundToInt()}°",
                    )
                }
                Spacer(Modifier.height(20.dp))

                // Outfit suggestion
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.accentSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Checkroom,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("البس إيه النهاردة؟", color = palette.text, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                outfitSuggestion(snap.temperature, snap.rainChance, snap.windSpeed),
                                color = palette.text,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                val time = SimpleDateFormat("HH:mm", Locale("ar")).format(Date(snap.fetchedAt))
                Text(
                    if (s.isStale) "آخر تحديث $time — بيانات محفوظة (مفيش إنترنت)" else "آخر تحديث $time",
                    color = palette.muted,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { vm.refresh() },
            colors = ButtonDefaults.buttonColors(
                containerColor = LocalPalette.current.accent,
                contentColor = androidx.compose.ui.graphics.Color(0xFF06222F),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("حدّث الطقس")
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = LocalPalette.current.card,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Widgets,
                    contentDescription = null,
                    tint = LocalPalette.current.accent,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "عشان تحط الWidget على الشاشة الرئيسية: اضغط مطولاً على أي مكان فاضي في الشاشة ← Widgets ← طقس الجيزة.",
                    color = LocalPalette.current.muted,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun InfoCard(modifier: Modifier, icon: ImageVector, title: String, value: String) {
    val palette = LocalPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, color = palette.muted)
            Text(value, color = palette.text, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
        }
    }
}
