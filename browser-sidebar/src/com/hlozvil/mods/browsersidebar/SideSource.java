package com.hlozvil.mods.browsersidebar;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import bitwig.obf.Cal; // a text Bitwig displays
import bitwig.obf.DC; // a browser filter
import bitwig.obf.EE; // the library
import bitwig.obf.EX; // a place the library indexes
import bitwig.obf.Jp; // a browser session
import bitwig.obf.LIX; // the query for what is below a folder
import bitwig.obf.M22; // a query
import bitwig.obf.OO; // the query that leaves out redundant plug-ins
import bitwig.obf.Or; // the query for a device type
import bitwig.obf.Hv; // the place of the installed packages
import bitwig.obf.Ou; // the query for a device's vendor
import bitwig.obf.Vu; // one of Bitwig's built-in sources
import bitwig.obf.Wo; // a source group
import bitwig.obf.qD; // a file kind
import bitwig.obf.qF; // a device type
import bitwig.obf.sO3; // a text that is given, not looked up
import bitwig.obf.ztR; // a set of enum constants

/**
 * A browser source of the sidebar's own, for what Bitwig has no source for: Bitwig's devices of one
 * type with their presets and without plug-ins, clips without samples, one vendor's plug-ins, and one folder of a library
 * location. It is a source like Bitwig's: the search, the filters and the details work on it as on
 * any other.
 *
 * <p>A project keeps the source its browser shows by name. Without this mod Bitwig doesn't find one of
 * these names and opens on Everything.
 */
@SuppressWarnings("rawtypes")
final class SideSource extends Vu {
    private static final String PACKAGES = "hlozvil_packages";
    private static final String DEVICES = "hlozvil_devices:", CLIPS = "hlozvil_clips", VENDOR = "hlozvil_vendor:", FOLDER = "hlozvil_folder:";
    private static final char REST = '|'; // between a location's folder and the folder inside it

    /** Made once per name, so the same row always gives the same source. UI thread. */
    private static final Map<String, SideSource> MADE = new HashMap<>();

    private final String id;
    /** The name of its tile, one of Bitwig's. */
    private final String tile;
    /** Its displayed name: a text, or a Bitwig source that has the same one. */
    private final Cal label;
    private final Supplier<String> text;
    private final Set kinds;
    private final M22 query;
    private final Function<Jp, DC> mainFilter;
    /** The location it is limited to, by folder, or null. */
    private final File root;

    private SideSource(String id, String tile, Cal label, Supplier<String> text, Set kinds, M22 query, Function<Jp, DC> mainFilter, File root) {
        this.id = id;
        this.tile = tile;
        this.label = label;
        this.text = text;
        this.kinds = kinds;
        this.query = query;
        this.mainFilter = mainFilter;
        this.root = root;
    }

    /** Bitwig's own devices of a type and their presets: no plug-ins and no plug-in presets. */
    static SideSource devices(qF type, Vu like, String tile) {
        return MADE.computeIfAbsent(DEVICES + type.MRY(), id -> new SideSource(id, tile, like.ar_(), like::in_, // type.MRY(): the type's id
                ztR.cfM(qD.cfM, qD.Hnt), // devices, presets
                Or.cfM().cfM(type), Jp::JqA, null)); // JqA: the Category filter
    }

    /** Clips alone: Bitwig's own Clips also has every sample. */
    static SideSource clips() {
        return MADE.computeIfAbsent(CLIPS, id -> new SideSource(id, "clips",
                new sO3(Words.kind(qD.IwV, "Clips")), () -> Words.kind(qD.IwV, "Clips"), // Bitwig's word for the file kind
                ztR.cfM(qD.IwV), null, Jp::JqA, null));
    }

    /** Everything in the installed packages. */
    static SideSource packages() {
        return MADE.computeIfAbsent(PACKAGES, id -> new SideSource(id, "packages",
                new sO3(Words.of("source_browser", "packages", "Packages")), () -> Words.of("source_browser", "packages", "Packages"),
                ztR.cfM(qD.class), // every kind
                null, Jp::JqA, null));
    }

    boolean isPackages() {
        return id.equals(PACKAGES);
    }

    static SideSource vendor(String name) {
        return MADE.computeIfAbsent(VENDOR + name, id -> new SideSource(id, "plugins", new sO3(name), () -> name,
                ztR.cfM(qD.MRY), // plug-ins
                Ou.cfM().MRY(name).Hnt(OO.cfM().cfM(true)), Jp::JqA, null)); // and not redundant, as Bitwig's Plug-ins
    }

    /** Everything below a folder of a location ({@code below}: its path inside the location, with slashes). */
    static SideSource folder(File root, String below) {
        String name = below.substring(below.lastIndexOf('/') + 1);
        return MADE.computeIfAbsent(FOLDER + root.getPath() + REST + below, id -> new SideSource(id, "content_location",
                new sO3(name), () -> name,
                ztR.cfM(qD.class), // every kind
                LIX.cfM().MRY(below), Jp::tB1, root)); // tB1: the Location filter
    }

    /** The source with that name, or null when it isn't one of these. */
    static SideSource named(String name) {
        if (name == null) return null;
        for (Nodes.Fixed row : Nodes.categories()) {
            if (row.source() instanceof SideSource s && s.id.equals(name)) return s;
        }
        if (name.equals(PACKAGES)) return packages();
        if (name.startsWith(VENDOR)) return vendor(name.substring(VENDOR.length()));
        if (name.startsWith(FOLDER)) {
            int rest = name.lastIndexOf(REST);
            if (rest > FOLDER.length() && rest + 1 < name.length())
                return folder(new File(name.substring(FOLDER.length(), rest)), name.substring(rest + 1));
        }
        return null;
    }

    /** The folder it shows, or null if it isn't a folder's source. */
    File folderFile() {
        return id.startsWith(FOLDER) ? new File(root, id.substring(id.lastIndexOf(REST) + 1)) : null;
    }

    boolean isVendor() {
        return id.startsWith(VENDOR);
    }

    boolean isIn(File location) {
        return location.equals(root);
    }

    @Override
    public String E3() { // its name, as projects keep it
        return id;
    }

    @Override
    public String TMF() { // the name of its tile
        return tile;
    }

    @Override
    public String in_() {
        return text.get();
    }

    @Override
    public Cal ar_() {
        return label;
    }

    @Override
    public Set wGc() { // the file kinds it shows
        return kinds;
    }

    @Override
    public Wo TtY() { // its group: by kind, or a location
        return root == null ? Wo.Hnt : Wo.FzB;
    }

    @Override
    public M22 MRY(EE library) {
        return query;
    }

    @Override
    public DC cfM(Jp session) { // the filter its "filter" shortcut opens
        return mainFilter.apply(session);
    }

    @Override
    public boolean cfM(EX place) { // the places it looks in
        if (isPackages()) return place instanceof Hv; // the packages' place
        return root == null || root.equals(place.MJ());
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SideSource s && s.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
