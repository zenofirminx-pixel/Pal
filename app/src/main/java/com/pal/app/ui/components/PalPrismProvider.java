package com.pal.app.ui.components;

import io.noties.prism4j.Prism4j;

public final class PalPrismProvider {

    private PalPrismProvider() {
    }

    public static Prism4j create() {
        return new Prism4j(new PalGrammarLocator());
    }
}
