package com.menu.my.todo

import org.junit.Test

import org.junit.Assert.*

import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * The string files, read as files.
 *
 * Lint already fails the build over a string one language has and another does not. What it does
 * not look at is that the date header is a DateTimeFormatter pattern, which only fails when Today
 * formats a date with it — on the device, in that language. And the per-app language list in
 * locales_config.xml is a separate file that nothing ties to the translations it offers.
 */
class StringResourcesTest {

    private val english = strings("values")
    private val translations = mapOf(
        Locale.forLanguageTag("ms") to strings("values-ms"),
        Locale.SIMPLIFIED_CHINESE to strings("values-zh"),
        Locale.forLanguageTag("pt-BR") to strings("values-pt"),
        Locale.forLanguageTag("es-AR") to strings("values-es")
    )

    @Test
    fun everyLanguageNamesTheSameStrings() {
        for ((locale, strings) in translations) {
            assertEquals("strings in $locale", english.keys - UNTRANSLATED, strings.keys)
        }
    }

    @Test
    fun everyLanguageNamesTheSamePlurals() {
        val englishPlurals = plurals("values")
        for (folder in listOf("values-ms", "values-zh", "values-pt", "values-es")) {
            assertEquals("plurals in $folder", englishPlurals, plurals(folder))
        }
    }

    @Test
    fun theDateHeaderFormatsInEveryLanguage() {
        val day = LocalDate.of(2026, 12, 9)
        for ((locale, strings) in translations + (Locale.ENGLISH to english)) {
            val pattern = strings.getValue("date_header_pattern")
            val formatted = runCatching { day.format(DateTimeFormatter.ofPattern(pattern, locale)) }
            assertTrue("$locale: \"$pattern\"", formatted.isSuccess && formatted.getOrThrow().isNotBlank())
        }
    }

    @Test
    fun thePerAppLanguageListOffersExactlyTheTranslations() {
        val offered = elements(File(RES, "xml/locales_config.xml"), "locale")
            .map { it.getAttribute("android:name").substringBefore('-') }
            .toSet()

        assertEquals(setOf("en", "ms", "zh", "pt", "es"), offered)
    }

    private fun strings(folder: String): Map<String, String> =
        elements(File(RES, "$folder/strings.xml"), "string").associate { it.getAttribute("name") to it.textContent }

    private fun plurals(folder: String): Set<String> =
        elements(File(RES, "$folder/strings.xml"), "plurals").map { it.getAttribute("name") }.toSet()

    private fun elements(file: File, tag: String): List<Element> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }
}

/** Unit tests run from the module directory. */
private val RES = File("src/main/res")

private val UNTRANSLATED = setOf("app_name")
