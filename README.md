# SEC EDGAR CLI

JBang script for downloading SEC filings. Supports Form 4 (insider trading), Form 13F (institutional holdings), Form 8-K (material events), and Form 10-K/10-Q (annual and quarterly reports).

## Requirements

- JBang (https://jbang.dev)
- Java 11+

```bash
# macOS
brew install jbangdev/tap/jbang

# Linux
curl -Ls https://sh.jbang.dev | bash -s - app setup

# Windows
choco install jbang
```

## Setup

SEC requires a User-Agent header with your email:

```bash
export EDGAR_USER_AGENT="YourName you@email.com"
```

## Commands

### form4 - Insider Trading

Download Form 4 insider trading filings.

```bash
jbang edgar.java form4 [options]
```

| Option | Description |
|--------|-------------|
| `-t, --ticker` | Stock ticker(s), comma-separated |
| `-c, --cik` | CIK number(s), comma-separated |
| `-d, --date` | Single date (YYYY-MM-DD) |
| `-s, --start` | Start date (YYYY-MM-DD) |
| `-e, --end` | End date (YYYY-MM-DD) |
| `-l, --last-days` | Download from last N days |
| `-m, --max` | Maximum filings to download |
| `-f, --format` | File format: xml, html, or both |
| `-o, --output` | Output directory |
| `--list-only` | List filings without downloading |
| `--parse` | Parse and display transaction details |
| `--csv` | Export results to CSV file |
| `--json` | Output results as JSON |
| `-v, --verbose` | Verbose output |

**Examples:**
```bash
jbang edgar.java form4 --ticker AAPL --date 2024-12-05
jbang edgar.java form4 --ticker AAPL,MSFT,GOOGL --last-days 7
jbang edgar.java form4 --ticker TSLA --start 2024-01-01 --end 2024-12-31 --csv trades.csv
jbang edgar.java form4 --ticker NVDA --last-days 30 --parse
jbang edgar.java form4 --ticker AAPL --date 2024-12-05 --json
```

---

### form13f - Institutional Holdings

Download Form 13F institutional holdings filings.

```bash
jbang edgar.java form13f [options]
```

| Option | Description |
|--------|-------------|
| `-f, --fund` | Fund name(s), comma-separated |
| `-c, --cik` | CIK number(s), comma-separated |
| `-q, --quarter` | Quarter (YYYY-Q1, YYYY-Q2, YYYY-Q3, YYYY-Q4) |
| `-t, --ticker` | Filter holdings by ticker |
| `--latest` | Download latest available 13F |
| `--top` | Show top N holdings by value (default: 10) |
| `--min-value` | Minimum position value in dollars |
| `-o, --output` | Output directory |
| `--list-only` | List filings without downloading |
| `--parse` | Parse and display holdings |
| `--csv` | Export holdings to CSV file |
| `--json` | Output results as JSON |
| `-v, --verbose` | Verbose output |

**Examples:**
```bash
jbang edgar.java form13f --fund Berkshire --latest --parse
jbang edgar.java form13f --fund ARK --latest --parse --top 50 --csv ark.csv
jbang edgar.java form13f --fund "Berkshire,ARK,Bridgewater" --latest --parse
jbang edgar.java form13f --fund Berkshire --quarter 2024-Q3 --parse
jbang edgar.java form13f --fund Vanguard --latest --parse --min-value 1000000000
jbang edgar.java form13f --fund Berkshire --latest --json
```

---

### form8k - Material Events

Download Form 8-K material events filings.

```bash
jbang edgar.java form8k [options]
```

| Option | Description |
|--------|-------------|
| `-t, --ticker` | Stock ticker(s), comma-separated |
| `-c, --cik` | CIK number(s), comma-separated |
| `-d, --date` | Single date (YYYY-MM-DD) |
| `-s, --start` | Start date (YYYY-MM-DD) |
| `-e, --end` | End date (YYYY-MM-DD) |
| `-l, --last-days` | Download from last N days |
| `-m, --max` | Maximum filings to download |
| `--event-type` | Filter by event type (e.g., 2.02 for earnings) |
| `-f, --format` | File format: xml, html, or both |
| `-o, --output` | Output directory |
| `--list-only` | List filings without downloading |
| `--parse` | Parse and display event details |
| `--csv` | Export results to CSV file |
| `--json` | Output results as JSON |
| `-v, --verbose` | Verbose output |

**Examples:**
```bash
jbang edgar.java form8k --ticker AAPL --date 2024-12-05
jbang edgar.java form8k --ticker MSFT --last-days 7
jbang edgar.java form8k --ticker AAPL --last-days 30 --event-type 2.02 --parse
jbang edgar.java form8k --ticker AAPL --last-days 7 --json
```

**Common 8-K Event Types:**
| Item | Description |
|------|-------------|
| 1.01 | Material Agreement |
| 2.02 | Earnings Results |
| 5.02 | Departure/Election of Directors/Officers |
| 7.01 | Regulation FD Disclosure |
| 8.01 | Other Events |

---

### form10 - Annual & Quarterly Reports

Download Form 10-K (annual) and 10-Q (quarterly) financial reports.

```bash
jbang edgar.java form10 [options]
```

| Option | Description |
|--------|-------------|
| `-t, --ticker` | Stock ticker(s), comma-separated |
| `-c, --cik` | CIK number(s), comma-separated |
| `--type` | Form type: 10-K, 10-Q, or both (default: both) |
| `-y, --year` | Filter by fiscal year |
| `-n, --count` | Number of recent filings to retrieve (default: 4) |
| `--latest` | Download only the latest filing |
| `-o, --output` | Output directory |
| `--list-only` | List filings without downloading |
| `--csv` | Export results to CSV file |
| `--json` | Output results as JSON |
| `-v, --verbose` | Verbose output |

**Examples:**
```bash
jbang edgar.java form10 --ticker AAPL --type 10-K --latest
jbang edgar.java form10 --ticker MSFT --count 4
jbang edgar.java form10 --ticker GOOGL --type 10-Q --year 2024
jbang edgar.java form10 --ticker AAPL,MSFT,GOOGL --latest
jbang edgar.java form10 --ticker NVDA --count 8 --list-only
jbang edgar.java form10 --ticker AAPL --latest --json
```

---

## Built-in Funds

Use these names with `--fund` in the form13f command:

| Name | Investor |
|------|----------|
| Berkshire | Warren Buffett |
| ARK | Cathie Wood |
| Bridgewater | Ray Dalio |
| Citadel | Ken Griffin |
| Renaissance | Jim Simons |
| Soros | George Soros |
| Icahn | Carl Icahn |
| Pershing | Bill Ackman |
| Elliott | Elliott Management |
| Tiger | Tiger Global |

Also: Vanguard, BlackRock, Fidelity, Two Sigma, Millennium, DE Shaw, Lone Pine, Viking, Point72, Coatue, Greenlight, Third Point, ValueAct, Jana, Glenview, Starboard, Trian, AQR, Altimeter, Dragoneer, D1 Capital, State Street, Wellington, Invesco, Fairfax, Markel, Loews, Harvard, Yale, Stanford, Princeton, MIT.

For other funds, look up the CIK on SEC EDGAR and use `--cik`:

```bash
jbang edgar.java form13f --cik 0001533063 --latest --parse
```

## Output

Files are saved to `form4_filings/`, `form13f_filings/`, `form8k_filings/`, or `form10_filings/` by default. Use `-o` to change.

### JSON Output

Add `--json` to any command for JSON output instead of formatted tables. JSON output includes filing metadata and parsed data.

### CSV Export

Use `--csv filename.csv` to export results.

## Example Scripts

The `examples/` folder contains ready-to-use scripts:

| Script | Description |
|--------|-------------|
| `daily-monitor.sh` | Monitor yesterday's insider trades |
| `buffett-tracker.sh` | Track Berkshire Hathaway holdings |
| `ark-tracker.sh` | Track ARK Invest holdings |
| `smart-money-tracker.sh` | Track multiple top funds |
| `who-owns-stock.sh` | See which funds own a specific stock |
| `find-popular-stocks.sh` | Find stocks owned by multiple funds |
| `annual-reports.sh` | Download 10-K filings for a company |
| `quarterly-reports.sh` | Download 10-Q filings for a company |
| `company-filings.sh` | Download all filings (4, 8-K, 10-K/Q) for a company |
| `compare-companies.sh` | Download latest 10-K for multiple companies |
| `research-company.sh` | Comprehensive Form 4 research |
| `bulk-download.sh` | Bulk download for multiple tickers |

**Usage:**
```bash
chmod +x examples/*.sh
./examples/buffett-tracker.sh
./examples/annual-reports.sh AAPL
./examples/company-filings.sh MSFT
```

## Rate Limits

Built-in 110ms delay between requests per SEC guidelines.

## License

For educational and research purposes. Follow SEC fair access policies.
