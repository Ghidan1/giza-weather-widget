package com.ahmed.gizaweather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModelProvider
import com.ahmed.gizaweather.data.City
import com.ahmed.gizaweather.data.conditionKind
import com.ahmed.gizaweather.data.outfitSuggestion
import com.ahmed.gizaweather.data.weatherDescription
import com.ahmed.gizaweather.ui.AnimatedWeatherScene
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
    val city by vm.city.collectAsState()
    val palette = LocalPalette.current
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        CityPickerDialog(vm) { showPicker = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // City header + change button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    city.nameAr,
                    style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                    color = palette.text,
                )
                city.country?.let {
                    Text(it, color = palette.muted)
                }
            }
            TextButton(onClick = { showPicker = true }) {
                Text("تغيير المدينة", color = palette.accent)
            }
        }
        Spacer(Modifier.height(16.dp))

        when (val s = state) {
            is WeatherUiState.Loading -> {
                Box(Modifier.height(300.dp), contentAlignment = Alignment.Center) {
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
                val kind = conditionKind(snap.weatherCode)

                // Animated weather scene — the hero of the screen.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedWeatherScene(
                        kind = kind,
                        windSpeed = snap.windSpeed,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "العظمى ${snap.high.roundToInt()}°  •  الصغرى ${snap.low.roundToInt()}°",
                            color = palette.text,
                        )
                    }
                }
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
                    "عشان تحط الWidget على الشاشة الرئيسية: اضغط مطولاً على أي مكان فاضي في الشاشة ← Widgets ← طقس.",
                    color = LocalPalette.current.muted,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** City picker: built-in Egyptian cities + worldwide search (Open-Meteo geocoder). */
@Composable
fun CityPickerDialog(vm: WeatherViewModel, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    val query by vm.searchQuery.collectAsState()
    val results by vm.searchResults.collectAsState()
    val searching by vm.searching.collectAsState()

    Dialog(onDismissRequest = {
        vm.resetSearch()
        onDismiss()
    }) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "اختر مدينتك",
                        style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        vm.resetSearch()
                        onDismiss()
                    }) {
                        Text("✕", color = palette.muted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.onSearchQueryChange(it) },
                    placeholder = { Text("ابحث عن مدينة… (مثلاً: دبي، لندن)") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = palette.muted)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                if (searching) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                if (query.isBlank()) {
                    Text("المدن المصرية", color = palette.muted)
                    Spacer(Modifier.height(4.dp))
                }
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(results) { city ->
                        CityRow(city) {
                            vm.selectCity(it)
                            vm.resetSearch()
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CityRow(city: City, onPick: (City) -> Unit) {
    val palette = LocalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPick(city) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.LocationOn,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(city.nameAr, color = palette.text, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            city.country?.let {
                Text(it, color = palette.muted)
            }
        }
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
