package com.bannerkill.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bannerkill.data.entity.PendingReview
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualReviewScreen(
    viewModel: ReviewViewModel,
    onBack: () -> Unit
) {
    val reviews by viewModel.pendingReviews.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manual Review") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (reviews.isEmpty()) {
            Text(
                text = "No pending items to review.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp)
            )
        } else {
            LazyColumn(modifier = Modifier.padding(paddingValues)) {
                items(reviews, key = { it.id }) { review ->
                    ReviewItem(
                        review = review,
                        onFalsePositive = { viewModel.markFalsePositive(review) },
                        onCorrect = { viewModel.markCorrect(review) },
                        onDismiss = { viewModel.dismiss(review) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun ReviewItem(
    review: PendingReview,
    onFalsePositive: () -> Unit,
    onCorrect: () -> Unit,
    onDismiss: () -> Unit
) {
    val timestampFmt = remember { SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()) }
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(text = review.domain, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = review.nodeDescription,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
        Text(
            text = "Confidence: ${(review.confidence * 100).toInt()}%  ·  ${timestampFmt.format(Date(review.timestamp))}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilledTonalButton(
                onClick = onFalsePositive,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("False +", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onCorrect,
                modifier = Modifier.weight(1f)
            ) {
                Text("Correct", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text("Dismiss", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
