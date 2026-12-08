package br.com.qquadros.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.qquadros.QQuadrosApp
import br.com.qquadros.ui.customdevice.AddCustomDeviceScreen
import br.com.qquadros.ui.customdevice.AddCustomDeviceViewModel
import br.com.qquadros.ui.customdevice.CustomDevicesListScreen
import br.com.qquadros.ui.designer.BoardDesignerScreen
import br.com.qquadros.ui.designer.BoardDesignerViewModel
import br.com.qquadros.ui.legend.LegendEditorScreen
import br.com.qquadros.ui.legend.LegendsListScreen
import br.com.qquadros.ui.legend.LegendsViewModel
import br.com.qquadros.ui.photo.FullScreenPhotoScreen
import br.com.qquadros.ui.projects.ProjectsScreen
import br.com.qquadros.ui.projects.ProjectsViewModel
import br.com.qquadros.ui.scanner.QRScannerScreen
import br.com.qquadros.ui.settings.SettingsScreen
import br.com.qquadros.ui.specifications.IconPickerScreen
import br.com.qquadros.ui.specifications.SpecificationEditorScreen
import br.com.qquadros.ui.specifications.SpecificationsListScreen
import br.com.qquadros.ui.specifications.SpecificationsViewModel
import br.com.qquadros.ui.templates.TemplatesScreen
import br.com.qquadros.ui.templates.TemplatesViewModel

@Composable
fun QQuadrosNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val app = QQuadrosApp.instance
    NavHost(navController = navController, startDestination = Routes.PROJECTS) {
        composable(Routes.PROJECTS) { entry ->
            val vm = remember { ProjectsViewModel(app.repository) }
            val templateId by entry.savedStateHandle.getStateFlow<String>("template_id", "").collectAsState()
            ProjectsScreen(
                vm = vm,
                onOpenProject = { id -> navController.navigate(Routes.designer(id)) },
                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenCustomDevices = { navController.navigate(Routes.CUSTOM_DEVICE_LIST) },
                onOpenScanner = { navController.navigate(Routes.QR_SCANNER) },
                pendingTemplateId = templateId,
                onTemplateConsumed = { entry.savedStateHandle["template_id"] = "" }
            )
        }
        composable(
            Routes.DESIGNER,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val pid = entry.arguments?.getString("projectId").orEmpty()
            val vm = remember(pid) { BoardDesignerViewModel(app.repository, app.preferences, pid) }
            val qrResult by entry.savedStateHandle.getStateFlow<String>("qr_result", "").collectAsState()
            LaunchedEffect(qrResult) {
                if (qrResult.isNotBlank()) {
                    vm.importSceneFromJson(qrResult)
                    entry.savedStateHandle["qr_result"] = ""
                }
            }
            BoardDesignerScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onSpecifications = { navController.navigate(Routes.specifications(pid)) },
                onLegends = { navController.navigate(Routes.legends(pid)) },
                onScanner = { navController.navigate(Routes.QR_SCANNER) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(
            Routes.SPECIFICATIONS,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val pid = entry.arguments?.getString("projectId").orEmpty()
            val vm = remember(pid) { SpecificationsViewModel(app.repository, pid) }
            SpecificationsListScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.specEditor(pid, "new")) },
                onEdit = { specId -> navController.navigate(Routes.specEditor(pid, specId)) }
            )
        }
        composable(
            Routes.SPECIFICATION_EDITOR,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("specId") { type = NavType.StringType }
            )
        ) { entry ->
            val pid = entry.arguments?.getString("projectId").orEmpty()
            val specId = entry.arguments?.getString("specId").orEmpty()
            val vm = remember(pid, specId) { SpecificationsViewModel(app.repository, pid) }
            SpecificationEditorScreen(
                vm = vm,
                specId = specId,
                onBack = { navController.popBackStack() },
                onPickIcon = { navController.navigate(Routes.iconPicker("spec_$specId")) }
            )
        }
        composable(
            Routes.ICON_PICKER,
            arguments = listOf(navArgument("target") { type = NavType.StringType })
        ) {
            IconPickerScreen(
                onBack = { navController.popBackStack() },
                onPick = { icon ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("icon", icon)
                    navController.popBackStack()
                }
            )
        }
        composable(
            Routes.LEGENDS,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { entry ->
            val pid = entry.arguments?.getString("projectId").orEmpty()
            val vm = remember(pid) { LegendsViewModel(app.repository, pid) }
            LegendsListScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.legendEditor(pid, "new")) },
                onEdit = { id -> navController.navigate(Routes.legendEditor(pid, id)) }
            )
        }
        composable(
            Routes.LEGEND_EDITOR,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
                navArgument("legendId") { type = NavType.StringType }
            )
        ) { entry ->
            val pid = entry.arguments?.getString("projectId").orEmpty()
            val legendId = entry.arguments?.getString("legendId").orEmpty()
            val vm = remember(pid) { LegendsViewModel(app.repository, pid) }
            LegendEditorScreen(
                vm = vm,
                legendId = legendId,
                onBack = { navController.popBackStack() },
                onPickIcon = { navController.navigate(Routes.iconPicker("legend_$legendId")) }
            )
        }
        composable(Routes.CUSTOM_DEVICE_LIST) {
            CustomDevicesListScreen(
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(Routes.customDeviceEditor("new")) },
                onEdit = { id -> navController.navigate(Routes.customDeviceEditor(id)) }
            )
        }
        composable(
            Routes.CUSTOM_DEVICE_EDITOR,
            arguments = listOf(navArgument("deviceId") { type = NavType.StringType })
        ) { entry ->
            val deviceId = entry.arguments?.getString("deviceId").orEmpty()
            val vm = remember(deviceId) { AddCustomDeviceViewModel(app.repository, deviceId) }
            AddCustomDeviceScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.QR_SCANNER) {
            QRScannerScreen(
                onBack = { navController.popBackStack() },
                onScanned = { result ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("qr_result", result)
                    navController.popBackStack()
                }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                prefs = app.preferences,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.TEMPLATES) {
            val vm = remember { TemplatesViewModel(app.repository) }
            TemplatesScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onUse = { template ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("template_id", template.id)
                    navController.popBackStack()
                }
            )
        }
        composable(
            Routes.FULL_SCREEN_PHOTO,
            arguments = listOf(navArgument("path") { type = NavType.StringType })
        ) { entry ->
            val path = entry.arguments?.getString("path").orEmpty()
            FullScreenPhotoScreen(path = path, onBack = { navController.popBackStack() })
        }
    }
}
