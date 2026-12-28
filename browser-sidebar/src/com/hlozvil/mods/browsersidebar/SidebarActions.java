package com.hlozvil.mods.browsersidebar;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;

/** The sidebar's row in the right-click menu of audio clips and events (Framework: Actions and Menus). */
public final class SidebarActions implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        Menu[] menus = new Menu[ShowInBrowser.FRAMEWORK_KINDS.size()];
        for (int i = 0; i < menus.length; i++) menus[i] = Menu.selection(ShowInBrowser.FRAMEWORK_KINDS.get(i));
        actions.action("browser_sidebar_show_in_browser", ShowInBrowser.label())
               .in(menus)
               .menuOnly()
               .visibleWhen(ShowInBrowser::available)
               .onRun(ShowInBrowser::run);
    }
}
