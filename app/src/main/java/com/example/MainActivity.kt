package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthManager
import com.example.auth.AuthScreen
import com.example.data.TrackRecordRepository
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SecurityAccountScreen
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrackRecordTheme
import com.example.viewmodel.TrackRecordViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_ACTIVITIES = "activities"
const val ROUTE_GOALS = "goals"
const val ROUTE_HABITS = "habits"
const val ROUTE_JOURNAL = "journal"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_NOTIFICATIONS = "notifications"
const val ROUTE_SECURITY = "security"

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val primaryBottom: Boolean = false
)

private val allDestinations = listOf(
    NavDestination(ROUTE_DASHBOARD, "Dashboard", Icons.Rounded.Dashboard, primaryBottom = true),
    NavDestination(ROUTE_ACTIVITIES, "Activities", Icons.Rounded.Bolt, primaryBottom = true),
    NavDestination(ROUTE_GOALS, "Goals", Icons.Rounded.Flag, primaryBottom = true),
    NavDestination(ROUTE_HABITS, "Habits", Icons.Rounded.Loop, primaryBottom = true),
    NavDestination(ROUTE_JOURNAL, "Journal", Icons.Rounded.Book, primaryBottom = true),
    NavDestination(ROUTE_ANALYTICS, "Analytics & Reports", Icons.Rounded.Analytics),
    NavDestination(ROUTE_CALENDAR, "Calendar", Icons.Rounded.CalendarMonth),
    NavDestination(ROUTE_NOTIFICATIONS, "Notifications", Icons.Rounded.Notifications),
    NavDestination(ROUTE_SECURITY, "Account & Backup", Icons.Rounded.Security)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            TrackRecordTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkedAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null && !checkedAutoSignIn) {
            withFrameNanos { }
            delay(300)
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    checkedAutoSignIn = true
                },
                onUnauthenticated = {
                    checkedAutoSignIn = true
                }
            )
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = signedInUser.uid
        key(uid) {
            val viewModel: TrackRecordViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        TrackRecordViewModel(
                            repository = TrackRecordRepository(db),
                            currentUserId = uid,
                            displayName = signedInUser.displayName ?: "Track Record User",
                            email = signedInUser.email ?: "",
                            photoUrl = signedInUser.photoUrl?.toString()
                        )
                    }
                }
            )
            TrackRecordShell(
                viewModel = viewModel,
                userEmail = signedInUser.email ?: "",
                onSignOut = {
                    AuthManager.signOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackRecordShell(
    viewModel: TrackRecordViewModel,
    userEmail: String,
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_DASHBOARD
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var openNewActivityOnNavigate by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currentDest = allDestinations.firstOrNull { it.route == currentRoute } ?: allDestinations.first()
    val alertCount = (uiState as? UiState.Success)?.data?.smartAlerts?.count { !it.read } ?: 0

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = NavySurface,
                drawerContentColor = TextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = EmeraldSoft) {
                            Icon(
                                imageVector = Icons.Rounded.TrackChanges,
                                contentDescription = "Track Record",
                                tint = EmeraldPrimary,
                                modifier = Modifier.padding(8.dp).size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("TRACK RECORD", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(userEmail.ifBlank { "Personal Ledger" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = CharcoalBorder)
                    Spacer(Modifier.height(12.dp))

                    allDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationDrawerItem(
                            label = { Text(dest.label) },
                            icon = {
                                Icon(dest.icon, contentDescription = dest.label)
                            },
                            badge = if (dest.route == ROUTE_NOTIFICATIONS && alertCount > 0) {
                                { Badge(containerColor = CoralAlert) { Text("$alertCount") } }
                            } else null,
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTo(dest.route)
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = EmeraldSoft,
                                selectedIconColor = EmeraldPrimary,
                                selectedTextColor = EmeraldPrimary,
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextPrimary
                            ),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(NavyBackground)
        ) {
            val isWideScreen = maxWidth >= 720.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = NavySurface,
                        contentColor = TextPrimary,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        allDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    if (dest.route == ROUTE_NOTIFICATIONS && alertCount > 0) {
                                        BadgedBox(badge = { Badge(containerColor = CoralAlert) { Text("$alertCount") } }) {
                                            Icon(dest.icon, contentDescription = dest.label)
                                        }
                                    } else {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                },
                                label = { Text(dest.label.split(" ").first()) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldSoft,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = NavyBackground,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = NavySurface,
                                titleContentColor = TextPrimary
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_sidebar_button")
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Open navigation sidebar", tint = TextPrimary)
                                }
                            },
                            title = {
                                Column {
                                    Text(currentDest.label, style = MaterialTheme.typography.titleLarge)
                                    Text("Track Record", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { navigateTo(ROUTE_CALENDAR) },
                                    modifier = Modifier.testTag("topbar_calendar_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.CalendarMonth,
                                        contentDescription = "Calendar",
                                        tint = if (currentRoute == ROUTE_CALENDAR) EmeraldPrimary else TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { navigateTo(ROUTE_NOTIFICATIONS) },
                                    modifier = Modifier.testTag("topbar_notifications_button")
                                ) {
                                    if (alertCount > 0) {
                                        BadgedBox(badge = { Badge(containerColor = CoralAlert) { Text("$alertCount") } }) {
                                            Icon(
                                                Icons.Rounded.Notifications,
                                                contentDescription = "Notifications",
                                                tint = if (currentRoute == ROUTE_NOTIFICATIONS) EmeraldPrimary else TextSecondary
                                            )
                                        }
                                    } else {
                                        Icon(
                                            Icons.Rounded.Notifications,
                                            contentDescription = "Notifications",
                                            tint = if (currentRoute == ROUTE_NOTIFICATIONS) EmeraldPrimary else TextSecondary
                                        )
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!isWideScreen) {
                            NavigationBar(
                                containerColor = NavySurface,
                                contentColor = TextPrimary
                            ) {
                                allDestinations.filter { it.primaryBottom }.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                                        label = { Text(dest.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = EmeraldPrimary,
                                            selectedTextColor = EmeraldPrimary,
                                            indicatorColor = EmeraldSoft,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (val state = uiState) {
                            UiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(color = EmeraldPrimary)
                                    Spacer(Modifier.height(12.dp))
                                    Text("Syncing your Track Record...", color = TextSecondary)
                                }
                            }
                            is UiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        color = CharcoalCard,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text("Unable to load data", style = MaterialTheme.typography.titleLarge, color = CoralAlert)
                                            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                            Button(onClick = onSignOut) {
                                                Text("Switch Account / Sign Out")
                                            }
                                        }
                                    }
                                }
                            }
                            is UiState.Success -> {
                                val data = state.data
                                NavHost(
                                    navController = navController,
                                    startDestination = ROUTE_DASHBOARD,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    composable(ROUTE_DASHBOARD) {
                                        DashboardScreen(
                                            state = data,
                                            onQuickAddActivity = {
                                                openNewActivityOnNavigate = true
                                                navigateTo(ROUTE_ACTIVITIES)
                                            },
                                            onOpenAnalytics = { navigateTo(ROUTE_ANALYTICS) },
                                            onOpenCalendar = { navigateTo(ROUTE_CALENDAR) },
                                            onOpenActivities = { navigateTo(ROUTE_ACTIVITIES) },
                                            onToggleActivityStatus = { act, status ->
                                                viewModel.toggleActivityStatus(act, status)
                                            }
                                        )
                                    }
                                    composable(ROUTE_ACTIVITIES) {
                                        ActivitiesScreen(
                                            activities = data.activities,
                                            initialOpenSheet = openNewActivityOnNavigate,
                                            onConsumeInitialSheet = { openNewActivityOnNavigate = false },
                                            onSaveActivity = { viewModel.saveActivity(it) },
                                            onUpdateStatus = { act, status -> viewModel.toggleActivityStatus(act, status) },
                                            onDeleteActivity = { viewModel.deleteActivity(it) }
                                        )
                                    }
                                    composable(ROUTE_GOALS) {
                                        GoalsScreen(
                                            goals = data.goals,
                                            onSaveGoal = { viewModel.saveGoal(it) },
                                            onDeleteGoal = { viewModel.deleteGoal(it) }
                                        )
                                    }
                                    composable(ROUTE_HABITS) {
                                        HabitsScreen(
                                            habits = data.habits,
                                            habitRecords = data.habitRecords,
                                            onSaveHabit = { viewModel.saveHabit(it) },
                                            onToggleCheckIn = { habit, dateKey, checked ->
                                                viewModel.toggleHabitCheckIn(habit, dateKey, checked)
                                            },
                                            onDeleteHabit = { viewModel.deleteHabit(it) }
                                        )
                                    }
                                    composable(ROUTE_JOURNAL) {
                                        JournalScreen(
                                            entries = data.journalEntries,
                                            onSaveEntry = { viewModel.saveJournalEntry(it) },
                                            onDeleteEntry = { viewModel.deleteJournalEntry(it) }
                                        )
                                    }
                                    composable(ROUTE_ANALYTICS) {
                                        AnalyticsScreen(
                                            state = data,
                                            buildExportPayload = { period -> viewModel.buildExportPayload(period) },
                                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    }
                                    composable(ROUTE_CALENDAR) {
                                        CalendarScreen(
                                            state = data,
                                            onQuickAddActivity = {
                                                openNewActivityOnNavigate = true
                                                navigateTo(ROUTE_ACTIVITIES)
                                            }
                                        )
                                    }
                                    composable(ROUTE_NOTIFICATIONS) {
                                        NotificationsScreen(
                                            alerts = data.smartAlerts,
                                            onSaveReminder = { viewModel.saveReminder(it) },
                                            onToggleRead = { id, read -> viewModel.toggleReminderRead(id, read) },
                                            onDeleteReminder = { viewModel.deleteReminder(it) },
                                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    }
                                    composable(ROUTE_SECURITY) {
                                        SecurityAccountScreen(
                                            state = data,
                                            userEmail = userEmail,
                                            onUpdatePreferences = { name, mins, enabled ->
                                                viewModel.updateProfilePreferences(name, mins, enabled)
                                            },
                                            onBuildBackupJson = { viewModel.buildBackupJson() },
                                            onRestoreBackupJson = { viewModel.restoreBackupJson(it) },
                                            onDeleteAllData = { viewModel.deleteAllData() },
                                            onSignOut = onSignOut,
                                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
