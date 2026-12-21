package com.example

import android.os.Bundle
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.CompatibilityGroupEntity
import com.example.data.cloud.FirestoreCatalogSync
import com.example.data.local.PhoneModelEntity
import com.example.data.transfer.ImportFormat
import com.example.ui.components.BackupPreviewDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.GroupEditorDialog
import com.example.ui.components.ImportPreviewDialog
import com.example.ui.components.PhoneEditorDialog
import com.example.ui.screens.CompatibilityDetailPane
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.DataManagementScreen
import com.example.ui.screens.GroupPhonesDetailPane
import com.example.ui.screens.ManagementScreen
import com.example.ui.screens.ReverseSearchScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.PhoneImageSearchDialog
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.AhmedGlassTheme
import com.example.ui.theme.GlassBgDeep
import com.example.ui.theme.GlassBgSurface
import com.example.ui.theme.GlassBlueContainer
import com.example.ui.theme.GlassBluePrimary
import com.example.ui.theme.GlassTextPrimary
import com.example.ui.theme.GlassTextSecondary
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

private const val AHMED_GLASS_ADMIN_UID = "2cNiYYCLXjarU3ugEP9XEkyBKFy2"

private object AppRoutes {
    const val SPLASH = "splash"
    const val ADMIN_LOGIN = "admin_login"
    const val SEARCH = "search"
    const val PHONE_DETAIL = "phone_detail"
    const val REVERSE_SEARCH = "reverse_search"
    const val GROUP_DETAIL = "group_detail"
    const val MANAGE = "manage"
    const val DATA = "data"
    const val ASSISTANT = "assistant"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private var promptedUpdateCode: Long = 0L

    private val viewModel: MainViewModel by viewModels {
        val app = application as AhmedGlassApplication
        MainViewModel.Factory(app.repository, app.dataTransferManager, app.catalogPublisher)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CrashReporter.readAndClear(this)?.let { report ->
            AlertDialog.Builder(this)
                .setTitle("تم رصد سبب إغلاق التطبيق")
                .setMessage(report.take(12000))
                .setPositiveButton("نسخ التقرير") { _, _ ->
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("AHMED GLASS crash report", report))
                }
                .setNegativeButton("إغلاق", null)
                .show()
        }
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AhmedGlassTheme {
                    AhmedGlassApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()

        // Cloud sync and update checks are optional. Never let Firebase setup/network
        // failures prevent the local catalog and UI from opening.
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val app = application as AhmedGlassApplication
                FirestoreCatalogSync(app.database).downloadPublishedCatalog()
            } catch (error: Exception) {
                android.util.Log.w(
                    "AHMED_GLASS_SYNC",
                    "Cloud sync unavailable; the app will continue with local data.",
                    error
                )
            }
        }

        if (!BuildConfig.IS_ADMIN) {
            try {
                FirebaseFirestore.getInstance()
                    .collection("app_updates")
                    .document("customer")
                    .get()
                    .addOnSuccessListener { document ->
                        val latestCode = document.getLong("version_code") ?: return@addOnSuccessListener
                        val apkUrl = document.getString("apk_url") ?: return@addOnSuccessListener
                        val latestName = document.getString("version_name") ?: "إصدار جديد"
                        val notes = document.getString("release_notes") ?: "يتوفر تحديث جديد للتطبيق."
                        val installedCode = try {
                            @Suppress("DEPRECATION")
                            packageManager.getPackageInfo(packageName, 0).versionCode.toLong()
                        } catch (_: Exception) {
                            return@addOnSuccessListener
                        }

                        if (latestCode > installedCode && latestCode > promptedUpdateCode && !isFinishing) {
                            promptedUpdateCode = latestCode
                            AlertDialog.Builder(this)
                                .setTitle("يتوفر تحديث جديد لـ AHMED GLASS")
                                .setMessage("$latestName\\n\\n$notes")
                                .setCancelable(true)
                                .setNegativeButton("لاحقاً", null)
                                .setPositiveButton("تحديث الآن") { _, _ ->
                                    try {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                                    } catch (_: Exception) {
                                        AlertDialog.Builder(this)
                                            .setMessage("تعذر فتح رابط التحديث.")
                                            .setPositiveButton("حسناً", null)
                                            .show()
                                    }
                                }
                                .show()
                        }
                    }
                    .addOnFailureListener { error ->
                        android.util.Log.w("AHMED_GLASS_UPDATE", "Update check unavailable.", error)
                    }
            } catch (error: Exception) {
                android.util.Log.w("AHMED_GLASS_UPDATE", "Firebase is not ready; skipping update check.", error)
            }
        }
    }
}

@Composable
fun AhmedGlassApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val brands by viewModel.brands.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val groupSearchQuery by viewModel.groupSearchQuery.collectAsStateWithLifecycle()
    val groupResults by viewModel.groupResults.collectAsStateWithLifecycle()
    val allGroupsForPicker by viewModel.allGroupsForPicker.collectAsStateWithLifecycle()
    val manageQuery by viewModel.manageQuery.collectAsStateWithLifecycle()
    val manageBrandFilter by viewModel.manageBrandFilter.collectAsStateWithLifecycle()
    val manageVerificationFilter by viewModel.manageVerificationFilter.collectAsStateWithLifecycle()
    val managePhones by viewModel.managePhones.collectAsStateWithLifecycle()
    val selectedPhoneDetail by viewModel.selectedPhoneDetail.collectAsStateWithLifecycle()
    val compatibleSiblings by viewModel.compatibleSiblings.collectAsStateWithLifecycle()
    val selectedGroupDetail by viewModel.selectedGroupDetail.collectAsStateWithLifecycle()
    val selectedGroupPhones by viewModel.selectedGroupPhones.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val backupPreview by viewModel.backupPreview.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var phoneImageSearchQuery by remember { mutableStateOf<String?>(null) }

    var showPhoneEditor by remember { mutableStateOf(false) }
    var editingPhone by remember { mutableStateOf<PhoneModelEntity?>(null) }
    var preselectedGroupIdForNewPhone by remember { mutableStateOf<Long?>(null) }

    var showGroupEditor by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<CompatibilityGroupEntity?>(null) }

    var deletingPhone by remember { mutableStateOf<PhoneModelEntity?>(null) }
    var deletingGroup by remember { mutableStateOf<CompatibilityGroupEntity?>(null) }
    var showClearDemoConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    phoneImageSearchQuery?.let { modelName ->
        PhoneImageSearchDialog(
            modelName = modelName,
            onDismiss = { phoneImageSearchQuery = null }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.inspectImportFile(context.contentResolver, it, ImportFormat.CSV) }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.inspectImportFile(context.contentResolver, it, ImportFormat.JSON) }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportCsv(context.contentResolver, it) }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportJson(context.contentResolver, it) }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportFullBackup(context.contentResolver, it) }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.inspectBackupFile(context.contentResolver, it) }
    }

    val destinations = remember {
        listOf(
            TopLevelDestination(
                route = AppRoutes.SEARCH,
                label = "البحث",
                selectedIcon = Icons.Filled.Search,
                unselectedIcon = Icons.Outlined.Search,
                testTag = "nav_search"
            ),
            TopLevelDestination(
                route = AppRoutes.REVERSE_SEARCH,
                label = "المجموعات",
                selectedIcon = Icons.Filled.Layers,
                unselectedIcon = Icons.Outlined.Layers,
                testTag = "nav_groups"
            ),
            TopLevelDestination(
                route = AppRoutes.ASSISTANT,
                label = "المساعد الذكي",
                selectedIcon = Icons.Filled.SmartToy,
                unselectedIcon = Icons.Filled.SmartToy,
                testTag = "nav_assistant"
            ),
            TopLevelDestination(
                route = AppRoutes.MANAGE,
                label = "الإدارة",
                selectedIcon = Icons.Filled.Build,
                unselectedIcon = Icons.Outlined.Build,
                testTag = "nav_manage"
            ),
            TopLevelDestination(
                route = AppRoutes.DATA,
                label = "البيانات",
                selectedIcon = Icons.Filled.Storage,
                unselectedIcon = Icons.Outlined.Storage,
                testTag = "nav_data"
            )
        ).filter { BuildConfig.IS_ADMIN || (it.route != AppRoutes.MANAGE && it.route != AppRoutes.DATA) }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showNavigationChrome = currentRoute != null && currentRoute != AppRoutes.SPLASH

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.SEARCH) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openPhoneEditor(phone: PhoneModelEntity?, defaultGroupId: Long? = phone?.groupId) {
        if (!BuildConfig.IS_ADMIN) return
        editingPhone = phone
        preselectedGroupIdForNewPhone = defaultGroupId
        showPhoneEditor = true
    }

    fun openGroupEditor(group: CompatibilityGroupEntity?) {
        if (!BuildConfig.IS_ADMIN) return
        editingGroup = group
        showGroupEditor = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = GlassBgDeep,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showNavigationChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = GlassBgSurface
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route ||
                                (dest.route == AppRoutes.SEARCH && currentRoute == AppRoutes.PHONE_DETAIL) ||
                                (dest.route == AppRoutes.REVERSE_SEARCH && currentRoute == AppRoutes.GROUP_DETAIL)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    if (dest.route == AppRoutes.ASSISTANT) {
                                        Surface(
                                            modifier = Modifier.size(38.dp),
                                            shape = CircleShape,
                                            color = androidx.compose.ui.graphics.Color(0xFF39FF14),
                                            shadowElevation = 8.dp
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label,
                                                    tint = androidx.compose.ui.graphics.Color(0xFF073B08),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GlassBluePrimary,
                                    selectedTextColor = GlassBluePrimary,
                                    indicatorColor = GlassBlueContainer,
                                    unselectedIconColor = GlassTextSecondary,
                                    unselectedTextColor = GlassTextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showNavigationChrome && useNavRail) {
                    NavigationRail(
                        containerColor = GlassBgSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route ||
                                (dest.route == AppRoutes.SEARCH && currentRoute == AppRoutes.PHONE_DETAIL) ||
                                (dest.route == AppRoutes.REVERSE_SEARCH && currentRoute == AppRoutes.GROUP_DETAIL)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    if (dest.route == AppRoutes.ASSISTANT) {
                                        Surface(
                                            modifier = Modifier.size(38.dp),
                                            shape = CircleShape,
                                            color = androidx.compose.ui.graphics.Color(0xFF39FF14),
                                            shadowElevation = 8.dp
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label,
                                                    tint = androidx.compose.ui.graphics.Color(0xFF073B08),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GlassBluePrimary,
                                    selectedTextColor = GlassBluePrimary,
                                    indicatorColor = GlassBlueContainer,
                                    unselectedIconColor = GlassTextSecondary,
                                    unselectedTextColor = GlassTextSecondary
                                ),
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.SPLASH,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.SPLASH) {
                        SplashScreen(
                            onFinished = {
                                val destination = if (
                                    BuildConfig.IS_ADMIN &&
                                    FirebaseAuth.getInstance().currentUser?.uid != AHMED_GLASS_ADMIN_UID
                                ) AppRoutes.ADMIN_LOGIN else AppRoutes.SEARCH
                                navController.navigate(destination) {
                                    popUpTo(AppRoutes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(AppRoutes.ADMIN_LOGIN) {
                        AdminLoginScreen(
                            onAuthenticated = {
                                navController.navigate(AppRoutes.SEARCH) {
                                    popUpTo(AppRoutes.ADMIN_LOGIN) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(AppRoutes.SEARCH) {
                        SearchScreen(
                            query = searchQuery,
                            filter = searchFilter,
                            stats = stats,
                            results = searchResults,
                            selectedPhoneDetail = selectedPhoneDetail,
                            compatibleSiblings = compatibleSiblings,
                            onQueryChange = viewModel::onSearchQueryChange,
                            onFilterChange = viewModel::onSearchFilterChange,
                            onPhoneClick = { phoneId, isTwoPane ->
                                viewModel.selectPhone(phoneId)
                                if (!isTwoPane) {
                                    navController.navigate(AppRoutes.PHONE_DETAIL)
                                }
                            },
                            onViewImages = { phoneImageSearchQuery = it },
                            onQuickAddPhone = { openPhoneEditor(null, null) },
                            onEditPhone = { phone -> openPhoneEditor(phone) },
                            onToggleVerification = { id -> if (BuildConfig.IS_ADMIN) viewModel.togglePhoneVerification(id) },
                            onOpenGroup = { groupId ->
                                viewModel.selectGroup(groupId)
                                navController.navigate(AppRoutes.GROUP_DETAIL)
                            },
                            onGoToDataTab = { if (BuildConfig.IS_ADMIN) navigateTopLevel(AppRoutes.DATA) },
                            isAdmin = BuildConfig.IS_ADMIN
                        )
                    }

                    composable(AppRoutes.PHONE_DETAIL) {
                        CompatibilityDetailPane(
                            detail = selectedPhoneDetail,
                            compatiblePhones = compatibleSiblings,
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onEditPhone = { phone -> openPhoneEditor(phone) },
                            onToggleVerification = viewModel::togglePhoneVerification,
                            onSelectCompatiblePhone = { id -> viewModel.selectPhone(id) },
                            onOpenGroup = { groupId ->
                                viewModel.selectGroup(groupId)
                                navController.navigate(AppRoutes.GROUP_DETAIL)
                            }
                        )
                    }

                    composable(AppRoutes.REVERSE_SEARCH) {
                        ReverseSearchScreen(
                            query = groupSearchQuery,
                            groups = groupResults,
                            selectedGroup = selectedGroupDetail,
                            groupPhones = selectedGroupPhones,
                            onQueryChange = viewModel::onGroupSearchQueryChange,
                            onSelectGroup = { groupId, isTwoPane ->
                                viewModel.selectGroup(groupId)
                                if (!isTwoPane) {
                                    navController.navigate(AppRoutes.GROUP_DETAIL)
                                }
                            },
                            onCreateGroup = { if (BuildConfig.IS_ADMIN) openGroupEditor(null) },
                            onEditGroup = { group -> openGroupEditor(group) },
                            onAddPhoneToGroup = { groupId -> if (BuildConfig.IS_ADMIN) openPhoneEditor(null, groupId) },
                            onSelectPhone = { phoneId ->
                                viewModel.selectPhone(phoneId)
                                navController.navigate(AppRoutes.PHONE_DETAIL)
                            }
                        )
                    }

                    composable(AppRoutes.GROUP_DETAIL) {
                        GroupPhonesDetailPane(
                            group = selectedGroupDetail,
                            phones = selectedGroupPhones,
                            showBackButton = true,
                            onBack = { navController.popBackStack() },
                            onEditGroup = { group -> openGroupEditor(group) },
                            onAddPhoneToGroup = { groupId -> openPhoneEditor(null, groupId) },
                            onSelectPhone = { phoneId ->
                                viewModel.selectPhone(phoneId)
                                navController.navigate(AppRoutes.PHONE_DETAIL)
                            }
                        )
                    }

                    composable(AppRoutes.ASSISTANT) {
                        ChatScreen()
                    }

                    composable(AppRoutes.MANAGE) {
                        ManagementScreen(
                            manageQuery = manageQuery,
                            brandFilter = manageBrandFilter,
                            verificationFilter = manageVerificationFilter,
                            brands = brands,
                            phones = managePhones,
                            groupQuery = groupSearchQuery,
                            groups = groupResults,
                            onManageQueryChange = viewModel::onManageQueryChange,
                            onBrandFilterChange = viewModel::onManageBrandFilterChange,
                            onVerificationFilterChange = viewModel::onManageVerificationFilterChange,
                            onGroupQueryChange = viewModel::onGroupSearchQueryChange,
                            onAddPhone = { openPhoneEditor(null, null) },
                            onEditPhone = { phone -> openPhoneEditor(phone) },
                            onDeletePhone = { phone -> deletingPhone = phone },
                            onOpenPhoneDetail = { phoneId ->
                                viewModel.selectPhone(phoneId)
                                navController.navigate(AppRoutes.PHONE_DETAIL)
                            },
                            onAddGroup = { openGroupEditor(null) },
                            onEditGroup = { group -> openGroupEditor(group) },
                            onDeleteGroup = { group -> deletingGroup = group },
                            onOpenGroupDetail = { groupId ->
                                viewModel.selectGroup(groupId)
                                navController.navigate(AppRoutes.GROUP_DETAIL)
                            },
                            onDeleteAllData = { showClearAllConfirm = true }
                        )
                    }

                    composable(AppRoutes.DATA) {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        DataManagementScreen(
                            stats = stats,
                            isBusy = isBusy,
                            onImportCsv = {
                                importCsvLauncher.launch(arrayOf("text/*", "text/csv", "application/csv", "*/*"))
                            },
                            onImportJson = {
                                importJsonLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            },
                            onExportCsv = {
                                exportCsvLauncher.launch("ahmed_glass_models_$stamp.csv")
                            },
                            onExportJson = {
                                exportJsonLauncher.launch("ahmed_glass_models_$stamp.json")
                            },
                            onCreateBackup = {
                                createBackupLauncher.launch("ahmed_glass_backup_$stamp.json")
                            },
                            onRestoreBackup = {
                                restoreBackupLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            },
                            onClearDemoData = { showClearDemoConfirm = true },
                            onRestoreDemoData = viewModel::restoreDemoData
                        )
                    }
                }
            }
        }
    }

    if (showPhoneEditor) {
        PhoneEditorDialog(
            initialPhone = editingPhone,
            initialGroupId = preselectedGroupIdForNewPhone,
            existingBrands = brands,
            availableGroups = allGroupsForPicker,
            onCheckDuplicatePhone = viewModel::checkDuplicatePhone,
            onCheckDuplicateGroup = viewModel::checkDuplicateGroup,
            onCreateInlineGroup = { code, name, size, dim, shape, notes, onCreated ->
                viewModel.saveGroup(
                    existingId = null,
                    code = code,
                    name = name,
                    screenSizeInch = size,
                    dimensionsMm = dim,
                    glassShape = shape,
                    notes = notes,
                    onSuccess = onCreated
                )
            },
            onDelete = if (editingPhone != null) {
                { deletingPhone = editingPhone; showPhoneEditor = false }
            } else null,
            onSave = { brand, modelName, aliases, groupId, isVerified, note ->
                viewModel.savePhone(
                    existingId = editingPhone?.id,
                    brand = brand,
                    modelName = modelName,
                    aliases = aliases,
                    groupId = groupId,
                    isVerified = isVerified,
                    verificationNote = note
                ) {
                    showPhoneEditor = false
                    editingPhone = null
                }
            },
            onDismiss = {
                showPhoneEditor = false
                editingPhone = null
            }
        )
    }

    if (showGroupEditor) {
        GroupEditorDialog(
            initialGroup = editingGroup,
            onCheckDuplicateCode = viewModel::checkDuplicateGroup,
            onSave = { code, name, size, dim, shape, notes ->
                viewModel.saveGroup(
                    existingId = editingGroup?.id,
                    code = code,
                    name = name,
                    screenSizeInch = size,
                    dimensionsMm = dim,
                    glassShape = shape,
                    notes = notes
                ) {
                    showGroupEditor = false
                    editingGroup = null
                }
            },
            onDismiss = {
                showGroupEditor = false
                editingGroup = null
            }
        )
    }

    deletingPhone?.let { phone ->
        ConfirmDeleteDialog(
            title = "حذف موديل الهاتف",
            message = "هل تريد بالتأكيد حذف «${phone.brand} ${phone.modelName}»؟ لا يمكن التراجع عن هذه العملية.",
            onConfirm = {
                viewModel.deletePhone(phone.id) {
                    deletingPhone = null
                }
            },
            onDismiss = { deletingPhone = null }
        )
    }

    deletingGroup?.let { group ->
        ConfirmDeleteDialog(
            title = "حذف مجموعة التوافق",
            message = "سيتم حذف المجموعة «${group.code} — ${group.name}» وفك ارتباط الهواتف المرتبطة بها دون حذف الهواتف نفسها. هل تريد المتابعة؟",
            onConfirm = {
                viewModel.deleteGroupSafely(group.id) {
                    deletingGroup = null
                }
            },
            onDismiss = { deletingGroup = null }
        )
    }

    if (showClearAllConfirm) {
        ConfirmDeleteDialog(
            title = "حذف جميع البيانات",
            message = "سيتم حذف كل موديلات الهواتف وجميع مجموعات التوافق من قاعدة البيانات نهائياً. لا يمكن التراجع عن الحذف. هل تريد المتابعة؟",
            confirmText = "حذف الكل نهائياً",
            onConfirm = {
                viewModel.clearAllData()
                showClearAllConfirm = false
            },
            onDismiss = { showClearAllConfirm = false }
        )
    }

    if (showClearDemoConfirm) {
        ConfirmDeleteDialog(
            title = "حذف البيانات التجريبية",
            message = "سيتم حذف جميع الموديلات والمجموعات التجريبية فقط، مع الإبقاء على كل بيانات المحل التي أضفتها أو استوردتها.",
            confirmText = "حذف التجريبي",
            onConfirm = {
                viewModel.clearDemoData()
                showClearDemoConfirm = false
            },
            onDismiss = { showClearDemoConfirm = false }
        )
    }

    importPreview?.let { preview ->
        ImportPreviewDialog(
            preview = preview,
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::dismissImportPreview
        )
    }

    backupPreview?.let { preview ->
        BackupPreviewDialog(
            preview = preview,
            onConfirmRestore = viewModel::confirmRestoreBackup,
            onDismiss = viewModel::dismissBackupPreview
        )
    }
}
