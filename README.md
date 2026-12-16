# Bàn phím kính lỏng — gõ tiếng Việt + sticker

Bàn phím Android (IME) giao diện "kính lỏng", gõ tiếng Việt Telex/VNI, có khay Emoji và Sticker như Gboard.
Giao diện, chuyển động và cách dùng theo bản demo web trong [`docs/demo.html`](docs/demo.html).

- Máy mục tiêu: iQOO Neo 10 (Android 15/16). `minSdk 26`, `targetSdk 36`.
- Không xin quyền Internet, không thu thập dữ liệu gõ. Từ "đã học" để gợi ý chỉ lưu trong máy (có nút xoá; không học trong ô mật khẩu).

## Cài APK

1. Vào tab **Actions** (bản mới nhất mỗi lần push, mục *Artifacts* → `glass-keyboard-apk`) hoặc **Releases** (bản gắn tag `v*`), tải file `glass-keyboard-*.apk` về điện thoại.
2. Mở file APK, cho phép "Cài ứng dụng không rõ nguồn gốc" cho trình duyệt / trình quản lý tệp nếu máy hỏi.
3. Bản trong **Releases** được ký bằng khoá riêng của dự án (giữ trong GitHub Secrets, không nằm trong repo), nên bản mới cài đè được lên bản cũ và không ai khác ký giả được bản cập nhật.
   Nếu bạn từng cài bản v0.3.0 trở về trước (ký bằng khoá debug cũ), hãy **gỡ bản cũ một lần** rồi cài bản mới.
4. Chỉ tải APK từ trang Releases của repo này. Bàn phím đọc được mọi chữ bạn gõ, đừng cài bản do người lạ gửi.

## Bật bàn phím

1. Mở app **Bàn phím kính lỏng**.
2. Bấm **Mở cài đặt bàn phím** → bật *Bàn phím kính lỏng* (Android sẽ cảnh báo bàn phím có thể thu thập chữ gõ — đây là cảnh báo chung cho mọi bàn phím; app này không có quyền Internet).
   Trên OriginOS: *Cài đặt › Cài đặt khác › Bàn phím và phương thức nhập*.
3. Quay lại app, bấm **Chọn bàn phím** → chọn *Bàn phím kính lỏng*.
4. Gõ thử ngay trong ô **Gõ thử** của app.

## Tính năng

| | |
|---|---|
| Gõ tiếng Việt | Telex: `aa→â aw→ă ee→ê oo→ô ow→ơ uw/w→ư uow→ươ dd→đ`, dấu `s f r x j`, `z` xoá dấu, gõ lặp để huỷ, đặt dấu kiểu mới (hoà, thuỷ), bỏ qua `qu`, `gi`. VNI: `1–5` dấu, `6` mũ, `7` móc, `8` trăng, `9` đ, `0` xoá dấu. Nút **VN/EN** trên thanh. |
| Gợi ý từ | Thanh trên cùng; từ điển cơ bản (`app/src/main/assets/vi_words.txt`) + từ bạn hay gõ. Khớp cả khi chưa gõ dấu. |
| Bố cục | Chữ / số / ký hiệu, Shift (bấm 2 lần = Caps), giữ ⌫ để xoá liên tục, Enter đổi nhãn theo ô nhập (Gửi / Tìm / Xong / Tiếp / Đi). Tự viết hoa đầu câu. |
| Sticker & Emoji | Hàng dưới: ABC / Emoji / Sticker / ⌫. Sticker gửi bằng Commit Content API (PNG qua FileProvider); app không hỗ trợ thì chép ảnh vào bộ nhớ tạm và báo Toast. 8 nhân vật tự vẽ, vẽ lại từ SVG của demo. |
| Theme | 7 theme: Tím đêm, Hoàng hôn, Đại dương, Rừng xanh, Kẹo hồng, Sáng (chữ tối), Đen tuyền. Chọn trong app. |
| Sticker GIF | 24 sticker tự vẽ gửi dạng **GIF động**: 8 mặt tròn của demo + bộ **Bao** (bánh bao) và **Mướp** (mèo mướp), mỗi nhân vật 8 cảm xúc, mỗi cảm xúc một kiểu chuyển động (vẫy, nảy, rung, phập phồng, bồng bềnh). Mã hoá GIF ngay trong máy (`GifEncoder.kt`); app không nhận GIF thì gửi PNG. Xem trước: `docs/stickers-preview.html`. Hình được sinh từ `tools/sticker_art.py`. |
| Sticker của tôi | Thêm ảnh PNG/GIF/WebP/JPG từ máy, hoặc **nhập cả bộ sticker trong file .zip** (tối đa 1000 ảnh, mỗi ảnh ≤ 12 MB). Lưu trong bộ nhớ riêng của app, xoá được trong cài đặt. |
| Emoji | Gần **1.900 emoji** theo bộ Unicode 15.1, chia tab: **Gần đây**, Mặt cười, Người & cử chỉ, Động vật & cây, Đồ ăn, Đi lại & nơi chốn, Hoạt động, Đồ vật, Ký hiệu, Cờ. Emoji máy chưa hỗ trợ (Android cũ) được ẩn đi. Danh sách sinh bởi `tools/emoji_data.py` từ dữ liệu của Unicode ([điều khoản](https://www.unicode.org/terms_of_use.html)). |
| Nhóm sticker | Khay Sticker có hàng tab: **Gần đây**, từng bộ bạn nhập (mỗi file ZIP là một bộ, tên theo tên file), **Bao**, **Mướp**, **Mặt tròn**. Đổi tên / xoá từng bộ trong app cài đặt. |
| Gợi ý sticker | Gõ "cảm ơn", "haha", "đói", "khóc"… thì sticker khớp hiện ngay trên thanh gợi ý, chạm để gửi. Từ khoá lấy từ tên ảnh (cả từ tiếng Anh thông dụng như *cry*, *love*), từ file `.json` trong ZIP nếu có, gõ có dấu hay không dấu đều được. Tắt được trong cài đặt; không chạy trong ô mật khẩu / ô ẩn danh. |
| Dán ảnh chụp màn hình | Android không tự đưa ảnh chụp màn hình vào bộ nhớ tạm, nên khay 📋 đọc thẳng thư mục ảnh chụp màn hình (cần cho phép quyền **Ảnh** một lần trong app cài đặt). Chụp xong mở bàn phím: ảnh vừa chụp (≤ 2 phút) hiện ngay trên thanh gợi ý, chạm là dán. Không muốn cấp quyền thì dùng ô **Chọn ảnh trong máy…** (trình chọn ảnh của hệ thống, không cần quyền). |
| Bộ nhớ tạm (📋) | Khay chứa chữ và ảnh vừa sao chép (vd. "Sao chép hình ảnh" trong Chrome). **Chạm để dán thẳng vào ô chat** (ảnh gửi bằng Commit Content API), nhấn giữ ảnh để lưu thành sticker, nhấn giữ chữ để xoá. Chỉ giữ trong RAM khi bàn phím chạy, bỏ qua nội dung đánh dấu nhạy cảm (mật khẩu), tắt được trong cài đặt. |
| Di chuyển con trỏ | **Giữ phím cách** (hoặc vuốt ngang trên phím cách) rồi kéo: mỗi ~9dp là một ký tự, kéo lên / xuống một hàng phím là một dòng. Các phím khác mờ đi khi đang dời con trỏ. Chạm nhanh vẫn gõ dấu cách. |
| Nền trong suốt | Chọn **Trong suốt** ở mục Hình nền: bàn phím không vẽ nền riêng mà để lộ app phía sau, phím thành kính tối viền sáng. Bật thêm "Làm mờ app phía sau" (Android 12+) để có kính mờ. Bàn phím bên thứ ba không đọc được hình app phía sau nên không bẻ cong (khúc xạ) được nội dung đó như kính của hệ thống. |
| Kính lỏng | 3 mức **Thật / Tự nhiên / Mềm**. Android 13+: AGSL RuntimeShader khúc xạ theo SDF ở mép phím + giọt kính theo ngón tay, có tán sắc. Android 12: chỉ làm mờ (RenderEffect). Cũ hơn: nền trong suốt đơn giản. Tuỳ chọn thử nghiệm làm mờ app phía sau (cross-window blur). |
| Chuyển động | Trượt lên khi mở, phím lún + phát sáng rồi nảy lò xo, gợn sóng, bong bóng phóng to phím, giọt kính kéo dãn theo tốc độ, tia sáng, rung như thạch, vệt sáng lướt định kỳ, khay bật ra lần lượt, rung phản hồi. Tắt "Chuyển động đầy đủ" để tiết kiệm pin. |
| Cài đặt | Hướng dẫn bật, mức kính, hình nền (gradient động hoặc ảnh của bạn), âm thanh, rung, tia sáng, Telex/VNI, ô gõ thử. |

**Giới hạn:** bàn phím (IME) không đọc được nội dung app phía sau, nên khúc xạ chỉ áp lên hình nền bàn phím, các phím và giọt kính. Ô nhập + nút gửi trong demo web là phần của app chat, không thuộc bàn phím.

## Ảnh chụp màn hình

Chưa có ảnh chụp từ máy thật. Giao diện tham chiếu là bản demo `docs/demo.html` (mở bằng Chrome).
Sau khi cài, chụp màn hình và đặt vào `docs/screenshots/` rồi thêm vào đây.

## Build

Cần JDK 17 và Android SDK (hoặc mở thư mục bằng Android Studio).

```bash
./gradlew testDebugUnitTest   # unit test bộ gõ Telex/VNI
./gradlew assembleDebug       # APK ở app/build/outputs/apk/debug/
```

`gradlew` được GitHub Actions tạo và đưa vào repo ở lần build đầu; nếu chưa có, chạy `gradle wrapper --gradle-version 8.13`.

GitHub Actions (`.github/workflows/build.yml`): mỗi lần push chạy test + build và tải APK lên *Artifacts*; gắn tag `v*` (vd. `git tag v0.1.0 && git push --tags`) thì tạo Release kèm APK.

## Cấu trúc mã

| File | Vai trò |
|---|---|
| `VietComposer.kt` | Bộ ghép Telex/VNI (chuyển từ hàm `compose()` của demo), có unit test |
| `GlassKeyboardService.kt` | `InputMethodService`: composing text, Enter theo imeAction, sticker, rung/âm thanh |
| `KeyboardPanel.kt` | Ghép các lớp, hiệu ứng kính, trượt lên, rung thạch |
| `KeysView.kt` | Thanh gợi ý, hàng phím, khay sticker/emoji, cảm ứng |
| `FxView.kt` | Giọt kính, bong bóng phím, tia sáng, vệt sáng |
| `WallpaperView.kt` | Nền gradient với đốm màu trôi / ảnh người dùng |
| `GlassEffect.kt` | Shader AGSL + bản đồ khúc xạ mép phím |
| `Stickers.kt` | Vẽ 8 sticker từ path SVG, xuất PNG |
| `StickerStore.kt` | Kho sticker: GIF động của sticker tự vẽ, sticker của bạn, nhập ZIP |
| `StickerArt.kt`, `Svg.kt` | Bộ Bao & Mướp (tự sinh bởi `tools/sticker_art.py`) và hàm vẽ SVG lên Canvas |
| `GifEncoder.kt` | Mã hoá GIF động (LZW), có test giải mã lại bằng ImageIO |
| `ClipHistory.kt` | Lịch sử bộ nhớ tạm (chữ + ảnh) |
| `Themes.kt` | Danh sách theme |
| `SettingsActivity.kt` | Màn hình cài đặt |

## Giấy phép và ghi công

Mã nguồn tự viết, phát hành theo **MIT** (`LICENSE`). Không chép mã từ các dự án dưới đây; chỉ tham khảo cách tổ chức và ý tưởng:

- [HeliBoard](https://github.com/Helium314/HeliBoard) (GPL-3.0) — cách tổ chức `InputMethodService`, mẹo vùng trong suốt phía trên bàn phím cho bong bóng phím.
- [QWEA0/Liquid-Glass-Android](https://github.com/QWEA0/Liquid-Glass-Android) — ý tưởng khúc xạ theo SDF, tán sắc.
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) (Apache-2.0) — ý tưởng dùng RuntimeShader + RenderEffect.

Nếu sau này chép mã từ HeliBoard thì toàn bộ app phải chuyển sang GPL-3.0.
Sticker có sẵn là nhân vật tự vẽ, không dùng nhân vật có bản quyền. App không kèm sticker của bên thứ ba;
bộ sticker bạn tự nhập (ảnh, file zip) chỉ nằm trong máy bạn.
