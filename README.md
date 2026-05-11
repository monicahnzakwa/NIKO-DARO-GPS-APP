# AttendSafe — Android Studio Project
## GPS Attendance System · JKUAT COPAS

---

## 📁 Project Structure

```
AttendSafe/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/jkuat/attendsafe/
│   │   ├── AttendSafeApp.kt              ← Application class (DI root)
│   │   ├── data/
│   │   │   ├── model/Models.kt           ← User, ClassUnit, GeofenceConfig, AttendanceRecord
│   │   │   ├── local/Database.kt         ← Room DB + DAOs
│   │   │   └── sync/FirestoreSyncManager.kt ← Real-time Firestore sync
│   │   ├── service/
│   │   │   ├── GpsManager.kt            ← GPS + geofence logic + manual override
│   │   │   └── SyncWorker.kt            ← WorkManager background sync + FCM
│   │   └── ui/
│   │       ├── login/                   ← LoginFragment, RegisterFragment
│   │       ├── student/
│   │       │   ├── StudentAttendanceFragment.kt ← Live GPS + sign attendance
│   │       │   └── StudentViewModel.kt
│   │       ├── lecturer/
│   │       │   ├── SetGeofenceFragment.kt ← Map pin / GPS / manual coord input
│   │       │   └── LecturerViewModel.kt
│   │       └── admin/
│   │           └── AdminViewModel.kt    ← User approval, class mgmt, reports
│   └── res/
│       ├── layout/fragment_set_geofence.xml
│       ├── navigation/nav_graph.xml
│       └── values/{colors,strings,themes}.xml
├── build.gradle
└── settings.gradle
```

---

## 🚀 Setup in Android Studio

### Step 1 — Open Project
1. Open Android Studio (Hedgehog 2023.1+ recommended)
2. **File → Open** → select the `AttendSafe/` folder
3. Wait for Gradle sync to complete

### Step 2 — Firebase Setup
1. Go to [console.firebase.google.com](https://console.firebase.google.com)
2. Create project → **Add Android app**
3. Package name: `com.jkuat.attendsafe`
4. Download `google-services.json` → paste into `app/` folder
5. Enable in Firebase Console:
   - **Authentication** → Email/Password
   - **Firestore Database** → Start in test mode
   - **Cloud Messaging** (for push notifications)

### Step 3 — Google Maps API Key
1. Go to [Google Cloud Console](https://console.cloud.google.com)
2. Enable **Maps SDK for Android**
3. Create an API key → restrict to your package
4. In `res/values/strings.xml` replace:
   ```xml
   <string name="google_maps_key">YOUR_GOOGLE_MAPS_API_KEY_HERE</string>
   ```

### Step 4 — Firestore Security Rules
Paste into Firebase Console → Firestore → Rules:
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users can read their own profile
    match /users/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth.uid == userId
                   || get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role in ['ADMIN','LECTURER'];
    }
    // Classes readable by all auth users; writable by lecturers/admins
    match /classes/{classId} {
      allow read: if request.auth != null;
      allow write: if get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role in ['ADMIN','LECTURER'];
    }
    // Geofences — lecturers write, students read
    match /geofences/{classId} {
      allow read: if request.auth != null;
      allow write: if get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role in ['ADMIN','LECTURER'];
    }
    // Attendance — students write own, lecturers/admins read all
    match /attendance/{recordId} {
      allow create: if request.auth.uid == request.resource.data.studentId;
      allow read: if get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role in ['ADMIN','LECTURER']
                  || request.auth.uid == resource.data.studentId;
    }
  }
}
```

### Step 5 — Create Admin Account
Run the app → Register → set role to **Lecturer** → approve in Firebase Console:
```
Firestore → users → [your user doc] → set approved: true, role: "ADMIN"
```

---

## 📡 GPS & Geofence System

### How Lecturer Sets Location (3 methods):

| Method | How | When to use |
|--------|-----|-------------|
| **Live GPS** | Tap "Use My GPS" | Lecturer is physically at the venue |
| **Map Pin** | Tap/long-press on map | Lecturer knows the location on map |
| **Manual Coords** | Type lat/lng | Exact coordinates known in advance |

### Real-time Sync Flow:
```
Lecturer sets geofence
        ↓
FirestoreSyncManager.pushGeofenceUpdate()
        ↓
Firestore geofences/{classId} updated
        ↓
Student snapshot listener fires (< 1 second)
        ↓
GpsManager.updateGeofenceConfig() called
        ↓
GeofenceState updates instantly on student screen
```

### Offline Support:
- Attendance saved locally (Room DB) with `synced = false`
- WorkManager runs every 15 min to upload pending records
- One-shot sync triggered immediately after signing

---

## 🔄 Lecturer ↔ Student Sync

| Event | Firestore Collection | Student Effect |
|-------|---------------------|----------------|
| Session opened | `classes/{id}` active=true | Sign button enables |
| Session closed | `classes/{id}` active=false | Sign button disables |
| Geofence moved | `geofences/{classId}` | Distance recalculates live |
| Radius changed | `geofences/{classId}` | Geofence circle updates |

---

## 🏗️ Adding New Screens

1. Create Fragment in appropriate `ui/` subpackage
2. Add to `nav_graph.xml`
3. Add action from calling screen
4. Navigate with: `findNavController().navigate(R.id.action_...)`

---

## 🔑 Default Admin Credentials
```
Email:    dev@attendsafe.io
Password: dev2024!
Role:     ADMIN (developer)
```
> Change these before production deployment!

---

## 📦 Key Dependencies

| Library | Purpose |
|---------|---------|
| Room 2.6 | Local SQLite database |
| Firebase Firestore | Real-time cloud sync |
| Firebase Auth | User authentication |
| Play Services Location | GPS + fused location |
| Google Maps SDK | Map display for geofence |
| WorkManager | Background attendance sync |
| Navigation Component | Fragment navigation |
| Kotlin Coroutines | Async operations |
| StateFlow / LiveData | Reactive UI updates |

---

## ⚙️ ProGuard (Release Build)
The `minifyEnabled false` is set for development. Before release:
1. Set `minifyEnabled true`  
2. Add Firebase proguard rules (auto-included via plugin)
3. Test thoroughly on a physical device with real GPS
