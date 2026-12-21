package com.hlozvil.mods.browsersidebar;

import com.bitwig.base.geom.IBe; // an orientation

import bitwig.obf.aCU; // the splitter beside a panel
import bitwig.obf.dVx; // what a splitter's position sets
import bitwig.obf.dve; // a widget
import bitwig.obf.foz; // a listener

/**
 * The browser panel's width. Bitwig keeps it per project and starts at a width with no room for a
 * sidebar, so a panel still at Bitwig's starting width gets the one the user last dragged it to.
 * A width saved in the project is kept. (After Browser: Pre-5.0 Style Side Browser, MIT, shaboogen.)
 */
final class PanelWidth {
    private static final long FIRST = 330, MOST = 4000;

    private PanelWidth() {
    }

    static void apply(dve inside) {
        dve side = inside;
        for (dve p = inside.RbC(); p != null; side = p, p = p.RbC()) { // up to the splitter beside the panel
            if (!(p instanceof aCU outer) || outer.LzO() != IBe.cfM) continue;
            boolean first = side == outer.Ktv();
            if (!first && side != outer.d3()) return;
            if (outer.qFI() != (first ? dVx.cfM : dVx.MRY)) return; // its position isn't the panel's width
            if (outer.dEI() || outer.Z1C()) return; // closed
            widen(outer, first ? outer.d3() : outer.Ktv());
            outer.iHb(new foz() { // the panel's edge moved
                @Override
                public void eventOccurred(Object event) {
                    long units = Math.round(outer.SI());
                    if (outer.dEI() || outer.Z1C() || units < 1 || units > MOST) return;
                    if (Math.abs(outer.SI() - start(outer)) <= 0.5 || units == stored()) return;
                    Store.width(Store.PANEL, units);
                }
            });
            return;
        }
    }

    private static void widen(aCU outer, dve other) {
        double start = start(outer);
        if (Math.abs(outer.SI() - start) > 0.5) return; // the project's own width
        long room = outer.TtY(outer.TMF(IBe.cfM) - outer.eLY(outer.FFu()) - other.TtY(IBe.cfM)); // what the other side can give
        long width = Math.min(stored(), room);
        if (room > 0 && width > start + 0.5) outer.cfM((double) width); // as dragging the edge
    }

    private static double start(aCU outer) {
        return outer.MIO.uWE();
    }

    private static long stored() {
        return Store.width(Store.PANEL, 1, MOST, FIRST);
    }
}
