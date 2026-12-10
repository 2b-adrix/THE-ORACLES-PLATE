package com.example.theoraclesplate.ui.checkout.presentation

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.theoraclesplate.model.BuyerAddressDto
import com.example.theoraclesplate.model.CartItem
import com.example.theoraclesplate.model.CheckoutQuoteDto
import com.example.theoraclesplate.model.RazorpayOrderResponse
import com.example.theoraclesplate.ui.checkout.viewmodel.CheckoutEvent
import com.example.theoraclesplate.ui.checkout.viewmodel.CheckoutState
import com.example.theoraclesplate.ui.checkout.viewmodel.CheckoutViewModel
import com.example.theoraclesplate.ui.common.PremiumBackground
import com.example.theoraclesplate.ui.components.AppButton
import com.example.theoraclesplate.ui.components.AppCard
import com.example.theoraclesplate.ui.components.CardStyle
import com.example.theoraclesplate.ui.theme.THEORACLESPLATETheme
import kotlinx.coroutines.flow.collectLatest
import org.json.JSONObject

@Composable
fun CheckoutScreen(navController: NavController, viewModel: CheckoutViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.onEvent(CheckoutEvent.CaptureCurrentLocation)
        } else {
            Toast.makeText(context, "Location permission is required for GPS pin", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(key1 = true) {
        viewModel.eventFlow.collectLatest { event ->
            when (event) {
                is CheckoutViewModel.UiEvent.OrderPlaced -> {
                    Toast.makeText(
                        context,
                        "Order ${event.order.orderNumber.ifBlank { "" }} Placed!",
                        Toast.LENGTH_SHORT
                    ).show()
                    navController.navigate("tracking/${event.order.orderId}") {
                        popUpTo("home") { inclusive = false }
                    }
                }
                is CheckoutViewModel.UiEvent.ShowError -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
                is CheckoutViewModel.UiEvent.ShowSnackbar -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    CheckoutScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        onRequestGpsPin = {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        },
        onBackClick = { navController.popBackStack() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreenContent(
    state: CheckoutState,
    onEvent: (CheckoutEvent) -> Unit,
    onRequestGpsPin: () -> Unit = {},
    onBackClick: () -> Unit
) {
    var showAddAddressDialog by remember { mutableStateOf(false) }

    state.pendingRazorpayOrder?.let { rzpOrder ->
        RazorpayWebViewDialog(
            orderResponse = rzpOrder,
            onSuccess = { rzpOrderId, rzpPaymentId, rzpSignature ->
                onEvent(CheckoutEvent.VerifyRazorpayPayment(rzpOrderId, rzpPaymentId, rzpSignature))
            },
            onFailure = { reason ->
                onEvent(CheckoutEvent.RazorpayPaymentFailed(reason))
            },
            onDismiss = {
                onEvent(CheckoutEvent.CancelRazorpayCheckout)
            }
        )
    }

    if (showAddAddressDialog) {
        AddAddressDialog(
            state = state,
            onDismiss = { showAddAddressDialog = false },
            onRequestGpsPin = onRequestGpsPin,
            onSave = { label, line, landmark, cityId ->
                onEvent(
                    CheckoutEvent.CreateAddress(
                        label = label,
                        addressLine = line,
                        landmark = landmark,
                        cityId = cityId,
                        lat = state.capturedLat,
                        lng = state.capturedLng
                    )
                )
                showAddAddressDialog = false
            }
        )
    }

    PremiumBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Checkout", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            containerColor = Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Delivery Address", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    TextButton(onClick = { showAddAddressDialog = true }) {
                        Icon(Icons.Default.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Address")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (state.addresses.isNotEmpty()) {
                    state.addresses.forEach { addr ->
                        val isSelected = state.selectedAddress?.id == addr.id
                        AppCard(
                            style = CardStyle.Glass,
                            onClick = { onEvent(CheckoutEvent.SelectAddress(addr)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${addr.label}${if (addr.cityName.isNotBlank()) " • ${addr.cityName}" else ""}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = addr.addressLine,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onEvent(CheckoutEvent.SelectAddress(addr)) },
                                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = state.addressLine,
                    onValueChange = { onEvent(CheckoutEvent.AddressChanged(it)) },
                    label = { Text("Delivery Address Line") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = state.note,
                    onValueChange = { onEvent(CheckoutEvent.NoteChanged(it)) },
                    label = { Text("Delivery Instructions (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color.White.copy(alpha = 0.05f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text("Payment Method", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))

                PaymentOption(
                    title = "Cash on Delivery (COD)",
                    subtitle = "Pay cash to delivery partner upon order arrival",
                    selected = state.paymentMethod == "COD",
                    enabled = true,
                    onClick = { onEvent(CheckoutEvent.PaymentMethodChanged("COD")) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                val onlineEnabled = state.paymentConfig.onlinePaymentsEnabled
                PaymentOption(
                    title = "Online via Razorpay (UPI / Cards / NetBanking)",
                    subtitle = if (onlineEnabled) {
                        "Verified online checkout (${state.paymentConfig.mode} mode)"
                    } else {
                        "Unavailable — configure Razorpay merchant credentials on backend (${state.paymentConfig.mode})"
                    },
                    selected = state.paymentMethod == "RAZORPAY",
                    enabled = onlineEnabled,
                    onClick = { onEvent(CheckoutEvent.PaymentMethodChanged("RAZORPAY")) }
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (state.restaurantName.isNotBlank()) "Order Summary • ${state.restaurantName}" else "Order Summary",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))

                AppCard(
                    style = CardStyle.Glass,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        state.cartItems.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${item.quantity} x ${item.name}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                                Text("₹${String.format("%.2f", item.price * item.quantity)}", fontWeight = FontWeight.SemiBold, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        )

                        val quote = state.quote
                        if (quote != null) {
                            SummaryRow("Item Subtotal", quote.itemSubtotal)
                            SummaryRow("Taxes & GST", quote.taxAmount)
                            SummaryRow("Delivery Fee", quote.deliveryFee)
                            if (quote.discountAmount > 0) {
                                SummaryRow("Discount", -quote.discountAmount)
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("₹${String.format("%.2f", state.totalAmount)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (!state.error.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = state.error, color = Color(0xFFFF6B6B), style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(32.dp))

                AppButton(
                    text = if (state.paymentMethod == "RAZORPAY") {
                        "Pay ₹${String.format("%.2f", state.totalAmount)} Online"
                    } else {
                        "Place Order (₹${String.format("%.2f", state.totalAmount)})"
                    },
                    onClick = { onEvent(CheckoutEvent.PlaceOrder) },
                    isLoading = state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(36.dp))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RazorpayWebViewDialog(
    orderResponse: RazorpayOrderResponse,
    onSuccess: (String, String, String) -> Unit,
    onFailure: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val keyId = orderResponse.keyId.orEmpty()
    val checkoutHtml = remember(orderResponse.gatewayOrderId) {
        val optionsJson = JSONObject().apply {
            put("key", keyId)
            put("amount", orderResponse.amountPaise)
            put("currency", orderResponse.currency)
            put("name", "The Oracle's Plate")
            put("description", "Food Delivery Order")
            put("order_id", orderResponse.gatewayOrderId)
        }.toString()
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
        </head>
        <body style="background:#14213D;color:white;font-family:sans-serif;text-align:center;padding-top:40px;">
          <p>Opening Razorpay Checkout...</p>
          <script>
            (function() {
              var opts = $optionsJson;
              opts.handler = function(response) {
                AndroidBridge.onPaymentSuccess(
                  response.razorpay_order_id || "",
                  response.razorpay_payment_id || "",
                  response.razorpay_signature || ""
                );
              };
              opts.modal = {
                ondismiss: function() {
                  AndroidBridge.onPaymentCancelled();
                }
              };
              try {
                var rzp = new Razorpay(opts);
                rzp.on('payment.failed', function(resp) {
                  var msg = (resp && resp.error && resp.error.description) ? resp.error.description : "Payment failed";
                  AndroidBridge.onPaymentError(msg);
                });
                rzp.open();
              } catch (e) {
                AndroidBridge.onPaymentError("Failed to initialize Razorpay gateway: " + e.message);
              }
            })();
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF14213D)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Razorpay Checkout", color = Color.White, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color(0xFFFF6B6B))
                    }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString() ?: return false
                                    if (url.startsWith("http://") || url.startsWith("https://")) {
                                        return false
                                    }
                                    return try {
                                        val intent = if (url.startsWith("intent://")) {
                                            Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                                        } else {
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        }
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                        true
                                    } catch (_: ActivityNotFoundException) {
                                        post { onFailure("No UPI or payment app installed to handle this request.") }
                                        true
                                    } catch (_: Exception) {
                                        post { onFailure("Unable to open external payment app.") }
                                        true
                                    }
                                }
                            }
                            webChromeClient = WebChromeClient()
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onPaymentSuccess(orderId: String, paymentId: String, signature: String) {
                                        post { onSuccess(orderId, paymentId, signature) }
                                    }

                                    @JavascriptInterface
                                    fun onPaymentError(message: String) {
                                        post { onFailure(message) }
                                    }

                                    @JavascriptInterface
                                    fun onPaymentCancelled() {
                                        post { onDismiss() }
                                    }
                                },
                                "AndroidBridge"
                            )
                            loadDataWithBaseURL("https://checkout.razorpay.com", checkoutHtml, "text/html", "UTF-8", null)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, amount: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
        Text("₹${String.format("%.2f", amount)}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
    }
}

@Composable
private fun AddAddressDialog(
    state: CheckoutState,
    onDismiss: () -> Unit,
    onRequestGpsPin: () -> Unit,
    onSave: (String, String, String?, String) -> Unit
) {
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var label by remember { mutableStateOf("Home") }
    var addressLine by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var selectedCityId by remember { mutableStateOf(state.cities.firstOrNull()?.id.orEmpty()) }

    AlertDialog(
        onDismissRequest = {
            keyboardController?.hide()
            focusManager.clearFocus()
            onDismiss()
        },
        title = { Text("Add Delivery Address") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (Home / Work)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = addressLine,
                    onValueChange = { addressLine = it },
                    label = { Text("Full Street Address") }
                )
                OutlinedTextField(
                    value = landmark,
                    onValueChange = { landmark = it },
                    label = { Text("Landmark (Optional)") },
                    singleLine = true
                )
                OutlinedButton(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onRequestGpsPin()
                    },
                    enabled = !state.isCapturingLocation,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            state.isCapturingLocation -> "Capturing GPS..."
                            state.capturedLat != null && state.capturedLng != null ->
                                "GPS: ${String.format("%.4f", state.capturedLat)}, ${String.format("%.4f", state.capturedLng)}"
                            else -> "Use Current GPS Pin"
                        },
                        fontSize = 12.sp
                    )
                }
                if (state.cities.isNotEmpty()) {
                    Text("City", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.cities.forEach { city ->
                            FilterChip(
                                selected = selectedCityId == city.id,
                                onClick = { selectedCityId = city.id },
                                label = { Text(city.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = addressLine.isNotBlank() && selectedCityId.isNotBlank(),
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onSave(label, addressLine, landmark.ifBlank { null }, selectedCityId)
                }
            ) {
                Text("Save", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onDismiss()
                }
            ) {
                Text("Cancel", color = Color.White)
            }
        },
        containerColor = Color(0xFF1A1A2E),
        titleContentColor = Color.White,
        textContentColor = Color.White
    )
}

@Composable
fun PaymentOption(
    title: String,
    subtitle: String = "",
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    AppCard(
        style = CardStyle.Glass,
        onClick = { if (enabled) onClick() },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = when {
                        !enabled -> Color.White.copy(alpha = 0.4f)
                        selected -> MaterialTheme.colorScheme.primary
                        else -> Color.White
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = if (enabled) 0.65f else 0.45f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            RadioButton(
                selected = selected,
                enabled = enabled,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = Color.White.copy(alpha = 0.5f),
                    disabledUnselectedColor = Color.White.copy(alpha = 0.25f)
                )
            )
        }
    }
}

@Preview
@Composable
fun CheckoutScreenPreview() {
    THEORACLESPLATETheme {
        CheckoutScreenContent(
            state = CheckoutState(
                restaurantName = "Oracle Kitchen",
                addresses = listOf(BuyerAddressDto(id = "1", cityName = "Udaipur", label = "Home", addressLine = "123 Lake Road")),
                addressLine = "123 Lake Road",
                cartItems = listOf(
                    CartItem(id = "1", name = "Golden Pizza", price = 250.0, quantity = 1),
                    CartItem(id = "2", name = "Masala Soda", price = 50.0, quantity = 2)
                ),
                quote = CheckoutQuoteDto(itemSubtotal = 350.0, taxAmount = 17.5, deliveryFee = 25.0, totalAmount = 392.5),
                totalAmount = 392.5,
                isLoading = false
            ),
            onEvent = {},
            onBackClick = {}
        )
    }
}
