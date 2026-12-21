package com.hlozvil.mods.browsersidebar;

import bml.browser.Browser;
import bml.browser.BrowserProvider;
import bml.browser.Feature;
import bml.browser.Features;
import bml.browser.Scope;
import bml.browser.View;

/**
 * The view this mod offers Framework: Browser (Settings > Mods > Browser > Browser view). While it is
 * chosen, the rows the sidebar replaces (the Quick Sources toolbar and the source header) are hidden;
 * the search field, the filters, the results and the details pane stay Bitwig's. The sidebar itself is
 * placed by {@link SidebarHooks}, beside everything under the search field, so it also stays on screen
 * while Bitwig's File Browser is open (a view's results slot is hidden then).
 */
public final class SidebarView implements BrowserProvider {
    private static volatile View view;
    private static volatile Features features;

    @Override
    public void declare(Browser browser) {
        features = browser.features();
        view = browser.view("sidebar", "Categories Sidebar")
                      .claims(Feature.ALL_SOURCES_BUTTON, true) // the way to create collections and manage packages
                      .claims(Feature.QUICK_SOURCES_VISIBLE, false)
                      .claims(Feature.SOURCE_HEADER_VISIBLE, false);
    }

    /** False while a mod hides the details pane. */
    static boolean detailsShown() {
        Features f = features;
        return f == null || f.get(Feature.DETAILS_VISIBLE, Scope.SIDE);
    }

    /** True while the view is chosen and working. */
    static boolean active() {
        View v = view;
        return v != null && v.active();
    }
}
