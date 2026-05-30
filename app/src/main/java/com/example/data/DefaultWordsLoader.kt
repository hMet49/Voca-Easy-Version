package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object DefaultWordsLoader {
    private const val ASSET_FILE = "default_words.json"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, DefaultWordDto::class.java)
    private val adapter = moshi.adapter<List<DefaultWordDto>>(listType)

    fun load(context: Context): List<Word> {
        val json = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
        val entries = adapter.fromJson(json) ?: return emptyList()
        val seen = mutableSetOf<String>()
        return entries.mapNotNull { dto ->
            val key = dto.english.trim().lowercase()
            if (!seen.add(key)) null
            else Word(english = dto.english.trim(), turkish = dto.turkish.trim())
        }
    }
}
