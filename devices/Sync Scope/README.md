# Sync Scope

Native Bitwig Studio device by hlozvil: a tempo-synced waveform scope that lives in the device chain.
Audio passes through unchanged.

- **Sync**: one sweep per 1, 1/2 or 1/4 note, aligned to the bar.
- **Gain**: display gain from -24 to +24 dB (waveform height only).
- **Freeze**: holds the picture; Gain still rescales it.
- Level guides in dB follow the Gain setting. Older parts of the sweep are drawn dimmer.

Needs [Patchbay](https://github.com/shaboogen-dev/Patchbay) with **Framework: Nitro Devices** enabled.

## Install

Put `Bitwig-6.1.7/Sync Scope.bwdevice` in a folder Patchbay scans (for example the Patchbay Launcher
`devices` folder), press **Load** in Patchbay and search for "Sync Scope" in Bitwig's device browser.
After an update, delete the device from the track and insert it again.

Built and tested for Bitwig Studio 6.1.7 on macOS.

## Source

`source/` holds the Nitro DSP, the SkSL panel and the build script. It builds with the toolchain of
[polarity/bitwig-devices](https://github.com/polarity/bitwig-devices).
