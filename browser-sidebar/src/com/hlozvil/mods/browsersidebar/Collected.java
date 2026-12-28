package com.hlozvil.mods.browsersidebar;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.bitwig.base.io.z2y; // a file, as the library names it

import bitwig.obf.CH; // a search result
import bitwig.obf.EE; // the library
import bitwig.obf.FB; // the library's kinds
import bitwig.obf.GK; // a collection of chosen things (Favorites too), not a saved search
import bitwig.obf.GT; // a collection
import bitwig.obf.SbG; // a file type
import bitwig.obf.bDS; // a yes or no a menu shows
import bitwig.obf.cBP; // the browser's own menu entries
import bitwig.obf.cDj; // the list of results
import bitwig.obf.dJV; // makes a widget
import bitwig.obf.dJw; // something dragged, over a place
import bitwig.obf.dKW; // a menu
import bitwig.obf.dKj; // a menu's toggle row
import bitwig.obf.dWr; // a widget made again when its value changes
import bitwig.obf.dnF; // a padded widget
import bitwig.obf.dqW; // an image
import bitwig.obf.dve; // a widget
import bitwig.obf.emJ; // what a tree's rows accept when something is dropped
import bitwig.obf.emK; // a drop on a row
import bitwig.obf.emN; // where on the row
import bitwig.obf.emR; // a path in a tree
import bitwig.obf.eob; // what a drag carries
import bitwig.obf.tn; // a result that can be chosen

/**
 * The collections' rows, as Bitwig's Quick Sources buttons, which the sidebar replaces: each with the
 * colour of its collection, taking what is dropped on it, and with a menu for its colour and for
 * deleting it. And Bitwig's Collections entries in the menu of the locations' files. UI thread.
 */
final class Collected {
    private static final int SIZE = 23; // as large as the other icons, with their margin
    private static final int LISTED = 10; // the collections shown before the submenu, as in Bitwig

    private Collected() {
    }

    /** The collection's own button image, in its colour, and made again when the colour changes. */
    static dve icon(GT collection) {
        dWr icon = dWr.LzO();
        icon.cfM(new dJV() {
            @Override
            public dve createWidget(Object colour) {
                return dqW.cfM(collection.tp2().hUR(), SIZE, SIZE, true);
            }
        });
        dve.cfM(icon.QOl(), collection.OzW()); // the value it follows: the colour
        return icon;
    }

    /** Right click on a collection: Bitwig's colours, and deleting it (Bitwig asks first). Favorites has neither. */
    static void addToRowMenu(dKW menu, dve widget, GT collection) {
        if (collection.UNj()) return; // the favourites
        menu.MRY(collection.IwV());
        menu.TMF(cBP.cfM(collection.OzW())); // the colours
        menu.cfM(Words.exact("delete_named_filters.title", "Delete Collection"), new Runnable() {
            @Override
            public void run() {
                cBP.cfM(widget, List.of(collection));
            }
        }).eLY("close.svg");
    }

    // ---- dropping ----

    /** Results and files of the locations dropped on a collection are added to it. */
    static emJ drops() {
        return new emJ() {
            @Override
            public boolean cfM(eob dragged) {
                return dragged.MRY(CH.class) != null || dragged.MRY(File.class) != null;
            }

            @Override
            public emK cfM(emR path, long row, float at, dJw drag) {
                try {
                    if (path == null || !(path.MRY() instanceof GK collection)) return null;
                    List<Object> results = new ArrayList<>(drag.MRY().Hnt(tn.class));
                    // A result also carries its file: the files count only when there are no results.
                    List<File> files = results.isEmpty() ? collectable(drag.MRY().Hnt(File.class)) : List.of();
                    if (results.isEmpty() && files.isEmpty()) return null;
                    return new emK(path, row, emN.Hnt, com.bitwig.windowing_system.Wkj.Hnt) { // into the row, a copy
                        @Override
                        public void cfM() {
                            add(collection, results, files);
                        }
                    };
                } catch (Throwable t) {
                    Store.LOG.log("dragging over a collection failed", t);
                    return null;
                }
            }
        };
    }

    private static void add(GK collection, List<Object> results, List<File> files) {
        try {
            for (Object o : results) {
                if (o instanceof tn result && !result.cfM(collection)) result.MRY(collection);
            }
            for (File file : files) {
                z2y at = new z2y(file);
                if (!collection.cfM(at)) collection.MRY(at);
            }
        } catch (Throwable t) {
            Store.LOG.log("adding to a collection failed", t);
        }
    }

    // ---- the locations' files ----

    /** Bitwig's Collections entries, for files of the locations' tree: ticked when all of them are in it. */
    static void addToFileMenu(dKW menu, EE library, cDj list, List<?> rows) {
        List<File> files = collectable(rows);
        if (files.isEmpty() || files.size() != rows.size()) return; // a folder can't be collected
        List<?> collections = library.Bpn();
        if (collections.isEmpty()) return;
        menu.MRY("Collections"); // as Bitwig's own menu has it
        dKW rest = null;
        for (int i = 0; i < collections.size(); i++) {
            if (i == LISTED) rest = menu.Hnt("\u2026");
            (rest == null ? menu : rest).hUR(toggle((GK) collections.get(i), list, files));
        }
    }

    private static dKj toggle(GK collection, cDj list, List<File> files) {
        boolean all = true;
        for (File file : files) all &= collection.cfM(new z2y(file));
        dKj row = dKj.cfM(collection.IwV(), new bDS(all) {
            @Override
            public void setBoolValue(boolean on) {
                if (on == getBoolValue()) return;
                super.setBoolValue(on);
                try {
                    for (File file : files) {
                        z2y at = new z2y(file);
                        if (collection.cfM(at) == on) continue;
                        if (on) collection.MRY(at);
                        else collection.Hnt(at);
                    }
                } catch (Throwable t) {
                    Store.LOG.log("changing a collection failed", t);
                }
            }
        });
        row.Hnt(dnF.cfM(list.cfM(collection), 0, 8, 0, 0)); // Bitwig's small icon, in the collection's colour
        return row;
    }

    /** The files a collection can show: of a kind the library knows, inside My Library or a location. */
    private static List<File> collectable(List<?> nodes) {
        List<File> files = new ArrayList<>();
        for (Object o : nodes) {
            Object node = o instanceof emR path ? path.MRY() : o;
            if (!(node instanceof File file) || !file.isFile() || files.contains(file)) continue;
            SbG type = SbG.cfM(file);
            if (type != null && !FB.cfM(type).isEmpty() && ShowInBrowser.placeOf(file) != null) files.add(file);
        }
        return files;
    }
}
