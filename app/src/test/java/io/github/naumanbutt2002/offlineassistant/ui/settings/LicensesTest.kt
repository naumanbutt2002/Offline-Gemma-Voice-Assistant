package io.github.naumanbutt2002.offlineassistant.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LicensesTest {
    /** Unit tests run with the module directory as the working directory. */
    private fun asset(path: String) = File("src/main/assets", path)

    @Test
    fun everyEntryHasItsLicenceFile() {
        OpenSourceLicenses.entries.forEach { entry ->
            assertTrue("missing ${entry.assetPath}", asset(entry.assetPath).isFile)
        }
    }

    @Test
    fun everyBundledLicenceIsListed() {
        val listed = OpenSourceLicenses.entries.map { it.assetPath.substringAfter('/') }.toSet()
        val files = File("src/main/assets/licenses").listFiles().orEmpty().map { it.name }.toSet()
        assertEquals(files, listed)
    }

    @Test
    fun reflowJoinsHardWrappedParagraphs() {
        val text = "Permission is hereby granted, free of charge, to any person obtaining a copy\n" +
            "of this software.  \n\n\nThe above copyright notice\nshall be included.\n"
        assertEquals(
            "Permission is hereby granted, free of charge, to any person obtaining a copy of this software.\n\n" +
                "The above copyright notice shall be included.",
            LicenseText.reflow(text),
        )
    }

    @Test
    fun reflowKeepsHeadingsAndDropsRules() {
        val text = "-----------\nSIL OPEN FONT LICENSE Version 1.1 - 26 February 2007\n-----------\n\n" +
            "PREAMBLE\nThe goals of the OFL\nare to stimulate.\n\n" +
            "DISCLAIMER\nTHE FONT SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND,\nEXPRESS OR IMPLIED."
        assertEquals(
            "SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007\n\n" +
                "PREAMBLE\nThe goals of the OFL are to stimulate.\n\n" +
                "DISCLAIMER\nTHE FONT SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED.",
            LicenseText.reflow(text),
        )
    }

    @Test
    fun reflowDoesNotTreatUpperCaseSentencesAsHeadings() {
        val text = "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR\nIMPLIED."
        assertEquals("THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED.", LicenseText.reflow(text))
    }

    @Test
    fun reflowKeepsEveryWordOfTheRealLicences() {
        OpenSourceLicenses.entries.forEach { entry ->
            val original = asset(entry.assetPath).readText()
            val words = { s: String -> s.split(Regex("\\s+")).filter { it.isNotEmpty() && !it.matches(Regex("^[-=_*]{3,}$")) } }
            val reflowed = LicenseText.reflow(original)
            assertEquals(entry.assetPath, words(original), words(reflowed))
            assertFalse(reflowed.contains("\n\n\n"))
        }
    }
}
