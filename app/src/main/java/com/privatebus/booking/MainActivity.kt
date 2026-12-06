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
    var totalSeats by remember { mutableStateOf(prefs.getInt("totalSeats", 100)) }
    var seatFare by remember { mutableStateOf(prefs.getInt("fare", 500)) }
    var ownerUpiId by remember { mutableStateOf(prefs.getString("upiId", "yourname@upi") ?: "yourname@upi") }
    var masterPin by remember { mutableStateOf(prefs.getString("masterPin", "1234") ?: "1234") }

    val bookings = remember {
        mutableStateMapOf<Int, Booking>().apply {
            val raw = prefs.getString("bookings", "{}") ?: "{}"
            val json = JSONObject(raw)
            json.keys().forEach { key ->
                val obj = json.getJSONObject(key)
                val seat = key.toInt()
                put(
                    seat,
                    Booking(
                        seatNo = seat,
                        ticketId = obj.getString("ticketId"),
                        name = obj.getString("name"),
                        phone = obj.getString("phone"),
                        fare = obj.getInt("fare"),
                        payMode = obj.optString("payMode", "UPI")
                    )
                )
            }
        }
    }

    fun persist() {
        val json = JSONObject()
        bookings.forEach { (seat, b) ->
            val obj = JSONObject()
            obj.put("ticketId", b.ticketId)
            obj.put("name", b.name)
            obj.put("phone", b.phone)
            obj.put("fare", b.fare)
            obj.put("payMode", b.payMode)
            json.put(seat.toString(), obj)
        }
        prefs.edit()
            .putString("busName", busName)
            .putString("route", route)
            .putInt("totalSeats", totalSeats)
            .putInt("fare", seatFare)
            .putString("upiId", ownerUpiId)
            .putString("masterPin", masterPin)
            .putString("bookings", json.toString())
            .apply()
    }

    fun launchUpiPayment(amount: Int, seatsLabel: String) {
        val uri = Uri.parse("upi://pay").buildUpon()
            .appendQueryParameter("pa", ownerUpiId)
            .appendQueryParameter("pn", busName)
            .appendQueryParameter("tn", "Bus Seats $seatsLabel")
            .appendQueryParameter("am", amount.toString())
            .appendQueryParameter("cu", "INR")
            .build()
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { context.startActivity(Intent.createChooser(intent, "Pay with UPI")) }
    }

    val selectedSeats = remember { mutableStateListOf<Int>() }
    var isMasterMode by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(0) }
    var showBookingDialog by remember { mutableStateOf(false) }
    var activeTicketSeat by remember { mutableStateOf<Int?>(null) }

    val activeBookings = bookings.filterKeys { it <= totalSeats }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isMasterMode) Color(0xFF0F172A) else Color(0xFF4F46E5))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isMasterMode) "$busName (Official)" else busName,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("$route • $totalSeats Seats • ₹$seatFare", color = Color(0xFFE0E7FF), fontSize = 11.sp)
                    }
                    TextButton(onClick = {
                        if (isMasterMode) isMasterMode = false else showPinDialog = true
                    }) {
                        Text(
                            if (isMasterMode) "Passenger Mode" else "Official App",
                            color = Color(0xFFFBBF24),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatChip("Available", "${(totalSeats - activeBookings.size).coerceAtLeast(0)}")
                    StatChip("Booked", "${activeBookings.size}")
                    StatChip("Collection", "₹${activeBookings.values.sumOf { it.fare }}")
                }
            }
        },
        bottomBar = {
            if (!isMasterMode && activeTab == 0 && selectedSeats.isNotEmpty()) {
                Surface(shadowElevation = 8.dp, color = Color.White) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Seats: ${selectedSeats.sorted().joinToString(", ")}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Total: ₹${selectedSeats.size * seatFare}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF4F46E5)
                            )
                        }
                        Button(onClick = { showBookingDialog = true }) {
                            Text("Book Now")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (!isMasterMode) {
                // PASSENGER MODE
                val totalRows = ceil(totalSeats / 4.0).toInt()
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((0 until totalRows).toList()) { rowIndex ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(rowIndex * 4 + 1, rowIndex * 4 + 2).forEach { seatNo ->
                                if (seatNo <= totalSeats) {
                                    SeatBox(seatNo, bookings[seatNo], selectedSeats.contains(seatNo), seatFare, Modifier.weight(1f)) {
                                        if (!bookings.containsKey(seatNo)) {
                                            if (selectedSeats.contains(seatNo)) selectedSeats.remove(seatNo)
                                            else selectedSeats.add(seatNo)
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            Text("${rowIndex + 1}", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.width(20.dp))
                            listOf(rowIndex * 4 + 3, rowIndex * 4 + 4).forEach { seatNo ->
                                if (seatNo <= totalSeats) {
                                    SeatBox(seatNo, bookings[seatNo], selectedSeats.contains(seatNo), seatFare, Modifier.weight(1f)) {
                                        if (!bookings.containsKey(seatNo)) {
                                            if (selectedSeats.contains(seatNo)) selectedSeats.remove(seatNo)
                                            else selectedSeats.add(seatNo)
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                // MASTER APP MODE
                TabRow(selectedTabIndex = activeTab) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Passenger Data (${activeBookings.size})") })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Customize Bus") })
                }

                if (activeTab == 0) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activeBookings.values.sortedBy { it.seatNo }) { b ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { activeTicketSeat = b.seatNo },
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Seat #${b.seatNo} • ${b.name}", fontWeight = FontWeight.Bold)
                                        Text("Phone: ${b.phone} • ${b.ticketId}", fontSize = 12.sp, color = Color.Gray)
                                    }
                                    Text("₹${b.fare}", fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                                }
                            }
                        }
                    }
                } else {
                    var editSeats by remember { mutableStateOf(totalSeats.toString()) }
                    var editFare by remember { mutableStateOf(seatFare.toString()) }
                    var editName by remember { mutableStateOf(busName) }
                    var editRoute by remember { mutableStateOf(route) }
                    var editUpi by remember { mutableStateOf(ownerUpiId) }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Bus Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = editRoute, onValueChange = { editRoute = it }, label = { Text("Route") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = editSeats, onValueChange = { editSeats = it }, label = { Text("Total Seats (4-120)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = editFare, onValueChange = { editFare = it }, label = { Text("Seat Fare (₹)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = editUpi, onValueChange = { editUpi = it }, label = { Text("Owner UPI ID") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                busName = editName.ifBlank { busName }
                                route = editRoute.ifBlank { route }
                                totalSeats = (editSeats.toIntOrNull() ?: 100).coerceIn(4, 120)
                                seatFare = (editFare.toIntOrNull() ?: 500).coerceAtLeast(1)
                                ownerUpiId = editUpi.trim()
                                persist()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Official Changes")
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Official App PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Default PIN: 1234", fontSize = 12.sp, color = Color.Gray)
                    OutlinedTextField(value = pinInput, onValueChange = { pinInput = it }, label = { Text("Enter PIN") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput == masterPin) {
                        isMasterMode = true
                        activeTab = 0
                        showPinDialog = false
                    }
                }) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBookingDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        val totalAmount = selectedSeats.size * seatFare
        val seatsLabel = selectedSeats.sorted().joinToString(", ")

        AlertDialog(
            onDismissRequest = { showBookingDialog = false },
            title = { Text("Passenger & UPI Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Seats: $seatsLabel (₹$totalAmount)")
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Passenger Name") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") })
                    OutlinedButton(
                        onClick = { launchUpiPayment(totalAmount, seatsLabel) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pay ₹$totalAmount via UPI App")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        selectedSeats.forEach { seat ->
                            val ticketId = "BUS-" + UUID.randomUUID().toString().take(5).uppercase()
                            bookings[seat] = Booking(seat, ticketId, name.trim(), phone.trim(), seatFare, "UPI")
                        }
                        selectedSeats.clear()
                        persist()
                        showBookingDialog = false
                    }
                }) {
                    Text("Confirm Ticket")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookingDialog = false }) { Text("Cancel") }
            }
        )
    }

    activeTicketSeat?.let { seat ->
        val b = bookings[seat]
        if (b != null) {
            AlertDialog(
                onDismissRequest = { activeTicketSeat = null },
                title = { Text("Passenger Ticket") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Ticket ID: ${b.ticketId}")
                        Text("Seat No: #${b.seatNo}")
                        Text("Passenger: ${b.name}")
                        Text("Phone: ${b.phone}")
                        Text("Payment: ${b.payMode}")
                        Text("Fare: ₹${b.fare}")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeTicketSeat = null }) { Text("Close") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        bookings.remove(seat)
                        persist()
                        activeTicketSeat = null
                    }) { Text("Cancel Seat", color = Color.Red) }
                }
            )
        }
    }
}

@Composable
fun StatChip(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.15f))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        Text(label, color = Color(0xFFE0E7FF), fontSize = 10.sp)
    }
}

@Composable
fun SeatBox(
    seatNo: Int,
    booking: Booking?,
    isSelected: Boolean,
    fare: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = when {
        booking != null -> Color(0xFFFFE4E6)
        isSelected -> Color(0xFF4F46E5)
        else -> Color(0xFFECFDF5)
    }
    val borderColor = when {
        booking != null -> Color(0xFFFDA4AF)
        isSelected -> Color(0xFF4338CA)
        else -> Color(0xFF10B981)
    }
    val textColor = when {
        booking != null -> Color(0xFF9F1239)
        isSelected -> Color.White
        else -> Color(0xFF065F46)
    }

    Column(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("$seatNo", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textColor)
        Text(
            if (booking != null) "Booked" else "₹$fare",
            fontSize = 9.sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
