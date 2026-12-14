package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.engine.BdPaymentMethod
import com.example.core.i18n.AppLabels
import com.example.core.i18n.txt
import com.example.core.network.GatewayAndAdClients
import com.example.data.local.*
import com.example.ui.components.EarnVerseSubTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FourWalletStrip
import com.example.ui.components.GlassStatCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// =====================================================================
// SECTION 11: REFERRAL CENTER
// =====================================================================
@Composable
fun ReferralCenterScreen(
    user: UserEntity,
    referrals: List<ReferralRecordEntity>,
    referralRewardBdt: Double,
    onApplyReferralCode: (String) -> Unit = {},
    onCopyNotice: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val inviteLink = "https://earnversebd.app/invite/${user.referralCode}"
    val approvedCount = referrals.count { it.status == "APPROVED" }
    val pendingCount = referrals.count { it.status == "PENDING" }
    val rejectedCount = referrals.count { it.status == "REJECTED" }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("রেফারেল সেন্টার", "Referral Center"),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = VioletBright.copy(alpha = 0.5f)
                ) {
                    Text(txt("আপনার আমন্ত্রণ কোড", "Your Unique Referral Code"), style = MaterialTheme.typography.labelMedium, color = VioletBright)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(user.referralCode, style = MaterialTheme.typography.displaySmall, color = GoldCoin)
                    Text(inviteLink, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(user.referralCode))
                                onCopyNotice("Code copied: ${user.referralCode}")
                            },
                            modifier = Modifier.weight(1f).testTag("copy_ref_code_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(txt("কোড কপি", "Copy Code"))
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join EarnVerse BD with my referral code ${user.referralCode}: $inviteLink")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Invite"))
                            },
                            modifier = Modifier.weight(1f).testTag("share_ref_link_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(txt("শেয়ার", "Share"))
                        }
                    }
                }
            }

            item {
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        txt(
                            "রেফারেল পুরস্কার রেট: ${AppLabels.formatBdt(referralRewardBdt)} প্রতি যোগ্য আমন্ত্রণ (মার্কেটিং/স্পন্সর বাজেট সাপেক্ষে)",
                            "Referral Reward Rate: ${AppLabels.formatBdt(referralRewardBdt)} per eligible user (funded marketing budget)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldReward
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(txt("মোট: ${referrals.size}", "Total: ${referrals.size}"))
                        Text(txt("পেন্ডিং: $pendingCount", "Pending: $pendingCount"), color = GoldCoin)
                        Text(txt("অনুমোদিত: $approvedCount", "Approved: $approvedCount"), color = EmeraldReward)
                        Text(txt("বাতিল: $rejectedCount", "Rejected: $rejectedCount"), color = RoseAlert)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        txt(
                            "সুরক্ষা নীতি: ডুপ্লিকেট ডিভাইস ও সেল্ফ-রেফারেল স্বয়ংক্রিয়ভাবে ব্লক করা হয়। আমন্ত্রিত বন্ধুকে লেভেল ৩ এবং ৩টি কুইজ সম্পন্ন করতে হবে।",
                            "Anti-Fraud Policy: Self-referrals and duplicate devices are blocked. Invited friends must reach Level 3 and complete 3 quizzes."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                if (user.referredByCode.isNullOrBlank()) {
                    var inviteCodeInput by remember { mutableStateOf("") }
                    GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            txt("বন্ধুর রেফারেল কোড ব্যবহার করুন (ঐচ্ছিক)", "Apply Friend's Referral Code (Optional)"),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inviteCodeInput,
                                onValueChange = { inviteCodeInput = it.uppercase() },
                                label = { Text(txt("রেফারেল কোড (যেমন EV...)", "Code (e.g. EV...)")) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("apply_referral_code_input")
                            )
                            Button(
                                onClick = {
                                    if (inviteCodeInput.isNotBlank()) {
                                        onApplyReferralCode(inviteCodeInput.trim())
                                        inviteCodeInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("apply_referral_code_btn")
                            ) {
                                Text(txt("যুক্ত করুন", "Apply"))
                            }
                        }
                    }
                } else {
                    GlassStatCard(modifier = Modifier.fillMaxWidth(), borderColor = EmeraldReward.copy(alpha = 0.4f)) {
                        Text(
                            txt(
                                "রেফার করা হয়েছে কোড দিয়ে: ${user.referredByCode}",
                                "Referred by code: ${user.referredByCode}"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldReward
                        )
                    }
                }
            }

            item {
                Text(txt("রেফারেল ইতিহাস", "Referral History"), style = MaterialTheme.typography.titleMedium)
            }

            if (referrals.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.GroupAdd,
                        title = txt("এখনো কোনো রেফারেল নেই", "No Referrals Yet"),
                        subtitle = txt("বন্ধুদের আমন্ত্রণ জানান এবং যোগ্যতা যাচাই শেষে পুরস্কার পান।", "Share your invite link above to track referrals.")
                    )
                }
            } else {
                items(referrals) { ref ->
                    GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ref.referredUsername, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    txt(ref.eligibilityNoteBn, ref.eligibilityNoteEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(AppLabels.formatBdt(ref.rewardBdt), style = MaterialTheme.typography.titleSmall, color = GoldCoin)
                                Text(
                                    ref.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ref.status == "APPROVED") EmeraldReward else GoldCoin
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// SECTION 12: 4-BALANCE REWARD WALLET & SPONSOR FUNDING POOL
// =====================================================================
@Composable
fun RewardWalletScreen(
    user: UserEntity,
    transactions: List<WalletTransactionEntity>,
    sponsorPool: SponsorFundingPoolEntity?,
    onNavigateWithdrawal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(txt("রিওয়ার্ড ওয়ালেট", "Reward Wallet"), style = MaterialTheme.typography.headlineMedium)
            Text(
                txt("ভার্চুয়াল কয়েন ও স্পন্সর-অর্থায়িত নগদ অর্থ সম্পূর্ণ পৃথক রাখা হয়", "Virtual Coins and verified Sponsor Cash are strictly separated"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            FourWalletStrip(
                xp = user.totalXp,
                coins = user.virtualCoins,
                pendingBdt = user.pendingSponsorBdt,
                withdrawableBdt = user.withdrawableBdt,
                onWalletClick = {}
            )
        }

        item {
            Button(
                onClick = onNavigateWithdrawal,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("wallet_go_withdrawal_btn")
            ) {
                Icon(Icons.Default.Payments, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(txt("টাকা উত্তোলন কেন্দ্র (bKash / Nagad / Bank)", "Open Withdrawal Center (bKash / Nagad / Bank)"))
            }
        }

        // Transparent Real Reward Funding Pool
        item {
            val pool = sponsorPool ?: SponsorFundingPoolEntity()
            GlassStatCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = CyanBright.copy(alpha = 0.45f)
            ) {
                Text(txt("স্বচ্ছ রিওয়ার্ড ফান্ডিং পুল (লাইভ লেজার)", "Transparent Reward Funding Pool"), style = MaterialTheme.typography.titleMedium, color = CyanBright)
                Spacer(modifier = Modifier.height(8.dp))
                FundingRow(txt("যাচাইকৃত মোট আয়", "Total Verified Revenue"), AppLabels.formatBdt(pool.verifiedRevenueBdt))
                FundingRow(txt("পরিচালনা ব্যয়", "Operating Expenses"), AppLabels.formatBdt(pool.operatingExpenseBdt))
                FundingRow(txt("উপলব্ধ পুরস্কার বাজেট", "Available Reward Budget"), AppLabels.formatBdt(pool.availableBudgetBdt))
                FundingRow(txt("অপেক্ষমান দায় (Pending Liabilities)", "Pending Liabilities"), AppLabels.formatBdt(pool.pendingLiabilitiesBdt))
                FundingRow(txt("পরিশোধিত পুরস্কার", "Paid Rewards"), AppLabels.formatBdt(pool.paidOutBdt))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    txt(
                        "নীতিমালা: প্রকৃত স্পন্সর বা যাচাইকৃত বাণিজ্যিক আয় নিশ্চিত হওয়ার আগে কোনো নগদ পুরস্কার উত্তোলনযোগ্য হিসেবে ক্রেডিট করা হয় না।",
                        "Policy: Withdrawable rewards are never credited without verified sponsor or commercial revenue."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Text(txt("লেনদেনের ইতিহাস", "Transaction Ledger"), style = MaterialTheme.typography.titleMedium)
        }

        if (transactions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = txt("কোনো লেনদেন নেই", "No Transactions Yet"),
                    subtitle = txt("গেম, কুইজ বা পরীক্ষা থেকে অর্জিত সব হিসাব এখানে দেখাবে।", "All XP, virtual coin, and cash ledger entries appear here.")
                )
            }
        } else {
            items(transactions.take(40)) { tx ->
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(txt(tx.descriptionBn, tx.descriptionEn), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${tx.txCode} • ${tx.walletType} • ${fmt.format(Date(tx.createdAt))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val sign = if (tx.direction == "CREDIT") "+" else "-"
                        val amtText = if (tx.walletType.contains("BDT")) "$sign${AppLabels.formatBdt(tx.amount)}" else "$sign${tx.amount.toInt()}"
                        Text(
                            text = amtText,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (tx.direction == "CREDIT") EmeraldReward else RoseAlert
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FundingRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}

// =====================================================================
// SECTION 13: WITHDRAWAL CENTER (bKash / Nagad / Bank)
// =====================================================================
@Composable
fun WithdrawalCenterScreen(
    user: UserEntity,
    minWithdrawalBdt: Double,
    withdrawals: List<WithdrawalRequestEntity>,
    onSubmitWithdrawal: (BdPaymentMethod, String, Double) -> Unit,
    onBack: () -> Unit
) {
    var selectedMethod by remember { mutableStateOf(BdPaymentMethod.BKASH) }
    var accountInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            EarnVerseSubTopBar(
                title = txt("উত্তোলন কেন্দ্র", "Withdrawal Center"),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = EmeraldReward.copy(alpha = 0.5f)
                ) {
                    Text(txt("উত্তোলনযোগ্য ব্যালেন্স", "Withdrawable Cash Balance"), style = MaterialTheme.typography.labelMedium, color = EmeraldReward)
                    Text(AppLabels.formatBdt(user.withdrawableBdt), style = MaterialTheme.typography.displaySmall, color = EmeraldReward)
                    Text(
                        txt("সর্বনিম্ন উত্তোলন সীমা: ${AppLabels.formatBdt(minWithdrawalBdt)}", "Minimum withdrawal threshold: ${AppLabels.formatBdt(minWithdrawalBdt)}"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                    Text(txt("পেমেন্ট মাধ্যম নির্বাচন করুন", "Select Bangladesh Payment Method"), style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BdPaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                label = { Text(txt(method.labelBn, method.labelEn), maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = accountInput,
                        onValueChange = { accountInput = it },
                        label = {
                            Text(
                                if (selectedMethod == BdPaymentMethod.BANK)
                                    txt("ব্যাংক একাউন্ট নম্বর", "Bank Account Number")
                                else txt("১১ ডিজিট মোবাইল নম্বর (017...)", "11-digit Mobile Number (017...)")
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdrawal_account_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text(txt("পরিমাণ (BDT ৳)", "Amount (BDT ৳)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdrawal_amount_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val amt = amountInput.toDoubleOrNull() ?: 0.0
                            onSubmitWithdrawal(selectedMethod, accountInput, amt)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("withdrawal_submit_btn")
                    ) {
                        Text(txt("উত্তোলন অনুরোধ পাঠান", "Submit Withdrawal Request"))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val bkashReady = GatewayAndAdClients.isBkashConfigured()
                    val nagadReady = GatewayAndAdClients.isNagadConfigured()
                    val gatewayReady = when (selectedMethod) {
                        BdPaymentMethod.BKASH -> bkashReady
                        BdPaymentMethod.NAGAD -> nagadReady
                        BdPaymentMethod.BANK -> true
                    }
                    Surface(
                        color = if (gatewayReady) EmeraldReward.copy(alpha = 0.12f) else GoldCoin.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.dp,
                            if (gatewayReady) EmeraldReward.copy(alpha = 0.45f) else GoldCoin.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (selectedMethod) {
                                BdPaymentMethod.BKASH -> if (bkashReady) {
                                    txt("bKash মার্চেন্ট API সক্রিয় (Secrets যুক্ত আছে)", "bKash Merchant API active (Secrets configured)")
                                } else {
                                    txt("bKash ম্যানুয়াল রিভিউ মোড (লাইভ পেমেন্টের জন্য Secrets প্যানেলে bKash key দিন)", "bKash queued for Finance review (add BKASH_* keys in Secrets panel for live API)")
                                }
                                BdPaymentMethod.NAGAD -> if (nagadReady) {
                                    txt("Nagad মার্চেন্ট API সক্রিয় (Secrets যুক্ত আছে)", "Nagad Merchant API active (Secrets configured)")
                                } else {
                                    txt("Nagad ম্যানুয়াল রিভিউ মোড (লাইভ পেমেন্টের জন্য Secrets প্যানেলে NAGAD_MERCHANT_ID দিন)", "Nagad queued for Finance review (add NAGAD_MERCHANT_ID in Secrets panel for live API)")
                                }
                                BdPaymentMethod.BANK -> txt(
                                    "ব্যাংক ট্রান্সফার BEFTN/NPSB স্লিপ যাচাইয়ের মাধ্যমে ফাইন্যান্স অ্যাডমিন অনুমোদন করেন।",
                                    "Bank transfers are verified manually by Finance Admin via BEFTN/NPSB."
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (gatewayReady) EmeraldReward else GoldLight,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        txt(
                            "সতর্কতা: পেমেন্ট গেটওয়ে ও ফাইন্যান্স যাচাই সম্পন্ন হওয়ার আগে কোনো পেমেন্ট 'Completed' হিসেবে দেখানো হয় না।",
                            "Note: Payouts remain PENDING_REVIEW until verified by Finance & payment provider confirmation."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Text(txt("উত্তোলন ইতিহাস", "Withdrawal History"), style = MaterialTheme.typography.titleMedium)
            }

            if (withdrawals.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.AccountBalance,
                        title = txt("কোনো উত্তোলন অনুরোধ নেই", "No Withdrawal Requests"),
                        subtitle = txt("আপনার উত্তোলনের স্ট্যাটাস ও রেফারেন্স কোড এখানে দেখাবে।", "Your bKash, Nagad, or Bank requests will appear here.")
                    )
                }
            } else {
                items(withdrawals) { w ->
                    GlassStatCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${w.method} • ${w.accountMasked}", style = MaterialTheme.typography.titleSmall)
                                Text("${w.referenceCode} • ${w.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(AppLabels.formatBdt(w.amountBdt), style = MaterialTheme.typography.titleMedium, color = GoldCoin)
                                Text(
                                    w.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (w.status) {
                                        "GATEWAY_CONFIRMED" -> EmeraldReward
                                        "REJECTED" -> RoseAlert
                                        else -> GoldCoin
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
