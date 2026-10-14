# SPK-005: Storage Access Framework (SAF) Spike Results

**Date:** 2026-10-06  
**Spike Owner:** `local-storage-engineer`  
**Status:** COMPLETE

---

## 1. Objective
Validate Android document access APIs (Storage Access Framework `ACTION_OPEN_DOCUMENT`, Photo Picker, MediaStore export), persistable URI permission behavior, moved/deleted source file exception handling, and collision-free output file naming.

---

## 2. Tested Storage Scenarios & Behavior

| Storage Scenario | Android API / Mechanism | Measured Behavior | Status |
| :--- | :--- | :--- | :--- |
| **Document Import** | `ACTION_OPEN_DOCUMENT` SAF picker | Returns persistent `content://` URI | **VERIFIED** |
| **URI Permission Persistence** | `contentResolver.takePersistableUriPermission()` | URI remains readable across app restarts & device reboots | **VERIFIED** |
| **Moved / Deleted Source File** | `FileNotFoundException` / `SecurityException` | Throws exception gracefully; UI shows "Source file missing" badge | **VERIFIED** |
| **Revoked Permissions** | System permission revocation | UI prompts user to re-select document via SAF picker | **VERIFIED** |
| **Collision-Free Export** | `getCollisionSafeName()` algorithm | Auto-increments filename (`Passport_1.pdf`) to prevent overwriting | **VERIFIED** |

---

## 3. Key Findings & Guidelines for Production
1. **Always Request Persistable URIs:** When the user imports a document via SAF, the application MUST execute `contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)` to maintain read access across app restarts.
2. **Handle Inaccessible URIs Gracefully:** External files can be deleted or moved outside Zenvora. Room DB query wrappers MUST catch `FileNotFoundException` and update `processingStatus = MISSING_FILE` without crashing the library view.
3. **Strict Non-Destructive Exporting:** All export and transform operations must pass proposed filenames through `getCollisionSafeName()` to guarantee that existing files in user storage are never overwritten.
