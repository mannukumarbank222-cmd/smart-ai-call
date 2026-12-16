package com.smartai.call;

import java.text.Normalizer;
import java.util.Locale;

/** Local, deterministic intent recognition. No external AI service. */
public final class AssistantIntent {
    public enum Kind { CAPABILITIES, AUTO_ANSWER_SETTINGS, ANSWER_NOW, CALL_HISTORY, PERMISSIONS, VOICE_SETTINGS, UNKNOWN }
    private AssistantIntent() {}
    public static String normalize(String raw) {
        if (raw == null) return "";
        return Normalizer.normalize(raw, Normalizer.Form.NFKC)
            .toLowerCase(Locale.ROOT)
            .replaceAll("[\\p{Punct}।॥]+", " ")
            .replaceAll("\\s+", " ").trim();
    }
    private static boolean any(String value, String... patterns) {
        for (String p : patterns) if (value.contains(p)) return true;
        return false;
    }
    public static Kind classify(String raw) {
        String q = normalize(raw);
        boolean can = any(q, "सकते", "सकता", "सकती", "कर पाते", "करोगे", "kar sak", "kr sak", "kar pa", "can you", "can i", "you can", "do you do", "are you able");
        boolean work = any(q, "काम", "कम", "कार्य", "क्या", "क्या क्या", "kaam", "kam", "kya", "what", "help", "features", "feature", "capabilit", "फीचर", "फीचर्स", "सुविधा", "मदद");
        if (any(q, "what can you do", "what do you do", "your capabilities", "your features", "how can you help", "अपने काम बत", "अपना काम बत", "apna kam bata", "apna kaam bata", "कौन कौन से काम", "कौन कौन सा काम", "kaun kaun se kam", "kaun kaun se kaam", "क्या क्या काम", "क्या काम करते", "what are your features", "आपकी सुविधाएं", "help me use", "फीचर बत", "सुविधाएं बत")
                || (can && work) || q.equals("help") || q.equals("मदद")) return Kind.CAPABILITIES;
        if (any(q,"ऑटो आंसर","ऑटो आंसरिंग","स्वतः कॉल","अपने आप कॉल","auto answer","auto pickup","automatic answer","apne aap call")) return Kind.AUTO_ANSWER_SETTINGS;
        // Only imperative, exact phrases can request answering a currently ringing call.
        if (q.equals("कॉल उठाओ") || q.equals("फोन उठाओ") || q.equals("कॉल उठाइए")
                || q.equals("फोन उठाइए") || q.equals("call uthao") || q.equals("phone uthao")
                || q.equals("answer the call") || q.equals("answer call") || q.equals("pick up the call")) return Kind.ANSWER_NOW;
        if (any(q,"कॉल हिस्ट्री","कॉल की जानकारी","call history","call log","कॉल लॉग","call histry")) return Kind.CALL_HISTORY;
        if (any(q,"अनुमति दिख","परमिशन","permission","permissions","अनुमतियां","अनुमतियाँ")) return Kind.PERMISSIONS;
        if (any(q,"आवाज सेटिंग","आवाज़ सेटिंग","voice settings","voice setting")) return Kind.VOICE_SETTINGS;
        return Kind.UNKNOWN;
    }
    public static String capabilities(boolean hi) {
        return hi
            ? "मैं स्मार्ट ए आई कॉल असिस्टेंट हूँ। मैं हिंदी और अंग्रेजी में बोलकर सामान्य सवालों का जवाब दे सकता हूँ। नाम, समय और तारीख बता सकता हूँ। नंबर बोलने पर डायलर खोल सकता हूँ और कॉल हिस्ट्री दिखा सकता हूँ। अनुमति मिलने पर आने वाली कॉल उठाने का प्रयास करता हूँ। आप निर्देश और कॉल के बाद निजी वॉइस नोट सेव कर सकते हैं। मैं अभी असली फोन कॉल में ए आई की आवाज भेज नहीं सकता और फोन बातचीत रिकॉर्ड नहीं कर सकता।"
            : "I am Smart AI Call Assistant. I can answer basic questions in Hindi and English, tell your name, date and time, open the dialer using a spoken number, and show call history. With permission and auto-answer enabled, I can attempt to answer incoming calls. I can save instructions and personal voice notes after calls. I cannot send AI speech into a live SIM call or record that conversation.";
    }
}
