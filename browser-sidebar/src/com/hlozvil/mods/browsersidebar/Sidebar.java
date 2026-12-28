package com.hlozvil.mods.browsersidebar;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;

import com.bitwig.base.geom.IBe; // an orientation
import com.bitwig.flt.app.CHR; // the application
import com.bitwig.flt.prefs.cEc; // the library locations in Settings
import com.bitwig.flt.prefs.kHn; // one of those locations
import com.bitwig.flt.prefs.zbI; // a kind of location (content, music, plug-ins)
import com.bitwig.flt.widget.theme.Rzi; // the theme

import bitwig.obf.EE; // the library
import bitwig.obf.EX; // a place the library indexes
import bitwig.obf.Fq; // the UI thread
import bitwig.obf.GT; // a collection
import bitwig.obf.KIt; // a tree's model
import bitwig.obf.Jp; // a browser session
import bitwig.obf.VF; // the source Everything
import bitwig.obf.Wl; // a browser source
import bitwig.obf.cCD; // the File Browser's tree panel
import bitwig.obf.cDj; // the list of results
import bitwig.obf.cFV; // the side browser
import bitwig.obf.cFq; // what holds the list of results
import bitwig.obf.dKW; // a menu
import bitwig.obf.dJV; // makes a row's widget
import bitwig.obf.dSK; // a scrolled widget
import bitwig.obf.dVx; // what a splitter's position sets
import bitwig.obf.dVz; // a splitter
import bitwig.obf.dWb; // a row or column of widgets
import bitwig.obf.dXp; // a separator line
import bitwig.obf.dnF; // a padded widget
import bitwig.obf.dqT; // an icon
import bitwig.obf.dqW; // an image
import bitwig.obf.duY; // a label that is cut short
import bitwig.obf.dut; // a text label
import bitwig.obf.dve; // a widget
import bitwig.obf.eiy; // a tree's style
import bitwig.obf.elG; // a tree's style, as the tree takes it
import bitwig.obf.emG; // adds to a tree's context menu
import bitwig.obf.emL; // which rows of a tree have an arrow
import bitwig.obf.emO; // which rows of a tree are open
import bitwig.obf.emR; // a path in a tree
import bitwig.obf.emX; // a tree
import bitwig.obf.emb; // a tree's selection
import bitwig.obf.emc; // when a row has an arrow
import bitwig.obf.emu; // a tree's column
import bitwig.obf.foz; // a listener
import bitwig.obf.omW; // a tree node's children
import bitwig.obf.ruA; // a widget's content sizes
import bitwig.obf.svm; // a widget's size policy
import bitwig.obf.vjp; // a fixed text

/**
 * The sidebar: three titled lists in one scrolled column (Collections, Categories, Locations), each a
 * tree of Bitwig's as its File Browser has. Choosing a row shows its source in Bitwig's results, where
 * the search field and the filters work as always; the selected row follows the browser's source when
 * something else changes it. The divider beside it sets its width; made narrow enough, the sidebar is
 * compact: icons only, without the rows below a row, and with a row's name as its tooltip.
 */
final class Sidebar {
    /** Widths in layout units: the sidebar's first and least, and the least left for the results. */
    private static final long FIRST = 130, LEAST = 36, MOST = 2000, RESULTS_LEAST = 120;
    /** Narrower than this the sidebar is compact, and once the divider rests it takes its least width. */
    private static final long NAMES_LEAST = 78;
    private static final long REST_MS = 350;
    private static final Timer TIMER = new Timer("browser-sidebar", true);

    private static final svm SIDEBAR_WIDTH = new svm() {
        @Override
        public long MRY(ruA content) { // the minimum
            return content.cfM(LEAST);
        }

        @Override
        public long cfM(ruA content) { // the preferred width
            return content.cfM(FIRST);
        }

        @Override
        public long Hnt(ruA content) { // the maximum
            return content.cfM(MOST);
        }
    };
    /** The results' own sizes, but narrower than their rows ask for, so the divider can move. */
    private static final svm RESULTS_WIDTH = new svm() {
        @Override
        public long MRY(ruA content) {
            return Math.min(content.cfM(RESULTS_LEAST), content.cfM());
        }

        @Override
        public long cfM(ruA content) {
            return content.MRY();
        }

        @Override
        public long Hnt(ruA content) {
            return content.Hnt();
        }
    };

    private final cFV browser;
    private final Jp session;
    private final List<Section> sections = new ArrayList<>();
    /** The section titles, and the lines that separate the sections without them. */
    private final List<dve> titles = new ArrayList<>(), lines = new ArrayList<>();
    private eiy style, flatStyle, compactStyle;
    private dnF padded;
    private FolderView folders;
    private GroupView groups;
    private boolean compact = Store.width(Store.SIDEBAR, LEAST, MOST, FIRST) < NAMES_LEAST;
    private int moves;

    /** The sidebars built, for "Show in Browser". UI thread. */
    private static final List<WeakReference<Sidebar>> BUILT = new ArrayList<>();

    private Sidebar(cFV browser, Jp session) {
        this.browser = browser;
        this.session = session;
    }

    /** The sidebar of a side browser still on screen, or null. UI thread. */
    static Sidebar of(cFV browser) {
        for (var it = BUILT.iterator(); it.hasNext(); ) {
            Sidebar sidebar = it.next().get();
            if (sidebar == null || sidebar.browser.L_()) it.remove(); // gone or disposed
            else if (sidebar.browser == browser) return sidebar;
        }
        return null;
    }

    /** The File Browser's tree opens a menu: while it shows a location, its files get Bitwig's Collections entries. */
    static void addToFileMenu(cCD panel, dKW menu) {
        for (WeakReference<Sidebar> built : BUILT) {
            Sidebar sidebar = built.get();
            if (sidebar == null || sidebar.browser.L_() || sidebar.browser.ERO == null || sidebar.browser.ERO.TMF != panel) continue;
            if (sidebar.folders == null || sidebar.folders.shown() == null) return; // Bitwig's own File Browser
            cDj list = ((cFq) sidebar.browser.lYc).UNj;
            Collected.addToFileMenu(menu, sidebar.session.Bpn(), list, (List<?>) panel.Dah().MYI().TgI().getValue());
            return;
        }
    }

    /**
     * Shows {@code file} in the browser as Ableton's Show in Browser does: its location chosen in the
     * sidebar, the search field cleared, and the location's tree opened down to the file, selected.
     */
    void reveal(File file, Wl location) {
        String query = session.JJY(); // the search field
        if (query != null && !query.isEmpty()) session.cfM(""); // cleared: the tree shows only while nothing is searched
        boolean moved = !same(session.Scv(), location);
        if (moved) browser.Hnt(location); // as a click in the sidebar
        follow();
        folders(); // the tree, rooted at the location
        if (folders == null) {
            Store.LOG.log("show in browser: the locations' folders aren't shown");
            return;
        }
        File root = folders.shown();
        if (moved || root == null || !FolderView.real(file).startsWith(FolderView.real(root))) {
            later(50, () -> { // after Bitwig has followed the new source
                folders();
                if (folders != null) folders.reveal(file);
            });
        } else {
            folders.reveal(file);
        }
    }

    /** The sidebar and what the browser shows, side by side. */
    static dve beside(cFV browser, Jp session, dve stack) {
        Sidebar sidebar = new Sidebar(browser, session);
        dve column = sidebar.build();
        BUILT.add(new WeakReference<>(sidebar));
        column.a_(SIDEBAR_WIDTH); // horizontal
        stack.a_(RESULTS_WIDTH);
        dVz split = dVz.cfM(IBe.cfM, column, stack); // left to right
        split.cfM(1); // the divider's thickness, as between Bitwig's own browser columns
        split.cfM(dVx.cfM); // the divider sets the sidebar's width; the results take the rest
        split.Hnt((double) Store.width(Store.SIDEBAR, LEAST, MOST, FIRST));
        later(200, () -> {
            PanelWidth.apply(split);
            split.Hnt((double) Store.width(Store.SIDEBAR, LEAST, MOST, FIRST)); // again, now that there is room
            split.iHb(new foz() { // the divider moved
                @Override
                public void eventOccurred(Object event) {
                    Fq.cfM(() -> sidebar.moved(split));
                }
            });
            sidebar.follow();
            sidebar.readAgain(0);
            MiniPlayer.follow(browser, session);
            sidebar.showFolders();
        });
        Store.LOG.log("the sidebar is built");
        return split;
    }

    /** The divider moved: the width is kept, and the sidebar is compact or not. */
    private void moved(dVz split) {
        try {
            if (browser.L_()) return; // disposed
            long units = Math.round(split.SI());
            if (units < LEAST || units > MOST) return;
            if (units != Store.width(Store.SIDEBAR, LEAST, MOST, FIRST)) Store.width(Store.SIDEBAR, units);
            compact(units < NAMES_LEAST);
            int move = ++moves;
            if (!compact || units == LEAST) return;
            later(REST_MS, () -> {
                if (move == moves && compact && !browser.L_()) split.Hnt((double) LEAST); // no empty space beside the icons
            });
        } catch (Throwable t) {
            Store.LOG.log("following the divider failed", t);
        }
    }

    private void compact(boolean on) {
        if (on == compact) return;
        compact = on;
        applyCompact();
        follow(); // the rows are new: none is selected
    }

    private void applyCompact() {
        for (dve title : titles) title.t_(!compact);
        for (dve line : lines) line.t_(compact);
        padded.ERO(compact ? 5 : 9); // the right margin, where the scroll bar is
        for (Section section : sections) section.show(compact);
    }

    /** Everything's row has the icon of its Quick Sources button, an image: Bitwig's small icon for it is a plain ring. */
    private static void tile(dWb row, Wl source) {
        try {
            replaceIcon(row, dqW.cfM(source.hUR(), 23, 23, true)); // as large as the other icons, with their margin
        } catch (Throwable t) {
            Store.LOG.log("Everything's icon failed; it has Bitwig's small one", t);
        }
    }

    /** A collection's row has the image of its Quick Sources button, in the collection's colour. */
    private static void colour(dWb row, GT collection) {
        try {
            replaceIcon(row, Collected.icon(collection));
        } catch (Throwable t) {
            Store.LOG.log("a collection's icon failed; it has the plain one", t);
        }
    }

    private static void replaceIcon(dWb row, dve image) {
        List<Object> parts = new ArrayList<>(row.jm_());
        for (int i = 0; i < parts.size(); i++) {
            if (!(parts.get(i) instanceof dqT icon)) continue;
            row.MJ(icon);
            row.IwV(image, i); // in its place
            return;
        }
    }

    /** A row: its icon and name, or in compact mode its icon, with the name as its tooltip (Bitwig shows it after 0.8 s). */
    private dve row(Object node) {
        boolean plain = node == Nodes.Special.ADD_FOLDER;
        String name = Nodes.name(node);
        dWb row = (dWb) emX.cfM(Nodes.icon(node),
                plain ? style.MIO() : null, // a plain sign takes the text's colour; the others have their own
                new vjp(name));
        if (node instanceof Nodes.Fixed f && f.source() == VF.lYc()) tile(row, f.source());
        if (node instanceof GT collection && !collection.UNj()) colour(row, collection); // UNj: the favourites, with their star
        if (!compact) return row;
        for (Object part : row.jm_()) { // its icon, its label and the spaces around them
            if (part instanceof duY label) label.t_(false);
        }
        if (plain) row.FzB(4L); // space before it: the sign is narrower than the other icons
        row.z3I(name);
        return row;
    }

    /** When Bitwig starts, its library and packages aren't loaded yet: they are asked for until they are. */
    private static final long[] WAITS = {1_000, 2_000, 4_000, 8_000, 15_000, 30_000, 60_000};

    private void readAgain(int times) {
        if (browser.L_()) return; // disposed
        for (Section section : sections) section.nodes.packagesAgain();
        if (!Nodes.vendorsKnown()) Nodes.readVendors();
        if (times < WAITS.length) later(WAITS[times], () -> readAgain(times + 1));
    }

    private dve build() {
        EE library = session.Bpn();
        style = ((Rzi) browser.jl_()).RDJ().TMF(); // the File Browser's tree style
        flatStyle = style.IwV(); // a copy without arrows: nothing opens in the sidebar
        flatStyle.MRY(false); // should_have_expand_button
        flatStyle.MRY(0); // child_indentation
        compactStyle = style.IwV(); // a copy without the space for the arrows
        compactStyle.MRY(false); // should_have_expand_button
        compactStyle.MRY(0); // child_indentation
        compactStyle.qoU(3); // left_margin: with the right margin and the row's own spaces, the icons are centred at the least width
        Section collections = new Section(Nodes.collections(library));
        Section categories = new Section(Nodes.byCategory());
        Section places = new Section(Nodes.places(library));
        dWb column = dWb.MRY(0, new dve[] {
                title(Words.of("source_browser", "collections", "Collections"), false), collections.tree,
                title(Words.categories(), true), categories.tree,
                title(Words.of("source_browser", "locations", "Locations"), true), places.tree});
        column.JJY(); // the rest of the height stays empty
        padded = dnF.cfM(column, 2, 9, 2, 8); // scrolled as the File Browser's tree is
        padded.Lcd(true);
        padded.Nnn(true);
        padded.UNj(style.wGc()); // the background
        dSK scrolled = dSK.MRY(padded);
        scrolled.ztx().UNj(style.wGc());
        scrolled.FFu().cfM(style.wGc());
        scrolled.ztx().hbP(0);
        scrolled.iHb(false);
        scrolled.qoU(true);
        applyCompact();
        followSource();
        return scrolled;
    }

    private dve title(String text, boolean separated) {
        dut label = dut.cfM(new vjp(text), style.MIO()); // in the rows' text colour
        label.Txc(0.8); // a little fainter than the rows
        dnF title = dnF.cfM(label, 7, 4, 10, 3);
        titles.add(title);
        if (!separated) return title;
        dnF line = dnF.cfM(dXp.cfM(browser.PEn().QOl()), 4, 0, 7, 7); // Bitwig's line between browser sections
        lines.add(line);
        return dWb.MRY(0, new dve[] {title, line});
    }

    /** One titled list. */
    private final class Section {
        final Nodes nodes;
        /** What the tree shows: the nodes, or in compact mode their first level alone. */
        private KIt shown;
        private final Set<emR> open = new HashSet<>();
        final emX tree = emX.LzO();
        private final emb selection;
        private boolean following;

        Section(Nodes nodes) {
            this.nodes = nodes;
            emu names = emu.cfM("Name", true);
            names.cfM((dJV) Sidebar.this::row);
            // Not a lambda: the loader translates a class's method names to the installed Bitwig, but not a lambda's.
            tree.cfM(new emL() {
                @Override
                public emc cfM(emR path) { // the arrow: always, or with something below
                    return Nodes.fillsLater(path.MRY()) ? emc.cfM : emc.MRY;
                }
            });
            tree.wGc(false); // the root isn't a row
            tree.cfM(new emO() {
                @Override
                public boolean cfM(emR path) { // closed at first, and as it was after compact mode
                    return open.contains(path);
                }

                @Override
                public void MRY(emR path) { // opened
                    open.add(path);
                    nodes.opened(path.MRY());
                }

                @Override
                public void FzB(emR path) { // closed
                    open.remove(path);
                }
            });
            selection = new emb() {
                @Override
                public void Hnt(emR path) { // the selected row
                    super.Hnt(path);
                    if (path != null && !following) chosen(path);
                }
            };
            tree.cfM(selection);
            tree.cfM(Collected.drops()); // only the collections' rows take anything
            tree.cfM((emG) (menu, path, selected, event) -> {
                if (path != null && path.MRY() instanceof GT collection) {
                    try {
                        Collected.addToRowMenu(menu, tree, collection);
                    } catch (Throwable t) {
                        Store.LOG.log("a collection's menu failed", t);
                    }
                    return;
                }
                if (path == null || !(path.MRY() instanceof EX place)) return;
                kHn location = locations().cfM(place);
                if (location != null) location.cfM(menu); // Bitwig's own entries: rescan, remove, ...
            });
            tree.FzB(names);
            sections.add(this);
        }

        void show(boolean compact) {
            tree.cfM((elG) (compact ? compactStyle : flatStyle));
            shown = new FirstLevel(nodes); // no arrows: what is inside a row shows beside the sidebar
            tree.qoU(shown); // makes the rows again
        }

        private void chosen(emR path) {
            try {
                if (path.MRY() == Nodes.Special.ADD_FOLDER) {
                    later(1, Sidebar.this::follow); // the row doesn't stay selected
                    locations().cfM(tree, zbI.cfM); // Bitwig's dialog for a new content location
                    return;
                }
                Wl source = Nodes.source(path);
                if (source == null) return;
                if (Nodes.fillsLater(path.MRY())) nodes.opened(path.MRY());
                browser.Hnt(source); // as a click in All Sources
                Sidebar.this.follow();
            } catch (Throwable t) {
                Store.LOG.log("choosing " + Nodes.name(path.MRY()) + " failed", t);
            }
        }

        /** Selects the row of {@code source}, or none. */
        void follow(Wl source) {
            emR now = (emR) selection.QNk().getValue();
            if (now != null && same(Nodes.source(now), source)) return;
            emR row = find(new emR(shown.MRY()), source);
            if (Objects.equals(row, now)) return;
            following = true;
            try {
                selection.ugU(); // nothing selected
                selection.Hnt(row);
                if (row != null) selection.cfM(row);
            } finally {
                following = false;
            }
        }

        /** The row of a source among the rows on show, or the closed row it is below. */
        private emR find(emR under, Wl source) {
            omW below = shown.FzB(under.MRY());
            emR holder = null;
            for (long i = 0; i < below.Hnt(); i++) {
                emR path = new emR(under, below.MRY(i));
                if (same(Nodes.source(path), source)) return path;
                if (!shown.Hnt(path.MRY()) && tree.IwV(path)) { // open
                    emR inside = find(path, source);
                    if (inside != null) return inside;
                }
                if (holder == null && Nodes.holds(path, source)) holder = path;
            }
            return holder;
        }
    }

    static boolean same(Wl a, Wl b) {
        return a != null && b != null && (a == b || a.cfM().equals(b.cfM())); // the same source, or the same name
    }

    private static cEc locations() {
        return CHR.Grk().hDc().tSS();
    }

    /** Locations show their folders while nothing is searched. */
    private void showFolders() {
        try {
            groups = new GroupView(browser, session);
        } catch (Throwable t) {
            Store.LOG.log("the vendors' and packages' folders can't be shown; they show Bitwig's list", t);
        }
        try {
            folders = new FolderView(browser, session);
        } catch (Throwable t) {
            Store.LOG.log("the locations' folders can't be shown; they show their files", t);
            if (groups != null) {
                Jp followed = session;
                followed.Hnt(new foz() {
                    @Override
                    public void eventOccurred(Object event) {
                        if (!browser.L_()) Fq.cfM(Sidebar.this::folders);
                        else Fq.cfM(() -> followed.FzB(this));
                    }
                });
                folders();
            }
            return;
        }
        WeakReference<Sidebar> self = new WeakReference<>(this);
        Jp followed = session;
        followed.Hnt(new foz() { // the search changed
            @Override
            public void eventOccurred(Object event) {
                Sidebar sidebar = self.get();
                if (sidebar != null && !sidebar.browser.L_()) Fq.cfM(sidebar::folders);
                else Fq.cfM(() -> followed.FzB(this));
            }
        });
        folders();
    }

    private void folders() {
        if (groups != null) groups.update();
        if (folders != null) folders.update();
    }

    /** The location's folders shown in this side browser, or null. UI thread. */
    File foldersShown() {
        return folders == null ? null : folders.shown();
    }

    /** The folders the source shown now can be grouped in (vendors, packages), or null. UI thread. */
    GroupView.Kind groupsOffered() {
        return groups == null ? null : groups.offered();
    }

    /** "Mostrar carpetas" changed: every side browser shows its search the new way. UI thread. */
    static void foldersChanged() {
        for (var it = BUILT.iterator(); it.hasNext(); ) {
            Sidebar sidebar = it.next().get();
            if (sidebar == null || sidebar.browser.L_()) it.remove();
            else sidebar.folders();
        }
    }

    /** The rows follow the browser's source, whatever sets it (F1-F9, All Sources, a search suggestion, a project). */
    private void follow() {
        try {
            Wl source = session.Scv();
            for (Section section : sections) section.follow(source);
        } catch (Throwable t) {
            Store.LOG.log("following the browser's source failed", t);
        }
    }

    private void followSource() {
        WeakReference<Sidebar> self = new WeakReference<>(this); // the session may outlive the browser
        Jp followed = session;
        followed.hDc().addListener(new foz() {
            @Override
            public void eventOccurred(Object event) {
                Sidebar sidebar = self.get();
                if (sidebar != null && !sidebar.browser.L_()) Fq.cfM(() -> { // L_: disposed
                    sidebar.follow();
                    sidebar.folders(); // after Bitwig has chosen what the results' place shows
                });
                else Fq.cfM(() -> followed.hDc().removeListener(this));
            }
        });
    }

    static void later(long ms, Runnable task) {
        TIMER.schedule(new TimerTask() {
            @Override
            public void run() {
                Fq.cfM(() -> {
                    try {
                        task.run();
                    } catch (Throwable t) {
                        Store.LOG.log("a delayed step failed", t);
                    }
                });
            }
        }, ms);
    }
}
