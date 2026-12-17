package com.example

import com.example.data.local.SeedDictionaryItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import okio.buffer
import okio.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DictionarySeedUnitTest {

    @Test
    fun `dictionary_seed json parses cleanly and all entries are complete`() {
        val assetFile = File("src/main/assets/dictionary_seed.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/dictionary_seed.json")
        assertTrue("dictionary_seed.json should exist", assetFile.exists())

        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter<List<SeedDictionaryItem>>(
            Types.newParameterizedType(List::class.java, SeedDictionaryItem::class.java)
        )
        val items = assetFile.source().buffer().use { buffered ->
            adapter.fromJson(buffered).orEmpty()
        }
        assertTrue("Expected at least 1000 dictionary entries", items.size >= 1000)

        val ids = items.map { it.id }.toSet()
        assertEquals("All entry IDs must be unique", items.size, ids.size)

        val hasBelajar = items.any { it.word.equals("belajar", ignoreCase = true) }
        assertTrue("Expected Indonesian entry 'belajar'", hasBelajar)

        val pergi = items.firstOrNull {
            it.word.equals("pergi", ignoreCase = true) && it.partOfSpeech.equals("Verb", ignoreCase = true)
        }
        assertTrue("Expected Verb entry 'pergi'", pergi != null)
        assertEquals("go", pergi!!.tenses.firstOrNull { it.label == "Verb 1" }?.form)
        assertEquals("went", pergi.tenses.firstOrNull { it.label == "Verb 2" }?.form)
        assertEquals("gone", pergi.tenses.firstOrNull { it.label == "Verb 3" }?.form)

        items.forEach { item ->
            assertTrue("Blank word for id=${item.id}", item.word.isNotBlank())
            assertTrue("Leading/trailing dash in ${item.word}", !item.word.startsWith("-") && !item.word.endsWith("-"))
            assertTrue("Invalid language for ${item.word}", item.language == "ID" || item.language == "EN")
            assertTrue("Blank translation for ${item.word}", item.translation.isNotBlank())
            assertTrue("Blank partOfSpeech for ${item.word}", item.partOfSpeech.isNotBlank())
            assertTrue("Blank IPA for ${item.word}", item.ipa.isNotBlank())
            assertTrue("Blank syllableSpelling for ${item.word}", item.syllableSpelling.isNotBlank())
            assertTrue("Blank letterSpelling for ${item.word}", item.letterSpelling.isNotBlank())
            assertTrue("Blank explanation for ${item.word}", item.explanation.isNotBlank())
            assertTrue("Empty tenses/forms for ${item.word}", item.tenses.isNotEmpty())
            assertTrue(
                "Noisy tense template artifact for ${item.word}",
                item.tenses.none { it.label == "Table-Tags" || it.label == "Inflection-Template" || it.form == "-" }
            )
            assertTrue("Empty grammatical examples for ${item.word}", item.examples.isNotEmpty())
        }
    }
}
