# Illustrations for the classification games

The four taxonomy games share 49 original drawings. A Hebrew name always refers to the same illustration across games. The colors distinguish objects on a white card. Sizes are independent across cards so that even a small organism can fill the available space.

## Sources for distinguishing features

* The [microscopic life notes](microbe-art.md) cover the shapes of the nine microorganisms originally identified by Latin text, budding yeast and bread mold.
* The [Israel Nature and Parks Authority](https://www.parks.org.il/category/amphibia/) illustrates the differences between a frog, a tree frog, a toad, a salamander and a newt. The newt example shows a male with a crest.
* The mushrooms show the closed cap of a [button mushroom](https://www.australianmushrooms.com.au/tips-tricks-facts/), the pores under a [Suillus cap](https://mushrooms.org.il/item/716) and the [gills of a shiitake](https://extension.oregonstate.edu/sites/extd8/files/documents/em9162.pdf).
* Count the limbs on the [octopus and squid](https://www.montereybayaquarium.org/animals-the-ocean/animals-a-to-z/cephalopods), or compare the legs of a [scorpion](https://animals.sandiegozoo.org/animals/scorpion) and a [spider](https://animals.sandiegozoo.org/animals/spider).

## Rebuilding

1. Use the Sharp installation in `ios/.build` from [iOS setup](ios.md).
2. Add the original drawing under [tools/organisms](../tools/organisms). Each function or string provides vector paths in a 120 × 100 coordinate system. Reference the key with the prefix `organism_` in [life.json](../android/app/src/main/assets/life.json).
3. From the repository root run `node tools/organisms/render.mjs`. Check the 240 × 200 transparent WebP files on a white background at phone size. Commit the sources and the resulting files under `android/app/src/main/assets/organisms`. The iOS resource step bundles the same files.
4. Run the affected tests. Each client excludes an unavailable illustration before building its decks. The tests check for missing entries in the shipped set and exercise a missing-image case.
