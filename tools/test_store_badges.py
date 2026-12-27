import json
import unittest

from store_badges import app_store_listing, badges, play_listing


class StoreBadgesTest(unittest.TestCase):
    def test_play_listing(self):
        html = 'x "141": [[["0.13.0"]]] <div aria-label="Rated 4.7 stars out of five stars">'
        self.assertEqual(("0.13.0", 4.7), play_listing(html))
        self.assertEqual((None, None), play_listing("<html></html>"))

    def test_app_store_reports_no_ratings_as_zero(self):
        listing = {"version": "0.12.1", "averageUserRating": 0, "userRatingCount": 0}
        self.assertEqual(("0.12.1", None), app_store_listing(json.dumps({"results": [listing]})))
        listing.update(averageUserRating=4.5, userRatingCount=2)
        self.assertEqual(("0.12.1", 4.5), app_store_listing(json.dumps({"results": [listing]})))
        self.assertEqual((None, None), app_store_listing('{"results": []}'))

    def test_badges_never_show_a_made_up_value(self):
        self.assertEqual("none yet", badges("0.13.0", None, "Google Play", "googleplay")["rating"]["message"])
        self.assertEqual("4.7/5", badges("0.13.0", 4.7, "Google Play", "googleplay")["rating"]["message"])
        for version in (None, "Varies with device"):
            with self.assertRaises(ValueError):
                badges(version, 5.0, "Google Play", "googleplay")


if __name__ == "__main__":
    unittest.main()
