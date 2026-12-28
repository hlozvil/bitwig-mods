package com.hlozvil.mods.browsersidebar;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import bitwig.obf.EX; // a place the library indexes
import bitwig.obf.Ihc; // a query run's context
import bitwig.obf.PIR; // what a query run does next
import bitwig.obf.Ph; // a file the run is at
import bitwig.obf.pAe; // anything the run is at
import bitwig.obf.sTA; // a query run's visitor

/** Collects where the files a library query matches are on disk. Library thread. */
final class PathCollector implements sTA {
    private static final int LIMIT = 100_000;
    final List<File> files = new ArrayList<>();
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
        if (current != null) {
            try {
                EX place = current.UZr(); // the place it was indexed in
                File root = place == null ? null : place.MJ();
                String inside = current.IwV(), name = current.hUR().cfM(); // its path in the place, and its name
                if (root != null && inside != null) {
                    File file = inside.isEmpty() ? root : new File(root, inside);
                    if (name != null && !name.isEmpty() && !file.getName().equals(name)) file = new File(file, name);
                    files.add(file);
                }
            } catch (Throwable t) {
                // one result less
            }
        }
        return files.size() < LIMIT ? PIR.cfM : PIR.MRY; // go on, or stop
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
