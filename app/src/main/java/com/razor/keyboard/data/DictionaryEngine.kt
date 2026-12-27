package com.razor.keyboard.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

class DictionaryEngine {

    private class TrieNode {
        val children = ConcurrentHashMap<Char, TrieNode>()
        @Volatile var isWord: Boolean = false
        @Volatile var frequency: Int = 0
    }

    private val root = TrieNode()
    private val learnedWords: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())
    private val contactWords: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())
    private val allDictionaryWords = ConcurrentHashMap<String, Int>()

    private val offensiveWords: Set<String> = setOf(
        "fuck", "fucking", "shit", "shitty", "bitch", "asshole", "bastard",
        "damn", "crap", "dick", "cock", "pussy", "whore", "slut", "cunt",
        "motherfucker", "bullshit", "piss"
    )

    private val nextWordTransitions: Map<String, List<String>> = mapOf(
        "how" to listOf("are", "do", "is", "was"),
        "are" to listOf("you", "we", "they", "there"),
        "thank" to listOf("you", "goodness", "everyone"),
        "thanks" to listOf("for", "so", "a lot"),
        "i" to listOf("am", "will", "have", "think"),
        "i'm" to listOf("on", "good", "here", "ready"),
        "good" to listOf("morning", "night", "luck", "job"),
        "see" to listOf("you", "what", "the"),
        "on" to listOf("my", "the", "time"),
        "my" to listOf("way", "friend", "phone"),
        "let" to listOf("me", "us", "know"),
        "can" to listOf("you", "we", "i"),
        "do" to listOf("you", "not", "it"),
        "be" to listOf("right", "there", "careful"),
        "have" to listOf("a", "to", "you"),
        "looking" to listOf("forward", "good", "for"),
        "sounds" to listOf("good", "great", "like"),
        "talk" to listOf("to", "soon", "later"),
        "happy" to listOf("birthday", "to", "new")
    )

    private val qwertyNeighbors: Map<Char, Set<Char>> = mapOf(
        'q' to setOf('w', 'a', 's'),
        'w' to setOf('q', 'e', 'a', 's', 'd'),
        'e' to setOf('w', 'r', 's', 'd', 'f'),
        'r' to setOf('e', 't', 'd', 'f', 'g'),
        't' to setOf('r', 'y', 'f', 'g', 'h'),
        'y' to setOf('t', 'u', 'g', 'h', 'j'),
        'u' to setOf('y', 'i', 'h', 'j', 'k'),
        'i' to setOf('u', 'o', 'j', 'k', 'l'),
        'o' to setOf('i', 'p', 'k', 'l'),
        'p' to setOf('o', 'l'),
        'a' to setOf('q', 'w', 's', 'z'),
        's' to setOf('a', 'w', 'e', 'd', 'z', 'x'),
        'd' to setOf('s', 'e', 'r', 'f', 'x', 'c'),
        'f' to setOf('d', 'r', 't', 'g', 'c', 'v'),
        'g' to setOf('f', 't', 'y', 'h', 'v', 'b'),
        'h' to setOf('g', 'y', 'u', 'j', 'b', 'n'),
        'j' to setOf('h', 'u', 'i', 'k', 'n', 'm'),
        'k' to setOf('j', 'i', 'o', 'l', 'm'),
        'l' to setOf('k', 'o', 'p'),
        'z' to setOf('a', 's', 'x'),
        'x' to setOf('z', 's', 'd', 'c'),
        'c' to setOf('x', 'd', 'f', 'v'),
        'v' to setOf('c', 'f', 'g', 'b'),
        'b' to setOf('v', 'g', 'h', 'n'),
        'n' to setOf('b', 'h', 'j', 'm'),
        'm' to setOf('n', 'j', 'k')
    )

    private val commonTypoMap = mapOf(
        "teh" to "the",
        "adn" to "and",
        "taht" to "that",
        "wiht" to "with",
        "waht" to "what",
        "coudl" to "could",
        "woudl" to "would",
        "shoudl" to "should",
        "thsi" to "this",
        "thse" to "these",
        "peopel" to "people",
        "becuase" to "because",
        "thier" to "their",
        "recieve" to "receive",
        "seperate" to "separate",
        "untill" to "until",
        "alot" to "a lot"
    )

    init {
        // High-frequency English words database
        val commonWords = listOf(
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on", "with",
            "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we", "say", "her",
            "she", "or", "an", "will", "my", "one", "all", "would", "there", "their", "what", "so", "up",
            "out", "if", "about", "who", "get", "which", "go", "me", "when", "make", "can", "like", "time",
            "no", "just", "him", "know", "take", "people", "into", "year", "your", "good", "some", "could",
            "them", "see", "other", "than", "then", "now", "look", "only", "come", "its", "over", "think",
            "also", "back", "after", "use", "two", "how", "our", "work", "first", "well", "way", "even",
            "new", "want", "because", "any", "these", "give", "day", "most", "us", "is", "are", "was",
            "were", "been", "has", "had", "done", "am", "doing", "going", "hello", "thanks", "thank",
            "please", "great", "awesome", "cool", "sure", "fine", "yes", "yeah", "okay", "today", "tomorrow",
            "tonight", "morning", "night", "week", "month", "happy", "love", "friend", "family", "house",
            "home", "school", "phone", "keyboard", "android", "google", "killa", "fast", "super",
            "clean", "smooth", "custom", "message", "text", "email", "call", "meet", "meeting", "place",
            "world", "life", "hand", "part", "child", "eye", "woman", "man", "problem", "fact", "feel",
            "high", "low", "big", "small", "long", "little", "own", "right", "left", "keep", "let", "begin",
            "seem", "help", "talk", "turn", "start", "show", "hear", "play", "run", "move", "live", "believe",
            "bring", "happen", "write", "provide", "sit", "stand", "lose", "pay", "include", "continue",
            "set", "learn", "change", "lead", "understand", "watch", "follow", "stop", "create", "speak",
            "read", "allow", "add", "spend", "grow", "open", "walk", "win", "offer", "remember", "consider",
            "appear", "buy", "wait", "serve", "die", "send", "expect", "build", "stay", "fall", "cut", "reach",
            "kill", "remain", "suggest", "raise", "pass", "sell", "require", "report", "decide", "pull",
            "break", "matter", "reason", "value", "system", "program", "question", "company", "number", "group",
            "case", "point", "government", "water", "room", "area", "money", "story", "fact", "month", "lot",
            "right", "study", "book", "eye", "job", "word", "business", "issue", "side", "kind", "head",
            "house", "service", "friend", "father", "power", "hour", "game", "line", "end", "member", "law",
            "car", "city", "community", "name", "president", "team", "minute", "idea", "kid", "body",
            "information", "nothing", "ago", "lead", "social", "understand", "whether", "back", "watch",
            "together", "follow", "around", "parent", "only", "stop", "face", "anything", "create", "public",
            "already", "speak", "others", "read", "level", "allow", "add", "office", "spend", "door", "health",
            "person", "art", "sure", "such", "war", "history", "party", "within", "grow", "result", "open",
            "change", "morning", "walk", "reason", "low", "win", "research", "girl", "guy", "early", "food",
            "before", "moment", "himself", "air", "teacher", "force", "offer", "enough", "both", "education",
            "across", "although", "remember", "foot", "second", "boy", "maybe", "toward", "able", "age",
            "off", "policy", "everything", "love", "process", "music", "including", "consider", "appear",
            "actually", "probably", "human", "wait", "serve", "market", "die", "send", "expect", "home",
            "sense", "build", "stay", "fall", "oh", "nation", "plan", "cut", "college", "interest", "death",
            "course", "someone", "experience", "behind", "reach", "local", "kill", "six", "remain", "effect",
            "use", "yeah", "suggest", "class", "control", "raise", "care", "perhaps", "little", "late", "hard",
            "field", "else", "pass", "former", "sell", "major", "sometimes", "require", "along", "development",
            "themselves", "report", "role", "better", "economic", "effort", "decide", "rate", "strong", "possible",
            "heart", "drug", "show", "leader", "light", "voice", "air", "wife", "whole", "police", "mind",
            "finally", "pull", "return", "free", "military", "price", "report", "less", "according", "decision",
            "explain", "hope", "even", "develop", "view", "relationship", "carry", "town", "road", "drive",
            "arm", "true", "federal", "break", "better", "difference", "thank", "receive", "value", "international",
            "building", "action", "full", "model", "join", "season", "society", "because", "tax", "director",
            "early", "position", "player", "agree", "especially", "record", "pick", "wear", "paper", "special",
            "space", "ground", "form", "support", "event", "official", "whose", "matter", "everyone", "center",
            "couple", "site", "end", "project", "hit", "base", "activity", "star", "table", "need", "court",
            "produce", "eat", "american", "teach", "oil", "half", "situation", "easy", "cost", "industry",
            "figure", "face", "street", "image", "itself", "phone", "either", "data", "cover", "quite",
            "picture", "clear", "practice", "piece", "land", "recent", "describe", "product", "doctor", "wall",
            "patient", "worker", "news", "test", "movie", "certain", "north", "personal", "simply", "third",
            "technology", "catch", "step", "baby", "computer", "type", "attention", "draw", "film", "republican",
            "tree", "source", "red", "nearly", "organization", "choose", "cause", "hair", "look", "point",
            "century", "evidence", "window", "difficult", "listen", "soon", "culture", "billion", "chance",
            "brother", "energy", "period", "course", "summer", "less", "realize", "hundred", "available",
            "plant", "likely", "opportunity", "term", "short", "letter", "condition", "choice", "place",
            "single", "rule", "daughter", "administration", "south", "husband", "congress", "floor", "campaign",
            "material", "population", "well", "call", "economy", "medical", "hospital", "church", "close",
            "thousand", "risk", "current", "fire", "future", "wrong", "involve", "defense", "anyone", "increase",
            "security", "bank", "myself", "certainly", "west", "sport", "board", "seek", "per", "subject",
            "officer", "private", "rest", "behavior", "deal", "performance", "fight", "throw", "top", "quickly",
            "past", "goal", "bed", "order", "author", "fill", "represent", "focus", "foreign", "drop", "plan",
            "blood", "upon", "agency", "push", "nature", "color", "no", "recently", "store", "reduce", "sound",
            "note", "fine", "before", "near", "movement", "page", "enter", "share", "than", "common", "poor",
            "other", "natural", "race", "concern", "series", "significant", "similar", "hot", "language",
            "each", "usually", "response", "dead", "rise", "animal", "factor", "decade", "article", "shoot",
            "east", "save", "seven", "artist", "scene", "stock", "career", "despite", "central", "eight",
            "thus", "treatment", "beyond", "happy", "exactly", "protect", "approach", "lie", "size", "dog",
            "fund", "serious", "occur", "media", "ready", "sign", "thought", "list", "individual", "simple",
            "quality", "pressure", "accept", "answer", "hard", "resource", "identify", "left", "meeting",
            "determine", "prepare", "disease", "whatever", "success", "argue", "cup", "particularly", "amount",
            "ability", "staff", "recognize", "indicate", "character", "growth", "loss", "degree", "wonder",
            "attack", "herself", "traditional", "television", "box", "rich", "sweet", "nice", "drink", "glad",
            "apple", "orange", "umbrella", "elephant", "idea", "hour"
        )

        var freq = 2000
        for (word in commonWords) {
            val clean = word.lowercase(Locale.US)
            insertWord(clean, freq)
            allDictionaryWords[clean] = freq
            freq = maxOf(10, freq - 1)
        }
    }

    @Synchronized
    private fun insertWord(word: String, freq: Int) {
        var current = root
        for (ch in word) {
            current = current.children.getOrPut(ch) { TrieNode() }
        }
        current.isWord = true
        current.frequency = maxOf(current.frequency, freq)
        allDictionaryWords[word] = maxOf(allDictionaryWords[word] ?: 0, freq)
    }

    @Synchronized
    fun syncContactNames(names: Set<String>) {
        contactWords.clear()
        for (raw in names) {
            raw.split(Regex("\\s+")).forEach { part ->
                val clean = part.trim()
                if (clean.length in 2..30 && clean.all { it.isLetter() }) {
                    val lower = clean.lowercase(Locale.US)
                    contactWords.add(clean)
                    insertWord(lower, 1850)
                }
            }
        }
    }

    suspend fun syncLearnedWords(words: Set<String>) = withContext(Dispatchers.IO) {
        for (word in words) {
            val clean = word.trim().lowercase(Locale.US)
            if (clean.length in 2..35 && clean.all { it.isLetter() }) {
                learnedWords.add(clean)
                insertWord(clean, 2500)
            }
        }
    }

    fun isOffensive(word: String): Boolean {
        return offensiveWords.contains(word.trim().lowercase(Locale.US))
    }

    suspend fun getSuggestions(
        prefix: String,
        limit: Int = 3,
        blockOffensive: Boolean = true,
        includeContacts: Boolean = true
    ): List<String> = withContext(Dispatchers.IO) {
        if (prefix.isBlank()) return@withContext emptyList()
        val query = prefix.trim().lowercase(Locale.US)

        val contactMatches = if (includeContacts) {
            contactWords
                .filter { it.lowercase(Locale.US).startsWith(query) && !it.equals(prefix, ignoreCase = true) }
                .take(1)
        } else {
            emptyList()
        }

        var current = root
        for (ch in query) {
            val next = current.children[ch] ?: return@withContext contactMatches.take(limit)
            current = next
        }

        val results = mutableListOf<Pair<String, Int>>()
        collectWords(current, StringBuilder(query), results)

        val dictMatches = results
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.length })
            .map { it.first }
            .filter { candidate ->
                candidate != query &&
                    (!blockOffensive || !isOffensive(candidate)) &&
                    contactMatches.none { it.equals(candidate, ignoreCase = true) }
            }

        (contactMatches + dictMatches).take(limit)
    }

    fun getNextWordSuggestions(
        previousWord: String,
        limit: Int = 3,
        blockOffensive: Boolean = true
    ): List<String> {
        val clean = previousWord.trim().lowercase(Locale.US)
        if (clean.isEmpty()) return emptyList()
        val candidates = nextWordTransitions[clean] ?: listOf("and", "the", "to")
        return candidates
            .filter { !blockOffensive || !isOffensive(it) }
            .take(limit)
    }

    fun getSmartComposeSuggestion(textBeforeCursor: String, blockOffensive: Boolean = true): String? {
        val trimmed = textBeforeCursor.trimStart()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.US)
        val phraseMatches = listOf(
            "on my " to "way",
            "how are " to "you",
            "talk to " to "you soon",
            "sounds " to "good",
            "thank you " to "so much",
            "let me " to "know",
            "looking forward " to "to it",
            "be right " to "back",
            "good morning" to "!",
            "happy birth" to "birthday"
        )
        for ((trigger, completion) in phraseMatches) {
            if (lower.endsWith(trigger) && (!blockOffensive || !isOffensive(completion))) {
                return completion
            }
        }
        return null
    }

    fun getSmartReplies(textBeforeCursor: String, limit: Int = 3): List<String> {
        val trimmed = textBeforeCursor.trim()
        if (trimmed.isEmpty()) {
            return listOf("Sounds good!", "On my way", "Thanks!").take(limit)
        }
        return when {
            trimmed.endsWith("?") -> listOf("Yes!", "Sounds good", "Let me check").take(limit)
            trimmed.lowercase(Locale.US).endsWith("hello") || trimmed.lowercase(Locale.US).endsWith("hi") ->
                listOf("Hey!", "How are you?", "Good morning").take(limit)
            else -> emptyList()
        }
    }

    suspend fun getNextWordSuggestionsAsync(
        previousWord: String,
        limit: Int = 3,
        blockOffensive: Boolean = true
    ): List<String> = withContext(Dispatchers.IO) {
        getNextWordSuggestions(previousWord, limit, blockOffensive)
    }

    suspend fun getSmartComposeSuggestionAsync(
        textBeforeCursor: String,
        blockOffensive: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        getSmartComposeSuggestion(textBeforeCursor, blockOffensive)
    }

    suspend fun getSmartRepliesAsync(
        textBeforeCursor: String,
        limit: Int = 3
    ): List<String> = withContext(Dispatchers.IO) {
        getSmartReplies(textBeforeCursor, limit)
    }

    fun isWordCorrect(word: String): Boolean {
        val clean = word.trim().lowercase(Locale.US)
        if (clean.length <= 1 || clean.any { !it.isLetter() }) return true
        return allDictionaryWords.containsKey(clean) ||
            learnedWords.contains(clean) ||
            contactWords.any { it.equals(clean, ignoreCase = true) }
    }

    fun findMisspelledRanges(text: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        val wordRegex = Regex("[A-Za-z]{2,}")
        for (match in wordRegex.findAll(text)) {
            if (!isWordCorrect(match.value)) {
                ranges.add(match.range)
            }
        }
        return ranges
    }

    fun findGrammarRanges(text: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        // 1. Standalone lowercase "i"
        Regex("\\bi\\b").findAll(text).forEach { ranges.add(it.range) }
        // 2. Repeated adjacent words (e.g., "the the")
        Regex("\\b([A-Za-z]+)\\s+\\1\\b", RegexOption.IGNORE_CASE).findAll(text).forEach {
            ranges.add(it.range)
        }
        // 3. "a" followed by vowel-starting word (e.g., "a apple")
        Regex("\\ba\\s+[aeiou][A-Za-z]+\\b", RegexOption.IGNORE_CASE).findAll(text).forEach {
            ranges.add(it.range)
        }
        // 4. Lowercase sentence start after punctuation
        Regex("[.!?]\\s+([a-z][a-z]+)").findAll(text).forEach { match ->
            match.groups[1]?.range?.let { ranges.add(it) }
        }
        return ranges
    }

    fun getAutoCorrection(word: String, blockOffensive: Boolean = true): String? {
        val query = word.trim().lowercase(Locale.US)
        if (query.length < 3) return null

        commonTypoMap[query]?.let { return it }

        var current = root
        var exactMatch = true
        for (ch in query) {
            val next = current.children[ch]
            if (next == null) {
                exactMatch = false
                break
            }
            current = next
        }
        if (exactMatch && current.isWord) return null

        val searchPrefix = query.take(maxOf(2, query.length - 1))
        var prefixNode = root
        for (ch in searchPrefix) {
            prefixNode = prefixNode.children[ch] ?: return null
        }
        val results = mutableListOf<Pair<String, Int>>()
        collectWords(prefixNode, StringBuilder(searchPrefix), results)
        return results
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.length })
            .firstOrNull {
                it.first != query && it.second > 500 && (!blockOffensive || !isOffensive(it.first))
            }
            ?.first
    }

    suspend fun evaluateAutoCorrectionAsync(
        word: String,
        blockOffensive: Boolean = true
    ): String? = withContext(Dispatchers.IO) {
        getAutoCorrection(word, blockOffensive)
    }

    private fun collectWords(node: TrieNode, currentStr: StringBuilder, outList: MutableList<Pair<String, Int>>) {
        if (node.isWord) {
            outList.add(Pair(currentStr.toString(), node.frequency))
        }
        if (outList.size >= 50) return

        for ((ch, child) in node.children) {
            currentStr.append(ch)
            collectWords(child, currentStr, outList)
            currentStr.deleteCharAt(currentStr.length - 1)
        }
    }

    suspend fun learnWord(word: String): Boolean = withContext(Dispatchers.IO) {
        val clean = word.trim().lowercase(Locale.US)
        if (clean.length in 2..35 && clean.all { it.isLetter() }) {
            learnedWords.add(clean)
            insertWord(clean, 2500)
            return@withContext true
        }
        return@withContext false
    }

    /**
     * Fast synchronous gesture typing recognition used for live UI trail previews and drag updates.
     */
    fun getWordFromPathSync(
        keySequence: List<String>,
        limit: Int = 3,
        blockOffensive: Boolean = true
    ): List<String> {
        if (keySequence.isEmpty()) return emptyList()

        // Collapse consecutive identical keys: ['h', 'h', 'e', 'l', 'l', 'o'] -> ['h', 'e', 'l', 'o']
        val collapsedKeys = mutableListOf<Char>()
        for (key in keySequence) {
            val ch = key.firstOrNull()?.lowercaseChar() ?: continue
            if (collapsedKeys.isEmpty() || collapsedKeys.last() != ch) {
                collapsedKeys.add(ch)
            }
        }
        if (collapsedKeys.isEmpty()) return emptyList()

        val startChar = collapsedKeys.first()
        val endChar = collapsedKeys.last()

        if (collapsedKeys.size == 1) {
            return allDictionaryWords.keys
                .filter { it.startsWith(startChar) && (!blockOffensive || !isOffensive(it)) }
                .sortedByDescending { allDictionaryWords[it] ?: 0 }
                .take(limit)
        }

        val startNeighbors = qwertyNeighbors[startChar] ?: emptySet()
        val endNeighbors = qwertyNeighbors[endChar] ?: emptySet()

        val scored = mutableListOf<Pair<String, Int>>()

        for ((word, freq) in allDictionaryWords) {
            if (word.length < 2) continue
            if (blockOffensive && isOffensive(word)) continue

            val wFirst = word.first()
            val wLast = word.last()

            var startScore = 0
            if (wFirst == startChar) {
                startScore = 400
            } else if (startNeighbors.contains(wFirst)) {
                startScore = 150
            } else {
                continue
            }

            var endScore = 0
            if (wLast == endChar) {
                endScore = 400
            } else if (endNeighbors.contains(wLast)) {
                endScore = 150
            } else {
                continue
            }

            // Subsequence matching against collapsed keys
            var keyIdx = 0
            var matchedLetters = 0
            for (ch in word) {
                while (keyIdx < collapsedKeys.size && collapsedKeys[keyIdx] != ch) {
                    keyIdx++
                }
                if (keyIdx < collapsedKeys.size && collapsedKeys[keyIdx] == ch) {
                    matchedLetters++
                    keyIdx++
                }
            }

            val matchRatio = matchedLetters.toFloat() / word.length
            if (matchRatio >= 0.70f) {
                val lengthDiffPenalty = abs(collapsedKeys.size - word.length) * 12
                val totalScore = (matchRatio * 800).toInt() + startScore + endScore + (freq / 3) - lengthDiffPenalty
                scored.add(Pair(word, totalScore))
            }
        }

        return scored
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(limit)
    }

    suspend fun getWordFromPath(
        keySequence: List<String>,
        limit: Int = 3,
        blockOffensive: Boolean = true
    ): List<String> = withContext(Dispatchers.IO) {
        getWordFromPathSync(keySequence, limit, blockOffensive)
    }
}
