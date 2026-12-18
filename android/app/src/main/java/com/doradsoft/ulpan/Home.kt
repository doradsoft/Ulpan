package com.doradsoft.ulpan

import android.icu.text.DateFormat
import android.icu.util.ULocale
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

@Composable
internal fun Home(filter: GameFilter, update: (GameFilter) -> Unit, open: (Game) -> Unit) {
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
    val play: () -> Unit = { games.randomOrNull()?.let(open) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) FilterDialog(filter, today, close = { choosing = false }) {
        update(it)
        choosing = false
    }
    BoxWithConstraints(Modifier.fillMaxSize().gameKeys(Unit,
        onNumber = { index -> Game.entries.getOrNull(index)?.takeIf { it in games }?.let(open) },
        onEnter = play), contentAlignment = Alignment.Center) {
        val wide = maxWidth >= 820.dp
        val margin = if (wide) 28.dp else 14.dp
        val tall = maxHeight >= 720.dp
        Column(Modifier.fillMaxWidth().padding(horizontal = margin).testTag("library")
            .verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Welcome(wide, tall, games.isNotEmpty(), play)
            FilterBar(filter, update, choose = { choosing = true })
            if (filter.seasonal) {
                val occasion = Occasion.entries.firstOrNull { today in it }
                val date = remember(today) {
                    DateFormat.getInstanceForSkeleton("MMMMd", ULocale("he_IL@calendar=hebrew;numbers=hebr"))
                        .format(Date())
                }
                val portion = today.parashot.takeIf { it.isNotEmpty() }
                    ?.joinToString("־", prefix = "פרשת ") { it.label }
                val season = when {
                    occasion == Occasion.TEVET && today.day < 10 -> "לקראת עשרה בטבת"
                    occasion == Occasion.ADAR -> if (today.day == 30) "ראש חודש אדר" else null
                    else -> occasion?.label
                }
                Text(listOfNotNull(date, season, portion).joinToString("  ·  "),
                    Modifier.testTag("calendar-summary"), textAlign = TextAlign.Center,
                    fontFamily = Body, fontSize = 17.sp, color = Teal, fontWeight = FontWeight.Bold)
            }
            if (games.isEmpty()) {
                Column(Modifier.padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("אין משחקים מתאימים לבחירה הזו", color = Ink, fontFamily = Body, fontSize = 20.sp)
                    Box(Modifier.widthIn(max = 290.dp)) { ActionButton("להצגת כל המשחקים") { update(GameFilter()) } }
                }
            } else {
                val sections = remember(filter, games) { filter.sections(games) }
                sections.forEach { (subject, rows) ->
                    SubjectHeading(subject, wide)
                    rows.forEach { (topic, items) ->
                        key(topic, items) { GameCarousel(topic, items, wide, open) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            InfoLinks()
        }
    }
}

@Composable
private fun Welcome(wide: Boolean, tall: Boolean, enabled: Boolean, play: () -> Unit) {
    val title = @Composable {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Image(painterResource(R.drawable.ulpan), null, Modifier.size(if (wide) 88.dp else 58.dp))
            Text(stringResource(R.string.app_name), color = Ink, fontFamily = Heading,
                fontWeight = FontWeight.ExtraBold, fontSize = if (wide) 58.sp else 38.sp)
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

@Composable
private fun GameCarousel(topic: Subcategory, games: List<Game>, wide: Boolean, open: (Game) -> Unit) {
    val pager = rememberPagerState { games.size }
    val scope = rememberCoroutineScope()
    val dragging by pager.interactionSource.collectIsDraggedAsState()
    val interaction = remember { MutableInteractionSource() }
    val hovering by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val accessibility = LocalAccessibilityManager.current
    if (games.size > 1 && !dragging && !focused && !hovering) {
        LaunchedEffect(lifecycle, pager.settledPage) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val interval = 8500L
                delay(accessibility?.calculateRecommendedTimeoutMillis(interval,
                    containsIcons = true, containsText = true, containsControls = true) ?: interval)
                pager.animateScrollToPage((pager.settledPage + 1) % games.size, animationSpec = tween(650))
            }
        }
    }
    Column(Modifier.fillMaxWidth().testTag("carousel-${topic.name}").hoverable(interaction)
        .onFocusChanged { focused = it.hasFocus }.focusGroup()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(topic.label, Modifier.weight(1f).semantics { heading() }, color = Ink, fontFamily = Body,
                fontSize = if (wide) 23.sp else 20.sp, fontWeight = FontWeight.Bold)
            if (games.size > 1) {
                games.forEachIndexed { index, game ->
                    val current = pager.currentPage == index
                    Box(Modifier.size(40.dp).clip(CircleShape)
                        .clickable(role = Role.Button) { scope.launch { pager.animateScrollToPage(index) } }
                        .semantics {
                            selected = current
                            contentDescription = "הצגת ${game.title}"
                        }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(if (current) 23.dp else 11.dp, 11.dp)
                            .background(if (current) Teal else Color(0xFFCCB993), CircleShape))
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val height = (maxWidth * .32f).coerceIn(108.dp, 150.dp)
            HorizontalPager(state = pager, pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 5.dp)) { index ->
                GameCard(games[index], height, open)
            }
        }
    }
}

@Composable
private fun GameCard(game: Game, height: Dp, open: (Game) -> Unit) {
    val (image, fill, edge) = when (game) {
        Game.GATES -> Triple(R.drawable.logo_gates, Color(0xFFFFEDC1), Color(0xFFD8A751))
        Game.FRACTIONS -> Triple(R.drawable.logo_fractions, Color(0xFFFFE2D5), Color(0xFFDA9379))
        Game.BASKET -> Triple(R.drawable.logo_basket, Color(0xFFFFE1E7), Color(0xFFD6828C))
        Game.SCALES -> Triple(R.drawable.logo_scales, Color(0xFFE7E1FF), Color(0xFFAB98DE))
        Game.TOUR -> Triple(R.drawable.logo_tour, Color(0xFFD7F0E7), Color(0xFF82B4A5))
        Game.TEMPLE -> Triple(R.drawable.logo_temple, Color(0xFFDFEBFF), Color(0xFF8CAAD9))
    }
    Pressable(Modifier.fillMaxWidth(), fill, edge, tag = "game-${game.name}", onClick = { open(game) }) {
        Row(Modifier.fillMaxWidth().heightIn(min = height)
            .padding(start = 9.dp, end = 30.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            Image(painterResource(image), null, Modifier.size(height * .79f))
            Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(game.title, fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = Ink,
                    fontSize = if (height >= 145.dp) 26.sp else 21.sp)
                Text(game.description, fontFamily = Body, color = Ink,
                    fontSize = if (height >= 145.dp) 19.sp else 16.sp)
            }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(23.dp).background(Paper, CircleShape),
            contentAlignment = Alignment.Center) {
            Text((game.ordinal + 1).toString(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Teal)
        }
    }
}
