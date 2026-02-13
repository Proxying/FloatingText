package dev.proxying.floatingtext.util;

import dev.proxying.floatingtext.config.FontDefinition;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextCommandParser {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("\"([^\"]*)\"|(\\S+)");

    private TextCommandParser() {
    }

    public record ParsedTextArgs(String text, String fontId, float size) {
    }

    @Nullable
    public static ParsedTextArgs parse(@Nonnull String input,
                                       @Nonnull List<FontDefinition> fonts,
                                       @Nonnull String defaultFont,
                                       float defaultSize) {
        List<String> tokens = tokenize(input);
        if (tokens.isEmpty()) {
            return null;
        }

        int start = tokens.size() > 1 ? 1 : 0;
        List<String> args = tokens.subList(start, tokens.size());
        if (args.isEmpty()) {
            return null;
        }

        int end = args.size();
        float size = defaultSize;
        if (end >= 2 && isFloat(args.get(end - 1))) {
            size = Float.parseFloat(args.get(end - 1));
            end--;
        }

        String font = defaultFont;
        if (end >= 2 && isFontId(args.get(end - 1), fonts)) {
            font = args.get(end - 1);
            end--;
        }

        if (end <= 0) {
            return null;
        }

        String text = String.join(" ", args.subList(0, end)).trim();
        if (text.isBlank()) {
            return null;
        }

        return new ParsedTextArgs(text, font, size);
    }

    @Nonnull
    private static List<String> tokenize(@Nonnull String input) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(input);
        while (matcher.find()) {
            String quoted = matcher.group(1);
            if (quoted != null) {
                tokens.add(quoted);
            } else {
                tokens.add(matcher.group(2));
            }
        }
        return tokens;
    }

    private static boolean isFontId(@Nonnull String candidate, @Nonnull List<FontDefinition> fonts) {
        String normalized = candidate.trim().toLowerCase(Locale.ROOT);
        for (FontDefinition font : fonts) {
            if (font.getId().trim().toLowerCase(Locale.ROOT).equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFloat(@Nonnull String candidate) {
        try {
            Float.parseFloat(candidate);
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
