Private Bus Ticket Booking App (100 Seats) - Android Studio Setup

1. Android Studio open karein -> "Open" par click karein aur is folder (`PrivateBusTicketApp`) ko select karein.
   (Ya ek naya "Empty Activity (Compose)" project banakar `MainActivity.kt` aur `AndroidManifest.xml` ko replace kar dein.)
2. Gradle sync hone dein.
3. Apna phone USB se connect karein (ya Emulator chalayein) aur "Run" button dabayein, ya Build -> Build Bundle(s) / APK(s) -> Build APK(s) se APK banayein.

Note: Is app mein data phone ke andar (SharedPreferences) save hota hai. Agar aapko alag-alag phones par live sync chahiye (taaki multiple log apne phone se book karein aur sabko ek saath dikhe), toh ismein Firebase Firestore connect karna hoga.
