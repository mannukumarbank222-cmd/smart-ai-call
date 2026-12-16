package com.smartai.call;

public class AssistantIntentTest {
    private static int count = 0;
    private static void expect(String q, AssistantIntent.Kind kind) {
        count++;
        AssistantIntent.Kind actual = AssistantIntent.classify(q);
        if (actual != kind) throw new AssertionError(q + " expected " + kind + " got " + actual);
    }
    public static void main(String[] args) {
        expect("आप कौन-कौन से काम कर सकते हैं?", AssistantIntent.Kind.CAPABILITIES);
        expect("आप क्या-क्या कर सकते हैं?", AssistantIntent.Kind.CAPABILITIES);
        expect("आप अपना काम बताइए।", AssistantIntent.Kind.CAPABILITIES);
        expect("आपकी सुविधाएं बताइए", AssistantIntent.Kind.CAPABILITIES);
        expect("Aap kaun kaun se kam kar sakte hain?", AssistantIntent.Kind.CAPABILITIES);
        expect("Aap kya kya kar sakte hain?", AssistantIntent.Kind.CAPABILITIES);
        expect("What can you do?", AssistantIntent.Kind.CAPABILITIES);
        expect("What are your features?", AssistantIntent.Kind.CAPABILITIES);
        expect("स्वतः कॉल उठाओ", AssistantIntent.Kind.AUTO_ANSWER_SETTINGS);
        expect("Auto-answer settings", AssistantIntent.Kind.AUTO_ANSWER_SETTINGS);
        expect("कॉल उठाओ!", AssistantIntent.Kind.ANSWER_NOW);
        expect("call uthao", AssistantIntent.Kind.ANSWER_NOW);
        expect("कॉल उठाओ या नहीं?", AssistantIntent.Kind.UNKNOWN);
        expect("क्या आप कॉल उठा सकते हैं?", AssistantIntent.Kind.CAPABILITIES);
        expect("call history", AssistantIntent.Kind.CALL_HISTORY);
        expect("परमिशन दिखाओ", AssistantIntent.Kind.PERMISSIONS);
        expect("voice settings", AssistantIntent.Kind.VOICE_SETTINGS);
        expect("hello", AssistantIntent.Kind.UNKNOWN);
        expect("फोन 9876543210 लगाओ", AssistantIntent.Kind.UNKNOWN);
        if (!AssistantIntent.capabilities(true).contains("रिकॉर्ड नहीं कर सकता")) throw new AssertionError("Missing limitation");
        if (!AssistantIntent.capabilities(false).contains("cannot")) throw new AssertionError("Missing limitation");
        System.out.println("PASS: " + count + " recognition cases and 2 capability disclosure checks");
    }
}
