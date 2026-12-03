package com.personal.periodpillreminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.periodpillreminder.data.CycleCalculator
import com.personal.periodpillreminder.data.CyclePreferencesRepository
import com.personal.periodpillreminder.notifications.PillAlarmScheduler
import com.personal.periodpillreminder.notifications.PillReminderForegroundService
import com.personal.periodpillreminder.ui.theme.EmeraldActive
import com.personal.periodpillreminder.ui.theme.EmeraldContainer
import com.personal.periodpillreminder.ui.theme.NeutralMuted
import com.personal.periodpillreminder.ui.theme.NeutralOutline
import com.personal.periodpillreminder.ui.theme.PeriodPillReminderTheme
import com.personal.periodpillreminder.ui.theme.RoseContainer
import com.personal.periodpillreminder.ui.theme.RoseOnContainer
import com.personal.periodpillreminder.ui.theme.RosePrimary
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = CyclePreferencesRepository(applicationContext)

        setContent {
            PeriodPillReminderTheme {
                PeriodPillReminderScreen(repository = repository)
            }
        }
    }
}

@Composable
fun PeriodPillReminderScreen(repository: CyclePreferencesRepository) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val anchorDate by repository.anchorDateFlow.collectAsStateWithLifecycle(initialValue = null)
    var today by remember { mutableStateOf(LocalDate.now()) }
    var showConfirmResetDialog by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    var canScheduleExact by remember {
        mutableStateOf(PillAlarmScheduler.canScheduleExactAlarms(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                today = LocalDate.now()
                canScheduleExact = PillAlarmScheduler.canScheduleExactAlarms(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cycleStatus = remember(anchorDate, today) {
        anchorDate?.let { CycleCalculator.calculate(it, today) }
    }

    fun markDayOneToday() {
        val newAnchor = LocalDate.now()
        today = newAnchor
        scope.launch {
            repository.saveAnchorDate(newAnchor)
            PillReminderForegroundService.stopIfRunning(context)
            PillAlarmScheduler.scheduleMedicationAlarms(context, newAnchor)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = "Period Pill Reminder",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (!hasNotificationPermission || !canScheduleExact) {
                    PermissionBanner(
                        needsNotificationPermission = !hasNotificationPermission,
                        needsExactAlarmPermission = !canScheduleExact,
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestExactAlarms = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        }
                    )
                }

                if (cycleStatus == null) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, NeutralOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "No cycle started yet",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap \"Mark Period Day 1\" below when your period begins. Medication reminders will automatically run on Day 15 through Day 24 at 6:30 AM and 6:30 PM.",
                                fontSize = 17.sp,
                                lineHeight = 25.sp,
                                color = NeutralMuted
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, NeutralOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Current Cycle Day",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = NeutralMuted
                                )
                                Text(
                                    text = "Day ${cycleStatus.cycleDay}",
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (cycleStatus.isMedicationDay) RosePrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Started ${CycleCalculator.formatDate(cycleStatus.anchorDate)}",
                                    fontSize = 15.sp,
                                    color = NeutralMuted
                                )
                            }

                            HorizontalDivider(color = NeutralOutline)

                            if (cycleStatus.isRoundFinished) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = RoseContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Previous round finished. Waiting for next period.",
                                        fontSize = 22.sp,
                                        lineHeight = 30.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoseOnContainer,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (cycleStatus.isMedicationDay) RoseContainer else EmeraldContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (cycleStatus.isMedicationDay) {
                                                "Medication Day: YES"
                                            } else {
                                                "Medication Day: NO"
                                            },
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (cycleStatus.isMedicationDay) RoseOnContainer else EmeraldActive
                                        )
                                        Text(
                                            text = if (cycleStatus.isMedicationDay) {
                                                "Take your pill at 6:30 AM and 6:30 PM (Day ${cycleStatus.cycleDay} of 15–24)."
                                            } else {
                                                "Waiting for Day 15. Reminders fire at 6:30 AM and 6:30 PM."
                                            },
                                            fontSize = 16.sp,
                                            lineHeight = 22.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = NeutralOutline)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Medication Starts (Day 15)",
                                        fontSize = 14.sp,
                                        color = NeutralMuted
                                    )
                                    Text(
                                        text = CycleCalculator.formatDate(cycleStatus.medicationStartDate),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Ends (Day 24)",
                                        fontSize = 14.sp,
                                        color = NeutralMuted
                                    )
                                    Text(
                                        text = CycleCalculator.formatDate(cycleStatus.medicationEndDate),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val activeInMidCycle = cycleStatus != null && !cycleStatus.isRoundFinished
                    if (activeInMidCycle) {
                        showConfirmResetDialog = true
                    } else {
                        markDayOneToday()
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RosePrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                Text(
                    text = "Mark Period Day 1",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showConfirmResetDialog && cycleStatus != null) {
        AlertDialog(
            onDismissRequest = { showConfirmResetDialog = false },
            title = { Text("Start a new cycle today?") },
            text = {
                Text("Your current cycle is on Day ${cycleStatus.cycleDay}. Marking today as Period Day 1 will reset the anchor date and reschedule your Day 15–24 pill reminders.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmResetDialog = false
                        markDayOneToday()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                ) {
                    Text("Yes, Mark Day 1")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PermissionBanner(
    needsNotificationPermission: Boolean,
    needsExactAlarmPermission: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarms: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RoseContainer,
        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Permissions needed for 6:30 AM & 6:30 PM alerts",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = RoseOnContainer
            )
            if (needsNotificationPermission) {
                OutlinedButton(
                    onClick = onRequestNotifications,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Allow Notifications")
                }
            }
            if (needsExactAlarmPermission) {
                OutlinedButton(
                    onClick = onRequestExactAlarms,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Allow Exact Alarms & Reminders")
                }
            }
        }
    }
}
