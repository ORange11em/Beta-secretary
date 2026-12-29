# เบต้า • สมุดนัดส่วนตัว (Beta Secretary)

![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Storage](https://img.shields.io/badge/Offline--First-Room%20%2B%20AES%20Backup-157A34)
![Version](https://img.shields.io/badge/Version-0.3--dev-D92B11)

แอปผู้ช่วยและสมุดบันทึกส่วนตัวภาษาไทยสำหรับ Android ที่ทำงานแบบ **Offline-First** เก็บข้อมูลทั้งหมดไว้ในเครื่องด้วย Room Database (ไม่มีบัญชีออนไลน์) ออกแบบด้วยระบบ **Telemetry UI + Material 3 + 60fps Motion System** ที่รองรับทั้งโหมดมืด/สว่าง, Dynamic Color, ฟอนต์ 200%, Reduce Motion และ TalkBack

---

## ดาวน์โหลดสำหรับมือถือ Android (1-Tap APK)

<p align="center">
  <a href="https://github.com/ORange11em/Beta-secretary/releases/download/latest-debug/Beta-Secretary-latest-debug.apk">
    <img src="https://img.shields.io/badge/%E2%AC%87%EF%B8%8F%20%E0%B8%94%E0%B8%B2%E0%B8%A7%E0%B8%99%E0%B9%8C%E0%B9%82%E0%B8%AB%E0%B8%A5%E0%B8%94%20APK%20%E0%B8%A5%E0%B9%88%E0%B8%B2%E0%B8%AA%E0%B8%B8%E0%B8%94-Android%208.0%2B-D92B11?style=for-the-badge&logo=android&logoColor=white" alt="ดาวน์โหลด APK ล่าสุดสำหรับ Android" />
  </a>
  &nbsp;
  <a href="https://github.com/ORange11em/Beta-secretary/releases">
    <img src="https://img.shields.io/badge/%E0%B8%94%E0%B8%B9%E0%B8%97%E0%B8%B8%E0%B8%81%E0%B9%80%E0%B8%A7%E0%B8%AD%E0%B8%A3%E0%B9%8C%E0%B8%8A%E0%B8%B1%E0%B8%99-Releases-1D222D?style=for-the-badge&logo=github&logoColor=white" alt="ดูทุกเวอร์ชันบน GitHub Releases" />
  </a>
</p>

> **ลิงก์ดาวน์โหลดตรง (แตะจากมือถือได้ทันที):** [Beta-Secretary-latest-debug.apk](https://github.com/ORange11em/Beta-secretary/releases/download/latest-debug/Beta-Secretary-latest-debug.apk)
>
> **วิธีติดตั้งบนมือถือ Android:**
> 1. แตะปุ่ม **ดาวน์โหลด APK ล่าสุด** ด้านบนเพื่อโหลดไฟล์ลงเครื่อง
> 2. แตะเปิดไฟล์ `Beta-Secretary-latest-debug.apk` จากแถบแจ้งเตือนหรือแอป *ไฟล์ / Downloads*
> 3. หากระบบถาม ให้กดอนุญาต **ติดตั้งแอปที่ไม่รู้จัก (Install unknown apps)** แล้วกด **ติดตั้ง** *(ติดตั้งแยกจาก Orange Fit ข้อมูลไม่ทับกัน)*

[สถานะและข้อจำกัด](docs/STATUS.md) · [คู่มือย้ายข้อมูล](docs/migration.md) · [การเชื่อมต่อ AI & Push](docs/services.md) · [แนวออกแบบ](docs/design.md) · [ตารางฟีเจอร์](docs/features.md) · [สัญญา JSON](docs/backup.schema.json) · [ภาพรวม 75 ลุค](docs/looks.jpg) · [ชิบิหลังบันทึก](docs/chibi.jpg)

---

## ภาพตัวอย่างหน้าจอ

<p align="center">
  <img src="docs/screens/welcome.png" width="180" alt="หน้าต้อนรับเบต้า" />
  <img src="docs/screens/light360.png" width="180" alt="หน้าวันนี้โหมดสว่าง จอเล็ก 360dp" />
  <img src="docs/screens/dark360.png" width="180" alt="หน้าวันนี้โหมดมืด จอเล็ก 360dp" />
  <img src="docs/screens/plan.png" width="180" alt="หน้าวางแผนและปฏิทิน" />
</p>
<p align="center">
  <img src="docs/screens/workout.png" width="180" alt="หน้าฝึกและโค้ชออกกำลังกาย" />
  <img src="docs/screens/food.png" width="180" alt="หน้าบันทึกและสแกนอาหาร" />
  <img src="docs/screens/finance.png" width="180" alt="หน้าการเงินและรายรับรายจ่าย" />
  <img src="docs/screens/chat.png" width="180" alt="หน้าคุยกับเบต้า" />
</p>

---

## ฟีเจอร์หลัก

### 1. วันนี้ & ผู้ช่วยเบต้า (`Today` & `Chat`)
- **สั่งงานด้วยภาษาไทยแบบออฟไลน์:** พิมพ์คำสั่งธรรมชาติ เช่น *“ดื่มน้ำไป 2 ขวด ขวดละ 600 มล.”*, *“พรุ่งนี้เก้าโมงเตือนจ่ายค่าเน็ต 599 บาท”*, *“จ่ายค่าเน็ตแล้ว 599 บาท”*, *“เดินแล้ว 3000 ก้าว”*, *“กินแล้ว ข้าวต้ม 250 kcal”* หรือถาม *“สรุปสัปดาห์”*
- **ปลอดภัยทุกการแก้ไข:** การเงินและการเปลี่ยนนัดจะแสดงหน้าต่างให้ตรวจและยืนยันก่อนบันทึกเสมอ พร้อมปุ่ม **ย้อนกลับ (Undo)**
- **AI ในเครื่อง & เซิร์ฟเวอร์ทางเลือก:** ใช้งาน **ถาม AI ในเครื่อง** และ **ประเมินอาหารในเครื่อง** ได้ทันทีโดยไม่ใช้อินเทอร์เน็ต (ไม่มีการเขียนข้อมูลทับสมุดอัตโนมัติ) หรือจับคู่เซิร์ฟเวอร์ HTTPS ส่วนตัวเพื่อใช้บริการ AI ผ่านเครือข่ายและรับ Push แบบขอสิทธิ์ทีละบริการ
- **เบต้า 75 ลุค + ชิบิ:** ภาพตัวละครปรับตามหน้าจอและช่วงเวลา 5 ช่วงในวัน (เช้า • ทำงาน • เย็น • พัก • กลางคืน) เปิดดูครบทุกลุคได้ใน **ตู้เสื้อผ้า** ([รายการลุค](app/src/main/assets/beta_manifest.json))

### 2. วางแผน นัดหมาย และนาฬิกาปลุก (`Plan`)
- ปฏิทินรายสัปดาห์พร้อมแถบเลือกวันแบบลื่นไหล เปลี่ยนสัปดาห์ด้วยแอนิเมชัน slide + fade
- รายการนัดรองรับการปัด (**Swipe** ขวาเพื่อติ๊กเสร็จพร้อมเส้นขีดฆ่าและ confetti เมื่อจบงานสุดท้ายของวัน / ปัดซ้ายเพื่อลบ) และวงแหวนนับถอยหลังสำหรับนัดที่ใกล้ถึงเวลา
- ตั้งปลุกครั้งเดียวหรือซ้ำรายสัปดาห์ พร้อมโหมด **นาฬิกาข้างเตียง (Bedside Clock)**

### 3. การเงิน (`Finance`)
- สรุปรับ–จ่าย–คงเหลือ กรองตามช่วงวัน หมวดหมู่ หรือคำค้นหา และแตะรายการเพื่อขยายรายละเอียดหรือแก้ไขได้ทันที
- **สแกนสลิป/ใบเสร็จในเครื่อง:** อ่านตัวเลขยอดเงินจากรูปด้วย ML Kit ออฟไลน์ (และเปิดตัวเลือกทดลองอ่านภาษาไทยแยกได้) *ไม่มีการเชื่อมต่อหรือหักบัญชีธนาคาร*

### 4. ดูแลตัวเอง 7 โมดูล (`Care Hub`)
| โมดูล | ความสามารถ |
|---|---|
| **ฝึก (`workout`)** | โหมดโค้ชทั่วไป / `Femboy` / พัก • ตารางแรงต้านและคาร์ดิโอ • **Live Workout Sheet** พร้อมตัวจับเวลาวงกลมและเสียงนำภาษาไทย (TTS) ออฟไลน์ |
| **อาหาร (`food`)** | ถ่ายรูปอาหารหรือฉลาก 7-11 วิเคราะห์ด้วย **Gemini Vision** (คีย์เข้ารหัสใน Android Keystore) หรืออ่านฉลากออฟไลน์ + ชุดเมนูประจำและสรุป Energy / Protein / Sodium *(ค่าประมาณไม่ใช่คำแนะนำทางการแพทย์)* |
| **น้ำดื่ม (`water`)** | บันทึกปริมาณน้ำพร้อมปุ่มด่วน, แถบความคืบหน้า และเอฟเฟกต์ฉลองทุกหลักลิตร |
| **เช็กอิน (`checkin`)** | บันทึกอารมณ์และเช็กลิสต์นิสัยประจำวัน 4 ข้อ |
| **การนอน (`sleep`)** | จับเวลาการนอนสด (Live Sleep Session) หรือบันทึกเวลาเข้านอน–ตื่นนอนและคุณภาพการนอนย้อนหลัง |
| **สุขภาพ (`health`)** | บันทึกจำนวนก้าว เช็กท่านั่ง/ท่านอน และตั้งเตือนเปลี่ยนท่าใน 30 นาที |
| **ความก้าวหน้า (`progress`)** | บันทึกสัดส่วน (น้ำหนัก/เอว/สะโพก) เก็บรูปเทียบในเครื่อง และทบทวนแนวโน้ม 7 วันเทียบสัปดาห์ก่อน |

### 5. ความเป็นส่วนตัวและสำรองข้อมูล (`Profile` & `Backup`)
- เก็บข้อมูลทั้งหมดในเครื่อง ไม่ต้องสร้างบัญชี แยกการติดตั้งจาก Orange Fit
- ส่งออกได้ทั้ง **JSON ธรรมดา** และ **ไฟล์เข้ารหัส AES (`.beta`)** เมื่อกำหนดรหัสผ่านอย่างน้อย 10 ตัวอักษร เลือกแยกได้ว่าจะรวมรูปย่อหรือประวัติคำสั่งหรือไม่
- นำเข้าพร้อมหน้าตัวอย่างตรวจยอด เลือกแก้ข้อขัดแย้ง (conflict) รายวัน/ราย ID ได้ และมีจุดกู้คืนก่อนการนำเข้าล่าสุด *(ขนาดข้อมูลรวมรูปย่ออยู่ภายใต้ข้อจำกัดสมุด 4 MiB)*

---

## Design System & Motion System

- **Theme & Color ([`BetaTheme.kt`](app/src/main/java/app/beta/ui/theme/BetaTheme.kt)):** รองรับ **Material 3 Dynamic Color** (Android 12+ ปิด/เปิดได้ในโปรไฟล์) และ Fallback Palette โหมดมืด/สว่างที่ผ่านมาตรฐานคอนทราสต์ **WCAG AA (≥ 4.5:1)** พร้อมสลับธีมด้วยแอนิเมชัน **Circular Reveal** จากจุดที่แตะ
- **Thai-Safe Typography:** ใช้ฟอนต์ `Noto Sans Thai` ครบทั้ง 15 ระดับ พร้อม `lineHeight ≥ 1.5x` และ `includeFontPadding = true` เพื่อไม่ให้สระบน–ล่างและวรรณยุกต์ภาษาไทยโดนตัด
- **Unified Components ([`BetaComponents.kt`](app/src/main/java/app/beta/ui/components/BetaComponents.kt)):** ระยะห่างระบบ `4/8dp`, มุมโค้ง `12–28dp`, พื้นที่กดทุกจุด `≥ 48dp`, Skeleton Shimmer แทน Spinner, Empty State และ Error Shake พร้อมปุ่ม Retry
- **60fps Motion & Accessibility ([`BetaMotion.kt`](app/src/main/java/app/beta/ui/motion/BetaMotion.kt)):**
  - Duration tokens (`150 / 250 / 400 / 500ms`), Emphasized Easing, Tactile Spring (`dampingRatio 0.75–0.85`)
  - อ่านค่าแอนิเมชันต่อเนื่องใน draw/layer phase (`graphicsLayer`, `drawBehind`, `Canvas`) เพื่อลด recomposition ให้เป็นศูนย์
  - รองรับ **Reduce Motion** ของระบบ (ลดแอนิเมชันเหลือ fade 100ms และหยุด loop ต่อเนื่อง), ขนาดฟอนต์ **200%**, จอเล็ก **360dp**, แท็บเล็ต **≥ 600dp** และ **TalkBack** (`contentDescription` ครบทุกปุ่มไอคอน)

---

## ลองใช้งานเบื้องต้น

1. **เริ่มต้นใช้งาน:** เลือก **เริ่มด้วยสมุดเปล่า** หรือนำเข้าไฟล์สำรองผ่านตัวเลือกไฟล์ของ Android *(เก็บไฟล์ต้นฉบับไว้จนกว่าจะตรวจยอดครบ)*
2. **ลองคุยกับเบต้า:** แตะรูปเบต้า พิมพ์ *“ดื่มน้ำไป 2 ขวด ขวดละ 600 มล.”* กดยืนยัน แล้วลองแก้ด้วย *“จริง ๆ ขวดละ 500”* พร้อมทดสอบปุ่ม **ย้อนกลับ**
3. **ลอง AI ในเครื่อง:** ในหน้าแชตพิมพ์ *“ช่วยวางแผนงาน”* แล้วกด **ถาม AI ในเครื่อง** หรือในหน้าอาหารกรอก *“ไข่ต้ม”* แล้วกด **ประเมินอาหารในเครื่อง**
4. **ตั้งค่าเพิ่มเติม:** เปิดไอคอนเฟือง (**โปรไฟล์**) เพื่อสลับธีม (มืด / สว่าง / ระบบ), เปิด–ปิด Material You, จัดทางลัด, ใส่ Gemini API Key สำหรับสแกนอาหาร, จับคู่เซิร์ฟเวอร์ AI & Push ([อ่านวิธีตั้งค่า](docs/services.md)) หรือสำรองข้อมูล

---

## การ Build และทดสอบ

### เครื่องมือที่ใช้
- **JDK 17**, **Android SDK 35**, **Build-Tools 34.0.0**, **Gradle Wrapper 8.10.2**
- **AGP 8.7.3**, **Kotlin & Compose Compiler 2.0.21**, **Compose BOM 2024.12.01**, **Room 2.6.1**, **KSP 2.0.21-1.0.28** *(ดูรายการ dependency ทั้งหมดใน [`app/build.gradle.kts`](app/build.gradle.kts))*

### คำสั่ง Build & Unit / UI QA Tests
ตั้งค่า `ANDROID_HOME` และ `JAVA_HOME` แล้วรันจากรากรีโป:

```sh
# Build Debug APK และรัน Unit Tests + Robolectric UI/QA Tests (รวม WCAG AA, 360dp/200% font, Tablet, Reduce Motion)
./gradlew testDebugUnitTest assembleDebug

# ชุดตรวจเต็มรูปแบบ (AndroidTest, Lint, Benchmark)
./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug assembleBenchmark

# สคริปต์ตรวจโครงสร้างบิลด์และชุดภาพตัวละคร (ต้องใช้ Python 3 + jsonschema และ ImageMagick 6 สำหรับ check_looks.py)
python3 tools/check_build.py
python3 tools/check_looks.py
```

### ทดสอบบน Android Emulator (แยกจากข้อมูลจริง)
> ชุดทดสอบหน้าจอจะสร้างข้อมูลสมมติและบันทึกภาพไว้ในพื้นที่ของแอป

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

# ทดสอบ Layout บนความกว้าง 360dp (ตัด -e widths 360 เพื่อกวาด 320/360/412/600 dp)
adb shell am instrument -w -e syntheticScreens true -e widths 360 \
  app.beta.secretary.dev.test/androidx.test.runner.AndroidJUnitRunner

# ทดสอบเฉพาะ Room Database & Migration (v1 -> v2)
adb shell am instrument -w -e class app.beta.StorageTest \
  app.beta.secretary.dev.test/androidx.test.runner.AndroidJUnitRunner
```

---

## โครงสร้างโปรเจกต์

```text
app/src/main/java/app/beta/
├── MainActivity.kt         # App Shell, SplashScreen, NavHost, BottomBar / NavigationRail, Closet
├── Notebook.kt             # Welcome/Onboarding, Today, Chat, Profile, Backup & Restore
├── Planning.kt             # Calendar, Tasks/Events (Swipe), Alarms, Bedside Clock, Finance
├── Care.kt                 # Care Hub และ 7 โมดูลดูแลตัวเอง (workout/food/water/checkin/sleep/health/progress)
├── CoachUi.kt              # MoveCard, LiveWorkoutSheet, FoodScannerCard, MealSets
├── MoneyForm.kt            # ฟอร์มเพิ่ม/แก้ไขรายการการเงิน
├── Media.kt                # PhotoPicker, Receipt OCR (ML Kit), Gallery
├── Services.kt             # GeminiVisionSettings, AI & Push Server Pairing, PushInbox
├── TelemetryUi.kt          # BetaHeroCard, TelemetryCard, LiveBadge, TrackProgress, CircularTelemetryTimer
├── ui/
│   ├── theme/BetaTheme.kt          # Material 3 Dynamic Color, WCAG AA palettes, Thai Typography, Spacing/Radius/Touch tokens
│   ├── components/BetaComponents.kt # Shared M3 components (Button, Card, TextField, Chip, Sheet, Dialog, Snackbar, Empty, Skeleton)
│   └── motion/BetaMotion.kt        # Motion tokens, Reduce Motion specs, GPU modifiers & animation primitives
├── Desk.kt                 # ViewModel & UI state orchestration
├── Journal.kt              # Room database & atomic transactions
├── ReadModel.kt            # Derived read projections สำหรับหน้าจอ
├── Backup.kt               # JSON / AES export, import preview & conflict merge
├── Assistant.kt / ThaiModel.kt / ThaiReader.kt  # ตัวตีความคำสั่งภาษาไทยและ AI ออฟไลน์
├── Coach.kt / FoodVision.kt / Gateway.kt / PushService.kt / Reminders.kt
└── Looks.kt / Chibi.kt / FrameRun.kt

app/src/test/java/app/beta/
├── MotionTokensTest.kt     # ตรวจ Duration/Spring/Easing, Reduce Motion, Thai >= 1.5x, >= 48dp และ WCAG AA contrast
├── Phase4QaRenderTest.kt   # Robolectric QA render (Light 360dp 200% font + Dark 840dp Tablet + TalkBack)
├── RenderScreensTest.kt    # เรนเดอร์ภาพหน้าจอหลักด้วย Robolectric Native Graphics
└── AssistantTest.kt, BackupTest.kt, ConsentTest.kt, FoodVisionTest.kt, IntegrityTest.kt, ReadModelTest.kt, UpgradeTest.kt

docs/                       # เอกสารออกแบบ, คู่มือย้ายข้อมูล, JSON schema, สถานะ และภาพหน้าจอ
server/                     # ตัวอย่างเซิร์ฟเวอร์เสริมสำหรับ AI & Push
tools/                      # สคริปต์ตรวจ APK และภาพตัวละคร
```

---

## หมายเหตุรุ่นพัฒนา (`0.3-dev`)

- APK แบบ Debug ใช้ลายเซ็นพัฒนาและ `applicationId = app.beta.secretary.dev` — **ห้ามเผยแพร่เป็นรุ่นจริง** ก่อนยืนยัน `applicationId` ถาวร, กุญแจเซ็น และ `versionCode`
- แอปมีสิทธิ์ `INTERNET` เพื่อใช้เฉพาะเมื่อผู้ใช้ตั้งค่า Gemini API Key หรือจับคู่เซิร์ฟเวอร์ AI/Push ด้วยตนเองเท่านั้น ไม่มี URL หรือ API Key ฝังไว้ล่วงหน้า
- ไฟล์ [`app/src/test/resources/legacy.json`](app/src/test/resources/legacy.json) เป็นข้อมูลสมมติสำหรับทดสอบเท่านั้น ไม่มีข้อมูลผู้ใช้จริง
- `app/schemas/` เก็บ Room schema ที่ KSP สร้าง และ `app/src/androidTest/` มีชุดทดสอบ migration จากฐานข้อมูลรุ่น 1 ไปรุ่น 2
