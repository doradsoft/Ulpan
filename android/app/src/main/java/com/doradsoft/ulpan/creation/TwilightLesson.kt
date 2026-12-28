package com.doradsoft.ulpan.creation

import androidx.annotation.DrawableRes
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.Reading

/** Avot 5:6 with Bartenura. The two additional opinions stay outside the ten. */
internal data class TwilightGift(@get:DrawableRes val art: Int, val name: Reading, val detail: Reading)

internal val twilightQuestion = Reading("מה נב|רא בין הש|מ|שות?", "mˈa niv|ʁˈa bˈen haʃ|ma|ʃˈot")
internal val twilightAdditions = listOf(
    Reading("ו|יש אומ|רים גם ה|מ|זי|קין, ק|בו|ר|תו של מ|שה ו|אי|לו של אב|ר|הם א|בי|נו.",
        "ve|jˈeʃ ʔom|ʁˈim ɡˈam ha|ma|zi|kˈin ke|vu|ʁa|tˈo ʃˈel mo|ʃˈe ve|ʔe|lˈo ʃˈel ʔav|ʁa|hˈam ʔa|vˈi|nu"),
    Reading("ו|יש אומ|רים גם ה|צבת ה|רא|שו|נה, ש|בה ע|שו צבת א|ח|רת.",
        "ve|jˈeʃ ʔom|ʁˈim ɡˈam ha|tsvˈat ha|ʁi|ʃo|nˈa ʃe|bˈa ʔa|sˈu tsvˈat ʔa|χˈe|ʁet"),
)

internal val twilightGifts = listOf(
    TwilightGift(R.drawable.logo_twilight_earth, Reading("פי ה|א|רץ", "pˈi ha|ʔˈa|ʁets"),
        Reading("ה|א|ד|מה נפ|ת|חה ל|בלו|ע את ק|רח ו|ע|ד|תו.", "ha|ʔa|da|mˈa nif|te|χˈa liv|lˈo|ʔa ʔˈet kˈo|ʁaχ va|ʔa|da|tˈo")),
    TwilightGift(R.drawable.logo_twilight_well, Reading("פי ה|ב|אר", "pˈi ha|be|ʔˈeʁ"),
        Reading("ב|א|רה של מר|ים ליו|ותה את יש|ר|אל ב|מד|בר.", "be|ʔe|ʁˈa ʃˈel miʁ|jˈam liv|tˈa ʔˈet jis|ʁa|ʔˈel ba|mid|bˈaʁ")),
    TwilightGift(R.drawable.logo_twilight_donkey, Reading("פי ה|א|תון", "pˈi ha|ʔa|tˈon"),
        Reading("ה|א|תון די|ב|רה עם בל|עם.", "ha|ʔa|tˈon di|be|ʁˈa ʔˈim bil|ʔˈam")),
    TwilightGift(R.drawable.logo_twilight_rainbow, Reading("ה|ק|שת", "ha|kˈe|ʃet"),
        Reading("אות ל|ברית ש|לא י|היה עוד מ|בול.", "ʔˈot la|bʁˈit ʃe|lˈo ji|hjˈe ʔˈod ma|bˈul")),
    TwilightGift(R.drawable.logo_twilight_manna, Reading("ה|מן", "ha|mˈan"),
        Reading("י|רד ל|יש|ר|אל ב|מד|בר אר|ב|עים ש|נה.", "ja|ʁˈad le|jis|ʁa|ʔˈel ba|mid|bˈaʁ ʔaʁ|ba|ʔˈim ʃa|nˈa")),
    TwilightGift(R.drawable.logo_twilight_staff, Reading("ה|מ|טה", "ha|ma|tˈe"),
        Reading("ב|מ|טה ה|זה נ|ע|שו או|תות.", "ba|ma|tˈe ha|zˈe na|ʔa|sˈu ʔo|tˈot")),
    TwilightGift(R.drawable.logo_twilight_shamir, Reading("ה|ש|מיר", "ha|ʃa|mˈiʁ"),
        Reading("ב|עז|ר|תו חר|תו על אב|ני ה|חו|שן.", "be|ʔez|ʁa|tˈo χaʁ|tˈu ʔˈal ʔav|nˈe ha|χˈo|ʃen")),
    TwilightGift(R.drawable.logo_twilight_letters, Reading("ה|כתב", "ha|ktˈav"),
        Reading("צו|רת ה|או|תי|ות ש|נח|ק|קו ב|לו|חות.", "tsu|ʁˈat ha|ʔo|ti|jˈot ʃe|neχ|ke|kˈu ba|lu|χˈot")),
    TwilightGift(R.drawable.logo_twilight_writing, Reading("ה|מכ|תב", "ha|miχ|tˈav"),
        Reading("את ה|כ|תוב ב|לו|חות הי|ה אפ|שר לק|רוא מ|אר|ב|עה צד|דים.", "ʔˈet ha|ka|tˈuv ba|lu|χˈot ha|jˈa ʔef|ʃˈaʁ lik|ʁˈo me|ʔaʁ|ba|ʔˈa tsda|dˈim")),
    TwilightGift(R.drawable.logo_twilight_tablets, Reading("ה|לו|חות", "ha|lu|χˈot"),
        Reading("שני לו|חות ה|א|בן ש|קי|בל מ|שה ב|הר סי|ני.", "ʃnˈe lu|χˈot ha|ʔˈe|ven ʃe|ki|bˈel mo|ʃˈe be|hˈaʁ si|nˈaj")),
)
