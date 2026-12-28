package com.hlozvil.mods.browsersidebar;

import com.bitwig.flt.document.core.iface.pHd; // a document (a project)

import bitwig.obf.Jp; // a browser session
import bitwig.obf.Vu; // one of Bitwig's built-in browser sources
import bitwig.obf.Vv; // the registry of built-in sources
import bitwig.obf.cCk; // a browser with a search field
import bitwig.obf.cFV; // the side browser
import bitwig.obf.dKW; // a menu
import bitwig.obf.dWb; // a row or column of widgets
import bitwig.obf.dve; // a widget

import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;

/** Where the mod hooks into Bitwig. Every hook falls back to what Bitwig does by itself. */
public final class SidebarHooks {
    /** The side browser lays out its rows. */
    private static final String SIDE_LAYOUT =
            "MRY(Lcom/bitwig/flt/document/core/iface/pHd;LJp;Lcom/bitwig/flt/document_view_settings/hgq;)V";

    /** The side browser being built (on the UI thread, one at a time) and its session. */
    private static cFV building;
    private static Jp session;

    private SidebarHooks() {
    }

    @Hook(target = cFV.class, method = SIDE_LAYOUT, at = At.ENTRY, id = "side-browser-starts")
    public static void sideBrowserStarts(@This cFV browser, @Arg(1) Jp itsSession) {
        building = browser;
        session = itsSession;
    }

    /**
     * The side browser adds its fifth and last row, the stack under the search field (filters and
     * results, the File Browser, or the rekordbox library): with the sidebar beside it.
     */
    @Hook(target = cFV.class, method = SIDE_LAYOUT, at = At.REPLACE_CALL, callOwner = dWb.class, call = "HL(Ldve;)V",
          occurrence = 5, id = "sidebar")
    public static void addStack(dWb column, dve stack) {
        cFV browser = building;
        Jp itsSession = session;
        building = null;
        session = null;
        dve row = stack;
        if (browser != null && itsSession != null && SidebarView.active()) {
            try {
                row = Sidebar.beside(browser, itsSession, stack);
            } catch (Throwable t) {
                Store.LOG.log("building the sidebar failed; the browser is shown without it", t);
            }
        }
        column.HL(row); // add the row
    }

    /** The magnifier's menu of a browser's search field gets its sort and settings items. */
    @Hook(target = cCk.class, method = "cfM(LdKW;LeoV;)V", at = At.BEFORE_RETURN, id = "search-menu")
    public static void searchMenu(@This cCk field, @Arg(0) dKW menu) {
        try {
            if (field instanceof cFV browser) SearchMenu.add(browser, menu);
        } catch (Throwable t) {
            Store.LOG.log("adding \"" + SearchMenu.NAME + "\" to the search menu failed", t);
        }
    }

    /** The name a source is looked up by (a project's saved source being restored). */
    private static final ThreadLocal<String> NAME = new ThreadLocal<>();

    @Hook(target = Vv.class, method = "cfM(Ljava/lang/String;)LVu;", at = At.ENTRY, id = "note-source-name")
    public static void sourceNameAsked(@Arg(0) String name) {
        NAME.set(name);
    }

    /** Bitwig doesn't know the name: one of the sidebar's own sources, if it is one. */
    @Hook(target = Vv.class, method = "cfM(Ljava/lang/String;)LVu;", at = At.WRAP_RETURN, id = "source-by-name")
    public static Vu sourceNamed(@Return Vu found) {
        String name = NAME.get();
        NAME.remove();
        if (found != null) return found;
        try {
            return SideSource.named(name);
        } catch (Throwable t) {
            Store.LOG.log("finding the source " + name + " failed", t);
            return null;
        }
    }
}
