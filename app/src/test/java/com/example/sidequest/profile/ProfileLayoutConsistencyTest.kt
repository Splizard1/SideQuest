package com.example.sidequest.profile

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test

/** Android selects qualified layouts at runtime; a successful build does not detect missing views. */
class ProfileLayoutConsistencyTest {
    private fun viewIds(file: File): Set<String> {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val nodes = factory.newDocumentBuilder().parse(file).getElementsByTagName("*")
        return (0 until nodes.length).mapNotNull { index ->
            val id = nodes.item(index).attributes
                .getNamedItemNS("http://schemas.android.com/apk/res/android", "id")?.nodeValue
            id?.substringAfter('/')
        }.toSet()
    }

    @Test fun qualifiedProfileLayoutsKeepTheSameViewContract() {
        val resources = File("src/main/res")
        val defaultIds = viewIds(File(resources, "layout/activity_profile.xml"))
        assertTrue("Profile should expose its settings views", defaultIds.contains("textDisplaySettingsButton"))
        val variants = resources.listFiles().orEmpty().filter { it.name.startsWith("layout-") }
            .map { File(it, "activity_profile.xml") }.filter { it.isFile }
        variants.forEach { variant ->
            val missing = defaultIds - viewIds(variant)
            assertTrue("${variant.path} is missing Profile view IDs: $missing", missing.isEmpty())
        }
    }
}
