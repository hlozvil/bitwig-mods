# Devices: Title Bar on Top

Ableton-style device title bars:

- When a device is expanded, its title bar sits on top, horizontally. Power and the preset folder are on the left, then the device name, and on the right the window, modulation and other buttons.
- When a device is collapsed, the bar goes back down the left side, vertically, as in Bitwig.
- The device area grows by the height of the bar, so device content is not cut off at the bottom.
- Narrow devices, whose controls are narrower than the title bar, open with their modulators showing (as Bitwig already does for some devices), so the device is as wide as its bar. This happens once per device; modulators closed by hand stay closed. If a device is still narrower than its bar, its controls are centred under it.

- Mod ID: `device-header-top`
- Built for Bitwig 6.1.7 on macOS.

Disabling the mod restores Bitwig's original layout.

## Source

The Java source is in [`src`](src). It is written against Bitwig's obfuscated names (6.1.7 on macOS); the `bitwig.obf` imports stand for classes in Bitwig's default package.
