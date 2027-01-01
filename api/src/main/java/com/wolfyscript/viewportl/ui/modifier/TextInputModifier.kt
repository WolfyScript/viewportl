package com.wolfyscript.viewportl.ui.modifier

import com.wolfyscript.scafall.identifier.Key
import com.wolfyscript.scafall.registry.Registry
import com.wolfyscript.viewportl.identifier.viewportl
import com.wolfyscript.viewportl.network.ValueTypes
import com.wolfyscript.viewportl.runtime.ClientLocalViewBackend
import com.wolfyscript.viewportl.runtime.ClientRemoteViewBackend
import com.wolfyscript.viewportl.ui.LayoutNode
import com.wolfyscript.viewportl.ui.SyncSlot
import com.wolfyscript.viewportl.ui.ValueProvider
import com.wolfyscript.viewportl.ui.text.TextFieldColors
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier

/**
 * Applies the [textInput][TextInputModifier] modifier with the given [data] to the stack.
 *
 * Use the [TextField][com.wolfyscript.viewportl.foundation.TextField] composable instead,
 * which composes this modifier with the text rendering and focus handling.
 */
fun ModifierStackBuilder.textInput(data: TextInputModifier): ModifierStackBuilder {
    return push(ModifierTypes.textInput.resolveOrThrow().createTypedModifier(data))
}

/**
 * A synced text-input modifier that turns a layout node into an editable text field.
 */
interface TextInputModifier : ModifierData<TextInputModifierNode>, SyncedModifierData<TextInputModifierNode>, CustomPacketPayload {

    /**
     * the synced text of the field
     */
    val value: SyncSlot<String>

    /**
     * the synced text drawn while the field is empty
     */
    val placeholder: SyncSlot<String>

    /**
     * the maximum text length in characters. Inserts that would exceed the limit are rejected.
     */
    val maxLength: Int

    /**
     * whether the field accepts input at all (a disabled field is not focused)
     */
    val enabled: Boolean

    /**
     * whether the text is drawn masked (password-style)
     */
    val readOnly: Boolean

    val masked: Boolean

    /**
     * the field's styling colors
     */
    val colors: TextFieldColors

    /**
     * the callback invoked when the field is submitted (enter pressed). server-side only
     */
    val onSubmit: (() -> Unit)?

    /**
     * the callback invoked with the new text whenever the field is edited. server-side only
     */
    val onValueChange: (String) -> Unit

    /**
     * the callback invoked with the new focus state when the client reports a focus change (see [OP_SET_FOCUS]/[OP_CLEAR_FOCUS]); server-side only
     */
    val onFocusChanged: ((Boolean) -> Unit)?

    companion object {

        val ID: Identifier = Key.viewportl("modifier/text_input").toMc()
        val TYPE: CustomPacketPayload.Type<TextInputModifier> = CustomPacketPayload.Type(ID)

        /**
         * Input operation ids (see [InvokeTextInput][com.wolfyscript.viewportl.network.InvokeTextInput]).
         */
        const val OP_INSERT = 0
        const val OP_BACKSPACE = 1
        const val OP_DELETE = 2
        const val OP_SUBMIT = 3

        /**
         * Focus operations: the client reports that the field gained/lost the keyboard focus
         * (see [TextInputModifierNode.setFocus]), which invokes [onFocusChanged] server-side.
         */
        const val OP_SET_FOCUS = 4
        const val OP_CLEAR_FOCUS = 5

        /**
         * Factory for the client-side node variant
         *
         * TODO: Create a general purpose modifier factory
         */
        @Volatile
        var clientNodeFactory: ((TextInputModifierDataImpl, LayoutNode) -> TextInputModifierNode)? = null

        val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, TextInputModifier> = StreamCodec.composite(
            SyncSlot.codec(ValueTypes.STRING), { it.value },
            SyncSlot.codec(ValueTypes.STRING), { it.placeholder },
            ByteBufCodecs.VAR_INT, { it.maxLength },
            ByteBufCodecs.BOOL, { it.enabled },
            ByteBufCodecs.BOOL, { it.readOnly },
            ByteBufCodecs.BOOL, { it.masked },
            TextFieldColors.STREAM_CODEC, { it.colors },
        ) { value, placeholder, maxLength, enabled, readOnly, masked, colors ->
            TextInputModifierDataImpl(value, placeholder, maxLength, enabled, readOnly, masked, colors, null, {}) {}
        }

    }

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

}

/**
 * The [ModifierNode] part of the [TextInputModifier]
 *
 * The node is not drawn itself — the [TextFieldContentModifier] of the [com.wolfyscript.viewportl.foundation.TextField]'s inner
 * box renders the text, the selection, the placeholder and the caret from this node's state.
 *
 * This is the server-side node contract: composition produces it (see
 * [TextInputModifierDataImpl.create]) and it applies the edit/focus operations reported by
 * the client. The client environment instead produces a client-side variant (see
 * `ClientTextInputModifierNode` in the api client source set, produced through
 * [TextInputModifier.clientNodeFactory]) that adds the mouse and keyboard interaction
 * handlers (focus, cursor placement, selection).
 */
interface TextInputModifierNode : ModifierNode {

    var value: ValueProvider<String>
    var placeholder: ValueProvider<String>

    var maxLength: Int
    var enabled: Boolean
    var readOnly: Boolean
    var masked: Boolean
    var colors: TextFieldColors

    var onValueChange: (String) -> Unit

    /**
     * Whether this field currently has keyboard focus (client-side only).
     */
    var focused: Boolean

    /**
     * Applies a text-input operation.
     *
     * Server-side only: writes the edited text to the reactive state, or invokes [TextInputModifier.onSubmit]
     * for [OP_SUBMIT][TextInputModifier.Companion.OP_SUBMIT].
     *
     * @param op one of the `OP_*` constants of [TextInputModifier]'s companion
     * @param data the full, already processed client-side, updated text
     */
    fun applyEdit(op: Int, data: String)

    /**
     * Applies a focus change reported by the client:
     * updates the focus flag and invokes [TextInputModifier.onFocusChanged] server-side.
     */
    fun setFocus(focused: Boolean)

}

/**
 * The server-side [TextInputModifier] data: owns the reactive text state next to the synced slots.
 */
class TextInputModifierDataImpl(
    override val value: SyncSlot<String>,
    override val placeholder: SyncSlot<String>,
    override val maxLength: Int,
    override val enabled: Boolean,
    override val readOnly: Boolean,
    override val masked: Boolean,
    override val colors: TextFieldColors,
    override val onSubmit: (() -> Unit)?,
    override val onValueChange: (String) -> Unit,
    override val onFocusChanged: ((Boolean) -> Unit)? = null,
) : TextInputModifier {

    override fun syncSlots(): List<SyncSlot<*>> = listOf(value, placeholder)

    override fun create(layoutNode: LayoutNode): TextInputModifierNode {
        // TODO: General purpose modifier factory instead of this!
        val factory = TextInputModifier.clientNodeFactory
        val backend = layoutNode.view.backend
        if (factory != null && (backend is ClientRemoteViewBackend || backend is ClientLocalViewBackend)) {
            return factory(this, layoutNode)
        }
        return TextInputModifierNodeImpl(
            value = value.resolveProvider(layoutNode.view),
            placeholder = placeholder.resolveProvider(layoutNode.view),
            maxLength = maxLength,
            enabled = enabled,
            readOnly = readOnly,
            masked = masked,
            colors = colors,
            onSubmit = onSubmit,
            onValueChange = onValueChange,
            onFocusChanged = onFocusChanged,
        )
    }

    override fun update(node: TextInputModifierNode) {
        if (node is TextInputModifierNodeImpl) {
            node.value = value.resolveProvider(node.view)
            node.placeholder = placeholder.resolveProvider(node.view)
            node.onValueChange = onValueChange
            node.maxLength = maxLength
            node.enabled = enabled
            node.readOnly = readOnly
            node.masked = masked
            node.colors = colors
            node.onSubmit = onSubmit
            node.onFocusChanged = onFocusChanged
        }
    }

}

open class TextInputModifierNodeImpl(
    override var value: ValueProvider<String>,
    override var placeholder: ValueProvider<String>,
    override var maxLength: Int,
    override var enabled: Boolean,
    override var readOnly: Boolean,
    override var masked: Boolean,
    override var colors: TextFieldColors,
    override var onValueChange: (String) -> Unit,
    var onSubmit: (() -> Unit)?,
    var onFocusChanged: ((Boolean) -> Unit)?,
) : LifecycleAwareModifierNode(), TextInputModifierNode {

    override var focused: Boolean = false

    override fun applyEdit(op: Int, data: String) {
        if (!enabled || readOnly) {
            return
        }
        when (op) {
            TextInputModifier.OP_SUBMIT -> onSubmit?.invoke()
            else -> onValueChange(data.take(maxLength))
        }
    }

    override fun setFocus(focused: Boolean) {
        if (this.focused == focused) {
            return
        }
        this.focused = focused
        onFocusChanged?.invoke(focused)
    }

}

internal fun Registry<ModifierType<*, *>>.registerTextInputModifier() {
    register(
        ModifierTypes.textInput.key.key,
        createModifierType(
            TextInputModifier::class.java,
            TextInputModifierNode::class.java,
            TextInputModifier.STREAM_CODEC
        )
    )
}