package com.hlozvil.mods.browsersidebar;

import java.util.HashSet;
import java.util.Set;

import bitwig.obf.Ihc; // a query run's context
import bitwig.obf.Ov; // a result with a vendor
import bitwig.obf.PIR; // what a query run does next
import bitwig.obf.Ph; // a file the run is at
import bitwig.obf.pAe; // anything the run is at
import bitwig.obf.sTA; // a query run's visitor

/** Collects the vendors of what a library query matches (after the one in Patchbay's Framework: Browser, MIT, shaboogen). Library thread. */
final class Collector implements sTA {
    /** The numbers Bitwig keeps the vendors' names under. */
    final Set<Integer> vendors = new HashSet<>();
    private Ph current;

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
        return PIR.cfM; // go on
    }

    @Override
    public PIR MRY() { // it matches
        if (current instanceof Ov plugin) vendors.add(plugin.dEI());
        return PIR.cfM;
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
