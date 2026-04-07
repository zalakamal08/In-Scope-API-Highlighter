# Burp Suite Extension: In-Scope API Highlighter (Java Version)

Highlights In-Scope Proxy traffic if it matches requests in a loaded Postman Collection or simple Text list.
Originally written in Python/Jython, this extension has been rewritten as a native Java application using the modern Burp Montoya API. It builds directly into a single "fat" JAR containing all dependencies.

## Features
- **Load Postman Collection**: Supports Postman v2.1 JSON definitions, handling `{{variables}}` gracefully.
- **Import Text File**: Import simple files containing `METHOD /path` or simply `/path` lists.
- **API List View**: Displays all imported API methods and paths in an editable table.
- **Auto-Highlight**: Marks matching proxy requests with colored annotations (e.g., Green).
- **In-Scope Only**: Automatically respects the built-in Burp Suite scope, skipping any out-of-scope targets!
- **Unique Filter**: Optionally highlight each unique endpoint only once.
- **State Persistence**: Save and reload APIs seamlessly to jump right back where you left off.

## Installation
To use the extension, download the compiled `.jar` file directly from GitHub Releases.

1. Go to the [Releases page](https://github.com/zalakamal08/In-Scope-API-Highlighter/releases).
2. Download the latest `InScopeApiHighlighter.jar`.
3. Open Burp Suite.
4. Go to **Extensions -> Installed -> Add**.
5. Set *Extension Type* to **Java**.
6. Browse to the downloaded `InScopeApiHighlighter.jar` and click **Next**.
7. A new tab named "Postman Analyzer" will appear in the top bar!

## Usage
1. Go to the **Postman Analyzer** tab.
2. Click **Load Postman Collection** (or **Import Text File**) and select your file.
3. You will see the list of extracted APIs in the central table.
4. Browse your target application via the Burp Proxy.
5. Matching requests (that are **In Scope**) will be automatically highlighted in the **HTTP History**.
6. Adjust the Dropdown color selector, or toggle "Check Method" at any time.

## Troubleshooting
**"No requests are being highlighted?"**
1. **Check Scope**: Ensure your target URL is actively added to Burp's **Target > Scope**.
2. **Check Table**: Verify that your API paths are correctly listed and enabled in the extension table.
3. **Check Logs**: Look at the "Extension Logs" pane at the bottom of the extension tab for parsing errors or match confirmations!

## Building from Source
If you want to compile and modify the extension yourself, you'll need **JDK 17+** and **Maven**.

```bash
# Clone the repository
git clone https://github.com/zalakamal08/In-Scope-API-Highlighter.git
cd In-Scope-API-Highlighter

# Build the fat JAR using Maven
mvn clean package -DskipTests
```

The compiled `.jar` will be available in the `target/` directory (e.g., `target/inscopeapi-1.0.jar`).
