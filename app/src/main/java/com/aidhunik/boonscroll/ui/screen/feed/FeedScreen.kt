package com.aidhunik.boonscroll.ui.screen.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.aidhunik.boonscroll.domain.model.ExamCard
import com.aidhunik.boonscroll.ui.component.ExamCardItem
import com.aidhunik.boonscroll.ui.screen.login.LoginGateSheet
import com.aidhunik.boonscroll.ui.theme.BoonScrollColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onBack: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val cards: LazyPagingItems<ExamCard> = viewModel.cards.collectAsLazyPagingItems()
    val flippedCardId by viewModel.flippedCardId.collectAsState()
    val showLoginGate by viewModel.showLoginGate.collectAsState(initial = false)

    val listState = rememberLazyListState()
    val loginSheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }  // prevent swipe-dismiss when limit hit
    )

    var showSwipeHint by remember { mutableStateOf(true) }
    var loginSheetVisible by remember { mutableStateOf(false) }

    // Track the highest visible index and call onCardVisible
    val firstVisibleIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }

    LaunchedEffect(listState) {
        snapshotFlow { firstVisibleIndex }
            .distinctUntilChanged()
            .collect { index -> viewModel.onCardVisible(index) }
    }

    // Show login sheet when gate triggers
    LaunchedEffect(showLoginGate) {
        if (showLoginGate) loginSheetVisible = true
    }

    // Hide swipe hint after first card is visible or after timeout
    LaunchedEffect(cards.itemCount) {
        if (cards.itemCount > 0) {
            delay(3000)
            showSwipeHint = false
        }
    }

    // Show login sheet when triggered
    if (loginSheetVisible) {
        LoginGateSheet(
            sheetState = loginSheetState,
            onDismiss = {
                // Only allow dismiss if user is now logged in
                if (!showLoginGate) loginSheetVisible = false
            },
            onSuccess = { loginSheetVisible = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = viewModel.topic,
                            color = BoonScrollColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${viewModel.cardType.emoji} ${viewModel.cardType.displayName}",
                            color = BoonScrollColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.semantics {
                            contentDescription = "Go back"
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = BoonScrollColors.TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BoonScrollColors.Background
                )
            )
        },
        containerColor = BoonScrollColors.Background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                cards.loadState.refresh is LoadState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = BoonScrollColors.Primary
                    )
                }
                cards.loadState.refresh is LoadState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "😔",
                            fontSize = 48.sp
                        )
                        Text(
                            text = "Couldn't load cards.\nCheck your connection and try again.",
                            color = BoonScrollColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
                cards.itemCount == 0 && cards.loadState.refresh is LoadState.NotLoading -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "📭", fontSize = 48.sp)
                        Text(
                            text = "No cards available yet for this topic.",
                            color = BoonScrollColors.TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(
                            count = cards.itemCount,
                            key = cards.itemKey { it.id }
                        ) { index ->
                            val card = cards[index]
                            if (card != null) {
                                ExamCardItem(
                                    card = card,
                                    isFlipped = flippedCardId == card.id,
                                    onFlip = { viewModel.flipCard(card.id) }
                                )
                            }
                        }

                        if (cards.loadState.append is LoadState.Loading) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = BoonScrollColors.Primary,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Swipe hint overlay
            AnimatedVisibility(
                visible = showSwipeHint,
                exit = fadeOut(animationSpec = tween(1000)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "↑  swipe up for next",
                        color = BoonScrollColors.TextSecondary.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Light
                    )
                }
            }
        }
    }
}
