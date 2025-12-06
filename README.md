# SEC EDGAR CLI - JBang Edition

A unified command-line tool for downloading and analyzing SEC EDGAR filings using JBang. Track insider trading (Form 4) and institutional holdings (Form 13F) with a single, powerful CLI.

```
╔══════════════════════════════════════════════════════════════════════════╗
║                    SEC EDGAR Unified CLI (JBang)                        ║
║                                                                          ║
║  Form 4: Insider Trading  |  Form 13F: Institutional Holdings          ║
╚══════════════════════════════════════════════════════════════════════════╝
```

## Features

### Form 4 - Insider Trading
- Download insider trading filings for any company
- Filter by ticker, CIK, date, or date range
- Download XML and/or HTML formats
- Export data to CSV
- Track all filings or specific companies

### Form 13F - Institutional Holdings
- Track what hedge funds and institutional investors own
- **Complete fund composition** - Downloads ALL XML files for comprehensive holdings data
- Built-in database of major funds (Berkshire, ARK, Bridgewater, etc.)
- Filter by fund name, CIK, or specific ticker
- Parse and display top holdings
- Export holdings to CSV
- Deduplication by CUSIP for accurate data

### New in Latest Version
- **Enhanced Form 13F**: Now downloads ALL XML files referenced in 13F filings, not just the primary informationTable.xml
- **Complete coverage**: Parses all XML files and deduplicates by CUSIP for comprehensive fund composition
- **Verbose mode**: See exactly which files are downloaded (informationTable.xml, primary_doc.xml, etc.)

## Prerequisites

- [JBang](https://jbang.dev) installed
- Java 11 or higher

### Install JBang

**macOS:**
```bash
brew install jbangdev/tap/jbang
```

**Linux:**
```bash
curl -Ls https://sh.jbang.dev | bash -s - app setup
```

**Windows:**
```powershell
choco install jbang
```

## Quick Start

### Setup User-Agent

The SEC requires a User-Agent with your email:

```bash
export EDGAR_USER_AGENT="YourCompany you@email.com"
```

Add this to your `~/.bashrc` or `~/.zshrc` to make it permanent.

### Form 4 Examples

**Download yesterday's insider trades for Apple:**
```bash
jbang edgar.java form4 --ticker AAPL --date 2024-12-05
```

**Last 7 days for multiple tickers:**
```bash
jbang edgar.java form4 --ticker AAPL,MSFT,GOOGL --last-days 7
```

**All Form 4 filings from a specific date:**
```bash
jbang edgar.java form4 --date 2024-12-04
```

**Date range with both XML and HTML:**
```bash
jbang edgar.java form4 \
  --ticker TSLA \
  --start 2024-01-01 \
  --end 2024-12-31 \
  --format both \
  --csv tesla_filings.csv
```

### Form 13F Examples

**Warren Buffett's latest holdings:**
```bash
jbang edgar.java form13f --fund Berkshire --latest --parse
```

**ARK Invest (Cathie Wood) with CSV export:**
```bash
jbang edgar.java form13f \
  --fund ARK \
  --latest \
  --parse \
  --csv ark_holdings.csv \
  --top 50
```

**Track multiple funds:**
```bash
jbang edgar.java form13f \
  --fund "Berkshire,ARK,Bridgewater,Citadel" \
  --latest \
  --parse \
  --verbose
```

**See who owns a specific stock:**
```bash
jbang edgar.java form13f \
  --fund "Berkshire,Vanguard,BlackRock" \
  --ticker AAPL \
  --latest \
  --parse
```

**Specific quarter:**
```bash
jbang edgar.java form13f \
  --fund Berkshire \
  --quarter 2024-Q3 \
  --parse
```

## Command Reference

### Form 4 Command

```bash
jbang edgar.java form4 [OPTIONS]
```

**Options:**

| Option | Description | Example |
|--------|-------------|---------|
| `-u, --user-agent` | User-Agent with email (required by SEC) | `--user-agent "Me me@example.com"` |
| `-o, --output` | Output directory | `--output my_filings` |
| `-d, --date` | Single date (YYYY-MM-DD) | `--date 2024-12-04` |
| `-s, --start` | Start date | `--start 2024-01-01` |
| `-e, --end` | End date | `--end 2024-12-31` |
| `-t, --ticker` | Ticker(s), comma-separated | `--ticker AAPL,MSFT` |
| `-c, --cik` | CIK number(s), comma-separated | `--cik 0000320193` |
| `-f, --format` | File format: xml, html, or both | `--format both` |
| `-m, --max` | Maximum filings to download | `--max 100` |
| `-l, --last-days` | Download from last N days | `--last-days 7` |
| `--list-only` | List filings without downloading | `--list-only` |
| `--csv` | Output results to CSV file | `--csv results.csv` |
| `-v, --verbose` | Verbose output | `--verbose` |

### Form 13F Command

```bash
jbang edgar.java form13f [OPTIONS]
```

**Options:**

| Option | Description | Example |
|--------|-------------|---------|
| `-u, --user-agent` | User-Agent with email (required by SEC) | `--user-agent "Me me@example.com"` |
| `-o, --output` | Output directory | `--output holdings` |
| `-c, --cik` | CIK number(s), comma-separated | `--cik 0001067983` |
| `-f, --fund` | Fund name(s), comma-separated | `--fund Berkshire,ARK` |
| `-q, --quarter` | Quarter (YYYY-Q1/Q2/Q3/Q4) | `--quarter 2024-Q3` |
| `-t, --ticker` | Show which funds own this ticker | `--ticker AAPL` |
| `--latest` | Download latest available 13F | `--latest` |
| `--list-only` | List filings without downloading | `--list-only` |
| `--parse` | Parse and display holdings | `--parse` |
| `--csv` | Export holdings to CSV | `--csv holdings.csv` |
| `--top` | Show top N holdings by value | `--top 50` |
| `--min-value` | Minimum position value in dollars | `--min-value 1000000` |
| `-v, --verbose` | Verbose output | `--verbose` |

### Known Funds

The CLI includes built-in CIK mappings for major funds:

| Fund Name | CIK | Investor |
|-----------|-----|----------|
| Berkshire | 0001067983 | Warren Buffett |
| ARK | 0001649339 | Cathie Wood |
| Bridgewater | 0001350694 | Ray Dalio |
| Citadel | 0001423053 | Ken Griffin |
| Vanguard | 0000102909 | Vanguard Group |
| BlackRock | 0001086364 | BlackRock Inc. |
| Renaissance | 0001037389 | Jim Simons |
| Point72 | 0001603466 | Steve Cohen |
| Tiger | 0001167483 | Tiger Global |
| Soros | 0001029160 | George Soros |

## Example Scripts

The `examples/` folder contains ready-to-use scripts:

### Form 4 Examples

- **`daily-monitor.sh`** - Monitor yesterday's insider trades
- **`bulk-download.sh`** - Download 30 days for multiple tickers
- **`quick-check.sh`** - List filings without downloading
- **`research-company.sh`** - Comprehensive research for a ticker
- **`weekly-report.sh`** - Weekly insider trading report

### Form 13F Examples

- **`buffett-tracker.sh`** - Track Berkshire Hathaway holdings
- **`ark-tracker.sh`** - Track ARK Invest holdings
- **`smart-money-tracker.sh`** - Track multiple top funds
- **`who-owns-stock.sh`** - See which funds own a specific stock
- **`find-popular-stocks.sh`** - Find stocks owned by multiple funds

**Usage:**
```bash
# Make executable
chmod +x examples/*.sh

# Run
./examples/buffett-tracker.sh
./examples/who-owns-stock.sh AAPL
```

## Output Structure

### Form 4 Output

```
form4_filings/
├── 2024-12-04/
│   ├── 0000320193/  (Apple CIK)
│   │   ├── 0000320193-24-000123.xml
│   │   └── 0000320193-24-000123.html
│   └── 0001018724/  (Amazon CIK)
│       ├── 0001018724-24-000456.xml
│       └── 0001018724-24-000456.html
└── filings_index.csv
```

### Form 13F Output

```
form13f_filings/
├── 2024-Q3/
│   └── 0001067983/  (Berkshire CIK)
│       ├── primary_doc.xml
│       ├── informationTable.xml
│       ├── 43981.xml              # Additional XML files
│       └── complete_submission.txt
└── 2024-Q2/
    └── 0001649339/  (ARK CIK)
        ├── primary_doc.xml
        ├── form13f_info.xml
        └── complete_submission.txt
```

### CSV Exports

**Form 4 CSV:**
```csv
CIK,Company,Filing Date,Accession Number
0000320193,APPLE INC,2024-12-04,0000320193-24-000123
0001018724,AMAZON COM INC,2024-12-04,0001018724-24-000456
```

**Form 13F CSV:**
```csv
Fund,Company,Ticker,CUSIP,Shares,Value
BERKSHIRE HATHAWAY INC,APPLE INC,AAPL,037833100,915560382,174235881000
BERKSHIRE HATHAWAY INC,BANK OF AMERICA CORP,BAC,060505104,1032852006,41613541000
```

## Complete Fund Composition

The Form 13F feature now provides **complete fund composition** by:

1. **Downloading ALL XML files** - Not just informationTable.xml, but also primary_doc.xml and any additional XML files referenced in the filing
2. **Parsing all documents** - Extracts holdings from every XML file
3. **Deduplication** - Uses CUSIP (unique security identifier) to remove duplicates
4. **Comprehensive data** - Ensures you get the complete picture of a fund's holdings

**Example with verbose mode:**
```bash
jbang edgar.java form13f --fund Berkshire --latest --parse --verbose
```

**Output:**
```
[1/1] BERKSHIRE HATHAWAY INC - 2024-Q3
   Found 3 document(s) in filing
   ✓ Saved: primary_doc.xml
   ✓ Saved: informationTable.xml
   ✓ Saved: 43981.xml
   ✓ Saved: complete_submission.txt

Total Holdings: 45
Total Value: $354.24B
```

## Use Cases

### Research Insider Trading
```bash
# Find all insider activity for a stock over time
jbang edgar.java form4 \
  --ticker NVDA \
  --start 2024-01-01 \
  --end 2024-12-31 \
  --csv nvda_insider_trades.csv \
  --format both
```

### Track Smart Money
```bash
# See what Warren Buffett bought this quarter
jbang edgar.java form13f \
  --fund Berkshire \
  --latest \
  --parse \
  --csv buffett_q3.csv

# Compare to previous quarter
jbang edgar.java form13f \
  --fund Berkshire \
  --quarter 2024-Q2 \
  --parse \
  --csv buffett_q2.csv
```

### Find Consensus Buys
```bash
# See which stocks multiple top funds own
./examples/find-popular-stocks.sh
```

### Monitor Portfolio
```bash
# Daily monitoring via cron
# Add to crontab: 0 20 * * * /path/to/daily-monitor.sh
./examples/daily-monitor.sh
```

## Rate Limiting

The CLI automatically respects SEC rate limits:
- Maximum 10 requests per second
- 110ms delay between requests
- Compliant with SEC fair access policy

## Tips & Best Practices

### 1. Use List-Only First
```bash
# Check count before downloading
jbang edgar.java form4 --ticker AAPL --last-days 30 --list-only
```

### 2. Combine with Unix Tools
```bash
# Find specific insider
jbang edgar.java form4 --ticker TSLA --last-days 90 --csv tesla.csv
grep "Elon Musk" tesla.csv
```

### 3. Compare Quarters
```bash
# Download multiple quarters
for q in Q1 Q2 Q3 Q4; do
  jbang edgar.java form13f \
    --fund Berkshire \
    --quarter 2024-$q \
    --parse \
    --csv berkshire_2024_$q.csv
done

# Compare changes
diff berkshire_2024_Q2.csv berkshire_2024_Q3.csv
```

### 4. Filter Large Results
```bash
# Only positions over $1B
jbang edgar.java form13f \
  --fund Vanguard \
  --latest \
  --parse \
  --min-value 1000000000
```

### 5. Use Verbose Mode for Debugging
```bash
# See all downloaded files and API calls
jbang edgar.java form13f \
  --fund Berkshire \
  --latest \
  --parse \
  --verbose
```

## Environment Variables

| Variable | Description | Example |
|----------|-------------|---------|
| `EDGAR_USER_AGENT` | Default User-Agent (must include email) | `export EDGAR_USER_AGENT="MyApp me@example.com"` |

## Troubleshooting

### "User-Agent must include email"
```bash
export EDGAR_USER_AGENT="YourName you@email.com"
```

### HTTP 403 Errors
- Ensure User-Agent includes valid email address
- SEC blocks requests without proper User-Agent

### No Filings Found
- Check date format (YYYY-MM-DD)
- Try a different date (filings may not exist)
- Use `--list-only` to see what's available

### Rate Limit Errors
- CLI has built-in 110ms delay
- If issues persist, increase delay in code

### Missing Holdings in 13F
- Use `--verbose` to see all files downloaded
- Check that all XML files are being parsed
- Some funds may file amendments with additional data

## Development

### Single File Architecture
The entire CLI is contained in `edgar.java` (~1100 lines):
- Form 4 command
- Form 13F command
- Shared SEC client
- Data models
- XML parsing
- HTTP client

### Run Without Install
```bash
jbang edgar.java form4 --help
```

### Dependencies
Automatically managed by JBang:
- Apache HttpClient 5.3
- Gson 2.10.1
- Commons CSV 1.10.0
- Picocli 4.7.5

## Resources

- [SEC EDGAR Search](https://www.sec.gov/edgar/search/)
- [SEC EDGAR Data](https://data.sec.gov)
- [Form 4 Guide](https://www.sec.gov/files/form4data.pdf)
- [Form 13F Guide](https://www.sec.gov/divisions/investment/13ffaq.htm)
- [JBang Documentation](https://jbang.dev)

## License

This tool is for educational and research purposes. Users must comply with SEC fair access policies.

## Contributing

Contributions welcome! The single-file architecture makes it easy to modify:
1. Edit `edgar.java`
2. Test with `jbang edgar.java <command>`
3. Submit PR

## Changelog

### v2.0 - Complete Fund Composition
- Enhanced Form 13F to download ALL XML files
- Added deduplication by CUSIP
- Improved verbose output
- Complete submission text file download

### v1.0 - Unified CLI
- Merged Form 4 and Form 13F into single CLI
- Picocli subcommands
- Built-in fund database
- CSV export for both forms

## Support

Report issues or request features in the GitHub repository.

---

**Made with JBang** - Run Java scripts without compilation
