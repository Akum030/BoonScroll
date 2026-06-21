package com.aidhunik.boonscroll.ui.screen.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aidhunik.boonscroll.domain.model.Exam
import com.aidhunik.boonscroll.ui.theme.BoonScrollColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onExamClick: (Exam) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val exams by viewModel.exams.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "📜",
                            fontSize = 28.sp
                        )
                        Text(
                            text = " BoonScroll",
                            color = BoonScrollColors.Primary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Text(
                text = "Choose your exam",
                color = BoonScrollColors.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(exams) { exam ->
                    ExamTileItem(
                        exam = exam,
                        onExamClick = onExamClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamTileItem(
    exam: Exam,
    onExamClick: (Exam) -> Unit
) {
    val isUpsc = exam.isAvailable && exam.isStarred

    Box(
        modifier = Modifier
            .height(160.dp)
            .semantics {
                contentDescription = if (exam.isAvailable)
                    "${exam.name} exam, tap to open"
                else
                    "${exam.name} exam, coming soon"
            }
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (exam.isAvailable) {
                        Modifier.clickable { onExamClick(exam) }
                    } else {
                        Modifier
                    }
                ),
            shape = RoundedCornerShape(16.dp),
            border = if (isUpsc) {
                BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(BoonScrollColors.Primary, Color(0xFFFFA000))
                    )
                )
            } else {
                BorderStroke(width = 1.dp, color = Color(0xFF2A2F45))
            },
            colors = CardDefaults.cardColors(
                containerColor = if (isUpsc) Color(0xFF141929) else Color(0xFF0F1320)
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (isUpsc) 8.dp else 2.dp
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (exam.isAvailable) 1f else 0.45f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = exam.emoji, fontSize = 32.sp)
                    if (exam.isStarred) {
                        Text(
                            text = "★",
                            color = BoonScrollColors.Primary,
                            fontSize = 20.sp
                        )
                    }
                }

                Column {
                    Text(
                        text = exam.name,
                        color = if (isUpsc) BoonScrollColors.Primary else BoonScrollColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = exam.description,
                        color = BoonScrollColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 2
                    )
                }
            }
        }

        // Coming soon overlay
        if (!exam.isAvailable) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(
                        color = Color(0xFF2A2F45),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Soon",
                    color = BoonScrollColors.TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
