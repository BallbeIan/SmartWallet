package app.smartwallet.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.smartwallet.WalletViewModel
import app.smartwallet.data.Account
import app.smartwallet.data.GoalTotals
import app.smartwallet.data.Money

@Composable
fun AccountsScreen(vm: WalletViewModel) {
    val accounts by vm.accounts.collectAsState()
    val categories by vm.categories.collectAsState()
    val balances by vm.balances.collectAsState()
    var editing by remember { mutableStateOf<Account?>(null) }
    var adding by remember { mutableStateOf(false) }
    var transferring by remember { mutableStateOf(false) }
    var addingGoal by remember { mutableStateOf(false) }
    var fundingId by remember { mutableStateOf<Long?>(null) }
    val (goals, regular) = accounts.partition { it.goalCents > 0 }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val badgeColors = listOf(Blue, Green, Amber, Indigo, Teal, Purple)

    Column {
        LargeTitle("Accounts") {
            if (accounts.size > 1) IconButton({ transferring = true }) { Icon(Icons.Rounded.SwapHoriz, "Transfer", tint = Green, modifier = Modifier.size(28.dp)) }
            IconButton({ adding = true }) { Icon(Icons.Rounded.Add, "Add account", tint = Green, modifier = Modifier.size(28.dp)) }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Text("Net worth", style = MaterialTheme.typography.bodyMedium, color = muted)
                    Text(Money.format(GoalTotals.total(accounts, balances)), style = MaterialTheme.typography.displaySmall.merge(Num), maxLines = 1)
                }
            }
            item { SectionHeader("${regular.size} account${if (regular.size == 1) "" else "s"}") }
            if (accounts.isEmpty()) item {
                Text("Add your first account (cash, bank, card…) with the + button.", Modifier.padding(horizontal = 20.dp), color = muted)
            } else if (regular.isNotEmpty()) item {
                Grouped {
                    regular.forEachIndexed { i, a ->
                        if (i > 0) Hairline(64.dp)
                        val b = balances[a.id] ?: 0L
                        ListRow(a.name, onClick = { editing = a }, leading = { LetterBadge(a.name, badgeColors[i % badgeColors.size]) },
                            trailing = {
                                Text(Money.format(b), style = MaterialTheme.typography.bodyLarge.merge(Num), color = if (b < 0) Expense else MaterialTheme.colorScheme.onSurface)
                                Chevron()
                            })
                    }
                }
            }
            item { SectionHeader("Savings goals") }
            item {
                Grouped {
                    goals.forEach { g ->
                        GoalRow(g, balances[g.id] ?: 0L, onClick = { editing = g }, onAdd = { fundingId = g.id })
                        Hairline()
                    }
                    ListRow("New savings goal", subtitle = if (goals.isEmpty()) "Save up for something, like a watch" else null,
                        onClick = { addingGoal = true }, leading = { Squircle(Icons.Rounded.Add, Green) }, trailing = { Chevron() })
                }
            }
        }
    }

    if (adding) AccountDialog(null, vm::saveAccount, null) { adding = false }
    if (addingGoal) AccountDialog(null, vm::saveAccount, null, startAsGoal = true) { addingGoal = false }
    fundingId?.let { id -> AddToGoalDialog(vm, id, accounts, categories) { fundingId = null } }
    editing?.let { a -> AccountDialog(a, vm::saveAccount, { vm.deleteAccount(a) }) { editing = null } }
    if (transferring) TransactionDialog(null, 2, accounts, categories, vm::saveTxn, vm::transfer, null) { transferring = false }
}
