package com.hlozvil.mods.browsersidebar;

import bitwig.obf.AQw; // a true or false value
import bitwig.obf.cFV; // the side browser
import bitwig.obf.dKW; // a menu
import bitwig.obf.foz; // a listener

/** "Mostrar carpetas", "Mostrar fabricantes" or "Mostrar paquetes" in the magnifier's menu, where they apply. UI thread. */
final class SearchMenu {
    static final String NAME = "Mostrar carpetas";

    private SearchMenu() {
    }

    static void add(cFV browser, dKW menu) {
        Sidebar sidebar = Sidebar.of(browser);
        if (sidebar == null) return;
        String label, key;
        if (sidebar.foldersShown() != null) { // a location
            label = Words.spanish() ? NAME : "Show Folders";
            key = Store.FOLDERS;
        } else {
            GroupView.Kind kind = sidebar.groupsOffered(); // Plug-ins or Packages
            if (kind == null) return; // anything else: Bitwig's own search
            label = kind.menu();
            key = kind.key;
        }
        boolean on = Store.on(key);
        menu.cfM(label, new Runnable() {
            @Override
            public void run() {
                try {
                    Store.on(key, !on);
                    Sidebar.foldersChanged();
                } catch (Throwable t) {
                    Store.LOG.log("changing \"" + label + "\" failed", t);
                }
            }
        }, new Ticked(on));
    }

    /** The tick: read once, as the menu is built each time it opens. */
    private static final class Ticked implements AQw {
        private final boolean on;

        Ticked(boolean on) {
            this.on = on;
        }

        @Override
        public boolean getBoolValue() {
            return on;
        }

        @Override
        public void setBoolValue(boolean value) {
        }

        @Override
        public Object getValue() {
            return on;
        }

        @Override
        public boolean isSettable() {
            return false;
        }

        @Override
        public void setValue(Object value) {
        }

        @Override
        public boolean isObservable() {
            return false;
        }

        @Override
        public void addListener(foz listener) {
        }

        @Override
        public void removeListener(foz listener) {
        }
    }
}
