#!/bin/bash
#
# Weekly Insider Trading Report
#
# Downloads last week's Form 4 filings for analysis
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

WATCHLIST="AAPL,MSFT,GOOGL,AMZN,META,TSLA,NVDA,NFLX,AMD,INTC"
OUTPUT_DIR="weekly_report_$(date +%Y%m%d)"

echo "╔══════════════════════════════════════════════╗"
echo "║    Weekly Insider Trading Report            ║"
echo "╚══════════════════════════════════════════════╝"
echo ""
echo "Watchlist: $WATCHLIST"
echo "Period: Last 7 days"
echo "Output: $OUTPUT_DIR"
echo ""

# Download filings
jbang edgar.java form4 \
  --ticker "$WATCHLIST" \
  --last-days 7 \
  --output "$OUTPUT_DIR" \
  --csv "$OUTPUT_DIR/weekly_report.csv" \
  --format both \
  --verbose

# Generate summary
echo ""
echo "╔══════════════════════════════════════════════╗"
echo "║    Report Summary                            ║"
echo "╚══════════════════════════════════════════════╝"

if [ -f "$OUTPUT_DIR/weekly_report.csv" ]; then
  TOTAL=$(wc -l < "$OUTPUT_DIR/weekly_report.csv")
  echo "Total filings: $((TOTAL - 1))"
  echo ""
  echo "Top companies by filing count:"
  tail -n +2 "$OUTPUT_DIR/weekly_report.csv" | \
    cut -d',' -f2 | \
    sort | uniq -c | \
    sort -rn | \
    head -5
  echo ""
  echo "Full report: $OUTPUT_DIR/weekly_report.csv"
fi
