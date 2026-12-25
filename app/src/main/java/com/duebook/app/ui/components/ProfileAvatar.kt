package com.duebook.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File

/**
 * Displays the user's avatar using strict priority:
 * 1) Custom saved local avatar file (chosen via Photo Picker)
 * 2) Signed-in Google account photoUrl
 * 3) Monogram initial fallback
 */
@Composable
fun ProfileAvatar(
    customAvatarPath: String?,
    googlePhotoUrl: String?,
    displayName: String,
    fallbackEmail: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 18.sp
) {
    val customFile = remember(customAvatarPath) {
        customAvatarPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val model: Any? = customFile ?: googlePhotoUrl?.takeIf { it.isNotBlank() }
    val initial = remember(displayName, fallbackEmail) {
        displayName.trim().firstOrNull()?.uppercaseChar()?.toString()
            ?: fallbackEmail.trim().firstOrNull()?.uppercaseChar()?.toString()
            ?: "D"
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
