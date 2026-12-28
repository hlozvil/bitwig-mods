package com.hlozvil.mods.browsersidebar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.bitwig.flt.app.CHR; // the application
import com.bitwig.flt.packaging.manager.hgq; // a package
import com.bitwig.flt.widget.theme.Rzi; // the theme

import bitwig.obf.CH; // a search result
import bitwig.obf.EE; // the library
import bitwig.obf.Fq; // the UI thread
import bitwig.obf.Ihc; // a query run's context
import bitwig.obf.Jp; // a browser session
import bitwig.obf.KIt; // a tree's model
import bitwig.obf.M22; // a query
import bitwig.obf.PIR; // what a query run does next
import bitwig.obf.Ph; // a file a query run is at
import bitwig.obf.Wf; // the source Plug-ins
import bitwig.obf.Wix; // a set of library sources
import bitwig.obf.Wl; // a browser source
import bitwig.obf.cDj; // the list of results
import bitwig.obf.cFV; // the side browser
import bitwig.obf.cFq; // what holds the list of results
import bitwig.obf.dJV; // makes a row's widget
import bitwig.obf.dKW; // a menu
import bitwig.obf.dSK; // a scrolled widget
import bitwig.obf.dWb; // a row or column of widgets
import bitwig.obf.dnF; // a padded widget
import bitwig.obf.dve; // a widget
import bitwig.obf.eeY; // a colour
import bitwig.obf.eiy; // a tree's style
import bitwig.obf.elG; // a tree's style, as the tree takes it
import bitwig.obf.emG; // adds to a tree's context menu
import bitwig.obf.emI; // what dragging rows of a tree carries
import bitwig.obf.emO; // which rows of a tree are open
import bitwig.obf.emR; // a path in a tree
import bitwig.obf.emX; // a tree
import bitwig.obf.emb; // a tree's selection
import bitwig.obf.emu; // a tree's column
import bitwig.obf.enq; // a tree's row activated (a double click)
import bitwig.obf.eoV; // a pointer's buttons
import bitwig.obf.eoh; // what a drag carries
import bitwig.obf.foz; // a listener
import bitwig.obf.iW2; // a fixed list
import bitwig.obf.omW; // a tree node's children
import bitwig.obf.pAe; // anything a query run is at
import bitwig.obf.pPb; // a list
import bitwig.obf.r3s; // a list that can change
import bitwig.obf.sTA; // a query run's visitor
import bitwig.obf.tn; // a result that can be chosen
import bitwig.obf.vE; // a plug-in, with its vendor
import bitwig.obf.vjp; // a fixed text
import bitwig.obf.wt; // a result as the list shows it

/**
 * Plug-ins by vendor, and Packages by package, as folders in the place of the list of results, as
 * Ableton shows them: "Mostrar fabricantes" and "Mostrar paquetes" in the magnifier's menu. The rows
 * of the results are the list's own, and dragging, double clicks and the context menu are the list's.
 * Bitwig's search and filters choose what is in the folders. UI thread.
 */
final class GroupView {
    enum Kind {
        VENDORS("Mostrar fabricantes", "Show Vendors", "search.vendors", "browser/vendor.svg"),
        PACKAGES("Mostrar paquetes", "Show Packages", "search.packages", "browser/package.svg");

        private final String spanish, english;
        final String key, icon;

        Kind(String spanish, String english, String key, String icon) {
            this.spanish = spanish;
            this.english = english;
            this.key = key;
            this.icon = icon;
        }

        /** The magnifier menu's entry, in Spanish when Bitwig or the system runs in Spanish. */
        String menu() {
            return Words.spanish() ? spanish : english;
        }
    }

    /** One folder: a vendor or a package. */
    record Group(String key, String name) {
    }

    private static final long WAIT_MS = 80;
    private static final int LIMIT = 100_000;

    private final cFV browser;
    private final Jp session;
    private final cDj results;
    private final emX tree = emX.LzO();
    private final dve shown; // the tree, scrolled
    private final Model model = new Model();
    private final Set<emR> open = new HashSet<>();
    private Kind kind;
    private int runs, changes;

    GroupView(cFV browser, Jp session) {
        this.browser = browser;
        this.session = session;
        results = ((cFq) browser.lYc).UNj;
        eiy style = ((Rzi) browser.jl_()).RDJ().TMF(); // the File Browser's tree style
        tree.cfM((elG) style);
        tree.wGc(false); // the root isn't a row
        emu names = emu.cfM("Name", true);
        names.cfM(new dJV() {
            @Override
            public dve createWidget(Object node) {
                return row(node);
            }
        });
        tree.FzB(names);
        tree.cfM(new emO() {
            @Override
            public boolean cfM(emR path) { // closed at first: the user opens them
                return open.contains(path);
            }

            @Override
            public void MRY(emR path) {
                open.add(path);
            }

            @Override
            public void Hnt(emR path) {
                open.remove(path);
            }
        });
        tree.cfM(new emb() {
            @Override
            public void Hnt(emR path) { // the selected row
                super.Hnt(path);
                if (path != null) chosen(path.MRY());
            }
        });
        tree.cfM(new emI() {
            @Override
            public boolean cfM(List rows) {
                return !items(rows).isEmpty();
            }

            @Override
            public void cfM(List rows, eoh drag) { // as from the list of results
                try {
                    results.cfM(items(rows), drag);
                } catch (Throwable t) {
                    Store.LOG.log("dragging results failed", t);
                }
            }
        });
        tree.cfM(new emG() {
            @Override
            public void addContextMenuItems(dKW menu, emR path, List rows, eoV event) {
                try {
                    List<Object> chosen = items(rows);
                    if (!chosen.isEmpty()) results.cfM(menu, chosen); // the list's own entries
                } catch (Throwable t) {
                    Store.LOG.log("the results' menu failed", t);
                }
            }
        });
        tree.iHb(new foz() {
            @Override
            public void eventOccurred(Object event) { // a double click: as on the list
                try {
                    Object at = event instanceof enq activated ? activated.Hnt() : null;
                    Object node = at instanceof emR path ? path.MRY() : at;
                    if (node instanceof CH result) results.abo().qoU(result);
                } catch (Throwable t) {
                    Store.LOG.log("activating a result failed", t);
                }
            }
        });
        tree.qoU(model);
        dnF padded = dnF.cfM(tree, 2, 9, 4, 4); // as the File Browser's tree
        padded.Lcd(true);
        padded.Nnn(true);
        padded.UNj(style.wGc());
        dSK scrolled = dSK.MRY(padded);
        scrolled.ztx().UNj(style.wGc());
        scrolled.FFu().cfM(style.wGc());
        scrolled.ztx().hbP(0);
        scrolled.iHb(false);
        scrolled.qoU(true);
        shown = scrolled;
        shown.t_(false);
        ((dWb) results.RbC()).HL(shown); // beside the list, which it takes the place of
        session.E3().addListener(new foz() { // the results changed (the search, a filter, a rescan)
            @Override
            public void eventOccurred(Object event) {
                if (kind == null) return;
                int change = ++changes;
                Sidebar.later(WAIT_MS, () -> {
                    if (change == changes) search();
                });
            }
        });
    }

    /** Which folders the source has, if any: by vendor or by package. */
    static Kind kindOf(Wl source) {
        if (source == null) return null;
        if (Sidebar.same(source, Wf.lYc())) return Kind.VENDORS;
        if (source instanceof SideSource s && s.isPackages()) return Kind.PACKAGES;
        return null;
    }

    /** What the magnifier's menu offers for the source shown now, or null. */
    Kind offered() {
        return kindOf(session.Scv());
    }

    /** Puts the view in step with the browser's source and search. */
    void update() {
        try {
            if (browser.L_()) return;
            Kind now = kindOf(session.Scv());
            if (now != null && !Store.on(now.key)) now = null;
            if (now != kind) {
                kind = now;
                open.clear();
                model.clear();
            }
            shown.t_(kind != null);
            results.t_(kind == null);
            if (kind != null) search();
        } catch (Throwable t) {
            Store.LOG.log("showing the folders failed", t);
        }
    }

    /** The browser's own query, run over the whole library: its list only keeps the first 3000. */
    private void search() {
        if (kind == null || browser.L_()) return;
        Kind asked = kind;
        int run = ++runs;
        Wix sources = session.MJs();
        M22 query = session.tSS();
        EE library = session.Bpn();
        Map<String, String> packageNames = asked == Kind.PACKAGES ? packageNames() : Map.of();
        library.cfM(() -> {
            Results found = new Results(asked, packageNames);
            try {
                sources.cfM(query, found);
            } catch (Throwable t) {
                Store.LOG.log("finding the results failed", t);
                return;
            }
            Fq.cfM(() -> {
                try {
                    if (run == runs && asked == kind && !browser.L_()) model.set(found.groups);
                } catch (Throwable t) {
                    Store.LOG.log("showing the folders failed", t);
                }
            });
        });
    }

    /** The names of the installed packages, by creator and package. */
    private static Map<String, String> packageNames() {
        Map<String, String> names = new HashMap<>();
        try {
            pPb all = (pPb) CHR.Grk().BDm().NC(); // the package manager's packages
            for (long i = 0; i < all.Hnt(); i++) {
                if (!(all.MRY(i) instanceof hgq pack)) continue;
                com.bitwig.flt.packaging.core.gJi id = pack.lYc();
                names.put(id.cfM() + "/" + id.MRY(), pack.LaE());
            }
        } catch (Throwable t) {
            Store.LOG.log("reading the packages' names failed", t);
        }
        return names;
    }

    private dve row(Object node) {
        if (node instanceof Group group) return emX.cfM(kind == null ? "browser/folder_closed.svg" : kind.icon, (eeY) null, new vjp(group.name()));
        if (node instanceof CH result) {
            try {
                return results.cfM((wt) result); // the list's own row
            } catch (Throwable t) {
                Store.LOG.log("a result's row failed", t);
                return emX.cfM("browser/folder_closed.svg", (eeY) null, new vjp(result.LaE()));
            }
        }
        return emX.cfM("browser/folder_closed.svg", (eeY) null, new vjp(String.valueOf(node)));
    }

    /** A result chosen in the tree is the browser's chosen result, as a click in the list makes it. */
    private void chosen(Object node) {
        try {
            if (!(node instanceof CH result)) return;
            session.wGc(); // nothing selected
            session.OzW().setValue(result); // the focused result
            session.cfM((tn) result); // selected, as the list selects it
        } catch (Throwable t) {
            Store.LOG.log("choosing a result failed", t);
        }
    }

    private static List<Object> items(List rows) {
        List<Object> chosen = new ArrayList<>();
        for (Object row : rows) {
            Object node = row instanceof emR path ? path.MRY() : row;
            if (node instanceof CH) chosen.add(node);
        }
        return chosen;
    }

    /** The folders, and the results in each. */
    private static final class Model implements KIt {
        private final Object root = new Object();
        private final r3s groups = new r3s();
        private final Map<Group, r3s> inside = new HashMap<>();

        @SuppressWarnings("unchecked")
        void set(TreeMap<Group, List<CH>> found) {
            List<Object> now = new ArrayList<>(found.keySet());
            for (var entry : found.entrySet()) {
                r3s list = inside.computeIfAbsent(entry.getKey(), g -> new r3s());
                list.cfM(new ArrayList<Object>(entry.getValue()));
            }
            groups.cfM(now);
            inside.keySet().retainAll(found.keySet());
        }

        @SuppressWarnings("unchecked")
        void clear() {
            groups.cfM(new ArrayList<Object>());
            inside.clear();
        }

        @Override
        public Object MRY() {
            return root;
        }

        @Override
        public omW FzB(Object node) {
            if (node == root) return groups;
            if (node instanceof Group group) {
                r3s list = inside.get(group);
                if (list != null) return list;
            }
            return iW2.cfM;
        }

        @Override
        public boolean Hnt(Object node) { // without children
            return node != root && !(node instanceof Group);
        }

        @Override
        public boolean MRY(Object node) {
            return false;
        }
    }

    /** Collects the results of a query, by folder. Library thread. */
    private static final class Results implements sTA {
        private static final Comparator<Group> BY_NAME =
                Comparator.comparing(Group::name, String.CASE_INSENSITIVE_ORDER).thenComparing(Group::key);
        final TreeMap<Group, List<CH>> groups = new TreeMap<>(BY_NAME);
        private final Kind kind;
        private final Map<String, String> packageNames;
        private final Map<String, Group> known = new HashMap<>();
        private Ph current;
        private int count;

        Results(Kind kind, Map<String, String> packageNames) {
            this.kind = kind;
            this.packageNames = packageNames;
        }

        @Override
        public void cfM(Ihc context) {
        }

        @Override
        public sTA cfM(pAe at) {
            if (!(at instanceof Ph file)) return null;
            current = file;
            return this;
        }

        @Override
        public PIR cfM() {
            return PIR.cfM;
        }

        @Override
        public PIR MRY() { // it matches
            if (current != null) {
                try {
                    CH result = current.NC(); // the result, as the browser makes it
                    if (result != null) {
                        groups.computeIfAbsent(groupOf(result), g -> new ArrayList<>()).add(result);
                        count++;
                    }
                } catch (Throwable t) {
                    // one result less
                }
            }
            return count < LIMIT ? PIR.cfM : PIR.MRY;
        }

        private Group groupOf(CH result) {
            String key, name;
            if (kind == Kind.VENDORS) {
                key = result instanceof vE plugin ? plugin.qoU() : "";
                if (key == null || key.isBlank()) key = "?";
                name = key;
            } else {
                String path = result.E3(); // creator/package/... inside the packages' place
                String[] parts = path == null ? new String[0] : path.split("/");
                key = parts.length >= 2 ? parts[0] + "/" + parts[1] : parts.length == 1 ? parts[0] : "?";
                name = packageNames.getOrDefault(key, parts.length >= 2 ? parts[1] : key);
            }
            String k = key, n = name;
            return known.computeIfAbsent(key, x -> new Group(k, n));
        }

        @Override
        public PIR Hnt() {
            return PIR.cfM;
        }

        @Override
        public void FzB() {
        }

        @Override
        public void IwV() {
        }

        @Override
        public void UNj() {
        }

        @Override
        public void hUR() {
        }
    }
}
