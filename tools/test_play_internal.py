import hashlib
import io
import json
import unittest
from pathlib import Path
from unittest.mock import patch
from urllib.error import HTTPError

import play_internal


BUNDLE = b"signed bundle"
UPLOADED = {"versionCode": 6, "sha256": hashlib.sha256(BUNDLE).hexdigest()}
APP = "/androidpublisher/v3/applications/com.doradsoft.ulpan"


def external_change(status=400):
    body = b'{"error":{"message":"A change was made to the application outside of this Edit, please create a new edit."}}'
    return HTTPError("", status, "", {}, io.BytesIO(body))


class PlayInternalTest(unittest.TestCase):
    def setUp(self):
        self.enterContext(patch.dict("os.environ", PLAY_ACCESS_TOKEN="fake-token"))
        self.enterContext(patch.object(Path, "read_bytes", return_value=BUNDLE))
        self.out = self.enterContext(patch("sys.stdout", new_callable=io.StringIO))
        self.http = self.enterContext(patch("play_internal.urlopen"))
        self.sleep = self.enterContext(patch("play_internal.sleep"))

    def run_upload(self, tracks, *responses):
        replies = [{"id": "72"}, {"tracks": tracks}, *responses]
        self.http.side_effect = [
            r if isinstance(r, Exception) else io.BytesIO(json.dumps(r).encode()) for r in replies
        ]
        play_internal.upload(Path("ulpan.aab"), 6)

    @property
    def requests(self):
        return [call.args[0] for call in self.http.call_args_list]

    def assert_discarded(self):
        last = self.requests[-1]
        self.assertEqual((last.method, last.selector), ("DELETE", APP + "/edits/72"))

    def test_upload_only_to_internal_and_check_matching_lifecycle(self):
        self.run_upload([{"track": "production"}, {"track": "internal"}], UPLOADED, {}, {}, {
            "releases": [
                {"activeArtifacts": [{"versionCode": 5}], "releaseLifecycleState": "RELEASE_LIFECYCLE_STATE_PUBLISHED"},
                {"activeArtifacts": [{"versionCode": 6}], "releaseLifecycleState": "RELEASE_LIFECYCLE_STATE_IN_REVIEW"},
            ]
        })
        self.assertEqual([(r.method, r.selector) for r in self.requests], [
            ("POST", APP + "/edits"),
            ("GET", APP + "/edits/72/tracks"),
            ("POST", "/upload" + APP + "/edits/72/bundles?uploadType=media"),
            ("PUT", APP + "/edits/72/tracks/internal"),
            ("POST", APP + "/edits/72:commit?changesInReviewBehavior=ERROR_IF_IN_REVIEW"),
            ("GET", APP + "/tracks/internal/releases"),
        ])
        for req in self.requests:
            self.assertEqual(req.host, "androidpublisher.googleapis.com")
            self.assertEqual(req.get_header("Authorization"), "Bearer fake-token")
        self.assertEqual(self.requests[2].data, BUNDLE)
        self.assertEqual(self.requests[2].get_header("Content-type"), "application/octet-stream")
        self.assertEqual(json.loads(self.requests[3].data), {
            "track": "internal", "releases": [{"versionCodes": ["6"], "status": "completed"}],
        })
        self.assertIn("Submitted for review", self.out.getvalue())
        self.assertNotIn("Published to", self.out.getvalue())

    def test_qa_track_and_confirmed_publication(self):
        self.run_upload([{"track": "qa"}], UPLOADED, {}, {}, {"releases": [{
            "activeArtifacts": [{"versionCode": 6}], "releaseLifecycleState": "RELEASE_LIFECYCLE_STATE_PUBLISHED",
        }]})
        self.assertEqual(self.requests[3].selector, APP + "/edits/72/tracks/qa")
        self.assertEqual(self.requests[-1].selector, APP + "/tracks/qa/releases")
        self.assertIn("Published to internal testers", self.out.getvalue())

    def test_unconfirmed_after_commit_never_discards_edit(self):
        self.run_upload([{"track": "internal"}], UPLOADED, {}, {}, {})
        self.assertEqual(self.requests[-1].method, "GET")
        self.assertIn("Publication is unconfirmed", self.out.getvalue())

    def test_existing_version_rechecks_publication_without_upload(self):
        self.run_upload([{"track": "internal", "releases": [{"versionCodes": ["6"]}]}], {
            "releases": [{"activeArtifacts": [{"versionCode": 6}],
                          "releaseLifecycleState": "RELEASE_LIFECYCLE_STATE_APPROVED_NOT_PUBLISHED"}]
        }, {})
        self.assertEqual([r.method for r in self.requests], ["POST", "GET", "GET", "DELETE"])
        self.assertIn("APPROVED_NOT_PUBLISHED", self.out.getvalue())
        self.assertNotIn("Published to", self.out.getvalue())
        self.assert_discarded()

    def test_skip_older_code_without_upload(self):
        self.run_upload([{"track": "qa"}, {"track": "production",
                         "releases": [{"versionCodes": ["3", "8"]}]}], {})
        self.assertEqual(len(self.requests), 3)
        self.assert_discarded()

    def test_reject_missing_or_ambiguous_internal_track(self):
        for tracks in [[{"track": "production"}], [{"track": "qa"}, {"track": "internal"}]]:
            with self.assertRaisesRegex(RuntimeError, "exactly one"):
                self.run_upload(tracks, {})
            self.assert_discarded()

    def test_abort_before_track_change_on_wrong_version_or_hash(self):
        for override in [{"versionCode": 7}, {"sha256": "bad"}]:
            with self.assertRaisesRegex(RuntimeError, "versionCode or SHA-256"):
                self.run_upload([{"track": "qa"}], {**UPLOADED, **override}, {})
            self.assert_discarded()
        self.assertNotIn("PUT", [r.method for r in self.requests])

    def test_review_conflict_discards_edit_without_retry(self):
        conflict = HTTPError("", 400, "", {}, io.BytesIO(b'{"error":{"message":"already in review"}}'))
        with self.assertRaisesRegex(RuntimeError, "already in review"):
            self.run_upload([{"track": "internal"}], UPLOADED, {}, conflict, {})
        self.assert_discarded()
        self.sleep.assert_not_called()

    def test_external_change_retries_with_new_edit_and_current_tracks(self):
        self.run_upload([{"track": "internal"}], UPLOADED, {}, external_change(), {},
                        {"id": "73"}, {"tracks": [{"track": "qa"}]}, UPLOADED, {}, {}, {})
        self.sleep.assert_called_once_with(3)
        self.assertEqual([(r.method, r.selector) for r in self.requests[5:]], [
            ("DELETE", APP + "/edits/72"),
            ("POST", APP + "/edits"),
            ("GET", APP + "/edits/73/tracks"),
            ("POST", "/upload" + APP + "/edits/73/bundles?uploadType=media"),
            ("PUT", APP + "/edits/73/tracks/qa"),
            ("POST", APP + "/edits/73:commit?changesInReviewBehavior=ERROR_IF_IN_REVIEW"),
            ("GET", APP + "/tracks/qa/releases"),
        ])

    def test_retry_skips_upload_if_newer_version_appeared(self):
        updated = {"track": "internal", "releases": [{"versionCodes": ["7"]}]}
        self.run_upload([{"track": "internal"}], external_change(), {},
                        {"id": "73"}, {"tracks": [updated]}, {})
        self.assertEqual(self.requests[-1].selector, APP + "/edits/73")
        self.assertEqual(self.requests[-1].method, "DELETE")
        self.assertIn("Skipping versionCode 6", self.out.getvalue())

    def test_external_changes_stop_after_three_attempts(self):
        track = {"track": "internal"}
        with self.assertRaises(play_internal.EditInvalidated):
            self.run_upload([track], external_change(), {},
                            {"id": "73"}, {"tracks": [track]}, external_change(), {},
                            {"id": "74"}, {"tracks": [track]}, external_change(), {})
        self.assertEqual(self.sleep.call_count, 2)
        self.assertEqual([r.selector for r in self.requests if r.method == "DELETE"],
                         [APP + "/edits/" + edit for edit in ("72", "73", "74")])

    def test_same_message_with_different_http_status_stops(self):
        with self.assertRaisesRegex(RuntimeError, "HTTP 409"):
            self.run_upload([{"track": "internal"}], external_change(409), {})
        self.assert_discarded()
        self.sleep.assert_not_called()

    def test_lifecycle_error_after_commit_never_retries_upload(self):
        with self.assertRaisesRegex(RuntimeError, "HTTP 400"):
            self.run_upload([{"track": "internal"}], UPLOADED, {}, {}, external_change())
        self.assertEqual(self.requests[-1].selector, APP + "/tracks/internal/releases")
        self.sleep.assert_not_called()
