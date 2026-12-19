package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TeacherPersona
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.MarigoldBright
import com.example.ui.theme.MarigoldContainer
import com.example.ui.theme.MarigoldSecondary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnMarigoldContainer
import com.example.ui.theme.OnTerracottaContainer
import com.example.ui.theme.QuizPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaTertiary

data class TeacherAccent(
    val icon: ImageVector,
    val primary: Color,
    val gradientEnd: Color,
    val container: Color,
    val onContainer: Color
)

@Composable
fun rememberTeacherAccent(teacher: TeacherPersona): TeacherAccent {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return when (teacher) {
        TeacherPersona.MATH -> TeacherAccent(
            icon = Icons.Rounded.Functions,
            primary = if (isDark) Color(0xFF9AC8FF) else InfoBlue,
            gradientEnd = if (isDark) Color(0xFF3A7BBF) else Color(0xFF2882BC),
            container = if (isDark) Color(0xFF1A344D) else Color(0xFFD8ECF9),
            onContainer = if (isDark) Color(0xFFCDE6FF) else Color(0xFF0A324D)
        )

        TeacherPersona.SCIENCE -> TeacherAccent(
            icon = Icons.Rounded.Science,
            primary = if (isDark) EmeraldPrimaryDark else EmeraldPrimary,
            gradientEnd = if (isDark) Color(0xFF239E81) else EmeraldBright,
            container = if (isDark) Color(0xFF0F3D33) else EmeraldContainer,
            onContainer = if (isDark) Color(0xFFB8F5E3) else OnEmeraldContainer
        )

        TeacherPersona.ENGLISH -> TeacherAccent(
            icon = Icons.Rounded.MenuBook,
            primary = if (isDark) Color(0xFFC7B8FF) else QuizPurple,
            gradientEnd = if (isDark) Color(0xFF7D66D4) else Color(0xFF7A66C2),
            container = if (isDark) Color(0xFF2D254F) else Color(0xFFE8E2FA),
            onContainer = if (isDark) Color(0xFFE5DCFF) else Color(0xFF2B1E5C)
        )

        TeacherPersona.MENTOR -> TeacherAccent(
            icon = Icons.Rounded.AutoAwesome,
            primary = if (isDark) MarigoldBright else MarigoldSecondary,
            gradientEnd = if (isDark) Color(0xFFD68D24) else MarigoldBright,
            container = if (isDark) Color(0xFF47300A) else MarigoldContainer,
            onContainer = if (isDark) Color(0xFFFFE5B0) else OnMarigoldContainer
        )

        TeacherPersona.LANGUAGE -> TeacherAccent(
            icon = Icons.Rounded.Translate,
            primary = if (isDark) Color(0xFFFFB4A8) else TerracottaTertiary,
            gradientEnd = if (isDark) Color(0xFFC25C50) else Color(0xFFBF5D50),
            container = if (isDark) Color(0xFF4A201B) else TerracottaContainer,
            onContainer = if (isDark) Color(0xFFFFDAD4) else OnTerracottaContainer
        )

        TeacherPersona.COMMERCE -> TeacherAccent(
            icon = Icons.Rounded.AccountBalance,
            primary = if (isDark) Color(0xFF8BE0B0) else SuccessGreen,
            gradientEnd = if (isDark) Color(0xFF2F9C62) else Color(0xFF2B9C63),
            container = if (isDark) Color(0xFF153B27) else Color(0xFFD5F2E1),
            onContainer = if (isDark) Color(0xFFC2F5D8) else Color(0xFF0A3B22)
        )

        TeacherPersona.ANIMATION -> TeacherAccent(
            icon = Icons.Rounded.Animation,
            primary = if (isDark) Color(0xFFF5C45E) else Color(0xFF0E7478),
            gradientEnd = if (isDark) Color(0xFF1E9B9F) else Color(0xFF19979C),
            container = if (isDark) Color(0xFF143C3E) else Color(0xFFD2F0F1),
            onContainer = if (isDark) Color(0xFFC2F2F4) else Color(0xFF063739)
        )
    }
}

@Composable
fun TeacherAvatarBadge(
    teacher: TeacherPersona,
    size: Dp = 52.dp,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = rememberTeacherAccent(teacher)
    val ringColor = if (isSelected) MaterialTheme.colorScheme.primary else accent.primary.copy(alpha = 0.25f)
    val ringWidth = if (isSelected) 2.5.dp else 1.5.dp

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(ringWidth, ringColor, CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.primary, accent.gradientEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (teacher == TeacherPersona.MENTOR) {
            Image(
                painter = painterResource(id = R.drawable.img_mentor_avatar_1797696440411),
                contentDescription = "${teacher.displayName} avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = accent.icon,
                contentDescription = "${teacher.displayName} emblem",
                tint = Color.White,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}
