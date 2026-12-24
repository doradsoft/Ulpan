package com.doradsoft.ulpan.opposites

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Where a picture is in the square of a scene: the middle [x], the bottom [foot] and the [height], as parts of the square. [sx] and [sy] stretch it. Keep everything here in sync with SwiftUI. */
internal data class Pose(val x: Float, val foot: Float, val height: Float, val sx: Float = 1f, val sy: Float = 1f, val alpha: Float = 1f, val turn: Float = 0f)

/** A picture that goes from one pose to the other while the scene turns into its opposite. */
internal data class Layer(val picture: String, val from: Pose, val to: Pose = from)

/** The sky from its top to its bottom, and the floor. */
internal data class Look(val top: Long, val bottom: Long, val floor: Long)

/** A scene that shows [a], and that a finger turns into [b] by moving along ([dx], [dy]). */
internal enum class Scene(val a: Reading, val b: Reading, val from: Look, val to: Look, val dx: Float, val dy: Float, val layers: List<Layer>) {
    BIG(
        Reading("ג|דול", "ɡa|dˈol"), Reading("ק|טן", "ka|tˈan"), Look(0xFFA9DDF5, 0xFFE8F8FE, 0xFF8CC66B), Look(0xFFA9DDF5, 0xFFE8F8FE, 0xFF8CC66B), 0f, 1f,
        listOf(
            Layer("elephant", Pose(0.42f, 0.92f, 0.8f), Pose(0.42f, 0.92f, 0.18f)),
            Layer("mouse", Pose(0.9f, 0.94f, 0.13f)),
        ),
    ),
    DAY(
        Reading("יום", "jˈom"), Reading("לי|לה", "lˈaj|la"), Look(0xFF8AD4F7, 0xFFE3F6FD, 0xFF8CC66B), Look(0xFF1B2550, 0xFF46558F, 0xFF3F6B4E), 0f, 1f,
        listOf(
            Layer("stars", Pose(0.5f, 0.62f, 0.6f, alpha = 0f), Pose(0.5f, 0.62f, 0.6f)),
            Layer("sun", Pose(0.76f, 0.34f, 0.28f), Pose(0.76f, 0.95f, 0.28f, alpha = 0f)),
            Layer("moon", Pose(0.24f, -0.1f, 0.26f, alpha = 0f), Pose(0.24f, 0.34f, 0.26f)),
            Layer("house", Pose(0.5f, 0.93f, 0.52f)),
        ),
    ),
    OPEN(
        Reading("פ|תו|ח", "pa|tˈu|aχ"), Reading("ס|גור", "sa|ɡˈuʁ"), Look(0xFFF6E3C8, 0xFFFBF1E0, 0xFFC98B5A), Look(0xFFF6E3C8, 0xFFFBF1E0, 0xFFC98B5A), 1f, 0f,
        listOf(
            Layer("door_room", Pose(0.5f, 0.95f, 0.9f)),
            Layer("door_leaf", Pose(0.266f, 0.95f, 0.857f, sx = 0.16f), Pose(0.5f, 0.95f, 0.857f)),
        ),
    ),
    FULL(
        Reading("מ|לא", "ma|lˈe"), Reading("ריק", "ʁˈek"), Look(0xFFFFE9C2, 0xFFFFF6E3, 0xFFE3B778), Look(0xFFFFE9C2, 0xFFFFF6E3, 0xFFE3B778), 0f, -1f,
        listOf(
            Layer("glass_back", Pose(0.5f, 0.95f, 0.704f)),
            Layer("glass_juice", Pose(0.5f, 0.92f, 0.62f), Pose(0.5f, 0.92f, 0.62f, sy = 0.03f)),
            Layer("glass_front", Pose(0.5f, 0.95f, 0.86f)),
        ),
    ),
    HOT(
        Reading("חם", "χˈam"), Reading("קר", "kˈaʁ"), Look(0xFFFFC46B, 0xFFFFECC0, 0xFFF0C98A), Look(0xFF8FB6D9, 0xFFE9F3FA, 0xFFF7FBFE), 0f, 1f,
        listOf(
            Layer("sun", Pose(0.13f, 0.27f, 0.24f), Pose(0.13f, 0.27f, 0.24f, alpha = 0f)),
            Layer("snow_cloud", Pose(0.14f, 0.28f, 0.24f, alpha = 0f), Pose(0.14f, 0.28f, 0.24f)),
            Layer("child", Pose(0.46f, 0.98f, 0.88f)),
            Layer("child_cold", Pose(0.46f, 0.98f, 0.88f, alpha = 0f), Pose(0.46f, 0.98f, 0.88f)),
            Layer("child_hot", Pose(0.46f, 0.98f, 0.88f), Pose(0.46f, 0.98f, 0.88f, alpha = 0f)),
            Layer("thermo_back", Pose(0.87f, 0.93f, 0.7f)),
            Layer("thermo_red", Pose(0.87f, 0.79f, 0.5f), Pose(0.87f, 0.79f, 0.5f, sy = 0.15f)),
        ),
    ),
    HAPPY(
        Reading("ש|מ|ח", "sa|mˈe|aχ"), Reading("ע|צוב", "ʔa|tsˈuv"), Look(0xFFA9DDF5, 0xFFFFF3D0, 0xFF8CC66B), Look(0xFF8A97AB, 0xFFC9D2DC, 0xFF7C9A78), 1f, 0f,
        listOf(
            Layer("sun", Pose(0.14f, 0.27f, 0.24f), Pose(0.14f, 0.27f, 0.24f, alpha = 0f)),
            Layer("rain_cloud", Pose(0.14f, 0.28f, 0.24f, alpha = 0f), Pose(0.14f, 0.28f, 0.24f)),
            Layer("kid_girl_sad", Pose(0.42f, 0.95f, 0.8f)),
            Layer("kid_girl", Pose(0.42f, 0.95f, 0.8f), Pose(0.42f, 0.95f, 0.8f, alpha = 0f)),
            Layer("teddy", Pose(0.76f, 0.95f, 0.36f), Pose(1.5f, 0.95f, 0.36f, alpha = 0f)),
        ),
    ),
    UP(
        Reading("ל|מע|לה", "le|mˈa|la"), Reading("ל|מ|טה", "le|mˈa|ta"), Look(0xFF8AD4F7, 0xFFE3F6FD, 0xFF8CC66B), Look(0xFF8AD4F7, 0xFFE3F6FD, 0xFF8CC66B), 0f, 1f,
        listOf(
            Layer("cloud", Pose(0.18f, 0.3f, 0.2f)),
            Layer("tree_green", Pose(0.84f, 0.95f, 0.62f)),
            Layer("balloon", Pose(0.48f, 0.44f, 0.4f), Pose(0.48f, 0.96f, 0.4f)),
        ),
    ),
    LONG(
        Reading("א|רוך", "ʔa|ʁˈoχ"), Reading("ק|צר", "ka|tsˈaʁ"), Look(0xFFE7F1FB, 0xFFFFFFFF, 0xFFC98B5A), Look(0xFFE7F1FB, 0xFFFFFFFF, 0xFFC98B5A), -1f, 0f,
        listOf(
            Layer("pencil_end", Pose(0.172f, 0.608f, 0.176f)),
            Layer("pencil_body", Pose(0.484f, 0.6f, 0.16f), Pose(0.273f, 0.6f, 0.16f, sx = 0.12f)),
            Layer("pencil_tip", Pose(0.812f, 0.6f, 0.16f), Pose(0.39f, 0.6f, 0.16f)),
        ),
    ),
    HEAVY(
        Reading("כ|בד", "ka|vˈed"), Reading("קל", "kˈal"), Look(0xFFF3E4F7, 0xFFFFFFFF, 0xFFC98B5A), Look(0xFFF3E4F7, 0xFFFFFFFF, 0xFFC98B5A), 0f, -1f,
        listOf(
            Layer("scale_plate", Pose(0.5f, 0.56f, 0.08f), Pose(0.5f, 0.5f, 0.08f)),
            Layer("scale_base", Pose(0.5f, 0.95f, 0.42f)),
            Layer("needle", Pose(0.5f, 0.889f, 0.2f, turn = 110f), Pose(0.5f, 0.889f, 0.2f, turn = -100f)),
            Layer("stone", Pose(0.5f, 0.51f, 0.4f), Pose(0.5f, 0.45f, 0.4f, alpha = 0f)),
            Layer("feather", Pose(0.5f, 0.49f, 0.26f, alpha = 0f), Pose(0.5f, 0.43f, 0.26f)),
        ),
    ),
    FAST(
        Reading("מ|היר", "ma|hˈiʁ"), Reading("אי|טי", "ʔi|tˈi"), Look(0xFF8AD4F7, 0xFFE3F6FD, 0xFF8D97A3), Look(0xFF8AD4F7, 0xFFE3F6FD, 0xFF8D97A3), -1f, 0f,
        listOf(
            Layer("speed_lines", Pose(0.84f, 0.8f, 0.26f), Pose(1.1f, 0.8f, 0.26f, alpha = 0f)),
            Layer("car", Pose(0.4f, 0.88f, 0.38f)),
            Layer("gauge", Pose(0.5f, 0.36f, 0.3f)),
            Layer("needle", Pose(0.5f, 0.46f, 0.3f, turn = 62f), Pose(0.5f, 0.46f, 0.3f, turn = -62f)),
        ),
    ),
    WET(
        Reading("ר|טוב", "ʁa|tˈuv"), Reading("י|בש", "ja|vˈeʃ"), Look(0xFF8A97AB, 0xFFC9D2DC, 0xFF8CC66B), Look(0xFF8AD4F7, 0xFFE3F6FD, 0xFF8CC66B), 1f, 0f,
        listOf(
            Layer("rain_cloud", Pose(0.14f, 0.26f, 0.24f), Pose(0.14f, 0.26f, 0.24f, alpha = 0f)),
            Layer("sun", Pose(0.86f, 0.26f, 0.24f, alpha = 0f), Pose(0.86f, 0.26f, 0.24f)),
            Layer("puddle", Pose(0.5f, 0.98f, 0.1f), Pose(0.5f, 0.98f, 0.1f, sx = 0.1f, alpha = 0f)),
            Layer("garment_shirt", Pose(0.5f, 0.84f, 0.62f)),
            Layer("rope_line", Pose(0.5f, 0.33f, 0.12f)),
            Layer("drops", Pose(0.5f, 0.88f, 0.56f), Pose(0.5f, 1.06f, 0.56f, alpha = 0f)),
        ),
    ),
    NEW(
        Reading("ח|דש", "χa|dˈaʃ"), Reading("י|שן", "ja|ʃˈan"), Look(0xFFFFE7A0, 0xFFFFF8DF, 0xFFE3B778), Look(0xFFB9AE9B, 0xFFE3DCCE, 0xFFA58C6B), 0f, 1f,
        listOf(
            Layer("teddy", Pose(0.5f, 0.95f, 0.84f)),
            Layer("patches", Pose(0.5f, 0.95f, 0.84f, alpha = 0f), Pose(0.5f, 0.95f, 0.84f)),
            Layer("sparkles", Pose(0.84f, 0.46f, 0.34f), Pose(0.84f, 0.46f, 0.34f, alpha = 0f)),
        ),
    ),
    STRONG(
        Reading("ח|זק", "χa|zˈak"), Reading("ח|לש", "χa|lˈaʃ"), Look(0xFFFFD9A8, 0xFFFFF3E0, 0xFFB98A5E), Look(0xFFD5DBE3, 0xFFF1F4F7, 0xFFB98A5E), 0f, 1f,
        listOf(
            // The bar rests on the shoulders, behind the head.
            Layer("barbell", Pose(0.5f, 0.55f, 0.17f), Pose(0.5f, 0.98f, 0.17f)),
            Layer("kid_boy_lift", Pose(0.5f, 0.95f, 0.66f), Pose(0.5f, 0.95f, 0.66f, alpha = 0f)),
            Layer("kid_boy", Pose(0.5f, 0.95f, 0.66f, alpha = 0f), Pose(0.5f, 0.95f, 0.66f)),
        ),
    ),;

    val pair get() = Contrast(a, b, this)
}

/** Two opposite words, with a scene when they can be seen. */
internal data class Contrast(val a: Reading, val b: Reading, val scene: Scene? = null)

private val easy = listOf(Scene.BIG, Scene.DAY, Scene.OPEN, Scene.FULL, Scene.HOT, Scene.HAPPY, Scene.UP)
private val further = listOf(Scene.LONG, Scene.HEAVY, Scene.FAST, Scene.WET, Scene.NEW, Scene.STRONG)

internal val traits = listOf(
    Contrast(Reading("נ|דיב", "na|dˈiv"), Reading("קמ|צן", "kam|tsˈan")), Contrast(Reading("ע|ניו", "ʔa|nˈav"), Reading("ג|אוו|תן", "ɡa|ʔav|tˈan")),
    Contrast(Reading("ח|רוץ", "χa|ʁˈuts"), Reading("עצ|לן", "ʔats|lˈan")), Contrast(Reading("ג|לוי", "ɡa|lˈuj"), Reading("נס|תר", "nis|tˈaʁ")),
    Contrast(Reading("זמ|ני", "zma|nˈi"), Reading("ק|בו|ע", "ka|vˈu|a")), Contrast(Reading("מוק|דם", "muk|dˈam"), Reading("מ|או|חר", "me|ʔu|χˈaʁ")),
    Contrast(Reading("א|מיץ", "ʔa|mˈits"), Reading("פח|דן", "paχ|dˈan")), Contrast(Reading("ע|מוק", "ʔa|mˈok"), Reading("ר|דוד", "ʁa|dˈud")),
)
internal val ideas = listOf(
    Contrast(Reading("מופ|שט", "muf|ʃˈat"), Reading("מו|ח|שי", "mu|χa|ʃˈi")), Contrast(Reading("י|זום", "ja|zˈum"), Reading("אק|ר|אי", "ʔak|ʁa|ʔˈi")),
    Contrast(Reading("ק|בו|ע", "ka|vˈu|a"), Reading("א|ר|עי", "ʔa|ʁa|ʔˈi")), Contrast(Reading("מ|תון", "ma|tˈun"), Reading("קי|צו|ני", "ki|tso|nˈi")),
    Contrast(Reading("נ|דיר", "na|dˈiʁ"), Reading("ש|כי|ח", "ʃa|χˈi|aχ")), Contrast(Reading("מ|פו|רש", "me|fo|ʁˈaʃ"), Reading("מ|רו|מז", "me|ʁu|mˈaz")),
    Contrast(Reading("או|בייק|טי|בי", "ʔo|bjek|tˈi|vi"), Reading("סו|בייק|טי|בי", "su|bjek|tˈi|vi")), Contrast(Reading("אופ|טי|מי", "ʔop|tˈi|mi"), Reading("פ|סי|מי", "pe|sˈi|mi")),
)

/** A part of a story, and the word after it with its opposite. */
internal data class Bit(val text: Reading, val from: Reading, val to: Reading)

/** A story that turns into its opposite word by word. */
internal enum class Story(val bits: List<Bit>, val deep: Boolean) {
    NEIGHBOR(
        listOf(
            Bit(Reading("ה|ש|כן", "ha|ʃa|χˈen"), Reading("ה|נ|דיב", "ha|na|dˈiv"), Reading("ה|קמ|צן", "ha|kam|tsˈan")),
            Bit(Reading("ה|גי|ע", "hi|ɡˈi|a"), Reading("מוק|דם", "muk|dˈam"), Reading("מ|או|חר", "me|ʔu|χˈaʁ")),
            Bit(Reading("עם פ|תק", "ʔˈim pˈe|tek"), Reading("ג|לוי", "ɡa|lˈuj"), Reading("נס|תר", "nis|tˈaʁ")),
        ), false,
    ),
    BUILDER(
        listOf(
            Bit(Reading("ה|י|לד", "ha|jˈe|led"), Reading("ה|ח|רוץ", "he|χa|ʁˈuts"), Reading("ה|עצ|לן", "ha|ʔats|lˈan")),
            Bit(Reading("ב|נה א|רון", "ba|nˈa ʔa|ʁˈon"), Reading("ק|בו|ע", "ka|vˈu|a"), Reading("זמ|ני", "zma|nˈi")),
            Bit(Reading("עם ש|לט", "ʔˈim ʃˈe|let"), Reading("ג|דול", "ɡa|dˈol"), Reading("ק|טן", "ka|tˈan")),
        ), false,
    ),
    KING(
        listOf(
            Bit(Reading("ה|מ|לך", "ha|mˈe|leχ"), Reading("ה|ע|ניו", "he|ʔa|nˈav"), Reading("ה|ג|אוו|תן", "ha|ɡa|ʔav|tˈan")),
            Bit(Reading("ר|כב", "ʁa|χˈav"), Reading("ל|אט", "le|ʔˈat"), Reading("מ|הר", "ma|hˈeʁ")),
            Bit(Reading("אל ש|ער", "ʔˈel ʃˈa|ʔaʁ"), Reading("פ|תו|ח", "pa|tˈu|aχ"), Reading("ס|גור", "sa|ɡˈuʁ")),
        ), false,
    ),
    IDEA(
        listOf(
            Bit(Reading("ה|ר|ע|יון", "ha|ʁa|ʔa|jˈon"), Reading("מופ|שט", "muf|ʃˈat"), Reading("מו|ח|שי", "mu|χa|ʃˈi")),
            Bit(Reading("ו|ה|דוג|מה", "ve|ha|duɡ|mˈa"), Reading("נ|די|רה", "ne|di|ʁˈa"), Reading("שכי|חה", "ʃχi|χˈa")),
        ), true,
    ),
    MEETING(
        listOf(
            Bit(Reading("ה|פגי|שה", "ha|pɡi|ʃˈa"), Reading("י|זו|מה", "je|zu|mˈa"), Reading("אק|ר|אית", "ʔak|ʁa|ʔˈit")),
            Bit(Reading("ו|ה|מש|רד", "ve|ha|mis|ʁˈad"), Reading("א|ר|עי", "ʔa|ʁa|ʔˈi"), Reading("ק|בו|ע", "ka|vˈu|a")),
        ), true,
    ),
    STAND(
        listOf(
            Bit(Reading("ה|עמ|דה", "ha|ʔem|dˈa"), Reading("מ|תו|נה", "me|tu|nˈa"), Reading("קי|צו|נית", "ki|tso|nˈit")),
            Bit(Reading("ו|ה|הס|בר", "ve|ha|hes|bˈeʁ"), Reading("מ|פו|רש", "me|fo|ʁˈaʃ"), Reading("מ|רו|מז", "me|ʁu|mˈaz")),
        ), true,
    ),
    FORECAST(
        listOf(
            Bit(Reading("ה|ד|עה", "ha|de|ʔˈa"), Reading("או|בייק|טי|בית", "ʔo|bjek|tˈi|vit"), Reading("סו|בייק|טי|בית", "su|bjek|tˈi|vit")),
            Bit(Reading("ו|ה|ת|ח|זית", "ve|ha|ta|χa|zˈit"), Reading("אופ|טי|מית", "ʔop|tˈi|mit"), Reading("פ|סי|מית", "pe|sˈi|mit")),
        ), true,
    );

    fun round(random: Random): StoryRound {
        val others = entries.filter { it != this && it.deep == deep }.flatMap { it.bits }.map { it.to }.filter { word -> bits.none { it.to == word || it.from == word } }
        return StoryRound(bits, (bits.map { it.to } + others.shuffled(random).take(if (deep) 2 else 1)).shuffled(random), oppositeTale)
    }
}

internal fun oppositeRounds(level: Difficulty, random: Random): List<Challenge> {
    fun turns(scenes: List<Scene>) = scenes.map { TurnRound(it, random.nextBoolean()) }
    return when (level) {
        Difficulty.BABY -> {
            val scenes = easy.shuffled(random)
            turns(scenes.take(4)) + MirrorRound(scenes.drop(4).take(2).map { it.pair }, random)
        }
        Difficulty.LITTLE -> {
            val scenes = further.shuffled(random)
            val (first, second) = turns(scenes.take(2))
            listOf(first, MirrorRound(scenes.drop(2).take(3).map { it.pair }, random), second, MirrorRound((scenes.take(2) + scenes.last()).map { it.pair }, random))
        }
        else -> {
            val words = (if (level == Difficulty.BIG) traits else ideas).shuffled(random)
            val stories = Story.entries.filter { it.deep == (level == Difficulty.TEEN) }.shuffled(random)
            listOf(MirrorRound(words.take(4), random), stories[0].round(random), MirrorRound(words.drop(4), random), stories[1].round(random))
        }
    }
}
