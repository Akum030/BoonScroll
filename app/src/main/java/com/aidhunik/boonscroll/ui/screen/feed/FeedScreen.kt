package com.aidhunik.boonscroll.ui.screen.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.aidhunik.boonscroll.ui.component.FullScreenCard
import com.aidhunik.boonscroll.ui.screen.login.LoginGateSheet
import com.aidhunik.boonscroll.ui.theme.BoonScrollColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onBack: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val cards = viewModel.cards.collectAsLazyPagingItems()
    val filter by viewModel.filter.collectAsState()
    val flippedCardId by viewModel.flippedCardId.collectAsState()
    val showLoginGate by viewModel.showLoginGate.collectAsState(initial = false)
    val isOnline by viewModel.isOnline.collectAsState()
    val topics by viewModel.topics.collectAsState()
    val cardStatusCache by viewModel.cardStatusCache.collectAsState()
    val streakDays by viewModel.streakDays.collectAsState(initial = 0)

    val pagerState = rememberPagerState { cards.itemCount }
    val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val loginSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )

    var showSwipeHint by remember { mutableStateOf(true) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var loginSheetVisible by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Track current page and notify ViewModel
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val card = cards.peek(page)
            if (card != null) viewModel.onPageChanged(page, card.id)
            else viewModel.onCardVisible(page)
        }
    }

    // Show login gate
    LaunchedEffect(showLoginGate) {
        if (showLoginGate) loginSheetVisible = true
    }

    // Hide swipe hint after 3s or first real swipe
    LaunchedEffect(cards.itemCount) {
        if (cards.itemCount > 0) {
            delay(3_000)
            showSwipeHint = false
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage > 0) showSwipeHint = false
    }

    // Sheets
    if (showFilterSheet) {
        FilterSheet(
            sheetState = filterSheetState,
            topics = topics,
            selectedTopic = filter.topic,
            selectedType = filter.cardType,
            onTopicSelected = { topic ->
                viewModel.setTopic(topic)
                scope.launch { filterSheetState.hide() }.invokeOnCompletion {
                    showFilterSheet = false
                }
            },
            onTypeSelected = { type ->
                viewModel.setCardType(type)
                scope.launch { filterSheetState.hide() }.invokeOnCompletion {
                    showFilterSheet = false
                }
            },
            onDismiss = { showFilterSheet = false }
        )
    }

    if (loginSheetVisible) {
        LoginGateSheet(
            sheetState = loginSheetState,
            onDismiss = { if (!showLoginGate) loginSheetVisible = false },
            onSuccess = { loginSheetVisible = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(BoonScrollColors.Background)) {

        when {
            cards.loadState.refresh is LoadState.Loading && cards.itemCount == 0 -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = BoonScrollColors.Primary
                )
            }
            cards.loadState.refresh is LoadState.Error && cards.itemCount == 0 -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("😔", fontSize = 48.sp)
                    Text(
                        "Couldn't load cards.\nCheck your connection and try again.",
                        color = BoonScrollColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            cards.itemCount == 0 && cards.loadState.refresh is LoadState.NotLoading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("📭", fontSize = 48.sp)
                    Text(
                        "No cards yet for this topic.",
                        color = BoonScrollColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        isRefreshing = true
                        scope.launch {
                            cards.refresh()
                            delay(800)
                            isRefreshing = false
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        pageSize = PageSize.Fill,
                        beyondViewportPageCount = 1
                    ) { page ->
                        val card = cards[page]
                        if (card != null) {
                            val status = cardStatusCache[card.id] ?: (false to false)
                            FullScreenCard(
                                card = card,
                                isFlipped = flippedCardId == card.id,
                                isSaved = status.first,
                                isKnown = status.second,
                                onFlip = { viewModel.flipCard(card.id) },
                                onSave = { viewModel.toggleSave(card.id) },
                                onKnown = { viewModel.toggleKnown(card.id) }
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = BoonScrollColors.Primary)
                            }
                        }
                    }
                }
            }
        }

        // ── Overlaid top bar ──────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            // Topic + type label
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    text = filter.topic,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = "${filter.cardType.emoji} ${filter.cardType.displayName}",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }
            // Streak badge
            if (streakDays > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "🔥 $streakDays",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            // Filter button
            IconButton(onClick = { showFilterSheet = true }) {
                Icon(
                    imageVector = Icons.Filled.FilterList,
                    contentDescription = "Filter cards",
                    tint = Color.White
                )
            }
        }

        // ── Offline banner ────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = !isOnline,
            enter = slideInVertically() + fadeIn(),
            exit = slideOutVertically() + fadeOut(tween(400)),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFB00020).copy(alpha = 0.9f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiOff,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Offline — showing cached cards", color = Color.White, fontSize = 12.sp)
            }
        }

        // ── Swipe hint ────────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = showSwipeHint && cards.itemCount > 0,
            exit = fadeOut(animationSpec = tween(1200)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "↑  swipe up for next card",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
            }
        }

        // ── Append loading indicator ──────────────────────────────────────────
        if (cards.loadState.append is LoadState.Loading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).size(24.dp),
                color = BoonScrollColors.Primary,
                strokeWidth = 2.dp
            )
        }
    }
}
