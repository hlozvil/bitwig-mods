# Arranger: Pinned Master Track

Ableton-style master track in the arranger:

- The master track stays at the bottom of the arranger and is always visible, whichever way you scroll.
- The other tracks scroll above it, the same way they scroll under the project track at the top.
- Track headers and track timelines move together, so the master's row stays aligned with its lane.
- When the master is selected and grows to show its input and output, it does not force the window to grow. If the window is too short to show it all, the master is cut off at the bottom instead.

![Arranger: Pinned Master Track](demo.gif)

- Mod ID: `arranger-master-pinned`
- Built for Bitwig 6.1.7 on macOS.

Disabling the mod restores Bitwig's original layout, with the master as the last track of the list.

## How it works

Bitwig builds each arranger column as the project track plus a scrolled list of tracks, with the master as the last row of that list. Once a column is built, the mod moves the master out of the list to just below the scroll area. If anything does not match what the mod expects, the column is left as Bitwig built it.

## Source

The Java source is in [`src`](src). It is written against Bitwig's obfuscated names (6.1.7 on macOS); the `bitwig.obf` imports stand for classes in Bitwig's default package.
