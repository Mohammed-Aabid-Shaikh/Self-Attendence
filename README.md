# SelfAttendance

A comprehensive Android application for tracking and managing student attendance across multiple subjects with real-time Firebase integration.

## Features

### 📱 Core Functionality
- **User Authentication**: Secure login, registration, and password recovery using Firebase Authentication
- **Subject Management**: Add, edit, and organize multiple subjects
- **Attendance Tracking**: Mark attendance with multiple statuses (Present, Absent, Half Day, Overtime)
- **Calendar View**: Visual calendar interface for viewing and managing attendance records
- **Attendance Percentage**: Real-time calculation and display of attendance percentage per subject

### 📊 Additional Features
- **Quick Attendance**: Fast one-click attendance marking for current date
- **Search Attendance**: Find and filter attendance records by date or subject
- **Attendance Reports**: Generate detailed attendance reports
- **Backup & Restore**: Cloud-based backup and recovery of attendance data
- **User Profile**: Manage user information and profile settings
- **Feedback System**: Send feedback and suggestions directly through the app
- **Privacy Policy**: In-app privacy policy viewer
- **Settings**: Customize app behavior and preferences

## Technology Stack

### Backend
- **Firebase Authentication**: User account management and security
- **Firebase Realtime Database**: Real-time attendance data synchronization
- **Firebase Firestore**: Structured data management
- **Firebase Functions**: Serverless backend operations
- **Firebase Cloud Storage**: File backup and storage

### Frontend
- **Kotlin**: Modern Android development language
- **AndroidX**: Latest Android support libraries
- **Material Design**: Modern UI/UX components
- **Navigation Architecture**: Fragment-based navigation
- **RecyclerView**: Efficient list and calendar rendering

## Project Structure

```
SelfAttendance/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/aabid/selfattendance/
│   │   │   │   ├── MainActivity.kt              # Main app entry point
│   │   │   │   ├── QuickAttendanceActivity.kt   # Quick attendance marking
│   │   │   │   ├── SubjectDetailActivity.kt     # Subject calendar view
│   │   │   │   ├── ReportsActivity.kt           # Attendance reports
│   │   │   │   ├── SearchAttendanceActivity.kt  # Attendance search
│   │   │   │   ├── BackupRestoreActivity.kt     # Data backup/restore
│   │   │   │   ├── SettingActivity.kt           # App settings
│   │   │   │   ├── LoginActivity.kt             # User login
│   │   │   │   ├── RegisterActivity.kt          # User registration
│   │   │   │   ├── ForgotPasswordActivity.kt    # Password recovery
│   │   │   │   ├── ProfileActivity.kt           # User profile
│   │   │   │   ├── EditProfileActivity.kt       # Edit profile
│   │   │   │   ├── PrivacyPolicyActivity.kt     # Privacy policy
│   │   │   │   ├── HelpSupportActivity.kt       # Help & support
│   │   │   │   ├── AttendanceAdapter.kt         # Attendance list adapter
│   │   │   │   └── adapter/
│   │   │   │       └── CalendarAdapter.kt       # Calendar grid adapter
│   │   │   ├── res/
│   │   │   │   ├── drawable/                    # UI assets
│   │   │   │   ├── layout/                      # XML layouts
│   │   │   │   └── values/                      # Strings, colors, styles
│   │   │   └── AndroidManifest.xml
│   │   ├── test/                                # Unit tests
│   │   └── androidTest/                         # Instrumentation tests
│   ├── build.gradle.kts                         # App-level build config
│   └── google-services.json                     # Firebase configuration
├── gradle/                                      # Gradle wrapper
└── build.gradle.kts                             # Project-level build config
```

## Getting Started

### Prerequisites
- Android Studio (Latest version recommended)
- Android SDK 24 or higher
- Firebase project set up
- Java Development Kit (JDK) 11 or higher

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/SelfAttendance.git
   cd SelfAttendance
   ```

2. **Open in Android Studio**
   - File → Open → Select the project folder
   - Android Studio will sync Gradle dependencies automatically

3. **Configure Firebase**
   - Create a Firebase project at [Firebase Console](https://console.firebase.google.com)
   - Download `google-services.json` from Firebase project settings
   - Place it in the `app/` folder
   - Enable these Firebase services:
     - Authentication (Email/Password)
     - Realtime Database
     - Firestore Database
     - Cloud Storage

4. **Run the app**
   - Connect an Android device or start an emulator
   - Click "Run" button or press `Shift + F10`

## Attendance Status Types

| Status | Symbol | Color | Description |
|--------|--------|-------|-------------|
| Present | ✓ | Green | Student present for the entire day |
| Absent | ✗ | Red | Student absent for the day |
| Half Day | ◐ | Orange | Student present for part of the day |
| OT | ⊕ | Blue | Overtime hours worked |

## Database Structure

### Firebase Realtime Database
```
users/
├── {userId}/
│   ├── profile/
│   │   ├── name
│   │   ├── email
│   │   └── profile_picture_url
│   ├── subjects/
│   │   └── {subjectId}/
│   │       ├── subjectName
│   │       ├── percentage
│   │       └── attendance/
│   │           └── {year}/
│   │               └── {month}/
│   │                   └── {day}: "present"/"absent"/"half_day"
│   ├── feedback/
│   │   └── {feedbackId}/
│   │       ├── userId
│   │       ├── feedback
│   │       └── createdAt
│   └── settings/
│       └── preferences
```

## Building & Deployment

### Debug Build
```bash
./gradlew build
```

### Release Build
```bash
./gradlew assembleRelease
```

### Run Tests
```bash
./gradlew test
./gradlew connectedAndroidTest
```

## API Endpoints (Firebase Functions)

The app communicates with Firebase Functions for backend operations. Key operations include:
- User authentication and authorization
- Attendance calculations
- Report generation
- Backup scheduling
- Email notifications

## Permissions

The app requests the following Android permissions:
- `WRITE_EXTERNAL_STORAGE`: For backup and restore functionality (SDK 28 and below)
- `INTERNET`: For Firebase connectivity
- `ACCESS_NETWORK_STATE`: For network status detection

## Contributing

We welcome contributions! Please follow these guidelines:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## Code Style

- Use Kotlin idioms and best practices
- Follow [Google's Kotlin style guide](https://developer.android.com/kotlin/style-guide)
- Use meaningful variable and function names
- Add comments for complex logic

## Known Issues & Limitations

- Offline mode is limited; most features require internet connectivity
- Calendar view limited to viewing one month at a time
- Bulk attendance import/export features coming soon

## Roadmap

- [ ] Offline attendance marking with sync
- [ ] Attendance export to PDF/Excel
- [ ] Push notifications for attendance reminders
- [ ] Dark mode support
- [ ] Multi-language support
- [ ] Attendance predictions using ML
- [ ] Biometric attendance marking

## Privacy & Security

- User data is securely stored in Firebase
- Authentication tokens are managed by Firebase Auth
- All sensitive data is encrypted in transit using HTTPS
- See [Privacy Policy](app/src/main/java/com/aabid/selfattendance/PrivacyPolicyActivity.kt) for details

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Support

For help and support:
- 📧 Email: support@selfattendance.com
- 🐛 Report bugs via GitHub Issues
- 💬 Use the in-app feedback system

## Acknowledgments

- Firebase for backend services
- Material Design for UI components
- Android Community for resources and best practices

---

**Version**: 1.0.0  
**Last Updated**: June 2026  
**Developer**: Aabid  

For more information and updates, visit the [GitHub repository](https://github.com/yourusername/SelfAttendance).
