package com.foliospace
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Test
import org.junit.Assert.*

class GlassTest {
    @Test fun scrollCancelsJitterAndIgnoresFling(){
        val bar=BarScroll(10f)
        fun scroll(y:Float){assertEquals(Offset.Zero,bar.onPreScroll(Offset(0f,y),NestedScrollSource.UserInput))}
        scroll(-8f);scroll(1f);scroll(-5f)
        assertFalse(bar.hidden)
        scroll(-5f)
        assertTrue(bar.hidden)
        bar.onPreScroll(Offset(0f,120f),NestedScrollSource.SideEffect)
        assertTrue(bar.hidden)
        scroll(8f);scroll(2f)
        assertFalse(bar.hidden)
    }
}
