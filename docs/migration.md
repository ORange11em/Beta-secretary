# ย้ายสมุด / Moving to Beta

## วิธีใช้งาน

1. เปิด Orange Fit ตัวเดิม ส่งออกไฟล์ orange-fit-backup-YYYY-MM-DD.json แล้วทำสำเนาไว้ในที่ปลอดภัย **อย่าลบแอปเดิมหรือไฟล์ต้นฉบับจนกว่าจะตรวจยอดครบ** JSON ธรรมดาอ่านได้โดยใครก็ตามที่มีไฟล์ อย่าใส่ไฟล์ส่วนตัวใน Git
2. ติดตั้ง APK ทดสอบ app.beta.secretary.dev คู่กับ app.orangefit.mobile เลือก “นำเข้าจาก Orange Fit” หรือไปที่เฟือง → สำรองและย้ายข้อมูล แอปอ่านเฉพาะไฟล์ที่คุณเลือกผ่าน Android เท่านั้น
3. ไฟล์เดิมไม่มีรูปเทียบ ชุดจาก IndexedDB ประวัติแชตเต็ม รีวิวรายสัปดาห์ หรือค่าตั้งอื่นที่เก็บคนละที่ coachLog เป็นประวัติคำสั่ง ไม่ใช่ข้อความทั้งหมด เบต้าอ่านพื้นที่แอปอื่นเองไม่ได้ รูปย่อและคำสั่งของเบต้ารุ่นใหม่ต้องเปิดแยกทีละหมวด
4. ใช้รหัสผ่านเฉพาะไฟล์ที่เข้ารหัส เลือกไฟล์ ตรวจช่วงวัน จำนวนแต่ละหมวด รายรับรายจ่าย ซ้ำ และขัดแย้ง หากอ่านไม่ได้ให้ตรวจรุ่น ขนาด ชนิดข้อมูลและรหัสผ่าน ห้ามแก้ไฟล์ต้นฉบับ
5. เลือกรวมโดยเก็บของเดิม หรือใช้ค่าจากไฟล์เมื่อคีย์ชนกัน เลือกข้อยกเว้นราย ID หรือวันที่ด้วยปุ่ม “ในเครื่อง” และ “จากไฟล์” เลือก “ตามกลุ่ม” เพื่อกลับมาใช้นโยบายรวม วันเดียวกันถือเป็นหนึ่งรายการทั้งวัน การแทนที่ทั้งหมวดจะลบค่าก่อนหน้าที่ไม่มีในหมวดที่ส่งมา รวมกรณีส่งอาร์เรย์เปล่า หากไม่มี financeEntries ไม่เปลี่ยนการเงิน กดยืนยันหลังตรวจ
6. ตรวจวันสำคัญ น้ำ ก้าว อาหาร การฝึก สัดส่วน การนอน นัด ปลุก ประวัติ และเงินเทียบกับต้นฉบับ เลือกช่วง “ทั้งหมด” บนหน้าการเงิน ตรวจสิทธิ์การเตือนในวางแผน การย้อนกลับใช้ได้กับการแก้ไขล่าสุดเท่านั้น มีจุดกู้คืนก่อนนำเข้าครั้งล่าสุดในเมนูสำรอง
7. เพื่อย้ายเครื่อง เลือกหมวดเพิ่มเติมและตั้งรหัสผ่านยาวที่ไม่ซ้ำ (อย่างน้อย 10 ตัว) ก่อนส่งออก .beta จดรหัสไว้แยกต่างหาก ไม่มีระบบกู้รหัส หรือเว้นว่างเพื่อส่งออก .json ตรวจผลอ่านกลับ ทดสอบนำเข้าเครื่องเปล่าแล้วตรวจซ้ำ

## English

1. In the original Orange Fit app export a dated JSON backup. Keep the original app and a separate safe copy until every category and total has been verified. Plain JSON is readable by anyone with the file.
2. Install the development APK alongside Orange Fit. Choose import on first launch or open Settings → Backup. Select the document with Android's picker. Legacy JSON excludes IndexedDB photos and wardrobe, complete chats, separate weekly reviews and other local preferences. The command ledger is historical only.
3. Enter a password only for an encrypted file. Separately opt in to Beta thumbnails and command history when desired. Check the date range, counts, totals, duplicates and conflicting keys. Use merge by default. Choose whether to keep existing or incoming records by default. Override individual IDs or dates using ในเครื่อง (local), จากไฟล์ (incoming) or ตามกลุ่ม (default). A day is one record. Explicit replacement clears only categories present in the file, including empty collections.
4. Confirm and verify water, workouts, sleep, schedule and financial totals against the original. Select all dates for finance. Check reminder permissions. To recover, use Undo before another edit, or restore the latest pre-import snapshot in Backup.
5. Export to a new document. Choose a unique password of at least ten characters for encrypted .beta or leave blank for plain JSON. Keep the password separately. Verify the read-back result and import into an empty installation before retiring the original.

## สัญญาข้อมูล / Field mapping

| JSON path | ชนิด หน่วย และกติกา / Type and rules |
|---|---|
| version | 1 ทั้งไฟล์แบบแบนเก่าและ data รุ่นใหม่ แยกจาก appVersion |
| days.DATE | map คีย์ Gregorian local YYYY-MM-DD ยืนยันวันจริง ใช้วันที่เป็นคีย์ทั้งวัน ไม่มีการบวกซ้ำ |
| waterMl, steps, preWorkoutWater, postureDesk, postureSleep | integer ml, integer steps, boolean flags ภายในวัน คง 0, null, ค่าว่างและการไม่มีฟิลด์ตามชนิด |
| sleep.bedTime, wakeTime, durationMins, quality, bedStartedAt, alarmLogs | เวลาในเครื่อง นาที ข้อความ epoch ms หรือ null รายการปลุกใน sleep ข้ามคืนผูกวันเริ่ม |
| symptoms.*, healthNotes.*, mood, glowUp.* | object รายละเอียดเดิม ข้อความอารมณ์และค่าเช็กตาม ID |
| workout.checks.*, cardioRounds, overrideProgramId | map ตาม ID เดิม รอบเป็นจำนวนเต็ม รหัสโปรแกรมไม่ตีความใหม่ |
| nutrition.noodle, lunchStyle, lunchAddons, sodiumSaver, dinnerSet, sodiumBloated, recovery | ค่าเลือกเดิม nullable และแฟล็กซ้อน คงข้อมูลดิบแม้หน้าจอไม่ได้แสดงครบ |
| nutrition.extraKcal, extraProtein, extraItems[], scannedMeals[] | kcal, g, จำนวนหน่วย qty, โปรตีน g, โซเดียม mg และข้อมูลซ้อนอื่น ไม่รวมซ้ำ |
| coachLog.messages, coachLog.entries | ประวัติแยกตาม ID ไม่คำนวณทับยอดวัน |
| bottleMl, weeklyNotes, activeSleepSession | ml หรือ null ข้อความ และ object หรือ null มี startedAt epoch ms, dateKey, bedTime |
| bodyLogs[] | id, date, label, weightKg, waistMinCm, waistNavelCm, hipCm เก็บ null ได้ แยก seed-* จากค่าที่วัด |
| appointments[] | id, title, category, date, startTime, endTime, remindBeforeMins, note เวลาเลิกว่างใช้ 30 นาทีเฉพาะการแสดง/ตรวจชน ไม่เปลี่ยนไฟล์ |
| alarms[] | id, time, label, enabled, days 0 อาทิตย์ถึง 6 เสาร์ [] ครั้งเดียว, snoozeMins, soundId, customVoiceText |
| financeEntries[] | id, type income/expense, amount สตางค์ Long บวก ≤ 9007199254740991 ตามตัวส่งออกเดิม, category, date, time HH:mm หรือ HH:mm:ss, note, sender, recipient, reference, createdAt epoch ms |
| betaPhotos[], betaMessages[] | opt-in แยกหมวด รูปย่อ JPEG base64 และประวัติคำสั่งที่เลือกบันทึกในเบต้า |
| ค่าเพิ่มเติม | เก็บ JSON ซ้อนที่ปลอดภัยตามเดิม ฟิลด์ที่เข้าข่ายข้อมูลรับรองถูกปฏิเสธทั้งไฟล์ ห้ามใส่ความลับในบันทึกข้อความ |

ทุกอาร์เรย์ระดับบนที่รู้จักเทียบด้วย ID เนื้อหาเท่ากันรวมเป็นหนึ่ง หาก ID ซ้ำแต่ค่าต่างกันในไฟล์เดียว ปฏิเสธทั้งไฟล์เพื่อให้แก้สำเนา ค่าสเกลาร์และข้อมูลที่ไม่รู้จักเทียบที่คีย์ระดับบน ข้อมูลเข้าไม่เกิน 4 MiB ซ้อน 40 ชั้น สมุดในฐานต้องเหลือ 4 KiB สำหรับห่อข้อมูล

Room v2 เก็บ UTF-8 เป็นส่วนย่อย 128 KiB เพื่อเลี่ยง CursorWindow จำกัดขนาด สแนปช็อตก่อนนำเข้า สำเนาย้อนกลับ สมุดจริง และ operationId ใช้ธุรกรรมเดียว ไม่มีไฟล์รูปภายนอกที่ต้อง commit เพิ่ม DataStore เก็บการตั้งค่าเครื่องและร่างซึ่งไม่ใช่ส่วนสำรอง จัดเวลาแจ้งเตือนแยกหลัง commit

See backup.schema.json. The encrypted binary holds the same UTF-8 envelope. It starts with ASCII BETA1, 16 random salt bytes and 12 random nonce bytes. PBKDF2-HMAC-SHA256 with 600000 iterations derives 256 bits. AES-GCM authenticates this 33-byte header as AAD and appends the 128-bit tag to ciphertext. Uses platform JCA without a device keystore dependency. Interoperability across Android vendors has not been verified.


## ส่วนเพิ่มของ 0.2 / 0.2 extensions

ยังใช้ schemaVersion 1 และ Room 2 ฟิลด์เสริมอยู่ในสมุดเดิม รุ่นนี้ไม่เขียนทับข้อมูลที่ขาดในไฟล์เมื่อใช้ Merge แต่ละวันเป็นหน่วยเดียว ตรวจตัวอย่างก่อนยอมให้ข้อมูลจากไฟล์แทนวันที่ชนกัน เมื่อเลือกแทนที่ทั้งหมวด ตัวเลือกเฉพาะรายการจะไม่มีผล

Optional day.workout fields circuitStartedAt and restUntil are Unix milliseconds, circuitElapsed is accumulated active time in milliseconds and circuitTarget is the number of rounds. A start value of zero means paused. Verify timestamps after moving to another device. Photos and recorded commands are opt-in. Theme, quick-save preferences, name, goal, server preferences and transient drafts are local to this installation. Keep the 0.1 app data until verification is complete. If Android rejects an update because of a different signing certificate, do not uninstall before exporting a verified copy.

## อัปเดต 0.3 และการเปลี่ยนเครื่อง / Upgrade and pairing

รุ่น 0.3-dev คง package, Room 2 และ schemaVersion 1 เหมือน 0.2-dev สำรองก่อนติดตั้งทับ ตรวจยอดจริงหลังอัปเดต หาก Android ปฏิเสธลายเซ็นให้เก็บแอปเดิมไว้ ห้ามลบเพื่อแก้ปัญหาก่อนตรวจไฟล์สำรอง เมื่อย้ายเครื่องให้ยกเลิกการจับคู่บนเครื่องเดิม ตรวจการเพิกถอนที่เซิร์ฟเวอร์เมื่อออฟไลน์ แล้วจับคู่เครื่องใหม่ด้วยรหัสใหม่ เลือกบริการและอนุญาตแจ้งเตือนอีกครั้ง

Device credentials, the server address, permissions and the local Push inbox stay outside the portable book. A backup password works independently of the key that protects the device token. Keep the original application and source file until each category has been verified. When changing devices, revoke the old pairing and issue a new one-time code.
