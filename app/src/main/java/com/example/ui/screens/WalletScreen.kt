package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.UiState
import com.example.data.WalletAccount
import com.example.data.WalletTransaction
import com.example.data.WalletTxStatus
import com.example.data.WalletTxType
import com.example.data.formatInr
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoEmptyState
import com.example.ui.components.PsychoOutlinedButton
import com.example.ui.components.PsychoPrimaryButton
import com.example.ui.components.PsychoSectionHeader
import com.example.ui.components.PsychoStatBox
import com.example.ui.components.PsychoTextField
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.VoidBlack

@Composable
fun WalletScreen(
    walletState: UiState<WalletAccount?>,
    transactionsState: UiState<List<WalletTransaction>>,
    onSubmitWalletRequest: (WalletTxType, Long, String, String) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val wallet = (walletState as? UiState.Success)?.data
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    var activeDialogType by remember { mutableStateOf<WalletTxType?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                }
                Column {
                    Text("WALLET", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                    Text("Server-verified INR balance, UPI requests & reward ledger.", style = MaterialTheme.typography.bodySmall, color = SilverText)
                }
            }
        }

        // Balance Hero Card
        item {
            PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AVAILABLE BALANCE", style = MaterialTheme.typography.labelMedium, color = SilverText)
                    PsychoBadge(text = "READ-ONLY CLIENT", inverted = true)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatInr(wallet?.balancePaise ?: 0L),
                    style = MaterialTheme.typography.displayLarge,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PsychoStatBox("Deposited", formatInr(wallet?.totalDepositedPaise ?: 0L), Modifier.weight(1f))
                    PsychoStatBox("Rewards", formatInr(wallet?.totalRewardsPaise ?: 0L), Modifier.weight(1f))
                    PsychoStatBox("Withdrawn", formatInr(wallet?.totalWithdrawnPaise ?: 0L), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PsychoPrimaryButton(
                        text = "Add Money",
                        icon = Icons.Outlined.Add,
                        onClick = { activeDialogType = WalletTxType.DEPOSIT_REQUEST },
                        modifier = Modifier.weight(1f),
                        testTag = "wallet_add_money_button"
                    )
                    PsychoOutlinedButton(
                        text = "Withdraw",
                        icon = Icons.Outlined.ArrowUpward,
                        onClick = { activeDialogType = WalletTxType.WITHDRAW_REQUEST },
                        modifier = Modifier.weight(1f),
                        testTag = "wallet_withdraw_button"
                    )
                }
            }
        }

        // Security Guarantee Notice
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VoidBlack, RoundedCornerShape(6.dp))
                    .border(1.dp, CrispBorder, RoundedCornerShape(6.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                Text(
                    text = "Zero-trust protection: clients can only submit PENDING UPI requests. Wallet balances can only be modified after server/admin verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverText
                )
            }
        }

        item { PsychoSectionHeader(title = "Transaction History") }
        if (transactions.isEmpty()) {
            item {
                PsychoEmptyState(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "No Transactions Yet",
                    subtitle = "UPI deposits, withdrawals, and tournament prize payouts will appear here."
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                val isCredit = tx.typeEnum == WalletTxType.DEPOSIT_REQUEST || tx.typeEnum == WalletTxType.TOURNAMENT_REWARD
                PsychoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isCredit) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(tx.typeEnum.label.uppercase(), style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                if (tx.upiId.isNotBlank()) {
                                    Text("UPI: ${tx.upiId}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                }
                                if (tx.referenceId.isNotBlank()) {
                                    Text("UTR: ${tx.referenceId}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                }
                                if (tx.note.isNotBlank()) {
                                    Text(tx.note, style = MaterialTheme.typography.bodySmall, color = SilverText)
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${if (isCredit) "+" else "-"}${formatInr(tx.amountPaise)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            PsychoBadge(
                                text = tx.statusEnum.label,
                                inverted = tx.statusEnum == WalletTxStatus.APPROVED
                            )
                        }
                    }
                }
            }
        }
    }

    val dialogType = activeDialogType
    if (dialogType != null) {
        var amountText by remember { mutableStateOf("") }
        var upiId by remember { mutableStateOf("") }
        var refId by remember { mutableStateOf("") }
        val isDeposit = dialogType == WalletTxType.DEPOSIT_REQUEST

        AlertDialog(
            onDismissRequest = { activeDialogType = null },
            containerColor = ObsidianCard,
            titleContentColor = PureWhite,
            title = {
                Text(
                    text = if (isDeposit) "ADD MONEY (UPI)" else "WITHDRAW TO UPI",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isDeposit) {
                            "Complete your UPI transfer, then submit the UTR reference below for verification."
                        } else {
                            "Enter your verified UPI ID to request a payout from your available balance."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverText
                    )
                    PsychoTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = "Amount (INR)",
                        placeholder = "e.g. 500",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    PsychoTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = if (isDeposit) "Your Sender UPI ID" else "Destination UPI ID",
                        placeholder = "name@upi"
                    )
                    if (isDeposit) {
                        PsychoTextField(
                            value = refId,
                            onValueChange = { refId = it },
                            label = "UPI Reference / UTR Number",
                            placeholder = "12-digit UTR"
                        )
                    }
                }
            },
            confirmButton = {
                PsychoPrimaryButton(
                    text = "Submit Request",
                    onClick = {
                        val rupees = amountText.toLongOrNull() ?: 0L
                        onSubmitWalletRequest(dialogType, rupees, upiId, refId)
                        activeDialogType = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { activeDialogType = null }) {
                    Text("CANCEL", color = SilverText)
                }
            }
        )
    }
}
