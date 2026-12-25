package vn.personal.coithi.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vn.personal.coithi.R
import vn.personal.coithi.ui.theme.LocalSemanticTokens
import vn.personal.coithi.ui.theme.isReduceMotionEnabled

@Composable
fun CoithiSplashOverlay(onFinished: () -> Unit) {
    val context = LocalContext.current
    val semantic = LocalSemanticTokens.current
    val reduceMotion = remember(context) { isReduceMotionEnabled(context) }
    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.9f) }
    val contentAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val barProgress = remember { Animatable(if (reduceMotion) 1f else 0.15f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(280L)
            onFinished()
        } else {
            contentAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            logoScale.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            barProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
            delay(360L)
            contentAlpha.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        semantic.brandAzure.copy(alpha = if (semantic.isDark) 0.12f else 0.08f),
                        MaterialTheme.colorScheme.surface,
                        semantic.brandAmber.copy(alpha = if (semantic.isDark) 0.08f else 0.05f)
                    )
                )
            )
            .alpha(contentAlpha.value),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.scale(logoScale.value)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                tonalElevation = 2.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.size(width = 144.dp, height = 92.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.coithi_mark),
                    contentDescription = "Coi Thi",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Coi Thi",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Lịch coi thi & Thu nhập",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .width((96f * barProgress.value).dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(99.dp))
            ) {
                Box(modifier = Modifier.weight(1f).height(5.dp).background(semantic.brandAzure))
                Box(modifier = Modifier.weight(1f).height(5.dp).background(semantic.brandCrimson))
                Box(modifier = Modifier.weight(1f).height(5.dp).background(semantic.brandAmber))
            }
        }
    }
}
