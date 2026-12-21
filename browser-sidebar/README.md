# Browser: Categories Sidebar

An Ableton-style sidebar for Bitwig's side browser: what you browse is chosen in a list on the left, sorted by what things are, instead of everything mixed together and told apart by colour. The search field, the filters, the results and the details pane are Bitwig's own and work as always.

![Show in Browser](demo.gif)

<img src="preview.png" alt="The sidebar with a location open as a folder tree" width="374">

- Mod ID: `browser-sidebar`
- Needs **Framework: Browser** (`browser-framework`) 0.3.0-dev.1 or later and its own prerequisite, **Framework: Settings**, and **Framework: Actions and Menus** (`action-menu-composition-framework`) 0.8.0-dev.1 or later for Show in Browser.
- Written against Bitwig 6.1.4's names. Prepared with Patchbay's loader for Bitwig 6.1.7 on macOS.

## Turning it on

Settings → **Mods** → **Browser** → **Browser view: Categories Sidebar**. **Standard** goes back to Bitwig's browser.

## The sidebar

- **Collections:** Favorites and your collections.
- **Categories:**
  - **Everything**
  - **Instruments, Audio FX, Note FX:** Bitwig's own devices of that type, then their presets. No plug-ins.
  - **Modulators**
  - **Plug-ins:** only plug-ins. Open the row to see them by vendor.
  - **Presets, Clips, Samples, Multisamples, Wavetables, Impulses, Curves, Templates.** Clips has clips only; Bitwig's own also has every sample.
- **Locations:** Packages (open it for each installed package), My Library and the folders you added, each opening into its subfolders, Bitwig's File Browser, and **Add Location...**. Right-click a folder you added to remove it.

Searching looks inside the selected row. Choosing a row works as choosing a source in Bitwig: Quick Sources shortcuts, All Sources and search suggestions still work, and the sidebar follows them.

Names are Bitwig's own, in the language it runs in.

The Quick Sources toolbar and the source header are hidden, since the sidebar replaces them. Bitwig's All Sources button stays beside the search field, for creating collections.

## Locations

Choosing My Library, a folder you added or a folder inside one shows it on the right as one tree, as Ableton's Places do: its folders and files, each folder opening in place. Choosing a file previews it in the player under the tree, and plays it when Bitwig's Auto-play is on. Type in the search field to search the location; clear it to see the folders again.

## Show in Browser

Right-click an audio clip in the arranger, or an audio event in the editor: if its sample is inside My Library or one of the folders you added, the menu has **Show in Browser** (**Mostrar en el navegador** when Bitwig runs in Spanish). It opens the Browser panel if it is hidden, chooses that location in the sidebar, clears the search field and opens the location's tree down to the sample, selected and as near the middle of the list as it can scroll, as Ableton does. The sample goes to the player without playing. A sample anywhere else (the Desktop, say) has no such row. Needs **Framework: Actions and Menus** (`action-menu-composition-framework`) 0.8.0-dev.1 or later.

## The player

Bitwig's player is in its details pane, under the results. If another mod hides that pane (Browser: Hide Parts, **Hide details pane**), it still appears while the selected result is a sound Bitwig can play, and goes away for anything else.

## Width

**Compact mode:** drag the divider to the left until the names go. Only the icons stay, without arrows or anything to open, and a row's name shows when the pointer rests on its icon. Packages is left out, since it only opens. A folder or vendor chosen before stays chosen, and its location or Plug-ins is the selected icon. Drag the divider to the right to get the names back.

Drag the divider for the sidebar, and the panel's edge for the results. Both widths are kept between launches; a panel width saved in a project wins. In Bitwig's File Browser the search field is hidden, as in Bitwig.

## Without the mod

Nothing is stored in your projects except the name of the source the browser shows. If it is one of this mod's, a project opened without the mod shows Everything.

Parts are based on Browser: Pre-5.0 Style Side Browser and Framework: Browser by shaboogen (MIT).
