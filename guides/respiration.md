# Respiratory system puzzle

The overview, bronchial tree and enlarged alveoli belong to a single
מערכת הנשימה card. Apply the [anatomy board rules](anatomy.md) to each
illustration. Keep the person's right on the viewer's left in the two
frontal views. The close-up has no left or right lung assignment.

* **Overview** locates the nasal cavity, trachea, right lung, left lung and
  diaphragm. The right lung has three lobes and the left has two. See
  [NHLBI's respiratory system guide](https://www.nhlbi.nih.gov/health/lungs/respiratory-system).
* **עץ הסימפונות** follows the trachea through both main bronchi to the
  smaller branches and bronchioles. The right main bronchus is shorter,
  wider and steeper. It branches toward the upper lobe before the middle
  and lower lobes. The left side branches toward two lobes. The drawing
  condenses successive generations of smaller branches. See
  [Airway anatomy](https://www.ncbi.nlm.nih.gov/books/NBK459258/) and
  [Bronchial anatomy](https://www.ncbi.nlm.nih.gov/books/NBK537353/).
* **נאדיות הריאה** shows a bronchiole leading to a group of enlarged air sacs,
  plus a pulmonary arteriole, capillary network and pulmonary venule.
  A blue vessel brings oxygen-poor blood to the network. Blood takes up
  oxygen from the air in the alveoli and flows away on the red side.
  The capillaries are emphasized on the near side to keep the sacs visible.
  See [NHLBI's account of gas exchange](https://www.nhlbi.nih.gov/health/lungs/breathing-benefits).

Run `node tools/respiration-art.mjs` with Sharp in `ios/.build` to redraw
the two close-ups and their ten transparent pieces. Coordinates come from
the native lesson table. The overview remains in `tools/anatomy-art.mjs`.
