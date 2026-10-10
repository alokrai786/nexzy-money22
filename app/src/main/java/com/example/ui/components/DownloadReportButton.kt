package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GlassBorderEmerald
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.TextPrimary
import com.example.utils.PdfReportData

/**
 * Reusable Download Report Button and integrated Dialog flow for any calculator view.
 */
@Composable
fun DownloadReportButton(
    calculatorTitle: String,
    category: String,
    modifier: Modifier = Modifier,
    buildReportData: (userEmail: String, userMobile: String) -> PdfReportData
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showDialog = true },
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0x1F10B981),
            contentColor = EmeraldPrimary
        ),
        border = BorderStroke(1.dp, GlassBorderEmerald),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = modifier.testTag("download_report_button")
    ) {
        Icon(
            imageVector = Icons.Default.PictureAsPdf,
            contentDescription = "PDF Report",
            modifier = Modifier.size(16.dp),
            tint = LimeAccent
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Download PDF Report",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }

    if (showDialog) {
        DownloadReportDialog(
            calculatorTitle = calculatorTitle,
            category = category,
            onDismiss = { showDialog = false },
            buildReportData = buildReportData
        )
    }
}
