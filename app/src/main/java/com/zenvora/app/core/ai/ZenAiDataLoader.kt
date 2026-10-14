package com.zenvora.app.core.ai

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads and provides structured taxonomy, intents, and lexicon definitions from
 * `app_taxonomy.json` and `zen_ai_intents.json`.
 */
@Singleton
class ZenAiDataLoader {

    private val context: Context?

    @Inject
    constructor(@ApplicationContext context: Context) {
        this.context = context
    }

    constructor() {
        this.context = null
    }

    var categoryWords: Map<String, String> = emptyMap() // phrase -> category_id
        private set

    var subtypeWords: Map<String, String> = emptyMap() // phrase -> subtype_id (e.g. "identity.aadhaar")
        private set

    var groupWords: Map<String, String> = emptyMap() // phrase -> group_id
        private set

    var domainWords: Map<String, String> = emptyMap() // phrase -> domain_id
        private set

    var groupMembers: Map<String, List<String>> = emptyMap() // group_id -> list of "category.subtype"
        private set

    var responseTemplates: Map<String, String> = emptyMap() // template_key -> format string
        private set

    var resolutionOrder: List<String> = emptyList()
        private set

    @Volatile
    private var isLoaded: Boolean = false

    fun loadFromAssets(context: Context) {
        if (isLoaded) return
        try {
            val taxonomyJson = context.assets.open("app_taxonomy.json").bufferedReader().use { it.readText() }
            val intentsJson = context.assets.open("zen_ai_intents.json").bufferedReader().use { it.readText() }
            loadJsonStrings(taxonomyJson, intentsJson)
        } catch (_: Exception) {
            // Asset load failure fallback
        }
    }

    fun loadFromStreams(taxonomyStream: InputStream, intentsStream: InputStream) {
        try {
            val taxonomyJson = taxonomyStream.bufferedReader().use { it.readText() }
            val intentsJson = intentsStream.bufferedReader().use { it.readText() }
            loadJsonStrings(taxonomyJson, intentsJson)
        } catch (_: Exception) {
            // Stream load failure fallback
        }
    }

    @Synchronized
    fun ensureLoadedWithDefaults() {
        if (isLoaded) return

        if (context != null) {
            try {
                loadFromAssets(context)
                if (isLoaded) return
            } catch (_: Exception) {
                // Fall back to classpath streams
            }
        }

        try {
            val taxStream = javaClass.getResourceAsStream("/app_taxonomy.json")
                ?: javaClass.classLoader?.getResourceAsStream("app_taxonomy.json")
                ?: Thread.currentThread().contextClassLoader?.getResourceAsStream("app_taxonomy.json")
            val intentsStream = javaClass.getResourceAsStream("/zen_ai_intents.json")
                ?: javaClass.classLoader?.getResourceAsStream("zen_ai_intents.json")
                ?: Thread.currentThread().contextClassLoader?.getResourceAsStream("zen_ai_intents.json")

            if (taxStream != null && intentsStream != null) {
                loadFromStreams(taxStream, intentsStream)
            }
        } catch (_: Exception) {
            // Classpath load failure fallback
        }
    }

    fun loadJsonStrings(taxonomyJsonStr: String, intentsJsonStr: String) {
        try {
            val taxObj = JSONObject(taxonomyJsonStr)
            val intentsObj = JSONObject(intentsJsonStr)

            // Parse virtual groups
            val groupsMap = mutableMapOf<String, List<String>>()
            val virtGroups = taxObj.optJSONArray("virtual_groups")
            if (virtGroups != null) {
                for (i in 0 until virtGroups.length()) {
                    val gObj = virtGroups.optJSONObject(i) ?: continue
                    val gid = gObj.optString("group_id")
                    if (gid.isBlank()) continue
                    val membersList = mutableListOf<String>()
                    val membersArr = gObj.optJSONArray("members")
                    if (membersArr != null) {
                        for (j in 0 until membersArr.length()) {
                            val member = membersArr.optString(j)
                            if (member.isNotBlank()) membersList.add(member)
                        }
                    }
                    groupsMap[gid] = membersList
                }
            }
            this.groupMembers = groupsMap

            // Parse resolution order
            val resOrderList = mutableListOf<String>()
            val resOrderArr = intentsObj.optJSONArray("resolution_order")
            if (resOrderArr != null) {
                for (i in 0 until resOrderArr.length()) {
                    val order = resOrderArr.optString(i)
                    if (order.isNotBlank()) resOrderList.add(order)
                }
            }
            this.resolutionOrder = resOrderList

            // Parse Lexicon
            val lexObj = intentsObj.optJSONObject("lexicon") ?: JSONObject()

            // 1. Category words
            val catWordsMap = mutableMapOf<String, String>()
            val catWordsObj = lexObj.optJSONObject("category_words") ?: JSONObject()
            val catKeys = catWordsObj.keys()
            while (catKeys.hasNext()) {
                val catId = catKeys.next()
                val langObj = catWordsObj.optJSONObject(catId) ?: continue
                val lk = langObj.keys()
                while (lk.hasNext()) {
                    val lang = lk.next()
                    val wArr = langObj.optJSONArray(lang) ?: continue
                    for (idx in 0 until wArr.length()) {
                        val word = wArr.optString(idx)
                        if (word.isNotBlank()) {
                            catWordsMap[word.lowercase().trim()] = catId
                        }
                    }
                }
            }
            this.categoryWords = catWordsMap

            // 2. Subtype words
            val subWordsMap = mutableMapOf<String, String>()
            val subWordsObj = lexObj.optJSONObject("subtype_words") ?: JSONObject()
            val subKeys = subWordsObj.keys()
            while (subKeys.hasNext()) {
                val subId = subKeys.next()
                val langObj = subWordsObj.optJSONObject(subId) ?: continue
                val lk = langObj.keys()
                while (lk.hasNext()) {
                    val lang = lk.next()
                    val wArr = langObj.optJSONArray(lang) ?: continue
                    for (idx in 0 until wArr.length()) {
                        val word = wArr.optString(idx)
                        if (word.isNotBlank()) {
                            subWordsMap[word.lowercase().trim()] = subId
                        }
                    }
                }
            }
            this.subtypeWords = subWordsMap

            // 3. Group words
            val grpWordsMap = mutableMapOf<String, String>()
            val grpWordsObj = lexObj.optJSONObject("group_words") ?: JSONObject()
            val grpKeys = grpWordsObj.keys()
            while (grpKeys.hasNext()) {
                val grpId = grpKeys.next()
                val langObj = grpWordsObj.optJSONObject(grpId) ?: continue
                val lk = langObj.keys()
                while (lk.hasNext()) {
                    val lang = lk.next()
                    val wArr = langObj.optJSONArray(lang) ?: continue
                    for (idx in 0 until wArr.length()) {
                        val word = wArr.optString(idx)
                        if (word.isNotBlank()) {
                            grpWordsMap[word.lowercase().trim()] = grpId
                        }
                    }
                }
            }
            this.groupWords = grpWordsMap

            // 4. Unsupported domain words
            val domWordsMap = mutableMapOf<String, String>()
            val domWordsObj = lexObj.optJSONObject("unsupported_domain_words") ?: JSONObject()
            val domKeys = domWordsObj.keys()
            while (domKeys.hasNext()) {
                val domId = domKeys.next()
                val wArr = domWordsObj.optJSONArray(domId)
                if (wArr != null) {
                    for (idx in 0 until wArr.length()) {
                        val word = wArr.optString(idx)
                        if (word.isNotBlank()) {
                            domWordsMap[word.lowercase().trim()] = domId
                        }
                    }
                }
            }
            this.domainWords = domWordsMap

            // 5. Response templates
            val templatesMap = mutableMapOf<String, String>()
            val templatesObj = intentsObj.optJSONObject("response_templates")?.optJSONObject("en")
            if (templatesObj != null) {
                val tk = templatesObj.keys()
                while (tk.hasNext()) {
                    val k = tk.next()
                    val tmpl = templatesObj.optString(k)
                    if (tmpl.isNotBlank()) {
                        templatesMap[k] = tmpl
                    }
                }
            }
            this.responseTemplates = templatesMap

            isLoaded = true
        } catch (_: Exception) {
            // Defensive guarantee: do not crash caller if JSON formatting issue occurs
            isLoaded = true
        }
    }
}
