package com.hlozvil.mods.browsersidebar;

import java.lang.ref.WeakReference;

import com.bitwig.base.io.z2y; // a library path: a file, or an item inside one

import bitwig.obf.Fq; // the UI thread
import bitwig.obf.Jp; // a browser session
import bitwig.obf.cBP; // the browsers' helpers
import bitwig.obf.cFV; // the side browser
import bitwig.obf.dVU; // the details pane's outer widget
import bitwig.obf.dve; // a widget
import bitwig.obf.foz; // a listener

/**
 * Bitwig's details pane under the results has the player (waveform, stop, volume). A mod such as
 * Browser: Hide Parts may hide that pane; it is then still shown while the selected result is one
 * Bitwig can play. While no mod hides it, the pane is left to Bitwig.
 */
final class MiniPlayer {
    private MiniPlayer() {
    }

    static void follow(cFV browser, Jp session) {
        WeakReference<cFV> shown = new WeakReference<>(browser); // the session may outlive the browser
        session.cfM(new foz() { // the selected result changed, as the pane itself listens for it
            @Override
            public void eventOccurred(Object event) {
                foz self = this;
                Fq.cfM(() -> {
                    cFV now = shown.get();
                    if (now == null || now.L_()) session.MRY(self); // disposed
                    else update(now, session);
                });
            }
        });
        update(browser, session);
    }

    private static void update(cFV browser, Jp session) {
        try {
            if (SidebarView.detailsShown()) return; // no mod hides it
            dve pane = browser.dnz; // the details
            while (pane != null && !(pane instanceof dVU)) pane = pane.RbC(); // up to what is shown and hidden
            if (pane == null) return;
            z2y selected = session.IwV();
            boolean playable = selected != null && cBP.cfM(selected.MRY()); // by its file type
            if (pane.uev() != playable) pane.t_(playable);
        } catch (Throwable t) {
            Store.LOG.log("showing the player failed", t);
        }
    }
}
