package util;

import java.util.ArrayList;
import java.util.List;

// Small helper methods for working with text
public class TextHelper {

    // Remove commas and line breaks so the text is safe inside a CSV line
    public static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace(",", " ").replace("\r", " ").replace("\n", " ").trim();
    }

    // Split "a:b;c" into a list. Empty text or "none" gives an empty list
    public static List<String> splitList(String text) {
        List<String> items = new ArrayList<String>();
        if (text == null || text.trim().isEmpty() || text.trim().equalsIgnoreCase("none")) {
            return items;
        }
        String[] parts = text.split(";");
        for (String part : parts) {
            if (!part.trim().isEmpty()) {
                items.add(part.trim());
            }
        }
        return items;
    }

    // Join a list into "a;b;c". An empty list gives "none"
    public static String joinList(List<?> items) {
        if (items.isEmpty()) {
            return "none";
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                text.append(";");
            }
            text.append(String.valueOf(items.get(i)));
        }
        return text.toString();
    }
}
