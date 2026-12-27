package com.foliospace

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Test
import org.junit.Assert.*

class StyledDraftTest {
    private fun TextFieldValue.type(addition:String,bold:Boolean?=null):TextFieldValue{
        val str=text.replaceRange(selection.min,selection.max,addition)
        return typed(TextFieldValue(str,TextRange(selection.min+addition.length)),bold)
    }

    @Test fun typeAndReopen(){
        val v=openDraft("").type("Here ",false).type("go",true).type("es",true).type(" plain",false)
        assertEquals("Here goes plain",v.text)
        assertEquals("Here **goes** plain",v.stored())
        assertEquals(v.annotatedString,openDraft(v.stored()).annotatedString)
    }
    @Test fun boldSelectionCanBeSplit(){
        val v=openDraft("abcd").copy(selection=TextRange(4,0)).withBold(true)
        val cleared=v.copy(selection=TextRange(1,3)).withBold(false)
        assertEquals("**a**bc**d**",cleared.stored())
        assertEquals("abcd",cleared.text)
    }
    @Test fun continueAndEndList(){
        val v=openDraft("9. Blue").type("\n")
        assertEquals("9. Blue\n10. ",v.text)
        assertEquals("9. Blue\n",v.type("\n").text)
        assertEquals("- North\n- ",openDraft("- North").type("\n").text)
        assertEquals("June\n",openDraft("June").type("\n").text)
    }
    @Test fun dedicatedNumbersAndBold(){
        val v=openDraft("",numbered=true).type("one",true).type("\n",true).type("two",true)
        assertEquals("1. one\n2. two",v.text)
        assertEquals("**one**\n**two**",v.stored(true))
        assertEquals(v.annotatedString,openDraft(v.stored(true),numbered=true).annotatedString)
    }
    @Test fun prefixMultiLineSelection(){
        val v=openDraft("a\nb\nc").copy(selection=TextRange(0,5)).prefixLines("1. ")
        assertEquals("1. a\n2. b\n3. c",v.text)
        assertEquals("a\nb\nc",v.prefixLines("1. ").text)
    }
    @Test fun composingAndRepeatedCharacters(){
        val v=openDraft("a**a**a",1)
        val changed=v.typed(TextFieldValue("aaaa",TextRange(2),TextRange(1,2)),false)
        assertEquals("aa**a**a",changed.stored())
        assertEquals(TextRange(1,2),changed.composition)
    }
}
