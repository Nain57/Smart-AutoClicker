package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import android.content.Context
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType
import javax.inject.Inject

/** Creates a new action of the edited event, with the default values from configuration. */
class CreateNewActionUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
) {

    /**
     * @param context the Android Context, for the default action name.
     * @param type the type of action to create.
     */
    operator fun invoke(context: Context, type: ActionType): Action {
        val builder = editionRepository.editedItemsBuilder

        return when (type) {
            ActionType.CLICK -> builder.createNewClick(context)
            ActionType.GESTURE -> builder.createNewGesture(context)
            ActionType.PAUSE -> builder.createNewPause(context)
            ActionType.SET_TEXT -> builder.createNewSetText(context)
            ActionType.SYSTEM -> builder.createNewSystemAction(context)
            ActionType.CHANGE_COUNTER -> builder.createNewChangeCounter(context)
            ActionType.TOGGLE_EVENT -> builder.createNewToggleEvent(context)
            ActionType.NOTIFICATION -> builder.createNewNotification(context)
            ActionType.INTENT -> builder.createNewIntent(context)
        }
    }
}