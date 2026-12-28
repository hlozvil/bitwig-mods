package com.hlozvil.mods.browsersidebar;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;

import com.bitwig.base.geom.IBe; // an orientation
import com.bitwig.flt.app.CHR; // the application

import bitwig.obf.EE; // the library
import bitwig.obf.EX; // a place the library indexes
import bitwig.obf.Jp; // a browser session
import bitwig.obf.Fq; // the UI thread
import bitwig.obf.KIt; // a tree's model
import bitwig.obf.LB; // a library location the user added
import bitwig.obf.M22; // a query
import bitwig.obf.Wix; // a set of library sources
import bitwig.obf.VR; // the source My Library
import bitwig.obf.Wl; // a browser source
import bitwig.obf.cCD; // the File Browser's tree panel
import bitwig.obf.cCV; // the File Browser
import bitwig.obf.cFV; // the side browser
import bitwig.obf.dVz; // a splitter
import bitwig.obf.dWf; // a stack that shows one of its widgets
import bitwig.obf.dve; // a widget
import bitwig.obf.foz; // a listener
import bitwig.obf.emR; // a path in a tree
import bitwig.obf.emX; // a tree
import bitwig.obf.emS; // a tree's selection
import bitwig.obf.emb; // a tree's selection that lists its rows
import bitwig.obf.enp; // a tree's selection, with the focused row
import bitwig.obf.omW; // a list
import bitwig.obf.pCi; // a filter
import bitwig.obf.pPb; // a list

/**
 * Locations as in Ableton's Places: while the browser shows a location of the sidebar (My Library, a
 * folder the user added, or a folder inside one) and nothing is searched, the results' place shows
 * Bitwig's File Browser starting at that folder, as one tree: the folder as first row, open, with its
 * folders and files below, each folder opening in place. Bitwig's list of the chosen folder's files is
 * hidden; a file chosen in the tree is previewed in the player under it, which takes only its height.
 * Typing in the search field keeps the tree, as Ableton does: only the files Bitwig's search finds in
 * the location are left, with the folders they are in, closed. An empty search field shows the whole
 * tree again.
 */
final class FolderView {
    /** The stack's widgets: the filters and results, and the File Browser. */
    private static final int RESULTS = 0, FILES = 1, REKORDBOX = 2;

    private final cFV browser;
    private final Jp session;
    private cCV files;
    private emX tree;
    private KIt bitwigs; // the File Browser's own model
    private dWf stack;
    private File shown;
    /** The splitter between the tree and what is under it, its position as Bitwig had it, and what is under it. */
    private dVz split;
    private double splitAt = -1;
    private dve under;
    /** The file "Show in Browser" is going to, and how many times it has been looked for. */
    private File revealing;
    private int revealTries;
    /** The next row chosen is Show in Browser's: it is selected without being played. */
    private boolean quiet;

    /** While searching, the paths of the files found and of the folders they are in; null otherwise. */
    private Set<String> found;
    /** Counts the results' changes, so a burst of them filters the tree once. */
    private int resultsChanges;
    /** Counts the searches, so only the last one is shown. */
    private int searches;
    private static final long FILTER_WAIT_MS = 80;

    /** Folders and files: Bitwig's tree keeps only folders. */
    private static final pCi EVERYTHING = new pCi() {
        @Override
        public boolean accepts(Object node) {
            return true;
        }
    };

    FolderView(cFV browser, Jp session) {
        this.browser = browser;
        this.session = session;
        files = browser.ERO; // the File Browser
        cCD panel = files.TMF;
        tree = panel.Dah();
        bitwigs = tree.pYg();
        split = files.hUR;
        under = files.wGc.RbC(); // the list and the player
        tree.MYI().QNk().addListener(new foz() { // a row chosen in the tree
            @Override
            public void eventOccurred(Object event) {
                if (shown != null) Fq.cfM(FolderView.this::chosen); // after Bitwig's own listener
            }
        });
        session.E3().addListener(new foz() { // the search's results changed
            @Override
            public void eventOccurred(Object event) {
                if (shown == null) return;
                int change = ++resultsChanges;
                Sidebar.later(FILTER_WAIT_MS, () -> {
                    if (change == resultsChanges) filter();
                });
            }
        });
        for (dve p = files.RbC(); p != null; p = p.RbC()) { // up to the stack it is in
            if (p instanceof dWf s) {
                stack = s;
                break;
            }
        }
    }

    /** Something is searched and "Mostrar carpetas" is off: Bitwig's list, not the tree. */
    private boolean listed() {
        String query = session.JJY();
        return query != null && !query.isBlank() && !Store.folders();
    }

    /** Puts the results' place in step with the browser's source and search. UI thread. */
    void update() {
        try {
            if (stack == null || browser.L_()) return; // disposed
            File folder = folderOf(session.Scv());
            if (folder != null && !folder.isDirectory()) folder = null; // not there: Bitwig's results
            if (folder != null) {
                if (!folder.equals(shown)) {
                    if (shown == null) oneTree(true);
                    tree.qoU(new Rooted(bitwigs, folder));
                    tree.wGc(true); // the folder itself is a row
                    shown = folder;
                    emR row = new emR(folder);
                    if (!tree.IwV(row)) tree.TMF(row); // open
                    chosen();
                }
                if (listed()) {
                    searches++; // a tree search on its way is not wanted any more
                    stack.Hnt(RESULTS); // Bitwig's list of what it found
                } else {
                    stack.Hnt(FILES); // the tree, searching or not
                    filter();
                }
            } else if (shown != null) { // back to Bitwig's File Browser and results
                tree.qoU(bitwigs);
                tree.wGc(false); // as Bitwig has it
                shown = null;
                found = null;
                oneTree(false);
                stack.Hnt(browser.Ai() ? FILES : browser.mas() ? REKORDBOX : RESULTS);
            }
        } catch (Throwable t) {
            Store.LOG.log("showing the location's folders failed", t);
        }
    }

    /**
     * While something is searched, the tree keeps only what Bitwig's search found in the location and the
     * folders on the way to it; with nothing searched, everything. UI thread.
     */
    private void filter() {
        try {
            if (shown == null || browser.L_() || listed()) return;
            String query = session.JJY();
            int run = ++searches;
            if (query == null || query.isBlank()) {
                if (found != null) {
                    found = null;
                    tree.cfM(EVERYTHING);
                }
                return;
            }
            // The browser's own query (the words, the filters and the location), run over the whole
            // library as the browser runs it: its list of results only keeps the first 3000.
            Wix sources = session.MJs();
            M22 everything = session.tSS();
            EE library = session.Bpn();
            File folder = shown;
            library.cfM(() -> {
                PathCollector collected = new PathCollector();
                try {
                    sources.cfM(everything, collected);
                } catch (Throwable t) {
                    Store.LOG.log("searching the location failed", t);
                    return;
                }
                Fq.cfM(() -> {
                    if (run == searches && folder.equals(shown)) show(query, collected.files);
                });
            });
        } catch (Throwable t) {
            Store.LOG.log("filtering the tree failed", t);
        }
    }

    /** Keeps in the tree the files found and the folders they are in. UI thread. */
    private void show(String query, List<File> files) {
        try {
            if (shown == null || browser.L_()) return;
            Set<String> keep = new HashSet<>();
            Path rootPath = shown.toPath().toAbsolutePath().normalize(), rootReal = null;
            keep.add(rootPath.toString());
            int inside = 0;
            for (File file : files) {
                Path path = file.toPath().toAbsolutePath().normalize();
                if (!path.startsWith(rootPath)) { // the library may know it by another way to the same place
                    if (rootReal == null) rootReal = real(shown);
                    Path real = real(file);
                    if (!real.startsWith(rootReal)) continue;
                    path = rootPath.resolve(rootReal.relativize(real));
                }
                inside++;
                for (Path at = path; at != null && keep.add(at.toString()) && !at.equals(rootPath); at = at.getParent()) {
                    // the file and the folders above it, up to one already kept
                }
            }
            if (keep.equals(found)) return;
            found = keep;
            tree.cfM(new Found(keep)); // a new filter: the tree filters its rows again
            Store.LOG.log("search \"" + query + "\": " + inside + " of " + files.size() + " files in " + shown);
        } catch (Throwable t) {
            Store.LOG.log("filtering the tree failed", t);
        }
    }

    /** Keeps the rows whose file or folder is one of the paths. */
    private static final class Found implements pCi {
        private final Set<String> keep;

        Found(Set<String> keep) {
            this.keep = keep;
        }

        @Override
        public boolean accepts(Object node) {
            return !(node instanceof File file) || keep.contains(file.toPath().toAbsolutePath().normalize().toString());
        }
    }

    /** Bitwig's File Browser as one tree of folders and files, or as Bitwig has it. */
    private void oneTree(boolean on) {
        found = null;
        tree.cfM(on ? EVERYTHING : cCD.FzB); // the tree's filter: Bitwig's keeps folders only
        files.lYc.t_(!on); // the list of the chosen folder's files
        if (on) {
            splitAt = split.SI();
        } else {
            if (under != null) under.t_(true);
            if (splitAt >= 0) split.cfM(splitAt);
            splitAt = -1;
        }
    }

    /** A row was chosen in the tree: a file is previewed, and the player under the tree takes its height. */
    private void chosen() {
        try {
            if (shown == null || browser.L_()) return;
            emR row = (emR) tree.MYI().QNk().getValue();
            Object node = row == null ? null : row.MRY();
            // Bitwig's player plays a file by itself (when Auto-play is on) only if the File Browser's
            // flag says the file was chosen by the user, as its own list sets it on a click.
            files.fJR = quiet; // true: not played
            quiet = false;
            files.TtY.cfM(node instanceof File file && file.isFile() ? files.lYc.TtY(file) : null); // what the player shows
            boolean playing = files.TtY.IwV() != null;
            if (under != null) under.t_(playing);
            if (playing) Sidebar.later(50, this::fit); // once the player is laid out
        } catch (Throwable t) {
            Store.LOG.log("previewing the file failed", t);
        }
    }

    /** The tree takes all the height the player under it doesn't need. */
    private void fit() {
        try {
            if (shown == null || under == null || !under.uev()) return;
            long all = split.TMF(IBe.MRY); // in pixels, as the sizes below
            long player = under.fJR(IBe.MRY) + split.eLY(3); // its height, and the divider's
            if (all <= 0 || player <= 0) return;
            split.cfM(Math.max(0.3, Math.min(0.95, 1.0 - (double) player / all))); // the tree's share
        } catch (Throwable t) {
            Store.LOG.log("sizing the player failed", t);
        }
    }

    /** The folder of a location source, or null. */
    private File folderOf(Wl source) {
        if (source == null) return null;
        if (source instanceof SideSource s) return s.folderFile();
        if (Sidebar.same(source, VR.lYc())) return CHR.Grk().Bpn(); // My Library
        EE library = session.Bpn();
        for (Object list : new Object[] {library.qm(), library.sut()}) { // content and music locations
            omW places = (pPb) list;
            for (long i = 0; i < places.Hnt(); i++) {
                if (places.MRY(i) instanceof LB location && Sidebar.same(location.tp2(), source)) return ((EX) location).MJ();
            }
        }
        return null;
    }

    /** The folder the tree shows, or null while it shows Bitwig's results. */
    File shown() {
        return shown;
    }

    /**
     * Opens the tree down to {@code file} and selects it. The folders are read in the background, so
     * it looks again until every folder on the way is listed. UI thread.
     */
    void reveal(File file) {
        revealing = file;
        revealTries = 0;
        revealStep();
    }

    private static final int REVEAL_TRIES = 60;
    private static final long REVEAL_WAIT_MS = 100;

    private void revealStep() {
        File file = revealing;
        try {
            if (file == null || browser.L_()) return;
            if (shown == null) {
                again();
                return;
            }
            List<File> steps = steps(shown, file);
            if (steps == null) { // not below the folder shown
                Store.LOG.log("show in browser: " + file + " isn't below " + shown);
                revealing = null;
                return;
            }
            KIt model = tree.pYg();
            emR path = new emR(shown);
            for (File step : steps) {
                if (!tree.IwV(path)) tree.TMF(path); // open
                omW below = model.FzB(path.MRY());
                if (!(below instanceof pPb list) || list.cfM(step) < 0) { // not listed yet
                    again();
                    return;
                }
                path = new emR(path, step);
            }
            tree.TtY(path); // the rows above it open
            emS selection = tree.MYI();
            if (selection instanceof emb rows) {
                rows.ugU(); // nothing else selected
                rows.cfM(path);
            }
            quiet = !path.equals(selection.Zyp()); // a row already focused isn't chosen again
            if (selection instanceof enp focus) focus.UNj(path); // the focused row: in the player, as a click would
            center(path);
            emR shownPath = path;
            Sidebar.later(120, () -> center(shownPath)); // again once the rows just opened are laid out
            revealing = null;
            Store.LOG.log("show in browser: " + file);
        } catch (Throwable t) {
            revealing = null;
            Store.LOG.log("showing " + file + " in the browser failed", t);
        }
    }

    /** Scrolls the tree so the row is as near the middle as the rows above and below it allow. */
    private void center(emR path) {
        try {
            if (shown == null || browser.L_() || !tree.IwV(path.cfM())) return;
            long row = tree.nVd(path), rows = tree.ztx();
            if (row < 0 || row >= rows) return;
            long top = tree.Hnt(row); // the row's top, in the tree
            long height = row + 1 < rows ? tree.Hnt(row + 1) - top : row > 0 ? top - tree.Hnt(row - 1) : 0;
            if (height <= 0) return;
            tree.cfM(0L, top, tree.Sxo(), height, -1F, 0.5F, true); // into view, vertically in the middle
        } catch (Throwable t) {
            Store.LOG.log("centring the row failed", t);
        }
    }

    private void again() {
        if (++revealTries >= REVEAL_TRIES) {
            Store.LOG.log("show in browser: " + revealing + " wasn't listed in time");
            revealing = null;
            return;
        }
        File file = revealing;
        Sidebar.later(REVEAL_WAIT_MS, () -> {
            if (revealing == file) revealStep();
        });
    }

    /** The files from {@code folder} down to {@code file}, as the tree's nodes, or null if it isn't below. */
    private static List<File> steps(File folder, File file) {
        Path root = real(folder), target = real(file);
        if (!target.startsWith(root) || target.equals(root)) return null;
        List<File> steps = new ArrayList<>();
        File at = folder;
        for (Path name : root.relativize(target)) {
            at = new File(at, name.toString()); // as the File Browser lists it: under the node above
            steps.add(at);
        }
        return steps;
    }

    static Path real(File file) {
        try {
            return file.toPath().toRealPath();
        } catch (Exception e) {
            return file.toPath().toAbsolutePath().normalize();
        }
    }

    /** The File Browser's model, with the folder as its root. */
    private static final class Rooted implements KIt {
        private final KIt files;
        private final File folder;

        Rooted(KIt files, File folder) {
            this.files = files;
            this.folder = folder;
        }

        @Override
        public Object MRY() {
            return folder;
        }

        @Override
        public omW FzB(Object node) { // children, as the File Browser lists them
            return files.FzB(node);
        }

        @Override
        public boolean Hnt(Object node) { // without children
            return !node.equals(folder) && files.Hnt(node);
        }

        @Override
        public boolean MRY(Object node) {
            return files.MRY(node);
        }
    }
}
