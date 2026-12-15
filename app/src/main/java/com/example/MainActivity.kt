package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.HabitEntity
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.remote.DisciplineRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.ui.DashboardContent
import com.example.ui.DisciplineViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.HabitEditorDialog
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.JournalSection
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DisiplinKuTheme
import com.example.widget.WidgetSyncHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppTab(
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  TODAY(R.string.nav_today, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
  PROGRESS(R.string.nav_progress, Icons.Filled.BarChart, Icons.Outlined.BarChart),
  JOURNAL(R.string.nav_journal, Icons.Filled.EditNote, Icons.Outlined.EditNote),
  SETTINGS(R.string.nav_settings, Icons.Filled.NotificationsActive, Icons.Outlined.Notifications),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    NotificationHelper.createNotificationChannel(this)

    setContent {
      val appContext = applicationContext
      val prefsRepo = remember(appContext) { UserPreferencesRepository(appContext) }
      val themeMode by prefsRepo.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
      val scope = rememberCoroutineScope()

      LaunchedEffect(Unit) {
        val settings = prefsRepo.getCurrentReminderSettings()
        ReminderScheduler.scheduleReminders(appContext, settings)
      }

      DisiplinKuTheme(themeMode = themeMode) {
        AppRoot(
          themeMode = themeMode,
          onToggleQuickDarkMode = {
            scope.launch {
              val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
              prefsRepo.setThemeMode(next)
            }
          },
        )
      }
    }
  }
}

@Composable
private fun AppRoot(
  themeMode: ThemeMode,
  onToggleQuickDarkMode: () -> Unit,
) {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      themeMode = themeMode,
      onToggleDarkMode = onToggleQuickDarkMode,
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
    )
  } else {
    val uid = user.uid
    key(uid) {
      AuthenticatedAppScaffold(
        currentUserId = uid,
        userEmail = user.email,
        userName = user.displayName,
        themeMode = themeMode,
        onToggleQuickDarkMode = onToggleQuickDarkMode,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppScaffold(
  currentUserId: String,
  userEmail: String?,
  userName: String?,
  themeMode: ThemeMode,
  onToggleQuickDarkMode: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: DisciplineViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val dbId = app.getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(dbId)
        val repository = DisciplineRepository(firestore)
        val prefsRepo = UserPreferencesRepository(app)
        DisciplineViewModel(
          repository = repository,
          prefsRepository = prefsRepo,
          currentUserId = currentUserId,
          onSyncWidget = { uid, habits, logs, streak, quote ->
            WidgetSyncHelper.syncFromApp(app, uid, habits, logs, streak, quote)
          },
          onScheduleReminders = { settings ->
            ReminderScheduler.scheduleReminders(app, settings)
          },
        )
      }
    },
  )

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  var currentTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
  var journalSection by rememberSaveable { mutableStateOf(JournalSection.EVALUATION) }
  var showHabitDialog by remember { mutableStateOf(false) }
  var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

  // BackHandler for non-home tabs per navigation guidelines
  if (currentTab != AppTab.TODAY) {
    BackHandler {
      currentTab = AppTab.TODAY
    }
  }

  LaunchedEffect(userMessage) {
    val msg = userMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavigationRail) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxHeight(),
        ) {
          Spacer(Modifier.weight(0.1f))
          AppTab.entries.forEach { tab ->
            val selected = currentTab == tab
            NavigationRailItem(
              selected = selected,
              onClick = { currentTab = tab },
              icon = {
                Icon(
                  imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                  contentDescription = stringResource(tab.labelRes),
                )
              },
              label = { Text(stringResource(tab.labelRes)) },
              modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
            )
          }
          Spacer(Modifier.weight(1f))
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
          TopAppBar(
            title = {
              Column {
                Text(
                  text = stringResource(R.string.app_name),
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  text = stringResource(currentTab.labelRes),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            },
            actions = {
              IconButton(
                onClick = onToggleQuickDarkMode,
                modifier = Modifier.testTag("topbar_dark_mode_toggle"),
              ) {
                Icon(
                  imageVector = if (themeMode == ThemeMode.DARK) {
                    Icons.Filled.LightMode
                  } else {
                    Icons.Filled.DarkMode
                  },
                  contentDescription = stringResource(R.string.cd_toggle_dark_mode),
                )
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
          )
        },
        bottomBar = {
          if (!useNavigationRail) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes)) },
                  modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                )
              }
            }
          }
        },
        floatingActionButton = {
          if (currentTab == AppTab.TODAY && uiState is UiState.Success) {
            FloatingActionButton(
              onClick = {
                editingHabit = null
                showHabitDialog = true
              },
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.testTag("fab_add_habit"),
            ) {
              Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.add_habit),
              )
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(
            modifier = Modifier
              .widthIn(max = 720.dp)
              .fillMaxSize()
          ) {
            when (val state = uiState) {
              is UiState.Loading -> {
                Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center,
                ) {
                  CircularProgressIndicator()
                }
              }

              is UiState.Error -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                  verticalArrangement = Arrangement.Center,
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = "Gagal memuat data",
                    style = MaterialTheme.typography.titleLarge,
                  )
                  Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                  )
                  Button(
                    onClick = {
                      signOutUser(context, credentialManager, scope)
                    },
                  ) {
                    Text(stringResource(R.string.sign_out))
                  }
                }
              }

              is UiState.Success<DashboardContent> -> {
                val content = state.data
                when (currentTab) {
                  AppTab.TODAY -> TodayScreen(
                    content = content,
                    onToggleHabit = viewModel::toggleHabitForToday,
                    onAddHabitClick = {
                      editingHabit = null
                      showHabitDialog = true
                    },
                    onEditHabitClick = { habit ->
                      editingHabit = habit
                      showHabitDialog = true
                    },
                    onCreateStarterRoutine = viewModel::createStarterRoutine,
                    onCycleQuote = viewModel::cycleQuote,
                    onNavigateToEvaluation = {
                      journalSection = JournalSection.EVALUATION
                      currentTab = AppTab.JOURNAL
                    },
                  )

                  AppTab.PROGRESS -> ProgressScreen(content = content)

                  AppTab.JOURNAL -> JournalScreen(
                    content = content,
                    selectedSection = journalSection,
                    onSelectSection = { journalSection = it },
                    onSaveEvaluation = viewModel::saveEvaluation,
                    onSaveNote = viewModel::saveNote,
                    onDeleteNote = viewModel::deleteNote,
                  )

                  AppTab.SETTINGS -> SettingsScreen(
                    content = content,
                    userEmail = userEmail,
                    userName = userName,
                    onSetThemeMode = viewModel::setThemeMode,
                    onUpdateMorningReminder = viewModel::updateMorningReminder,
                    onUpdateEveningReminder = viewModel::updateEveningReminder,
                    onSetPreferredQuoteCategory = viewModel::setPreferredQuoteCategory,
                    onShowSnackbar = { msg ->
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onSignOut = {
                      signOutUser(context, credentialManager, scope)
                    },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showHabitDialog) {
    HabitEditorDialog(
      initialHabit = editingHabit,
      onDismiss = { showHabitDialog = false },
      onSave = { title, desc, slot, icon, reminder, targetDays ->
        viewModel.saveHabit(
          editingHabitId = editingHabit?.id,
          title = title,
          description = desc,
          timeOfDay = slot,
          iconType = icon,
          reminderTime = reminder,
          targetDaysPerWeek = targetDays,
        )
        showHabitDialog = false
      },
      onDelete = if (editingHabit != null) {
        { id ->
          viewModel.deleteHabit(id)
          showHabitDialog = false
        }
      } else null,
    )
  }
}
