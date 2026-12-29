package to.wim.snoozer.tasker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import to.wim.snoozer.R
import to.wim.snoozer.tasker.TaskerContract.Command
import to.wim.snoozer.ui.theme.IconTooltip
import to.wim.snoozer.ui.theme.SnoozerAppTheme
import to.wim.snoozer.ui.theme.TileDefaults
import to.wim.snoozer.ui.theme.TileGroup
import to.wim.snoozer.ui.theme.readableBarInsets
import to.wim.snoozer.ui.theme.readableWidth

/**
 * Configuration screen Tasker opens when the user adds or edits the Snoozer plug-in action.
 * The chosen command is returned in the Locale bundle; the blurb is what Tasker shows in the task.
 */
class TaskerEditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val previous =
            try {
                TaskerContract.commandFrom(intent?.getBundleExtra(TaskerContract.EXTRA_BUNDLE))
            } catch (_: RuntimeException) {
                null
            }

        setContent {
            SnoozerAppTheme {
                TaskerEditScreen(
                    initial = previous ?: Command.SNOOZE,
                    onSave = ::saveAndFinish,
                    onCancel = ::finish,
                )
            }
        }
    }

    private fun saveAndFinish(command: Command) {
        val result =
            Intent()
                .putExtra(TaskerContract.EXTRA_BUNDLE, TaskerContract.bundleFor(command))
                .putExtra(TaskerContract.EXTRA_STRING_BLURB, getString(command.label))
        setResult(RESULT_OK, result)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskerEditScreen(
    initial: Command,
    onSave: (Command) -> Unit,
    onCancel: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(initial) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tasker_edit_title)) },
                navigationIcon = {
                    val cancelLabel = stringResource(R.string.action_cancel)
                    IconTooltip(cancelLabel) {
                        IconButton(onClick = onCancel, shapes = IconButtonDefaults.shapes()) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = cancelLabel)
                        }
                    }
                },
                windowInsets = readableBarInsets(),
            )
        },
        bottomBar = {
            Button(
                onClick = { onSave(selected) },
                shapes = ButtonDefaults.shapes(),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                        .readableWidth()
                        .padding(16.dp),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .readableWidth()
                    .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.tasker_edit_description),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            TileGroup(Modifier.selectableGroup()) {
                Command.entries.forEach { command ->
                    SegmentedListItem(
                        selected = command == selected,
                        onClick = { selected = command },
                        shapes = ListItemDefaults.shapes(shape = TileDefaults.TileShape),
                        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
                        leadingContent = { RadioButton(selected = command == selected, onClick = null) },
                        supportingContent = { Text(stringResource(command.description)) },
                        colors = ListItemDefaults.segmentedColors(containerColor = TileDefaults.color),
                    ) {
                        Text(stringResource(command.label), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
