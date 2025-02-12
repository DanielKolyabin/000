package ru.relabs.kurjer.presentation.storageList

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.relabs.kurjer.domain.models.TaskId
import ru.relabs.kurjer.presentation.RootScreen

object StorageListEffects {

    fun effectCollectTasks(taskIds: List<TaskId>): StorageListEffect = { c, s ->
        coroutineScope {
            launch {
                c.taskUseCase.watchTasks(taskIds).map { list ->
                    list.map { StorageListState.TaskWrapper(it, c.storageReportUseCase.isStorageReportActuallyRequired(it)) }
                }
                    .collect { messages.send(StorageListMessages.msgTasksLoaded(it)) }
            }
        }
    }

    fun effectNavigateBack(): StorageListEffect = { c, s ->
        withContext(Dispatchers.Main) {
            c.router.exit()
        }
    }

    fun navigateStorageScreen(taskIds: List<TaskId>): StorageListEffect = { c, s ->
        withContext(Dispatchers.Main) { c.router.navigateTo(RootScreen.storageReportScreen(taskIds)) }
    }
}