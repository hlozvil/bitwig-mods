"""Build Sync Scope: a tempo-synced waveform display that passes audio through.

The plot is split into TILES drawings. Each drawing is fed by its own Nitro
core (three four-lane outputs per core is the host limit), and each core
tracks only the columns of its tile. A separate pass-through core feeds the
device output, so the audio is never altered.
"""

from __future__ import annotations

import argparse
import copy
import hashlib
import json
from pathlib import Path
import sys
import zlib
from uuid import NAMESPACE_URL, uuid5

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from devices.common import document_graph as graph, panel_helpers as panel, source_shell
from devices.common.hybrid_controls import (ChoiceSpec, DecimalSpec, compiled_ports, configure_choice,
                                            configure_decimal, make_port)
from devices.common.standard_output import manifest_output, staged
from devices.normalizer import current_format as current
from scripts import compiler_profiles, project_contracts

NAME = "Sync Scope"
UUID = str(uuid5(NAMESPACE_URL, "https://github.com/hlozvil/bitwig-mods/devices/sync-scope"))
DESCRIPTION = "Tempo-synced waveform scope. Shows 1, 1/2 or 1/4 note per sweep. Audio passes through unchanged."
TAGS = "scope oscilloscope waveform display sync analysis"
REVISION = 2

TILES = 24
OWNED = 14                     # columns owned by each tile
SLOTS = OWNED + 2              # plus one neighbour column on each side
WORDS = 11                     # three 8-bit levels per word, low and high per slot
COLUMNS = TILES * OWNED
TILE_WIDTH = 8
PLOT_X, PLOT_Y, PLOT_HEIGHT = 2, 2, 41
FRAME_X, FRAME_Y = 1, 1
WIDTH, HEIGHT = PLOT_X + TILES * TILE_WIDTH + 2, 53
FRAME_WIDTH, FRAME_HEIGHT = WIDTH - 2, HEIGHT - 2
CONTROLS_Y = 45

SYNC = ChoiceSpec("Sync", "SYNC", ("1", "1/2", "1/4"), 0)
GAIN = DecimalSpec("Gain", "GAIN", -24.0, 24.0, 0.0, 2)
FREEZE = ("Freeze", "FREEZE")
TRANSPORT_OUTPUTS = (0, 1, 2)  # playing, beat time, beats per frame
TILE_INPUTS = ["in", "transport_playing", "beat_time", "beats_per_frame", "division", "gain_db", "freeze"]

v, obj, field = panel.value, panel.obj, panel.field


def unpack(binary: bytes, profile: dict) -> bytes:
    """Port descriptors are read from the AST; 6.1.7 stores it raw-DEFLATE compressed."""
    if profile.get("astCompression") != "raw-deflate":
        return binary
    inflater = zlib.decompressobj(-zlib.MAX_WBITS)
    return inflater.decompress(binary) + inflater.flush()


def generated_nitro() -> dict[str, str]:
    """Scalar per-column state (no arrays, so no recall contract) and its accessors."""
    assert 2 * SLOTS <= 3 * WORDS
    state = [f"   f32 lo{s} = 0;\n   f32 hi{s} = 0;" for s in range(SLOTS)]
    state += [f"   i32 w{w} = 0;" for w in range(WORDS)]
    state += [f"   f32<4> held_{lane} = 0;" for lane in ("low", "mid", "high")]
    clear = [f"      lo{s} = 0;\n      hi{s} = 0;" for s in range(SLOTS)]
    update = []
    for s in range(SLOTS):
        keyword = "if" if s == 0 else "else if"
        update.append(
            f"      {keyword} (slot == {s})\n      {{\n"
            f"         lo{s} = fresh ? sample : fmin(lo{s}, sample);\n"
            f"         hi{s} = fresh ? sample : fmax(hi{s}, sample);\n      }}")
    pack = []
    for s in range(SLOTS):
        pack.append(f"         i32 c{2 * s} = levelCode(lo{s} * gain);")
        pack.append(f"         i32 c{2 * s + 1} = levelCode(hi{s} * gain);")
    codes = [f"c{v}" for v in range(2 * SLOTS)] + ["0"] * (3 * WORDS - 2 * SLOTS)
    for w in range(WORDS):
        a, b, c = codes[3 * w:3 * w + 3]
        pack.append(f"         w{w} = {a} + 256 * {b} + 65536 * {c};")
    return {"@STATE@": "\n".join(state), "@CLEAR@": "\n".join(clear),
            "@UPDATE@": "\n".join(update), "@PACK@": "\n".join(pack)}


def render(template: str, tile: int) -> str:
    replacements = {"@TILE@": tile, "@TILES@": TILES, "@OWNED@": OWNED, "@SLOTS@": SLOTS,
                    "@COLUMNS@": COLUMNS, "@FIRST@": tile * OWNED, "@LAST@": tile * OWNED + OWNED - 1,
                    **generated_nitro()}
    for key, data in replacements.items():
        template = template.replace(key, str(data))
    return template


def build_document(thru_binary: bytes, tile_binaries: list[bytes], shaders: list[str], profile: dict) -> dict:
    document = source_shell.audio_effect()
    body = document["body"]
    old_objects = list(graph.iter_owned_objects(body))
    old_ids = {id(item): index for index, item in enumerate(old_objects, 1)}

    def object_of(class_id):
        return next(item for item in old_objects if item["class_id"] == class_id)

    device_panel, grid = object_of(1680), object_of(1681)
    core_template, drawing_template, surface_template = object_of(1721), object_of(5512), object_of(5517)
    choice_template, label_template, popup_template = object_of(180), object_of(1683), object_of(1714)
    input_atom, compensation = object_of(2000), object_of(1371)
    bindings = []

    def bind(item, key, target):
        field(item, key, 0, "ObjectRef")
        bindings.append((item["fields"][key], target))

    def wire(target, output=0):
        connection = panel.connection(None, output)
        bind(connection["Object"], "source_component#248", target)
        return connection

    def configure_core(core, binary, expected_inputs, expected_outputs):
        name, ports = compiled_ports(unpack(binary, profile), native_note_abi=True)
        assert [port["name#8557"] for port in ports[True]] == expected_inputs, (name, ports[True])
        assert [(port["name#8557"], port["channel_count#8559"]) for port in ports[False]] == expected_outputs
        for direction, key in ((True, "nitro_inputs#15756"), (False, "nitro_outputs#15757")):
            field(core, key, [
                make_port(source_shell.nitro_port(kind=port["kind#8561"], channels=port["channel_count#8559"],
                                                 output=not direction), port)
                for port in ports[direction]
            ])
        field(core, "code_storage#10421", list(b"\0" + binary))
        field(core, "is_code_storage_binary_ast#14616", True, "Bool")
        field(core, "use_code_path#11360", False, "Bool")
        field(core, "code_path#11357", "", "String")

    transport = obj(1839, "transport_component", {
        "settings#6194": v("Object", current.component_settings()),
        "use_double_precision_beattime#10070": v("Bool", True),
    })
    sync = configure_choice(choice_template, SYNC)
    gain = configure_decimal(object_of(289), GAIN)
    freeze = obj(87, "boolean_value_atom", {
        "settings#6194": v("Object", current.component_settings()),
        "channel_count#607": v("Byte", 0),
        "oversampling#608": v("Byte", 0),
        "preset_identifier#701": v("String", FREEZE[1]),
        "name#374": v("String", FREEZE[0]),
        "short_name#821": v("String", FREEZE[0]),
        "modulations_to_ignore#3826": v("String", ""),
        "value_type#702": v("Object", obj(198, "boolean_value_type", {
            "icon_name#4755": v("String", ""),
            "default_value#6957": v("Bool", False),
        })),
        "allow_automation#7489": v("Bool", True),
        "allow_modulation#7490": v("Bool", False),
        "value#210": v("Bool", False),
    })

    thru = copy.deepcopy(core_template)
    configure_core(thru, thru_binary, ["in"], [("out", 2)])
    panel.connections(thru, [wire(compensation)])

    # Dark frame behind the plot and the native controls (no inputs).
    frame_shader = (HERE / "frame.sksl").read_text(encoding="utf-8")
    frame_drawing = copy.deepcopy(drawing_template)
    field(frame_drawing, "#16316", frame_shader)
    field(frame_drawing, "preset_identifier#701",
          "SYNC_SCOPE_FRAME_" + hashlib.sha256(frame_shader.encode("utf-8")).hexdigest()[:12].upper())
    field(frame_drawing, "prevent_parent_from_sleeping#11002", False, "Bool")
    panel.connections(frame_drawing, [panel.connection() for _ in range(9)])
    frame_surface = copy.deepcopy(surface_template)
    panel.layout(frame_surface, FRAME_X, FRAME_Y, FRAME_WIDTH, FRAME_HEIGHT)
    bind(frame_surface, "data_model#6220", frame_drawing)
    items, tiles, drawings = [frame_surface], [], [frame_drawing]
    for tile, (binary, shader) in enumerate(zip(tile_binaries, shaders, strict=True)):
        core = copy.deepcopy(core_template)
        configure_core(core, binary, TILE_INPUTS, [("lanes_low", 4), ("lanes_mid", 4), ("lanes_high", 4)])
        panel.connections(core, [wire(compensation), *(wire(transport, output) for output in TRANSPORT_OUTPUTS),
                                 wire(sync), wire(gain), wire(freeze)])
        drawing = copy.deepcopy(drawing_template)
        field(drawing, "#16316", shader)
        digest = hashlib.sha256(shader.encode("utf-8")).hexdigest()[:12].upper()
        field(drawing, "preset_identifier#701", f"SYNC_SCOPE_TILE_{tile:02d}_{digest}")
        field(drawing, "prevent_parent_from_sleeping#11002", False, "Bool")
        panel.connections(drawing, [wire(core, 0), wire(core, 1), wire(core, 2)] +
                          [panel.connection() for _ in range(6)])
        surface = copy.deepcopy(surface_template)
        panel.layout(surface, PLOT_X + tile * TILE_WIDTH, PLOT_Y, TILE_WIDTH, PLOT_HEIGHT)
        bind(surface, "data_model#6220", drawing)
        tiles.append(core)
        drawings.append(drawing)
        items.append(surface)

    def label(text, x, width, alignment=0):
        item = copy.deepcopy(label_template)
        panel.layout(item, x, CONTROLS_Y, width, 4)
        field(item, "text#6219", text)
        field(item, "horizontal_alignment#6400", alignment)
        field(item, "vertical_alignment#6401", 1, "Byte")
        items.append(item)

    label("Sync", PLOT_X + 1, 8)
    chooser = copy.deepcopy(popup_template)
    panel.layout(chooser, PLOT_X + 9, CONTROLS_Y, 13, 4)
    field(chooser, "style#6266", 0)
    field(chooser, "tooltip_text#6867", "Sweep length: 1 = whole note, 1/2 = half note, 1/4 = quarter note")
    bind(chooser, "data_model#6220", sync)
    items.append(chooser)

    label("Gain", PLOT_X + 30, 8)
    gain_field = current.number_item(0, panel.grid_layout(PLOT_X + 37, CONTROLS_Y, 10, 4))
    field(gain_field, "is_enabled#6310", True)
    field(gain_field, "tooltip_text#6867", "Display gain in dB (height of the waveform). Audio is not changed.")
    bind(gain_field, "data_model#6220", gain)
    items.append(gain_field)
    label("dB", PLOT_X + 48, 5)

    freeze_button = obj(1702, "toggle_button_panel_item", {
        "layout_settings#6226": v("Object", panel.grid_layout(PLOT_X + TILES * TILE_WIDTH - 18, CONTROLS_Y, 18, 4)),
        "is_visible#6309": v("Bool", True), "is_enabled#6310": v("Bool", True),
        "tooltip_text#6867": v("String", "Freeze the display"),
        "data_model#6220": v("ObjectRef", 0),
        "title#6241": v("String", "Freeze"), "icon_name#6239": v("String", ""),
        "style#6240": v("Byte", 3), "label_style#6267": v("Byte", 0),
        "invert_value#6552": v("Bool", False), "is_selected#6719": v("Bool", False),
    })
    bind(freeze_button, "data_model#6220", freeze)
    items.append(freeze_button)

    field(grid, "items#6221", [{"Object": item} for item in items])
    field(device_panel, "width#6232", WIDTH)
    field(device_panel, "height#6233", HEIGHT)
    field(device_panel, "expressions#6277", [], "ObjectList")

    output = body["fields"]["proxy_out_ports#178"]["value"][0]["Object"]
    panel.connections(output, [wire(thru)])
    children = [input_atom, compensation, transport, sync, gain, freeze, thru, *tiles, *drawings]
    field(body, "child_components#173", [{"Object": item} for item in children])
    for key, data in (("device_UUID#385", UUID), ("device_name#386", NAME), ("creator#387", "hlozvil"),
                      ("description#2057", DESCRIPTION), ("category#390", "Analysis"),
                      ("keywords#389", TAGS)):
        field(body, key, data, "String")
    field(body, "device_revision#13647", REVISION, "Byte")
    meta = document["metadata"]["fields"]
    for key, data in (("device_name", NAME), ("preset_name", NAME), ("device_id", UUID),
                      ("device_uuid", UUID), ("device_description", DESCRIPTION),
                      ("creator", "hlozvil"), ("device_creator", "hlozvil"),
                      ("device_category", "Analysis"), ("tags", TAGS), ("revision_no", REVISION),
                      ("revision_id", hashlib.sha1(f"{UUID}:{REVISION}".encode("ascii")).hexdigest())):
        if key in meta:
            meta[key]["value"] = data

    objects = list(graph.iter_owned_objects(body))
    ids = {id(item): index for index, item in enumerate(objects, 1)}
    inherited = {old_ids[id(item)]: ids[id(item)] for item in objects if id(item) in old_ids}
    for item in objects:
        graph.update_direct_refs(item, lambda reference: inherited.get(reference, reference))
    for reference, target in bindings:
        reference["value"] = ids[id(target)]
    assert all(1 <= ref <= len(objects) for item in objects for ref in graph.direct_refs(item))
    return document


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--compiler-inputs", type=Path, required=True)
    parser.add_argument("--project-file", type=Path)
    parser.add_argument("--output", type=Path)
    parser.add_argument("--keep", type=Path, help="also write generated sources and the JSON projection here")
    args = parser.parse_args()

    inputs, profile = compiler_profiles.validate_inputs(args.compiler_inputs)
    project = (project_contracts.load(args.project_file) if args.project_file
               else project_contracts.load_for(HERE, profile["platform"]))
    compiler_profiles.require_target(profile, project["target"])
    codec, _ = compiler_profiles.document_parser(inputs, profile)
    artifact = (args.output or manifest_output(HERE, args.compiler_inputs)).resolve()
    tile_source = (HERE / "scope_tile.nitro.in").read_text(encoding="utf-8")
    shader_source = (HERE / "panel.sksl.in").read_text(encoding="utf-8")
    with staged(artifact) as staging:
        work = Path(args.keep) if args.keep else Path(staging)
        work.mkdir(parents=True, exist_ok=True)
        thru_ast = work / "passthrough.nitrobin"
        compiler_profiles.compile_source(HERE / "passthrough.nitro", thru_ast, args.compiler_inputs)
        binaries, shaders = [], []
        for tile in range(TILES):
            source = work / f"scope_tile_{tile:02d}.nitro"
            source.write_text(render(tile_source, tile), encoding="utf-8")
            ast = work / f"scope_tile_{tile:02d}.nitrobin"
            compiler_profiles.compile_source(source, ast, args.compiler_inputs)
            binaries.append(ast.read_bytes())
            shader = render(shader_source, tile)
            (work / f"panel_{tile:02d}.sksl").write_text(shader, encoding="utf-8")
            shaders.append(shader)
        document = build_document(thru_ast.read_bytes(), binaries, shaders, profile)
        projection = work / "sync-scope.json"
        projection.write_text(json.dumps(document, ensure_ascii=False), encoding="utf-8")
        graph.run([str(codec), "from-json", str(projection), str(artifact)])
        graph.run([str(codec), "roundtrip", str(artifact)])
    print(json.dumps({"artifact": str(artifact), "sha256": graph.digest_file(artifact)}))


if __name__ == "__main__":
    main()
