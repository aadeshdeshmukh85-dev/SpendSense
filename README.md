# SpendSense

A local credit card simulator for a software engineering portfolio. All purchases, cards and risk labels are fictional. No bank or payment network is connected. Never enter actual card details or reuse a real password.

## Start in Windows / VS Code

1. Extract the full ZIP to a writable folder such as Downloads. Open the inner SpendSense folder in VS Code. The Explorer should show START.bat and SpendSense.jar.
2. Use Terminal → New Terminal and run the following in PowerShell.

```powershell
.\START.bat
```

Alternatively double-click START.bat, press Ctrl+Shift+B in VS Code, or use the cross-platform command below.

```sh
java -jar SpendSense.jar
```

3. Wait for “Started SpendSense”, then open [http://127.0.0.1:8080](http://127.0.0.1:8080). Keep the terminal open. Use **Explore demo** for a new sandbox with 24 attempts across statement months, or register a local account to keep using the same login.
4. Stop with Ctrl+C. If port 8080 is busy run `java -jar SpendSense.jar --server.port=8090` and open http://127.0.0.1:8090. Only one process should open a given database file at a time.

**Required for running** — Java 17+ on PATH and a modern browser. Check with `java -version`. Java 22 meets the version requirement. All frontend files, Java dependencies, embedded H2 database engine and trained model are in the JAR. No internet, npm, Maven, MySQL, Python or extensions required to launch. Keep the working directory consistent because the data folder is relative to it. If the JAR cannot be found, extract the archive and run `Get-ChildItem` to check the current folder.

## Five-minute demo

- Create a new local account. Try ₹450 at a café under Food. Open the transaction to inspect the score.
- Try ₹95,000 with International payment checked. Compare the decision with the first one. Only approved payments use credit. A blocked card or monthly limit takes priority over model results.
- Freeze the card, try another payment, then unfreeze. Change the budget target. Use the month selector and status filter, search by category or merchant and download the filtered CSV.
- Sample data is seeded for demonstration. The card ending 4829 is a visual placeholder. The ₹1,00,000 credit cap resets each calendar month in Indian time. The available credit card always reflects this month. The budget is a reporting target applied to all months. Review is a final simulated hold, with no settlement or human review workflow.

## Source code and rebuilding

| Location | Purpose |
| --- | --- |
| src/main/java/app/SpendSense.java | Spring Boot HTTP API, authentication, payment decisions, SQL transactions |
| src/main/java/app/Risk.java | Local tree evaluation and optional Python client |
| src/main/resources | Schema, settings, model JSON and compiled UI |
| frontend/main.jsx and style.css | React dashboard and forms |
| ml/model.py | Generate synthetic data, train and export trees, serve predictions |
| tests and src/test | Integration, browser, model comparison and JUnit tests |

### Without Maven

Use a **JDK** 17+ with javac and Python 3.10+. Keep the original JAR in the project root. The following compiles the Java source against its bundled dependencies and repackages the current resources. No pip installs are needed.

```powershell
javac -version
python rebuild.py
java -jar target/SpendSense.jar
```

For changes to the React UI, first run these commands with Node 18+ and internet access for npm ci. The compiled assets are written into Spring's static directory. Then rebuild the JAR.

```powershell
cd frontend
npm.cmd ci
npm.cmd run build
cd ..
python rebuild.py
java -jar target/SpendSense.jar
```

On Linux or macOS use npm in place of npm.cmd. The independent Maven build uses the included pom.xml and Maven 3.9+. Run `mvn clean package`, then `java -jar target/SpendSense.jar`. Dependencies may differ slightly from the offline build. A CI example is included under .github/workflows.

## Optional Python service

Python 3.11 is recommended. From the project root in a new PowerShell terminal run

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r ml/requirements.txt
.\.venv\Scripts\python.exe -m uvicorn ml.model:api --host 127.0.0.1 --port 8000
```

See http://127.0.0.1:8000/docs for the model API. In another terminal stop the first Java app and run

```powershell
$env:USE_FASTAPI="true"
java -jar SpendSense.jar
```

The service receives only amount, international flag and number of attempts during the prior ten minutes. Java falls back to its bundled forest if the Python endpoint fails. Remove the variable or open a fresh terminal to switch back. To retrain run `.\.venv\Scripts\python.exe ml/model.py`, rebuild Java, then restart both services. Retraining can change scores across scikit-learn versions.

The Random Forest uses 30,000 generated samples with synthetic risk rules, 32 trees and seed 8. It returns an illustrative 0–100 score. Under 40 is approved, 40–79 goes to review, and 80+ is blocked. A separate Isolation Forest example runs only during training. There is no real-world accuracy claim. The factors in transaction details describe observed inputs, not a causal explanation.

## API quick reference

All writes require application/json. Preserve the session cookie. Account data is scoped to the signed-in user.

| Method and path | Body / result |
| --- | --- |
| POST /api/auth/register or /api/auth/login | email, password (8 characters minimum, 72 UTF-8 bytes maximum) |
| POST /api/auth/demo | {} creates a new isolated sample account |
| GET /api/dashboard | Card settings and chronological history, newest first. Currency fields are integer paise. |
| PUT /api/card | frozen (boolean), budget (rupees) |
| POST /api/payments | merchant, category, amount (rupees), abroad (boolean). Include Idempotency-Key with 8–64 letters, digits, underscores or hyphens. |
| POST /api/logout | {} invalidates session |

Example payment body

```json
{"merchant":"Cafe Demo","category":"Food","amount":450.25,"abroad":false}
```

A repeated identical key and body returns the same record. Changed details with that key return 409. The server locks the account row during credit checks and inserts. Passwords use BCrypt, sessions use HTTP-only SameSite Strict cookies and expire after 30 idle minutes. The local database is unencrypted. Demo accounts cannot be recovered after signing out. Stop the server and back up data/ before moving it. Do not publish data/, credentials or real financial information.

## Optional infrastructure

H2 file storage is the default. To try MySQL 8, create an empty spendsense database and grant a dedicated local user access to that schema, including table creation. In a fresh terminal set SPRING_DATASOURCE_URL to jdbc:mysql://localhost:3306/spendsense, SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD, then start the JAR. Spring loads schema.sql. Existing H2 data is separate.

For Docker use `docker build -t spendsense .` and `docker run --rm -p 127.0.0.1:8080:8080 -v spendsense-data:/app/data spendsense`. The Dockerfile expects the bundled JAR at the root. Keep this demo local. Public deployment needs separate security work including HTTPS, access controls, abuse protection, secrets and database hardening.

## Tests

- `python tests/smoke.py` starts the bundled JAR with a temporary H2 database on port 18880. No Python dependencies required.
- `mvn test` runs the three JUnit checks.
- With the Python service running and USE_FASTAPI unset, run `python tests/parity.py` to compare model outputs.
- Optional browser test requires `python -m pip install playwright` and `python -m playwright install chromium` before `python tests/browser.py`. Set CHROME_PATH only for a custom Chromium executable.

See TESTED.md for actual verification and limitations.
