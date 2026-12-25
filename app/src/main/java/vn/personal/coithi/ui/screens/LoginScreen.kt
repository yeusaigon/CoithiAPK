package vn.personal.coithi.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.R
import vn.personal.coithi.ui.theme.LocalCoithiPalette

/**
 * Mirrors Web `src/app/login/page.tsx`: Google 4-color top bar, Coithi logo,
 * "Chào mừng trở lại", "Tiếp tục với Google", plus an offline bypass option.
 */
@Composable
fun LoginScreen(
    signingIn: Boolean,
    onGoogleSignIn: () -> Unit,
    onContinueOffline: () -> Unit
) {
    val palette = LocalCoithiPalette.current
    val bgColor = if (palette.isDark) palette.canvas else Color(0xFFF6F8FC)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // 4-color Google strip matching login/page.tsx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f).height(6.dp).background(Color(0xFF4285F4)))
                        Box(modifier = Modifier.weight(1f).height(6.dp).background(Color(0xFFEA4335)))
                        Box(modifier = Modifier.weight(1f).height(6.dp).background(Color(0xFFFBBC04)))
                        Box(modifier = Modifier.weight(1f).height(6.dp).background(Color(0xFF34A853)))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 34.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.coithi_logo),
                            contentDescription = "Coithi",
                            modifier = Modifier.size(78.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = "Chào mừng trở lại",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Normal,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Đăng nhập để tiếp tục quản lý lịch coi thi trên Coithi.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(26.dp))

                        OutlinedButton(
                            onClick = onGoogleSignIn,
                            enabled = !signingIn,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, palette.border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = palette.card,
                                contentColor = palette.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (signingIn) "Đang đăng nhập..." else "Tiếp tục với Google",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "Sử dụng tài khoản Google đã dùng trên bản Web để tự động đồng bộ toàn bộ lịch thi.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(onClick = onContinueOffline) {
                            Text(
                                text = "Dùng trước ở chế độ Offline",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.blue
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Coithi giúp quản lý lịch coi thi gọn gàng và nhất quán.",
                fontSize = 12.sp,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
