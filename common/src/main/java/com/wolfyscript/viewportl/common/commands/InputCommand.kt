package com.wolfyscript.viewportl.common.commands

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import com.wolfyscript.scafall.Scafall
import com.wolfyscript.scafall.wrappers.minecraft.wrap
import com.wolfyscript.viewportl.Viewportl
import com.wolfyscript.viewportl.runtime.SlotInputTarget
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.StringArgument
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion
import net.minecraft.commands.suggestions.SuggestionProviders
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.network.ServerCommandSuggestionsProvider

object InputCommand {

    private const val INPUT_ARG = "input"

    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(
            Commands.literal("io")
                .then(
                    Commands.argument(INPUT_ARG, StringArgument.string())
                    .executes { ctx ->

                        val viewportl = Viewportl.get()
                        val executor = ctx.source.player ?: return@executes 0
                        val args = StringArgument.getString(ctx, INPUT_ARG)

                        viewportl.server?.guiManager?.getViewRuntime(executor.uuid)?.let { runtime ->
                            (runtime.views[executor.uuid] as? SlotInputTarget)?.let { target ->
                                Scafall.get().scheduler.sync(Scafall.get()) {
                                    target.onTextInput?.run(
                                        executor.wrap(),
                                        runtime,
                                        args,
                                        args.split(" ").toTypedArray()
                                    )
                                    target.onTextInput = null
                                    target.onTextInputTabComplete = null
                                    // TODO: reopen view
                                }
                            }
                        }
                        return@executes 1
                    }
                    .suggests(SuggestionProviders.serverOnly { server, ctx, builder ->
                        val viewportl = Viewportl.get()
                        val executor = ctx.source.entity() as? ServerPlayer ?: return@serverOnly builder.buildFuture()
                        val args = StringArgument.getString(ctx, INPUT_ARG)

                        viewportl.server?.guiManager?.getViewRuntime(executor.uuid)?.let { runtime ->
                            (runtime.views[executor.uuid] as? SlotInputTarget)?.onTextInputTabComplete?.apply(
                                executor.wrap(),
                                runtime,
                                args,
                                args.split(" ").toTypedArray()
                            )
                        }
                        return@serverOnly builder.buildFuture()
                    }))
        )
    }

}