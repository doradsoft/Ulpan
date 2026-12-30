# Offline capital maps

The ערי בירה game uses 39 regional illustrations shared by Android and iOS.
The final column of each `city` row in `quiz_capitals.tsv` gives longitude,
latitude and lowercase country code. The red pin points to the capital.
Gold land and a ring identify its region. The date line runs through Fiji,
so the generator places neighboring polygons on the same side of the seam.

These maps teach location. They omit internal divisions and other countries'
borders. The crop usually centers on the main landmass and nearby islands,
such as metropolitan France or the contiguous United States. Remote
territories can fall outside the ring. The local cylindrical projection
preserves scale at the center of each map. Zoom varies from one map to
another, so use the separate world view for relative distances.

## Sources

Natural Earth publishes its [map data in the public domain](https://www.naturalearthdata.com/about/terms-of-use/).
The generator combines [country shapes](https://www.naturalearthdata.com/downloads/50m-cultural-vectors/50m-admin-0-countries-2/),
[lakes](https://www.naturalearthdata.com/downloads/50m-physical-vectors/50m-lakes-reservoirs/)
and [shaded relief](https://www.naturalearthdata.com/downloads/50m-raster-data/50m-shaded-relief/).
The closer views use the [1:10 million shapes](https://www.naturalearthdata.com/downloads/10m-cultural-vectors/10m-admin-0-countries/)
to preserve the coastlines of small islands.

Most pins are rounded to tenths of a degree. Finer coordinates keep the
pins ashore in [Apia](https://www.geonames.org/4035413/apia.html),
[Lisbon](https://www.geonames.org/6458923/lisboa.html) and
[Dakar](https://www.geonames.org/2253354). These three locations were
checked against [GeoNames](https://www.geonames.org/).

## Rebuild

From the repository root with Node and Python installed, run these
PowerShell commands. The source files live in a temporary folder outside
the app. The generator only writes `world/world_<iso>.webp` in the Android
asset directory. Each image is 960 × 384 pixels.

```powershell
$maps = Join-Path ([IO.Path]::GetTempPath()) 'ulpan-natural-earth'
New-Item -Path $maps -ItemType Directory -Force | Out-Null
$base = 'https://raw.githubusercontent.com/nvkelso/natural-earth-vector/ca96624a56bd078437bca8184e78163e5039ad19/geojson'
foreach ($scale in '10m','50m') {
    foreach ($theme in 'admin_0_countries','lakes') {
        $name = "ne_${scale}_${theme}.geojson"
        Invoke-WebRequest "$base/$name" -OutFile "$maps/$name"
    }
}
Invoke-WebRequest 'https://naturalearth.s3.amazonaws.com/50m_raster/SR_50M.zip' -OutFile "$maps/SR_50M.zip"
Expand-Archive -LiteralPath "$maps/SR_50M.zip" -DestinationPath $maps -Force
npm install --prefix ios/.build --no-save sharp@0.34.5
python tools/quiz_bank.py --check
node tools/world-art.mjs "$maps"
```

When country data changes, regenerate the question banks with
`python tools/quiz_bank.py` first. The map generator checks for duplicate
codes, pins off the selected land and adequate space around the marker.
Inspect the new ring, coastline and capital together at phone size.

## The map puzzle

[world_regions.py](../tools/world_regions.py) draws the boards of יבשות ומדינות into
[world_regions.json](../android/app/src/main/assets/world_regions.json). Run it with
`uv run tools/world_regions.py <folder>`. It downloads the 1:10 million countries of Natural Earth
[as Israel draws them](https://www.naturalearthdata.com/downloads/10m-cultural-vectors/), from the same commit as above.

- **Pins** stand inside their country, where they and their names cover the least of the continent's name.
- **Israel** is one land with the areas that the source draws apart, as in the capital maps.
- **The world** is in the Equal Earth projection, which keeps the true areas, so Africa is seen in its real size.
  The map ends in the Bering Strait. Antarctica is left out, because it has no countries.
- **A continent** is in an equal-area projection around its middle.
  ארץ ישראל is on the map of אסיה from the start, with its name on the sea, because it is too small for a loose piece.
- **Continents** follow the source. The line of the Urals divides Russia between Europe and Asia. Overseas lands,
  such as French Guiana, belong to the continent where they are. Far lands are left out of the shape of a country.
- **Cards** leave out countries on two continents, and Somalia, whose borders are disputed.
  קזחסטן is only in the puzzle of אסיה, where most of it is, and never a question about its continent.
  The source leaves out Abyei, on the southern border of סודן. It is drawn as plain land, so that it does not look like a lake.
  Lands without a name on a board are drawn as plain land. No border here is a statement about a dispute.
