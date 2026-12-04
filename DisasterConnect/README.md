# DisasterConnect

**Resilient Emergency Request and Relief Coordination Platform**
Team NovaTech | INNOVATHON 2026 | Faculty of Engineering and Technology, Agra

DisasterConnect is a web platform that connects affected citizens, volunteers, NGOs and administrators during disasters. It collects, verifies, prioritises and coordinates requests for food, drinking water, medicine, shelter and rescue. Its key feature is an **offline-first request workflow**: volunteers keep recording requests when the internet is down, and the requests sync to the central system when connectivity returns.

Live demo: *(add your link here after deployment)*

## The problem
During floods, cyclones and earthquakes, internet and mobile networks often fail exactly when people need help most. Online-only systems then stop accepting requests, information gets scattered, and relief teams cannot tell which request to handle first.

## Features
- **Citizen:** submit a request (Food, Water, Medicine, Shelter, Rescue) without an account.
- **Volunteer:** log in once, then keep recording requests offline.
- **Admin:** verify requests, set priority, assign them to NGOs, delete test or resolved entries.
- **NGO / relief team:** see only assigned requests and mark them Resolved.
- **Offline-first PWA:** the app opens without internet, unsent requests are stored on the device and sync automatically.
- **No duplicates:** every request has a unique client ID, so the same request is never saved twice.

Request life cycle: `PENDING` -> `VERIFIED` -> `ASSIGNED` -> `RESOLVED`

## How offline mode works
1. A **Service Worker** caches the app files, so the site opens with no internet.
2. A request submitted offline is saved in **IndexedDB** on the device as a pending record.
3. When the server is reachable again (checked on reconnect and every 15 seconds), pending requests are sent through the REST API.
4. The server ignores any request whose client ID it already has, then the record is removed from the device.

## Tech stack
| Layer | Technology |
|---|---|
| Frontend | HTML, CSS, JavaScript (PWA) |
| Offline support | Service Worker, IndexedDB |
| Backend | Java 17, Spring Boot, REST API |
| Database | MySQL |
| Hosting (frontend) | Firebase Hosting |

## Project structure
```
frontend/   website and PWA (served by Firebase Hosting)
backend/    Spring Boot API (Api.java has all endpoints)
firebase.json
```

## Run on your computer
1. Install Java 17, Maven and MySQL, and start MySQL.
2. In `backend/src/main/resources/` create a file named `application-local.properties` (it is ignored by Git, so your password stays private):
   ```
   server.port=8080
   spring.datasource.url=jdbc:mysql://localhost:3306/disasterconnect?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false
   spring.datasource.username=root
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   ```
   (`application-local.properties.example` shows the same format.)
3. Run `App.java` from your IDE, or run `mvn spring-boot:run` inside `backend`. Tables are created automatically.
4. Open `frontend/index.html` with a local server (the IDE's built-in browser preview, VS Code Live Server, or `npx serve frontend`). The address must start with `localhost`.
5. If you changed the port, put the same port in `frontend/config.js`.

**Local demo logins:** `admin / admin123`, `volunteer / volunteer123`, `ngo / ngo123`.

## Deploying
- **Frontend:** `firebase deploy` serves the `frontend` folder. Put your backend's https address in `frontend/config.js` first.
- **Backend:** build with the included `backend/Dockerfile` on any Docker-friendly host and set these environment variables:

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USER`, `DB_PASS` | MySQL connection details |
| `CORS_ORIGIN` | your website address, for example `https://your-app.web.app` |
| `ADMIN_PASS`, `VOLUNTEER_PASS`, `NGO_PASS` | passwords for the three staff accounts (set these before the first start) |

## Limitations
- Offline storage does not send messages instantly to distant users or authorities. Instant long-distance communication needs an independent channel such as SMS, satellite or mesh networks.
- The app must be opened once with internet so the Service Worker can cache it.
- Login tokens are kept in server memory, so staff log in again after a server restart.
- SMS fallback and map features are not built yet.

## Future enhancements
1. Device-to-device communication using Bluetooth or Wi-Fi Direct
2. Long-range emergency messaging using LoRa
3. Store-and-forward mesh network
4. Government and NGO integration
5. GIS-based disaster mapping

*Vision: from an offline-ready platform to a connectivity-independent emergency communication network.*

## Team NovaTech
Samrin (Team Leader), Shagun Rathore, Sneha Mathur, Tanishka Sharma
B.Tech Second Year, Faculty of Engineering and Technology, Agra

## Disclaimer
DisasterConnect supports coordination. It does not replace emergency services and does not guarantee delivery of physical aid. This is a project prototype.