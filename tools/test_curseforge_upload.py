"""Local release checks. Never contact CurseForge or rely on a token."""
import io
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
        self.raw_request = cf.request
        api = patch.object(cf, "request", side_effect=self.response)
        self.request = api.start()
        self.addCleanup(api.stop)
        env = patch.dict(os.environ, CURSEFORGE_TOKEN="test-only")
        env.start()
        self.addCleanup(env.stop)
        self.build("2.0.0")

    def build(self, version):
        for name in ("CHANGELOG_ZH.md", "CHANGELOG.md"):
            (self.root / name).write_text(f"## {version}\n\n- Notes.\n", encoding="utf-8")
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
                required = 'mandatory=true' if loader == "Forge" else 'type="required"'
                z.writestr("META-INF/" + name, f'[[mods]]\nmodId="starengine"\nversion="{mod_version}"\n'
                           f'[[dependencies.starengine]]\nmodId="minecraft"\nversionRange="[{line.split("-")[1]}]"\n{required}\n'
                           f'[[dependencies.starengine]]\nmodId="{loader.lower()}"\nversionRange="[1,)"\n{required}\n')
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
        return {"id": 40 + self.request.call_count}

    def test_upload_receipts(self):
        for valid in ({"id": 12}, {"data": {"id": "12"}}, {"fileID": "12", "fileId": 12}):
            self.assertEqual(12, cf.file_id_from_reply(valid))
        for invalid in ({"data": {"fileID": 12}}, {"data": {"fileId": 12}}, {"id": 12, "data": {"fileID": 13}},
                        None, [12], {}, {"id": False}, {"id": True}, {"id": "0"}, {"id": -1},
                        {"id": "false"}, {"id": 1.5}, {"id": {}}, {"id": 12, "data": {"id": 13}},
                        {"fileID": "12", "fileId": 33}):
            self.assertIsNone(cf.file_id_from_reply(invalid))
        with self.assertRaises(ValueError):
            json.loads('{"id": 11, "id": 12}', object_pairs_hook=cf.unique_object)

    def test_response_decode_and_redirect_policy(self):
        with patch.object(cf, "build_opener") as build:
            opener = build.return_value
            opener.open.return_value = io.BytesIO(b'{"id": 11, "id": 12}')
            with self.assertRaises(ValueError):
                self.raw_request("/projects/1/upload-file", "fixture", b"fixture")
            handler, = build.call_args.args
            self.assertIsInstance(handler, cf.NoRedirect)
            self.assertIsNone(handler.redirect_request(None, None, 302, "Found", {}, "/elsewhere"))
            opener.open.return_value = io.BytesIO(b'{"id": 14}')
            self.assertEqual({"id": 14}, self.raw_request("/projects/1/upload-file", "fixture", b"fixture"))
            self.assertEqual(2, opener.open.call_count)

    def test_upload_error_reports_code_without_response(self):
        def fail_post(path, *args):
            if path.endswith("/upload-file"):
                raise cf.HTTPError("https://example.invalid", 403, "private message", {}, None)
            return self.response(path, *args)

        self.request.side_effect = fail_post
        with self.assertRaisesRegex(ValueError, "HTTP 403") as result:
            cf.run(self.root, "", True, "2.0.0")
        self.assertNotIn("private message", str(result.exception))
        self.assertEqual(3, self.request.call_count)

    def test_batch_stops_on_unconfirmed_or_repeated_id(self):
        def replies(path, *args):
            if path.endswith("/upload-file") and self.request.call_count == 4:
                if isinstance(problem, Exception):
                    raise problem
                return problem
            return self.response(path, *args)

        self.request.side_effect = replies
        # The first platform receives 43. Never resend a POST or send the third jar on failure.
        for problem in ({"id": "43"}, {"id": 45, "fileID": 46}, {}, {"id": True}, TimeoutError(),
                        json.JSONDecodeError("bad", "", 0), cf.HTTPException()):
            self.request.reset_mock()
            with self.subTest(reply=problem), self.assertRaisesRegex(ValueError, "neoforge-1.21.1.*check the project"):
                cf.run(self.root, "", True, "2.0.0")
            self.assertEqual(self.request.call_count, 4)

    def test_three_platforms(self):
        cf.run(self.root, "", True, "2.0.0")
        self.assertEqual(self.request.call_count, 5)
        for call, ids in zip(self.request.call_args_list[2:], ([12, 15], [13, 16], [14, 16])):
            meta = json.loads(call.args[2].split(b"\r\n\r\n")[1].split(b"\r\n")[0])
            self.assertEqual(meta["gameVersions"], [10, 11, *ids])
            self.assertEqual(meta["releaseType"], "release")
            self.assertEqual(meta["changelog"], "")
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
            cf.run(self.root, "", True, "27.1-SNAPSHOT.10")
        self.request.assert_not_called()

    def test_empty_snapshot_but_never_empty_release_or_unequal_lists(self):
        for version in ("27.1-SNAPSHOT.99", "2.0.0-rc.1", "2.0.0"):
            self.build(version)
            for filename in ("CHANGELOG.md", "CHANGELOG_ZH.md"):
                (self.root / filename).write_text(f"## {version}\n", encoding="utf-8")
            if version == "27.1-SNAPSHOT.99":
                cf.run(self.root, "", False, "")
            else:
                with self.assertRaises(ValueError):
                    cf.run(self.root, "", False, "")
            (self.root / "CHANGELOG.md").write_text(f"## {version}\n- One\n", encoding="utf-8")
            with self.assertRaises(ValueError):
                cf.run(self.root, "", False, "")
        self.request.assert_not_called()

    def test_unreleased_headings_and_published_sections(self):
        self.build("2.0.0-rc.1")
        for filename, heading in (("CHANGELOG.md", "Unreleased (2.0.0-rc.1)"),
                                  ("CHANGELOG_ZH.md", "未发布（2.0.0-rc.1）")):
            (self.root / filename).write_text(f"## {heading}\n- Current\n## 1.9.0\n- Previous\n", encoding="utf-8")
        self.assertEqual(cf.release_notes(self.root, "2.0.0-rc.1"), "- Current\n\n---\n\n- Current\n")
        with self.assertRaises(ValueError):
            cf.release_notes(self.root, "1.9.0")
        self.request.assert_not_called()

    def test_snapshot_with_unrecognized_body_is_not_empty(self):
        version = "27.1-SNAPSHOT.101"
        self.build(version)
        (self.root / "CHANGELOG.md").write_text(f"## {version}\n", encoding="utf-8")
        (self.root / "CHANGELOG_ZH.md").write_text(f"## {version}\n* 变更\n", encoding="utf-8")
        with self.assertRaises(ValueError):
            cf.run(self.root, "", False, "")
        self.request.assert_not_called()

    def test_changelog_counts_every_item_and_preserves_order(self):
        (self.root / "CHANGELOG_ZH.md").write_text("## 2.0.0\n- 中文\n", encoding="utf-8")
        (self.root / "CHANGELOG.md").write_text("## 2.0.0\n- English\n", encoding="utf-8")
        self.assertEqual(cf.release_notes(self.root, "2.0.0"), "- 中文\n\n---\n\n- English\n")
        for extra in ("-  B", "* B", "   + B", "1. B", "  - B", "## 2.0.0  ", "  ## 2.0.0", "##\t2.0.0"):
            with self.subTest(extra):
                (self.root / "CHANGELOG.md").write_text(f"## 2.0.0\n- English\n{extra}\n", encoding="utf-8")
                with self.assertRaises(ValueError):
                    cf.release_notes(self.root, "2.0.0")

    def test_section_boundary_must_be_a_previous_version_in_both_languages(self):
        def write_log(name, boundary):
            (self.root / name).write_text(f"## 2.0.0\n- One\n{boundary}\n- Two\n", encoding="utf-8")

        write_log("CHANGELOG_ZH.md", "## 1.9.0")
        for boundary in ("## Migration", "## 1.8.0", "## 2.0.0", "## 2.0.0 ##", "## 2.0.0 (notes)", "## "):
            with self.subTest(boundary):
                write_log("CHANGELOG.md", boundary)
                with self.assertRaises(ValueError):
                    cf.release_notes(self.root, "2.0.0")
        write_log("CHANGELOG.md", "## 1.9.0")
        self.assertEqual(cf.release_notes(self.root, "2.0.0"), "- One\n\n---\n\n- One\n")
        self.request.assert_not_called()

    def test_invalid_input(self):
        for only in ["invalid", "forge-1.20.1,forge-1.20.1", ","]:
            with self.assertRaises(ValueError):
                cf.run(self.root, only, True, "2.0.0")
        with self.assertRaises(ValueError):
            cf.run(self.root, "", True, "2.0.1")
        os.environ["CURSEFORGE_TOKEN"] = ""
        with self.assertRaises(ValueError):
            cf.run(self.root, "", True, "2.0.0")
        self.request.assert_not_called()

    def test_missing_last_jar_does_not_send_first(self):
        next((self.root / "neoforge-26.1.2/build/libs").glob("*.jar")).unlink()
        with self.assertRaises(FileNotFoundError):
            cf.run(self.root, "", True, "2.0.0")
        self.request.assert_not_called()

    def test_rc_requires_matching_tag_and_changelogs(self):
        version = "2.0.0-rc.1"
        self.build(version)
        self.assertEqual(cf.run(self.root, "", False, version), (version, "beta"))
        for tag in ("", "2.0.0-rc.2", "2.0.0"):
            with self.assertRaises(ValueError):
                cf.run(self.root, "", True, tag)
        for bad in ("", "## older\n- old\n", f"## {version}\n- a\n- b", f"## {version}\n- a\n## {version}\n- a"):
            (self.root / "CHANGELOG.md").write_text(bad, encoding="utf-8")
            with self.assertRaises(ValueError):
                cf.run(self.root, "", True, version)
        self.request.assert_not_called()

    def test_wrong_loader_or_mc_rejected_before_contacting_api(self):
        jar = next((self.root / "forge-1.20.1/build/libs").glob("*.jar"))
        with ZipFile(jar) as z:
            files = {entry: z.read(entry) for entry in z.namelist()}
        for before, after in ((b'"forge"', b'"neoforge"'), (b'[1.20.1]', b'[1.21.1]'),
                              (b'mandatory=true', b'mandatory=false')):
            with ZipFile(jar, "w") as z:
                for path, data in files.items():
                    z.writestr(path, data.replace(before, after))
            with self.assertRaises(ValueError):
                cf.run(self.root, "", True, "2.0.0")
        self.request.assert_not_called()

    def test_other_loaders_required_field_does_not_override_optional(self):
        for line, old, new in (
            ("forge-1.20.1", b"mandatory=true", b'mandatory=false\ntype="required"'),
            ("neoforge-1.21.1", b'type="required"', b'type="optional"\nmandatory=true'),
            ("neoforge-26.1.2", b'type="required"', b'type="optional"\nmandatory=true'),
        ):
            with self.subTest(line):
                jar = next((self.root / line / "build/libs").glob("*.jar"))
                with ZipFile(jar) as z:
                    files = {entry: z.read(entry) for entry in z.namelist()}
                with ZipFile(jar, "w") as z:
                    for path, data in files.items():
                        z.writestr(path, data.replace(old, new))
                with self.assertRaises(ValueError):
                    cf.run(self.root, line, True, "2.0.0")
        self.request.assert_not_called()

    def test_mixed_versions_rejected(self):
        p = self.root / "forge-1.20.1/gradle.properties"
        p.write_text(p.read_text().replace("2.0.0", "2.0.1"))
        with self.assertRaises(ValueError):
            cf.run(self.root, "", True, "2.0.0")
        self.request.assert_not_called()
