package app.smartwallet.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.smartwallet.WalletViewModel
import app.smartwallet.data.Account
import app.smartwallet.data.Category
import app.smartwallet.data.Money

/** One savings goal: what has been saved, how far that is from the target, and a way to add more. */
@Composable
fun GoalRow(goal: Account, balance: Long, onClick: () -> Unit, onAdd: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val left = goal.goalCents - balance
    // Rounded down, so it only says 100% once the goal is really reached.
    val percent = (balance * 100 / goal.goalCents).coerceIn(0, 100)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                Text("${Money.format(balance)} of ${Money.format(goal.goalCents)}", style = MaterialTheme.typography.bodyMedium.merge(Num), color = muted)
            }
            TextButton(onAdd) { Text("Add money", color = Green, style = MaterialTheme.typography.bodyMedium) }
        }
        ProgressBar(balance.toFloat() / goal.goalCents, Green)
        Text(if (left <= 0) "Goal reached" else "$percent% · ${Money.format(left)} to go",
            style = MaterialTheme.typography.bodySmall.merge(Num), color = if (left <= 0) IncomeText else muted)
    }
}

/** Adding money is a transfer into the goal; with no other account to take it from, it is recorded as income. */
@Composable
fun AddToGoalDialog(vm: WalletViewModel, goalId: Long, accounts: List<Account>, categories: List<Category>, onDismiss: () -> Unit) {
    val transfer = accounts.size > 1
    TransactionDialog(null, if (transfer) 2 else 1, accounts, categories, vm::saveTxn, vm::transfer, null,
        defaultAccountId = if (transfer) null else goalId, defaultToId = goalId, onDismiss = onDismiss)
}
