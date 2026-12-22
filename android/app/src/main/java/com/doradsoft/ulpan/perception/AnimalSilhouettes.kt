package com.doradsoft.ulpan.perception

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.jigsaw.Cutout
import com.doradsoft.ulpan.jigsaw.silhouetteRounds
import kotlin.random.Random

internal fun animalSilhouetteRounds(level: Difficulty, random: Random, today: HebrewDay? = null) =
    silhouetteRounds(
        Animal.entries.map { Cutout(it.image, it.nameReading, today != null && it.matches(today)) },
        level, random,
    )
