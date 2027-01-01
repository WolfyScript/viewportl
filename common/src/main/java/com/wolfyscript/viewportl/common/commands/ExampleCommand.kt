package com.wolfyscript.viewportl.common.commands

import androidx.compose.runtime.Composable
import com.mojang.brigadier.CommandDispatcher
import com.wolfyscript.scafall.Scafall
import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.identifier.toKey
import com.wolfyscript.scafall.scheduler.Timer
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.example.CheckboxTest
import com.wolfyscript.viewportl.example.Counter
import com.wolfyscript.viewportl.example.CycleButtonTest
import com.wolfyscript.viewportl.example.LoadingTest
import com.wolfyscript.viewportl.example.PlayerFaceTest
import com.wolfyscript.viewportl.example.PopupTest
import com.wolfyscript.viewportl.example.ProgressBarTest
import com.wolfyscript.viewportl.example.ScrollListTest
import com.wolfyscript.viewportl.example.SimpleNavigation
import com.wolfyscript.viewportl.example.SelectionListTest
import com.wolfyscript.viewportl.example.SliderTest
import com.wolfyscript.viewportl.example.SlotGridTest
import com.wolfyscript.viewportl.example.SlotInputTest
import com.wolfyscript.viewportl.example.TabBarTest
import com.wolfyscript.viewportl.example.TextFieldTest
import com.wolfyscript.viewportl.example.TooltipTest
import com.wolfyscript.viewportl.identifier.viewportl
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.IdentifierArgument
import net.minecraft.commands.suggestions.SuggestionProviders

object ExampleCommand {

    private const val EXAMPLE_ID_ARG = "example_id"

    private val examples: Map<Key, @Composable () -> Unit> = mapOf(
        Key.viewportl("counter") to { Counter() },
        Key.viewportl("slot_input") to { SlotInputTest() },
        Key.viewportl("slot_grid") to { SlotGridTest() },
        Key.viewportl("simple_navigation") to { SimpleNavigation() },
        Key.viewportl("scroll_list") to { ScrollListTest() },
        Key.viewportl("text_field") to { TextFieldTest() },
        Key.viewportl("selection_list") to { SelectionListTest() },
        Key.viewportl("slider") to { SliderTest() },
        Key.viewportl("checkbox_test") to { CheckboxTest() },
        Key.viewportl("cycle_button") to { CycleButtonTest() },
        Key.viewportl("tab_bar") to { TabBarTest() },
        Key.viewportl("tooltip_test") to { TooltipTest() },
        Key.viewportl("progress_bar") to { ProgressBarTest() },
        Key.viewportl("loading") to { LoadingTest() },
        Key.viewportl("popup") to { PopupTest() },
        Key.viewportl("player_face") to { PlayerFaceTest() },
    )

    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(
            Commands.literal("viewportl").then(
                Commands.literal("example")
                    .then(
                        Commands.argument(EXAMPLE_ID_ARG, IdentifierArgument.id()).executes { ctx ->
                            val viewportl = Viewportl.get()
                            val executor = ctx.source.player ?: return@executes 0
                            val exampleId = IdentifierArgument.getId(ctx, EXAMPLE_ID_ARG).toKey()

                            Scafall.get().scheduler.async(Scafall.get(), timer = Timer.amount(1, 0)) {
                                val runtime = viewportl.server!!.guiManager.getViewRuntime(executor.uuid)
                                runtime.addViewer(executor.uuid)
                                runtime.setContent(examples[exampleId] ?: {})
                                runtime.open()
                            }

                            return@executes 1
                        }.suggests(SuggestionProviders.serverOnly { server, context, builder ->
                            for (key in examples.keys) {
                                builder.suggest(key.toString())
                            }
                            return@serverOnly builder.buildFuture()
                        })
                    )
            )
        )
    }

}