package com.hlozvil.mods.deviceheadertop;

import bitwig.obf.Dix; // size policy: a preferred size in pixels
import bitwig.obf.HLP; // a size policy
import bitwig.obf.NKg; // size policy: always the content's preferred size
import bitwig.obf.SZB; // a colour
import bitwig.obf.dXL; // a row or column of widgets
import bitwig.obf.dZP; // a start / middle / end bar
import bitwig.obf.doV; // a widget with padding around it
import bitwig.obf.dqJ; // the box around the device header
import bitwig.obf.dwC; // a text label painted rotated (vertical)
import bitwig.obf.dwF; // a widget
import bitwig.obf.mbJ; // a kind of size (Gef: the natural size)
import bitwig.obf.sgf; // a device, as the device chain shows it
import bitwig.obf.yQC; // size policy Bitwig gives the panel's row: what its content needs
import bitwig.obf.zfc; // size policy: shrinks and grows from the preferred size
import com.bitwig.base.geom.mLC; // an orientation (beI horizontal, Gef vertical)
import com.bitwig.flt.widget.core.device.e3H; // a device's panel in the device chain
import com.bitwig.graphics.ijY; // a graphics context
import com.bitwig.ramona.core.Pv; // a true/false setting of a document object

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Ableton-style device title bars: while a device is expanded its title bar (power, preset
 * folder, name, window, modulators...) sits above it, horizontally; while it is collapsed the
 * bar stands down its left side as in Bitwig. The device area grows by the bar's height so the
 * devices aren't cut off at the bottom.
 */
public final class DeviceHeaderTop {
    private DeviceHeaderTop() {
    }

    /** Extra height of the device area for the title bar on top, in unscaled pixels. */
    private static final long EXTRA = 27L;
    /** Bitwig's height of the device area, in unscaled pixels. */
    private static final long DEVICE_HEIGHT = 219L;

    /** What this mod changes in one device panel, to flip it between the two layouts. */
    private static final class Panel {
        dZP bar;          // the title bar
        dXL start;        // power, preset folder
        dXL end;          // window, modulators, ...
        dwC label;        // the device name
        dqJ box;          // the box around the title bar
        dXL outer;        // title bar + content
        dwF content;      // the device's content (remote controls, modulators, its controls)
        Boolean top;      // the layout it has now: true = bar on top
    }


    private static final Map<e3H, Panel> PANELS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<dwC, Panel> LABELS = Collections.synchronizedMap(new WeakHashMap<>());
    /** Devices already checked for width, so modulators are opened at most once per device. */
    private static final Map<sgf, Boolean> CHECKED = Collections.synchronizedMap(new WeakHashMap<>());

    /** The panel being built (panels are built on the UI thread, one at a time). */
    private static Panel building;
    /** The label being painted. */
    private static volatile dwC painting;

    // ---- building a device panel (e3H.BBg(sgf), which builds the bar through Ymy.beI(e3H)) ----

    public static void panelStart(final e3H panel) {
        final Panel p = new Panel();
        building = p;
        PANELS.put(panel, p);
    }

    public static dZP headerBar() {
        final dZP bar = dZP.fBD(); // vertical, as Bitwig makes it; flipped below
        if (building != null) building.bar = bar;
        return bar;
    }

    public static dXL startGroup(final int spacing, final dwF[] children) {
        final dXL group = dXL.Gef(spacing, children);
        if (building != null) building.start = group;
        return group;
    }

    public static dXL endGroup(final int spacing) {
        final dXL group = dXL.unz(spacing);
        if (building != null) building.end = group;
        return group;
    }

    public static dwC nameLabel() {
        final dwC label = dwC.IKw();
        if (building != null) {
            building.label = label;
            LABELS.put(label, building);
        }
        return label;
    }

    /** Even padding around the name, so it fits both layouts. */
    public static doV namePadding(final dwF widget, final int a, final int b, final int c, final int d) {
        return doV.beI(widget, 3, 3, 3, 3);
    }

    public static void headerHeight(final dqJ box, final HLP policy) {
        box.Gef(policy);
        if (building != null) building.box = box;
    }

    public static dXL headerAndContent(final int spacing, final dwF[] children) {
        final dXL outer = dXL.beI(spacing, children);
        // When the title bar is wider than the device's content (narrow devices), the column is
        // wider than the content: centre it horizontally instead of leaving the gap on its right.
        if (children.length > 1 && children[1] != null) children[1].beI(0.5F, mLC.beI);
        final Panel p = building;
        building = null;
        if (p != null) {
            p.outer = outer;
            p.content = children.length > 1 ? children[1] : null;
            p.top = null;
        }
        return outer;
    }

    /** Puts the panel's layout in step with whether its device is expanded. */
    public static void layout(final dwF widget) {
        if (!(widget instanceof e3H panel)) return;
        final Panel p = PANELS.get(panel);
        if (p == null || p.bar == null || p.outer == null || p.box == null) return;
        boolean expanded;
        try {
            expanded = panel.frp().QDQ().beI();
        } catch (Throwable t) {
            return;
        }
        if (p.top != null && p.top == expanded) {
            if (expanded) openModulatorsIfNarrow(panel, p);
            return;
        }
        p.top = expanded;
        try {
            final mLC barAxis = expanded ? mLC.beI : mLC.Gef;
            p.bar.Anf(barAxis.beI());
            if (p.start != null) p.start.BBg(barAxis);
            if (p.end != null) p.end.BBg(barAxis);
            if (p.label != null) {
                if (expanded) {
                    p.label.a_(zfc.beI());
                    p.label.Gef(NKg.beI());
                } else {
                    p.label.a_(NKg.beI());
                    p.label.Gef(zfc.beI());
                }
                p.label.eAJ();
            }
            p.box.Gef(expanded ? (HLP) NKg.beI() : new Dix(DEVICE_HEIGHT + EXTRA));
            p.outer.BBg(expanded ? mLC.Gef : mLC.beI);
            // On top, nothing beside the content holds the panel at full height any more
            // (plug-in parameter, program and sidechain views would shrink), so the column does.
            p.outer.Gef(expanded ? (HLP) new Dix(DEVICE_HEIGHT + EXTRA) : yQC.beI());
            p.bar.eAJ();
            p.outer.eAJ();
            widget.eAJ();
        } catch (Throwable t) {
            // leave the panel as it is
        }
    }

    /**
     * The first time a device is seen expanded with its title bar on top: if its content is
     * narrower than the title bar needs (narrow devices with remote controls and modulators
     * hidden), shows its modulators, as Bitwig already does for some devices, so the device is
     * as wide as its title bar. Checked once per device, so modulators closed by hand afterwards
     * stay closed; if the device is still narrower than the bar, it is centred under it.
     */
    private static void openModulatorsIfNarrow(final e3H panel, final Panel p) {
        if (p.content == null) return;
        try {
            final sgf device = panel.frp();
            if (device == null || CHECKED.containsKey(device)) return;
            final long content = p.content.beI(mbJ.Gef, mLC.beI);
            final long bar = p.bar.beI(mbJ.Gef, mLC.beI);
            if (content <= 0L || bar <= 0L) return; // not measured yet; try at the next layout
            CHECKED.put(device, Boolean.TRUE);
            if (content >= bar) return;
            final Pv show = device.QDQ().unz(); // "Show Modulators"
            if (show != null && !show.getBoolValue()) show.setBoolValue(true);
        } catch (Throwable t) {
            System.err.println("[device-header-top] could not open modulators: " + t);
        }
    }

    // ---- the name label (dwC) ----

    public static mLC labelOrientation(final mLC orientation, final dwC label) {
        final Panel p = LABELS.get(label);
        return p != null && Boolean.TRUE.equals(p.top) ? mLC.beI : orientation;
    }

    public static void labelPaintStart(final dwC label) {
        painting = label;
    }

    public static void labelText(final ijY canvas, final double x, final double y, final String text, final SZB colour, final boolean up) {
        final dwC label = painting;
        final Panel p = label != null ? LABELS.get(label) : null;
        if (p != null && Boolean.TRUE.equals(p.top)) {
            // Bitwig passes the font's ascent as x for rotated text; horizontally it is the baseline.
            canvas.beI(0.0, x, text, colour);
        } else {
            canvas.beI(x, y, text, colour, up);
        }
    }

    // ---- the height of the device area ----

    /** Bitwig's device height, plus the title bar's. */
    public static long taller(final dwF widget, final long pixels) {
        return widget.wGt(pixels == DEVICE_HEIGHT ? DEVICE_HEIGHT + EXTRA : pixels);
    }

    /** The height of the track's own column at the start of the chain. */
    public static void chainHeaderHeight(final doV box, final HLP policy) {
        box.Gef(new Dix(DEVICE_HEIGHT + EXTRA));
    }
}
