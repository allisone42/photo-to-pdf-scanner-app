package com.photopdf.converter

import com.photopdf.converter.ui.navigation.ACTION_PICK_IMAGES
import com.photopdf.converter.ui.navigation.ACTION_TAKE_PHOTO
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * The app icon's shortcuts are plain XML, so nothing at build time checks that they start this app.
 * Android does not resolve resource references there; the application id has to be written out.
 */
class ShortcutsTest {

    private val shortcuts = File("src/main/res/xml/shortcuts.xml").readText()

    @Test
    fun `every shortcut starts this app`() {
        val targetPackages = attributeValues("android:targetPackage")
        assertEquals(2, targetPackages.size)
        targetPackages.forEach { assertEquals(BuildConfig.APPLICATION_ID, it) }
    }

    @Test
    fun `every shortcut opens the main activity`() {
        attributeValues("android:targetClass").forEach { assertEquals(MainActivity::class.java.name, it) }
    }

    @Test
    fun `the shortcuts carry the actions the app handles`() {
        assertEquals(listOf(ACTION_TAKE_PHOTO, ACTION_PICK_IMAGES), attributeValues("android:action"))
    }

    private fun attributeValues(attribute: String): List<String> =
        Regex("""$attribute="([^"]*)"""").findAll(shortcuts).map { it.groupValues[1] }.toList()
}
