package com.doradsoft.ulpan

import android.icu.text.DateFormat
import android.icu.util.ULocale
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

@Composable
internal fun Home(
    filter: GameFilter,
    update: (GameFilter) -> Unit,
    open: (Game) -> Unit,
    played: Set<Game> = emptySet(),
    openSeries: (GameSeries) -> Unit = {},
    openRandom: (Game) -> Unit = open,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val today by produceState(HebrewDay.today(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = HebrewDay.today()
                delay(30_000)
            }
        }
    }
    val games = remember(filter, today) { filter.games(today) }
    val play: () -> Unit = { DealHistory.pickGame(games)?.let(openRandom) }
    var searching by rememberSaveable { mutableStateOf(false) }
    // Search the filtered catalog before grouping it into rows or series. Keep the library
    // composed underneath the dialog so both scroll axes retain their exact positions.
    // Home is held by the activity's SaveableStateHolder during a game. Only
    // dismissing the dialog explicitly should discard its query and grid state.
    if (searching) GameSearch(games, close = { searching = false }, open = open)
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) FilterDialog(filter, today, close = { choosing = false }) {
        update(it)
        choosing = false
    }
    var info by rememberSaveable { mutableStateOf<InfoPage?>(null) }
    info?.let { page -> InfoDialog(page) { info = null } }
    BoxWithConstraints(Modifier.fillMaxSize().searchShortcut { searching = true }
        .gameKeys(Unit, onEnter = if (searching) null else play), contentAlignment = Alignment.Center) {
        val wide = maxWidth >= 820.dp
        val margin = if (wide) 28.dp else 14.dp
        val grid = remember(maxWidth) { LibraryGrid(maxWidth - margin * 2, wide) }
        val tall = maxHeight >= 720.dp
        val languagesSelected = filter.selected && filter.subcategories.any { it.category == Category.LANGUAGES }
        val sections = remember(filter, games) { filter.rowItems(games) }
        // The list does not keep the state inside its rows, so keep each row's page here.
        val pages = rememberSaveable { HashMap<String, Int>() }
        // Compose and decode only the rows on screen. The whole catalog takes too long on each return from a game.
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = margin).testTag("library"),
            contentPadding = PaddingValues(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            item("welcome") { LibraryItemColumn { Welcome(wide, tall, games.isNotEmpty(), play) { searching = true } } }
            item("filters") {
                LibraryItemColumn {
                    FilterBar(filter, update, choose = { choosing = true })
                    if (filter.seasonal) CalendarSummary(today)
                }
            }
            val missingPack = !filter.languages.hasAvailablePack
            if (games.isEmpty() && !(languagesSelected && missingPack)) item("empty") {
                Column(Modifier.padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("אין משחקים מתאימים לבחירה הזו", color = Ink, fontFamily = Body, fontSize = 20.sp)
                    Box(Modifier.widthIn(max = 290.dp)) { ActionButton("להצגת כל המשחקים") { update(GameFilter()) } }
                }
            }
            for (subject in Category.entries) {
                val rows = sections[subject]
                val showPicker = subject == Category.LANGUAGES && (languagesSelected ||
                    (missingPack && (!filter.selected || filter.subcategories.isEmpty())))
                if (rows == null && !showPicker) continue
                item("subject-${subject.name}", contentType = "subject") { SubjectHeading(subject, wide) }
                if (showPicker) item("languages") {
                    LanguagePicker(filter.languages, { update(filter.copy(languages = it)) },
                        Modifier.widthIn(max = 760.dp).fillMaxWidth().padding(vertical = 8.dp))
                }
                for ((topic, items) in rows.orEmpty()) {
                    // A row whose cards change starts again from its first page.
                    val row = "${topic.name} ${items.joinToString { it.label }}"
                    val paged = items.size > grid.slots
                    item(row, contentType = if (paged) "pager" else "row") {
                        val hasSeries = items.any { it is LibraryItem.SeriesGroup }
                        LibraryRow(topic, items, grid, row, pages, paused = searching) { item ->
                            when (item) {
                                is LibraryItem.Single -> GameCard(item.game, grid.cardWidth, open, hasSeries)
                                is LibraryItem.SeriesGroup -> SeriesCard(item.series, item.games, played, grid.cardWidth, openSeries)
                            }
                        }
                    }
                }
            }
            item("info") {
                LibraryItemColumn {
                    Spacer(Modifier.height(10.dp))
                    InfoLinks { info = it }
                }
            }
        }
    }
}

@Composable
private fun LibraryItemColumn(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, content = content)

@Composable
private fun CalendarSummary(today: HebrewDay) {
    val occasion = Occasion.entries.firstOrNull { today in it }
    val date = remember(today) {
        DateFormat.getInstanceForSkeleton("MMMMd", ULocale("he_IL@calendar=hebrew;numbers=hebr"))
            .format(Date())
    }
    val portion = today.parashot.takeIf { it.isNotEmpty() }
        ?.joinToString("־", prefix = "פרשת ") { it.label }
    val season = when {
        occasion == Occasion.TEVET && today.day < 10 -> "לקראת עשרה בטבת"
        occasion == Occasion.PESACH && today.day < 15 -> "לקראת פסח"
        occasion == Occasion.SUKKOT && today.day < 15 -> "לקראת סוכות"
        occasion == Occasion.ADAR -> if (today.day == 30) "ראש חודש אדר" else null
        else -> occasion?.label
    }
    Text(listOfNotNull(date, season, portion).joinToString("  ·  "),
        Modifier.testTag("calendar-summary"), textAlign = TextAlign.Center,
        fontFamily = Body, fontSize = 17.sp, color = Teal, fontWeight = FontWeight.Bold)
}

@Composable
private fun Welcome(wide: Boolean, tall: Boolean, enabled: Boolean, play: () -> Unit, search: () -> Unit) {
    val title = @Composable {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Image(painterResource(R.drawable.ulpan), null, Modifier.size(if (wide) 88.dp else 58.dp))
                Text(stringResource(R.string.app_name), color = Ink, fontFamily = Heading,
                    fontWeight = FontWeight.ExtraBold, fontSize = if (wide) 58.sp else 38.sp)
            }
            SearchButton(Modifier.align(Alignment.CenterEnd), search)
        }
    }
    val landscape = @Composable { modifier: Modifier ->
        Image(painterResource(R.drawable.landscape), null, modifier.clip(RoundedCornerShape(26.dp)),
            contentScale = ContentScale.Crop)
    }
    val button = @Composable {
        Pressable(Modifier.width(if (wide) 278.dp else 218.dp),
            if (enabled) Teal else Color(0xFF697975), if (enabled) Ink else Color(0xFF46554E),
            enabled = enabled, tag = "play-random", onClick = play) {
            Row(Modifier.fillMaxWidth().padding(vertical = if (wide) 15.dp else 9.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(if (wide) 42.dp else 34.dp)
                    .background(if (enabled) Color(0xFFFFD77C) else Paper, CircleShape)) {
                    drawPath(Path().apply {
                        moveTo(size.width * .37f, size.height * .25f)
                        lineTo(size.width * .76f, center.y)
                        lineTo(size.width * .37f, size.height * .75f)
                        close()
                    }, Ink)
                }
                Text("משחקים", color = Color.White, fontFamily = Body,
                    fontWeight = FontWeight.ExtraBold, fontSize = if (wide) 32.sp else 26.sp)
            }
        }
    }
    if (wide) {
        Row(Modifier.widthIn(max = 1260.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(0.88f), verticalArrangement = Arrangement.spacedBy(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                title()
                button()
            }
            landscape(Modifier.weight(1.2f).height(if (tall) 278.dp else 208.dp))
        }
    } else {
        title()
        Spacer(Modifier.height(6.dp))
        Box(contentAlignment = Alignment.BottomCenter) {
            landscape(Modifier.fillMaxWidth().padding(bottom = 26.dp).height(if (tall) 158.dp else 112.dp))
            button()
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SubjectHeading(subject: Category, wide: Boolean) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(subject.label, Modifier.testTag("subject-${subject.name}").semantics { heading() },
            color = Teal, fontFamily = Heading, fontSize = if (wide) 32.sp else 27.sp,
            fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.weight(1f).height(2.dp).background(Color(0xFFE6D5B8), CircleShape))
    }
}

// All rows share the library viewport. Computing their geometry here avoids a
// nested subcomposition per row during LazyColumn prefetch.
private class LibraryGrid(width: Dp, val wide: Boolean) {
    val gap = if (wide) 16.dp else 10.dp
    val slots = ((width + gap) / ((if (wide) 210.dp else 156.dp) + gap)).toInt().coerceAtLeast(2)
    val cardWidth = ((width + gap) / slots - gap).coerceAtMost(270.dp)
    val buttonSize = 40.dp
    val buttonsThatFit = (width / buttonSize).toInt().coerceAtLeast(1)
}

@Composable
private fun TopicTitle(topic: Subcategory, wide: Boolean) {
    Text(topic.label, Modifier.padding(end = 8.dp).semantics { heading() }, color = Ink, fontFamily = Body,
        fontSize = if (wide) 23.sp else 20.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun LibraryRow(
    topic: Subcategory,
    items: List<LibraryItem>,
    grid: LibraryGrid,
    row: String,
    pages: MutableMap<String, Int>,
    paused: Boolean,
    card: @Composable (LibraryItem) -> Unit,
) {
    val modifier = Modifier.fillMaxWidth().testTag("carousel-${topic.name}")
    val lastStart = items.size - grid.slots
    if (lastStart <= 0) {
        // Without overflow there is no horizontal scroll, timer or page to track.
        Column(modifier.focusGroup()) {
            Box(Modifier.heightIn(min = 36.dp), contentAlignment = Alignment.CenterStart) {
                TopicTitle(topic, grid.wide)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(grid.gap), verticalAlignment = Alignment.CenterVertically) {
                for (item in items) Box(Modifier.width(grid.cardWidth)) { card(item) }
            }
        }
        return
    }

    val pager = remember { PagerState((pages[row] ?: 0).coerceAtMost(lastStart)) { items.size } }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { pages[row] = it } }
    val buttonSize = grid.buttonSize
    val buttonRows = lastStart / grid.buttonsThatFit + 1
    val scope = rememberCoroutineScope()
    val dragging by pager.interactionSource.collectIsDraggedAsState()
    val interaction = remember { MutableInteractionSource() }
    val hovering by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val accessibility = LocalAccessibilityManager.current
    if (!paused && !dragging && !focused && !hovering) {
        LaunchedEffect(lifecycle, pager.settledPage, lastStart) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val interval = 8500L
                delay(accessibility?.calculateRecommendedTimeoutMillis(interval,
                    containsIcons = true, containsText = true, containsControls = true) ?: interval)
                pager.animateScrollToPage((pager.settledPage + 1) % (lastStart + 1), animationSpec = tween(650))
            }
        }
    }
    Column(modifier.hoverable(interaction)
        .onFocusChanged { focused = it.hasFocus }.focusGroup()) {
        // Measure the title at its natural width. Move the page buttons together to the
        // next line when needed, and wrap the buttons themselves on very narrow screens.
        FlowRow(Modifier.fillMaxWidth().heightIn(min = 36.dp),
            horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            TopicTitle(topic, grid.wide)
            FlowRow(
                modifier = if (buttonRows > 1) Modifier.fillMaxWidth() else Modifier,
                maxItemsInEachRow = lastStart / buttonRows + 1,
                horizontalArrangement = Arrangement.Center,
            ) {
                for (index in 0..lastStart) {
                    val current = pager.currentPage == index
                    Box(Modifier.size(buttonSize).clip(CircleShape)
                        .clickable(role = Role.Button) { scope.launch { pager.animateScrollToPage(index) } }
                        .semantics {
                            selected = current
                            contentDescription = "הצגת ${items[index].label}"
                        }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(if (current) 23.dp else 11.dp, 11.dp)
                            .background(if (current) Teal else Color(0xFFCCB993), CircleShape))
                    }
                }
            }
        }
        HorizontalPager(state = pager, pageSize = PageSize.Fixed(grid.cardWidth), pageSpacing = grid.gap,
            modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 5.dp)) { index ->
            card(items[index])
        }
    }
}

@Composable
private fun GameCard(game: Game, width: Dp, open: (Game) -> Unit, hasSeries: Boolean = false) {
    CardFace(gameCardStyle(game), game.title, game.description, width, "game-${game.name}", hasSeries) { open(game) }
}

internal fun gameCardStyle(game: Game): Triple<Int, Color, Color> {
    return when (game) {
        Game.GATES -> Triple(R.drawable.logo_gates, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.FRACTIONS -> Triple(R.drawable.logo_fractions, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.BASKET -> Triple(R.drawable.logo_basket, Color(0xFFFFE1E7), Color(0xFFD6828C))
        Game.SCALES -> Triple(R.drawable.logo_scales, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.TOUR -> Triple(R.drawable.logo_tour, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.TEMPLE -> Triple(R.drawable.logo_temple, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.TYPING -> Triple(R.drawable.logo_typing, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.TRACE -> Triple(R.drawable.logo_trace, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.ADDITION -> Triple(R.drawable.logo_addition, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.DIFFERENCE -> Triple(R.drawable.logo_difference, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.HIDDEN -> Triple(R.drawable.logo_hidden, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.SLICES -> Triple(R.drawable.logo_slices, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.JIGSAW -> Triple(R.drawable.logo_jigsaw, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.MEMORY -> Triple(R.drawable.logo_memory, Color(0xFFFFE7DA), Color(0xFFE39C75))
        Game.SIZE_COMPARE -> Triple(R.drawable.animal_camel, Color(0xFFE0F1FE), Color(0xFF82B2DD))
        Game.PLATES -> Triple(R.drawable.logo_plates, Color(0xFFD7F0E7), Color(0xFF82B6A7))
        Game.ARK -> Triple(R.drawable.logo_ark, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.NUMBERS -> Triple(R.drawable.logo_numbers, Color(0xFFE8E4FF), Color(0xFFA99BDC))
        Game.TRIANGLES -> Triple(R.drawable.logo_triangles, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.ANGLES -> Triple(R.drawable.logo_angles, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.MARK_ANGLES -> Triple(R.drawable.logo_mark_angles, Color(0xFFD7F0E7), Color(0xFF82B6A7))
        Game.COLORS -> Triple(R.drawable.logo_palette, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.BLESSINGS -> Triple(R.drawable.logo_blessings, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.FRAGRANCE -> Triple(R.drawable.logo_fragrance, Color(0xFFE3F3DE), Color(0xFF79AD78))
        Game.SHELF_NUMBERS -> Triple(R.drawable.logo_shelf_numbers, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.SHELF_COLORS -> Triple(R.drawable.logo_shelf_colors, Color(0xFFFFE1E7), Color(0xFFD6828C))
        Game.SHELF_SHAPES -> Triple(R.drawable.logo_shelf_shapes, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.SHELF_ADD -> Triple(R.drawable.logo_shelf_add, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.SHELF_SUBTRACT -> Triple(R.drawable.logo_shelf_subtract, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.SHELF_MULTIPLY -> Triple(R.drawable.logo_shelf_multiply, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.SHELF_POWER -> Triple(R.drawable.logo_shelf_power, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.ROLES -> Triple(R.drawable.logo_roles, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.REFUGE -> Triple(R.drawable.logo_refuge, Color(0xFFD7F0E7), Color(0xFF82B6A7))
        Game.CLOCK -> Triple(R.drawable.logo_clock, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.ANIMAL_SILHOUETTES -> Triple(R.drawable.logo_animals, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.SANCTITY -> Triple(R.drawable.logo_mount_tour, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.JUDEA_SAMARIA_MAP -> Triple(R.drawable.logo_judea_samaria_map, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.CAMPS -> Triple(R.drawable.logo_camps, Color(0xFFD7F0E7), Color(0xFF82B6A7))
        Game.TRIBES -> Triple(R.drawable.logo_tribes, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.NIQQUD_NAMES -> Triple(R.drawable.logo_niqqud_names, Color(0xFFFFE1E7), Color(0xFFD6828C))
        Game.NIQQUD_DRAW -> Triple(R.drawable.logo_niqqud_draw, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.NIQQUD_WORDS -> Triple(R.drawable.logo_niqqud_words, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.MIX_COLORS -> Triple(R.drawable.logo_mix_colors, Color(0xFFFFE1E7), Color(0xFFDA8594))
        Game.CIRCULATION -> Triple(R.drawable.logo_circulation, Color(0xFFFFE1E7), Color(0xFFDB8394))
        Game.DIGESTION -> Triple(R.drawable.logo_digestion, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.NERVES -> Triple(R.drawable.logo_nerves, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.RESPIRATION -> Triple(R.drawable.logo_respiration, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.SKELETON -> Triple(R.drawable.logo_skeleton, Color(0xFFDDEAFF), Color(0xFF96ACD3))
        Game.HORMONES -> Triple(R.drawable.logo_hormones, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.STATES -> Triple(R.drawable.logo_states, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.TEMPERATURE -> Triple(R.drawable.logo_temperature, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.MAGNETS -> Triple(R.drawable.logo_magnets, Color(0xFFFFE1E7), Color(0xFFDA8594))
        Game.ELEMENTS -> Triple(R.drawable.logo_elements, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.DOMAINS -> Triple(R.drawable.logo_domains, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.KINGDOMS -> Triple(R.drawable.logo_kingdoms, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.PHYLA -> Triple(R.drawable.logo_phyla, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.CLASSES -> Triple(R.drawable.logo_classes, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.CIRCUIT -> Triple(R.drawable.logo_circuit, Color(0xFFFFF0C8), Color(0xFFD6A948))
        Game.LOGIC_GATES -> Triple(R.drawable.logo_logic_gates, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.SYMBOL_SERIES -> Triple(R.drawable.logo_symbol_series, Color(0xFFD8F1ED), Color(0xFF7DB8B0))
        Game.ARITHMETIC_SERIES -> Triple(R.drawable.logo_arithmetic_series, Color(0xFFFFDFD2), Color(0xFFD49077))
        Game.ODD_ONE -> Triple(R.drawable.logo_odd_one, Color(0xFFFFE4DB), Color(0xFFD59278))
        Game.MOTION_PATTERNS -> Triple(R.drawable.logo_motion_patterns, Color(0xFFDAF1E7), Color(0xFF85BBA5))
        Game.VISUAL_MATRIX -> Triple(R.drawable.logo_visual_matrix, Color(0xFFE5E3FF), Color(0xFFA99BDC))
        Game.SHAPE_ANALOGY -> Triple(R.drawable.logo_shape_analogy, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.PATTERN_PATCH -> Triple(R.drawable.logo_pattern_patch, Color(0xFFD9ECFF), Color(0xFF89ABD1))
        Game.PAPER_FOLDING -> Triple(R.drawable.logo_paper_folding, Color(0xFFFFE4DB), Color(0xFFD59278))
        Game.NUMBER_FIGURES -> Triple(R.drawable.logo_number_figures, Color(0xFFDAF1E7), Color(0xFF85BBA5))
        Game.PICTURE_EQUATIONS -> Triple(R.drawable.logo_picture_equations, Color(0xFFE5E3FF), Color(0xFFA99BDC))
        Game.HIDDEN_DIGIT -> Triple(R.drawable.logo_hidden_digit, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.INEQUALITIES -> Triple(R.drawable.logo_inequalities, Color(0xFFD9ECFF), Color(0xFF89ABD1))
        Game.WORD_PROBLEMS -> Triple(R.drawable.logo_word_problems, Color(0xFFFFE4DB), Color(0xFFD59278))
        Game.TRAVEL -> Triple(R.drawable.logo_travel, Color(0xFFDAF1E7), Color(0xFF85BBA5))
        Game.ELECTRIC_POWER -> Triple(R.drawable.logo_electric_power, Color(0xFFE5E3FF), Color(0xFFA99BDC))
        Game.WORD_RELATIONS -> Triple(R.drawable.logo_word_relations, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.COMPLETE_SENTENCE -> Triple(R.drawable.logo_complete_sentence, Color(0xFFD9ECFF), Color(0xFF89ABD1))
        Game.NEXT_SENTENCE -> Triple(R.drawable.logo_next_sentence, Color(0xFFFFE4DB), Color(0xFFD59278))
        Game.PASSAGES -> Triple(R.drawable.logo_passages, Color(0xFFDAF1E7), Color(0xFF85BBA5))
        Game.DOT_PUZZLES -> Triple(R.drawable.logo_dot_puzzles, Color(0xFFE5E3FF), Color(0xFFA99BDC))
        Game.CONTINENTS -> Triple(R.drawable.logo_continents, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.FIRST_ZION -> Triple(R.drawable.logo_first_zion, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.CHIEF_RABBIS -> Triple(R.drawable.logo_chief_rabbis, Color(0xFFD9ECFF), Color(0xFF89ABD1))
        Game.CAPITALS -> Triple(R.drawable.logo_capitals, Color(0xFFD9ECFF), Color(0xFF89ABD1))
        Game.ARTICULATION -> Triple(R.drawable.logo_articulation, Color(0xFFDDF3F1), Color(0xFF71B7B0))
        Game.COMPASS -> Triple(R.drawable.logo_compass, Color(0xFFD0EEE5), Color(0xFF72B2A3))
        Game.OPPOSITES -> Triple(R.drawable.logo_opposites, Color(0xFFFFE7D1), Color(0xFFD89452))
        Game.SYNONYMS -> Triple(R.drawable.logo_synonyms, Color(0xFFD9F2EA), Color(0xFF6FB3A0))
        Game.PLURALS -> Triple(R.drawable.logo_plurals, Color(0xFFECE5FF), Color(0xFF9E8BD6))
        Game.MEZUZAH -> Triple(R.drawable.logo_mezuzah, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.TZITZIT -> Triple(R.drawable.logo_tzitzit, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.TEFILLIN -> Triple(R.drawable.logo_tefillin, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.AFTER_BLESSING -> Triple(R.drawable.logo_after_blessing, Color(0xFFFFE7D1), Color(0xFFD89452))
        Game.KOSHER_KITCHEN -> Triple(R.drawable.logo_kosher_kitchen, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.KOSHER_SIGNS -> Triple(R.drawable.logo_kosher_signs, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.CREATION -> Triple(R.drawable.logo_creation, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.ANIMAL_DIET -> Triple(R.drawable.logo_animal_diet, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.ANIMAL_HOMES -> Triple(R.drawable.logo_animal_homes, Color(0xFFFFE7D1), Color(0xFFD89452))
        Game.RECYCLING -> Triple(R.drawable.logo_recycling, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.ROAD_SAFETY -> Triple(R.drawable.logo_road_safety, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.IDF_RANKS -> Triple(R.drawable.logo_idf_ranks, Color(0xFFE6F0D2), Color(0xFF99B476))
        Game.IDF_UNITS -> Triple(R.drawable.logo_idf_units, Color(0xFFE6F0D2), Color(0xFF99B476))
        Game.IDF_DEPOT -> Triple(R.drawable.logo_idf_depot, Color(0xFFE6F0D2), Color(0xFF99B476))
        Game.POLICE_RANKS -> Triple(R.drawable.logo_police_ranks, Color(0xFFDFECFF), Color(0xFF92B2D8))
        Game.POLICE_UNITS -> Triple(R.drawable.logo_police_units, Color(0xFFDFECFF), Color(0xFF92B2D8))
        Game.POLICE_MAP -> Triple(R.drawable.logo_police_map, Color(0xFFDFECFF), Color(0xFF92B2D8))
        Game.POLICE_DEPOT -> Triple(R.drawable.logo_police_depot, Color(0xFFDFECFF), Color(0xFF92B2D8))
        Game.MDA_RANKS -> Triple(R.drawable.logo_mda_ranks, Color(0xFFFFE3E0), Color(0xFFDE9A96))
        Game.MDA_MAP -> Triple(R.drawable.logo_mda_map, Color(0xFFFFE3E0), Color(0xFFDE9A96))
        Game.MDA_DEPOT -> Triple(R.drawable.logo_mda_depot, Color(0xFFFFE3E0), Color(0xFFDE9A96))
        Game.FIRE_RESCUE_RANKS -> Triple(R.drawable.logo_fire_rescue_ranks, Color(0xFFFFF0CD), Color(0xFFDDA956))
        Game.FIRE_RESCUE_UNITS -> Triple(R.drawable.logo_fire_rescue_units, Color(0xFFFFF0CD), Color(0xFFDDA956))
        Game.FIRE_RESCUE_MAP -> Triple(R.drawable.logo_fire_rescue_map, Color(0xFFFFF0CD), Color(0xFFDDA956))
        Game.FIRE_RESCUE_DEPOT -> Triple(R.drawable.logo_fire_rescue_depot, Color(0xFFFFF0CD), Color(0xFFDDA956))
        Game.EMERGENCY -> Triple(R.drawable.logo_emergency, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.PRAYER_ORDER -> Triple(R.drawable.logo_prayer_order, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.OSEH_SHALOM -> Triple(R.drawable.logo_oseh_shalom, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.HAND_WASHING -> Triple(R.drawable.logo_hand_washing, Color(0xFFDCEEFF), Color(0xFF86AEDD))
        Game.SHABBAT_HAVDALAH -> Triple(R.drawable.logo_shabbat_havdalah, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.SHABBAT_MELACHOT -> Triple(R.drawable.logo_shabbat_melachot, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.TERUMOT -> Triple(R.drawable.logo_terumot, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.LULAV -> Triple(R.drawable.logo_lulav, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.HANUKKIAH -> Triple(R.drawable.logo_hanukkiah, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.SHOFAR -> Triple(R.drawable.logo_shofar, Color(0xFFFFE1CD), Color(0xFFDD9770))
        Game.BEIN_ADAM -> Triple(R.drawable.logo_bein_adam, Color(0xFFFFE1E7), Color(0xFFD6828C))
        Game.GENDER_NUMBERS -> Triple(R.drawable.logo_gender_numbers, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.WORD_ROOTS -> Triple(R.drawable.logo_word_roots, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.PHONEMES -> Triple(R.drawable.logo_phonemes, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.WEEKDAYS -> Triple(R.drawable.logo_weekdays, Color(0xFFFFE7D1), Color(0xFFD89452))
        Game.WEATHER -> Triple(R.drawable.logo_weather, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.MOON_PHASES -> Triple(R.drawable.logo_moon_phases, Color(0xFFE5E3FF), Color(0xFFA99BDC))
        Game.SHEKELS -> Triple(R.drawable.logo_shekels, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.SMART_SHOPPING -> Triple(R.drawable.logo_smart_shopping, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.CURRENCY -> Triple(R.drawable.logo_currency, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.DIGITAL_CLOCK -> Triple(R.drawable.logo_digital_clock, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.DIGITAL_DURATION -> Triple(R.drawable.logo_digital_duration, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.ANALOG_DURATION -> Triple(R.drawable.logo_analog_duration, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.LENGTH_MEASURE -> Triple(R.drawable.logo_length_measure, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.KITCHEN_MEASURE -> Triple(R.drawable.logo_kitchen_measure, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.EMOTIONS -> Triple(R.drawable.logo_emotions, Color(0xFFFFE1E7), Color(0xFFD6828C))
        Game.RIVER_CROSSING -> Triple(R.drawable.logo_river_crossing, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.TOWER_OF_HANOI -> Triple(R.drawable.logo_tower_of_hanoi, Color(0xFFFFE7D1), Color(0xFFD89452))
        Game.MAGIC_SQUARES -> Triple(R.drawable.logo_magic_squares, Color(0xFFE5E3FF), Color(0xFFA99BDC))
        Game.MATCHSTICKS -> Triple(R.drawable.logo_matchsticks, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.SYMMETRY -> Triple(R.drawable.logo_symmetry, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.RHYMES -> Triple(R.drawable.logo_rhymes, Color(0xFFFFF0C8), Color(0xFFD6A948))
        Game.FACE_PARTS -> Triple(R.drawable.logo_face_parts, Color(0xFFFFE7D1), Color(0xFFD89452))
        Game.DIRECTION_ODD -> Triple(R.drawable.logo_direction_odd, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.CIPHER -> Triple(R.drawable.logo_cipher, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.CURSIVE_MATCH -> Triple(R.drawable.logo_cursive_match, Color(0xFFFFF0C8), Color(0xFFD6A948))
        Game.MAZE -> Triple(R.drawable.logo_maze, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.GYRO_MAZE -> Triple(R.drawable.logo_gyro_maze, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.CHESS -> Triple(R.drawable.logo_chess, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.CHECKERS -> Triple(R.drawable.logo_checkers, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.PEG_SOLITAIRE -> Triple(R.drawable.logo_peg_solitaire, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.SUDOKU -> Triple(R.drawable.logo_sudoku, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.LANG_DAILY -> Triple(R.drawable.logo_daily_words, Color(0xFFE3F3DE), Color(0xFF79AD78))
        Game.LANG_TALK -> Triple(R.drawable.logo_talk, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.LANG_TORAH -> Triple(R.drawable.logo_torah_words, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.LANG_ROOM -> Triple(R.drawable.logo_lang_room, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.LANG_STORY -> Triple(R.drawable.logo_lang_story, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.LANG_SHOP -> Triple(R.drawable.logo_lang_shop, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.LIGHT_SEQUENCE -> Triple(R.drawable.logo_light_sequence, Color(0xFFE7DEFF), Color(0xFFA794DA))
        Game.BLOCK_MODELS -> Triple(R.drawable.logo_block_models, Color(0xFFFFE1CD), Color(0xFFDD9770))
        Game.TANGRAM -> Triple(R.drawable.logo_tangram, Color(0xFFD6F2EC), Color(0xFF81BDB6))
        Game.SLIDING_PICTURE -> Triple(R.drawable.logo_sliding_picture, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.PARKING -> Triple(R.drawable.logo_parking, Color(0xFFFFF0C6), Color(0xFFDAAC4F))
        Game.WAREHOUSE -> Triple(R.drawable.logo_warehouse, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
        Game.COLOR_PATHS -> Triple(R.drawable.logo_color_paths, Color(0xFFE7DEFF), Color(0xFFA794DA))
        Game.WORD_SEARCH -> Triple(R.drawable.logo_word_search, Color(0xFFFFF0C6), Color(0xFFDAAC4F))
        Game.ARROW_CROSSWORD -> Triple(R.drawable.logo_arrow_crossword, Color(0xFFD6F2EC), Color(0xFF81BDB6))
        Game.SUM_PYRAMID -> Triple(R.drawable.logo_sum_pyramid, Color(0xFFFFE1CD), Color(0xFFDD9770))
        Game.MAGIC_TRIANGLE -> Triple(R.drawable.logo_magic_triangle, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
        Game.HAMAN -> Triple(R.drawable.logo_haman, Color(0xFFFFE1E7), Color(0xFFD6828C))
        Game.SEA_LAND -> Triple(R.drawable.logo_sea_land, Color(0xFFDDF3F7), Color(0xFF77B4C4))
        Game.HEBREW_CALENDAR -> Triple(R.drawable.logo_calendar, Color(0xFFFFEDC1), Color(0xFFD8A751))
    }
}

// Titles and two-line subtitles usually fit within a step or two of their
// maximum. Keep the full stepped search for long labels and large font scales.
internal data class LibraryTextSize(val minimum: TextUnit, val preferred: TextUnit) : TextAutoSize {
    private val fallback = TextAutoSize.StepBased(minimum, preferred, .5.sp)

    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        for (step in 0..2) {
            val size = (preferred.value - step * .5f).sp
            if (!performLayout(constraints, text, size).hasVisualOverflow) return size
        }
        return with(fallback) { getFontSize(constraints, text) }
    }
}

@Composable
private fun CardFace(
    style: Triple<Int, Color, Color>, title: String, subtitle: String, width: Dp, tag: String,
    hasSeries: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit,
) {
    val (image, fill, edge) = style
    val large = width >= 200.dp
    // Pressable raises its face by 3dp. Leave 9dp for both backs above the face,
    // then 15dp inside it for the bottom of the 20dp badge and a 4dp gap.
    val front = modifier.fillMaxWidth().padding(top = if (hasSeries) 12.dp else 0.dp)
    Pressable(front, fill, edge, tag = tag, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp,
            top = if (hasSeries) 15.dp else 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            LibraryArt(image, (width * .54f).coerceAtMost(116.dp), Modifier.testTag("art-$tag"))
            BasicText(title, Modifier.height(if (large) 31.dp else 27.dp), maxLines = 1,
                autoSize = LibraryTextSize(12.sp, if (large) 23.sp else 20.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = Ink))
            BasicText(subtitle, Modifier.height(if (large) 46.dp else 40.dp), maxLines = 2,
                autoSize = LibraryTextSize(10.sp, if (large) 17.sp else 15.sp),
                style = TextStyle(fontFamily = Body, color = Ink, textAlign = TextAlign.Center))
        }
    }
}

private fun seriesCardStyle(series: GameSeries): Triple<Int, Color, Color> = when (series) {
    GameSeries.SHELF_MATH -> Triple(R.drawable.logo_shelf_add, Color(0xFFFFEDC1), Color(0xFFD8A751))
    GameSeries.FRACTIONS_JOURNEY -> Triple(R.drawable.logo_fractions, Color(0xFFFFE2D5), Color(0xFFDA9379))
    GameSeries.ANGLES_SERIES -> Triple(R.drawable.logo_angles, Color(0xFFFFE2D5), Color(0xFFDA9379))
    GameSeries.NIQQUD_SERIES -> Triple(R.drawable.logo_niqqud_names, Color(0xFFFFE1E7), Color(0xFFD6828C))
    GameSeries.READING_PATH -> Triple(R.drawable.logo_passages, Color(0xFFDAF1E7), Color(0xFF85BBA5))
    GameSeries.VOCABULARY_SERIES -> Triple(R.drawable.logo_synonyms, Color(0xFFD9F2EA), Color(0xFF6FB3A0))
    GameSeries.TORAH_SCENES -> Triple(R.drawable.logo_difference, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
    GameSeries.MITZVAH_OBJECTS -> Triple(R.drawable.logo_mezuzah, Color(0xFFFFEDC1), Color(0xFFD8A751))
    GameSeries.COLORS_SERIES -> Triple(R.drawable.logo_palette, Color(0xFFFFE2D5), Color(0xFFDA9379))
    GameSeries.LOGIC_SHAPES -> Triple(R.drawable.logo_visual_matrix, Color(0xFFE5E3FF), Color(0xFFA99BDC))
    GameSeries.BODY_SYSTEMS -> Triple(R.drawable.logo_skeleton, Color(0xFFDDEAFF), Color(0xFF96ACD3))
    GameSeries.MATTER_SERIES -> Triple(R.drawable.logo_states, Color(0xFFDCEEFF), Color(0xFF86AEDD))
    GameSeries.LIVING_TAXONOMY -> Triple(R.drawable.logo_kingdoms, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
    GameSeries.BLESSINGS_SERIES -> Triple(R.drawable.logo_after_blessing, Color(0xFFFFE7D1), Color(0xFFD89452))
    GameSeries.KASHRUT_SERIES -> Triple(R.drawable.logo_kosher_kitchen, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
    GameSeries.ANIMAL_WORLD -> Triple(R.drawable.logo_animal_homes, Color(0xFFFFE7D1), Color(0xFFD89452))
    GameSeries.DAILY_SAFETY -> Triple(R.drawable.logo_road_safety, Color(0xFFFFE2D5), Color(0xFFDA9379))
    GameSeries.SHABBAT_PRAYER -> Triple(R.drawable.logo_shabbat_havdalah, Color(0xFFFFEDC1), Color(0xFFD8A751))
    GameSeries.MITZVOT_LIFE -> Triple(R.drawable.logo_bein_adam, Color(0xFFFFE1E7), Color(0xFFD6828C))
    GameSeries.HEBREW_GRAMMAR -> Triple(R.drawable.logo_word_roots, Color(0xFFE1F2D4), Color(0xFF8ABB7E))
    GameSeries.SKY_AND_WEATHER -> Triple(R.drawable.logo_moon_phases, Color(0xFFE5E3FF), Color(0xFFA99BDC))
    GameSeries.ECONOMY_SERIES -> Triple(R.drawable.logo_shekels, Color(0xFFFFEDC1), Color(0xFFD8A751))
    GameSeries.ANALOG_CLOCK_SERIES -> Triple(R.drawable.logo_clock, Color(0xFFFFE2D5), Color(0xFFDA9379))
    GameSeries.DIGITAL_CLOCK_SERIES -> Triple(R.drawable.logo_digital_clock, Color(0xFFDDF3F7), Color(0xFF77B4C4))
    GameSeries.MEASUREMENTS_SERIES -> Triple(R.drawable.logo_length_measure, Color(0xFFFFEDC1), Color(0xFFD8A751))
    GameSeries.CLASSIC_PUZZLES -> Triple(R.drawable.logo_tower_of_hanoi, Color(0xFFFFE7D1), Color(0xFFD89452))
    GameSeries.MAZE_SERIES -> Triple(R.drawable.logo_maze, Color(0xFFD7F0E7), Color(0xFF82B4A5))
    GameSeries.BOARD_GAMES -> Triple(R.drawable.logo_chess, Color(0xFFFFEDC1), Color(0xFFD8A751))
}

@Composable
private fun SeriesCard(
    series: GameSeries,
    games: List<Game>,
    played: Set<Game>,
    width: Dp,
    open: (GameSeries) -> Unit,
) {
    val style = seriesCardStyle(series)
    val (_, fill, edge) = style
    val done = games.count { it in played }
    val badge = if (done > 0) "סדרה · $done/${games.size}" else "סדרה · ${games.size} משחקים"
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(26.dp).testTag("series-back-${series.name}")
                .background(edge.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                .border(1.dp, edge.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
        )
        Box(
            Modifier.fillMaxWidth().padding(start = 7.dp, end = 7.dp, top = 4.dp).height(26.dp)
                .testTag("series-middle-${series.name}")
                .background(fill, RoundedCornerShape(16.dp))
                .border(1.dp, edge.copy(alpha = 0.85f), RoundedCornerShape(16.dp)),
        )
        CardFace(style, series.title, series.subtitle, width, "series-${series.name}", hasSeries = true,
            modifier = Modifier.semantics {
                contentDescription = "${series.title}, סדרה של ${games.size} משחקים"
            }) { open(series) }
        BasicText(badge, Modifier.widthIn(max = (width - 48.dp).coerceAtLeast(56.dp))
            .height(20.dp).testTag("series-badge-${series.name}")
            .background(Teal, RoundedCornerShape(999.dp)).padding(horizontal = 7.dp).wrapContentHeight(),
            maxLines = 1, autoSize = LibraryTextSize(8.sp, if (width >= 200.dp) 12.sp else 11.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Color.White))
    }
}

@Composable
internal fun SeriesScreen(
    series: GameSeries,
    games: List<Game>,
    played: Set<Game>,
    onBack: () -> Unit,
    open: (Game) -> Unit,
) {
    val (image, fill, edge) = seriesCardStyle(series)
    val done = games.count { it in played }
    val nextGame = games.firstOrNull { it !in played } ?: games.first()
    val nextLabel = when {
        done == 0 -> "התחילו בסדרה: ${nextGame.title}"
        done < games.size -> "המשיכו למשחק הבא: ${nextGame.title}"
        else -> "שחקו שוב: ${nextGame.title}"
    }
    BoxWithConstraints(Modifier.fillMaxSize().testTag("series-view")) {
        val wide = maxWidth >= 820.dp
        val margin = if (wide) 28.dp else 14.dp
        val gap = if (wide) 16.dp else 10.dp
        val usable = (maxWidth - margin * 2).coerceAtMost(1080.dp)
        val columns = ((usable + gap) / ((if (wide) 220.dp else 160.dp) + gap)).toInt().coerceAtLeast(2)
        val cardWidth = ((usable + gap) / columns - gap).coerceAtMost(270.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = margin, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.widthIn(max = 1080.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeButton(onBack)
                Column(Modifier.weight(1f)) {
                    Text(series.title, Modifier.semantics { heading() }, color = Ink, fontFamily = Heading,
                        fontWeight = FontWeight.ExtraBold, fontSize = if (wide) 34.sp else 26.sp)
                    Text(series.subtitle, color = Ink, fontFamily = Body, fontSize = if (wide) 18.sp else 15.sp)
                }
                LibraryArt(image, if (wide) 64.dp else 48.dp)
            }
            Row(
                Modifier.widthIn(max = 1080.dp).fillMaxWidth()
                    .background(fill, RoundedCornerShape(18.dp))
                    .border(1.5.dp, edge, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${games.size} משחקים פתוחים בסדרה · שיחקתם $done מתוך ${games.size}",
                        Modifier.testTag("series-progress"),
                        color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                        fontSize = if (wide) 17.sp else 15.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (game in games) {
                            val visited = game in played
                            val isNext = game == nextGame
                            Box(
                                Modifier.size(if (isNext) 24.dp else 12.dp, 10.dp)
                                    .background(if (visited || isNext) Teal else Color(0xFFCCB993), CircleShape),
                            )
                        }
                    }
                }
            }
            Box(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                Pressable(Modifier.fillMaxWidth(), Teal, Ink, tag = "series-next", onClick = { open(nextGame) }) {
                    Text(
                        nextLabel, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                        fontSize = if (wide) 20.sp else 17.sp, textAlign = TextAlign.Center,
                    )
                }
            }
            FlowRow(
                Modifier.widthIn(max = 1080.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                games.forEachIndexed { index, game ->
                    val visited = game in played
                    val isNext = game == nextGame && done > 0 && done < games.size
                    Box(Modifier.width(cardWidth)) {
                        GameCard(game, cardWidth, open)
                        Row(
                            Modifier.align(Alignment.TopStart).padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(26.dp).background(if (visited) Teal else Paper, CircleShape)
                                    .border(1.5.dp, Teal, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (visited) "✓" else "${index + 1}",
                                    color = if (visited) Color.White else Teal,
                                    fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                                )
                            }
                            if (isNext) {
                                Text(
                                    "הבא",
                                    Modifier.background(Color(0xFFFFD77C), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
