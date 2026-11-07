package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import org.json.JSONObject

data class OssLibraryInfo(
    val name: String,
    val artifact: String,
    val license: String,
    val licenseUrl: String,
    val copyright: String
)

data class OssFontInfo(
    val fontFamily: String,
    val files: List<String>,
    val license: String,
    val notes: String
)

@Composable
fun OpenSourceLicensesDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }

    val (libraries, fonts) = remember {
        val libs = mutableListOf<OssLibraryInfo>()
        val fts = mutableListOf<OssFontInfo>()
        try {
            val jsonString = context.assets.open("open_source_licenses.json").bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)

            val libArray = root.optJSONArray("libraries")
            if (libArray != null) {
                for (i in 0 until libArray.length()) {
                    val obj = libArray.getJSONObject(i)
                    libs.add(
                        OssLibraryInfo(
                            name = obj.optString("name"),
                            artifact = obj.optString("artifact"),
                            license = obj.optString("license"),
                            licenseUrl = obj.optString("licenseUrl"),
                            copyright = obj.optString("copyright")
                        )
                    )
                }
            }

            val fontArray = root.optJSONArray("bundledFonts")
            if (fontArray != null) {
                for (i in 0 until fontArray.length()) {
                    val obj = fontArray.getJSONObject(i)
                    val filesList = mutableListOf<String>()
                    val filesArr = obj.optJSONArray("files")
                    if (filesArr != null) {
                        for (j in 0 until filesArr.length()) {
                            filesList.add(filesArr.getString(j))
                        }
                    }
                    fts.add(
                        OssFontInfo(
                            fontFamily = obj.optString("fontFamily"),
                            files = filesList,
                            license = obj.optString("license"),
                            notes = obj.optString("notes")
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // Fallback default info
            libs.add(OssLibraryInfo("AndroidX & Jetpack Compose", "androidx.compose.material3", "Apache License 2.0", "", "The Android Open Source Project"))
            fts.add(OssFontInfo("Noto Sans & Devanagari", listOf("noto_sans.ttf", "noto_sans_devanagari.ttf"), "SIL Open Font License 1.1", "Devanagari text shaping"))
        }
        Pair(libs, fts)
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, GlassBorderEmerald, RoundedCornerShape(16.dp)),
            color = DarkSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Open Source Licenses",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextMuted
                        )
                    }
                }

                Text(
                    text = "NexzyMoney is built using verified permissive open-source software and typography.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )

                // Tab Selector
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = DarkSurfaceElevated,
                    contentColor = EmeraldLight
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Libraries (${libraries.size})", fontSize = 12.sp)
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FontDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Fonts & Assets", fontSize = 12.sp)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Content
                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(libraries) { lib ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DarkSurfaceElevated)
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = lib.name,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0x2210B981))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = lib.license,
                                                color = SageGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = lib.artifact,
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = lib.copyright,
                                        color = TextSecondary,
                                        fontSize = 10.5.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text(
                                    text = "Bundled Typography (SIL Open Font License 1.1)",
                                    color = LimeAccent,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            items(fonts) { font ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DarkSurfaceElevated)
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = font.fontFamily,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0x2210B981))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = font.license,
                                                color = SageGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Files: ${font.files.joinToString(", ")}",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = font.notes,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Iconography & Brand Assets",
                                    color = LimeAccent,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DarkSurfaceElevated)
                                        .padding(12.dp)
                                ) {
                                    Text("Google Material Design Icons", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("License: Apache License 2.0", color = SageGreen, fontSize = 11.sp)
                                    Text("Provided via androidx.compose.material:material-icons-extended", color = TextSecondary, fontSize = 11.sp)
                                }
                            }

                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DarkSurfaceElevated)
                                        .padding(12.dp)
                                ) {
                                    Text("NexzyMoney Brand Logo & Vector Art", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("License: Proprietary Original Asset", color = EmeraldLight, fontSize = 11.sp)
                                    Text("Created exclusively for the NexzyMoney platform.", color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
