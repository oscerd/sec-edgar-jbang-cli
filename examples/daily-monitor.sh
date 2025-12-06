#!/bin/bash
#
# Daily Insider Trading Monitor
#
# Monitors specific tickers for Form 4 filings
# Run this daily via cron to track insider trades
#

set -e

# Configuration
export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!
OUTPUT_DIR="$HOME/edgar-data/daily"
TICKERS=""

# Get yesterday's date (Form 4s are filed after market close)
YESTERDAY=$(date -d "yesterday" +%Y-%m-%d 2>/dev/null || date -v-1d +%Y-%m-%d)
TODAY=$(date +%Y%m%d)

echo "============================================"
echo "Daily Insider Trading Monitor"
echo "Date: $YESTERDAY"
echo "============================================"
echo ""

# Download Form 4 filings
jbang edgar.java form4 \
  --date "$YESTERDAY" \
  --output "$OUTPUT_DIR" \
  --csv "$OUTPUT_DIR/daily_${TODAY}.csv" \
  --verbose

echo ""
echo "============================================"
echo "Monitor Complete!"
echo "Results: $OUTPUT_DIR/daily_${TODAY}.csv"
echo "============================================"

# Optional: Send notification if filings found
if [ -f "$OUTPUT_DIR/daily_${TODAY}.csv" ]; then
  FILING_COUNT=$(wc -l < "$OUTPUT_DIR/daily_${TODAY}.csv")
  if [ "$FILING_COUNT" -gt 1 ]; then
    echo ""
    echo "📊 Found $((FILING_COUNT - 1)) Form 4 filing(s) for monitored tickers"
    # Add notification here (email, Slack, etc.)
  fi
fi
