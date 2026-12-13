"""Downloads the house furniture and textures from Poly Haven (all CC0, free for anything).

Run:  python tools/fetch_house_assets.py        (needs Pillow for shrinking textures)
Writes assets/props/<Name>/<Name>.gltf (+ .bin + textures/) and assets/textures/<name>.jpg.
Already-downloaded files are skipped. To swap a piece of furniture, change the id here
(browse https://polyhaven.com/models) and update the PROPS list in House.java.
"""
import json
import os
import sys
import urllib.request

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")
API = "https://api.polyhaven.com/files/"

MODELS = [
    # living room
    "Sofa_01", "ArmChair_01", "CoffeeTable_01", "ClassicConsole_01", "Television_01", "ceiling_fan",
    "wall_clock", "fancy_picture_frame_01", "wicker_basket_01",
    # kitchen
    "electric_stove", "painted_wooden_cabinet", "vintage_microwave", "dining_table", "dining_chair_02",
    "WoodenTable_02", "seeding_tray_01",
    # hall
    "wooden_bookshelf_worn", "vintage_grandfather_clock_01", "painted_wooden_bench", "hanging_picture_frame_02",
    # bedroom
    "GothicBed_01", "painted_wooden_nightstand", "vintage_wooden_drawer_01", "alarm_clock_01",
    # garage
    "covered_car", "steel_frame_shelves_01", "metal_tool_chest", "old_tyre", "cardboard_box_01", "propane_tank",
    "garden_gnome",
    # bakery
    "scandinavian_masonry_heater", "WoodenTable_03", "WoodenTable_01", "painted_wooden_shelves", "hamburger_buns",
    "croissant", "carrot_cake",
    # yard + mystery box
    "wooden_picnic_table", "metal_trash_can", "wooden_crate_01",
]

TEXTURES = {
    # name in game : poly haven id
    "floor_living": "laminate_floor_02",
    "floor_kitchen": "old_linoleum_flooring_01",
    "floor_hall": "old_wooden_floor_02",
    "floor_bedroom": "dirty_carpet",
    "floor_garage": "garage_floor",
    "floor_bakery": "floor_tiles_06",
    "wall_living": "beige_wall_001",
    "wall_kitchen": "long_white_tiles",
    "wall_hall": "decrepit_wallpaper",
    "wall_bedroom": "plastered_wall_04",
    "wall_garage": "concrete_block_wall",
    "wall_bakery": "painted_brick",
    "wall_outside": "exterior_wall_cladding_02",
    "ceiling": "plastered_wall_04",
    "wood_door": "dark_wood",
    "wood_planks": "brown_planks_05",
    "yard": "leafy_grass",
}


def get(url, path):
    if os.path.exists(path) and os.path.getsize(path) > 0:
        return
    os.makedirs(os.path.dirname(path), exist_ok=True)
    req = urllib.request.Request(url, headers={"User-Agent": "BigBluesRevenge-asset-fetch"})
    with urllib.request.urlopen(req, timeout=60) as r, open(path, "wb") as f:
        f.write(r.read())


def files(asset_id):
    req = urllib.request.Request(API + asset_id, headers={"User-Agent": "BigBluesRevenge-asset-fetch"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)


def shrink(path, size):
    try:
        from PIL import Image
    except ImportError:
        return
    im = Image.open(path)
    if max(im.size) <= size:
        return
    im.thumbnail((size, size))
    im.convert("RGB").save(path, quality=85)


def main():
    for m in MODELS:
        try:
            g = files(m)["gltf"]["1k"]["gltf"]
        except Exception as e:
            print("skip model", m, e)
            continue
        folder = os.path.join(ROOT, "props", m)
        get(g["url"], os.path.join(folder, m + ".gltf"))
        for rel, inc in g.get("include", {}).items():
            p = os.path.join(folder, rel)
            get(inc["url"], p)
            if p.endswith(".jpg") or p.endswith(".png"):
                shrink(p, 512)
        print("model", m)
    for name, tid in TEXTURES.items():
        try:
            url = files(tid)["Diffuse"]["1k"]["jpg"]["url"]
        except Exception as e:
            print("skip texture", tid, e)
            continue
        p = os.path.join(ROOT, "textures", name + ".jpg")
        get(url, p)
        print("texture", name, "<-", tid)
    print("done")


if __name__ == "__main__":
    sys.exit(main())
