# Geaux Travel : Team 14
# Members
Project Manager: Karter Fleetwood ([KFleet5](https://github.com/KFleet5))\
Communications Lead: Jaylah Carter ([JaylahC28](https://github.com/JaylahC28)])\
Git Master: Mackenzie Millican ([[Kenzielikestocode](https://github.com/Kenzielikestocode)])\
Design Lead: Christ Beaubrun ([[BeauDevCode](https://github.com/BeauDevCode)])\
Quality Assurance Tester: Phuong Ho ([[phuongruby26](https://github.com/phuongruby26)])\

# About Our Software
GeauxTravel is a web-based travel application designed to make organizing trips easier and more personalized. Users can build customized itineraries based on their destination, budget, and individual travel needs. By integrating external APIs, GeauxTravel provides relevant weather forecasts, flight information, hotel stay, and recommendations for local restaurants and activities. We aim to simplify the travel planning process by bringing everything users need to plan a trip in one platform. 

## Platforms Tested on
- MacOS
- Linux
- Windows
  
# Important Links
Kanban Board: https://github.com/orgs/CSC-3380-Fall-2026/projects 
Designs: [link]\
Styles Guide(s): [link]

# How to Run Dev and Test Environment

The React and TypeScript frontend is located in ['frontend/'](frontend/README.md). The Java backend and Gradle build files are located in the repository root.

Before running the application, install the 3 required software listed in the Downloading Dependencies section below.
The commands are intended for a Bash terminal. Windows users should use Git Bash.

## Cloning the Repository

Open a terminal and run:

```sh
git clone https://github.com/CSC-3380-Fall-2026/Team-14.git
cd Team-14
git switch main
```
## Backend Setup

Place the team's private '.env' file in the repository root.

From the repository root, run each of these individually:
```sh
set -a
source .env
set +a
```

```sh
bash gradlew clean compileJava
bash gradlew test
bash gradlew bootRun
```
The backend server runs on 'http://localhost:8080'. Leave this terminal running
The '.env' file contains private API credentials and should not be committed to GitHub.

## Frontend Setup

Open a separate terminal from the repository root and run:

```sh
cd frontend
npm ci
npm run dev
```
Open 'http://localhost:5173' in your web browser to access the application.

## Testing

From the frontend directory, run:

```sh
npm test
npm run lint
npm run build
```
Run these commands before opening a frontend pull request. During clean installation testing, all 74 frontend tests passed, linting reported no errors or warnings, and the production build completed successfully.

## External Services

GeauxTravel integrates Open-Meteo, Geoapify, SerpAPI, OpenStreetMap, and Photon to provide travel information. API credentials are managed through the backend configuration, so users do not need to enter credentials through the website.

See the [frontend README](frontend/README.md) for OpenStreetMap and Photon usage limits.

## Dependencies
### Development Environment

| Software | Version |
|---|---|
| Java JDK | 25.0.1 |
| Gradle | 9.8.2 |
| Node.js | 24.14.0 |
| npm | 11.9.0 |

### Backend Dependencies

| Dependency | Version |
|---|---|
| Spring Boot | 3.5.16 |
| Gson | 2.10.1 |
| SerpAPI Java Client | 1.1.0 |
| JUnit BOM | 5.10.0 |

### Frontend Dependencies

| Dependency | Version |
|---|---|
| React | 19.3.1 |
| React DOM | 19.3.1 |
| TypeScript | 6.0.3 |
| Vite | 8.3.4 |
| MapLibre GL | 6.19.0 |
| Oxlint | 1.88.0 |
| @vitejs/plugin-react | 6.1.2 |
| @types/node | 24.19.2 |
| @types/react | 19.3.0 |
| @types/react-dom | 19.3.0 |

### External APIs and Services

- [Open-Meteo](https://open-meteo.com/) - Weather forecasts
- [Geoapify](https://www.geoapify.com/) - Restaurant and activity recommendations
- [SerpAPI](https://serpapi.com/) - Flight information
- [OpenStreetMap](https://www.openstreetmap.org/) - Interactive map data
- [Photon](https://photon.komoot.io/) - Destination search and geocoding

### Downloading Dependencies

Before running the application, download and install the following software:

- [Git](https://git-scm.com/downloads)
- [Java JDK 25](https://www.oracle.com/java/technologies/downloads/)
- [Node.js 24](https://nodejs.org/en/download)

Gradle is included in the repository through the Gradle Wrapper, and npm is included with Node.js. Neither requires a separate installation.

Backend dependencies are automatically downloaded when running the following command from the repository root:

```sh
bash gradlew clean compileJava
```
Frontend dependencies are automatically installed by running:

```sh
cd frontend
npm ci
```
### Recommended IDEs

The following free IDEs can be used to develop and maintain the project:

- [Visual Studio Code](https://code.visualstudio.com/download)
- [IntelliJ IDEA](https://www.jetbrains.com/idea/download/)

### Recommended IDE Extensions

The following free extensions are available in Visual Studio Code:

- [Extension Pack for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack)
- [Gradle for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-gradle)

JavaScript and TypeScript support is built into Visual Studio Code. These extensions are optional. No paid IDE features or extensions are required to compile, test, or run the application.


## Commands

The following commands can be used to run the application and verify that new code changes do not interfere with existing functionality.

### Backend

Run from the repository root:

```sh
bash gradlew clean compileJava
bash gradlew test
bash gradlew bootRun
```
### Frontend

Run from the frontend directory:

```sh
npm ci
npm run dev
```
### Frontend Testing

```sh
npm test
npm run lint
npm run build
```
Developers should compile and test their changes locally before submitting a pull request. Refer to the development environment setup instructions for configuring API credentials and launching the application.
