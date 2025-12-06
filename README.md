# SEC EDGAR CLI

JBang script for downloading SEC filings. Supports Form 4 (insider trading), Form 13F (institutional holdings), and Form 8-K (material events).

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

## Usage

### Form 4 - Insider Trading

```bash
# Single ticker, single date
jbang edgar.java form4 --ticker AAPL --date 2024-12-05

# Multiple tickers, last 7 days
jbang edgar.java form4 --ticker AAPL,MSFT,GOOGL --last-days 7

# Date range, export to CSV
jbang edgar.java form4 --ticker TSLA --start 2024-01-01 --end 2024-12-31 --csv trades.csv

# Parse transaction details
jbang edgar.java form4 --ticker NVDA --last-days 30 --parse

# JSON output
jbang edgar.java form4 --ticker AAPL --date 2024-12-05 --json
```

### Form 13F - Institutional Holdings

```bash
# Berkshire Hathaway's latest holdings
jbang edgar.java form13f --fund Berkshire --latest --parse

# ARK Invest, top 50 positions, CSV export
jbang edgar.java form13f --fund ARK --latest --parse --top 50 --csv ark.csv

# Multiple funds
jbang edgar.java form13f --fund "Berkshire,ARK,Bridgewater" --latest --parse

# Specific quarter
jbang edgar.java form13f --fund Berkshire --quarter 2024-Q3 --parse

# Filter by minimum value ($1B+)
jbang edgar.java form13f --fund Vanguard --latest --parse --min-value 1000000000

# JSON output
jbang edgar.java form13f --fund Berkshire --latest --json
```

### Form 8-K - Material Events

```bash
# Single ticker, single date
jbang edgar.java form8k --ticker AAPL --date 2024-12-05

# Last 7 days
jbang edgar.java form8k --ticker MSFT --last-days 7

# Filter by event type (2.02 = earnings)
jbang edgar.java form8k --ticker AAPL --last-days 30 --event-type 2.02 --parse

# JSON output
jbang edgar.java form8k --ticker AAPL --last-days 7 --json
```

## Built-in Funds

Use these names with `--fund`:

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

Files are saved to `form4_filings/`, `form13f_filings/`, or `form8k_filings/` by default. Use `-o` to change.

### JSON Output

Add `--json` to any command for JSON output instead of formatted tables:

```bash
jbang edgar.java form4 --ticker AAPL --date 2024-12-05 --json
jbang edgar.java form13f --fund Berkshire --latest --json
jbang edgar.java form8k --ticker MSFT --last-days 7 --json
```

JSON output includes filing metadata and parsed data (transactions, holdings, or events).

### CSV Export

Use `--csv filename.csv` to export results.

## Options

Run `jbang edgar.java <command> --help` for full options.

Common flags:
- `--list-only` - list filings without downloading
- `--parse` - parse and display details
- `--csv` - export to CSV
- `--json` - output as JSON
- `-v, --verbose` - verbose output
- `-m, --max` - limit number of filings

## Rate Limits

Built-in 110ms delay between requests per SEC guidelines.

## License

For educational and research purposes. Follow SEC fair access policies.
