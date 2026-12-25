package com.abdelhak.haktv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay

private val MvBg = Color(0xFF060509)
private val MvCard = Color(0xFF110E18)
private val MvElevated = Color(0xFF181422)
private val MvCrimson = Color(0xFFFF2E5B)
private val MvGold = Color(0xFFF5B942)
private val MvEmerald = Color(0xFF10D98D)
private val MvSky = Color(0xFF38BDF8)
private val MvText = Color(0xFFF8F7FA)
private val MvAsh = Color(0xFF9C98A8)

private val MODERN_YEAR_FILTERS = listOf(
    "الكل", "2026", "2025", "2024", "2023", "2022", "2020-2021", "2015-2019", "2010-2014", "2000-2009"
)

private fun matchesModernYear(yearStr: String, filter: String): Boolean {
    if (filter == "الكل") return true
    val y = yearStr.toIntOrNull() ?: return false
    return when (filter) {
        "2020-2021" -> y in 2020..2021
        "2015-2019" -> y in 2015..2019
        "2010-2014" -> y in 2010..2014
        "2000-2009" -> y in 2000..2009
        else -> yearStr == filter
    }
}

@Composable
fun MoviesScreen(
    movies: List<MovieItem>,
    movieFavs: Set<String>,
    tonightMovieId: String,
    dailyAiNote: String,
    isLoading: Boolean,
    isResolving: Boolean,
    onRefreshMovies: () -> Unit,
    onToggleFav: (MovieItem) -> Unit,
    onWatchMovie: (MovieItem) -> Unit,
    onBackHome: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("الكل") }
    var selectedYear by remember { mutableStateOf("الكل") }
    var activeMovie by remember { mutableStateOf<MovieItem?>(null) }

    // Live Algeria 21:00 countdown for فيلم السهرة
    var statusPair by remember { mutableStateOf(MovieRepository.tonightMovieStatus()) }
    LaunchedEffect(Unit) {
        while (true) {
            statusPair = MovieRepository.tonightMovieStatus()
            delay(1000L)
        }
    }
    val safeMovies = remember(movies) {
        movies.filter { SafeFilter.isMovieSafe(it) }
    }
    val (isTonightLive, tonightLabel) = statusPair
    val tonightMovie = remember(safeMovies, tonightMovieId) { MovieRepository.pickTonightMovie(safeMovies, tonightMovieId) }

    val hasActiveFilter = search.isNotBlank() || selectedGenre != "الكل" || selectedYear != "الكل"

    BackHandler(enabled = activeMovie != null || hasActiveFilter) {
        if (activeMovie != null) activeMovie = null
        else { search = ""; selectedGenre = "الكل"; selectedYear = "الكل" }
    }

    val genreCounts = remember(safeMovies) {
        val m = HashMap<String, Int>()
        safeMovies.forEach { m[it.genre] = (m[it.genre] ?: 0) + 1 }
        m
    }
    val genreChips = remember(genreCounts, movieFavs) {
        listOf("الكل", "المفضلة") + MovieRepository.GENRE_ORDER.filter { (genreCounts[it] ?: 0) > 0 }
    }

    val groupedShelves = remember(safeMovies) {
        val byGenre = safeMovies.groupBy { it.genre }
        MovieRepository.GENRE_ORDER.mapNotNull { g ->
            val list = byGenre[g]
            if (list.isNullOrEmpty()) null
            else g to list.sortedWith(compareByDescending<MovieItem> { it.year.toIntOrNull() ?: 0 }.thenByDescending { it.downloads })
        }
    }

    val filtered = remember(safeMovies, movieFavs, search, selectedGenre, selectedYear) {
        safeMovies.filter { m ->
            val genreOk = when (selectedGenre) {
                "الكل" -> true
                "المفضلة" -> m.id in movieFavs
                else -> m.genre == selectedGenre
            }
            val yearOk = matchesModernYear(m.year, selectedYear)
            val q = search.trim()
            val searchOk = q.isBlank() ||
                m.title.contains(q, ignoreCase = true) ||
                m.year.contains(q, ignoreCase = true) ||
                m.genre.contains(q, ignoreCase = true) ||
                m.description.contains(q, ignoreCase = true)
            genreOk && yearOk && searchOk
        }.sortedWith(compareByDescending<MovieItem> { it.year.toIntOrNull() ?: 0 }.thenByDescending { it.downloads })
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MvCard)
                        .border(0.7.dp, MvGold.copy(0.4f), CircleShape)
                        .clickable {
                            if (hasActiveFilter) {
                                search = ""; selectedGenre = "الكل"; selectedYear = "الكل"
                            } else onBackHome()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowBack, "رجوع", tint = MvGold, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text("🎬 أفلام 2000–2026", color = MvGold, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text("🛡 ${safeMovies.size} فيلم عائلي آمن ومفتوح · 2000–2026", color = MvAsh, fontSize = 9.5.sp)
                }
            }
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MvGold, strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onRefreshMovies) {
                    Icon(Icons.Rounded.Refresh, "تحديث", tint = MvEmerald)
                }
            }
        }

        if (safeMovies.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(18.dp)) {
                    Text("مكتبة أفلام 2000–2026", color = MvGold, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                    Text("تضم أفلاماً عائلية آمنة ومفتوحة المصدر فقط (عائلي ورسوم، خيال علمي، مغامرات، وثائقي، دراما، أكشن) مع فيلم السهرة يومياً الساعة 21:00 بتوقيت الجزائر.", color = MvAsh, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Button(
                        enabled = !isLoading,
                        onClick = onRefreshMovies,
                        colors = ButtonDefaults.buttonColors(containerColor = MvEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isLoading) "جارٍ التحميل..." else "🚀 تحميل أفلام 2000–2026 الآن", color = MvBg, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث باسم الفيلم أو السنة (2000–2026)...", color = MvAsh, fontSize = 11.5.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MvGold,
                    unfocusedBorderColor = Color.White.copy(0.14f),
                    focusedTextColor = MvText,
                    unfocusedTextColor = MvText
                )
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(genreChips) { g ->
                    val sel = selectedGenre == g
                    val icon = when (g) {
                        "الكل" -> "✨"
                        "المفضلة" -> "⭐"
                        else -> MovieRepository.genreIcon(g)
                    }
                    val cnt = when (g) {
                        "الكل" -> safeMovies.size
                        "المفضلة" -> movieFavs.size
                        else -> genreCounts[g] ?: 0
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (sel) Brush.horizontalGradient(listOf(MvCrimson, MvGold))
                                else Brush.horizontalGradient(listOf(MvCard, MvCard))
                            )
                            .border(0.7.dp, if (sel) Color.Transparent else Color.White.copy(0.14f), RoundedCornerShape(99.dp))
                            .clickable { selectedGenre = g }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text("$icon $g ($cnt)", color = if (sel) Color.White else MvAsh, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                item { Text("📅 السنة:", color = MvGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                items(MODERN_YEAR_FILTERS) { y ->
                    val sel = selectedYear == y
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (sel) MvEmerald else MvCard)
                            .border(0.6.dp, if (sel) MvEmerald else Color.White.copy(0.14f), RoundedCornerShape(99.dp))
                            .clickable { selectedYear = y }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(y, color = if (sel) MvBg else MvAsh, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!hasActiveFilter) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    // Featured hero: فيلم السهرة (21:00 Algeria Time!)
                    if (tonightMovie != null) {
                        item(key = "tonight_hero") {
                            TonightMovieCard(
                                movie = tonightMovie,
                                isLiveNow = isTonightLive,
                                countdownLabel = tonightLabel,
                                aiNote = dailyAiNote,
                                isResolving = isResolving,
                                onWatch = { onWatchMovie(tonightMovie) },
                                onDetails = { activeMovie = tonightMovie }
                            )
                        }
                    }

                    items(groupedShelves, key = { "mv_shelf_${it.first}" }) { (genre, list) ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${MovieRepository.genreIcon(genre)} $genre", color = MvText, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                                    Box(modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(MvGold.copy(0.16f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                        Text("${list.size}", color = MvGold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Text(
                                    "عرض الكل ←",
                                    color = MvSky,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { selectedGenre = genre }.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(list.take(18), key = { "${genre}_${it.id}" }) { m ->
                                    MoviePosterShelfCard(
                                        movie = m,
                                        isFav = m.id in movieFavs,
                                        onClick = { activeMovie = m },
                                        onToggleFav = { onToggleFav(m) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MvElevated).padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${filtered.size} فيلم مطابق (2000–2026)", color = MvGold, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "← رجوع للأقسام",
                        color = MvSky,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { search = ""; selectedGenre = "الكل"; selectedYear = "الكل" }
                    )
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("لا توجد أفلام مطابقة للبحث أو السنة المختارة.", color = MvAsh, fontSize = 12.5.sp)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { m ->
                            MovieRowCard(m, m.id in movieFavs, { activeMovie = m }, { onToggleFav(m) })
                        }
                    }
                }
            }
        }
    }

    val selMovie = activeMovie
    if (selMovie != null) {
        MovieDetailDialog(selMovie, selMovie.id in movieFavs, isResolving, { onToggleFav(selMovie) }, { onWatchMovie(selMovie) }, { activeMovie = null })
    }
}

@Composable
private fun TonightMovieCard(
    movie: MovieItem,
    isLiveNow: Boolean,
    countdownLabel: String,
    aiNote: String,
    isResolving: Boolean,
    onWatch: () -> Unit,
    onDetails: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF281223), MvCard, Color(0xFF1A1409))))
            .border(1.2.dp, if (isLiveNow) MvCrimson else MvGold.copy(0.65f), RoundedCornerShape(20.dp))
            .clickable { onDetails() }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("🌙 فيلم السهرة · 21:00 الجزائر", color = MvGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (isLiveNow) MvCrimson else MvEmerald.copy(0.18f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(countdownLabel, color = if (isLiveNow) Color.White else MvEmerald, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MoviePosterImage(movie.title, movie.posterUrl, Modifier.width(78.dp).height(108.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(movie.title, color = MvText, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(MvGold.copy(0.2f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text(movie.year, color = MvGold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(MvSky.copy(0.18f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("${MovieRepository.genreIcon(movie.genre)} ${movie.genre}", color = MvSky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (aiNote.isNotBlank()) {
                    Text("🧠 $aiNote", color = MvAsh, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    enabled = !isResolving,
                    onClick = onWatch,
                    colors = ButtonDefaults.buttonColors(containerColor = if (isLiveNow) MvCrimson else MvGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        if (isLiveNow) "▶ شاهد العرض الآن" else "▶ مشاهدة / معاينة",
                        color = if (isLiveNow) Color.White else MvBg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MoviePosterShelfCard(
    movie: MovieItem,
    isFav: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MvCard)
            .border(0.7.dp, MvGold.copy(0.24f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(162.dp)) {
            MoviePosterImage(movie.title, movie.posterUrl, Modifier.fillMaxSize())
            if (movie.year.isNotBlank()) {
                Box(
                    modifier = Modifier.align(Alignment.TopStart).padding(5.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xCC060509)).padding(horizontal = 6.dp, vertical = 2.dp)
                ) { Text(movie.year, color = MvGold, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold) }
            }
            Box(
                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).clip(CircleShape).background(Color(0xAA060509)).clickable { onToggleFav() },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Star, "مفضلة", tint = if (isFav) MvGold else Color.White.copy(0.4f), modifier = Modifier.size(14.dp)) }
        }
        Text(movie.title, color = MvText, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
    }
}

@Composable
private fun MovieRowCard(movie: MovieItem, isFav: Boolean, onClick: () -> Unit, onToggleFav: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MvCard).border(0.7.dp, MvGold.copy(0.22f), RoundedCornerShape(14.dp)).clickable { onClick() }.padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MoviePosterImage(movie.title, movie.posterUrl, Modifier.width(62.dp).height(86.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(movie.title, color = MvText, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${MovieRepository.genreIcon(movie.genre)} ${movie.genre}", color = MvSky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(MvGold.copy(0.18f)).padding(horizontal = 5.dp, vertical = 1.dp)) {
                    Text(movie.year, color = MvGold, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (movie.description.isNotBlank()) {
                Text(movie.description, color = MvAsh, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = onToggleFav) { Icon(Icons.Rounded.Star, "مفضلة", tint = if (isFav) MvGold else Color.White.copy(0.28f)) }
    }
}

@Composable
private fun MovieDetailDialog(
    movie: MovieItem,
    isFav: Boolean,
    isResolving: Boolean,
    onToggleFav: () -> Unit,
    onWatch: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.86f).clip(RoundedCornerShape(22.dp)).background(MvBg).border(1.dp, MvGold.copy(0.45f), RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().background(MvCard).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${MovieRepository.genreIcon(movie.genre)} ${movie.genre}", color = MvGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "إغلاق", tint = MvAsh) }
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MoviePosterImage(movie.title, movie.posterUrl, Modifier.width(156.dp).height(216.dp))
                Text(movie.title, color = MvText, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(MvGold.copy(0.18f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("سنة الإنتاج: ${movie.year}", color = MvGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(MvEmerald.copy(0.16f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("مفتوح ومجاني", color = MvEmerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (movie.description.isNotBlank()) {
                    Text(movie.description, color = MvAsh, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
                Button(enabled = !isResolving, onClick = onWatch, colors = ButtonDefaults.buttonColors(containerColor = MvCrimson), modifier = Modifier.fillMaxWidth()) {
                    if (isResolving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("جارٍ تجهيز رابط الفيلم...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("مشاهدة الفيلم الآن", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
                OutlinedButton(onClick = onToggleFav, border = BorderStroke(1.dp, MvGold.copy(0.55f)), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Star, null, tint = if (isFav) MvGold else MvAsh, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isFav) "مُضاف في المفضلة" else "إضافة إلى مفضلة الأفلام", color = MvGold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
