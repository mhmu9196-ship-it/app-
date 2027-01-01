# צדקה — מעקב תרומות חודשי

אפליקציית Android פשוטה בעברית למעקב אחר סכום הצדקה שניתן במהלך החודש.

## תכונות
- הוספת סכום והפחתת סכום מהיתרה החודשית.
- שמירה מקומית במכשיר.
- מעבר אוטומטי לחודש חדש עם סכום התחלתי 0.
- שינוי ידני של הסכום ואיפוס באישור.
- ממשק RTL מותאם למסכים קטנים.

## בנייה
אפשר לבנות APK Debug באמצעות Android Gradle Plugin ו-Gradle 8.10.2:

```bash
gradle assembleDebug
```

קובץ ה-APK יופיע ב-`app/build/outputs/apk/debug/app-debug.apk`.


## Continuous integration

כל push לענף `main` מפעיל בנייה אוטומטית של APK Debug. קובץ ההתקנה נשמר כ-Artifact בשם `tzedaka-debug-apk` למשך 30 יום.
