package br.com.qquadros.ui.nav

object Routes {
    const val PROJECTS = "projects"
    const val DESIGNER = "designer/{projectId}"
    const val SPECIFICATIONS = "specifications/{projectId}"
    const val SPECIFICATION_EDITOR = "spec_editor/{projectId}/{specId}"
    const val ICON_PICKER = "icon_picker/{target}"
    const val LEGENDS = "legends/{projectId}"
    const val LEGEND_EDITOR = "legend_editor/{projectId}/{legendId}"
    const val CUSTOM_DEVICE_LIST = "custom_devices"
    const val CUSTOM_DEVICE_EDITOR = "custom_device_editor/{deviceId}"
    const val QR_SCANNER = "qr_scanner"
    const val SETTINGS = "settings"
    const val TEMPLATES = "templates"
    const val FULL_SCREEN_PHOTO = "photo/{path}"
    const val ROADMAP = "roadmap"
    const val WHATS_NEW = "whats_new"

    fun designer(projectId: String) = "designer/$projectId"
    fun specifications(projectId: String) = "specifications/$projectId"
    fun specEditor(projectId: String, specId: String) = "spec_editor/$projectId/$specId"
    fun iconPicker(target: String) = "icon_picker/$target"
    fun legends(projectId: String) = "legends/$projectId"
    fun legendEditor(projectId: String, legendId: String) = "legend_editor/$projectId/$legendId"
    fun customDeviceEditor(deviceId: String) = "custom_device_editor/$deviceId"
    fun fullScreenPhoto(path: String) = "photo/$path"
}
