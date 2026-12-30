<p align="center">
  <img src="docs/app-icon.png" width="112" height="112" alt="ไอคอนแอปเบต้า ธีม Strawberry Milk" />
</p>

<h1 align="center">เบต้า • สมุดนัดส่วนตัว (Beta Secretary)</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-3DDC84?logo=android&logoColor=white" alt="Platform" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Compose%20BOM-2026.03.01-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Material%203%20Expressive-1.5.0--alpha12-C93A72" alt="Material 3 Expressive" />
  <img src="https://img.shields.io/badge/Theme-Strawberry%20Milk%20Pastel-FF9EC4" alt="Theme" />
  <img src="https://img.shields.io/badge/Offline--First-Room%20%2B%20AES%20Backup-1F6E58" alt="Storage" />
  <img src="https://img.shields.io/badge/Version-0.4--dev.11%20(%23111)-C93A72" alt="Version" />
</p>

แอปผู้ช่วยและสมุดบันทึกชีวิตส่วนตัวภาษาไทยสำหรับ Android ที่ทำงานแบบ **Offline-First** เก็บข้อมูลทั้งหมดไว้ในเครื่องด้วย Room Database (ไม่มีบัญชีออนไลน์) มาพร้อมดีไซน์สไตล์ **Cozy Premium Anime** ธีม **Strawberry Milk Pastel** บน **Material 3 Expressive + 60fps Motion System**, **Android Adaptive Icon** (รองรับ Android 13+ Themed Icons และ Splash Screen เข้าชุดกัน), **โปรแกรมฝึก v1 (`training_program.json`) + หน้าเล่นท่าแบบเต็มจอ + เช็กอาการ/สัปดาห์พัก**, ระบบ**อัปเดตแบบติดตั้งทับจากในแอป**, และมาสคอตสาวอนิเมะ **“เบต้า”** ที่โต้ตอบได้ครบ 9 อารมณ์ รองรับโหมดสว่าง/มืด, ฟอนต์ 200%, Reduce Motion (`ANIMATOR_DURATION_SCALE = 0`) และ TalkBack

---

## ดาวน์โหลดสำหรับมือถือ Android (1-Tap APK)

<p align="center">
  <a href="https://github.com/ORange11em/Beta-secretary/releases/download/latest-debug/Beta-Secretary-latest-release.apk">
    <img src="https://img.shields.io/badge/%E2%AC%87%EF%B8%8F%20%E0%B8%94%E0%B8%B2%E0%B8%A7%E0%B8%99%E0%B9%8C%E0%B9%82%E0%B8%AB%E0%B8%A5%E0%B8%94%20Release%20APK%20(R8%20%E2%80%A2%20~78%20MB)-%E0%B9%81%E0%B8%99%E0%B8%B0%E0%B8%99%E0%B8%B3-C93A72?style=for-the-badge&logo=android&logoColor=white" alt="ดาวน์โหลด Release APK (R8) แนะนำสำหรับมือถือ" />
  </a>
  &nbsp;
  <a href="https://github.com/ORange11em/Beta-secretary/releases/download/latest-debug/Beta-Secretary-latest-debug.apk">
    <img src="https://img.shields.io/badge/%E2%AC%87%EF%B8%8F%20Debug%20APK%20(~91%20MB)-Android%208.0%2B-7A52C7?style=for-the-badge&logo=android&logoColor=white" alt="ดาวน์โหลด Debug APK" />
  </a>
  &nbsp;
  <a href="https://github.com/ORange11em/Beta-secretary/releases">
    <img src="https://img.shields.io/badge/%E0%B8%94%E0%B8%B9%E0%B8%97%E0%B8%B8%E0%B8%81%E0%B9%80%E0%B8%A7%E0%B8%AD%E0%B8%A3%E0%B9%8C%E0%B8%8A%E0%B8%B1%E0%B8%99-Releases-2A2033?style=for-the-badge&logo=github&logoColor=white" alt="ดูทุกเวอร์ชันบน GitHub Releases" />
  </a>
</p>

> **ลิงก์ดาวน์โหลดตรง (แตะจากมือถือได้ทันที — ล่าสุด `v0.4-dev.11` • `#111`):**
> - **แนะนำ — Release APK (R8 ลื่นพิเศษ ~78 MB):** [Beta-Secretary-latest-release.apk](https://github.com/ORange11em/Beta-secretary/releases/download/latest-debug/Beta-Secretary-latest-release.apk) *(เปิด R8 Minify + Shrink Resources และเซ็นด้วยกุญแจถาวรสำหรับติดตั้งทับได้ทุกบิลด์)*
> - **Debug APK (~91 MB):** [Beta-Secretary-latest-debug.apk](https://github.com/ORange11em/Beta-secretary/releases/download/latest-debug/Beta-Secretary-latest-debug.apk) *(มีโหมดเร่งเวลา **`10x`** ในหน้าเล่นท่าสำหรับทดสอบ)*
>
> **วิธีติดตั้งและอัปเดตแบบติดตั้งทับ (ข้อมูลไม่หาย):**
> 1. **เช็กอัปเดตจากในแอปได้เลย:** ไปที่ **โปรไฟล์ → อัปเดตแอป (ติดตั้งทับ)** → แตะ **เช็กอัปเดต** → **ติดตั้งทับเลย** *(แอปจะดาวน์โหลด Release APK และเปิดหน้าติดตั้งทับของ Android ให้อัตโนมัติ)*
> 2. **อัปเดตด้วยมือจากมือถือ:** แตะดาวน์โหลด `Beta-Secretary-latest-release.apk` แล้วแตะเปิดเพื่อติดตั้งทับได้เลย
> 3. **ทุกบิลด์บน GitHub Actions เซ็นด้วยกุญแจถาวรเดียวกัน** (SHA-256: `ED:0B:C7:BB:58:5C:04:2D:EF:20:0F:54:4E:4D:94:E4:1D:43:13:85:32:5D:7D:47:72:89:63:AB:8B:E8:B6:6E`) และเพิ่ม `versionCode` อัตโนมัติทุกครั้ง (`100 + GITHUB_RUN_NUMBER`)
> 4. **เปลี่ยนผ่านครั้งแรก (ครั้งเดียวเท่านั้น):** หากเครื่องเดิมติดตั้ง APK รุ่นเก่าก่อนเปลี่ยนเป็นกุญแจถาวร ให้ **ส่งออกไฟล์สำรอง (JSON / `.beta`)** → ลบแอปเก่า 1 ครั้ง → ติดตั้ง APK ใหม่ → นำเข้าข้อมูลกลับ จากนั้นรอบถัดไปจะติดตั้งทับได้ตลอดโดยไม่ต้องลบแอป *(ติดตั้งแยกจาก Orange Fit ข้อมูลไม่ทับกัน)*

[สถานะและข้อจำกัด](docs/STATUS.md) · [คู่มือย้ายข้อมูล](docs/migration.md) · [การเชื่อมต่อ AI & Push](docs/services.md) · [แนวออกแบบ](docs/design.md) · [ตารางฟีเจอร์](docs/features.md) · [สัญญา JSON](docs/backup.schema.json) · [ภาพรวม 75 ลุค](docs/looks.jpg) · [ชิบิหลังบันทึก](docs/chibi.jpg)

---

## ภาพตัวอย่างหน้าจอ (ธีม Strawberry Milk)

<p align="center">
  <img src="docs/screens/welcome.png" width="180" alt="หน้าต้อนรับเบต้า ธีม Strawberry Milk" />
  <img src="docs/screens/light360.png" width="180" alt="หน้าวันนี้โหมดสว่าง Strawberry Milk" />
  <img src="docs/screens/dark360.png" width="180" alt="หน้าวันนี้โหมดมืด Strawberry Milk" />
  <img src="docs/screens/plan.png" width="180" alt="หน้าวางแผนและปฏิทิน" />
</p>
<p align="center">
  <img src="docs/screens/workout.png" width="180" alt="หน้าฝึกและโค้ชออกกำลังกาย" />
  <img src="docs/screens/food.png" width="180" alt="หน้าบันทึกและสแกนอาหาร" />
  <img src="docs/screens/finance.png" width="180" alt="หน้าการเงิน Donut Chart และ Odometer" />
  <img src="docs/screens/chat.png" width="180" alt="หน้าคุยกับเบต้า Cookie Avatar และ Typing Dots" />
</p>

---

## ฟีเจอร์หลัก & มาสคอตเบต้า (`BetaMascot`)

### 1. มาสคอตอนิเมะ “เบต้า” โต้ตอบได้ 9 อารมณ์ + 75 ลุค
- **9 สีหน้าใน [`BetaMascot.kt`](app/src/main/java/app/beta/ui/components/BetaMascot.kt):** `normal`, `blink`, `happy`, `worried`, `sleepy`, `surprised`, `blush`, `pout` *(ไม่ได้เปิดแอปเกิน 3 วัน)* และ `wink` *(ตอนให้ทิปส์)* — โหลดภาพ WebP (`288×320` RGBA ใน `drawable-nodpi`) ไว้ล่วงหน้าทั้ง 9 ภาพและสลับด้วย `Crossfade(200ms)` ไม่กระตุก
- **แอนิเมชันมีชีวิต:** หายใจเบาๆ และลอยขึ้นลง (`rememberInfiniteTransition`), กระพริบตาแบบสุ่มทุก 3–5 วินาที, ด้านหลังมีรูปทรง **`MaterialShapes.Flower`** สีพาสเทลหมุนช้าๆ และ morph เป็น **`Heart`** ตอนดีใจ พร้อม **ประกายดาว 4 แฉก `✦`** วาดด้วย `Canvas` กระพริบสลับจังหวะ
- **Tap & Easter Egg:** แตะเบต้าแล้วเด้งแบบ **squash & stretch** (`Animatable`) พร้อมสั่นเบาๆ, **หัวใจ 5–8 ดวงลอยส่ายขึ้นแล้วจางหาย** และกล่องคำพูดสุ่ม — หาก **แตะรัว 5 ครั้งภายใน 2 วินาที** จะปลดล็อกหน้าเขิน `beta_blush` พร้อมข้อความ *“อ๊ะ จิ้มบ่อยจัง เขินนะ >///<”*
- **Typewriter & Stickers:** ข้อความทักทายเปลี่ยนตามช่วงเวลา (เช้า • บ่าย • เย็น • ดึก) พิมพ์ทีละ grapheme ด้วย **`BreakIterator`** ไม่ตัดสระ/อีโมจิ, หน้าว่างแสดง **`BetaDieCutSticker`** (ขอบขาวหนาแบบสติกเกอร์ไดคัท + เงาอ่อน) และกดการ์ดเบต้าเพื่อเปิดแชตด้วย **`SharedTransitionLayout`**
- **เบต้า 75 ลุค + ชิบิ:** ปรับชุดตามหน้าจอและช่วงเวลา 5 ช่วงในวัน ดูครบได้ใน **ตู้เสื้อผ้า** ([รายการลุค](app/src/main/assets/beta_manifest.json))

### 2. หน้าวันนี้ (`Today` • Wellness Bento Grid)
- **Hero Card:** พื้นหลัง radial mesh gradient 3 วงขยับช้าๆ พร้อม parallax ตอนเลื่อน และขอบเย็บด้ายเส้นประ **`Modifier.stitchedBorder()`** เว้นจากขอบการ์ด `6.dp`
- **Bento Grid ดูแลตัวเอง ([`BetaRichWidgets.kt`](app/src/main/java/app/beta/ui/components/BetaRichWidgets.kt)):**
  - กล่องใหญ่ **น้ำดื่ม (ฟ้าเด็ก `#D6EEFF` / `#1F3A52`):** แก้วน้ำคลื่น liquid fill วาดด้วย `Canvas` ล้อมด้วย **`CircularWavyProgressIndicator`** พร้อม **รอยอุ้งเท้าแมว 8 รอย (`BetaCatPawProgressRow`)** ที่ค่อยๆ เปลี่ยนเป็นสีชมพูและเด้งเมื่อครบทีละ 1/8 เป้า และยิงพลุ **`Konfetti`** รูป **หัวใจ ดาว และอุ้งเท้าแมว** (`Shape.DrawableShape`) สีชมพู ฟ้า ลาเวนเดอร์ เมื่อดื่มครบเป้า
  - กล่องเล็ก **ฝึก & อาหาร:** สรุปความคืบหน้าท่าฝึกและตัวเลขพลังงาน (kcal) แบบ count-up
- **การ์ดท่าระหว่างวัน (`Soleus Pushup` — ทุกวัน):** กดจับเวลา 10 หรือ 15 นาทีพร้อมจังหวะภาพ 1 ครั้ง/วินาที (เปิด/ปิดการสั่นได้), แสดงยอดสะสมเทียบเป้า 20–30 นาที/วัน, ตัวเลือกเสริมเดิน 10 นาทีหลังมื้อเย็น (ท่า 8) และแจ้งเตือนหลังมื้อเที่ยง/เย็นผ่านระบบนาฬิกาปลุกเดิม (`Reminders.sync`)
- **ปุ่ม `+ เพิ่มกิจกรรม`:** gradient + colored shadow + **shine sweep** 1 ครั้งตอนเปิดหน้า กดแล้วเปิด `ModalBottomSheet`

### 3. วางแผน นัดหมาย และนาฬิกาปลุก (`Plan`)
- **Week Strip:** ปัดซ้าย–ขวาเปลี่ยนสัปดาห์ด้วย **`HorizontalPager`**, วงไฮไลต์วันที่เลือกเลื่อนแบบ spring และมีจุดเล็กๆ ใต้วันที่มีนัด
- รายการนัดรองรับ **`Modifier.animateItem()`**, การปัดขวาเพื่อติ๊กเสร็จ (เส้นขีดฆ่า + confetti) / ปัดซ้ายเพื่อลบ และวงแหวนนับถอยหลังสำหรับนัดใกล้ถึงเวลา
- ตั้งปลุกครั้งเดียวหรือซ้ำรายสัปดาห์ พร้อมโหมด **นาฬิกาข้างเตียง (Bedside Clock)**

### 4. การเงิน (`Finance`)
- **Odometer Balance (`BetaOdometerMoneyText`):** ตัวเลขยอดคงเหลือหมุนทีละหลักด้วย **`AnimatedContent`** (หมุนขึ้นเมื่อเพิ่ม / หมุนลงเมื่อลด)
- **Sliding Segmented Control** (วันนี้ / เดือนนี้ / ทั้งหมด / เลือกช่วง) ไฮไลต์เลื่อนตามแบบ spring
- **Donut Chart (`BetaCategoryDonutChart`):** วาดด้วย `Canvas drawArc` แยกตามหมวดหมู่ เส้นค่อยๆ กวาดขึ้นตอนเปิดหน้า
- **รายการ `SwipeToDismissBox`:** ปัดซ้ายเพื่อลบ / ปัดขวาเพื่อแก้ไข ไอคอนขยายตามระยะปัด
- **ปุ่ม `+ บันทึกรายการ` แบบ Morphing (`BetaMorphingSubmitButton`):** แปลงร่างจาก ข้อความ → **`LoadingIndicator`** → **`✓`** พร้อมสั่นเบาๆ เมื่อบันทึกสำเร็จ
- **สแกนสลิป/ใบเสร็จในเครื่อง:** อ่านตัวเลขยอดเงินจากรูปด้วย ML Kit ออฟไลน์ *(ไม่มีการเชื่อมต่อหรือหักบัญชีธนาคาร)*

### 5. คุยกับเบต้า (`Chat` & Offline Thai AI)
- **สั่งงานด้วยภาษาไทยแบบออฟไลน์:** เช่น *“ดื่มน้ำไป 2 ขวด ขวดละ 600 มล.”*, *“พรุ่งนี้เก้าโมงเตือนจ่ายค่าเน็ต 599 บาท”*, *“จ่ายค่าเน็ตแล้ว 599 บาท”*, *“เดินแล้ว 3000 ก้าว”*, *“กินแล้ว ข้าวต้ม 250 kcal”* หรือ *“สรุปสัปดาห์”* พร้อมหน้าต่างตรวจยืนยันและปุ่ม **ย้อนกลับ (Undo)** เสมอ
- **Chat UI:** ฟองข้อความใหม่เด้งเข้าแบบ spring, **typing indicator จุด 3 จุดขยับเป็นคลื่น** (`StartOffset` ต่างกัน), กรอบ avatar **`MaterialShapes.Cookie9Sided`** (`BetaCookieAvatar`) หมุนช้าๆ ขณะเบต้ากำลังพิมพ์ และ suggestion chips ใน `LazyRow` เข้าแบบ stagger
- **AI ในเครื่อง & เซิร์ฟเวอร์ทางเลือก:** ถาม AI ในเครื่อง / ประเมินอาหารในเครื่องได้ออฟไลน์ หรือจับคู่เซิร์ฟเวอร์ HTTPS ส่วนตัวเพื่อใช้ AI ผ่านเครือข่ายและรับ Push แบบขอสิทธิ์ทีละบริการ

### 6. ดูแลตัวเอง 7 โมดูล (`Care Hub`)
| โมดูล | ความสามารถ |
|---|---|
| **ฝึก (`workout`)** | โปรแกรมจาก [`training_program.json`](app/src/main/assets/training/training_program.json) (`version: 1`, 12 ท่า × 8 หัวข้อ) • แยก 3 กลุ่ม (เวทปั้นก้น / คาร์ดิโอไร้เสียง / ระหว่างวันกับยืดเหยียด) • ผูกระดับ `เบา/ปานกลาง/หนัก` และโหมด `ไม่มีอุปกรณ์` • คำนวณช่วงเวลาจากเซ็ต/ครั้ง/tempo/พักจริง • **หน้าเล่นท่า (`WorkoutPlayerUi`)** พร้อมแถบจังหวะ tempo, ตัวเลขใหญ่, เทคนิคท้ายเซ็ต (`1.5 Reps`, `Pulses 5`), สั่นเบา/แรง, ปิดเสียงเป็นค่าเริ่มต้น, โหมด 10× เฉพาะ debug, และเบต้าดีใจ + confetti ตอนจบ • **เช็กอาการ** (DOMS / หยุดวันนี้ / เร่งด่วน + เบต้าหน้าเป็นห่วง), คำเตือนรายท่าตามอาการ (`เข่า`/`ซี่โครง`/`ไมเกรน`) และ **สัปดาห์พัก (Deload)** อัตโนมัติครบ 4–6 สัปดาห์ |
| **อาหาร (`food`)** | ถ่ายรูปอาหารหรือฉลาก 7-11 วิเคราะห์ด้วย **Gemini Vision** (คีย์เข้ารหัสใน Android Keystore) หรืออ่านฉลากออฟไลน์ + ชุดเมนูประจำและสรุป Energy / Protein / Sodium *(ค่าประมาณไม่ใช่คำแนะนำทางการแพทย์)* |
| **น้ำดื่ม (`water`)** | บันทึกปริมาณน้ำพร้อมปุ่มด่วน, รอยอุ้งเท้าแมว 8 รอย และเอฟเฟกต์ Konfetti ฉลองครบเป้า |
| **เช็กอิน (`checkin`)** | บันทึกอารมณ์และเช็กลิสต์นิสัยประจำวัน 4 ข้อ |
| **การนอน (`sleep`)** | จับเวลาการนอนสด (Live Sleep Session) หรือบันทึกเวลาเข้านอน–ตื่นนอนและคุณภาพการนอนย้อนหลัง |
| **สุขภาพ (`health`)** | บันทึกจำนวนก้าว เช็กท่านั่ง/ท่านอน และตั้งเตือนเปลี่ยนท่าใน 30 นาที |
| **ความก้าวหน้า (`progress`)** | บันทึกสัดส่วน (น้ำหนัก/เอว/สะโพก) เก็บรูปเทียบในเครื่อง และทบทวนแนวโน้ม 7 วันเทียบสัปดาห์ก่อน |

### 7. ความเป็นส่วนตัว สำรองข้อมูล และอัปเดตในแอป (`Profile` & `Backup`)
- เก็บข้อมูลทั้งหมดในเครื่อง ไม่ต้องสร้างบัญชี แยกการติดตั้งจาก Orange Fit
- **อัปเดตแอป (ติดตั้งทับ):** เช็กเวอร์ชันใหม่จาก GitHub Releases (`latest-debug`), ดาวน์โหลดพร้อมแถบความคืบหน้า และเปิดหน้าติดตั้งทับของ Android ได้จากหน้า *โปรไฟล์* ([`AppUpdater.kt`](app/src/main/java/app/beta/AppUpdater.kt))
- ส่งออกได้ทั้ง **JSON ธรรมดา** และ **ไฟล์เข้ารหัส AES (`.beta`)** เมื่อกำหนดรหัสผ่านอย่างน้อย 10 ตัวอักษร เลือกแยกได้ว่าจะรวมรูปย่อหรือประวัติคำสั่งหรือไม่
- นำเข้าพร้อมหน้าตัวอย่างตรวจยอด เลือกแก้ข้อขัดแย้ง (conflict) รายวัน/ราย ID ได้ และมีจุดกู้คืนก่อนการนำเข้าล่าสุด *(ขนาดข้อมูลรวมรูปย่ออยู่ภายใต้ข้อจำกัดสมุด 4 MiB)*

---

## ระบบโปรแกรมฝึก & ความปลอดภัย (Training Program v1)

- **ไฟล์ข้อมูลกลาง:** [`app/src/main/assets/training/training_program.json`](app/src/main/assets/training/training_program.json) (`version: 1`) — เก็บหมายเหตุ *ลดไขมันเฉพาะจุดไม่ได้*, ตารางรายสัปดาห์ 7 วัน, คำอธิบาย 4 หมวด, กติกา Deload, คำเตือนรายท่า (`cautions`) และท่าทั้ง 12 ท่าครบ 8 หัวข้อ (รองรับการอัปเดตท่าชุดต่อไปโดยแก้เฉพาะไฟล์ JSON นี้)
- **ตัวอ่านและคำนวณ ([`TrainingProgram.kt`](app/src/main/java/app/beta/TrainingProgram.kt)):** ใช้ `kotlinx-serialization-json:1.7.3` ที่มีอยู่แล้ว คำนวณช่วงเวลาฝึกจริงจากวอร์มอัพ เซ็ต ครั้ง tempo และเวลาพัก, ผูกตัวเลือก `เบา/ปานกลาง/หนัก` เข้ากับแบบง่าย/ปกติ/ยาก และสลับเป็นแบบไม่มีอุปกรณ์อัตโนมัติ พร้อมคงการแปลชื่อท่าเดิมจากประวัติเก่าและ Orange Fit
- **หน้าเล่นท่า ([`WorkoutPlayerEngine.kt`](app/src/main/java/app/beta/WorkoutPlayerEngine.kt), [`WorkoutPlayerUi.kt`](app/src/main/java/app/beta/WorkoutPlayerUi.kt)):**
  - ลำดับ *วอร์มอัพ → ท่าหลัก → คูลดาวน์* ตัวเลขใหญ่ชัดเจนสำหรับตอนนอนบนเสื่อ คงหน้าจอไม่ดับ (`FLAG_KEEP_SCREEN_ON`) และจับเวลาด้วย `SystemClock.elapsedRealtime()`
  - แถบ tempo นับอัตโนมัติ, ท่าแบบคู่ (`คู่ซ้ายขวา`) / ครั้งต่อข้าง (`ครั้งต่อข้าง`), เทคนิคท้ายเซ็ต (*1.5 Reps*, *Pulses 5*), วงแหวนพัก (`+15 วิ` / `ข้าม`), คาร์ดิโอวงจร `45/15 วิ` และท่ายืดแยกข้าง
  - เงียบเป็นค่าเริ่มต้นสำหรับหอพัก (เปิด/ปิดการสั่นและเสียงติ๊กเบาๆ `ToneGenerator` ได้ในตั้งค่า) พร้อมโหมดเร่งเวลา **`10x`** เฉพาะ `debug` build และหน้าสรุปที่มี **เบต้าหน้าดีใจ + confetti**
- **เช็กอาการ, คำเตือนรายท่า, สัปดาห์พัก & ท่าระหว่างวัน ([`WorkoutSafety.kt`](app/src/main/java/app/beta/WorkoutSafety.kt), [`WorkoutSafetyUi.kt`](app/src/main/java/app/beta/WorkoutSafetyUi.kt)):**
  - ปุ่ม **“เช็กอาการ”** ในหน้าฝึก, ระหว่างเล่นท่า และหน้าสรุป — แยก DOMS (ปกติ), หยุดฝึกวันนี้ (เปลี่ยนเป็นวันพัก + เบต้าหน้าเป็นห่วง) และอาการเร่งด่วน (พบแพทย์ทันที) พร้อมบันทึกลงประวัติรายวัน
  - ผูกคำเตือนรายท่าเข้ากับอาการที่เลือก (`เข่า` → งอเข่าลึก, `ซี่โครง` → นอนตะแคง/บิดลำตัวเฉพาะแบบยาก, `ไมเกรน` → ระวังกลั้นหายใจ)
  - รอบ **Deload** ชวนพักเมื่อครบ 4 สัปดาห์ เตือนชัดขึ้นที่ 6 สัปดาห์ และปรับปริมาณอัตโนมัติ 7 วัน (เวท 2 เซ็ต • คาร์ดิโอ 3 รอบ • ท่ายืดและท่าระหว่างวันคงเดิม)
  - การ์ด **Soleus Pushup** ทุกวันบนหน้า *วันนี้* พร้อมตัวจับเวลาจังหวะ 1 ครั้ง/วินาที, ตัวเลือกเสริมเดิน 10 นาทีหลังมื้อเย็น (ท่า 8) และแจ้งเตือนหลังมื้อเที่ยง/เย็น

---

## Design System & Motion System — ธีม “Strawberry Milk”

### ชุดสี Light / Dark (ปิด Dynamic Color • คอนทราสต์ WCAG AA ≥ 4.5:1)
| บทบาท | Light Mode | Dark Mode |
|---|---|---|
| **พื้นหลัง (ชมพูนม / พลัมเข้ม)** | `#FFF6F9` | `#1E1626` |
| **การ์ด (Surface)** | `#FFFFFF` | `#2A2033` |
| **สีหลัก (ชมพูราสป์เบอร์รี่ / พิงก์โกลว์)** | `#C93A72` | `#FF9EC4` |
| **ชมพูอ่อน (Chip ที่เลือก / Hero Card)** | `#FFD9E8` | `#5A2442` |
| **ฟ้าเด็ก (กล่องน้ำดื่ม)** | `#D6EEFF` | `#1F3A52` |
| **ลาเวนเดอร์ (กล่องนัดหมายและการเงิน)** | `#E9DEFF` | `#3A2C5C` |
| **ตัวหนังสือหลัก (Ink)** | `#3D2433` | `#F6E9F0` |

### ฟอนต์ รูปทรง และลวดลาย
- **Theme ([`Theme.kt`](app/src/main/java/app/beta/ui/theme/Theme.kt), [`Color.kt`](app/src/main/java/app/beta/ui/theme/Color.kt)):** ใช้ **`MaterialExpressiveTheme`** ส่ง `MotionScheme.expressive()` พร้อม `enableEdgeToEdge()`, `WindowInsets`, พื้นหลังไล่สี ชมพูนม → ลาเวนเดอร์ → ฟ้าเด็ก ทับด้วยลาย **gingham ความทึบ 4%** (`ImageShader`), `Modifier.premiumCard()` (`dropShadow` / `innerShadow` / hairline border) และ `Modifier.stitchedBorder()`
- **Typography ([`Type.kt`](app/src/main/java/app/beta/ui/theme/Type.kt)):** หัวข้อใช้ **`Mali` ตัวหนา** คู่กับเนื้อหา **`IBM Plex Sans Thai Looped`** ครบทั้ง type scale ตั้ง `lineHeight ≥ 1.5x` และ `includeFontPadding = true` เพื่อไม่ให้สระบน–ล่างและวรรณยุกต์ภาษาไทยถูกตัด
- **Shapes ([`Shape.kt`](app/src/main/java/app/beta/ui/theme/Shape.kt)):** การ์ดมุมโค้ง **`28.dp`**, ปุ่มและ chip ทรงแคปซูล (**pill**), และแถบนำทางลอยตัวกระจกฝ้า (**`Haze`**) ที่มี pill indicator **มีหูแมว 2 ข้าง (`CatEarPillShape`)** เลื่อนตามแท็บแบบ spring
- **Splash & Welcome:** ใช้ **`core-splashscreen`** ทำ exit animation ให้ไอคอนขยายและจางหาย เข้าสู่หน้าต้อนรับที่มีกลีบดอกไม้ลอยช้าๆ (`BetaFloatingPetalsCanvas`) และเบต้าเด้งทักทาย

### 60fps Performance & Reduce Motion
- **Zero-Recomposition Animations ([`BetaMotion.kt`](app/src/main/java/app/beta/ui/motion/BetaMotion.kt)):** อ่านค่าแอนิเมชันต่อเนื่องภายใน lambda ของ `graphicsLayer { }`, `offset { }`, `drawBehind { }`, `drawWithContent { }`, `Canvas` และ `BasicText` `ColorProducer`
- **Micro-Interactions:** `Modifier.pressScale()` (ยุบเหลือ `0.96f` แบบ spring + `LocalHapticFeedback`), stagger entrance, `Modifier.animateItem()`, collapsing header ด้วย `nestedScroll`, predictive back ใน `NavHost` และ Top Toast ของแอปเองด้วย `AnimatedVisibility`
- **Lazy Keys & Accessibility:** ใส่ `key` ครบทุก `LazyColumn`/`LazyRow`, รองรับ **Reduce Motion** (`ANIMATOR_DURATION_SCALE == 0` หยุด loop, ประกายดาว และหัวใจลอยทั้งหมด), ฟอนต์ **200%**, จอเล็ก **360dp**, แท็บเล็ต **≥ 600dp** และ **TalkBack**

---

## การ Build, R8 Release APK และทดสอบ

### เครื่องมือที่ใช้
- **JDK 17**, **Android SDK 35**, **Build-Tools 34.0.0**, **Gradle Wrapper 8.10.2**
- **AGP 8.7.3**, **Kotlin & Compose Compiler 2.0.21**, **Compose BOM 2026.03.01**, **Material 3 Expressive 1.5.0-alpha12**, **Haze 1.1.1**, **Konfetti Compose 2.0.5**, **Core SplashScreen 1.0.1**, **Room 2.6.1**, **KSP 2.0.21-1.0.28** *(ดูรายการทั้งหมดใน [`app/build.gradle.kts`](app/build.gradle.kts))*

### คำสั่ง Build & ตรวจสอบ
ตั้งค่า `ANDROID_HOME` และ `JAVA_HOME` แล้วรันจากรากรีโป:

```sh
# Build ทั้ง Debug และ Release (R8), รัน Unit Tests และ Lint
./gradlew testDebugUnitTest assembleDebug assembleRelease lintDebug --no-daemon

# ตรวจโครงสร้างบิลด์, Lint สะอาด, JSON schema และลายเซ็น Debug APK
python3 tools/check_build.py

# ตรวจชุดภาพตัวละครเบต้า 75 ลุค + ชิบิ (ต้องมี ImageMagick 6)
python3 tools/check_looks.py
```

### Release Build (R8 + ProGuard)
- ตั้งค่า `isMinifyEnabled = true` และ `isShrinkResources = true` พร้อมกฎครบชุดใน [`app/proguard-rules.pro`](app/proguard-rules.pro) (ครอบคลุม Kotlinx Serialization, Room, Tess-Two JNI, ML Kit, WorkManager และ Android components)
- ไฟล์ APK หลัง build:
  - **Release (R8, ~78 MB, เซ็นด้วยกุญแจถาวรใน CI):** `app/build/outputs/apk/release/app-release.apk`
  - **Debug (~91 MB):** `app/build/outputs/apk/debug/app-debug.apk`
- บน **GitHub Actions** ([`build-apk.yml`](.github/workflows/build-apk.yml)) จะดึง keystore ถาวรจาก Secrets (`BETA_KEYSTORE_BASE64`, `BETA_KEYSTORE_PASSWORD`, `BETA_KEY_ALIAS`, `BETA_KEY_PASSWORD`) และตั้ง `versionCode = 100 + GITHUB_RUN_NUMBER` เพื่อให้ทุกบิลด์ติดตั้งทับกันได้โดยข้อมูลไม่หาย (ส่วนการ build ในเครื่องที่ไม่ได้ตั้งค่า env เหล่านี้จะ fallback ไปใช้ debug keystore และ `versionCode = 3`)
- *หมายเหตุ:* ตอนเผยแพร่รุ่นจริงบน Play Store ให้เปลี่ยน `applicationId` ถาวรและพิจารณาเพิ่ม **Baseline Profile** สำหรับลดเฟรมกระตุกในการเปิดแอปครั้งแรก (cold start)

### ทดสอบบน Android Emulator (แยกจากข้อมูลจริง)
```sh
adb install -r app/build/outputs/apk/release/app-release.apk
# หรือใช้ Debug APK + ชุดทดสอบหน้าจอและ Room Migration
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

adb shell am instrument -w -e syntheticScreens true -e widths 360 \
  app.beta.secretary.dev.test/androidx.test.runner.AndroidJUnitRunner

adb shell am instrument -w -e class app.beta.StorageTest \
  app.beta.secretary.dev.test/androidx.test.runner.AndroidJUnitRunner
```

---

## โครงสร้างโปรเจกต์

```text
app/src/main/java/app/beta/
├── MainActivity.kt         # App Shell, SplashScreen exit anim, Edge-to-Edge, SharedTransitionLayout, Cat-Ear Haze BottomBar
├── Notebook.kt             # Welcome (petals), Today (Hero mesh + Bento grid), Chat (Cookie avatar + typing), Profile, Backup
├── Planning.kt             # HorizontalPager week strip, Tasks/Events (Swipe), Alarms, Bedside Clock, Finance (Odometer + Donut)
├── Care.kt                 # Care Hub และ 7 โมดูลดูแลตัวเอง (workout/food/water/checkin/sleep/health/progress)
├── CoachUi.kt              # Program (JSON v1), TrainingExerciseCard, DeloadStatusCard, PreCheck, FoodScannerCard, MealSets
├── TrainingProgram.kt      # ตัวอ่าน training_program.json, คำนวณช่วงเวลา, ผูกระดับ/อุปกรณ์ และแปลชื่อท่าเดิม
├── WorkoutPlayerEngine.kt  # State machine หน้าเล่นท่าแบบ elapsedRealtime, tempo, คู่/ต่อข้าง, เทคนิคท้ายเซ็ต, วงจรคาร์ดิโอ
├── WorkoutPlayerUi.kt      # หน้าเล่นท่าเต็มจอ (ตัวเลขใหญ่, สั่น/ติ๊กเงียบค่าเริ่มต้น, 10x debug, เบต้าดีใจ + confetti)
├── WorkoutSafety.kt        # เกณฑ์เช็กอาการ DOMS/หยุดวันนี้/เร่งด่วน, คำเตือนรายท่า, รอบ Deload และ alarm helpers
├── WorkoutSafetyUi.kt      # SymptomCheckDialog (เบต้าหน้าเป็นห่วง) และ SoleusPushupCard (จับเวลา 1Hz + เตือนมื้ออาหาร)
├── MoneyForm.kt            # ฟอร์มเพิ่ม/แก้ไขรายการการเงิน (Morphing submit button)
├── Media.kt                # PhotoPicker, Receipt OCR (ML Kit), Gallery
├── Services.kt             # GeminiVisionSettings, AI & Push Server Pairing, PushInbox
├── TelemetryUi.kt          # BetaHeroCard, TelemetryCard, LiveBadge, Cat-Ear BottomBar, CircularTelemetryTimer
├── ui/
│   ├── theme/
│   │   ├── Color.kt        # Strawberry Milk Light/Dark tokens, WCAG AA contrast, semantic colors
│   │   ├── Type.kt         # Mali Bold + IBM Plex Sans Thai Looped (Thai-safe lineHeight >= 1.5x)
│   │   ├── Shape.kt        # 28.dp card, pill buttons/chips, CatEarPillShape
│   │   ├── Theme.kt        # MaterialExpressiveTheme, gingham background, stitchedBorder, premiumCard, coloredButtonShadow
│   │   └── BetaTheme.kt    # Compatibility bridge for theme tokens
│   ├── components/
│   │   ├── BetaComponents.kt   # BetaCard, BetaChip, BetaSegmentedControl, BetaDieCutSticker, BetaEmptyState, TopToast
│   │   ├── BetaMascot.kt       # 9-mood BetaMascot, Flower->Heart morph, sparkles, hearts, 5-tap blush Easter egg, Konfetti
│   │   └── BetaRichWidgets.kt  # Bento grid, liquid wave glass, 8 cat paws, BreakIterator typewriter, Odometer, Donut, Morph button
│   └── motion/
│       └── BetaMotion.kt   # Motion tokens, Reduce Motion specs, pressScale, stagger, typing dots, GPU modifiers
├── Desk.kt                 # ViewModel & UI state orchestration (รวม prefs อุปกรณ์/เสียง/สั่น/Deload)
├── Journal.kt              # Room database & atomic transactions
├── ReadModel.kt            # Derived read projections สำหรับหน้าจอ
├── Backup.kt               # JSON / AES export, import preview & conflict merge
├── AppUpdater.kt           # เช็กอัปเดตจาก GitHub Releases, ดาวน์โหลด APK และเปิดหน้าติดตั้งทับผ่าน FileProvider
├── Assistant.kt / ThaiModel.kt / ThaiReader.kt  # ตัวตีความคำสั่งภาษาไทยและ AI ออฟไลน์
├── Coach.kt / FoodVision.kt / Gateway.kt / PushService.kt / Reminders.kt
└── Looks.kt / Chibi.kt / FrameRun.kt

app/src/main/assets/training/
└── training_program.json   # ข้อมูลโปรแกรมฝึก v1 (12 ท่า × 8 หัวข้อ, ตาราง 7 วัน, Deload, คำเตือนรายท่า)
app/proguard-rules.pro      # กฎ R8 / ProGuard สำหรับ Release APK
app/src/main/res/mipmap/             # ic_launcher.xml, ic_launcher_round.xml (Adaptive Icon + Monochrome)
app/src/main/res/drawable/           # ic_launcher_background.xml, ic_launcher_monochrome.xml, confetti_{heart,star,paw}.xml
app/src/main/res/drawable-nodpi/     # ic_launcher_foreground.webp, splash_icon.webp, beta_{normal..wink}.webp (9 อารมณ์) + 75 ลุค & ชิบิ
app/src/main/res/font/               # mali_*.ttf + ibm_plex_sans_thai_looped_*.ttf
app/src/main/res/xml/file_paths.xml  # FileProvider paths (camera/ และ updates/ สำหรับติดตั้งทับ APK)
app/src/test/java/app/beta/
├── TrainingProgramTest.kt      # ตรวจ schema JSON, 12 ท่า, id ไม่ซ้ำ, ช่วงตัวเลข, แปลชื่อประวัติเก่า
├── WorkoutPlayerEngineTest.kt  # ตรวจลำดับเล่นท่า, tempo, คู่/ต่อข้าง, 1.5 Reps/Pulses, 10x speed, Deload
├── WorkoutSafetyTest.kt        # ตรวจ DOMS/หยุด/เร่งด่วน, คำเตือน knee/rib/migraine, รอบ Deload 4–6 สัปดาห์, alarm
├── AppUpdaterTest.kt           # ตรวจการอ่าน marker versionCode/versionName และเลือก APK จาก GitHub Releases
├── MotionTokensTest.kt         # ตรวจ Tokens, Reduce Motion, Thai >= 1.5x, >= 48dp และ WCAG AA contrast
├── Phase4QaRenderTest.kt       # Robolectric QA (Light 360dp 200% font + Dark 840dp Tablet + TalkBack)
├── RenderScreensTest.kt        # เรนเดอร์ภาพตัวอย่างหน้าจอ Strawberry Milk (docs/screens/*.png)
└── AssistantTest.kt, BackupTest.kt, ConsentTest.kt, FoodVisionTest.kt, IntegrityTest.kt, ReadModelTest.kt, UpgradeTest.kt
```

---

## หมายเหตุรุ่นพัฒนา (`0.4-dev.11` • `#111`)

- **การเซ็นและติดตั้งทับ:** บิลด์จาก GitHub Actions ทั้ง `debug` และ `release` เซ็นด้วย keystore ถาวรเดียวกัน (เก็บใน GitHub Secrets) และ `versionCode` เพิ่มขึ้นอัตโนมัติทุกครั้ง ส่วนการ build ในเครื่องโดยไม่ตั้งค่า env จะใช้ debug keystore และ `versionCode = 3` — ใช้ `applicationId = app.beta.secretary.dev` (**ห้ามเผยแพร่ขึ้น Play Store** ก่อนยืนยัน `applicationId` ถาวร)
- **สิทธิ์ที่ใช้เพิ่ม:** `INTERNET` (เฉพาะเมื่อตั้งค่า Gemini API Key, จับคู่เซิร์ฟเวอร์ AI/Push หรือกดเช็กอัปเดตในแอปด้วยตนเอง), `VIBRATE` (สั่นบอกจังหวะระหว่างฝึก) และ `REQUEST_INSTALL_PACKAGES` (เปิดหน้าติดตั้งทับของ Android หลังดาวน์โหลด APK)
- ไฟล์ [`app/src/test/resources/legacy.json`](app/src/test/resources/legacy.json) เป็นข้อมูลสมมติสำหรับทดสอบเท่านั้น ไม่มีข้อมูลผู้ใช้จริง
- `app/schemas/` เก็บ Room schema ที่ KSP สร้าง และ `app/src/androidTest/` มีชุดทดสอบ migration จากฐานข้อมูลรุ่น 1 ไปรุ่น 2
