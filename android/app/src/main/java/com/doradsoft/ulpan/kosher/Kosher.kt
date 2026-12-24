package com.doradsoft.ulpan.kosher

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** A cabinet of the kitchen, or a station that makes a vessel kosher. */
internal enum class Zone(val reading: Reading, val color: Long, val picture: String? = null) {
    MEAT(Reading("ב|ש|רי", "be|sa|ʁˈi"), 0xFFD8443C),
    DAIRY(Reading("ח|ל|בי", "χa|la|vˈi"), 0xFF3B82D6),
    PAREVE(Reading("פר|ווה", "pˈaʁ|ve"), 0xFF4BA35A),
    BOIL(Reading("הג|ע|לה", "haɡ|ʔa|lˈa"), 0xFF3F9CC4, "pot"),
    FIRE(Reading("לי|בון", "li|bˈun"), 0xFFE07B2A, "flame"),
    BROKEN(Reading("אין ת|ק|נה", "ʔˈejn ta|ka|nˈa"), 0xFF8A7B6A, "shards"),
}

private val ofMeat = Reading("זה ב|שר", "zˈe ba|sˈaʁ")
private val ofMilk = Reading("זה מ|ח|לב", "zˈe me|χa|lˈav")
private val ofNeither = Reading("לא ב|שר ו|לא ח|לב", "lˈo ba|sˈaʁ ve|lˈo χa|lˈav")
private val readLabel = Reading("קר|או את ה|ת|ווית", "kiʁ|ʔˈu ʔˈet ha|ta|vˈit")
private val boiled = Reading("ב|לע ב|מ|ים רות|חים", "ba|lˈa be|mˈa|jim ʁot|χˈim")
private val burnt = Reading("ב|לע על ה|אש", "ba|lˈa ʔˈal ha|ʔˈeʃ")
private val clay = Reading("ח|רס לא פו|לט", "χˈe|ʁes lˈo po|lˈet")
private val meatTool = Reading("זה כלי ב|ש|רי", "zˈe klˈi be|sa|ʁˈi")
private val dairyTool = Reading("זה כלי ח|ל|בי", "zˈe klˈi χa|la|vˈi")

/** A food or a vessel, where it belongs and why. A package has a [label]. [badge] is the pot that a food was cooked in. */
internal enum class Ware(val picture: String, val reading: Reading, val zone: Zone, val reason: Reading, val label: Boolean = false, val badge: String? = null) {
    CHICKEN("chicken", Reading("עוף", "ʔˈof"), Zone.MEAT, ofMeat),
    STEAK("meat", Reading("ב|שר", "ba|sˈaʁ"), Zone.MEAT, ofMeat),
    STEW("soup", Reading("מ|רק ב|שר", "me|ʁˈak ba|sˈaʁ"), Zone.MEAT, ofMeat),
    MILK("milk_carton", Reading("ח|לב", "χa|lˈav"), Zone.DAIRY, ofMilk),
    CHEESE("cheese", Reading("גבי|נה", "ɡvi|nˈa"), Zone.DAIRY, ofMilk),
    YOGURT("yogurt", Reading("יו|גורט", "jˈo|ɡuʁt"), Zone.DAIRY, ofMilk),
    BUTTER("butter", Reading("חמ|אה", "χem|ʔˈa"), Zone.DAIRY, ofMilk),
    APPLE("apple", Reading("ת|פו|ח", "ta|pˈu|aχ"), Zone.PAREVE, ofNeither),
    CARROT("carrot", Reading("ג|זר", "ɡˈe|zeʁ"), Zone.PAREVE, ofNeither),
    EGG("egg", Reading("בי|צה", "bej|tsˈa"), Zone.PAREVE, ofNeither),
    FISH("fish", Reading("דג", "dˈaɡ"), Zone.PAREVE, ofNeither),
    BREAD("bread", Reading("ל|חם", "lˈe|χem"), Zone.PAREVE, ofNeither),
    TOMATO("tomato", Reading("ע|גב|ניי|ה", "ʔa|ɡva|ni|jˈa"), Zone.PAREVE, ofNeither),
    POTATO("potato", Reading("ת|פו|ח א|ד|מה", "ta|pˈu|aχ ʔa|da|mˈa"), Zone.PAREVE, ofNeither),
    CHOCOLATE("chocolate", Reading("כ|שר ח|ל|בי", "ka|ʃˈeʁ χa|la|vˈi"), Zone.DAIRY, readLabel, true),
    COOKIE("cookie", Reading("ב|חז|קת ח|ל|בי", "be|χez|kˈat χa|la|vˈi"), Zone.DAIRY, readLabel, true),
    SNACK("snack", Reading("כ|שר פר|ווה", "ka|ʃˈeʁ pˈaʁ|ve"), Zone.PAREVE, readLabel, true),
    CEREAL("cereal", Reading("כ|שר פר|ווה", "ka|ʃˈeʁ pˈaʁ|ve"), Zone.PAREVE, readLabel, true),
    CAN("tin", Reading("כ|שר ב|ש|רי", "ka|ʃˈeʁ be|sa|ʁˈi"), Zone.MEAT, readLabel, true),
    MEAT_SPOON("spoon_meat", Reading("כף ב|ש|רית", "kˈaf be|sa|ʁˈit"), Zone.MEAT, meatTool),
    MEAT_FORK("fork_meat", Reading("מז|לג ב|ש|רי", "maz|lˈeɡ be|sa|ʁˈi"), Zone.MEAT, meatTool),
    MEAT_KNIFE("knife_meat", Reading("ס|כין ב|ש|רי", "sa|kˈin be|sa|ʁˈi"), Zone.MEAT, meatTool),
    MEAT_PLATE("plate_meat", Reading("צ|ל|חת ב|ש|רית", "tsa|lˈa|χat be|sa|ʁˈit"), Zone.MEAT, meatTool),
    DAIRY_SPOON("spoon_dairy", Reading("כף ח|ל|בית", "kˈaf χa|la|vˈit"), Zone.DAIRY, dairyTool),
    DAIRY_FORK("fork_dairy", Reading("מז|לג ח|ל|בי", "maz|lˈeɡ χa|la|vˈi"), Zone.DAIRY, dairyTool),
    DAIRY_KNIFE("knife_dairy", Reading("ס|כין ח|ל|בי", "sa|kˈin χa|la|vˈi"), Zone.DAIRY, dairyTool),
    DAIRY_PLATE("plate_dairy", Reading("צ|ל|חת ח|ל|בית", "tsa|lˈa|χat χa|la|vˈit"), Zone.DAIRY, dairyTool),
    POT("pot", Reading("סיר מ|ת|כת", "sˈiʁ ma|tˈe|χet"), Zone.BOIL, boiled),
    SPOON("spoon", Reading("כף מ|ת|כת", "kˈaf ma|tˈe|χet"), Zone.BOIL, boiled),
    GRATE("grill_grate", Reading("ר|שת צלי|יה", "ʁˈe|ʃet tsli|jˈa"), Zone.FIRE, burnt),
    SKEWER("skewer", Reading("שי|פוד", "ʃi|pˈud"), Zone.FIRE, burnt),
    CLAY("clay_pot", Reading("סיר ח|רס", "sˈiʁ χˈe|ʁes"), Zone.BROKEN, clay),
    RICE("rice_bowl", Reading("או|רז מ|סיר ב|ש|רי נ|קי", "ʔˈo|ʁez mi|sˈiʁ be|sa|ʁˈi na|kˈi"), Zone.PAREVE, ofNeither, badge = "pot_meat"),
    PASTA("spaghetti", Reading("א|ט|רי|ות מ|סיר ח|ל|בי", "ʔi|ta|ʁi|jˈot mi|sˈiʁ χa|la|vˈi"), Zone.PAREVE, ofNeither, badge = "pot_dairy"),
}

internal val mixed = Reading("ב|שר ו|ח|לב לא י|חד", "ba|sˈaʁ ve|χa|lˈav lˈo jˈa|χad")
private val remaNo = Reading("ל|כת|חי|לה לא", "le|χat|χi|lˈa lˈo")

/** What goes together on a plate or next to a pot. */
internal enum class Setting(val title: Reading, val picture: String, val dairy: Boolean, val tools: Boolean = false) {
    DAIRY_MEAL(Reading("א|רו|חה ח|ל|בית", "ʔa|ʁu|χˈa χa|la|vˈit"), "plate_dairy", true),
    MEAT_MEAL(Reading("א|רו|חה ב|ש|רית", "ʔa|ʁu|χˈa be|sa|ʁˈit"), "plate_meat", false),
    DAIRY_POT(Reading("סיר ח|ל|בי", "sˈiʁ χa|la|vˈi"), "pot_dairy", true, tools = true),
    MEAT_POT(Reading("סיר ב|ש|רי", "sˈiʁ be|sa|ʁˈi"), "pot_meat", false, tools = true),
    /** Rice that was cooked in a clean pot of meat may be eaten with milk. */
    BY_SHULCHAN_ARUCH(Reading("א|רו|חה ח|ל|בית ל|פי ה|שול|חן ע|רוך", "ʔa|ʁu|χˈa χa|la|vˈit le|fˈi ha|ʃul|χˈan ʔa|ʁˈuχ"), "plate_dairy", true),
    /** The same rice is not eaten with milk to begin with. */
    BY_REMA(Reading("א|רו|חה ח|ל|בית ל|פי ה|ר|מ״א", "ʔa|ʁu|χˈa χa|la|vˈit le|fˈi ha|ʁa|mˈa"), "plate_dairy", true);

    /** Why [ware] does not belong here, or null when it does. */
    fun refusal(ware: Ware): Reading? = when {
        ware == Ware.RICE -> if (this == BY_REMA) remaNo else null
        ware.zone == Zone.PAREVE -> null
        (ware.zone == Zone.DAIRY) == dairy -> null
        tools -> ware.reason
        else -> mixed
    }
}

/** How long a community waits after meat before milk. */
internal enum class Custom(val reading: Reading, val hours: Int) {
    SIX(Reading("מנ|הג רוב יש|ר|אל: שש ש|עות", "min|hˈaɡ ʁˈov jis|ʁa|ʔˈel ʃˈeʃ ʃa|ʔˈot"), 6),
    THREE(Reading("מנ|הג יוצ|אי גר|מ|ניה: ש|לוש ש|עות", "min|hˈaɡ jots|ʔˈej ɡeʁ|mˈan|ja ʃa|lˈoʃ ʃa|ʔˈot"), 3),
    ONE(Reading("מנ|הג י|הו|די הו|לנד: ש|עה א|חת", "min|hˈaɡ je|hu|dˈej hˈo|land ʃa|ʔˈa ʔa|χˈat"), 1),
}

private val foods = listOf(Zone.MEAT, Zone.DAIRY, Zone.PAREVE)

internal fun kosherRounds(level: Difficulty, random: Random): List<Challenge> {
    fun pick(zone: Zone, count: Int, from: IntRange = 0..Ware.POTATO.ordinal) = Ware.entries.filter { it.zone == zone && it.ordinal in from }.shuffled(random).take(count)
    fun meal(setting: Setting, own: Int, pareve: Int, wrong: Int) = GatherRound(setting, (pick(if (setting.dairy) Zone.DAIRY else Zone.MEAT, own) +
        (pick(Zone.PAREVE, 6) - Ware.FISH).take(pareve) + pick(if (setting.dairy) Zone.MEAT else Zone.DAIRY, wrong)).shuffled(random))
    return when (level) {
        Difficulty.BABY -> {
            val meat = pick(Zone.MEAT, 3)
            val milk = pick(Zone.DAIRY, 4)
            listOf(meat.take(1) + milk.take(1), meat.drop(1) + milk[1], meat.take(2) + milk.drop(2)).map { SortRound(it.shuffled(random), foods.take(2)) }
        }
        Difficulty.LITTLE -> {
            val pareve = pick(Zone.PAREVE, 7)
            val meals = listOf(meal(Setting.DAIRY_MEAL, 2, 2, 2), meal(Setting.MEAT_MEAL, 2, 2, 2)).shuffled(random)
            listOf(SortRound((pick(Zone.MEAT, 1) + pick(Zone.DAIRY, 2) + pareve.take(2)).shuffled(random), foods), meals[0],
                SortRound((pick(Zone.MEAT, 2) + pick(Zone.DAIRY, 1) + pareve.drop(2).take(3)).shuffled(random), foods), meals[1])
        }
        Difficulty.BIG -> {
            val tools = Ware.entries.subList(Ware.MEAT_SPOON.ordinal, Ware.DAIRY_PLATE.ordinal + 1)
            listOf(SortRound(Ware.entries.filter { it.label }.shuffled(random), foods), WaitRound(Custom.SIX, random.nextInt(11, 15) * 60, 60),
                GatherRound(listOf(Setting.DAIRY_POT, Setting.MEAT_POT).random(random), (tools.take(4).shuffled(random).take(3) + tools.drop(4).shuffled(random).take(3)).shuffled(random)), RinseRound(random))
        }
        Difficulty.TEEN -> {
            fun nat(setting: Setting) = GatherRound(setting, (listOf(Ware.RICE, Ware.PASTA) + pick(Zone.DAIRY, 1) + pick(Zone.MEAT, 1) + (pick(Zone.PAREVE, 4) - Ware.FISH).take(1)).shuffled(random))
            val customs = Custom.entries.shuffled(random)
            listOf(SortRound(Ware.entries.subList(Ware.POT.ordinal, Ware.CLAY.ordinal + 1).shuffled(random), listOf(Zone.BOIL, Zone.FIRE, Zone.BROKEN)),
                WaitRound(customs[0], random.nextInt(11, 15) * 60 + 30, 30), nat(Setting.BY_SHULCHAN_ARUCH), WaitRound(customs[1], random.nextInt(11, 15) * 60 + 30, 30), nat(Setting.BY_REMA))
        }
    }
}
