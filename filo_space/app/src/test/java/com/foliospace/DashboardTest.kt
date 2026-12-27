package com.foliospace
import kotlinx.coroutines.flow.first

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp")
class DashboardTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun dashboardNavigation() {
        ui.waitUntil(7000){ui.onAllNodesWithText("Heatmap").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Heatmap").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Earlier").assertExists()
        ui.onNodeWithText("Earlier").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Later").assertIsEnabled()
        ui.onNodeWithText("Month").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitForIdle()
        ui.onNodeWithText("Later").assertIsNotEnabled()
        ui.onNodeWithText("Earlier").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Later").assertIsEnabled()
    }

    @Test fun customBackgroundPersists() {
        ui.onNodeWithText("Settings").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Theme").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Custom background").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Exact").assertExists()
        ui.onNodeWithText("Exact").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitForIdle()
        ui.onNode(hasSetTextAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText) { it(androidx.compose.ui.text.AnnotatedString("#F8EEDD")) }
        ui.onNode(hasText("Select colour") and hasClickAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitForIdle()
        val prefs = ui.activity.getSharedPreferences("folio_preferences",0)
        Assert.assertEquals("#F8EEDD",prefs.getString("background",""))
        Assert.assertEquals("custom",prefs.getString("theme",""))
    }
    @Test fun independentPaletteReset() {
        fun tap(label:String) { ui.onNodeWithText(label).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); ui.waitForIdle() }
        tap("Settings")
        tap("Theme")
        fun choose(label:String,hex:String) {
            ui.onNodeWithText(label).performScrollTo()
            tap(label)
            tap("Exact")
            ui.onNode(hasSetTextAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText) {
                it(androidx.compose.ui.text.AnnotatedString(hex))
            }
            ui.onNode(hasText("Select colour") and hasClickAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            ui.waitForIdle()
        }
        choose("Custom background","#12232C")
        choose("Accent colour","#83DDCF")
        val prefs=ui.activity.getSharedPreferences("folio_preferences",0)
        Assert.assertEquals("#83DDCF",prefs.getString("accent",""))
        Assert.assertEquals("#12232C",prefs.getString("background",""))
        Assert.assertEquals("custom",prefs.getString("theme",""))
        tap("Reset accent")
        Assert.assertEquals("#6656AE",prefs.getString("accent",""))
        Assert.assertEquals("#12232C",prefs.getString("background",""))
        tap("Reset background")
        Assert.assertEquals("system",prefs.getString("theme",""))
    }
    @Test fun createSketchAndPersistThroughWebView() {
        fun tap(label:String) {
            ui.onAllNodes(hasText(label) and hasClickAction()).onLast()
                .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            ui.waitForIdle()
        }
        ui.onNodeWithContentDescription("Create").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        tap("Canvas")
        ui.onNode(hasSetTextAction()).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText) {
            it(androidx.compose.ui.text.AnnotatedString("Sketch test"))
        }
        tap("Create")
        fun find(v:android.view.View):android.webkit.WebView? {
            if(v is android.webkit.WebView) return v
            if(v is android.view.ViewGroup) for(i in 0 until v.childCount) find(v.getChildAt(i))?.let {return it}
            return null
        }
        val root=ui.activity.window.decorView
        ui.waitUntil(5000) { (find(root)?.measuredHeight ?: 0)>0 }
        val bridge=ui.runOnIdle {
            val web=find(root)!!
            Assert.assertTrue(web.settings.javaScriptEnabled)
            // ShadowWebView lacks the platform provider that implements setFrame. Check the actual host and measured child.
            val host=web.parent as android.view.View
            Assert.assertTrue(host.height>0 && host.width>0)
            Assert.assertEquals(host.height,web.measuredHeight)
            Assert.assertEquals(host.width,web.measuredWidth)
            val loaded=org.robolectric.Shadows.shadowOf(web).lastLoadDataWithBaseURL
            Assert.assertTrue(loaded.data.contains("studio(n)"))
            org.robolectric.Shadows.shadowOf(web).getJavascriptInterface("Board")!!
        }
        fun call(name:String,vararg args:String):Any? {
            val method=bridge.javaClass.declaredMethods.single { it.name==name }
            method.isAccessible=true
            Assert.assertNotNull(method.getAnnotation(android.webkit.JavascriptInterface::class.java))
            return method.invoke(bridge,*args)
        }
        val payload=org.json.JSONObject(call("load") as String)
        Assert.assertEquals("Sketch test",payload.getString("title"))
        call("ready")
        val drawing="""{"objects":[{"kind":"Paint","x":20,"y":30,"color":"#222222","size":4,"d":"M0 0L10 15"}],"x":0,"y":0,"z":1}"""
        Assert.assertEquals(true,call("store",drawing,""))
        val dao=com.foliospace.data.FolioDatabase.getInstance(ui.activity).folioDao()
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            val id=dao.searchEntries("Sketch test").let { it.first() }.single().id
            Assert.assertEquals(drawing,dao.readBoard(id)?.objectsJson)
        }
    }
    @Test fun motionPreferenceSurvivesNavigation() {
        fun choose(text:String) {
            ui.onNodeWithText(text).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            ui.waitForIdle()
        }
        choose("Settings")
        choose("Font and motion")
        choose("Reduced")
        choose("Home")
        choose("Settings")
        choose("Font and motion")
        ui.onNodeWithText("Reduced").assertIsSelected()
        choose("Quick")
        Assert.assertEquals("Quick",ui.activity.getSharedPreferences("folio_preferences",0).getString("motion",""))
    }
    @Test fun dashboardCardControls() {
        fun tap(node:SemanticsNodeInteraction) {
            node.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
            ui.waitForIdle()
        }
        tap(ui.onNodeWithText("Settings"))
        tap(ui.onNodeWithText("Dashboard"))
        tap(ui.onNodeWithText("Full width"))
        tap(ui.onNodeWithContentDescription("Move Heatmap up"))
        tap(ui.onNodeWithContentDescription("Show Recent canvases"))
        val prefs=ui.activity.getSharedPreferences("folio_preferences",0)
        Assert.assertEquals("Heatmap",orderedCards(prefs.getString("homeOrder","").orEmpty()).first())
        Assert.assertEquals("Full width",prefs.getString("homeLayout",""))
        tap(ui.onNodeWithText("Home"))
        ui.onNodeWithText("Recent canvases").performScrollTo().assertExists()
    }
    @Test fun mediaAndClipboard(){
        ui.onNodeWithText("Files").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Media").assertExists()
        ui.onNodeWithText("Documents").assertDoesNotExist()
        val ctx=ui.activity
        val file=java.io.File(ctx.filesDir,"attachments/test.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use {android.graphics.Bitmap.createBitmap(200,200,android.graphics.Bitmap.Config.ARGB_8888).compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
        val uri=androidx.core.content.FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",file)
        ui.runOnIdle {
            ctx.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newRawUri("image",uri))
            Assert.assertEquals(uri,clipImage(ctx))
            Assert.assertEquals(100,boundedImage(ctx,uri.toString(),100)?.width)
        }
        ui.onNodeWithText("Import").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("Paste image").assertExists()
        ui.onNodeWithText("Paste image").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitUntil(6000){ ui.onAllNodes(hasText("paste-",substring=true)).fetchSemanticsNodes().isNotEmpty() }
    }
}
