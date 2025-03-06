package ru.relabs.kurjer.domain.useCases

import android.location.Location
import ru.relabs.kurjer.BuildConfig
import ru.relabs.kurjer.data.database.entities.ReportQueryItemEntity
import ru.relabs.kurjer.data.database.entities.ReportQueryItemEntranceData
import ru.relabs.kurjer.domain.controllers.TaskEvent
import ru.relabs.kurjer.domain.controllers.TaskEventController
import ru.relabs.kurjer.domain.mappers.ReportEntranceSelectionMapper
import ru.relabs.kurjer.domain.models.GPSCoordinatesModel
import ru.relabs.kurjer.domain.models.Task
import ru.relabs.kurjer.domain.models.TaskItem
import ru.relabs.kurjer.domain.models.address
import ru.relabs.kurjer.domain.models.id
import ru.relabs.kurjer.domain.models.needPhoto
import ru.relabs.kurjer.domain.models.taskId
import ru.relabs.kurjer.domain.repositories.QueryRepository
import ru.relabs.kurjer.domain.repositories.SettingsRepository
import ru.relabs.kurjer.domain.repositories.TaskRepository
import ru.relabs.kurjer.domain.storage.AuthTokenStorage
import ru.relabs.kurjer.domain.storage.CurrentUserStorage
import ru.relabs.kurjer.utils.CustomLog
import ru.relabs.kurjer.utils.calculateDistance
import java.util.Date
import kotlin.math.roundToInt

class ReportUseCase(
    private val taskRepository: TaskRepository,
    private val queryRepository: QueryRepository,
    private val tokenStorage: AuthTokenStorage,
    private val settingsRepository: SettingsRepository,
    private val taskEventController: TaskEventController,
    private val userStorage: CurrentUserStorage
) {

    suspend fun createReport(
        task: Task,
        taskItem: TaskItem,
        location: Location?,
        batteryLevel: Float,
        isCloseTaskRequired: Boolean,
        isRejected: Boolean,
        rejectReason: String
    ) {
        val result = taskRepository.getTaskItemResult(taskItem)
        val distance = location?.let {
            calculateDistance(
                location.latitude,
                location.longitude,
                taskItem.address.lat.toDouble(),
                taskItem.address.long.toDouble()
            )
        } ?: Int.MAX_VALUE.toDouble()

        val reportItem = ReportQueryItemEntity(
            0,
            taskItem.id.id,
            task.id.id,
            taskItem.address.id.id,
            getReportLocation(location),
            Date(),
            "ver${BuildConfig.VERSION_CODE} ${result?.description}" ,
            when (taskItem) {
                is TaskItem.Common -> taskItem.entrancesData.map {
                    val en = it.number
                    val resultData = result?.entrances?.firstOrNull { it.entranceNumber == en }
                    ReportQueryItemEntranceData(
                        en.number,
                        (resultData?.selection?.let { ReportEntranceSelectionMapper.toBits(it) }
                            ?: 0),
                        resultData?.userDescription ?: "",
                        resultData?.isPhotoRequired ?: it.photoRequired
                    )
                }

                is TaskItem.Firm -> emptyList()
            },
            tokenStorage.getToken() ?: "",
            (batteryLevel * 100).roundToInt(),
            isCloseTaskRequired,
            distance.toInt(),
            taskItem.closeRadius,
            settingsRepository.isCloseRadiusRequired,
            isRejected,
            rejectReason,
            when (taskItem) {
                is TaskItem.Common -> 1
                is TaskItem.Firm -> 2
            },
            isPhotoRequired = result?.isPhotoRequired ?: taskItem.needPhoto
        )
        CustomLog.writeToFile("Report saved to database")
        CustomLog.writeToFile(
            "User: ${userStorage.getCurrentUserLogin()}  " +
                    "Task id = ${reportItem.taskId}, " +
                    "task item id = ${reportItem.taskItemId}, GPS = ${reportItem.gps.lat} ${reportItem.gps.long} ${reportItem.gps.time}, " +
                    "radiusRequired = ${reportItem.radiusRequired}, allowed distance = ${reportItem.allowedDistance}, distance = ${reportItem.closeDistance}"
        )

        queryRepository.createTaskItemReport(reportItem)

        if (isCloseTaskRequired) {
            taskRepository.closeTaskItem(taskItem.id)
            taskEventController.send(TaskEvent.TaskItemClosed(taskItem.id))
            if (taskRepository.isTaskCloseRequired(taskItem.taskId)) {
                taskRepository.closeTaskById(taskItem.taskId.id)
                taskEventController.send(TaskEvent.TaskClosed(taskItem.taskId))
            }
        }
    }

    private fun getReportLocation(location: Location?) = when (location) {
        null -> GPSCoordinatesModel(0.0, 0.0, Date(0))
        else -> GPSCoordinatesModel(location.latitude, location.longitude, Date(location.time))
    }
}