#!/usr/bin/env python3
"""
Zero-token structural scanner & citation verifier for Bix42 (base_src/) and K-Bill.
Uses only Python standard library. Never modifies base_src/.

Examples:
  python scripts/scan_bix42.py
  python scripts/scan_bix42.py --verify-roadmap
  python scripts/scan_bix42.py --layout bottom_sheet_filter
  python scripts/scan_bix42.py --search "customer"
  python scripts/scan_bix42.py --json out/scan
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

ANDROID_NS = "{http://schemas.android.com/apk/res/android}"
APP_NS = "{http://schemas.android.com/apk/res-auto}"

INTERACTIVE_WIDGETS = {
    "EditText",
    "TextInputEditText",
    "AppCompatEditText",
    "Spinner",
    "AppCompatSpinner",
    "AutoCompleteTextView",
    "CheckBox",
    "AppCompatCheckBox",
    "RadioButton",
    "AppCompatRadioButton",
    "RadioGroup",
    "Switch",
    "SwitchCompat",
    "MaterialSwitch",
    "Button",
    "AppCompatButton",
    "MaterialButton",
    "FloatingActionButton",
    "RecyclerView",
    "BottomNavigationView",
    "TabLayout",
    "SearchView",
}


def strip_ns(tag: str) -> str:
    return tag.split("}", 1)[-1].split(".")[-1]


def clean_id(val: str | None) -> str | None:
    if not val:
        return None
    return val.split("/", 1)[-1]


def scan_layouts(base_src: Path) -> dict:
    layout_dir = base_src / "res" / "layout"
    layouts = {}
    if not layout_dir.is_dir():
        return layouts

    for xml_path in sorted(layout_dir.glob("*.xml")):
        try:
            root = ET.parse(xml_path).getroot()
        except ET.ParseError as exc:
            layouts[xml_path.stem] = {"error": str(exc), "includes": [], "widgets": []}
            continue

        includes: list[str] = []
        widgets: list[dict] = []

        for elem in root.iter():
            short_tag = strip_ns(elem.tag)
            if short_tag == "include":
                inc = elem.attrib.get("layout") or elem.attrib.get(f"{ANDROID_NS}layout")
                if inc:
                    includes.append(inc.split("/", 1)[-1])
                continue

            if short_tag in INTERACTIVE_WIDGETS:
                wid = clean_id(elem.attrib.get(f"{ANDROID_NS}id"))
                hint = elem.attrib.get(f"{ANDROID_NS}hint")
                text = elem.attrib.get(f"{ANDROID_NS}text")
                vis = elem.attrib.get(f"{ANDROID_NS}visibility")
                if wid or hint or text:
                    entry = {"type": short_tag}
                    if wid:
                        entry["id"] = wid
                    if hint:
                        entry["hint"] = hint
                    if text:
                        entry["text"] = text
                    if vis:
                        entry["visibility"] = vis
                    widgets.append(entry)

        layouts[xml_path.stem] = {
            "file": str(xml_path.relative_to(base_src.parent)).replace("\\", "/"),
            "includes": sorted(set(includes)),
            "widgets": widgets,
        }
    return layouts


def scan_menus(base_src: Path) -> dict:
    menu_dir = base_src / "res" / "menu"
    menus = {}
    if not menu_dir.is_dir():
        return menus

    for xml_path in sorted(menu_dir.glob("*.xml")):
        try:
            root = ET.parse(xml_path).getroot()
        except ET.ParseError as exc:
            menus[xml_path.stem] = {"error": str(exc), "items": []}
            continue

        items = []
        for elem in root.iter():
            if strip_ns(elem.tag) == "item":
                items.append(
                    {
                        "id": clean_id(elem.attrib.get(f"{ANDROID_NS}id")),
                        "title": elem.attrib.get(f"{ANDROID_NS}title"),
                        "visible": elem.attrib.get(f"{ANDROID_NS}visible", "true"),
                        "showAsAction": elem.attrib.get(f"{APP_NS}showAsAction")
                        or elem.attrib.get(f"{ANDROID_NS}showAsAction"),
                    }
                )
        menus[xml_path.stem] = {
            "file": str(xml_path.relative_to(base_src.parent)).replace("\\", "/"),
            "items": items,
        }
    return menus


def scan_manifest_activities(base_src: Path) -> list[str]:
    manifest = base_src / "AndroidManifest.xml"
    if not manifest.is_file():
        return []
    root = ET.parse(manifest).getroot()
    activities = []
    for elem in root.iter("activity"):
        name = elem.attrib.get(f"{ANDROID_NS}name")
        if name:
            activities.append(name)
    return sorted(set(activities))


def scan_endpoints(base_src: Path) -> list[dict]:
    endpoints = []
    http_re = re.compile(
        r"\.annotation\s+runtime\s+Lretrofit2/http/(GET|POST|PUT|DELETE|PATCH);\s+"
        r'value\s*=\s*"([^"]+)"',
        re.MULTILINE,
    )
    method_re = re.compile(r"^\.method\s+.*?\s+([^\s(]+)\(", re.MULTILINE)

    for smali in sorted(base_src.glob("smali*/com/merapaper/**/UserListInterface*.smali")):
        text = smali.read_text(encoding="utf-8", errors="replace")
        rel = str(smali.relative_to(base_src.parent)).replace("\\", "/")
        for block in text.split(".end method"):
            m_http = http_re.search(block)
            if m_http:
                m_name = method_re.search(block)
                endpoints.append(
                    {
                        "method": m_http.group(1),
                        "path": m_http.group(2),
                        "rpc": m_name.group(1) if m_name else "unknown",
                        "source": rel,
                    }
                )
    return endpoints


def scan_db_tables(base_src: Path) -> dict[str, str]:
    tables: dict[str, str] = {}
    create_re = re.compile(r'"(CREATE\s+TABLE[^"]+)"', re.IGNORECASE)
    tbl_name_re = re.compile(r"CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?([a-zA-Z0-9_]+)", re.IGNORECASE)

    for smali in sorted(base_src.glob("smali*/com/merapaper/**/*DbHelper*.smali")):
        text = smali.read_text(encoding="utf-8", errors="replace")
        for sql in create_re.findall(text):
            m = tbl_name_re.search(sql)
            name = m.group(1) if m else "unknown"
            tables[name] = sql
    return tables


def scan_rbac_keys(base_src: Path) -> list[dict]:
    keys = []
    seen = set()
    field_re = re.compile(r'\.field\s+[^:]+?([A-Za-z0-9_]+):Ljava/lang/String;\s*=\s*"([^"]+)"')
    for smali in sorted(base_src.glob("smali*/com/merapaper/**/SharedPreferencesManager.smali")):
        text = smali.read_text(encoding="utf-8", errors="replace")
        for field_name, value in field_re.findall(text):
            if any(k in (field_name + value).lower() for k in ("can_", "permission", "customer", "product", "bill", "payment", "collect", "adjust", "delete", "update_sub")):
                if (field_name, value) not in seen:
                    seen.add((field_name, value))
                    keys.append({"field": field_name, "key": value})
    return keys


def scan_smali_packages(base_src: Path) -> dict[str, int]:
    counts: dict[str, int] = defaultdict(int)
    for smali in base_src.glob("smali*/com/merapaper/**/*.smali"):
        if "$" in smali.stem:
            continue
        parts = smali.relative_to(base_src).parts
        # parts: ('smali_classes5', 'com', 'merapaper', ...)
        pkg = "/".join(parts[3:-1]) if len(parts) > 4 else "(root)"
        counts[pkg] += 1
    return dict(sorted(counts.items(), key=lambda kv: (-kv[1], kv[0])))


def scan_i18n(base_src: Path) -> dict[str, int]:
    stats = {}
    for val_dir in sorted((base_src / "res").glob("values*")):
        strings_xml = val_dir / "strings.xml"
        if not strings_xml.is_file():
            continue
        try:
            root = ET.parse(strings_xml).getroot()
            count = sum(1 for e in root.findall("string"))
            locale = val_dir.name.replace("values-", "") if "-" in val_dir.name else "en (default)"
            stats[locale] = count
        except ET.ParseError:
            continue
    return stats


def verify_roadmap_citations(repo_root: Path, roadmap_path: Path) -> dict:
    if not roadmap_path.is_file():
        return {"error": f"{roadmap_path} not found", "checked": 0, "missing": []}

    text = roadmap_path.read_text(encoding="utf-8", errors="replace")
    # Match backticked paths starting with base_src/, web/, android/, or backend/
    raw_refs = re.findall(r"`((?:base_src|web|android|backend)/[^`\s]+?)`", text)

    checked: set[str] = set()
    missing: list[str] = []

    for ref in raw_refs:
        # Strip optional :line or #anchor suffix and trailing punctuation
        cleaned = re.split(r"[:#]", ref, maxsplit=1)[0].rstrip(".,;)")
        if not cleaned or "*" in cleaned or "<" in cleaned or "{" in cleaned:
            continue
        if cleaned in checked:
            continue
        checked.add(cleaned)
        target = repo_root / cleaned
        if not target.exists():
            missing.append(cleaned)

    return {
        "roadmap": str(roadmap_path.relative_to(repo_root)).replace("\\", "/"),
        "checked_count": len(checked),
        "missing_count": len(missing),
        "missing": sorted(missing),
    }


def write_markdown_report(
    md_path: Path,
    *,
    layouts: dict,
    menus: dict,
    activities: list[str],
    endpoints: list[dict],
    tables: dict[str, str],
    rbac_keys: list[dict],
    packages: dict[str, int],
    i18n_stats: dict[str, int],
    roadmap_audit: dict | None,
) -> None:
    lines: list[str] = [
        "# Bix42 (`base_src/`) Full Structural Inventory",
        "",
        "Generated locally by `scripts/scan_bix42.py` (zero-token static scan).",
        "",
        "## Summary",
        f"- **Layouts**: {len(layouts)}",
        f"- **Menus**: {len(menus)}",
        f"- **Activities**: {len(activities)}",
        f"- **Retrofit Endpoints**: {len(endpoints)}",
        f"- **SQLite Tables**: {len(tables)}",
        f"- **RBAC / Preference Keys**: {len(rbac_keys)}",
        f"- **Locales**: {len(i18n_stats)}",
        "",
        "## Locales (`strings.xml`)",
        "| Locale | String Count |",
        "| :--- | ---: |",
    ]
    for loc, cnt in i18n_stats.items():
        lines.append(f"| `{loc}` | {cnt} |")

    lines.extend(["", "## SQLite Schema (`DbHelper.smali`)"])
    for tbl in sorted(tables):
        lines.append(f"### `{tbl}`")
        lines.append("```sql")
        lines.append(tables[tbl])
        lines.append("```")

    lines.extend(["", "## RBAC & Preference Keys (`SharedPreferencesManager.smali`)", "| Field | Key |", "| :--- | :--- |"])
    for item in rbac_keys:
        lines.append(f"| `{item['field']}` | `{item['key']}` |")

    lines.extend(["", "## Menus (`res/menu/*.xml`)"])
    for name, m in menus.items():
        lines.append(f"### `{name}` (`{m.get('file', '')}`)")
        if m.get("items"):
            lines.append("| ID | Title | Visible | ShowAsAction |")
            lines.append("| :--- | :--- | :--- | :--- |")
            for it in m["items"]:
                lines.append(
                    f"| `{it.get('id') or ''}` | `{it.get('title') or ''}` | `{it.get('visible')}` | `{it.get('showAsAction') or ''}` |"
                )
        else:
            lines.append("_No items_")

    lines.extend(["", "## Activities (`AndroidManifest.xml`)"])
    for act in activities:
        lines.append(f"- `{act}`")

    lines.extend(["", "## Retrofit Endpoints (`UserListInterface*.smali`)", "| Method | Path | RPC | Source |", "| :--- | :--- | :--- | :--- |"])
    for ep in endpoints:
        lines.append(f"| `{ep['method']}` | `{ep['path']}` | `{ep['rpc']}` | `{ep['source']}` |")

    lines.extend(["", "## Smali Packages (`com/merapaper`)", "| Package | Classes |", "| :--- | ---: |"])
    for pkg, cnt in packages.items():
        lines.append(f"| `{pkg}` | {cnt} |")

    lines.extend(["", "## Layouts (`res/layout/*.xml`)"])
    for name, info in layouts.items():
        lines.append(f"### `{name}` (`{info.get('file', '')}`)")
        if info.get("includes"):
            lines.append(f"- **Includes**: {', '.join(f'`{i}`' for i in info['includes'])}")
        widgets = info.get("widgets", [])
        if widgets:
            lines.append("| Type | ID | Hint / Text | Visibility |")
            lines.append("| :--- | :--- | :--- | :--- |")
            for w in widgets:
                label = (w.get("hint") or w.get("text") or "").replace("|", "\\|").replace("\n", " ")
                lines.append(
                    f"| `{w.get('type', '')}` | `{w.get('id') or ''}` | `{label}` | `{w.get('visibility') or ''}` |"
                )
        elif not info.get("includes"):
            lines.append("_No interactive widgets or includes_")

    if roadmap_audit:
        lines.extend(
            [
                "",
                "## `ENGINEERING_ROADMAP.md` Citation Audit",
                f"- **Checked paths**: {roadmap_audit['checked_count']}",
                f"- **Missing paths**: {roadmap_audit['missing_count']}",
            ]
        )
        for m in roadmap_audit["missing"]:
            lines.append(f"- MISSING: `{m}`")

    md_path.parent.mkdir(parents=True, exist_ok=True)
    md_path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Zero-token Bix42 (base_src/) structural scanner & roadmap verifier.")
    parser.add_argument("--root", default=".", help="Repository root (default: current directory)")
    parser.add_argument("--layout", help="Inspect a specific layout by name (without .xml)")
    parser.add_argument("--search", help="Search layouts, menus, and endpoints by keyword")
    parser.add_argument("--json", metavar="DIR", help="Export full JSON inventory to DIR")
    parser.add_argument("--md", metavar="FILE", help="Export full inventory into a single Markdown file")
    parser.add_argument("--verify-roadmap", action="store_true", help="Verify all file paths cited in ENGINEERING_ROADMAP.md")
    args = parser.parse_args()

    repo_root = Path(args.root).resolve()
    base_src = repo_root / "base_src"
    if not base_src.is_dir():
        print(f"ERROR: base_src/ not found under {repo_root}", file=sys.stderr)
        return 2

    layouts = scan_layouts(base_src)
    menus = scan_menus(base_src)
    activities = scan_manifest_activities(base_src)
    endpoints = scan_endpoints(base_src)
    tables = scan_db_tables(base_src)
    rbac_keys = scan_rbac_keys(base_src)
    packages = scan_smali_packages(base_src)
    i18n_stats = scan_i18n(base_src)

    if args.layout:
        info = layouts.get(args.layout)
        if not info:
            matches = [k for k in layouts if args.layout.lower() in k.lower()]
            print(f"Layout '{args.layout}' not found. Close matches: {matches[:15]}")
            return 1
        print(json.dumps({args.layout: info}, indent=2))
        return 0

    if args.search:
        q = args.search.lower()
        res = {
            "layouts": [k for k in layouts if q in k.lower()],
            "menus": [k for k in menus if q in k.lower()],
            "endpoints": [e for e in endpoints if q in e["path"].lower() or q in e["rpc"].lower()],
            "activities": [a for a in activities if q in a.lower()],
        }
        print(json.dumps(res, indent=2))
        return 0

    roadmap_audit = None
    if args.verify_roadmap or args.json or args.md:
        roadmap_audit = verify_roadmap_citations(repo_root, repo_root / "ENGINEERING_ROADMAP.md")

    if args.md:
        md_out = Path(args.md)
        write_markdown_report(
            md_out,
            layouts=layouts,
            menus=menus,
            activities=activities,
            endpoints=endpoints,
            tables=tables,
            rbac_keys=rbac_keys,
            packages=packages,
            i18n_stats=i18n_stats,
            roadmap_audit=roadmap_audit,
        )
        print(f"Exported single Markdown report to {md_out}")

    if args.json:
        out_dir = Path(args.json)
        out_dir.mkdir(parents=True, exist_ok=True)
        (out_dir / "layouts.json").write_text(json.dumps(layouts, indent=2), encoding="utf-8")
        (out_dir / "menus.json").write_text(json.dumps(menus, indent=2), encoding="utf-8")
        (out_dir / "activities.json").write_text(json.dumps(activities, indent=2), encoding="utf-8")
        (out_dir / "endpoints.json").write_text(json.dumps(endpoints, indent=2), encoding="utf-8")
        (out_dir / "db_schema.json").write_text(json.dumps(tables, indent=2), encoding="utf-8")
        (out_dir / "rbac_keys.json").write_text(json.dumps(rbac_keys, indent=2), encoding="utf-8")
        (out_dir / "packages.json").write_text(json.dumps(packages, indent=2), encoding="utf-8")
        (out_dir / "i18n_stats.json").write_text(json.dumps(i18n_stats, indent=2), encoding="utf-8")
        if roadmap_audit:
            (out_dir / "roadmap_audit.json").write_text(json.dumps(roadmap_audit, indent=2), encoding="utf-8")
        print(f"Exported JSON inventory to {out_dir}")

    print("=== Bix42 (base_src/) Structural Summary ===")
    print(f"Layouts:      {len(layouts)}")
    print(f"Menus:        {len(menus)}")
    print(f"Activities:   {len(activities)}")
    print(f"Endpoints:    {len(endpoints)}")
    print(f"SQLite tables:{len(tables)} -> {', '.join(sorted(tables))}")
    print(f"RBAC keys:    {len(rbac_keys)}")
    print(f"Locales:      {len(i18n_stats)} -> {i18n_stats}")
    print("Top smali packages:")
    for pkg, cnt in list(packages.items())[:10]:
        print(f"  {pkg}: {cnt} classes")

    if roadmap_audit:
        print("\n=== ENGINEERING_ROADMAP.md Citation Audit ===")
        print(f"Checked paths: {roadmap_audit['checked_count']}")
        print(f"Missing paths: {roadmap_audit['missing_count']}")
        for m in roadmap_audit["missing"]:
            print(f"  MISSING: {m}")
        if roadmap_audit["missing_count"] > 0:
            return 1

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
