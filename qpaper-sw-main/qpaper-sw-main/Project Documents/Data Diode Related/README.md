# FileSync Data Diode Solution

A secure, unidirectional file synchronization system that transfers files across a **Data Diode** using UDP streaming. The solution ensures one-way data flow — files move from the sender (secure side) to the receiver (open side) with no possibility of reverse communication.

---

## Architecture Overview

```
┌──────────────┐       ┌──────────────┐       ┌──────────────┐
│  DD Sender   │──UDP──▶│  Data Diode  │──UDP──▶│  DD Receiver │
│  (TX Side)   │       │ (Enforces    │       │  (RX Side)   │
│              │       │  one-way)    │       │              │
│ D:\DD_FS_TX  │       │              │       │ D:\DD_FILE-  │
│              │       │              │       │   SYNC_RX    │
└──────────────┘       └──────────────┘       └──────────────┘
```

---

## Part 1 — Data Diode Setup

### 1.1 DD Sender (TX Side)

The Sender watches a configured folder for new files and transmits them through the Data Diode as a unidirectional UDP stream.

**Location:** `D:\DD_FS_TX`

**How it works:**

- The sender process monitors the configured folder path for newly added files/folders.
- When new data is detected, it sends items one-by-one through the Data Diode to the receiver.
- **Important:** The sender process must be running for file detection to work. Files added while the process is stopped will **not** be detected automatically.

**Configuration (`config` file in the sender directory):**

| Property             | Description                                                                                                                                                                          |
| -------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `DirPath`            | Path of the folder to monitor. Any file copied into this folder will be transmitted through the Data Diode.                                                                          |
| `isDeployedFirstTime`| Set to `YES` if this is a fresh deployment and the folder already contains files that need to be sent. The process will force-detect and transmit all existing files, then automatically reset this value to `NO` once complete. |

**Starting the Sender:**

```bash
cd D:\DD_FS_TX
java -jar .\Folder_Sync_Server.jar
```

---

### 1.2 Data Diode

The Data Diode is a hardware/network device that sits between the sender and receiver. It physically enforces **unidirectional data flow**, making it impossible for any data to travel back from the receiver to the sender.

---

### 1.3 DD Receiver (RX Side)

The Receiver listens for incoming UDP streams, creates intermediate files for processing, and reconstructs the original files from the received data.

**Location:** `D:\DD_FILESYNC_RX`

**Configuration (`config` file in the receiver directory):**

| Property  | Description                                      |
| --------- | ------------------------------------------------ |
| `DirPath` | Path where received files will be downloaded to.  |

**Starting the Receiver:**

```bash
cd D:\DD_FILESYNC_RX
java -jar .\Folder_Sync_Receiver.jar
```

---

## Part 2 — Application Setup

The application service (`question-paper-contest`) needs to know where files are stored so it can pick them up for export. This is configured via the `EXAM_EXPORT_STORAGE_PATH` variable.

### 2.1 Local Development (IntelliJ)

Open the `application.properties` file of the **qpaper-contest-service** and set:

```properties
exam.export.storage.path=D:\\DD_FS_TX
```

> Replace `D:\\DD_FS_TX` with the actual sender folder path configured in the DD Sender's `DirPath`.

### 2.2 Production (Docker / Docker Compose)

In your `docker-compose.yml`, set the environment variable under the `qpaper-contest-service`:

```yaml
services:
  qpaper-contest-service:
    environment:
      - EXAM_EXPORT_STORAGE_PATH=/data/exports
```

> The path here should map to the same directory the DD Sender is monitoring (via a volume mount or shared path).

---

## Quick Start Checklist

1. **Configure the DD Sender** — set `DirPath` in the sender config to the folder you want to monitor (e.g., `D:\DD_FS_TX`).
2. **Configure the DD Receiver** — set `DirPath` in the receiver config to the download destination.
3. **Set the application path** — update `exam.export.storage.path` (local) or `EXAM_EXPORT_STORAGE_PATH` (production) to point to the **same folder** the DD Sender is watching.
4. **Start the Receiver** — run `java -jar .\Folder_Sync_Receiver.jar` on the RX side.
5. **Start the Sender** — run `java -jar .\Folder_Sync_Server.jar` on the TX side.
6. **First-time deployment?** — set `isDeployedFirstTime=YES` in the sender config if the folder already has files to transmit.

---

## Troubleshooting

| Issue                                  | Cause & Fix                                                                                             |
| -------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| Files not being detected by sender     | The sender process is not running. Start it with `java -jar .\Folder_Sync_Server.jar`.                  |
| Pre-existing files not sent            | `isDeployedFirstTime` is set to `NO`. Change it to `YES` and restart the sender.                        |
| Files not appearing on receiver side   | Check that the receiver process is running and that the `DirPath` in receiver config is correct.         |
| Application cannot find exported files | Verify that `exam.export.storage.path` / `EXAM_EXPORT_STORAGE_PATH` matches the DD Sender's `DirPath`.  |
