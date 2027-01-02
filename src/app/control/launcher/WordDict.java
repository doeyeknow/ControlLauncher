/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.concurrent.AbstractCircuitBreaker;
import org.bouncycastle.asn1.eac.EACTags;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;

public final class WordDict {
    static final String DIGIT_CHARS = "0123456789abcdefghij";
    static final char ESCAPE = '~';
    static final String LEAD_CHARS = "klmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    static final int LONG_BASE = 1240;
    static final int LONG_SPAN = 10009776;
    public static final int MAX_CODES = 1240;
    static final int MAX_ESCAPE_RUN = 99;
    static final int MAX_INDEX = 10011015;
    static final int MAX_TEACH_BLOCK_BYTES = 4096;
    static final String NOTE_CORRUPT = "Couldn't decode this message — shown as sent.";
    static final String NOTE_NEWER = "Sent with a newer word list — shown as sent.";
    static final String NOTE_UNTAUGHT = "Uses words this phone hasn't learned yet — shown as sent.";
    static final String SUB_DIGITS = "₀₁₂₃₄₅₆₇₈₉";
    static final String SUPER_DIGITS = "⁰¹²³⁴⁵⁶⁷⁸⁹";
    static final String SYMBOLS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    static final int TEACH_PER_MESSAGE = 50;
    public static final int VERSION = 2;
    static final String[] WORDS = {"the", "of", "and", "a", "to", "in", "is", "you", "that", "it", "he", "was", "for", BooleanUtils.ON, "are", "as", "with", "his", "they", "I", "at", "be", "this", "have", "from", "or", "one", "had", "by", "but", "not", "what", "all", "were", "we", "when", "your", "can", "said", "there", "use", "an", "each", "which", "she", "do", "how", "their", "if", "will", "up", "other", "about", "out", "many", "then", "them", "these", "so", "some", "her", "would", "make", "like", "him", "into", "time", "has", "look", "two", "more", "write", "go", "see", SubscriptionService.EXTRA_NUMBER, BooleanUtils.NO, "way", "could", "people", "my", "than", "first", "water", "been", "call", "who", "its", "now", "find", "long", "down", "day", "did", "get", "come", "made", "may", "part", "over", "new", "sound", "take", "only", "little", "work", "know", "place", "year", LiveRelay.TYPE, "me", "back", "give", "most", "very", "after", "thing", "our", "just", FinderChrome.SORT_NAME, "good", "sentence", "man", "think", "say", "great", "where", "help", "through", "much", "before", "line", "right", "too", "old", AudioKeyListenActivity.EXPECT_ANY, "same", "tell", "boy", "follow", "came", "want", "show", "also", "around", "form", "three", "small", "set", "put", "end", "does", "another", "well", "large", "must", "big", "even", "such", "because", "turn", "here", "why", "ask", "went", "men", "read", "need", "land", "different", "home", "us", "move", "try", "kind", "hand", "picture", "again", "change", "off", "play", "spell", "air", "away", "animal", "house", "point", "page", "letter", "mother", "answer", "found", "study", "still", "learn", "should", "world", "high", "every", "near", "add", "food", "between", "own", "below", "country", "plant", "last", "school", "father", "keep", "tree", "never", "start", "city", "earth", "eye", "light", "thought", "head", "under", "story", "saw", "left", "few", "while", "along", "might", "close", "something", "seem", "next", "hard", AbstractCircuitBreaker.PROPERTY_NAME, "example", "begin", "life", "always", "those", "both", "paper", "together", "got", "group", "often", "run", "dog", "horse", "cat", "fish", "bird", "friend", "four", "five", "six", "seven", "eight", "nine", "ten", "zero", "hundred", "thousand", "million", "second", "third", "once", "twice", "am", "cannot", "yet", "until", "since", "although", "though", "whether", "either", "neither", "among", "within", "without", "toward", "towards", "across", "behind", "beside", "during", "except", "inside", "outside", "above", "against", "ago", "thus", "however", "perhaps", "maybe", "probably", "certainly", "definitely", "really", "quite", "rather", "almost", "nearly", "hardly", "ever", "sometimes", "rarely", "usually", "daily", "soon", "already", "anyway", "anywhere", "somewhere", "nowhere", "everywhere", "anyone", "someone", "everyone", "nobody", "anything", "everything", "nothing", "whose", "myself", "yourself", "himself", "herself", "themselves", "mine", "yours", "ours", "being", "having", "done", "doing", "feel", "become", "leave", "let", "talk", "hear", "believe", "hold", "bring", "happen", "sit", "stand", "lose", "pay", "meet", "include", "continue", "lead", "understand", "watch", "stop", "create", "speak", "spend", "grow", "walk", "teach", "offer", "remember", "love", "consider", "appear", "buy", "wait", "serve", "die", "send", AudioKeyListenActivity.EXTRA_EXPECT, "build", "stay", "fall", "cut", "reach", "kill", "remain", "suggest", "raise", "pass", "sell", "require", "report", "decide", "pull", "return", "explain", "hope", "develop", "carry", "break", "receive", "agree", "support", "hit", "produce", FinderChrome.VIEW_COVER, "catch", "draw", "choose", "eat", "drink", "sleep", "wake", "drive", "ride", "fly", "swim", "jump", "climb", "dance", "sing", "laugh", "cry", "smile", "shout", "whisper", "listen", "smell", "taste", "touch", "clean", "wash", "fix", "check", "wear", "save", "pick", "throw", "push", "lift", "drop", "grab", "share", "search", "reply", "thank", "welcome", "invite", "visit", "travel", "arrive", "enter", "exit", "cross", "guide", "plan", "prefer", "wish", "wonder", "guess", "suppose", "realize", "notice", "forget", "remind", "promise", "argue", "fight", "win", "beat", "defend", "protect", "attack", "hide", "seek", "avoid", "escape", "chase", "steal", "borrow", "lend", "owe", "cost", "earn", "trade", "order", "deliver", "ship", "pack", "store", "load", "fill", "empty", "burn", "smoke", "wave", "ring", "flash", "shine", "rise", "blow", "rush", "hurry", "race", "explore", "discover", "invent", "design", "paint", "record", "film", "copy", "paste", "print", "scan", "file", FinderChrome.SORT_TYPE, "text", "message", "email", "post", "publish", "sign", "seal", "stamp", "mark", AnnotatedPrivateKey.LABEL, "tag", "greet", "introduce", "present", "represent", "describe", "define", "discuss", "mention", "comment", "note", "quote", "refer", "recommend", "advise", "warn", "inform", "announce", "declare", "state", "claim", "insist", "demand", "request", "beg", "pray", "swear", "consent", "approve", "allow", "permit", "forbid", "ban", "block", "prevent", "halt", "pause", "resume", "finish", "complete", "quit", "cancel", "delay", "postpone", "speed", "slow", "park", "crash", "bump", "explode", "collapse", "destroy", "ruin", "damage", "harm", "hurt", "injure", "heal", "cure", "treat", "examine", "test", "measure", "weigh", "count", "calculate", "subtract", "multiply", "divide", "estimate", "solve", "prove", "confirm", "train", "practice", "research", "review", "verify", "join", "vote", "control", "install", "garden", "appreciate", "admire", "obey", "resist", "told", "knew", "took", "gave", "felt", "became", "brought", "began", "kept", "held", "wrote", "stood", "heard", "meant", "met", "ran", "paid", "sat", "spoke", "lay", "led", "understood", "spent", "grew", "taught", "bought", SentReplies.SENT, "built", "fell", "sold", "broke", "caught", "drew", "chose", "ate", "drank", "slept", "woke", "drove", "rode", "flew", "swam", "threw", "forgot", "fought", "won", "forgotten", "given", "taken", "seen", "known", "begun", "written", "spoken", "grown", "fallen", "drawn", "chosen", "eaten", "driven", "flown", "sworn", "woman", "child", "family", "student", "problem", "case", "week", "company", "system", "program", "question", "government", "night", "room", "area", "money", "fact", "month", "lot", "book", "job", "word", "business", "issue", "side", "power", "hour", "game", "member", "law", "car", "community", "team", "minute", "idea", "kid", SceneStats.EL_BODY, "information", "parent", "face", "others", "level", "office", "door", "health", "person", "art", "war", "history", "party", "result", "morning", "girl", "guy", "moment", "teacher", "force", "education", "foot", "age", "policy", "process", "music", "human", "market", "sense", "nation", "college", "interest", "death", "course", "experience", "effect", "class", "care", "field", "development", "role", "effort", "rate", "heart", "drug", "leader", WalkieMode.STORE_VOICE, "wife", "police", "mind", "price", "decision", "son", "view", "relationship", "town", "road", "arm", "difference", "value", "building", "action", "model", "season", "society", "tax", "director", "position", "player", "space", "ground", "event", "official", "matter", "center", "couple", "site", "project", "activity", "star", "table", "court", "oil", "situation", "industry", "figure", "street", "image", "phone", "data", "piece", "product", "doctor", "wall", "patient", "worker", "news", "movie", "north", "technology", "step", "baby", "computer", "attention", "source", "organization", "cause", "hair", "century", "evidence", "window", "energy", "period", "summer", "opportunity", "term", "condition", "choice", "daughter", "south", "husband", "floor", "material", "population", "economy", "hospital", "church", "future", "security", "bank", "west", "sport", "board", "subject", "officer", "rest", "behavior", "deal", "performance", "goal", "bed", "author", "focus", "blood", "agency", "nature", Backgrounds.TYPE_COLOR, "movement", "concern", "worth", "chair", "kitchen", "bathroom", "bedroom", "garage", "yard", "roof", "stairs", "key", "lock", "toilet", "truck", "bus", "plane", "bike", "boat", "bridge", "corner", "traffic", "parking", "gas", "station", "shop", "restaurant", "hotel", "university", "airport", "chicken", "orange", "bread", "cheese", "milk", "egg", "butter", "rice", "pizza", "meat", "coffee", "tea", "breakfast", "lunch", "dinner", "ice", "shirt", "pants", "dress", "hat", "shoes", "glasses", "wallet", "bag", SceneStats.BATTERY, "card", "song", "tool", "box", "cup", "glass", "plate", "bowl", "knife", "map", "dollar", "bill", "sale", "discount", "bad", "young", "hot", "cold", "warm", "cool", "fast", "strong", "weak", "happy", "sad", "angry", "tired", "hungry", "thirsty", "sick", "busy", "free", "ready", "sure", "wrong", "true", "false", "real", "important", "best", "worst", "better", "worse", "less", "least", "whole", PowerEfficiency.REFRESH_FULL, "safe", "quiet", "dark", "sorry", "clear", "dead", "special", "friendly", "red", "blue", "green", "yellow", "black", "white", "purple", "pink", "brown", "gray", "today", "tomorrow", "yesterday", "later", "afternoon", "evening", "tonight", FinderChrome.SORT_DATE, "weekend", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday", "january", "february", "april", "june", "july", "august", "september", "october", "november", 
    "december", "spring", "winter", "eleven", "twelve", "twenty", "thirty", "forty", "fifty", "sister", "brother", "children", "kids", "parents", "grandma", "grandpa", BooleanUtils.YES, "yeah", "yep", "nope", "okay", "ok", "hi", "hello", "hey", "bye", "goodbye", "please", "thanks", "rain", "snow", "sun", "moon", Backgrounds.TYPE_SKY, "don't", "can't", "won't", "isn't", "aren't", "wasn't", "weren't", "haven't", "hasn't", "hadn't", "doesn't", "didn't", "couldn't", "shouldn't", "wouldn't", "mustn't", "let's", "that's", "there's", "here's", "what's", "where's", "when's", "why's", "how's", "who's", "she's", "he's", "we're", "they're", "we've", "they've", "you've", "you'll", "we'll", "they'll", "he'll", "she'll", "it'll", "that'll", "there'll", "you'd", "we'd", "they'd", "he'd", "she'd", "it'd", "that'd", "I'm", "I'll", "I'd", "I've", "you're", "it's", "gonna", "wanna", "gotta", AudioKeyListenActivity.EXPECT_CHANNEL, "channels", AudioKeyListenActivity.EXPECT_MESH, "relay", KeyInvite.KIND_WALKIE, "talkie", "listening", "bridged", "bridging", "gateway", AudioKeyListenActivity.EXPECT_CONTACT, "contacts", "invites", "filter", "frequency", "tune", "tuned", SceneStats.SIGNAL, "broadcast", "volume", "speaker", "microphone", "antenna", "transmit", "receiver", "sender", "audio", "phones", "android", "update", "updated", "version", "profile", "keys", "encryption", "encrypted", "password", "settings", "notification", "notifications", "subscription", "subscribed", "subscribe", "favorite", Prefs.KEY_FAVORITES, "blocked", "blocklist", "browser", "bookmark", "bookmarks", "download", "upload", "installed", "hotspot", "bluetooth", "wifi", "network", "internet", "offline", "online", "connect", "connected", "connection", "disconnect", "disconnected", "server", "device", "devices", "button", "menu", "swipe", "theme", "backup", "restore", "import", "export", MeshInternet.STATE_SHARING, "host", "hosting", "joined", "members", "thread", "conversation", "forward", "delete", "deleted", "remove", "info", "status", "error", SentReplies.FAILED, "success", "warning", "alert", "emergency", "location", "gps", "directions", "arrival", "launcher", "app", "apps", "account", "code", "codes", "range", "roger", "base", "mobile"};
    private static final WordTable BUILTIN = WordTable.fromWords(WORDS);
    private static volatile WordTable ACTIVE = BUILTIN;

    private WordDict() {
    }

    static WordTable activeTable() {
        return ACTIVE;
    }

    public static void setActiveTable(WordTable wordTable) {
        if (wordTable == null) {
            wordTable = BUILTIN;
        }
        ACTIVE = wordTable;
    }

    static WordTable builtinTable() {
        return BUILTIN;
    }

    public static int size() {
        return WORDS.length;
    }

    static String wordAt(int i) {
        return (i < 0 || i >= WORDS.length) ? "" : WORDS[i];
    }

    static String codeFor(int i) {
        if (i < 0 || i > MAX_INDEX) {
            return "";
        }
        if (i < 1240) {
            char cCharAt = SYMBOLS.charAt(i / 20);
            return new StringBuilder().append(cCharAt).append(DIGIT_CHARS.charAt(i % 20)).toString();
        }
        int i2 = i - 1240;
        int i3 = i2 / 161448;
        int i4 = i2 % 161448;
        int i5 = i4 / 3844;
        int i6 = i4 % 3844;
        char cCharAt2 = SYMBOLS.charAt(i3);
        char cCharAt3 = LEAD_CHARS.charAt(i5);
        char cCharAt4 = SYMBOLS.charAt(i6 / 62);
        return new StringBuilder().append(cCharAt2).append(cCharAt3).append(cCharAt4).append(SYMBOLS.charAt(i6 % 62)).toString();
    }

    static int[] parseCode(String str, int i) {
        int iIndexOf;
        int i2;
        int i3;
        if (str == null || i < 0 || i >= str.length() || (iIndexOf = SYMBOLS.indexOf(str.charAt(i))) < 0 || (i2 = i + 1) >= str.length()) {
            return null;
        }
        char cCharAt = str.charAt(i2);
        int iIndexOf2 = DIGIT_CHARS.indexOf(cCharAt);
        if (iIndexOf2 >= 0) {
            return new int[]{(iIndexOf * 20) + iIndexOf2, 2};
        }
        int iIndexOf3 = LEAD_CHARS.indexOf(cCharAt);
        if (iIndexOf3 < 0 || (i3 = i + 3) >= str.length()) {
            return null;
        }
        int iIndexOf4 = SYMBOLS.indexOf(str.charAt(i + 2));
        int iIndexOf5 = SYMBOLS.indexOf(str.charAt(i3));
        if (iIndexOf4 < 0 || iIndexOf5 < 0) {
            return null;
        }
        return new int[]{(((iIndexOf * 42) + iIndexOf3) * 62 * 62) + (iIndexOf4 * 62) + iIndexOf5 + 1240, 4};
    }

    static int parseCodeString(String str) {
        int[] code;
        if (str == null || (code = parseCode(str, 0)) == null || code[1] != str.length()) {
            return -1;
        }
        return code[0];
    }

    public static String displayForm(int i) {
        if (i < 0 || i > MAX_INDEX) {
            return "?";
        }
        if (i >= 1240) {
            return codeFor(i);
        }
        int i2 = i % 20;
        int i3 = i2 / 2;
        boolean z = i2 % 2 == 1;
        return new StringBuilder().append(SYMBOLS.charAt(i / 20)).append(z ? SUB_DIGITS.charAt(i3) : SUPER_DIGITS.charAt(i3)).toString();
    }

    public static String wireDisplayForm(String str) {
        int escapeLength;
        int i;
        if (str == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        int length = str.length();
        int i2 = 0;
        while (i2 < length) {
            try {
                char cCharAt = str.charAt(i2);
                if (cCharAt == '~') {
                    int i3 = i2 + 3;
                    if (i3 <= length && (escapeLength = parseEscapeLength(str.charAt(i2 + 1), str.charAt(i2 + 2))) >= 1 && (i = i3 + escapeLength) <= length) {
                        sb.append((CharSequence) str, i3, i);
                        i2 += escapeLength + 3;
                    }
                    return null;
                }
                if (isSymbol(cCharAt)) {
                    int[] code = parseCode(str, i2);
                    if (code == null) {
                        return null;
                    }
                    sb.append(displayForm(code[0]));
                    i2 += code[1];
                } else {
                    if (!isLiteral(cCharAt)) {
                        return null;
                    }
                    sb.append(cCharAt);
                    i2++;
                }
            } catch (Exception e) {
                return null;
            }
        }
        return sb.toString();
    }

    public static final class Result {
        public final Set<Integer> adopted;
        public final String note;
        public final String text;

        Result(String str, String str2) {
            this(str, str2, new HashSet());
        }

        Result(String str, String str2, Set<Integer> set) {
            this.text = str;
            this.note = str2;
            this.adopted = set == null ? new HashSet<>() : set;
        }
    }

    public static final class Encoded {
        public final Set<Integer> newlyTaught;
        public final String teach;
        public final int version;
        public final String wire;

        Encoded(String str, int i, String str2, Set<Integer> set) {
            this.wire = str;
            this.version = i;
            this.teach = str2;
            this.newlyTaught = set;
        }
    }

    public static String encode(String str) {
        Encoded encodedEncodeScoped = encodeScoped(str, new HashSet(), false);
        if (encodedEncodeScoped == null) {
            return null;
        }
        return encodedEncodeScoped.wire;
    }

    public static Encoded encodeScoped(String str, Set<Integer> set) {
        return encodeScoped(str, set, true);
    }

    private static Encoded encodeScoped(String str, Set<Integer> set, boolean z) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        WordTable wordTable = ACTIVE;
        if (set == null) {
            set = new HashSet<>();
        }
        ArrayList arrayList = new ArrayList();
        WireBuild wireBuildBuildWireScoped = buildWireScoped(str, wordTable, set, arrayList, z);
        String strBuild = (!z || arrayList.isEmpty()) ? "" : TeachBlock.build(arrayList);
        int i = wireBuildBuildWireScoped.maxIndex >= WORDS.length ? 2 : 1;
        HashSet hashSet = new HashSet();
        if (!strBuild.isEmpty()) {
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                hashSet.add(Integer.valueOf(((TeachBlock.Entry) it.next()).index));
            }
        }
        return new Encoded(wireBuildBuildWireScoped.wire, i, strBuild, hashSet);
    }

    static final class WireBuild {
        final int maxIndex;
        final String wire;

        WireBuild(String str, int i) {
            this.wire = str;
            this.maxIndex = i;
        }
    }

    public static String escapeOnly(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < str.length()) {
            int iMin = Math.min(MAX_ESCAPE_RUN, str.length() - i);
            sb.append(ESCAPE);
            sb.append((char) ((iMin / 10) + 48));
            sb.append((char) ((iMin % 10) + 48));
            int i2 = iMin + i;
            sb.append((CharSequence) str, i, i2);
            i = i2;
        }
        return sb.toString();
    }

    static String buildWire(String str) {
        return buildWireScoped(str, ACTIVE, new HashSet(), new ArrayList(), false).wire;
    }

    static WireBuild buildWireScoped(String str, WordTable wordTable, Set<Integer> set, List<TeachBlock.Entry> list, boolean z) {
        Integer numEncodable;
        StringBuilder sb = new StringBuilder();
        SentenceState sentenceState = new SentenceState();
        int length = str.length();
        int i = 0;
        int iIntValue = -1;
        while (i < length) {
            char cCharAt = str.charAt(i);
            if (isWordChar(cCharAt)) {
                int i2 = i + 1;
                while (i2 < length && isWordChar(str.charAt(i2))) {
                    i2++;
                }
                String strSubstring = str.substring(i, i2);
                if (hasLetter(strSubstring) && (numEncodable = encodable(strSubstring, sentenceState, wordTable, set, list, z)) != null) {
                    sb.append(codeFor(numEncodable.intValue()));
                    if (numEncodable.intValue() > iIntValue) {
                        iIntValue = numEncodable.intValue();
                    }
                } else {
                    appendEscaped(sb, strSubstring);
                }
                sentenceState.advance(strSubstring);
                i = i2;
            } else if (isLiteral(cCharAt)) {
                int i3 = i + 1;
                while (i3 < length && isLiteral(str.charAt(i3))) {
                    i3++;
                }
                String strSubstring2 = str.substring(i, i3);
                sb.append(strSubstring2);
                sentenceState.advance(strSubstring2);
                i = i3;
            } else {
                int i4 = i + 1;
                while (i4 < length && !isWordChar(str.charAt(i4)) && !isLiteral(str.charAt(i4))) {
                    i4++;
                }
                appendEscaped(sb, str.substring(i, i4));
                sentenceState.advance(str.substring(i, i4));
                i = i4;
            }
        }
        return new WireBuild(sb.toString(), iIntValue);
    }

    private static Integer encodable(String str, SentenceState sentenceState, WordTable wordTable, Set<Integer> set, List<TeachBlock.Entry> list, boolean z) {
        String strWordAt;
        boolean z2;
        String lowerCase = str.toLowerCase(Locale.ROOT);
        Integer numBaseIndex = wordTable.baseIndex(lowerCase);
        if (numBaseIndex != null) {
            String strBaseWordAt = wordTable.baseWordAt(numBaseIndex.intValue());
            if (strBaseWordAt == null || !formMatches(str, lowerCase, strBaseWordAt, sentenceState)) {
                return null;
            }
            return numBaseIndex;
        }
        Integer numLearnedIndex = wordTable.learnedIndex(lowerCase);
        if (numLearnedIndex == null || (strWordAt = wordTable.wordAt(numLearnedIndex.intValue())) == null || !formMatches(str, lowerCase, strWordAt, sentenceState)) {
            return null;
        }
        if (set.contains(numLearnedIndex)) {
            return numLearnedIndex;
        }
        if (z && list != null && list.size() < 50) {
            Iterator<TeachBlock.Entry> it = list.iterator();
            while (true) {
                if (!it.hasNext()) {
                    z2 = false;
                    break;
                }
                if (it.next().index == numLearnedIndex.intValue()) {
                    z2 = true;
                    break;
                }
            }
            if (!z2) {
                list.add(new TeachBlock.Entry(strWordAt, numLearnedIndex.intValue()));
            }
        }
        return null;
    }

    private static boolean formMatches(String str, String str2, String str3, SentenceState sentenceState) {
        if (str.equals(str3) || str.equals(str2)) {
            return true;
        }
        return sentenceState.sentenceStart() && isCapitalized(str);
    }

    static boolean isCapitalized(String str) {
        if (str.isEmpty() || !Character.isUpperCase(str.charAt(0))) {
            return false;
        }
        for (int i = 1; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (Character.isLetter(cCharAt) && !Character.isLowerCase(cCharAt)) {
                return false;
            }
        }
        return true;
    }

    static boolean isAllLower(String str) {
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (Character.isLetter(cCharAt) && !Character.isLowerCase(cCharAt)) {
                return false;
            }
        }
        return true;
    }

    static boolean isWordChar(char c) {
        return Character.isLetter(c) || c == '\'';
    }

    static boolean hasLetter(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (Character.isLetter(str.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    static boolean isLiteral(char c) {
        if (Character.isWhitespace(c)) {
            return true;
        }
        switch (c) {
            case '!':
            case '\"':
            case '#':
            case '$':
            case EACTags.APPLICATION_EFFECTIVE_DATE /* 37 */:
            case EACTags.CARD_EFFECTIVE_DATE /* 38 */:
            case '(':
            case EACTags.INTERCHANGE_PROFILE /* 41 */:
            case EACTags.CURRENCY_CODE /* 42 */:
            case EACTags.DATE_OF_BIRTH /* 43 */:
            case EACTags.CARDHOLDER_NATIONALITY /* 44 */:
            case EACTags.LANGUAGE_PREFERENCES /* 45 */:
            case '.':
            case '/':
            case EACTags.DYNAMIC_INTERNAL_AUTHENTIFICATION /* 58 */:
            case EACTags.DYNAMIC_EXTERNAL_AUTHENTIFICATION /* 59 */:
            case '<':
            case '=':
            case '>':
            case '?':
            case '@':
            case '[':
            case '\\':
            case ']':
            case '^':
            case '_':
            case '`':
            case '{':
            case '|':
            case '}':
            case 171:
            case 187:
            case 8211:
            case 8212:
            case 8216:
            case 8217:
            case 8220:
            case 8221:
                return true;
            default:
                return false;
        }
    }

    static void appendEscaped(StringBuilder sb, String str) {
        int i = 0;
        while (i < str.length()) {
            int iMin = Math.min(MAX_ESCAPE_RUN, str.length() - i);
            sb.append(ESCAPE);
            if (iMin < 10) {
                sb.append('0');
            }
            sb.append(iMin);
            int i2 = iMin + i;
            sb.append((CharSequence) str, i, i2);
            i = i2;
        }
    }

    public static Result decodeMarked(String str, int i) {
        return decodeMarked(str, i, null);
    }

    public static Result decodeMarked(String str, int i, String str2) {
        Set<Integer> setApplyTeach = applyTeach(str2);
        if (i != 0) {
            Result resultDecode = decode(str, i);
            return setApplyTeach.isEmpty() ? resultDecode : new Result(resultDecode.text, resultDecode.note, setApplyTeach);
        }
        if (str == null) {
            str = "";
        }
        return new Result(str, null, setApplyTeach);
    }

    static Set<Integer> applyTeach(String str) {
        HashSet hashSet = new HashSet();
        if (str == null || str.isEmpty() || str.getBytes(StandardCharsets.UTF_8).length > 4096) {
            return hashSet;
        }
        WordTable wordTable = ACTIVE;
        try {
            for (TeachBlock.Entry entry : TeachBlock.parse(str)) {
                wordTable.adopt(entry.word, entry.index);
                if (entry.word.equals(wordTable.wordAt(entry.index))) {
                    hashSet.add(Integer.valueOf(entry.index));
                }
            }
        } catch (Exception e) {
        }
        return hashSet;
    }

    public static Result decodeCoded(String str, String str2) {
        Set<Integer> setApplyTeach = applyTeach(str2);
        Result resultDecodeImpl = decodeImpl(str, 2, true);
        return setApplyTeach.isEmpty() ? resultDecodeImpl : new Result(resultDecodeImpl.text, resultDecodeImpl.note, setApplyTeach);
    }

    public static Result decode(String str, int i) {
        return decodeImpl(str, i, false);
    }

    private static Result decodeImpl(String str, int i, boolean z) {
        int i2;
        if (str == null) {
            return new Result("", NOTE_CORRUPT);
        }
        if (i > 2) {
            return new Result(str, "Sent with a newer word list (v" + i + ") — shown as sent.");
        }
        if (i < 1) {
            return new Result(str, NOTE_CORRUPT);
        }
        WordTable wordTable = ACTIVE;
        StringBuilder sb = new StringBuilder();
        SentenceState sentenceState = new SentenceState();
        int length = str.length();
        int i3 = 0;
        while (i3 < length) {
            try {
                char cCharAt = str.charAt(i3);
                if (cCharAt == '~') {
                    int i4 = i3 + 3;
                    if (i4 > length) {
                        return corrupt(str);
                    }
                    int escapeLength = parseEscapeLength(str.charAt(i3 + 1), str.charAt(i3 + 2));
                    if (escapeLength >= 1 && (i2 = i4 + escapeLength) <= length) {
                        String strSubstring = str.substring(i4, i2);
                        sb.append(strSubstring);
                        sentenceState.advance(strSubstring);
                        i3 += escapeLength + 3;
                        // 3.383 audit fix: this fell
                        // through to corrupt() after
                        // EVERY valid escape run, so
                        // any dictionary message with
                        // an escaped word showed raw.
                        continue;
                    }
                    return corrupt(str);
                }
                if (isSymbol(cCharAt)) {
                    int[] code = parseCode(str, i3);
                    if (code == null) {
                        return corrupt(str);
                    }
                    int i5 = code[0];
                    int i6 = code[1];
                    if (i == 1 && (i6 != 2 || i5 >= WORDS.length)) {
                        return corrupt(str);
                    }
                    String strResolve = resolve(wordTable, i5);
                    if (strResolve == null) {
                        if (i5 >= wordTable.baseCount() && i5 < 5000000) {
                            return new Result(str, NOTE_NEWER);
                        }
                        if (i5 >= 5000000) {
                            return new Result(str, NOTE_UNTAUGHT);
                        }
                        return corrupt(str);
                    }
                    if (sentenceState.sentenceStart() && isAllLower(strResolve)) {
                        strResolve = capitalize(strResolve);
                    }
                    sb.append(strResolve);
                    sentenceState.advance(strResolve);
                    i3 += i6;
                } else {
                    if (z && !isLiteral(cCharAt)) {
                        return corrupt(str);
                    }
                    sb.append(cCharAt);
                    sentenceState.advance(cCharAt);
                    i3++;
                }
            } catch (Exception e) {
                return corrupt(str);
            }
        }
        return new Result(sb.toString(), null);
    }

    private static String resolve(WordTable wordTable, int i) {
        if (i < 0) {
            return null;
        }
        return i < wordTable.baseCount() ? wordTable.baseWordAt(i) : wordTable.wordAt(i);
    }

    private static Result corrupt(String str) {
        return new Result(str, NOTE_CORRUPT);
    }

    static int parseEscapeLength(char c, char c2) {
        if (c < '0' || c > '9' || c2 < '0' || c2 > '9') {
            return -1;
        }
        return ((c - '0') * 10) + (c2 - '0');
    }

    static boolean isSymbol(char c) {
        return SYMBOLS.indexOf(c) >= 0;
    }

    static String capitalize(String str) {
        if (str.isEmpty()) {
            return str;
        }
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }

    static final class SentenceState {
        private char lastNonWs;
        private boolean seenLetter;
        private boolean wsSinceNonWs;

        SentenceState() {
        }

        boolean sentenceStart() {
            if (!this.seenLetter) {
                return true;
            }
            if (this.wsSinceNonWs) {
                return this.lastNonWs == '.' || this.lastNonWs == '!' || this.lastNonWs == '?';
            }
            return false;
        }

        void advance(String str) {
            for (int i = 0; i < str.length(); i++) {
                advance(str.charAt(i));
            }
        }

        void advance(char c) {
            if (Character.isWhitespace(c)) {
                this.wsSinceNonWs = true;
                return;
            }
            if (Character.isLetter(c)) {
                this.seenLetter = true;
            }
            this.lastNonWs = c;
            this.wsSinceNonWs = false;
        }
    }
}
