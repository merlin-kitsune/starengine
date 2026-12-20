"""Local release checks. Never contact CurseForge or rely on a token."""
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
from zipfile import ZipFile

import curseforge_upload as cf


class PublishTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        api = patch.object(cf, "request", side_effect=self.response)
        self.request = api.start()
        self.addCleanup(api.stop)
        env = patch.dict(os.environ, CURSEFORGE_TOKEN="test-only")
        env.start()
        self.addCleanup(env.stop)
        self.build("2.0.0")

    def build(self, version):
        for line, loader in cf.CONFIG["lines"].items():
            platform = self.root / line
            libs = platform / "build/libs"
            libs.mkdir(parents=True, exist_ok=True)
            mod_version = version + "+" + line.replace("-", "_")
            (platform / "gradle.properties").write_text(
                f"lib_version={version}\nmod_version={mod_version}\nminecraft_version={line.split('-')[1]}\n",
                encoding="utf-8")
            with ZipFile(libs / f"starengine-{line}-{version}.jar", "w") as z:
                name = "mods.toml" if loader == "Forge" else "neoforge.mods.toml"
                z.writestr("META-INF/" + name, f'[[mods]]\nmodId="starengine"\nversion="{mod_version}"')
                z.writestr("com/merlinkitsune/starengine/StarEngineLib.class", b"test")

    def response(self, path, token, *args):
        self.assertEqual(token, "test-only")
        if path == "/game/version-types":
            return [{"id": i, "name": name} for i, name in enumerate(("Environment", "Minecraft 1", "Modloader"))]
        if path == "/game/versions":
            return [{"id": i + 10, "gameVersionTypeID": kind, "name": name} for i, (kind, name) in enumerate([
                (0, "Client"), (0, "Server"), (1, "1.20.1"), (1, "1.21.1"), (1, "26.1.2"),
                (2, "Forge"), (2, "NeoForge")])]
        self.assertEqual(path, "/projects/1755415/upload-file")
        body, content_type = args
        boundary = content_type.split("boundary=")[1].encode()
        self.assertTrue(body.endswith(b"--" + boundary + b"--\r\n"))
        self.assertIn(b'name="file"; filename="starengine-', body)
        self.assertIn(b'name="metadata"', body)
        return {"id": 42}

    def test_three_platforms(self):
        cf.run(self.root, "", True, "2.0.0")
        self.assertEqual(self.request.call_count, 5)
        for call, ids in zip(self.request.call_args_list[2:], ([12, 15], [13, 16], [14, 16])):
            meta = json.loads(call.args[2].split(b"\r\n\r\n")[1].split(b"\r\n")[0])
            self.assertEqual(meta["gameVersions"], [10, 11, *ids])
            self.assertEqual(meta["releaseType"], "release")
            self.assertTrue(meta["displayName"].startswith("StarEngine 2.0.0 "))

    def test_selected_prerelease(self):
        self.build("2.0.0-pre.1")
        cf.run(self.root, "neoforge-26.1.2", True, "2.0.0-pre.1")
        self.assertEqual(self.request.call_count, 3)
        self.assertIn(b'"releaseType": "beta"', self.request.call_args.args[2])

    def test_snapshot_dry_run_only(self):
        self.build("27.1-SNAPSHOT.10")
        cf.run(self.root, "", False, "")
        with self.assertRaises(ValueError):
            cf.run(self.root, "", True, "")
        self.request.assert_not_called()

    def test_invalid_input(self):
        for only in ["invalid", "forge-1.20.1,forge-1.20.1", ","]:
            with self.assertRaises(ValueError):
                cf.run(self.root, only, True, "")
        with self.assertRaises(ValueError):
            cf.run(self.root, "", True, "2.0.1")
        os.environ["CURSEFORGE_TOKEN"] = ""
        with self.assertRaises(ValueError):
            cf.run(self.root, "", True, "")
        self.request.assert_not_called()

    def test_missing_last_jar_does_not_send_first(self):
        next((self.root / "neoforge-26.1.2/build/libs").glob("*.jar")).unlink()
        with self.assertRaises(FileNotFoundError):
            cf.run(self.root, "", True, "")
        self.request.assert_not_called()

    def test_mixed_versions_rejected(self):
        p = self.root / "forge-1.20.1/gradle.properties"
        p.write_text(p.read_text().replace("2.0.0", "2.0.1"))
        with self.assertRaises(ValueError):
            cf.run(self.root, "", True, "")
        self.request.assert_not_called()
