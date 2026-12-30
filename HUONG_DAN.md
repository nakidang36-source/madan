# Cài đặt (Forge 1.20.1, Java 17)
1. Tải Forge MDK 1.20.1 (47.x) từ files.minecraftforge.net và giải nén.
2. Xóa thư mục `src` của MDK, chép thư mục `src` này vào.
3. Trong `gradle.properties` đặt `mod_id=madan` và `mod_group_id=com.example.madan`.
4. Chạy thử: `gradlew runClient`. Xuất file jar: `gradlew build` (nằm trong build/libs).

# Cách chơi
- Chế súng: sắt (góc trên phải), redstone (giữa), ván gỗ (góc dưới trái).
- Chế Đạn Ma Thuật: sắt + thuốc súng + mảnh thạch anh tím (không cần xếp hình).
- Cầm súng, ngẩng gần thẳng lên trời, chuột phải. Chọn giao dịch bằng nút trong khung chat.
- Đạn Tất Sát bắn bằng Súng Trường Triệu Hồi.
- Đổi đạn cần HƠN 15 tim. Để thử: `/attribute @s minecraft:generic.max_health base set 40` rồi hồi đầy máu.

# Skin của gã thương nhân
Thay `src/main/resources/assets/madan/textures/entity/dealer.png` bằng skin 64x64 (kiểu tay Steve).
