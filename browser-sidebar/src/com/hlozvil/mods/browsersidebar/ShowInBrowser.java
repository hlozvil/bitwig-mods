package com.hlozvil.mods.browsersidebar;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.bitwig.flt.app.CHR; // the application
import com.bitwig.flt.document.core.master.qjn; // a sample file

import bitwig.obf.EE; // the library
import bitwig.obf.EX; // a place the library indexes
import bitwig.obf.KrI; // what a Sampler plays
import bitwig.obf.LB; // a library location the user added
import bitwig.obf.TWN; // an audio event
import bitwig.obf.VR; // the source My Library
import bitwig.obf.Wl; // a browser source
import bitwig.obf.XIF; // a selection target that lists its selected objects
import bitwig.obf.Ydr; // a Sampler's single sample
import bitwig.obf.aBW; // a project window
import bitwig.obf.atN; // a Sampler's waveform
import bitwig.obf.big; // a view's selection
import bitwig.obf.cFV; // the side browser
import bitwig.obf.dKW; // a menu
import bitwig.obf.dmQ; // an action to run
import bitwig.obf.dve; // a widget
import bitwig.obf.la1; // an arranger clip (a container of events)
import bitwig.obf.ocL; // one region of an audio event, playing part of a sample file
import bitwig.obf.omW; // a list
import bitwig.obf.pBi; // a timeline event
import bitwig.obf.pPb; // a list
import bitwig.obf.uj; // a Sampler's sliced sample

import bml.actions.ActionContext;

/**
 * Show in Browser, as in Ableton: on an audio clip or event whose sample is in one of the sidebar's
 * locations (My Library or a folder added in Settings > Locations), the browser shows that location
 * and its tree opens down to the sample, selected. A sample anywhere else has no such row.
 */
final class ShowInBrowser {
    /** Selections whose right-click menu has the row: arranger clips and audio events. */
    static final List<String> KINDS = List.of("arranger_clip", "arranger_audio_note", "arranger_clip_audio_note",
            "launcher_audio_note", "launcher_clip_audio_note");

    /**
     * Selections whose row Framework: Actions and Menus adds, at the end of the menu. An arranger
     * clip's row goes in its own section above Muted instead (see {@link #addToClipMenu}).
     */
    static final List<String> FRAMEWORK_KINDS = KINDS.subList(1, KINDS.size());

    private static final int PANEL_TRIES = 30;
    private static final long PANEL_WAIT_MS = 100;

    private ShowInBrowser() {
    }

    /** The row's label: Spanish when Bitwig or the system runs in Spanish. */
    static String label() {
        return Words.spanish() ? "Mostrar en el navegador" : "Show in Browser";
    }

    /** A sidebar location, and the browser source that shows it. */
    record Place(File folder, Wl source) {
    }

    /** For the menu: one audio clip whose sample is in a location, while the sidebar is the browser view. */
    static boolean available(ActionContext context) {
        try {
            if (!SidebarView.active()) return false;
            File file = sample(context);
            return file != null && placeOf(file) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * An arranger clip's menu, just before its Muted row: the row in a section of its own, between
     * the lines Bitwig draws around Muted. UI thread.
     */
    static void addToClipMenu(dKW menu, dve widget, big selection) {
        try {
            if (!SidebarView.active()) return;
            File file = sample(selection, "arranger_clip");
            if (file == null || placeOf(file) == null) return;
            menu.cfM(label(), new Runnable() {
                @Override
                public void run() {
                    show(file, widget);
                }
            });
            menu.ELS(); // a line before Muted
        } catch (Throwable t) {
            Store.LOG.log("adding show in browser to the clip's menu failed", t);
        }
    }

    /**
     * The menu of a Sampler's waveform (Single and Sliced), before Bitwig's own rows: the row in a
     * section of its own, above the one that clears the sample. UI thread.
     */
    static void addToSampleMenu(dKW menu, atN waveform) {
        try {
            if (!SidebarView.active()) return;
            File file = sampleIn(waveform.Guv());
            if (file == null || placeOf(file) == null) return;
            menu.cfM(label(), new Runnable() {
                @Override
                public void run() {
                    show(file, waveform);
                }
            });
            menu.ELS(); // a line before Bitwig's rows
        } catch (Throwable t) {
            Store.LOG.log("adding show in browser to the sample's menu failed", t);
        }
    }

    /** The file of the one sample a Sampler plays, or null. */
    private static File sampleIn(KrI resource) {
        qjn sample = resource instanceof Ydr single ? single.eej() == null ? null : single.eej().E1b()
                : resource instanceof uj sliced ? sliced.eej() == null ? null : sliced.eej().E1b() : null;
        File file = sample == null ? null : sample.LaE(); // the file on disk
        return file != null && file.isFile() ? file : null;
    }

    static void run(ActionContext context) {
        try {
            show(sample(context), context.widget());
        } catch (Throwable t) {
            Store.LOG.log("show in browser failed", t);
        }
    }

    private static void show(File file, Object widget) {
        try {
            Place place = file == null ? null : placeOf(file);
            if (place == null) {
                Store.LOG.log("show in browser: the sample isn't in a location");
                return;
            }
            aBW window = windowOf(widget);
            if (window == null) {
                Store.LOG.log("show in browser: no project window");
                return;
            }
            cFV browser = sideBrowser(window);
            if (browser == null || !browser.Pfd()) { // not built yet, or the panel is hidden
                dmQ panel = window.cfM(aBW.RDJ); // Bitwig's own action for the Browser panel
                if (panel != null) panel.run();
            }
            reveal(window, file, place, 0);
        } catch (Throwable t) {
            Store.LOG.log("show in browser failed", t);
        }
    }

    /** Once the window's side browser is on screen with its sidebar, it goes to the file. */
    private static void reveal(aBW window, File file, Place place, int tries) {
        cFV browser = sideBrowser(window);
        Sidebar sidebar = browser != null && browser.Pfd() ? Sidebar.of(browser) : null;
        if (sidebar != null) {
            sidebar.reveal(file, place.source());
            return;
        }
        if (tries >= PANEL_TRIES) {
            Store.LOG.log("show in browser: the browser with its sidebar didn't show in time");
            return;
        }
        Sidebar.later(PANEL_WAIT_MS, () -> reveal(window, file, place, tries + 1));
    }

    /** The location the file is in: the innermost, when one is inside another. */
    static Place placeOf(File file) {
        Path target = FolderView.real(file);
        Place best = null;
        int depth = -1;
        File myLibrary = CHR.Grk().Bpn();
        if (myLibrary != null) {
            Path root = FolderView.real(myLibrary);
            if (target.startsWith(root) && !target.equals(root)) {
                best = new Place(myLibrary, VR.lYc());
                depth = root.getNameCount();
            }
        }
        EE library = EE.UNj();
        for (Object list : new Object[] {library.qm(), library.sut()}) { // content and music locations
            omW places = (pPb) list;
            for (long i = 0; i < places.Hnt(); i++) {
                if (!(places.MRY(i) instanceof LB location)) continue;
                File folder = ((EX) location).MJ();
                if (folder == null) continue;
                Path root = FolderView.real(folder);
                if (target.startsWith(root) && !target.equals(root) && root.getNameCount() > depth) {
                    best = new Place(folder, location.tp2());
                    depth = root.getNameCount();
                }
            }
        }
        return best;
    }

    /** The sample file of the one selected audio clip or event, or null. */
    static File sample(ActionContext context) throws Exception {
        return context == null ? null : sample(context.selection(), context.selectionKind());
    }

    static File sample(Object selection, String kind) throws Exception {
        if (!KINDS.contains(kind)) return null;
        if (!(selection instanceof big view)) return null;
        Object target = view.UNj().SQN(); // what is selected
        if (!(target instanceof XIF list)) return null;
        List<?> items = list.bJ_(); // the selected objects
        if (items == null || items.size() != 1) return null;
        TWN event = audioEvent(items.get(0));
        if (event == null) return null;
        try (Stream<?> regions = event.cCk()) { // the event's regions
            for (var it = regions.iterator(); it.hasNext(); ) {
                if (!(it.next() instanceof ocL region)) continue;
                qjn resource = region.Scv(); // its sample file
                File file = resource == null ? null : resource.LaE(); // the file on disk
                if (file != null && file.isFile()) return file;
            }
        }
        return null;
    }

    private static TWN audioEvent(Object item) {
        if (item instanceof TWN event) return event;
        if (item instanceof la1 clip) {
            pBi inner = clip.bB(); // the clip's event
            if (inner instanceof TWN event) return event;
        }
        return null;
    }

    private static aBW windowOf(Object widget) {
        if (!(widget instanceof dve w)) return null;
        if (w instanceof aBW window) return window;
        return w.TMF(aBW.class) instanceof aBW window ? window : null; // the window it is in
    }

    /** The window's side browser: the one on screen, or else one that is built. */
    private static cFV sideBrowser(aBW window) {
        cFV hidden = null;
        for (Object o : window.E3(cFV.class)) { // every side browser in the window
            if (!(o instanceof cFV browser) || browser.L_()) continue;
            if (browser.Pfd()) return browser;
            if (hidden == null) hidden = browser;
        }
        return hidden;
    }
}
