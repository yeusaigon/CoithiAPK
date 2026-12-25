package vn.personal.coithi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.personal.coithi.R
import vn.personal.coithi.ui.theme.LocalCoithiPalette

/**
 * Mirrors Web `src/app/admin/faq/page.tsx`: Header logo, Các tính năng chính,
 * Bắt đầu sử dụng (01-03), and Lưu ý quan trọng (OneUni disclaimer).
 */
@Composable
fun FaqScreen() {
    val palette = LocalCoithiPalette.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header brand block
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(76.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.coithi_logo),
                        contentDescription = "Coithi",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Sổ Tay Coi Thi",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mọi thông tin bạn cần để sử dụng ứng dụng hiệu quả.",
                    fontSize = 14.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Card 1: Features
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.navy.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, palette.navy.copy(alpha = 0.1f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (palette.isDark) palette.blue else palette.navy,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Các tính năng chính",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                    }

                    HorizontalDivider(color = palette.separator)

                    FaqBullet("Quản lý lịch thi: ", "Thêm, sửa, xóa lịch coi thi nhanh chóng. Dữ liệu đồng bộ qua tài khoản Google.")
                    FaqBullet("Nhập & Xuất dữ liệu: ", "Hỗ trợ nhập lịch hàng loạt từ Excel (.xlsx) và xuất báo cáo PDF A4.")
                    FaqBullet("Thống kê thu nhập: ", "Tự động tính toán số tiết, đơn giá ngoại lệ và thù lao coi thi.")
                    FaqBullet("Tra cứu TKB: ", "Xem nhanh thời gian tiết học và sơ đồ giờ thi chuẩn của nhà trường.")
                }
            }
        }

        // Card 2: Getting Started
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.gold.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.15f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = palette.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Bắt đầu sử dụng",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                    }

                    HorizontalDivider(color = palette.separator)

                    FaqStep(
                        num = "01",
                        title = "Đăng nhập tài khoản",
                        desc = "Sử dụng tài khoản Google để hệ thống tự động đồng bộ dữ liệu của bạn trên Cloud với bản Web cũ."
                    )
                    FaqStep(
                        num = "02",
                        title = "Thêm lịch thi mới",
                        desc = "Nhấn nút + trên Bảng điều khiển, điền môn thi, ngày thi và các tiết bắt đầu/kết thúc hoặc chọn tab \"Theo Buổi\"."
                    )
                    FaqStep(
                        num = "03",
                        title = "Cài đặt đơn giá thù lao",
                        desc = "Truy cập mục Quản lý thu nhập để thiết lập đơn giá coi thi mặc định, ngoại lệ theo môn và mức thuế tạm thu."
                    )
                }
            }
        }

        // Card 3: Important Notice (Red Box)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (palette.isDark) palette.crimsonSoft.copy(alpha = 0.4f) else Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, if (palette.isDark) palette.crimson.copy(alpha = 0.35f) else Color(0xFFFEE2E2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (palette.isDark) palette.crimsonSoft else Color(0xFFFEE2E2),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = palette.crimson,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Lưu ý quan trọng",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.crimson
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Dữ liệu cá nhân: ") }
                                append("Đây là ứng dụng hỗ trợ cá nhân, không phải ứng dụng chính thức của Nhà trường.")
                            },
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = if (palette.isDark) palette.textPrimary else Color(0xFF7F1D1D)
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Phòng thi & Lịch thi: ") }
                                append("Lịch thi có thể thay đổi bất thường. Để cập nhật phòng thi chính xác nhất, quý thầy cô vui lòng luôn đối chiếu trực tiếp với ứng dụng ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("OneUni") }
                                append(" hoặc thông báo từ Phòng Khảo thí/Đào tạo.")
                            },
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = if (palette.isDark) palette.textPrimary else Color(0xFF7F1D1D)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Chúc quý thầy cô có một kỳ coi thi hiệu quả và thuận lợi!",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun FaqBullet(boldPrefix: String, rest: String) {
    val palette = LocalCoithiPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = CircleShape,
            color = palette.navy.copy(alpha = 0.08f),
            modifier = Modifier
                .padding(top = 3.dp)
                .size(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = if (palette.isDark) palette.blue else palette.navy,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.textPrimary)) {
                    append(boldPrefix)
                }
                append(rest)
            },
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = palette.textSecondary
        )
    }
}

@Composable
private fun FaqStep(num: String, title: String, desc: String) {
    val palette = LocalCoithiPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = num,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textSecondary.copy(alpha = 0.35f)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = desc,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = palette.textSecondary
            )
        }
    }
}
