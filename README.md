# Hanzi Tablet HSK (Android APK)

Ứng dụng Android học viết chữ Hán giản thể **HSK 1 đến HSK 6** có hỗ trợ trực tiếp **bảng vẽ điện tử kết nối qua cổng USB Type-C / OTG** với điện thoại (Wacom, Huion, XP-Pen, Gaomon, Veikk, Ugee, S-Pen / Android Stylus và cảm ứng tay).

## Tải file APK

Vào mục **[Releases](../../releases)** trên GitHub để tải file `HanziTabletHSK-v1.0.0.apk` và cài đặt trực tiếp lên điện thoại Android (Android 8.0+ / API 26+).

## Tính năng chính

### 1. Hỗ trợ bảng vẽ USB Type-C (Tự động phát hiện hoặc chọn thủ công)
- **Tự động phát hiện qua USB Host & InputManager**: Nhận diện ngay khi cắm bảng vẽ USB-C / OTG vào điện thoại (Wacom `0x056A`, Huion/Gaomon `0x256C`, XP-Pen/Ugee `0x28BD`, Veikk `0x2FEB`, UC-Logic/Parblo `0x5543`, Hanvon/Bosto `0x0B57`, Xencelabs `0x31DF` và các bảng vẽ HID chuẩn).
- **Tùy chọn bảng vẽ chi tiết**:
  - Chọn tự động hoặc chọn thủ công hãng bảng vẽ.
  - **Chống chạm lòng bàn tay (Palm Rejection / Stylus-only)**.
  - **Lực nhấn bút (Pressure Sensitivity)** với 4 chế độ độ cong (Nhẹ / Trung bình / Cứng / Tắt) + chỉnh độ dày nét bút.
  - **Con trỏ lơ lửng (Hover Cursor)** giúp dễ căn nét khi dùng bảng vẽ không màn hình.
  - **Chế độ tay trái** (xoay ngược 180°) và **gán chức năng nút bấm trên bút** (Undo / Xóa / Kiểm tra ngay) + hỗ trợ đầu tẩy (Eraser).
  - **Khu vực thử bảng vẽ (Live Test Pad)** hiển thị trực tiếp lực nhấn, tọa độ và trạng thái Hover.

### 2. Dữ liệu HSK 1 – HSK 6 đầy đủ (Offline 100%)
- **5.460 từ vựng HSK 1–6** đầy đủ chữ Giản thể, Pinyin, nghĩa Tiếng Việt và âm Hán-Việt:
  - HSK 1: 510 từ • HSK 2: 773 từ • HSK 3: 970 từ • HSK 4: 999 từ • HSK 5: 1.071 từ • HSK 6: 1.137 từ.
- **2.986 câu khuyết điền từ vào chỗ trống** phân chia theo độ khó HSK 1–6.
- Nhận diện chữ viết tay tiếng Trung giản thể bằng **Google ML Kit Digital Ink Recognition (`zh-Hani-CN`)** (tải mô hình ~20MB 1 lần duy nhất khi mở app lần đầu, sau đó dùng offline hoàn toàn).

### 3. Hai chế độ luyện viết + Từ điển HSK 1–6
- **Chế độ Viết từ (Nhìn Nghĩa + Pinyin → Viết chữ Giản thể)**:
  - Chọn 1 hoặc nhiều cấp độ HSK 1–6.
  - Tùy chọn ẩn/hiện Pinyin, Nghĩa tiếng Việt, Hán-Việt, ô kẻ chữ điền (田字格), thứ tự học (Ngẫu nhiên / Thứ tự / Ôn lại từ sai), tự động chuyển từ khi đúng, phát âm TTS tiếng Trung.
  - Hỗ trợ hiện nét mờ gợi ý (Ghost Trace) để tập tô khi quên chữ.
- **Chế độ Điền từ vào chỗ trống (HSK 1–6)**:
  - Hiển thị câu tiếng Trung có chỗ trống `____`, chọn độ khó HSK 1–6.
  - Tùy chọn ẩn/hiện bản dịch câu, nghĩa từ, Pinyin gợi ý.
  - Viết từ còn thiếu lên bảng vẽ để nhận diện chữ tiếng Trung, chấm Đúng/Sai và chuyển câu mới.
- **Từ điển HSK 1–6**: Tra cứu nhanh 5.460 từ theo chữ Hán, Pinyin, nghĩa Việt, nghe phát âm và bấm vào tập viết ngay.

## Tự build từ mã nguồn

```bash
./gradlew assembleRelease
```
File APK xuất ra tại: `app/build/outputs/apk/release/app-release.apk`

## Nguồn dữ liệu
- Dữ liệu từ vựng HSK 1–6, nghĩa tiếng Việt, Hán-Việt và câu ví dụ được tổng hợp từ dự án mã nguồn mở [han-ngu-studio](https://github.com/khanhnhanbk/han-ngu-studio) (MIT License).
