package com.autotest.locator;

public enum LocatorType {
    ID, XPATH, CSS, NAME, CLASS, TAG, LINK_TEXT, PARTIAL_LINK_TEXT;

    public static LocatorType fromString(String value) {
        return switch (value.toLowerCase().trim()) {
            case "id"                              -> ID;
            case "xpath"                           -> XPATH;
            case "css"                             -> CSS;
            case "name"                            -> NAME;
            case "class", "classname"              -> CLASS;
            case "tag", "tagname"                  -> TAG;
            case "linktext", "link_text"           -> LINK_TEXT;
            case "partiallinktext", "partial_link_text" -> PARTIAL_LINK_TEXT;
            default -> throw new IllegalArgumentException(
                    "Unknown locator type: '" + value + "'. Supported: id, xpath, css, name, class, tag, linktext, partiallinktext");
        };
    }
}
