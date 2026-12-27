package com.foliospace
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.*
import org.junit.Test

class FormatParityTest {
    @Test fun insertionAndSelection(){
        for(k in formats.keys){
            val v=openDraft("ab",1).typed(TextFieldValue("axb",TextRange(2)),null,styles=setOf(k))
            val read=openDraft(v.stored()).copy(selection=TextRange(1,2))
            assertEquals("axb",read.text)
            assertEquals(setOf(k),read.stylesHere())
            assertEquals("axb",read.withFormat(k,false).stored())
        }
    }
    @Test fun combined(){
        val v=openDraft("abc").copy(selection=TextRange(0,3)).withBold(true)
            .copy(selection=TextRange(1,2)).withFormat("Italic",true).withFormat("Strike",true)
        val read=openDraft(v.stored())
        assertEquals("abc",read.text)
        assertEquals(setOf("Bold","Italic","Strike"),read.copy(selection=TextRange(1,2)).stylesHere())
        assertEquals(setOf("Bold"),read.copy(selection=TextRange(0,3)).stylesHere())
    }
    @Test fun listRoundTrip(){
        val v=openDraft("one\ntwo").copy(selection=TextRange(0,7)).withFormat("Type",true).prefixLines("• ")
        assertEquals("• one\n• two",openDraft(v.stored()).text)
        assertEquals("one\ntwo",v.prefixLines("• ").text)
    }
}
