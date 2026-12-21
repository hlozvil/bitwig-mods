package com.hlozvil.mods.browsersidebar;

import bitwig.obf.KIt; // a tree's model
import bitwig.obf.bj; // a list, filtered
import bitwig.obf.iW2; // a fixed list
import bitwig.obf.omW; // a tree node's children
import bitwig.obf.pPb; // a list

/**
 * A section in compact mode: its first level, with nothing to open. Packages is left out, since the
 * row itself browses nothing. It has a root of its own, so the tree makes every row again.
 */
final class FirstLevel implements KIt {
    private final Object root = new Object();
    private final bj rows;

    FirstLevel(Nodes nodes) {
        rows = new bj((pPb) nodes.FzB(nodes.MRY())); // the root's children
        rows.cfM(node -> node != Nodes.Special.PACKAGES);
    }

    @Override
    public Object MRY() {
        return root;
    }

    @Override
    public omW FzB(Object node) { // its children
        return node == root ? rows : iW2.cfM;
    }

    @Override
    public boolean Hnt(Object node) { // without children
        return node != root;
    }

    @Override
    public boolean MRY(Object node) {
        return false;
    }
}
