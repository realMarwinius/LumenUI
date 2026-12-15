package de.marwinius.lumenui.holo;

/** Rough width of text in the vanilla font, in font pixels (advance incl. 1px spacing). */
public final class TextWidth {

    private TextWidth() {
    }

    public static int of(String s, boolean bold) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += advance(s.charAt(i)) + (bold ? 1 : 0);
        }
        return Math.max(0, w - 1);
    }

    private static int advance(char c) {
        switch (c) {
            case 'i': case '!': case '.': case ',': case ':': case ';': case '|': case '\'':
                return 2;
            case 'l': case '`':
                return 3;
            case 't': case 'I': case ' ': case '[': case ']': case '"': case '(': case ')': case '*':
                return 4;
            case 'f': case 'k': case '<': case '>': case '{': case '}':
                return 5;
            case '@': case '~':
                return 7;
            default:
                return c > 0x2000 ? 9 : 6; // symbols from the unicode fallback font are wider
        }
    }
}
