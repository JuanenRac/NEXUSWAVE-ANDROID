// NEXUSWAVE-ANDROID - what the RDS editor holds while the application runs: a draft that nothing sends by itself.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import es.electrohobby3d.nexuswave.model.*

class RdsEditor {
    var form by mutableStateOf(RdsForm())

    /** The way the name is shown, as chosen; a file read back sets it from what it holds. */
    var presentation by mutableStateOf(Presentation.STATIC)
        private set
    var align by mutableStateOf(Alignment8.LEFT)
        private set
    var seconds by mutableIntStateOf(3)
        private set

    /** No node is chosen until the person does: the list also holds nodes that are not RDS nodes. */
    var node by mutableStateOf("")

    /** The text last accepted by the server, to say so while it is still what the editor holds. */
    var sent by mutableStateOf<String?>(null)

    /** The live texts being edited: the programme as the server answered it, and what it last said of the node. */
    var live by mutableStateOf<RdsLiveState?>(null)
    var programme by mutableStateOf<String?>(null)

    fun take(next: RdsForm) {
        form = next
        presentation = presentationOf(next)
    }

    /** The names that follow from the choice of presentation and the message. */
    fun present(mode: Presentation = presentation, message: String = form["scroll_text"], each: Int = seconds, side: Alignment8 = align) {
        presentation = mode
        align = side
        seconds = each.coerceIn(2, 60)
        val kind = when (mode) {
            Presentation.STATIC -> "static"
            Presentation.SCROLL -> "scroll"
            else -> "frames"
        }
        val next = form.with("ps_mode", kind).with("scroll_text", message)
        form = when {
            mode == Presentation.WORD || mode == Presentation.PAGE -> next.copy(frames = messageFrames(mode, message, seconds, side))
            mode == Presentation.DYNAMIC && form.frames.isEmpty() -> next.copy(frames = listOf(RdsFrame(repeatOf(seconds).toString(), form["ps"])))
            else -> next
        }
    }

    /** The draft stays; what belongs to the account or the server that is left behind does not. */
    fun leaveServer() {
        node = ""
        sent = null
        live = null
        programme = null
    }
}
