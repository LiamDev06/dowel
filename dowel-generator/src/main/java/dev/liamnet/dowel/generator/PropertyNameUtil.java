package dev.liamnet.dowel.generator;

import com.fasterxml.jackson.databind.node.TextNode;
import java.util.regex.Pattern;

public final class PropertyNameUtil {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");

    private PropertyNameUtil() {}

    /** Quotes a name TypeScript can't read as one word, such as {@code sort-by}. */
    public static String renderPropertyName(final String name) {
        return IDENTIFIER.matcher(name).matches()
                ? name
                : TextNode.valueOf(name).toString();
    }
}
