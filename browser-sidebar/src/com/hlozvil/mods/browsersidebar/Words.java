package com.hlozvil.mods.browsersidebar;

import java.util.function.Supplier;

import bitwig.obf.bbh; // reads the texts of things
import bitwig.obf.dpN; // Bitwig's interface
import bitwig.obf.dve; // a widget
import bitwig.obf.qD; // a file kind

/** Bitwig's own words, in the language it runs in; English where Bitwig has none. */
final class Words {
    private Words() {
    }

    /** A named text: {@code group.key}. */
    static String of(String group, String key, String otherwise) {
        return read(() -> bbh.i_.cfM(dve.cfM(group, key, new Object[0])), group + "." + key, otherwise);
    }

    /** A text by its whole key. */
    static String exact(String key, String otherwise) {
        return read(() -> dpN.hbP(key), key, otherwise);
    }

    static String kind(qD kind, String otherwise) {
        return read(() -> bbh.i_.cfM(kind), "file_kind", otherwise);
    }

    /** Whether Bitwig or the system runs in Spanish, for the mod's own words. */
    static boolean spanish() {
        return of("source_browser", "collections", "Collections").equalsIgnoreCase("Colecciones")
                || "es".equals(java.util.Locale.getDefault().getLanguage());
    }

    /** Bitwig has no word for the middle section's title but "By kind"; Spanish and English have theirs here. */
    static String categories() {
        String collections = of("source_browser", "collections", "Collections");
        if (collections.equalsIgnoreCase("Collections")) return "Categories";
        if (collections.equalsIgnoreCase("Colecciones")) return "Categor\u00edas";
        return of("source_browser", "sounds", "Categories");
    }

    private static String read(Supplier<String> text, String key, String otherwise) {
        try {
            String word = text.get();
            return word == null || word.isBlank() || word.contains(key) ? otherwise : word; // a missing text reads as its key
        } catch (Throwable t) {
            return otherwise;
        }
    }
}
