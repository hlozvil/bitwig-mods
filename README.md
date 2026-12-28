# bitwig-mods

Mods, devices and themes for Bitwig Studio by hlozvil, made for [Patchbay](https://github.com/shaboogen-dev/Patchbay), the mod loader, and installable with [Patchbay Launcher](https://github.com/arius77R/patchbay-launcher). Unofficial.

Everything here was built and tested on Bitwig Studio 6.1.7 on macOS.

## Install with Patchbay Launcher

Everything comes from this one repository. Patchbay Launcher keeps mods, devices and themes as separate lists, so the repository is added once per list:

1. Close Bitwig and the Patchbay window.
2. In Patchbay Launcher, open **Sources → Active** and add `hlozvil/bitwig-mods` three times:
   - as a **Mods** source,
   - as a **Devices** source, folder `devices`,
   - as a **Themes** source, folder `themes`.
3. Press **Refresh**. The mod shows up under **Mods**, Sync Scope under **Devices** and the theme under **Themes**.
4. Start Patchbay and press **Load**.

Add only the lists you want: a Themes source alone gives you the theme and nothing else.

## Mods

| Mod | What it does |
| --- | --- |
| [Devices: Title Bar on Top](device-header-top) | Ableton-style device title bars: on top while a device is expanded, down its left side while it is collapsed. |
| [Arranger: Pinned Master Track](arranger-master-pinned) | Ableton-style master track: always visible at the bottom of the arranger while the other tracks scroll above it. |
| [Browser: Categories Sidebar](browser-sidebar) | Ableton-style browser sidebar (Collections, Categories, Locations): locations as one folder tree, plug-ins by vendor and packages in folders, searches that keep the folders, and Show in Browser on audio clips and Sampler samples. |

### Devices: Title Bar on Top

![Devices: Title Bar on Top](device-header-top/demo.gif)

- When a device is expanded, its title bar sits on top, horizontally: power and the preset folder on the left, then the device name, and the window, modulation and other buttons on the right.
- When a device is collapsed, the bar goes back down the left side, vertically, as in Bitwig.
- The device area grows by the height of the bar, so device content is not cut off at the bottom.
- Narrow devices, whose controls are narrower than the title bar, open with their modulators showing (as Bitwig already does for some devices), so the device is as wide as its bar. This happens once per device; modulators closed by hand stay closed. If a device is still narrower than its bar, its controls are centred under it.

Disabling the mod restores Bitwig's original layout. Mod ID: `device-header-top`. Download: [Releases](https://github.com/hlozvil/bitwig-mods/releases).

### Arranger: Pinned Master Track

![Arranger: Pinned Master Track](arranger-master-pinned/demo.gif)

- The master track stays at the bottom of the arranger and is always visible, whichever way you scroll.
- The other tracks scroll above it, the same way they scroll under the project track at the top.
- Track headers and track timelines move together, so the master's row stays aligned with its lane.
- Selecting the master, which makes it taller, does not force the window to grow. In a very short window the master is cut off at the bottom instead.

Disabling the mod restores Bitwig's original layout. Mod ID: `arranger-master-pinned`. Download: [Releases](https://github.com/hlozvil/bitwig-mods/releases).

### Browser: Categories Sidebar

![Browser: Categories Sidebar, Show in Browser](browser-sidebar/demo.gif)

<img src="browser-sidebar/preview.png" alt="Browser: Categories Sidebar with a location open as a folder tree" width="374">

- A sidebar beside Bitwig's side browser, as in Ableton: **Collections** (Favorites and your collections, each in its own colour), **Categories** (Bitwig's own instruments, audio FX and note FX apart from plug-ins, plug-ins, presets, clips, samples and the rest) and **Locations** (packages, My Library, your folders and the disk). No row opens in the sidebar: what is inside shows on the right.
- Bitwig's search field, filters, results and details stay as they are, and work inside the chosen row.
- Choosing a location shows it as one tree of folders and files, as Ableton's Places do. Choosing a file previews it, and plays it when Bitwig's Auto-play is on.
- Searching a location keeps the tree, with only the folders that have something found, closed for you to open.
- Plug-ins shows a folder for each vendor and Packages a folder for each package. Drag, double-click and right-click the rows inside as in Bitwig's list.
- Drop presets, devices or samples on a collection to add them, and right-click a file in a location tree to add it to your collections or take it out. Right-click a collection to change its colour or delete it.
- Each of these can go back to Bitwig's flat list from the magnifier's menu beside the search field.
- **Show in Browser:** right-click an audio clip or event, or the waveform of a Sampler, whose sample is in My Library or one of your folders, and the browser goes to that location with the tree open down to the sample, selected and centred.
- Drag the divider to the left for a compact sidebar with icons only.

Turn it on in Settings → **Mods** → **Browser** → **Browser view: Categories Sidebar**. Needs Patchbay's **Framework: Browser** and **Framework: Actions and Menus**. Mod ID: `browser-sidebar`. Download: [Releases](https://github.com/hlozvil/bitwig-mods/releases).

## Devices

Devices need Patchbay's **Framework: Nitro Devices**.

| Device | Type | What it does |
| --- | --- | --- |
| [Sync Scope](devices/Sync%20Scope/Bitwig-6.1.7/Sync%20Scope.bwdevice) | Audio FX | Tempo-synced waveform scope that lives in the device chain. Audio passes through unchanged. |

### Sync Scope

![Sync Scope](previews/sync-scope.png)

- **Sync**: one sweep per 1, 1/2 or 1/4 note, aligned to the bar.
- **Gain**: display gain from -24 to +24 dB (waveform height only).
- **Freeze**: holds the picture; Gain still rescales it.
- Level guides in dB follow the Gain setting. Older parts of the sweep are drawn dimmer.

After an update, delete the device from the track and insert it again. The Nitro DSP, the SkSL panel and the build script are in [devices/Sync Scope/source](devices/Sync%20Scope/source).

Without the launcher: put `Sync Scope.bwdevice` in a folder listed under **Tools → Device Folders** in Patchbay, press **Load** and search for "Sync Scope" in Bitwig's device browser.

## Themes

Themes need Patchbay's **Framework: Themes** (the launcher turns it on when you pick a theme).

| Theme | What it looks like |
| --- | --- |
| [Minimal Medium Dark](themes/Minimal%20Medium%20Dark) | A quieter medium-dark Bitwig: grey panels with a yellow accent. |

### Minimal Medium Dark

![Minimal Medium Dark](themes/Minimal%20Medium%20Dark/preview.png)

In Patchbay Launcher, open **Themes**, install **Minimal Medium Dark** and press **Use this theme**.

Without the launcher: copy the `Minimal Medium Dark` folder into Patchbay's `components` folder and pick the theme in Patchbay.
