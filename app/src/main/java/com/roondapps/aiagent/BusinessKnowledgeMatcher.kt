package com.roondapps.aiagent

import com.roondapps.aiagent.data.BusinessKnowledgeEntity
import java.util.Locale

/** Deterministic offline retrieval for owner-provided business notes. */
internal object BusinessKnowledgeMatcher {
    private val ignored = setOf("yang", "dan", "atau", "untuk", "dengan", "dari", "pada", "adalah", "ini", "itu", "saya", "kami", "anda", "the", "and", "for", "with")

    fun retrieve(question: String, documents: List<BusinessKnowledgeEntity>, maxDocuments: Int = 4, maxCharacters: Int = 6000): String {
        val queryTerms = terms(question)
        if (queryTerms.isEmpty() || documents.isEmpty()) return ""

        val ranked = documents.asSequence()
            .filter { it.isActive }
            .map { item ->
                val titleTerms = terms(item.title)
                val categoryTerms = terms(item.category)
                val bodyTerms = terms(item.content)
                val score = queryTerms.sumOf { term ->
                    (if (term in titleTerms) 4 else 0) +
                        (if (term in categoryTerms) 2 else 0) +
                        (if (term in bodyTerms) 1 else 0)
                }
                item to score
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<BusinessKnowledgeEntity, Int>> { it.second }.thenByDescending { it.first.updatedAt })
            .take(maxDocuments)
            .toList()

        if (ranked.isEmpty()) return ""
        val output = StringBuilder()
        for ((item, _) in ranked) {
            val block = "[" + item.category + "] " + item.title + "\n" + item.content.trim() + "\n\n"
            if (output.length + block.length > maxCharacters) {
                val remaining = maxCharacters - output.length
                if (remaining > 0) output.append(block.take(remaining))
                break
            }
            output.append(block)
        }
        return output.toString().trim()
    }

    private fun terms(value: String): Set<String> =
        Regex("[\\p{L}\\p{N}]{3,}")
            .findAll(value.lowercase(Locale.ROOT))
            .map { it.value }
            .filterNot { it in ignored }
            .toSet()
}
