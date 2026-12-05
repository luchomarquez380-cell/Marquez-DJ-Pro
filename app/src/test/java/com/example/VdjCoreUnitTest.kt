package com.example

import com.example.controller.MidiMappingEngine
import com.example.controller.ParsedMidiMessage
import com.example.controller.UsbMidiPacketParser
import com.example.data.BuiltInMappings
import com.example.model.DeckId
import com.example.model.DeckState
import com.example.model.DeckTarget
import com.example.model.EffectType
import com.example.model.MidiMessageType
import com.example.model.StemFxTarget
import com.example.model.StemType
import com.example.model.StemsState
import com.example.model.VdjAction
import com.example.network.VdjConnectionManager
import com.example.network.VdjScriptBuilder
import com.example.util.CamelotKeyHelper
import com.example.util.HarmonicMatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VdjCoreUnitTest {

    @Test
    fun `vdj script builder produces official network control and stems 2_0 commands`() {
        assertEquals("deck 1 play_pause", VdjScriptBuilder.playPause(DeckId.A))
        assertEquals("deck 2 sync", VdjScriptBuilder.sync(DeckId.B))
        assertEquals("deck 1 pitch_lock on", VdjScriptBuilder.keyLock(DeckId.A, true))
        assertEquals("crossfader 50%", VdjScriptBuilder.crossfader(0.5f))
        assertEquals("effect_active 'echo' on 'stemfx:vocal'", VdjScriptBuilder.effectToggle(EffectType.ECHO, true, StemFxTarget.VOCAL))
        assertEquals("deck 1 stem 'Vocal' 75%", VdjScriptBuilder.stemLevel(DeckId.A, StemType.VOCAL, 0.75f))
        assertEquals("deck 2 mute_stem 'Drums' on", VdjScriptBuilder.stemMute(DeckId.B, StemType.DRUMS, true))
        assertEquals("deck 1 stem_pad 'Vocal' isolate", VdjScriptBuilder.stemIsolateAcapella(DeckId.A))
        assertEquals("deck 2 clone_deck 1", VdjScriptBuilder.cloneDeck(DeckId.B, DeckId.A))
        assertEquals("deck 1 slip_mode on", VdjScriptBuilder.slipMode(DeckId.A, true))
        assertEquals("deck 1 key_move +2", VdjScriptBuilder.keyShift(DeckId.A, 2))
        assertEquals(185.0, VdjConnectionManager.parseVdjTimeToSeconds("03:05"), 0.01)
    }

    @Test
    fun `stems state and camelot harmonic key matching work accurately`() {
        val acapella = StemsState(vocalMuted = false, instrumentsMuted = true, bassMuted = true, drumsMuted = true)
        assertTrue(acapella.isAcapella)
        assertFalse(acapella.isInstrumental)

        val instrumental = StemsState(vocalMuted = true, instrumentsMuted = false, bassMuted = false, drumsMuted = false)
        assertTrue(instrumental.isInstrumental)
        assertFalse(instrumental.isAcapella)

        assertEquals(HarmonicMatchStatus.EXACT, CamelotKeyHelper.evaluateMatch("8A", "Am"))
        assertEquals(HarmonicMatchStatus.RELATIVE, CamelotKeyHelper.evaluateMatch("8A", "8B"))
        assertEquals(HarmonicMatchStatus.ADJACENT, CamelotKeyHelper.evaluateMatch("12A", "1A"))
        assertEquals(HarmonicMatchStatus.CLASH, CamelotKeyHelper.evaluateMatch("8A", "3B"))
    }

    @Test
    fun `deck state computes effective bpm and remaining time`() {
        val deck = DeckState(
            deckId = DeckId.A,
            bpm = 125.0,
            pitchPercent = 4f,
            elapsedSeconds = 60.0,
            totalSeconds = 240.0
        )
        assertEquals(130.0, deck.effectiveBpm, 0.001)
        assertEquals(180.0, deck.remainingSeconds, 0.001)
        assertEquals(0.25f, deck.progressFraction, 0.001f)
    }

    @Test
    fun `usb midi packet parser decodes usb packets and raw midi streams`() {
        val packets = byteArrayOf(
            0x09, 0x90.toByte(), 11, 127,
            0x0B, 0xB6.toByte(), 31, 64
        )
        val parsedUsb = UsbMidiPacketParser.parseUsbMidiPackets(packets, packets.size)
        assertEquals(2, parsedUsb.size)
        assertEquals(MidiMessageType.NOTE_ON, parsedUsb[0].type)
        assertEquals(0, parsedUsb[0].channel)
        assertEquals(11, parsedUsb[0].data1)
        assertEquals(MidiMessageType.CONTROL_CHANGE, parsedUsb[1].type)
        assertEquals(6, parsedUsb[1].channel)
        assertEquals(31, parsedUsb[1].data1)

        val rawStream = byteArrayOf(0x91.toByte(), 12, 100, 0xB0.toByte(), 19, 80)
        val parsedRaw = UsbMidiPacketParser.parseMidiStream(rawStream, 0, rawStream.size)
        assertEquals(2, parsedRaw.size)
        assertEquals(MidiMessageType.NOTE_ON, parsedRaw[0].type)
        assertEquals(1, parsedRaw[0].channel)
        assertEquals(MidiMessageType.CONTROL_CHANGE, parsedRaw[1].type)
        assertEquals(19, parsedRaw[1].data1)
    }

    @Test
    fun `midi mapping engine dispatches actions and supports midi learn`() {
        var learnedName: String? = null
        var dispatchedAction: VdjAction? = null
        var dispatchedDeck: DeckTarget? = null
        val engine = MidiMappingEngine(
            onMappedAction = { entry, _, _ ->
                dispatchedAction = entry.action
                dispatchedDeck = entry.deckTarget
            },
            onLearnCompleted = { profile -> learnedName = profile.name }
        )
        engine.setActiveProfile(BuiltInMappings.genericClassCompliant)

        engine.processMidiMessage(ParsedMidiMessage(MidiMessageType.NOTE_ON, 0, 36, 127))
        assertEquals(VdjAction.PLAY_PAUSE, dispatchedAction)
        assertEquals(DeckTarget.DECK_A, dispatchedDeck)

        engine.startMidiLearn(VdjAction.STEM_ACAPELLA, DeckTarget.DECK_B)
        engine.processMidiMessage(ParsedMidiMessage(MidiMessageType.NOTE_ON, 3, 42, 127))
        assertNotNull(learnedName)

        engine.processMidiMessage(ParsedMidiMessage(MidiMessageType.NOTE_ON, 3, 42, 127))
        assertEquals(VdjAction.STEM_ACAPELLA, dispatchedAction)
        assertEquals(DeckTarget.DECK_B, dispatchedDeck)
    }
}
