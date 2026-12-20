package com.doradsoft.ulpan.anatomy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.Reading

/** These cut rectangles are in the illustrator's 480 by 620 physical coordinate space.
 * tools/anatomy-art.mjs crops each piece here. ios/tools/visual.py exports the same slots. */
internal data class Organ(
    val art: Int, val x: Int, val y: Int, val width: Int, val height: Int,
    val name: Reading, val position: String,
) {
    fun frame(board: Rect) = Rect(
        board.topLeft + Offset(x * board.width / 480f, y * board.height / 620f),
        Size(width * board.width / 480f, height * board.height / 620f),
    )
}

internal enum class AnatomyDiagram(val base: Int, val fact: String, val organs: List<Organ>) {
    CIRCULATION(R.drawable.anatomy_circulation,
        "הלב מלפנים · אדום מסמן דם עשיר בחמצן וכחול דם דל בחמצן",
        listOf(
            Organ(R.drawable.anatomy_aortic_arch, 195, 24, 168, 156,
                Reading("ק|שת א|בי ה|עור|קים", "kˈe|ʃet ʔa|vˈi ha|ʔoʁ|kˈim"), "קשת מעל הלב"),
            Organ(R.drawable.anatomy_right_atrium, 62, 225, 128, 119,
                Reading("ע|לי|יה י|מ|נית", "ʔa|li|jˈa je|ma|nˈit"), "חלל עליון משמאל לצופה"),
            Organ(R.drawable.anatomy_right_ventricle, 90, 355, 150, 156,
                Reading("ח|דר י|מ|ני", "χˈe|deʁ je|ma|nˈi"), "חלל תחתון משמאל לצופה"),
            Organ(R.drawable.anatomy_left_atrium, 274, 223, 129, 121,
                Reading("ע|לי|יה שמא|לית", "ʔa|li|jˈa sma|lˈit"), "חלל עליון מימין לצופה"),
            Organ(R.drawable.anatomy_left_ventricle, 245, 355, 157, 198,
                Reading("ח|דר שמא|לי", "χˈe|deʁ sma|lˈi"), "חלל תחתון מימין לצופה"),
        )),
    DIGESTION(R.drawable.anatomy_digestion,
        "המזון עובר מהפה דרך הוושט לקיבה ומשם למעי הדק",
        listOf(
            Organ(R.drawable.anatomy_mouth, 166, 99, 91, 44,
                Reading("פה", "pˈe"), "פתח בחלק התחתון של הפנים"),
            Organ(R.drawable.anatomy_esophagus, 215, 144, 62, 175,
                Reading("ו|שט", "vˈe|ʃet"), "צינור בין הלוע לבטן"),
            Organ(R.drawable.anatomy_liver, 83, 325, 176, 100,
                Reading("כ|בד", "ka|vˈed"), "בטן עליונה משמאל לצופה"),
            Organ(R.drawable.anatomy_stomach, 260, 320, 135, 111,
                Reading("קי|בה", "ke|vˈa"), "בטן עליונה מימין לצופה"),
            Organ(R.drawable.anatomy_intestine, 164, 465, 162, 121,
                Reading("מע|י דק", "me|ʔˈi dˈak"), "פיתולים מוקפים במעי הגס"),
        )),
    NERVES(R.drawable.anatomy_nerves,
        "מבט מאחור · המוח וחוט השדרה הם מערכת העצבים המרכזית",
        listOf(
            Organ(R.drawable.anatomy_cerebrum, 119, 15, 242, 132,
                Reading("ה|מו|ח ה|ג|דול", "ha|mˈo|aχ ha|ɡa|dˈol"), "החלק העליון של הראש"),
            Organ(R.drawable.anatomy_cerebellum, 160, 148, 160, 50,
                Reading("ה|מו|ח ה|ק|טן", "ha|mˈo|aχ ha|ka|tˈan"), "מעל העורף"),
            Organ(R.drawable.anatomy_spinal_cord, 209, 200, 62, 332,
                Reading("חוט ה|שד|רה", "χˈut ha|ʃid|ʁˈa"), "במרכז הגב לאורך עמוד השדרה"),
            Organ(R.drawable.anatomy_left_arm, 6, 250, 202, 332,
                Reading("עצ|בי יד שמאל", "ʔats|bˈej jˈad smˈol"), "היד משמאל לצופה"),
            Organ(R.drawable.anatomy_right_arm, 272, 250, 202, 332,
                Reading("עצ|בי יד י|מין", "ʔats|bˈej jˈad ja|mˈin"), "היד מימין לצופה"),
        )),
    RESPIRATION(R.drawable.anatomy_respiration,
        "מבט מלפנים · בריאה הימנית שלוש אונות ובשמאלית שתיים",
        listOf(
            Organ(R.drawable.anatomy_nasal_cavity, 162, 69, 100, 44,
                Reading("ח|לל ה|אף", "χa|lˈal ha|ʔˈaf"), "בתוך האף"),
            Organ(R.drawable.anatomy_trachea, 210, 166, 60, 186,
                Reading("ק|נה ה|נ|שי|מה", "ke|nˈe ha|ne|ʃi|mˈa"), "צינור בין הגרון לסימפונות"),
            Organ(R.drawable.anatomy_right_lung, 61, 264, 148, 246,
                Reading("רי|אה י|מ|נית", "ʁe|ʔˈa je|ma|nˈit"), "בית החזה משמאל לצופה"),
            Organ(R.drawable.anatomy_left_lung, 271, 264, 148, 246,
                Reading("רי|אה שמא|לית", "ʁe|ʔˈa sma|lˈit"), "בית החזה מימין לצופה"),
            Organ(R.drawable.anatomy_diaphragm, 56, 511, 368, 68,
                Reading("סר|ע|פת", "saʁ|ʔˈe|fet"), "מתחת לריאות"),
        )),
}
