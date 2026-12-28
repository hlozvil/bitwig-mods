package com.hlozvil.mods.browsersidebar;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import com.bitwig.flt.app.CHR; // the application
import com.bitwig.flt.packaging.manager.hgq; // a package

import bitwig.obf.EE; // the library
import bitwig.obf.EX; // a place the library indexes
import bitwig.obf.FB; // the library's kinds and queries
import bitwig.obf.Fq; // the library's services: the UI thread, the vendors' names
import bitwig.obf.Fz; // a set of library sources, to fill
import bitwig.obf.GT; // a collection
import bitwig.obf.Gt; // My Library
import bitwig.obf.KIt; // a tree's model
import bitwig.obf.LB; // a library location the user added
import bitwig.obf.Ngc; // a library source
import bitwig.obf.Pi; // a kind of library source
import bitwig.obf.VF; // the source Everything
import bitwig.obf.VG; // the source File Browser
import bitwig.obf.VH; // the source Impulses
import bitwig.obf.VI; // the source Instruments
import bitwig.obf.VK; // the source Modulators
import bitwig.obf.VN; // the source Multi-samples
import bitwig.obf.VB; // the source Curves
import bitwig.obf.VW; // the source Note FX
import bitwig.obf.Vp; // the source Audio FX
import bitwig.obf.VR; // the source My Library
import bitwig.obf.WF; // the source Templates
import bitwig.obf.WI; // the source Wavetables
import bitwig.obf.Wc; // the packages' sources
import bitwig.obf.Wf; // the source Plug-ins
import bitwig.obf.Wg; // the source Presets
import bitwig.obf.Wi; // the source Samples
import bitwig.obf.Wix; // a set of library sources
import bitwig.obf.Wl; // a browser source
import bitwig.obf.XEs; // lists one after the other, as one list
import bitwig.obf.bj; // a list, filtered and sorted
import bitwig.obf.cCA; // Bitwig's folder listings
import bitwig.obf.emR; // a path in a tree
import bitwig.obf.iW2; // a fixed list
import bitwig.obf.kyI; // a query's problems
import bitwig.obf.omW; // a tree node's children
import bitwig.obf.pPb; // a list
import bitwig.obf.qD; // a file kind
import bitwig.obf.qF; // a device type
import bitwig.obf.r3s; // a list that can change

/**
 * What the sidebar lists, as the nodes of its trees: Bitwig's own objects where it has them (a
 * collection, a package, a library location, a folder), and a few of the sidebar's. The lists are
 * Bitwig's, so a collection, a location or a folder added or removed shows at once.
 */
final class Nodes implements KIt {
    /** A row for one source, with the rows below it. */
    record Fixed(Wl source, String icon, pPb below) {
        Fixed(Wl source, String icon) {
            this(source, icon, null);
        }
    }

    /** One vendor's plug-ins. */
    record Vendor(String name) {
    }

    /** The rows that aren't a source. */
    enum Special { PACKAGES, ADD_FOLDER }

    private static final r3s VENDORS = new r3s();
    private static List<Fixed> categories;

    private final Object root = new Object();
    private final pPb top;
    private final bj packages = new bj((pPb) CHR.Grk().BDm().NC()); // the package manager's packages
    private final Map<File, pPb> folders = new HashMap<>();

    private Nodes(pPb top) {
        this.top = top;
        packages.cfM(p -> p instanceof hgq pack && !pack.UNj() && pack.E3()); // the installed ones
        packages.cfM(Comparator.comparing((Object p) -> ((hgq) p).LaE(), String.CASE_INSENSITIVE_ORDER));
    }

    // ---- the three sections ----

    /** Favorites, then the user's collections. */
    static Nodes collections(EE library) {
        XEs rows = new XEs();
        rows.IwV(library.MJs()); // the favourites
        rows.cfM((pPb) library.BBT()); // the collections
        return new Nodes(rows);
    }

    /** By what things are. Bitwig's devices and plug-ins are apart, and so are instruments and effects. */
    static List<Fixed> categories() {
        if (categories == null) {
            List<Fixed> rows = new ArrayList<>();
            rows.add(new Fixed(VF.lYc(), "browser/all.svg"));
            rows.add(new Fixed(SideSource.devices(qF.Hnt, VI.lYc(), "instruments"), "browser/device_instrument.svg"));
            rows.add(new Fixed(SideSource.devices(qF.cfM, Vp.lYc(), "audio_fx"), "browser/device_audio.svg"));
            rows.add(new Fixed(SideSource.devices(qF.MRY, VW.lYc(), "note_fx"), "browser/device_note.svg"));
            rows.add(new Fixed(VK.lYc(), "browser/modulator_monophonic.svg"));
            rows.add(new Fixed(Wf.lYc(), "browser/device_plugin.svg", VENDORS));
            rows.add(new Fixed(Wg.lYc(), "browser/kind_preset.svg"));
            rows.add(new Fixed(SideSource.clips(), "browser/kind_clip.svg"));
            rows.add(new Fixed(Wi.lYc(), "browser/audio_file.svg"));
            rows.add(new Fixed(VN.lYc(), "browser/multisample.svg"));
            rows.add(new Fixed(WI.lYc(), "browser/wavetable.svg"));
            rows.add(new Fixed(VH.lYc(), "browser/impulse.svg"));
            rows.add(new Fixed(VB.lYc(), "browser/curve.svg"));
            rows.add(new Fixed(WF.lYc(), "browser/template.svg"));
            categories = List.copyOf(rows);
        }
        return categories;
    }

    static Nodes byCategory() {
        return new Nodes(new iW2(categories()));
    }

    /** Packages, My Library, the user's own folders, and the disk. */
    static Nodes places(EE library) {
        XEs rows = new XEs();
        rows.IwV(Special.PACKAGES);
        rows.IwV(library.RDJ()); // My Library
        rows.cfM((pPb) library.qm()); // the content locations
        rows.cfM((pPb) library.sut()); // the music locations
        rows.IwV(new Fixed(VG.lYc(), "browser/computer.svg"));
        rows.IwV(Special.ADD_FOLDER);
        return new Nodes(rows);
    }

    // ---- a row ----

    static String name(Object node) {
        if (node instanceof Fixed f) return f.source().in_();
        if (node instanceof Vendor v) return v.name();
        if (node instanceof GT collection) return collection.IwV();
        if (node instanceof Gt) return VR.lYc().in_();
        if (node instanceof EX place) return place.Scv();
        if (node instanceof hgq pack) return pack.LaE();
        if (node instanceof File file) return file.getName();
        if (node == Special.PACKAGES) return Words.of("source_browser", "packages", "Packages");
        if (node == Special.ADD_FOLDER) return Words.exact("browser.configuration.add_location", "Add Location") + "...";
        return "";
    }

    static String icon(Object node) {
        if (node instanceof Fixed f) return f.icon();
        if (node instanceof Vendor) return "browser/vendor.svg";
        if (node instanceof GT collection) return collection.UNj() ? "browser/favorite.svg" : "browser/named_filters.svg"; // UNj: the favourites
        if (node instanceof EX place) return place.iHb();
        if (node instanceof hgq) return "browser/package.svg";
        if (node == Special.PACKAGES) return "browser/packages.svg";
        if (node == Special.ADD_FOLDER) return "add.svg";
        return "browser/folder_closed.svg";
    }

    /** The source a row browses, or null for a row that browses nothing. */
    static Wl source(emR path) {
        Object node = path.MRY();
        if (node instanceof Fixed f) return f.source();
        if (node == Special.PACKAGES) return SideSource.packages();
        if (node instanceof Vendor v) return SideSource.vendor(v.name());
        if (node instanceof GT collection) return collection.tp2();
        if (node instanceof Gt) return VR.lYc();
        if (node instanceof LB location) return location.tp2();
        if (node instanceof hgq pack) return Wc.cfM().cfM(pack.lYc());
        if (node instanceof File file) {
            for (emR up = path.cfM(); up != null; up = up.cfM()) {
                if (!(up.MRY() instanceof EX place)) continue;
                String below = place.FzB(file).replace(File.separatorChar, '/'); // the path inside the location
                while (below.startsWith("/")) below = below.substring(1);
                return below.isEmpty() ? null : SideSource.folder(place.MJ(), below);
            }
        }
        return null;
    }

    /** Whether the source is one of those below the row: a vendor below Plug-ins, a folder below its location. */
    static boolean holds(emR path, Wl source) {
        if (!(source instanceof SideSource s)) return false;
        Object node = path.MRY();
        if (node == Special.PACKAGES) return s.isPackages();
        return node instanceof Fixed && fillsLater(node) ? s.isVendor() : node instanceof EX place && s.isIn(place.MJ());
    }

    // ---- the tree's model ----

    @Override
    public Object MRY() {
        return root;
    }

    @Override
    public omW FzB(Object node) { // a node's children: always the same list, which the tree listens to
        if (node == root) return top;
        if (node instanceof Fixed f && f.below() != null) return f.below();
        if (node == Special.PACKAGES) return packages;
        if (node instanceof EX place) return folders(place.MJ());
        if (node instanceof File file) return folders(file);
        return iW2.cfM; // none
    }

    private pPb folders(File folder) {
        return folders.computeIfAbsent(folder, f -> {
            bj inside = new bj(cCA.MRY().cfM(f)); // Bitwig's File Browser's listing, read in the background
            inside.cfM(o -> o instanceof File file && file.isDirectory());
            return inside;
        });
    }

    @Override
    public boolean Hnt(Object node) { // without children
        if (node == root || node == Special.PACKAGES || node instanceof EX || node instanceof File) return false;
        return !(node instanceof Fixed f) || f.below() == null;
    }

    @Override
    public boolean MRY(Object node) { // too many children to keep: none here
        return false;
    }

    /** Rows that always have the arrow: what is below them may still have to be read. */
    static boolean fillsLater(Object node) {
        return node == Special.PACKAGES || node instanceof Fixed f && f.below() == VENDORS;
    }

    static boolean vendorsKnown() {
        return !VENDORS.isEmpty();
    }

    /** A package's state can change without its list changing: which are installed is asked again. */
    void packagesAgain() {
        packages.TMF();
    }

    /** A row was opened or chosen: what Bitwig doesn't keep up to date by itself is read again. */
    void opened(Object node) {
        if (node == Special.PACKAGES) packagesAgain();
        else if (fillsLater(node)) readVendors();
    }

    // ---- the vendors ----

    /** Reads the vendors of the installed plug-ins from Bitwig's library, on its thread. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void readVendors() {
        EE library = EE.UNj();
        library.cfM(() -> {
            TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            try {
                EnumSet plugins = EnumSet.noneOf((Class) qD.class);
                plugins.add(qD.MRY);
                kyI problems = new kyI();
                Collector found = new Collector();
                plugins(library).cfM(FB.cfM("", plugins, problems), found);
                for (int number : found.vendors) {
                    String vendor = Fq.MRY.cfM(number); // the vendor's name, as Bitwig's Vendor filter reads it
                    if (vendor != null && !vendor.isBlank()) names.add(vendor);
                }
            } catch (Throwable t) {
                Store.LOG.log("reading the plug-ins' vendors failed", t);
                return;
            }
            Fq.cfM(() -> show(names)); // on the UI thread
        });
    }

    @SuppressWarnings("unchecked")
    private static void show(TreeSet<String> names) {
        List<Vendor> now = new ArrayList<>();
        for (String name : names) now.add(new Vendor(name));
        if (now.isEmpty() || now.equals(new ArrayList<Object>(VENDORS))) return;
        for (int i = VENDORS.size() - 1; i >= 0; i--) {
            if (!now.contains(VENDORS.get(i))) VENDORS.remove(i);
        }
        for (int i = 0; i < now.size(); i++) {
            if (i >= VENDORS.size() || !now.get(i).equals(VENDORS.get(i))) VENDORS.add(i, now.get(i));
        }
        Store.LOG.log(now.size() + " plug-in vendors");
    }

    /** The plug-in sources of every place the library indexes, as Bitwig takes them for Plug-ins. */
    private static Wix plugins(EE library) {
        Wix sources = new Fz();
        List<Object> types = new ArrayList<>();
        FB.cfM(types::add, qD.MRY); // the kinds of source plug-ins come from
        for (Object place : library.E1b()) {
            if (!(place instanceof EX ex)) continue;
            for (Object o : ex.NC()) {
                if (o instanceof Ngc source && types.contains((Pi) source.MRY()) && !sources.MRY(source)) sources.cfM(source);
            }
        }
        return sources;
    }
}
