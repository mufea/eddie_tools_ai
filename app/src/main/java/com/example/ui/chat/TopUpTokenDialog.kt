package com.example.ui.chat

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChatRepository.TopUpPackage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TopUpTokenDialog(
    uiState: ChatUiState,
    onDismiss: () -> Unit,
    onRefreshPackages: () -> Unit,
    onTopUpSuccess: (TopUpPackage, String) -> Unit,
    onRequireAuth: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()

    val packages = uiState.topUpPackages.ifEmpty { defaultTopUpPackages }
    var selectedPackageId by remember(packages) {
        mutableStateOf(
            packages.firstOrNull { it.badge.equals("POPULAR", ignoreCase = true) }?.id
                ?: packages.firstOrNull()?.id.orEmpty()
        )
    }
    val selectedPackage = packages.firstOrNull { it.id == selectedPackageId } ?: packages.first()

    var selectedPaymentMethod by remember { mutableStateOf("PayPal") }
    var isSimulating by remember { mutableStateOf(false) }
    var simulationLog by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = { if (!isSimulating) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(2.dp, Color(0xFFFFB100).copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFFFB100).copy(alpha = 0.2f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB100),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.topUpTokenTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.sandboxCheckoutSubtitleFormat.replace("{count}", packages.size.toString()),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFB100),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefreshPackages,
                            enabled = !isSimulating && !uiState.isLoadingTopUpPackages,
                            modifier = Modifier.testTag("topup_refresh_packages_button")
                        ) {
                            if (uiState.isLoadingTopUpPackages) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = strings.refreshPackagesDesc
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            enabled = !isSimulating,
                            modifier = Modifier.testTag("topup_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = strings.close)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Current Balance Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.currentTokenBalance,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = uiState.currentUserProfile?.email ?: strings.notSignedInGuest,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.currentUserProfile != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${uiState.getFormattedTokens()} ${strings.tokensUnit}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFFFFB100)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Step 1: Select 5 Proxy Packages
                FlowStepHeader(stepNumber = 1, title = strings.selectTopUpPackage)
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    packages.forEach { pkg ->
                        TopUpPackageCard(
                            pkg = pkg,
                            strings = strings,
                            isSelected = pkg.id == selectedPackage.id,
                            onSelect = { if (!isSimulating) selectedPackageId = pkg.id }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Step 2: Payment Method Selection
                FlowStepHeader(stepNumber = 2, title = strings.paymentMethodTitle)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentOptionButton(
                        name = "PayPal",
                        label = "PayPal",
                        isSelected = selectedPaymentMethod == "PayPal",
                        onClick = { if (!isSimulating) selectedPaymentMethod = "PayPal" },
                        modifier = Modifier.weight(1f)
                    )
                    PaymentOptionButton(
                        name = "Credit Card",
                        label = strings.paymentCardDebit,
                        isSelected = selectedPaymentMethod == "Credit Card",
                        onClick = { if (!isSimulating) selectedPaymentMethod = "Credit Card" },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentOptionButton(
                        name = "Google Pay",
                        label = "Google Pay",
                        isSelected = selectedPaymentMethod == "Google Pay",
                        onClick = { if (!isSimulating) selectedPaymentMethod = "Google Pay" },
                        modifier = Modifier.weight(1f)
                    )
                    PaymentOptionButton(
                        name = "Apple Pay",
                        label = "Apple Pay",
                        isSelected = selectedPaymentMethod == "Apple Pay",
                        onClick = { if (!isSimulating) selectedPaymentMethod = "Apple Pay" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Step 3: Sandbox Console & Mandatory Auth Check
                FlowStepHeader(stepNumber = 3, title = strings.sandboxCheckoutConsoleTitle)
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.tokenTopUpConsoleHeader,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isSimulating) Color.Green else Color.Gray)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val selectedPkgLocalizedName = localizedPackageName(selectedPackage, strings)
                        val selectedPaymentLabel = if (selectedPaymentMethod == "Credit Card") {
                            strings.paymentCardDebit
                        } else {
                            selectedPaymentMethod
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(115.dp)
                                .background(Color.Black, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = if (uiState.currentUserProfile == null) {
                                    strings.topUpAuthRequiredMsg
                                } else if (simulationLog.isEmpty()) {
                                    strings.topUpConsoleReadyFormat
                                        .replace("{name}", selectedPkgLocalizedName)
                                        .replace("{tokens}", selectedPackage.tokens.toString())
                                        .replace("{unit}", strings.tokensUnit)
                                } else {
                                    simulationLog
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = if (uiState.currentUserProfile == null) Color(0xFFFF5252) else Color(0xFF00FFCC),
                                lineHeight = 16.sp,
                                fontStyle = FontStyle.Italic
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (uiState.currentUserProfile == null) {
                            Button(
                                onClick = onRequireAuth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("topup_signin_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text(
                                    text = strings.signInToTopUp,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        } else if (!isSimulating) {
                            Button(
                                onClick = {
                                    isSimulating = true
                                    coroutineScope.launch {
                                        simulationLog = strings.topUpLogInitiatingFormat
                                            .replace("{name}", selectedPkgLocalizedName)
                                            .replace("{tokens}", selectedPackage.tokens.toString())
                                            .replace("{unit}", strings.tokensUnit) +
                                            "\n${strings.topUpLogConnecting}"
                                        delay(900)
                                        simulationLog += "\n" + strings.topUpLogSubmittingFormat
                                            .replace("{id}", selectedPackage.id)
                                            .replace("{method}", selectedPaymentLabel)
                                        delay(1000)
                                        simulationLog += "\n${strings.topUpLogVerified}"
                                        delay(900)
                                        simulationLog += "\n" + strings.topUpLogSettledFormat
                                            .replace("{tokens}", selectedPackage.tokens.toString())
                                            .replace("{unit}", strings.tokensUnit)
                                            .replace("{email}", uiState.currentUserProfile.email)
                                        delay(700)
                                        onTopUpSuccess(selectedPackage, selectedPaymentMethod)
                                        isSimulating = false
                                        Toast.makeText(
                                            context,
                                            strings.topUpSuccessToastFormat
                                                .replace("{tokens}", selectedPackage.tokens.toString())
                                                .replace("{unit}", strings.tokensUnit),
                                            Toast.LENGTH_LONG
                                        ).show()
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("topup_simulate_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB100)),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text(
                                    text = strings.simulateTopUpFormat
                                        .replace("{tokens}", selectedPackage.tokens.toString())
                                        .replace("{unit}", strings.tokensUnit.uppercase(Locale.getDefault()))
                                        .replace("{price}", selectedPackage.price),
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Button(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(strings.topUpProcessingLabel)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.topUpSandboxFooter,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopUpPackageCard(
    pkg: TopUpPackage,
    strings: AppStrings,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val displayName = localizedPackageName(pkg, strings)
    val displayDescription = localizedPackageDescription(pkg, strings)
    val displayBadge = pkg.badge?.takeIf { it.isNotBlank() }?.let { localizedPackageBadge(it, strings) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topup_package_${pkg.id}")
            .clickable { onSelect() },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFFFFB100) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFFFB100).copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    RadioButton(selected = isSelected, onClick = onSelect)
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "+${pkg.tokens} ${strings.tokensUnit}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFD48200)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (displayBadge != null) {
                        Surface(
                            color = Color(0xFFFFB100),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Text(
                                text = displayBadge,
                                color = Color.Black,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = pkg.price,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (displayDescription.isNotBlank()) {
                Text(
                    text = displayDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 42.dp, top = 4.dp)
                )
            }
        }
    }
}

private fun localizedPackageName(pkg: TopUpPackage, strings: AppStrings): String {
    val idLower = pkg.id.trim().lowercase(Locale.ROOT)
    val nameLower = pkg.name.trim().lowercase(Locale.ROOT)
    return when {
        idLower == "pack_1" || nameLower.contains("starter") -> strings.packStarterName
        idLower == "pack_2" || nameLower.contains("plus") -> strings.packPlusName
        idLower == "pack_3" || nameLower.contains("pro") -> strings.packProName
        idLower == "pack_4" || nameLower.contains("ultra") -> strings.packUltraName
        idLower == "pack_5" || nameLower.contains("enterprise") -> strings.packEnterpriseName
        else -> pkg.name
    }
}

private fun localizedPackageDescription(pkg: TopUpPackage, strings: AppStrings): String {
    if (pkg.description.isBlank()) return ""
    val idLower = pkg.id.trim().lowercase(Locale.ROOT)
    val nameLower = pkg.name.trim().lowercase(Locale.ROOT)
    return when {
        idLower == "pack_1" || nameLower.contains("starter") -> strings.packStarterDesc
        idLower == "pack_2" || nameLower.contains("plus") -> strings.packPlusDesc
        idLower == "pack_3" || nameLower.contains("pro") -> strings.packProDesc
        idLower == "pack_4" || nameLower.contains("ultra") -> strings.packUltraDesc
        idLower == "pack_5" || nameLower.contains("enterprise") -> strings.packEnterpriseDesc
        else -> pkg.description
    }
}

private fun localizedPackageBadge(badge: String, strings: AppStrings): String {
    return when (badge.trim().lowercase(Locale.ROOT).replace("_", " ")) {
        "popular" -> strings.badgePopular
        "best value" -> strings.badgeBestValue
        "max saver" -> strings.badgeMaxSaver
        else -> badge
    }
}
