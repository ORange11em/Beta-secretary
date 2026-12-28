# เบต้า 0.2-dev • บันทึกการตรวจ

โค้ด Android อยู่ที่ราก Beta-secretary สาขา work ยังไม่เผยแพร่ ใช้ Orange-Fit ที่ bbd9cd62c2e35003f970638d20e8043e3d363258 และ premium-frontend ที่ 084bb920fa8e2aa8954fb96f15d273cfd4876b2e แบบอ่านอย่างเดียว ระบบที่ตรวจใช้ JDK 17, SDK 35 และ build-tools 34.0.0

## ไฟล์ส่งมอบ

- Beta-0.2-dev.apk ใช้ app.beta.secretary.dev, versionCode 2, Android 8 ขึ้นไป target 35 ผ่าน apksigner v2 ใบรับรอง debug ตรงกับรุ่น 0.1-dev ไม่ใช้ชื่อแพ็กเกจของ Orange Fit
- มีไลบรารี arm64-v8a, armeabi-v7a, x86 และ x86_64 ไม่มีสิทธิ์ INTERNET ตรวจว่ารูป โมเดล และ manifest อยู่ใน APK และไม่มี legacy.json ในตัวติดตั้ง
- ZIP รวมโครงการ Kotlin, Gradle Wrapper, Room schema, ตัวอย่างข้อมูลสมมติ, ชุดทดสอบและคู่มือ ตัด APK, local.properties, cache, ฐานข้อมูลและกุญแจเซ็นออก หากสร้างใหม่ด้วยกุญแจคนละชุด Android จะไม่รับเป็นตัวอัปเดต
- ใช้ [ตัวอย่างหน้าจอ](screens/overview.jpg), [การเทียบฟีเจอร์](features.md), [วิธีย้ายข้อมูล](migration.md), [JSON Schema](backup.schema.json), [ภาพหลัก](looks.jpg) และ [ชิบิ](chibi.jpg) ประกอบการตรวจ

## คำสั่งที่ใช้

จากรากโครงการ ระบุ ANDROID_HOME และ JAVA_HOME ตามเครื่อง หากอยู่ใน Cloud ชุดนี้ใช้ `source ../scratch/setup` ก่อน

```sh
./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug assembleBenchmark assembleConnected
python3 tools/check_looks.py
python3 tools/check_build.py
"$ANDROID_HOME/build-tools/34.0.0/apksigner" verify --verbose --print-certs app/build/outputs/apk/debug/app-debug.apk
"$ANDROID_HOME/build-tools/34.0.0/aapt" dump badging app/build/outputs/apk/debug/app-debug.apk
```

ต้องมี ImageMagick สำหรับภาพรวม และ Python jsonschema สำหรับตรวจ schema การตรวจพบคำเตือนชื่อ Composable ในการวัดเฟรม แก้แล้วรันซ้ำจน lint รายงาน No issues found ผลสร้างทั้งสามรุ่นผ่าน ใช้ Debug เป็นไฟล์ส่งมอบ ส่วน Connected เป็นโค้ดสำหรับเซิร์ฟเวอร์เสริม ดู [ข้อจำกัดและรูปแบบข้อมูล](services.md)

## ผล JVM

ผ่าน 27 รายการ ไม่มีข้าม

| ชุด | จำนวน | ขอบเขต |
|---|---:|---|
| AssistantTest | 4 | ข้อมูลน้ำ แก้ปริมาณเดิม ค่าใช้จ่ายกับการเตือน ย้ายฝึกไม่ชนงาน ขอบเวลา 5 ช่วง เที่ยงคืนและเขตเวลา |
| BackupTest | 6 | เทียบสมุดทั้งเล่มหลังนำเข้าและส่งออก ซ้ำ ID ชน ไม่มีข้อมูลเงิน ตัดไฟล์ รุ่นสูงเกินรองรับ รหัสผิด ข้อมูลเข้ารหัสเสียหาย จำกัดขนาดและความเป็นส่วนตัว |
| IntegrityTest | 5 | นัดเดิม ID เดิม ข้ามปี ICS วันว่าง ศูนย์และ null ไม่แทนหมวดที่ไม่มี เลขไทยและจำนวนเงิน |
| UpgradeTest | 8 | ตารางฝึกและรหัสเซต ขอบจับเวลา ยอดมื้อ รายการขัดแย้ง เลขใบเสร็จ การแก้เงิน คำสั่งและคำถาม เวรข้ามคืน |
| ConsentTest | 4 | ตรวจขอบเขตสิทธิ์ตามบริการและ URL ข้อมูลขั้นต่ำ ปฏิเสธ URL ไม่ปลอดภัย และยกเลิกคำตอบช้า ใช้ adapter จำลอง |

ในข้อมูลจำลองจากตัวส่งออกเดิม น้ำ 1,200 มล. และประวัติอีก 1,200 มล. ได้ยอด 1,200 มล. เงิน 12,345 สตางค์แสดง 123.45 บาท ตรวจ Draft 2020-12 กับ JSON เดิมและแบบห่อข้อมูลใหม่ ตรวจพิกเซลภาพย่อไม่ซ้ำและความโปร่งใสครบทั้ง 150 ภาพ

## การทดสอบ Android

คำสั่งสำหรับ emulator ที่สร้างแยกและมีเฉพาะข้อมูลสมมติ ชุดจับภาพเปลี่ยนสถานะเริ่มใช้ ธีม และเขียนสมุดทดสอบ ห้ามรันกับข้อมูลจริง

```sh
adb install -r build/deliverables/Beta-0.1-dev.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e syntheticScreens true app.beta.secretary.dev.test/androidx.test.runner.AndroidJUnitRunner
```

โค้ดทดสอบ Android มีการอัปเกรดฐาน 1 เป็น 2 ตรวจ operationId ซ้ำและการย้อนกลับเมื่อ revision เปลี่ยน ใช้ SQL abort จำลองการเขียนล้มเหลว ทดสอบนำเข้าไฟล์เดิมสองครั้ง ปิดฐาน เปิดใหม่ ส่งออกและนำเข้าฐานว่าง ตรวจ JSON ทั้งเล่ม รวมการสร้าง Activity ใหม่พร้อมแชต การยืนยัน แก้และย้อนน้ำ การเลือกโปรแกรมและชุดมื้อ และภาพจำลอง OCR

รอบสุดท้ายใช้ AOSP Android 11 API 30 บน Android SDK built for x86_64 จอ 720×1440 ที่ 320 dpi ใช้ TCG แบบซอฟต์แวร์ ไม่มี KVM ตอนเริ่มระบบจำลองครั้งแรก Network Stack และ System UI ไม่ตอบสนองก่อนการติดตั้ง ระบบเริ่มบริการใหม่แล้วจึงทดสอบได้ ใช้ adb install -r ติดตั้ง 0.1-dev แล้วอัปเดต 0.2-dev โดยไม่ถอน ตรวจ dumpsys package ได้ versionCode 2 และ versionName 0.2-dev

ชุด Android ผ่านทั้ง 6 รายการ ใช้ 297.534 วินาที

- DeviceTest.coachAndFood เลือกโปรแกรมแรงต้านและชุดวุ้นเส้น ตรวจค่าที่บันทึกและเทียบสมุดทั้งเล่มหลังย้อนกลับทั้งสองครั้ง
- DeviceTest.layouts ตรวจการเปลี่ยนแท็บและเก็บภาพจาก Compose ทดสอบความกว้างโดยจำลอง LocalConfiguration และ LocalDensity บนจอเดียว [320/360/412/600 dp ในสองธีม](screens/sizes.jpg) และ [320 dp ตัวอักษร 200%](screens/large.png) ตรวจด้วยตา หน้า 600 dp เปลี่ยนเป็นรางด้านข้าง บนหน้าจอแคบต้องเลื่อนแถววันที่ปฏิทินและคำถามลัดในแชตแนวนอน ไม่ใช่การยืนยันว่าทุกหน้าย่อยผ่านทุกขนาด
- DeviceTest.offlineFlow สร้าง Activity ใหม่ ร่างคำสั่งยังอยู่ ยืนยันดื่ม 2×600 มล. แก้เป็น 2×500 มล. แล้วย้อนกลับยอดเดิม
- ReaderTest.syntheticReceipt อ่านภาพสร้างในเครื่อง ตอนแรกเปิดโมเดลไม่พบเนื่องจาก Android แตก .gz ระหว่าง build แก้ชื่อที่โหลดแล้วทดสอบซ้ำผ่าน
- StorageTest.migrationAndRollback ตรวจฐานรุ่นเก่า การส่งซ้ำ ยกเลิกกลางทาง เขียนล้มเหลวและกู้คืน
- StorageTest.importTwiceRestoreAndReopen เปรียบเทียบทุกหมวดหลังนำเข้าซ้ำและส่งออกกลับเข้าฐานว่าง

## ข้อจำกัด

- รุ่นทดสอบใช้คำสั่งตามรูปแบบ รองรับการทำงานพื้นฐานออฟไลน์ ไม่มีบริการแชต AI วิเคราะห์อาหาร รีวิว ค้นเว็บ หรือ push ที่เชื่อมต่อจริง ไม่มีคีย์ในแอป
- OCR ไทยเป็นการทดลองกับอักษรจากภาพวาดจำลอง ตัวทดสอบตรวจว่าพบอักษรไทยและดึงเลข 123.45 ได้ ไม่วัดความแม่นยำของคำไทยหรือสลิปธนาคารจริง ไม่ได้ทดสอบกับ CPU ARM หรืออุปกรณ์ 16 KiB page size
- ทดสอบฐานด้วยข้อมูลสมมติ ขนาดสมุดรวมไม่เกินประมาณ 4 MiB เก็บสำเนาก่อนนำเข้าใน Room การเข้ารหัสรหัสผ่านใช้กับไฟล์ส่งออกเท่านั้น รายการในวันเดียวกันเลือกเก็บได้หนึ่งเวอร์ชัน เมื่อ ID เดียวขัดแย้งกันภายในไฟล์เดียวจะปฏิเสธไฟล์
- ยังต้องตรวจการใช้ตัวเลือกไฟล์ของผู้ให้บริการจริง การย้ายคนละเครื่อง พื้นที่ดิสก์เต็มจริง ระบบฆ่า process การรีบูตและเปลี่ยนเขตเวลาขณะตั้งเตือน สิทธิ์แจ้งเตือน Android 13+ เสียงไทย การใช้ TalkBack การย้อนกลับแบบคาดการณ์ และ WCAG ในทุกสถานะ
- ภาพแต่ละคู่มีรายละเอียดต่างกันบ้าง การพยักหน้าใช้ชิบิเมื่อบันทึก ยังไม่มีภาพเคลื่อนไหวทุกสีหน้าตามทุกคำสั่ง ไม่มีข้อมูลส่วนบุคคลจากต้นทางในโปรเจกต์
- เก็บแอปเดิมและไฟล์ต้นฉบับจนตรวจยอดครบ ห้ามใช้กุญแจ debug เพื่อเผยแพร่รุ่นจริง

## ประสิทธิภาพบน Emulator

ใช้รุ่น benchmark แยก applicationId เป็น app.beta.secretary.dev.bench สืบทอด release ปิด debuggable ไม่เปิด minify ลงลายเซ็นทดสอบ บันทึกเฉพาะเวลาและจำนวนเฟรมด้วย AndroidX JankStats ใช้ logcat กรองแท็ก BetaFrames ข้อมูลสมมติ 500 ข้อความ

```sh
adb install -r app/build/outputs/apk/benchmark/app-benchmark.apk
adb shell am start -W -n app.beta.secretary.dev.bench/app.beta.MainActivity
adb logcat -d -s BetaFrames:I
```

ทดสอบครั้งเดียวบน Android SDK built for x86_64 API 30, 720×1440, 320 dpi, 60.000004 Hz ไม่มี KVM การเปิดแบบ cold รายงาน TotalTime 7,795 ms จาก am start -W ค่า p95 ใช้ nearest rank จาก frameDurationUiNanos ในแต่ละช่วง จำนวนตัวอย่างน้อย ช่วงเปิดนับจากการเริ่มติดตามใน Activity รวมเฟรมของหน้าแรก แยกช่วงเตรียมประวัติออก

| กิจกรรม | จำนวนเฟรม | p95 ของ UI (ms) | เฟรมเกินงบ 16.67 ms |
|---|---:|---:|---:|
| เปิดแอป | 6 | 1188.13 | 6 |
| เปิดตารางและเลื่อนสัปดาห์ | 14 | 3181.29 | 14 |
| สลับลุค | 14 | 2297.60 | 11 |
| เปิดแชต | 5 | 1426.70 | 5 |
| เลื่อนประวัติ | 18 | 2748.44 | 16 |

รวม 52 จาก 57 เฟรมเกินงบในห้าช่วงที่วัด ยังไม่ผ่านเป้าบนสภาพแวดล้อมนี้ ตัวเลขเป็นเวลาเฟรมฝั่ง UI จาก TCG การทดสอบนี้ไม่ได้วัดอุปกรณ์จริงหรือจอ 90/120 Hz ยังต้องวัดซ้ำบนอุปกรณ์จริงด้วย Macrobenchmark และ Perfetto โดยใช้งบ 16.67, 11.11 และ 8.33 ms ตามลำดับ

## ลดการเคลื่อนไหว

ทดสอบซ้ำเฉพาะ offlineFlow บน Emulator แยก โดยตั้ง animator_duration_scale เป็น 0 ตรวจค่าแล้วจึงทดสอบ ผล OK (1 test) เวลา 67.284 วินาที เป็นการทดสอบซ้ำจากหกรายการข้างต้น คืนการตั้งค่าเดิมซึ่งไม่ได้ระบุค่าไว้

```sh
adb shell settings put global animator_duration_scale 0
adb shell settings get global animator_duration_scale
adb shell am instrument -w -e class app.beta.DeviceTest#offlineFlow app.beta.secretary.dev.test/androidx.test.runner.AndroidJUnitRunner
adb shell settings delete global animator_duration_scale
```
