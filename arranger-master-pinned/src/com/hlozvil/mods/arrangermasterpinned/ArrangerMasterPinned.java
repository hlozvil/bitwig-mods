package com.hlozvil.mods.arrangermasterpinned;

import bitwig.obf.HLP; // a size policy: preferred (beI), minimum (Gef), maximum (sCA)
import bitwig.obf.aGj; // one column of the arranger (track headers, track timelines...)
import bitwig.obf.doV; // a widget with padding around it
import bitwig.obf.wQ1; // the content's sizes: preferred Gef(), minimum beI(), maximum sCA()
import bitwig.obf.bCf; // the list of tracks inside such a column
import bitwig.obf.dwF; // a widget
import com.bitwig.base.geom.mLC; // an orientation (beI = the arranger's)

import java.util.ArrayList;
import java.util.List;

/**
 * Ableton-style master track in the arranger: always visible at the bottom.
 *
 * Bitwig builds every arranger column as [project track, scroll(track list)], and puts the
 * master as the last row of the scrolled list. Once a column is built, this moves the master
 * out of the list to just below the scroll view, in the same column as the project track, so
 * it stays put while the other tracks scroll above it. Headers and timelines are moved alike,
 * so their rows stay aligned.
 */
public final class ArrangerMasterPinned {
    private ArrangerMasterPinned() {
    }

    /** Vertical size: the content's preferred height, but no minimum. */
    private static final HLP SHRINKABLE = new HLP() {
        @Override
        public long beI(final wQ1 content) { // preferred
            return content.Gef();
        }

        @Override
        public long Gef(final wQ1 content) { // minimum
            return 0L;
        }

        @Override
        public long sCA(final wQ1 content) { // maximum
            return content.Gef();
        }
    };

    /** Runs when aGj.MgQ(uVN, aZJ) has built a column. */
    public static void columnBuilt(final aGj column) {
        try {
            final dwF scroll = column.Ml2();
            if (scroll == null) return;
            final dwF holder = parentOf(column, scroll);
            if (holder == null) return;

            final List<bCf> lists = new ArrayList<>();
            collect(scroll, lists);
            boolean moved = false;
            for (final bCf list : lists) {
                if (list.wBT() != mLC.beI) continue; // only the arranger's layout
                final dwF master = list.kys();
                if (master == null) continue;
                final dwF parent = parentOf(scroll, master);
                if (parent == null) continue; // not inside the scroll view
                parent.neH(master);
                // Outside the scroll view the master's full height would become part of the
                // column's minimum height (and so of the window's), pushing the bottom of
                // Bitwig out of the window and blocking vertical resizing whenever the master
                // grows (for example when it is selected). The wrapper shows it at its own
                // height but lets the column shrink below it.
                final doV box = doV.beI(master, 0, 0, 0, 0);
                box.Gef(SHRINKABLE);
                holder.IvP(box);
                parent.eAJ();
                moved = true;
            }
            if (moved) holder.eAJ();
        } catch (Throwable t) {
            // leave the column as Bitwig built it
        }
    }

    private static void collect(final dwF widget, final List<bCf> out) {
        if (widget instanceof bCf list) {
            out.add(list);
            return;
        }
        for (final Object child : widget.jm_()) {
            if (child instanceof dwF w) collect(w, out);
        }
    }

    /** The widget below root whose children include target. */
    private static dwF parentOf(final dwF root, final dwF target) {
        final List<?> children = root.jm_();
        for (final Object child : children) {
            if (child == target) return root;
        }
        for (final Object child : children) {
            if (child instanceof dwF w) {
                final dwF found = parentOf(w, target);
                if (found != null) return found;
            }
        }
        return null;
    }
}
