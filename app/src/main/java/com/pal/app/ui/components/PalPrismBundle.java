package com.pal.app.ui.components;

import io.noties.prism4j.annotations.PrismBundle;

@PrismBundle(
    includes = {
        "clike",
        "c",
        "cpp",
        "csharp",
        "dart",
        "go",
        "swift",
        "scala",
        "groovy",
        "clojure",
        "makefile",
        "git",
        "latex",
        "java",
        "kotlin",
        "javascript",
        "python",
        "json",
        "markup",
        "css",
        "sql",
        "yaml",
        "markdown"
    },
    grammarLocatorClassName = ".PalGrammarLocator"
)
public class PalPrismBundle {
}
