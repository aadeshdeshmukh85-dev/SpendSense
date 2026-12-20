# Verification record

Built on Linux with OpenJDK 21 targeting Java 17, esbuild, React 18 and a Spring Boot 3.5.8 executable JAR. The release was assembled using javac and Spring Boot's launcher with dependency JARs from Maven Central. The Maven client had a certificate trust failure in the build environment. The separate offline rebuild from source worked and its output passed the API smoke suite.

- JUnit Console passed all three tests for monetary precision, invalid amounts and model bands.
- HTTP tests against a disposable file-backed H2 database passed registration, duplicate email, failed and successful sign-in, concurrent duplicate payment retries, conflicting keys, amount validation, frozen card, limit checks, high-risk blocking, logout, demo data and isolation between accounts.
- Playwright with Chromium passed demo login, purchase, search, CSV content, freeze, 375px viewport width and logout.
- FastAPI and embedded Java scoring matched for four test requests. Training ran with scikit-learn 1.8.0. The optional requirements list targets Python 3.11 with compatible versions. The exact pinned environment was not tested.
- Windows launch script and VS Code task were supplied for convenience. Testing used Linux, not Windows. Optional MySQL, Docker, CI and Maven packaging were not verified.

This is an educational simulation. Synthetic ML test cases check application behavior only. They do not establish real-world fraud detection performance.
