package com.foliospace

import android.appwidget.AppWidgetManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.foliospace.data.FolioDatabase
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-mdpi")
class WidgetSettingsTest {
    init {FolioDatabase.closeForRestore()}
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun changeHeatFromSettings(){
        val manager=Shadows.shadowOf(AppWidgetManager.getInstance(ui.activity))
        val id=manager.createWidget(HeatWidget::class.java,R.layout.widget_heat)
        fun tap(label:String){
            ui.onNode(hasText(label) and hasClickAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            ui.waitForIdle()
        }
        tap("Settings")
        tap("Home screen widgets")
        tap("Heatmap  ·  $id")
        tap("Heatmap colour")
        tap("Exact")
        ui.onNode(hasSetTextAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText){it(androidx.compose.ui.text.AnnotatedString("#71CCAF"))}
        tap("Select colour")
        Assert.assertEquals("#71CCAF",ui.activity.getSharedPreferences("folio_preferences",0).getString("heat",""))
    }
}
