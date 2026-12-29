package to.wim.snoozer.ui.guide

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import to.wim.snoozer.R
import to.wim.snoozer.service.NotificationAccess

@Composable
fun AccessGuideScreen(
    accessGranted: Boolean,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val steps =
        listOf(
            stringResource(R.string.guide_access_step1),
            stringResource(R.string.guide_access_step2, stringResource(R.string.app_name)),
            stringResource(R.string.guide_access_step3),
            stringResource(R.string.guide_access_step4),
        )

    GuideScaffold(title = stringResource(R.string.guide_access_title), onBack = onBack) {
        item(key = "status") {
            if (accessGranted) {
                GuideCallout(
                    title = stringResource(R.string.guide_access_granted_title),
                    text = stringResource(R.string.guide_access_granted_body),
                    iconRes = R.drawable.ic_check_circle,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actions = {
                        Button(onClick = onBack, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.guide_access_back_home), textAlign = TextAlign.Center)
                        }
                    },
                )
            } else {
                GuideCallout(
                    title = stringResource(R.string.guide_access_why_title),
                    text = stringResource(R.string.guide_access_why_body),
                    iconRes = R.drawable.ic_notifications_off,
                )
            }
        }
        // Once access is given, the steps have done their job.
        if (!accessGranted) item(key = "steps") {
            GuideSection(
                title = stringResource(R.string.guide_how_title),
                steps = steps,
                footer = {
                    Button(
                        onClick = { NotificationAccess.openSettings(context) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) {
                        Icon(painterResource(R.drawable.ic_open_in_new), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Text(
                            text = stringResource(R.string.guide_access_open_settings),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(start = ButtonIconSpacing),
                        )
                    }
                },
            )
        }
        if (!accessGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item(key = "restricted") {
                GuideCallout(
                    title = stringResource(R.string.guide_access_restricted_title),
                    text = stringResource(R.string.guide_access_restricted_body),
                    iconRes = R.drawable.ic_info,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    actions = {
                        OutlinedButton(
                            onClick = { NotificationAccess.openAppInfo(context) },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.guide_access_open_app_info), textAlign = TextAlign.Center)
                        }
                    },
                )
            }
        }
        item(key = "privacy") {
            GuideText(
                title = stringResource(R.string.guide_access_privacy_title),
                text = stringResource(R.string.guide_access_privacy_body),
            )
        }
    }
}
