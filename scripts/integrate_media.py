#!/usr/bin/env python3
"""
FITNESS 30 MAX — Automated Open-License Media Integration & Verification Script
Sources inspected:
  1. wger (https://wger.de) — CC-BY 4.0 / CC-BY-SA 4.0 / CC0 (MP4 videos, exercise images, anatomical muscle SVGs)
  2. Free Exercise DB (https://github.com/yuhonas/free-exercise-db) — Unlicense / Public Domain (start & finish photos)
  3. RepDB Free Tier (https://github.com/RepDB/repdb-example-nextjs) — RepDB Free Tier License v1.0 (anatomical WebPs, attribution required)

Note on paid / restricted sources:
  - MoveKit (movekit.com), ExerciseDB (exercisedb.io / oss.exercisedb.dev), Vital Animations, MuscleWiki, and RepDB Pro require paid keys/subscriptions.
  - Alejor-Dev/ejercicios-dataset is educational/non-commercial only and therefore excluded from commercial app assets.
"""

import json
import os
import re
import subprocess
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
EXERCISES_ASSETS_DIR = ASSETS_DIR / "exercises"
MUSCLES_ASSETS_DIR = ASSETS_DIR / "muscles"

EXERCISES_ASSETS_DIR.mkdir(parents=True, exist_ok=True)
MUSCLES_ASSETS_DIR.mkdir(parents=True, exist_ok=True)

HEADERS = {"User-Agent": "Fitness30MaxMediaIntegrator/1.0"}


def fetch_bytes(url: str, timeout: int = 30) -> bytes:
    req = urllib.request.Request(url, headers=HEADERS)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read()


def fetch_json(url: str):
    return json.loads(fetch_bytes(url).decode("utf-8"))


def parse_app_exercises():
    """Extract all exercises from Kotlin catalogs using exact field names."""
    exercises = []

    p1 = ROOT / "app/src/main/java/com/example/data/catalog/PushUpAndChestCatalog.kt"
    t1 = p1.read_text(encoding="utf-8")
    # Match Exercise(...) blocks
    blocks1 = re.split(r'\bExercise\(', t1)[1:]
    for blk in blocks1:
        id_m = re.search(r'id\s*=\s*"([^"]+)"', blk)
        uz_m = re.search(r'nameUz\s*=\s*"([^"]+)"', blk)
        en_m = re.search(r'nameEn\s*=\s*"([^"]+)"', blk)
        prim_m = re.search(r'primaryMuscles\s*=\s*listOf\(([^)]*)\)', blk)
        sec_m = re.search(r'secondaryMuscles\s*=\s*listOf\(([^)]*)\)', blk)
        if id_m and uz_m and en_m:
            exercises.append({
                "id": id_m.group(1),
                "nameUz": uz_m.group(1),
                "nameEn": en_m.group(1),
                "primary": re.findall(r'MuscleGroup\.([A-Z_]+)', prim_m.group(1)) if prim_m else [],
                "secondary": re.findall(r'MuscleGroup\.([A-Z_]+)', sec_m.group(1)) if sec_m else [],
            })

    p2 = ROOT / "app/src/main/java/com/example/data/catalog/UpperLowerCoreCatalog.kt"
    t2 = p2.read_text(encoding="utf-8")
    blocks2 = re.split(r'\bex\(', t2)[1:]
    for blk in blocks2:
        id_m = re.search(r'id\s*=\s*"([^"]+)"', blk)
        uz_m = re.search(r'nameUz\s*=\s*"([^"]+)"', blk)
        en_m = re.search(r'nameEn\s*=\s*"([^"]+)"', blk)
        prim_m = re.search(r'prim\s*=\s*listOf\(([^)]*)\)', blk)
        sec_m = re.search(r'sec\s*=\s*listOf\(([^)]*)\)', blk)
        if id_m and uz_m and en_m:
            exercises.append({
                "id": id_m.group(1),
                "nameUz": uz_m.group(1),
                "nameEn": en_m.group(1),
                "primary": re.findall(r'MuscleGroup\.([A-Z_]+)', prim_m.group(1)) if prim_m else [],
                "secondary": re.findall(r'MuscleGroup\.([A-Z_]+)', sec_m.group(1)) if sec_m else [],
            })

    return exercises


# Map MuscleGroup enum names to wger anatomical SVG muscle IDs
# wger muscles:
# Front: 1=Biceps, 2=Anterior deltoid, 3=Serratus, 4=Pectoralis major, 6=Rectus abdominis, 10=Quadriceps, 13=Brachialis, 14=Obliquus externus
# Back: 5=Triceps, 7=Gastrocnemius, 8=Gluteus maximus, 9=Trapezius, 11=Biceps femoris, 12=Latissimus dorsi, 15=Soleus
MUSCLE_GROUP_TO_WGER = {
    "CHEST": [4],
    "SHOULDERS": [2, 9],
    "BICEPS": [1, 13],
    "TRICEPS": [5],
    "FOREARMS": [13],
    "BACK": [12, 9],
    "LOWER_BACK": [12, 8],
    "ABS": [6, 14, 3],
    "QUADS": [10],
    "HAMSTRINGS": [11],
    "GLUTES": [8],
    "CALVES": [7, 15],
    "FULL_BODY": [4, 10, 6, 12, 8],
    "WARMUP_STRETCH": [],
}

# Verified 1-to-1 curated mapping (strictly unique per exercise — NO duplicate videos or image pairs)
# Keys are exercise IDs; values specify optional wger_video_id, freedb_id, repdb_slug, or wger_image_ex_id
EXACT_MEDIA_MAP = {
    # --- 26 Push-ups & 3 Chest ---
    "pushup_standard": {"freedb": "Pushups"},
    "pushup_wide": {"freedb": "Push-Up_Wide"},
    "pushup_close": {"freedb": "Push-Ups_-_Close_Triceps_Position"},
    "pushup_diamond": {"repdb": "diamond-push-ups"},
    "pushup_archer": {"repdb": "archer-push-ups"},
    "pushup_one_arm": {"freedb": "Single-Arm_Push-Up"},
    "pushup_knee": {"repdb": "knee-push-ups"},
    "pushup_wall": {"repdb": "wall-push-ups"},
    "pushup_incline": {"freedb": "Incline_Push-Up"},
    "pushup_decline": {"freedb": "Decline_Push-Up"},
    "pushup_pike": {"repdb": "pike-push-ups"},
    "pushup_hindu": {"wger_img": 1080},
    "pushup_pseudo_planche": {"repdb": "pseudo-planche-push-ups"},
    "pushup_spiderman": {"repdb": "spiderman-push-up"},
    "pushup_staggered": {"freedb": "Pushups_Close_and_Wide_Hand_Positions"},
    "pushup_t": {"freedb": "Push_Up_to_Side_Plank"},
    "pushup_clap": {"repdb": "clap-push-ups"},
    "pushup_explosive": {"freedb": "Plyo_Push-up"},
    "pushup_band": {"repdb": "banded-push-up"},
    "pushup_weight_shift": {"repdb": "planche-lean-floor"},
    "band_chest_press": {"freedb": "Bench_Press_-_With_Bands"},
    "band_chest_fly": {"freedb": "Cross_Over_-_With_Bands"},
    "floor_dip_chest": {"wger_video": 194, "freedb": "Dips_-_Chest_Version"},

    # --- Shoulders ---
    "band_shoulder_press": {"freedb": "Shoulder_Press_-_With_Bands"},
    "band_lateral_raise": {"freedb": "Lateral_Raise_-_With_Bands"},
    "band_pull_apart": {"freedb": "Band_Pull_Apart"},
    "band_upright_row": {"freedb": "Upright_Row_-_With_Bands"},
    "band_face_pull": {"wger_img": 1732},
    "wall_handstand_hold": {"repdb": "handstand-hold"},

    # --- Biceps & Triceps & Forearms ---
    "band_biceps_curl": {"repdb": "banded-standing-curl"},
    "band_triceps_extension": {"freedb": "Speed_Band_Overhead_Triceps"},
    "bench_dips": {"freedb": "Bench_Dips"},
    "bodyweight_triceps_ext": {"freedb": "Body_Tricep_Press"},
    "plank_shoulder_taps_forearm": {"wger_img": 1091},
    "finger_pushup_prep": {"wger_img": 1217},

    # --- Back & Lower Back ---
    "band_bent_over_row": {"repdb": "banded-standing-row"},
    "superman_hold": {"freedb": "Superman"},
    "bird_dog": {"repdb": "bird-dog"},
    "band_good_morning": {"freedb": "Band_Good_Morning"},

    # --- Abs / Core ---
    "plank": {"freedb": "Plank"},
    "reverse_crunch": {"freedb": "Reverse_Crunch"},
    "crunch": {"freedb": "Crunches"},
    "bicycle_crunch": {"repdb": "bicycle-crunch"},
    "leg_raises": {"freedb": "Flat_Bench_Lying_Leg_Raise"},
    "dead_bug": {"freedb": "Dead_Bug"},
    "mountain_climbers": {"freedb": "Mountain_Climbers"},
    "side_plank": {"freedb": "Side_Bridge"},
    "russian_twist": {"freedb": "Russian_Twist"},
    "hollow_body_hold": {"repdb": "hollow-body-hold"},
    "band_pallof_press": {"repdb": "banded-pallof-press"},

    # --- Quads, Hamstrings, Glutes, Calves ---
    "bodyweight_squat": {"freedb": "Bodyweight_Squat"},
    "band_squat": {"freedb": "Squats_-_With_Bands"},
    "reverse_lunge": {"repdb": "bodyweight-reverse-lunge"},
    "bulgarian_split_squat": {"repdb": "bulgarian-split-squat"},
    "wall_sit": {"repdb": "wall-sit"},
    "jump_squat": {"freedb": "Freehand_Jump_Squat"},
    "cossack_squat": {"repdb": "cossack-squat"},
    "band_romanian_deadlift": {"repdb": "banded-romanian-deadlift"},
    "glute_bridge": {"freedb": "Butt_Lift_Bridge"},
    "band_glute_bridge": {"freedb": "Hip_Lift_with_Band"},
    "single_leg_glute_bridge": {"freedb": "Single_Leg_Glute_Bridge"},
    "band_lateral_walk": {"freedb": "Monster_Walk"},
    "single_leg_rdl_bw": {"repdb": "single-leg-romanian-deadlift"},
    "band_hamstring_curl": {"freedb": "Seated_Band_Hamstring_Curl"},
    "donkey_kicks": {"freedb": "Glute_Kickback"},
    "calf_raise_bw": {"wger_video": 622, "repdb": "bodyweight-calf-raise"},
    "band_calf_raise": {"freedb": "Calf_Raises_-_With_Bands"},
    "single_leg_calf_raise": {"repdb": "single-leg-calf-raise"},

    # --- Full body & Warmup / Stretch ---
    "burpee_no_pushup": {"repdb": "burpees"},
    "jumping_jacks": {"repdb": "jumping-jacks"},
    "bear_crawl": {"repdb": "bear-crawl"},
    "brisk_walk": {"repdb": "walking"},
    "high_knees": {"repdb": "high-knees"},
    "warmup_arm_circles": {"freedb": "Arm_Circles"},
    "warmup_scapular_pushups": {"wger_img": 2681},
    "warmup_cat_cow": {"freedb": "Cat_Stretch"},
    "warmup_hip_openers": {"freedb": "Worlds_Greatest_Stretch"},
    "warmup_wrist_prep": {"repdb": "kneeling-wrist-stretch"},
    "stretch_cobra": {"repdb": "cobra-stretch"},
    "stretch_child_pose": {"freedb": "Childs_Pose"},
    "stretch_chest_wall": {"freedb": "Chest_And_Front_Of_Shoulder_Stretch"},
    "stretch_hamstring_hinge": {"freedb": "Hamstring_Stretch"},
}


def download_and_convert_webp(url: str, dest_webp: Path) -> bool:
    tmp = dest_webp.with_suffix(".tmp_src")
    try:
        data = fetch_bytes(url, timeout=25)
        if len(data) < 500:
            return False
        tmp.write_bytes(data)
        if url.lower().endswith(".webp") and len(data) < 250000:
            tmp.replace(dest_webp)
            return True
        res = subprocess.run(
            ["convert", str(tmp), "-resize", "720x720>", "-quality", "82", str(dest_webp)],
            capture_output=True,
            text=True,
        )
        tmp.unlink(missing_ok=True)
        return res.returncode == 0 and dest_webp.exists() and dest_webp.stat().st_size > 400
    except Exception:
        tmp.unlink(missing_ok=True)
        return False


def download_and_transcode_mp4(url: str, dest_mp4: Path) -> bool:
    tmp = dest_mp4.with_suffix(".tmp.mp4")
    try:
        data = fetch_bytes(url, timeout=60)
        if len(data) < 5000:
            return False
        tmp.write_bytes(data)
        res = subprocess.run(
            [
                "ffmpeg", "-y", "-i", str(tmp),
                "-vf", "scale=-2:720",
                "-c:v", "libx264", "-preset", "fast", "-crf", "28",
                "-pix_fmt", "yuv420p", "-an", "-movflags", "+faststart",
                str(dest_mp4),
            ],
            capture_output=True,
            text=True,
        )
        tmp.unlink(missing_ok=True)
        return res.returncode == 0 and dest_mp4.exists() and dest_mp4.stat().st_size > 5000
    except Exception:
        tmp.unlink(missing_ok=True)
        return False


def sync_wger_muscle_svgs():
    print("Downloading wger anatomical muscle SVGs...")
    for name, url in [
        ("muscular_system_front.svg", "https://wger.de/static/images/muscles/muscular_system_front.svg"),
        ("muscular_system_back.svg", "https://wger.de/static/images/muscles/muscular_system_back.svg"),
    ]:
        dest = MUSCLES_ASSETS_DIR / name
        if not dest.exists():
            svg = fetch_bytes(url).decode("utf-8", "ignore")
            # Normalize viewBox for crisp Compose scaling
            if "viewBox=" not in svg:
                h = "369.03" if "back" in name else "369"
                svg = svg.replace("<svg", f'<svg viewBox="0 0 200 {h}"', 1)
            dest.write_text(svg, encoding="utf-8")

    muscles = fetch_json("https://wger.de/api/v2/muscle/?limit=50")["results"]
    front_ids = set()
    back_ids = set()
    for m in muscles:
        mid = m["id"]
        if m["is_front"]:
            front_ids.add(mid)
        else:
            back_ids.add(mid)
        dest = MUSCLES_ASSETS_DIR / f"muscle_{mid}.svg"
        if not dest.exists():
            svg = fetch_bytes(m["image_url_main"]).decode("utf-8", "ignore")
            h = "369.03" if not m["is_front"] else "369"
            if "viewBox=" not in svg:
                svg = svg.replace("<svg", f'<svg viewBox="0 0 200 {h}"', 1)
            svg = re.sub(r'height="362"', 'height="369"', svg)
            dest.write_text(svg, encoding="utf-8")
    return front_ids, back_ids


def main():
    exercises = parse_app_exercises()
    print(f"Found {len(exercises)} exercises in Kotlin catalog.")

    # Verify zero duplicate media targets in EXACT_MEDIA_MAP
    used_freedb, used_repdb, used_wger_vid, used_wger_img = set(), set(), set(), set()
    for eid, spec in EXACT_MEDIA_MAP.items():
        if "freedb" in spec:
            assert spec["freedb"] not in used_freedb, f"Duplicate freedb: {spec['freedb']}"
            used_freedb.add(spec["freedb"])
        if "repdb" in spec:
            assert spec["repdb"] not in used_repdb, f"Duplicate repdb: {spec['repdb']}"
            used_repdb.add(spec["repdb"])
        if "wger_video" in spec:
            assert spec["wger_video"] not in used_wger_vid, f"Duplicate wger_video: {spec['wger_video']}"
            used_wger_vid.add(spec["wger_video"])
        if "wger_img" in spec:
            assert spec["wger_img"] not in used_wger_img, f"Duplicate wger_img: {spec['wger_img']}"
            used_wger_img.add(spec["wger_img"])

    front_muscle_ids, back_muscle_ids = sync_wger_muscle_svgs()

    # Fetch remote indexes
    print("Fetching FreeExerciseDB, RepDB tree, and wger API indexes...")
    freedb_list = fetch_json("https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/dist/exercises.json")
    freedb_by_id = {e["id"]: e for e in freedb_list}

    repdb_tree = fetch_json("https://api.github.com/repos/RepDB/repdb-example-nextjs/git/trees/main?recursive=1")["tree"]
    repdb_flat_files = {t["path"].split("/")[-1] for t in repdb_tree if t["path"].startswith("public/images/flat/")}

    wger_videos = fetch_json("https://wger.de/api/v2/video/?limit=200")["results"]
    wger_vid_by_ex = {}
    for v in wger_videos:
        wger_vid_by_ex.setdefault(v["exercise"], []).append(v)

    wger_imgs = fetch_json("https://wger.de/api/v2/exerciseimage/?limit=500")["results"]
    wger_img_by_ex = {}
    for im in wger_imgs:
        wger_img_by_ex.setdefault(im["exercise"], []).append(im)

    catalog_entries = []
    source_counts = {"wger": 0, "Free Exercise DB": 0, "RepDB Free Tier": 0, "Anatomical Only": 0}
    video_count = 0
    photo_pair_count = 0
    single_photo_count = 0
    missing_animation = []

    for idx, ex in enumerate(exercises, start=1):
        eid = ex["id"]
        slug = eid.replace("_", "-")
        ex_dir = EXERCISES_ASSETS_DIR / slug
        ex_dir.mkdir(parents=True, exist_ok=True)

        spec = EXACT_MEDIA_MAP.get(eid, {})
        anim_asset = None
        start_asset = None
        finish_asset = None
        sources = []
        licenses = []
        attributions = []

        # 1. wger MP4 video (720p H.264)
        if "wger_video" in spec:
            wid = spec["wger_video"]
            vlist = wger_vid_by_ex.get(wid, [])
            if vlist:
                vmeta = vlist[0]
                dest_mp4 = ex_dir / "animation.mp4"
                if dest_mp4.exists() or download_and_transcode_mp4(vmeta["video"], dest_mp4):
                    anim_asset = f"exercises/{slug}/animation.mp4"
                    video_count += 1
                    sources.append("wger")
                    licenses.append("CC-BY-SA 4.0")
                    author = vmeta.get("license_author") or "wger community"
                    attributions.append(f"Video: {author} via wger.de (CC-BY-SA 4.0)")

        # 2. Free Exercise DB start/finish photos (Unlicense / Public Domain)
        if "freedb" in spec and spec["freedb"] in freedb_by_id:
            fdb = freedb_by_id[spec["freedb"]]
            imgs = fdb.get("images", [])
            base_raw = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"
            if len(imgs) >= 1:
                dest_s = ex_dir / "start.webp"
                if dest_s.exists() or download_and_convert_webp(base_raw + imgs[0], dest_s):
                    start_asset = f"exercises/{slug}/start.webp"
            if len(imgs) >= 2:
                dest_f = ex_dir / "finish.webp"
                if dest_f.exists() or download_and_convert_webp(base_raw + imgs[1], dest_f):
                    finish_asset = f"exercises/{slug}/finish.webp"
            if start_asset:
                sources.append("Free Exercise DB")
                licenses.append("Unlicense (Public Domain)")
                attributions.append("Photos: Free Exercise DB (Unlicense)")

        # 3. RepDB Free Tier anatomical WebP illustrations
        if not start_asset and "repdb" in spec:
            rslug = spec["repdb"]
            base_repdb = "https://raw.githubusercontent.com/RepDB/repdb-example-nextjs/main/public/images/flat/"
            s_fn = f"{rslug}-start.webp"
            p_fn = f"{rslug}-peak.webp"
            m_fn = f"{rslug}-main.webp"
            if s_fn in repdb_flat_files:
                dest_s = ex_dir / "start.webp"
                if dest_s.exists() or download_and_convert_webp(base_repdb + s_fn, dest_s):
                    start_asset = f"exercises/{slug}/start.webp"
            elif m_fn in repdb_flat_files:
                dest_s = ex_dir / "start.webp"
                if dest_s.exists() or download_and_convert_webp(base_repdb + m_fn, dest_s):
                    start_asset = f"exercises/{slug}/start.webp"
            if p_fn in repdb_flat_files:
                dest_f = ex_dir / "finish.webp"
                if dest_f.exists() or download_and_convert_webp(base_repdb + p_fn, dest_f):
                    finish_asset = f"exercises/{slug}/finish.webp"
            if start_asset:
                sources.append("RepDB Free Tier")
                licenses.append("RepDB Free Tier License v1.0")
                attributions.append("Exercise data by RepDB (repdb.co)")

        # 4. wger Exercise Images (CC-BY-SA / CC0)
        if not start_asset and "wger_img" in spec:
            wid = spec["wger_img"]
            ilist = wger_img_by_ex.get(wid, [])
            if len(ilist) >= 1:
                dest_s = ex_dir / "start.webp"
                if dest_s.exists() or download_and_convert_webp(ilist[0]["image"], dest_s):
                    start_asset = f"exercises/{slug}/start.webp"
            if len(ilist) >= 2:
                dest_f = ex_dir / "finish.webp"
                if dest_f.exists() or download_and_convert_webp(ilist[1]["image"], dest_f):
                    finish_asset = f"exercises/{slug}/finish.webp"
            if start_asset:
                sources.append("wger")
                licenses.append("CC-BY-SA 4.0")
                author = ilist[0].get("license_author") or "wger community"
                attributions.append(f"Image: {author} via wger.de")

        if start_asset and finish_asset:
            photo_pair_count += 1
        elif start_asset:
            single_photo_count += 1

        if not anim_asset:
            missing_animation.append(eid)

        if not sources:
            sources.append("wger Anatomy SVG")
            licenses.append("CC-BY-SA 4.0")
            attributions.append("Anatomical muscles: wger.de (CC-BY-SA 4.0)")
            source_counts["Anatomical Only"] += 1
        else:
            for s in set(sources):
                source_counts[s] = source_counts.get(s, 0) + 1

        prim_wger = sorted({
            mid for mg in ex["primary"] for mid in MUSCLE_GROUP_TO_WGER.get(mg, [])
        })
        sec_wger = sorted({
            mid for mg in ex["secondary"] for mid in MUSCLE_GROUP_TO_WGER.get(mg, [])
        } - set(prim_wger))

        # Verify files exist on disk
        verified = all((ASSETS_DIR / p).exists() and (ASSETS_DIR / p).stat().st_size > 0
                       for p in [anim_asset, start_asset, finish_asset] if p)

        catalog_entries.append({
            "numericId": idx,
            "id": eid,
            "slug": slug,
            "nameUz": ex["nameUz"],
            "nameEn": ex["nameEn"],
            "animationAsset": anim_asset,
            "startImageAsset": start_asset,
            "finishImageAsset": finish_asset,
            "musclesFrontBase": "muscles/muscular_system_front.svg",
            "musclesBackBase": "muscles/muscular_system_back.svg",
            "primaryMuscleIds": prim_wger,
            "secondaryMuscleIds": sec_wger,
            "primaryMuscles": ex["primary"],
            "secondaryMuscles": ex["secondary"],
            "sources": sorted(set(sources)),
            "licenses": sorted(set(licenses)),
            "attributions": sorted(set(attributions)),
            "verified": verified,
        })

    (EXERCISES_ASSETS_DIR / "media_catalog.json").write_text(
        json.dumps(catalog_entries, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    total_files = sum(1 for p in ASSETS_DIR.rglob("*") if p.is_file())
    total_bytes = sum(p.stat().st_size for p in ASSETS_DIR.rglob("*") if p.is_file())
    report = {
        "totalExercises": len(catalog_entries),
        "exercisesWithVideoAnimation": video_count,
        "exercisesWithStartAndFinishPhotos": photo_pair_count,
        "exercisesWithSinglePhoto": single_photo_count,
        "exercisesWithAnatomicalMuscleSvg": len(catalog_entries),
        "sourceCounts": source_counts,
        "totalLocalAssetFiles": total_files,
        "totalAssetsSizeMB": round(total_bytes / (1024 * 1024), 2),
        "exercisesWithoutVideoAnimationCount": len(missing_animation),
        "exercisesWithoutVideoAnimation": missing_animation,
        "paidOrRestrictedSources": {
            "MoveKit": "Paid commercial dataset",
            "ExerciseDB": "API key / commercial license required for production",
            "Vital Animations": "Paid 3D pack (HTTP 503)",
            "MuscleWiki": "RapidAPI commercial key required (HTTP 403)",
            "RepDB Pro": "Paid tier for 1024px animated loops; Free Tier WebPs integrated with attribution",
            "Alejor-Dev/ejercicios-dataset": "Educational/non-commercial only (excluded)",
        },
    }
    (ROOT / "scripts" / "media_report.json").write_text(
        json.dumps(report, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
