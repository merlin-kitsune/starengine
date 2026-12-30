"""Validate StarEngine production jars locally, upload only on an explicit --apply."""
import argparse
from http.client import HTTPException
import json
import os
from pathlib import Path
import re
import secrets
import tomllib
from urllib.error import HTTPError
from urllib.request import HTTPRedirectHandler, Request, build_opener
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
CONFIG = json.loads((ROOT / "tools/curseforge.json").read_text(encoding="utf-8"))
API = "https://minecraft.curseforge.com/api"


def channel(version):
    if re.fullmatch(r"\d+\.\d+(?:\.\d+)?", version):
        return "release"
    match = re.fullmatch(r"\d+\.\d+(?:\.\d+)?-(alpha|beta|rc|pre|SNAPSHOT)\.\d+", version)
    if not match:
        raise ValueError(f"Unsupported version: {version}")
    return {"alpha": "alpha", "SNAPSHOT": "snapshot"}.get(match[1], "beta")


def read_version(root):
    versions = set()
    for line in CONFIG["lines"]:
        text = (root / line / "gradle.properties").read_text(encoding="utf-8")
        props = dict(row.split("=", 1) for row in text.splitlines() if "=" in row)
        version = props["lib_version"]
        mc = line.split("-", 1)[1]
        if props["minecraft_version"] != mc or props["mod_version"] != version + "+" + line.replace("-", "_"):
            raise ValueError(f"{line}: MC or mod version mismatch")
        versions.add(version)
    if len(versions) != 1:
        raise ValueError(f"Inconsistent lib_version: {sorted(versions)}")
    return versions.pop()


def release_notes(root, version):
    """Require both current sections. Never fall back to an older version."""
    parts = []
    counts = []
    boundaries = []
    for filename, heading in (("CHANGELOG_ZH.md", f"未发布（{version}）"),
                              ("CHANGELOG.md", f"Unreleased ({version})")):
        text = (root / filename).read_text(encoding="utf-8")
        headers = list(re.finditer(r"^ {0,3}##(?:[ \t]+(.*))?$", text, re.MULTILINE))
        titles = [(match[1] or "").strip() for match in headers]
        if not titles or titles[0] not in (heading, version):
            raise ValueError(f"{filename}: expected the current section for {version}")
        if any(title in (heading, version) for title in titles[1:]):
            raise ValueError(f"{filename}: duplicate release section for {version}")
        # A mistaken H2 inside this release must not truncate the published notes.
        # Earlier entries can have legacy annotations and are not republished.
        previous = titles[1] if len(titles) > 1 else None
        if previous is not None:
            channel(previous)
        boundaries.append(previous)
        stop = headers[1].start() if previous is not None else len(text)
        body = text[headers[0].end():stop].strip("\n")
        # Current sections use one-line, top-level bullets grouped under optional headings.
        # Reject unrecognised lines instead of quietly omitting them from the count.
        count = 0
        for line in body.splitlines():
            if not line.strip() or re.fullmatch(r"#{3,6}[ \t]+\S.*", line):
                continue
            if not re.fullmatch(r"-[ \t]+\S.*", line):
                raise ValueError(f"{filename}: expected a heading or a top-level change")
            count += 1
        counts.append(count)
        parts.append(body.strip())
    if boundaries[0] != boundaries[1]:
        raise ValueError(f"Inconsistent previous releases: {boundaries}")
    empty_snapshot = channel(version) == "snapshot" and not any(parts)
    if counts[0] != counts[1] or (not counts[0] and not empty_snapshot):
        raise ValueError(f"Empty or unequal change lists: {counts}")
    return "\n\n---\n\n".join(parts) + "\n"


def plan(root, version, only):
    requested = [name.strip() for name in only.split(",")] if only.strip() else list(CONFIG["lines"])
    if len(set(requested)) != len(requested) or set(requested).difference(CONFIG["lines"]):
        raise ValueError(f"Unknown or duplicate platform: {requested}")
    release_notes(root, version)
    result = []
    for line in requested:
        loader = CONFIG["lines"][line]
        mc = line.split("-", 1)[1]
        jar = root / line / "build/libs" / f"starengine-{line}-{version}.jar"
        descriptor = "mods.toml" if loader == "Forge" else "neoforge.mods.toml"
        with ZipFile(jar) as z:
            meta = tomllib.loads(z.read("META-INF/" + descriptor).decode("utf-8"))
            z.getinfo("com/merlinkitsune/starengine/StarEngineLib.class")
            expected = version + "+" + line.replace("-", "_")
            if len(meta["mods"]) != 1 or meta["mods"][0]["modId"] != "starengine" or meta["mods"][0]["version"] != expected:
                raise ValueError(f"{jar.name}: wrong mod or version")
            required = {dep["modId"]: dep["versionRange"] for dep in meta.get("dependencies", {}).get("starengine", [])
                        if (dep.get("mandatory") is True if loader == "Forge" else dep.get("type") == "required")}
            if required.get("minecraft") != f"[{mc}]" or not required.get(loader.lower()):
                raise ValueError(f"{jar.name}: wrong Minecraft or loader dependency")
            if z.testzip() is not None:
                raise ValueError(f"Damaged jar: {jar.name}")
        result.append((jar, mc, loader, {
            "displayName": f"StarEngine {version} ({loader} {mc})",
            "releaseType": channel(version),
            "changelog": "",
        }))
    return result


def resolve_ids(types, versions, mc, loader):
    def pick(kind, name):
        hits = [item["id"] for item in versions
                if types.get(item["gameVersionTypeID"], "").startswith(kind)
                and item["name"].casefold() == name.casefold()]
        if len(hits) != 1:
            raise ValueError(f"Expected one CurseForge ID for {kind} {name}, got {hits}")
        return hits[0]

    return [pick("Environment", "Client"), pick("Environment", "Server"),
            pick("Minecraft ", mc), pick("Modloader", loader)]


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def request(path, token, body=None, content_type=None):
    req = Request(API + path, data=body, headers={"X-Api-Token": token, "Accept": "application/json"})
    if content_type:
        req.add_header("Content-Type", content_type)
    with build_opener(NoRedirect()).open(req, timeout=120) as response:
        return json.load(response, object_pairs_hook=unique_object if body is not None else None)


def unique_object(pairs):
    """A duplicate key would otherwise silently replace an earlier file ID."""
    result = dict(pairs)
    if len(result) != len(pairs):
        raise ValueError("Duplicate key in CurseForge reply")
    return result


def file_id_from_reply(reply):
    if not isinstance(reply, dict):
        return None
    ids = [reply[key] for key in ("id", "fileID", "fileId") if key in reply]
    data = reply.get("data")
    if isinstance(data, dict):
        if "fileID" in data or "fileId" in data:
            return None  # Only data.id was supported by the legacy uploader.
        if "id" in data:
            ids.append(data["id"])
    if not ids or not all(type(item) in (str, int) and re.fullmatch(r"[1-9][0-9]{0,18}", str(item)) for item in ids):
        return None
    parsed = {int(value) for value in ids}
    return parsed.pop() if len(parsed) == 1 else None


def upload(jar, metadata, token):
    boundary = secrets.token_hex(20)
    prefix = (f'--{boundary}\r\nContent-Disposition: form-data; name="metadata"\r\n'
              'Content-Type: application/json\r\n\r\n'
              f'{json.dumps(metadata)}\r\n--{boundary}\r\n'
              f'Content-Disposition: form-data; name="file"; filename="{jar.name}"\r\n'
              'Content-Type: application/java-archive\r\n\r\n')
    payload = prefix.encode() + jar.read_bytes() + f"\r\n--{boundary}--\r\n".encode()
    receipt = request(f"/projects/{CONFIG['projectId']}/upload-file", token, payload,
                      f"multipart/form-data; boundary={boundary}")
    return file_id_from_reply(receipt)


def run(root, only, apply, tag):
    version = read_version(root)
    kind = channel(version)
    if apply and not tag:
        raise ValueError("Publishing requires the exact version tag")
    if tag and (tag != version or kind == "snapshot"):
        raise ValueError(f"Tag {tag} does not match a publishable version {version}")
    jobs = plan(root, version, only)
    for jar, _, _, meta in jobs:
        print(f"{kind}: {jar.name} -> {meta['displayName']}")
    if apply:
        if kind == "snapshot":
            raise ValueError("Snapshots cannot be uploaded")
        token = os.environ.get("CURSEFORGE_TOKEN", "").strip()
        if not token:
            raise ValueError("Missing CURSEFORGE_TOKEN")
        types = {item["id"]: item["name"] for item in request("/game/version-types", token)}
        versions = request("/game/versions", token)
        # Resolve the entire batch before the first upload. Never retry a POST automatically.
        for _, mc, loader, meta in jobs:
            meta["gameVersions"] = resolve_ids(types, versions, mc, loader)
        seen = set()
        for jar, _, _, meta in jobs:
            try:
                file_id = upload(jar, meta, token)
            except (OSError, HTTPException, ValueError, RecursionError) as error:
                cause = f"HTTP {error.code}" if isinstance(error, HTTPError) else type(error).__name__
                raise ValueError(f"{jar.name}: no confirmed file ID ({cause}), "
                                 "check the project before retrying") from None
            if file_id is None or file_id in seen:
                raise ValueError(f"{jar.name}: missing, invalid or repeated file ID, check the project before retrying")
            seen.add(file_id)
            print(f"{jar.name}: CurseForge file {file_id}", flush=True)
    return version, kind


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--only", default="", help="Comma-separated platform directories")
    parser.add_argument("--tag", default="")
    parser.add_argument("--notes-out", type=Path, help="Write validated bilingual notes for the source release")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--dry-run", action="store_true", help="Offline validation (default)")
    mode.add_argument("--apply", action="store_true", help="Publish after validation")
    args = parser.parse_args()
    version, kind = run(ROOT, args.only, args.apply, args.tag)
    if args.notes_out:
        args.notes_out.write_text(release_notes(ROOT, version), encoding="utf-8")
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
            print(f"version={version}\nchannel={kind}", file=out)
