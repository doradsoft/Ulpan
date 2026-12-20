# Anatomy board specification

A card contains one stage per distinct illustration. Kotlin and Swift deal
each stage once in a shuffled order. Replay independently changes the
missing pieces and tray order. Each board has five named structures.
The learner places two at Little, three at Big and four at Teen. Visible
structures and a fixed illustrated background give spatial context.
Selecting a piece reads its Hebrew name. Drag just the cutout or tap its
destination. The hint briefly reveals all the structures.

Follow the orientation of the person pictured. Keep diagrams in their
physical orientation in Hebrew. Positions in the source use a 480 × 620
grid with the origin at the top left. The colored diagrams simplify scale,
branching and organ placement to show relationships. Flow arrows mark
direction. Red represents blood richer in oxygen and blue represents
blood with less oxygen. These are diagram conventions.

## Circulation

* The **systemic circuit** connects the left ventricle to the aorta,
  arteries and tissue capillaries. The veins return blood to the right
  atrium through the superior and inferior venae cavae. The head and
  limbs illustrate parallel paths. See [Cleveland Clinic on circulation](https://my.clevelandclinic.org/health/body/circulatory-and-cardiovascular-system).
* The **pulmonary circuit** connects the right ventricle to the lungs by
  blue pulmonary arteries. The lung capillaries receive oxygen, and the
  red pulmonary veins return blood to the left atrium. The drawing spreads
  the lungs above the heart to keep the connections visible. The **heart**
  section locates the four chambers and the aortic arch in a frontal view.
  Both follow [NHLBI’s description of blood flow](https://www.nhlbi.nih.gov/health/heart/blood-flow).
* The **abdominal organs** diagram traces separate arterial branches to
  the liver and each kidney and their venous return to the heart.
  The liver processes nutrients and also receives blood from the digestive
  tract through the portal vein. The illustration focuses on the systemic
  vessels. See [Johns Hopkins on liver function](https://www.hopkinsmedicine.org/health/conditions-and-diseases/liver-anatomy-and-functions).
  The kidneys filter blood and remove waste and excess water. Each kidney
  has an artery and vein as shown by [NIDDK](https://www.niddk.nih.gov/health-information/kidney-disease/kidneys-how-they-work).

## Other systems

* **Nerves** combines the posterior view with a lateral closeup. The
  forehead faces left. Identify the frontal, parietal, occipital and
  temporal lobes and the cerebellum below them. See [Johns Hopkins on
  brain anatomy](https://www.hopkinsmedicine.org/health/conditions-and-diseases/anatomy-of-the-brain).
* **Digestion** combines the overall tract with a schematic detail of the
  stomach, duodenum, liver, gallbladder and pancreas. The duodenum receives
  food from the stomach, bile and pancreatic secretions. See
  [NIDDK on digestion](https://www.niddk.nih.gov/health-information/digestive-diseases/digestive-system-how-it-works).
* The [skeleton](skeleton.md) and [respiratory system](respiration.md)
  guides describe their three diagrams each.

Regenerate the nervous system, digestion and circulation boards with
`node tools/anatomy-art.mjs` after Sharp is installed in `ios/.build`.
