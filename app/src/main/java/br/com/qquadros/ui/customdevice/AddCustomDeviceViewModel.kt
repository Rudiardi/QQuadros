package br.com.qquadros.ui.customdevice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.qquadros.data.repo.ProjectRepository
import br.com.qquadros.domain.model.ContactPoint
import br.com.qquadros.domain.model.CustomDeviceTemplate
import br.com.qquadros.domain.model.DeviceCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AddCustomDeviceViewModel(
    private val repository: ProjectRepository,
    private val deviceId: String
) : ViewModel() {

    val name = MutableStateFlow("")
    val brand = MutableStateFlow("")
    val model = MutableStateFlow("")
    val modules = MutableStateFlow(1)
    val ratedCurrent = MutableStateFlow(16)
    val description = MutableStateFlow("")
    val color = MutableStateFlow("#F3F5F8")
    val category = MutableStateFlow(DeviceCategory.CUSTOM)
    val photoPath = MutableStateFlow<String?>(null)
    val contacts = MutableStateFlow<List<ContactPoint>>(emptyList())
    private val loadedId = MutableStateFlow<String?>(null)
    val saved = MutableStateFlow(false)

    init { load() }

    private fun load() {
        if (deviceId == "new") return
        viewModelScope.launch {
            val device = repository.getCustomDevice(deviceId) ?: return@launch
            name.value = device.name; brand.value = device.brand; model.value = device.model
            modules.value = device.modules; ratedCurrent.value = device.ratedCurrent
            description.value = device.description; color.value = device.color
            category.value = device.category; photoPath.value = device.photoPath
            contacts.value = device.contactPoints; loadedId.value = device.id
        }
    }

    fun setContacts(list: List<ContactPoint>) { contacts.value = list }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val device = CustomDeviceTemplate(
                id = loadedId.value ?: java.util.UUID.randomUUID().toString(),
                name = name.value.ifBlank { "Dispositivo personalizado" },
                modules = modules.value,
                photoPath = photoPath.value,
                contactPoints = contacts.value,
                brand = brand.value,
                model = model.value,
                ratedCurrent = ratedCurrent.value,
                description = description.value,
                category = category.value,
                color = color.value
            )
            repository.upsertCustomDevice(device)
            saved.value = true
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val id = loadedId.value ?: return onDone()
        viewModelScope.launch { repository.deleteCustomDevice(id); onDone() }
    }
}
