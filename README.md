# 📦 Merge'n'Feel (Forge 1.20.1)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-brightgreen.svg)](https://minecraft.net/)
[![Forge](https://img.shields.io/badge/Forge-47.4.0-orange.svg)](https://files.minecraftforge.net/)
[![CurseForge](https://img.shields.io/badge/CurseForge-1325001-firebrick.svg)](https://www.curseforge.com/minecraft/mc-mods/mergenfeel)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](https://opensource.org/licenses/MIT)

A high-performance Minecraft Forge 1.20.1 server & client mod for **mob stacking, item drop merging, and smart offhand Totem of Undying management**.

---

## 🇹🇭 คุณสมบัติหลัก (Key Features)

1. **ระบบรวมม็อบลดแล็ก (Mob Stacking Engine):**
   - รวมม็อบชนิดเดียวกันรอบตัวผู้เล่นเพื่อลด Entity Count และดัน Server TPS ให้สูงตลอดเวลา
   - มี 3 โหมดการทำงาน:
     - `OFF`: ปิดระบบม็อบสแตค
     - `NORMAL`: ตีตายทีละตัว (Peel-one) เหมาะกับเซิร์ฟเวอร์ Survival ทั่วไป
     - `ONE_HIT_KILL`: โหมดฟาร์มโหด ตีทีเดียวตายทั้งกอง ดรอปของและ EXP คูณตามจำนวนในสแตค
   - ป้องกันสไลม์, ม็อบติด In Love, และสัตว์กำลังติด Breeding Cooldown ไม่ให้รวมสแตคมั่ว
   - ป้องกันบั๊กม็อบอมตะ (Invulnerability Release) และบั๊กครีปเปอร์แยกร่าง

2. **ระบบรวมกองไอเทมดรอป (Item Stacker):**
   - รวมไอเทมชนิดเดียวกันที่ตกบนพื้นเป็นกองใหญ่ (แสดงชื่อและจำนวน xN พร้อมสีแบ่งตามหมวดหมู่)
   - ป้องกันบั๊กปั๊มไอเทม (Item Dupe Protection 100%) และคำนวณ Max Stack Size ถูกต้อง

3. **ระบบ Auto-Totem อัจฉริยะ (Smart Offhand Totem):**
   - จัดการ Totem of Undying เข้ามือซ้ายอัตโนมัติเมื่อมือซ้ายว่าง
   - โหมด Emergency Salvation: คุ้มครองชีวิตฉุกเฉินตอนจะตายจริงโดยไม่ผลาญโทเท็มทิ้งก่อนเวลา
   - ป้องกันโล่ตกพื้น (Shield Drop Guard): หากกระเป๋าเต็ม จะไม่ปลดโล่ออกเด็ดขาด
   - แยกการตั้งค่ารายคน (Per-Player UUID Settings) บันทึกจำค่าถาวร

4. **การเชื่อมต่อกับ OmniCore Web Studio:**
   - รองรับการควบคุมและสลับโหมดผ่านหน้าเว็บเบราว์เซอร์ของ OmniCore Web Studio ได้ทันที

---

## 🎮 คำสั่งในเกม (Commands)

| คำสั่ง (Command) | ระดับสิทธิ์ | คำอธิบาย |
| :--- | :--- | :--- |
| `/stackmob status` | OP Level 2 | ตรวจสอบสถานะและโหมดม็อบสแตคปัจจุบัน |
| `/stackmob toggle` | OP Level 2 | เปิด/ปิด ระบบม็อบสแตคทั้งเซิร์ฟเวอร์ |
| `/stackmob cycle` | OP Level 2 | สลับโหมดม็อบสแตค (OFF ➔ NORMAL ➔ ONE_HIT_KILL) |
| `/stackmob mode <off\|normal\|one_hit_kill>` | OP Level 2 | เจาะจงโหมดที่ต้องการเปิดใช้งาน |

---

## ⌨️ ปุ่มลัด (Keybinds)

- **`H`**: สลับโหมดม็อบสแตค (สำหรับ Admin)
- **`B`**: สลับโหมด Auto-Totem ส่วนตัว (ผู้เล่นทุกคน)
- **`U`**: สลายม็อบสแตคในพื้นที่ (Unstack)

---

## 📄 License
Licensed under the **MIT License**.
