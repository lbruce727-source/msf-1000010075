package com.abdelhak.haktv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GamesHubSection(accentPrimary: Color) {
    val card = Color(0xFF110E18)
    val emerald = Color(0xFF10D98D)
    val sky = Color(0xFF38BDF8)
    val crimson = Color(0xFFFF2E5B)
    val textMain = Color(0xFFF8F7FA)

    var activeGame by remember { mutableStateOf("xo") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("🎮 ألعاب الترفيه (بدون إنترنت)", color = accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                Triple("xo", "إكس أو", crimson),
                Triple("memory", "الذاكرة", emerald),
                Triple("quiz", "مسابقة كرة", sky)
            ).forEach { (id, label, col) ->
                val sel = activeGame == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sel) col else card)
                        .border(0.8.dp, if (sel) col else col.copy(0.35f), RoundedCornerShape(12.dp))
                        .clickable { activeGame = id }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (sel) Color(0xFF060509) else textMain, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                }
            }
        }

        when (activeGame) {
            "xo" -> TicTacToeMiniGame(accentPrimary)
            "memory" -> MemoryMatchMiniGame(emerald)
            else -> FootballQuizMiniGame(sky, accentPrimary)
        }
    }
}

@Composable
private fun TicTacToeMiniGame(gold: Color) {
    val card = Color(0xFF110E18)
    val crimson = Color(0xFFFF2E5B)
    val emerald = Color(0xFF10D98D)
    val wins = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )
    var board by remember { mutableStateOf(List(9) { "" }) }
    var status by remember { mutableStateOf("دورك (X)") }
    var over by remember { mutableStateOf(false) }
    var playerWins by remember { mutableStateOf(0) }
    var botWins by remember { mutableStateOf(0) }

    fun winnerOf(b: List<String>): String {
        wins.forEach { (a, c, d) ->
            if (b[a].isNotBlank() && b[a] == b[c] && b[c] == b[d]) return b[a]
        }
        return ""
    }

    fun botMove(b: List<String>): List<String> {
        val empty = b.indices.filter { b[it].isBlank() }
        if (empty.isEmpty()) return b
        // Try win, then block, then center, then random
        for (mark in listOf("O", "X")) {
            for (idx in empty) {
                val test = b.toMutableList().apply { this[idx] = mark }
                if (winnerOf(test) == mark) {
                    return b.toMutableList().apply { this[idx] = "O" }
                }
            }
        }
        val pick = if (4 in empty) 4 else empty.random()
        return b.toMutableList().apply { this[pick] = "O" }
    }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(card).border(0.8.dp, gold.copy(0.32f), RoundedCornerShape(18.dp)).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(status, color = gold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            Text("أنت: $playerWins · الكمبيوتر: $botWins", color = emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        for (r in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0..2) {
                    val idx = r * 3 + c
                    val v = board[idx]
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF060509))
                            .border(1.dp, if (v == "X") gold else if (v == "O") crimson else Color.White.copy(0.15f), RoundedCornerShape(14.dp))
                            .clickable {
                                if (!over && board[idx].isBlank()) {
                                    val afterPlayer = board.toMutableList().apply { this[idx] = "X" }
                                    val wp = winnerOf(afterPlayer)
                                    if (wp == "X") {
                                        board = afterPlayer; status = "🎉 فزت!"; over = true; playerWins++
                                    } else if (afterPlayer.none { it.isBlank() }) {
                                        board = afterPlayer; status = "تعادل!"; over = true
                                    } else {
                                        val afterBot = botMove(afterPlayer)
                                        val wb = winnerOf(afterBot)
                                        board = afterBot
                                        when {
                                            wb == "O" -> { status = "فاز الكمبيوتر!"; over = true; botWins++ }
                                            afterBot.none { it.isBlank() } -> { status = "تعادل!"; over = true }
                                            else -> status = "دورك (X)"
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(v, color = if (v == "X") gold else crimson, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
                    }
                }
            }
        }
        Button(
            onClick = { board = List(9) { "" }; status = "دورك (X)"; over = false },
            colors = ButtonDefaults.buttonColors(containerColor = gold)
        ) { Text("جولة جديدة", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
    }
}

@Composable
private fun MemoryMatchMiniGame(emerald: Color) {
    val card = Color(0xFF110E18)
    val symbols = remember { listOf("⚽", "🏆", "🇩🇿", "🎬", "⭐", "🎯", "🔥", "👑") }
    var deck by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var revealed by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var matched by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var moves by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(card).border(0.8.dp, emerald.copy(0.32f), RoundedCornerShape(18.dp)).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val done = matched.size == deck.size
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (done) "🎉 أحسنت! أنهيت اللعبة" else "طابق الرموز المتشابهة", color = emerald, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
            Text("حركات: $moves", color = Color(0xFFF8F7FA), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        for (r in 0..3) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0..3) {
                    val idx = r * 4 + c
                    val open = idx in revealed || idx in matched
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (idx in matched) emerald.copy(0.2f) else if (open) Color(0xFF1E192B) else Color(0xFF060509))
                            .border(1.dp, if (idx in matched) emerald else Color.White.copy(0.18f), RoundedCornerShape(12.dp))
                            .clickable {
                                if (open || done) return@clickable
                                if (revealed.size == 2) {
                                    revealed = setOf(idx)
                                } else {
                                    val next = revealed + idx
                                    if (next.size == 2) {
                                        moves++
                                        val pair = next.toList()
                                        if (deck[pair[0]] == deck[pair[1]]) {
                                            matched = matched + pair[0] + pair[1]
                                            revealed = emptySet()
                                        } else {
                                            revealed = next
                                        }
                                    } else {
                                        revealed = next
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (open) deck[idx] else "؟", color = emerald, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        Button(
            onClick = { deck = (symbols + symbols).shuffled(); revealed = emptySet(); matched = emptySet(); moves = 0 },
            colors = ButtonDefaults.buttonColors(containerColor = emerald)
        ) { Text("إعادة اللعب", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp) }
    }
}

private data class QuizQ(val q: String, val options: List<String>, val answerIdx: Int)

@Composable
private fun FootballQuizMiniGame(sky: Color, gold: Color) {
    val card = Color(0xFF110E18)
    val emerald = Color(0xFF10D98D)
    val crimson = Color(0xFFFF2E5B)
    val questions = remember {
        listOf(
            QuizQ("في أي سنة فازت الجزائر بكأس أمم إفريقيا الأخيرة (في مصر)؟", listOf("2017", "2019", "2021", "2015"), 1),
            QuizQ("ما هو أكثر نادٍ تتويجاً بدوري أبطال أوروبا؟", listOf("برشلونة", "بايرن ميونخ", "ريال مدريد", "ميلان"), 2),
            QuizQ("من فاز بكأس العالم 2022؟", listOf("فرنسا", "الأرجنتين", "البرازيل", "المغرب"), 1),
            QuizQ("ما هو لقب المنتخب الوطني الجزائري؟", listOf("أسود الأطلس", "نسور قرطاج", "الخضر / محاربو الصحراء", "الفراعنة"), 2),
            QuizQ("كم عدد لاعبي فريق كرة القدم الواحد داخل الملعب؟", listOf("9", "10", "11", "12"), 2),
            QuizQ("ما هي عاصمة الجزائر؟", listOf("وهران", "قسنطينة", "الجزائر", "عنابة"), 2)
        )
    }

    var idx by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var picked by remember { mutableStateOf(-1) }
    val finished = idx >= questions.size

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(card).border(0.8.dp, sky.copy(0.32f), RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (finished) {
            Text("🏆 النتيجة النهائية: $score / ${questions.size}", color = gold, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Button(
                onClick = { idx = 0; score = 0; picked = -1 },
                colors = ButtonDefaults.buttonColors(containerColor = sky)
            ) { Text("إعادة المسابقة", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold) }
        } else {
            val item = questions[idx]
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("سؤال ${idx + 1} من ${questions.size}", color = sky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("النقاط: $score", color = emerald, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(item.q, color = Color(0xFFF8F7FA), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, textAlign = TextAlign.Center)
            item.options.forEachIndexed { oIdx, opt ->
                val bgCol = when {
                    picked == -1 -> Color(0xFF060509)
                    oIdx == item.answerIdx -> emerald.copy(0.28f)
                    oIdx == picked -> crimson.copy(0.28f)
                    else -> Color(0xFF060509)
                }
                val bdCol = when {
                    picked == -1 -> Color.White.copy(0.16f)
                    oIdx == item.answerIdx -> emerald
                    oIdx == picked -> crimson
                    else -> Color.White.copy(0.1f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgCol)
                        .border(0.8.dp, bdCol, RoundedCornerShape(12.dp))
                        .clickable {
                            if (picked == -1) {
                                picked = oIdx
                                if (oIdx == item.answerIdx) score++
                            }
                        }
                        .padding(vertical = 9.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(opt, color = Color(0xFFF8F7FA), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            if (picked != -1) {
                Button(
                    onClick = { idx++; picked = -1 },
                    colors = ButtonDefaults.buttonColors(containerColor = gold),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("السؤال التالي", color = Color(0xFF060509), fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}
