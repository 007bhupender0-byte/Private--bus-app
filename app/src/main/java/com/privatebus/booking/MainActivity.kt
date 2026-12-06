package com.privatebus.booking

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.util.UUID
import kotlin.math.ceil

data class Booking(
    val seatNo: Int,
    val ticketId: String,
    val name: String,
    val phone: String,
    val fare: Int,
    val payMode: String = "UPI"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF4F46E5),
                    background = Color(0xFFF8FAFC)
                )
            ) {
                BusBookingApp()
            }
        }
    }
}

@Composable
fun BusBookingApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bus_booking_prefs", Context.MODE_PRIVATE) }

    var busName by remember { mutableStateOf(prefs.getString("busName", "My Private Bus") ?: "My Private Bus") }
    var route by remember { mutableStateOf(prefs.getString("route", "Main Stand -> City Center") ?: "Main Stand -> City Center") }
    var totalSeats by remember { mutableStateOf(prefs.
                                                
