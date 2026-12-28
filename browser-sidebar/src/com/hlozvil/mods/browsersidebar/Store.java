package com.hlozvil.mods.browsersidebar;

import bml.api.Bml;
import bml.api.Settings;

/** The mod's log and the two widths it keeps between launches, in Bitwig's layout units. */
final class Store {
    static final Bml.Mod LOG = Bml.mod("browser-sidebar");
    private static final Settings SETTINGS = LOG.settings();

    /** The sidebar's width, and the browser panel's width the user last dragged it to. */
    static final String SIDEBAR = "sidebar.units", PANEL = "panel.units";

    private Store() {
    }

    /** Whether a search in a location keeps its folders ("Mostrar carpetas"), or lists what it finds. */
    static final String FOLDERS = "search.folders";

    static boolean folders() {
        return on(FOLDERS);
    }

    /** A choice of the magnifier's menu: on unless the user turned it off. */
    static boolean on(String key) {
        return !"false".equals(SETTINGS.get(key, "true"));
    }

    static void on(String key, boolean on) {
        SETTINGS.put(key, String.valueOf(on));
    }

    static long width(String key, long min, long max, long otherwise) {
        try {
            long stored = Math.round(Double.parseDouble(SETTINGS.get(key, "")));
            if (stored >= min && stored <= max) return stored;
        } catch (NumberFormatException none) {
            // nothing stored yet
        }
        return otherwise;
    }

    static void width(String key, long units) {
        SETTINGS.put(key, String.valueOf(units));
    }
}
