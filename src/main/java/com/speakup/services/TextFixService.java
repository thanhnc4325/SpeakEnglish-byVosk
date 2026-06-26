package com.speakup.services;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public final class TextFixService {
    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private TextFixService() {
    }

    public static String fix(String text) {
        if (text == null || text.isBlank() || !looksMojibake(text)) {
            return text;
        }
        String current = text;
        for (int i = 0; i < 3 && looksMojibake(current); i++) {
            String decoded = decodeOnce(current);
            if (decoded.equals(current)) {
                return current;
            }
            current = decoded;
        }
        return current;
    }

    private static String decodeOnce(String text) {
        try {
            ByteBuffer bytes = WINDOWS_1252.newEncoder().encode(CharBuffer.wrap(text));
            return StandardCharsets.UTF_8.newDecoder().decode(bytes).toString();
        } catch (CharacterCodingException | RuntimeException e) {
            return text;
        }
    }

    private static boolean looksMojibake(String text) {
        return text.contains("Ã") || text.contains("Ä") || text.contains("Æ")
                || text.contains("áº") || text.contains("á»")
                || text.contains("â€") || text.contains("â€™");
    }
}
