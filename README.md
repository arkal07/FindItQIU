# FindIt QIU: Campus Lost & Found

An Android app for Qaiwan International University students to report and find lost items on campus.
ICT602 Mobile Technology and Development, group project.

## Student
| Name | Student ID |
|---|---|
| Arkal Akram Ahmed | QIU23-0337 |

## Mobile features
| Feature | Where it is used |
|---|---|
| Camera | Take a photo of the lost or found item (Report item screen) |
| GPS | Save the exact location where the item was lost or found |
| OpenStreetMap (osmdroid, 3rd party library) | Map tab shows every item as a red (lost) or green (found) marker, plus your own GPS position |
| Navigation | "Navigate to this place" opens walking directions in Google Maps |
| QR code scanner | Every item has its own QR tag; scanning it opens the item |
| Local push notifications | Heads-up alert when another student posts a new item |
| Accelerometer sensor | Shake the phone on Home to refresh the list |

## Basic features
- Sign up, log in, log out and password reset (Firebase Authentication)
- Online database with full CRUD (Cloud Firestore): create, read, update, delete items
- Search and filter (All / Lost / Found / My posts)
- Splash screen, custom launcher icon, bottom navigation, toasts, dialogs and permission requests

## Tech
Kotlin, XML layouts with View Binding, Android Studio, Firebase Auth, Cloud Firestore,
osmdroid (OpenStreetMap), Fused Location Provider, Google Code Scanner (ML Kit), ZXing (QR generation).
minSdk 26, targetSdk 34.

## Setup
1. Open the folder in Android Studio.
2. Put your Firebase `google-services.json` in the `app/` folder.
3. No map key is needed (the map uses OpenStreetMap).
4. Paste `firestore.rules` into Firebase Console > Firestore > Rules.
5. Run on a real Android phone.
