/*
 * Copyright (C) 2026 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntriesBuilder
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.entry
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.MonitoredViewsManager
import com.buzbuz.smartautoclicker.core.common.tutorial.ui.LocalMonitoredViewsManager
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief.SmartActionsBriefDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief.SmartActionsBriefScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.changecounter.ChangeCounterDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.changecounter.ChangeCounterScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click.ClickDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click.ClickScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click.position.ClickPositionSelectorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click.position.ClickPositionSelectorScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.GestureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.GestureScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.editor.GestureEditorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.editor.GestureEditorScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset.GestureOffsetDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset.GestureOffsetScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.IntentDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.IntentScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.activities.ActivitySelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.activities.ActivitySelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.component.ComponentSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.component.ComponentSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.extras.ExtraConfigDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.extras.ExtraConfigScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.flags.FlagsSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.flags.FlagsSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy.SmartActionsLegacyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy.SmartActionsLegacyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.notification.NotificationDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.notification.NotificationScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pause.PauseDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pause.PauseScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionTypeSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionTypeSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.settext.SetTextDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.settext.SetTextScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.system.SystemActionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.system.SystemActionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent.EventTogglesDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent.EventTogglesScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent.ToggleEventDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent.ToggleEventScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.intent.IntentActionsSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.intent.IntentActionsSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.message.ThirdPartyMessageSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.message.ThirdPartyMessageSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.areaselector.ConditionAreaSelectorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.areaselector.ConditionAreaSelectorScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.brief.ScreenConditionsBriefDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.brief.ScreenConditionsBriefScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color.ColorConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color.ColorConditionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.ConditionConnectorDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.connector.ConditionConnectorScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.InvalidConditionExpressionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.expression.InvalidConditionExpressionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color.capture.ColorCaptureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.color.capture.ColorCaptureScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image.CaptureDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image.CaptureScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image.ImageConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.image.ImageConditionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.number.NumberConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.number.NumberConditionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ScreenConditionSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ScreenConditionSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ConditionTypeSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.selection.ConditionTypeSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.text.TextConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.text.TextConditionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.BroadcastReceivedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.BroadcastReceivedConditionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.system.SystemEventSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.system.SystemEventSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.counter.CounterReachedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.counter.CounterReachedConditionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.timer.TimerReachedConditionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.timer.TimerReachedConditionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.action.ActionCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.action.ActionCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition.ConditionCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition.ConditionCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.event.EventCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.event.EventCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.eventgroup.EventGroupCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.eventgroup.EventGroupCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action.FixActionsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action.FixActionsCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition.FixConditionsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition.FixConditionsCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event.FixEventsCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event.FixEventsCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.eventchildren.FixEventChildrenCopyDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.eventchildren.FixEventChildrenCopyScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.config.CountersConfigDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.config.CountersConfigScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.creation.CounterCreationDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.creation.CounterCreationScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference.CounterReferenceDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference.CounterReferenceScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.selection.CounterSelectionScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event.EventDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.event.EventScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.config.EventGroupDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.config.EventGroupScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.MainMenuDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.mainmenu.MainMenuScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ScenarioDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.ScenarioScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.move.MoveEventGroupDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.move.MoveEventGroupScreen
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.debugview.DebugViewSettingsDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more.debugview.DebugViewSettingsScreen

import javax.inject.Inject

/** The UI of the overlay destinations of the smart scenario configuration. */
internal class SmartConfigOverlayEntries @Inject constructor(
    private val backStack: OverlayBackStack,
    private val monitoredViewsManager: MonitoredViewsManager,
) : OverlayEntries {

    override fun OverlayEntriesBuilder.register() {
        entry<MainMenuDestination> { destination ->
            SmartConfigEntry {
                MainMenuScreen(backStack = backStack, onStopClicked = destination.onStopClicked)
            }
        }
        entry<ScenarioDestination> { destination ->
            SmartConfigEntry {
                ScenarioScreen(backStack = backStack, destination = destination)
            }
        }
        entry<DebugViewSettingsDestination> {
            SmartConfigEntry {
                DebugViewSettingsScreen(backStack = backStack)
            }
        }
        entry<CountersConfigDestination> {
            SmartConfigEntry {
                CountersConfigScreen(backStack = backStack)
            }
        }
        entry<CounterCreationDestination> {
            SmartConfigEntry {
                CounterCreationScreen(backStack = backStack)
            }
        }
        entry<CounterReferenceDestination> { destination ->
            SmartConfigEntry {
                CounterReferenceScreen(backStack = backStack, destination = destination)
            }
        }
        entry<CounterSelectionDestination> { destination ->
            SmartConfigEntry {
                CounterSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<EventDestination> {
            SmartConfigEntry {
                EventScreen(backStack = backStack)
            }
        }
        entry<EventGroupDestination> {
            SmartConfigEntry {
                EventGroupScreen(backStack = backStack)
            }
        }
        entry<MoveEventGroupDestination> { destination ->
            SmartConfigEntry {
                MoveEventGroupScreen(backStack = backStack, destination = destination)
            }
        }
        entry<EventCopyDestination> { destination ->
            SmartConfigEntry {
                EventCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<EventGroupCopyDestination> { destination ->
            SmartConfigEntry {
                EventGroupCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ConditionCopyDestination> { destination ->
            SmartConfigEntry {
                ConditionCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<CaptureDestination> { destination ->
            SmartConfigEntry {
                CaptureScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ColorCaptureDestination> { destination ->
            SmartConfigEntry {
                ColorCaptureScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ConditionAreaSelectorDestination> { destination ->
            SmartConfigEntry {
                ConditionAreaSelectorScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ConditionConnectorDestination> { destination ->
            SmartConfigEntry {
                ConditionConnectorScreen(backStack = backStack, destination = destination)
            }
        }
        entry<InvalidConditionExpressionDestination> { destination ->
            SmartConfigEntry {
                InvalidConditionExpressionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ScreenConditionsBriefDestination> {
            SmartConfigEntry {
                ScreenConditionsBriefScreen(backStack = backStack)
            }
        }
        entry<SmartActionsBriefDestination> {
            SmartConfigEntry {
                SmartActionsBriefScreen(backStack = backStack)
            }
        }
        entry<SmartActionsLegacyDestination> {
            SmartConfigEntry {
                SmartActionsLegacyScreen(backStack = backStack)
            }
        }
        entry<ActionTypeSelectionDestination> { destination ->
            SmartConfigEntry {
                ActionTypeSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ActionCopyDestination> { destination ->
            SmartConfigEntry {
                ActionCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<FixActionsCopyDestination> { destination ->
            SmartConfigEntry {
                FixActionsCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<FixConditionsCopyDestination> { destination ->
            SmartConfigEntry {
                FixConditionsCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<FixEventsCopyDestination> { destination ->
            SmartConfigEntry {
                FixEventsCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<FixEventChildrenCopyDestination> { destination ->
            SmartConfigEntry {
                FixEventChildrenCopyScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ChangeCounterDestination> {
            SmartConfigEntry {
                ChangeCounterScreen(backStack = backStack)
            }
        }
        entry<ClickDestination> {
            SmartConfigEntry {
                ClickScreen(backStack = backStack)
            }
        }
        entry<ClickPositionSelectorDestination> { destination ->
            SmartConfigEntry {
                ClickPositionSelectorScreen(backStack = backStack, destination = destination)
            }
        }
        entry<GestureDestination> {
            SmartConfigEntry {
                GestureScreen(backStack = backStack)
            }
        }
        entry<GestureEditorDestination> { destination ->
            SmartConfigEntry {
                GestureEditorScreen(backStack = backStack, destination = destination)
            }
        }
        entry<GestureOffsetDestination> { destination ->
            SmartConfigEntry {
                GestureOffsetScreen(backStack = backStack, destination = destination)
            }
        }
        entry<IntentDestination> {
            SmartConfigEntry {
                IntentScreen(backStack = backStack)
            }
        }
        entry<ActivitySelectionDestination> { destination ->
            SmartConfigEntry {
                ActivitySelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ComponentSelectionDestination> { destination ->
            SmartConfigEntry {
                ComponentSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ExtraConfigDestination> {
            SmartConfigEntry {
                ExtraConfigScreen(backStack = backStack)
            }
        }
        entry<FlagsSelectionDestination> { destination ->
            SmartConfigEntry {
                FlagsSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<IntentActionsSelectionDestination> { destination ->
            SmartConfigEntry {
                IntentActionsSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ThirdPartyMessageSelectionDestination> { destination ->
            SmartConfigEntry {
                ThirdPartyMessageSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<SystemEventSelectionDestination> { destination ->
            SmartConfigEntry {
                SystemEventSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<NotificationDestination> {
            SmartConfigEntry {
                NotificationScreen(backStack = backStack)
            }
        }
        entry<PauseDestination> {
            SmartConfigEntry {
                PauseScreen(backStack = backStack)
            }
        }
        entry<SetTextDestination> {
            SmartConfigEntry {
                SetTextScreen(backStack = backStack)
            }
        }
        entry<SystemActionDestination> {
            SmartConfigEntry {
                SystemActionScreen(backStack = backStack)
            }
        }
        entry<ToggleEventDestination> {
            SmartConfigEntry {
                ToggleEventScreen(backStack = backStack)
            }
        }
        entry<EventTogglesDestination> { destination ->
            SmartConfigEntry {
                EventTogglesScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ScreenConditionSelectionDestination> { destination ->
            SmartConfigEntry {
                ScreenConditionSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ConditionTypeSelectionDestination> { destination ->
            SmartConfigEntry {
                ConditionTypeSelectionScreen(backStack = backStack, destination = destination)
            }
        }
        entry<ImageConditionDestination> {
            SmartConfigEntry {
                ImageConditionScreen(backStack = backStack)
            }
        }
        entry<ColorConditionDestination> {
            SmartConfigEntry {
                ColorConditionScreen(backStack = backStack)
            }
        }
        entry<NumberConditionDestination> {
            SmartConfigEntry {
                NumberConditionScreen(backStack = backStack)
            }
        }
        entry<TextConditionDestination> {
            SmartConfigEntry {
                TextConditionScreen(backStack = backStack)
            }
        }
        entry<TimerReachedConditionDestination> {
            SmartConfigEntry {
                TimerReachedConditionScreen(backStack = backStack)
            }
        }
        entry<BroadcastReceivedConditionDestination> {
            SmartConfigEntry {
                BroadcastReceivedConditionScreen(backStack = backStack)
            }
        }
        entry<CounterReachedConditionDestination> {
            SmartConfigEntry {
                CounterReachedConditionScreen(backStack = backStack)
            }
        }
    }

    @Composable
    private fun SmartConfigEntry(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalMonitoredViewsManager provides monitoredViewsManager, content = content)
    }
}
