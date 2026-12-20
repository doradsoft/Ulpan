# מערכת השלד

Use the shared [anatomy puzzle](anatomy.md) mechanics on Android and iOS.
Every game includes one overview and two distinct close-ups. Each diagram
has five movable structures and its own fixed landmarks. Positions are
physical coordinates and stay fixed in Hebrew layout. Interpret left and
right from the depicted person's perspective.

* **SKELETON** shows an anterior view. Place the skull, rib cage, five
  lumbar vertebrae, pelvis and the person's left femur. The cervical and
  thoracic regions of the spine stay in the background. The illustration
  distinguishes the lowest two floating rib pairs from the upper pairs.
  See [OpenStax on the vertebral column](https://openstax.org/books/anatomy-and-physiology-2e/pages/7-3-the-vertebral-column)
  and [thoracic cage](https://openstax.org/books/anatomy-and-physiology-2e/pages/7-4-the-thoracic-cage).
* **SKELETON_UPPER** shows the right arm with the palm facing the viewer.
  Place the humerus, radius on the thumb side, ulna on the little-finger
  side, eight carpals and five metacarpals. The thumb has two phalanges
  and each of the other fingers has three. See [OpenStax on the upper limb](https://openstax.org/books/anatomy-and-physiology-2e/pages/8-2-bones-of-the-upper-limb).
* **SKELETON_LOWER** shows the right leg from the front with a top view of
  the foot. Place the patella in front of the knee, the thicker medial tibia,
  the lateral fibula, five metatarsals and fourteen toe bones. The big toe
  is medial and has two phalanges. See [OpenStax on the lower limb](https://openstax.org/books/anatomy-and-physiology-2e/pages/8-4-bones-of-the-lower-limb)
  and the [Academy's Hebrew terms for tibia and fibula](https://terms.hebrew-academy.org.il/munnah?kodErekhIvrit=21093).

The drawings use schematic proportions and color coding for clarity on
small screens. To regenerate the original artwork, run
`node tools/skeleton-art.mjs` at the repository root with Sharp installed
as for the other anatomy illustrations. Each crop comes from
`AnatomyDiagram.kt`, which also supplies the Swift slots.
