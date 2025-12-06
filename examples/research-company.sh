#!/bin/bash
#
# Research Company - Download comprehensive Form 4 data
#
# Usage: ./research-company.sh AAPL 2024-01-01 2024-12-31
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

TICKER=${1:?Usage: $0 TICKER START_DATE END_DATE}
START_DATE=${2:?Usage: $0 TICKER START_DATE END_DATE}
END_DATE=${3:?Usage: $0 TICKER START_DATE END_DATE}

OUTPUT_DIR="research_${TICKER}_$(date +%Y%m%d)"

echo "╔══════════════════════════════════════════════╗"
echo "║    Form 4 Research - $TICKER"
echo "╚══════════════════════════════════════════════╝"
echo ""
echo "Period: $START_DATE to $END_DATE"
echo "Output: $OUTPUT_DIR"
echo ""

# First, list filings to see count
echo "Checking filing count..."
jbang edgar.java form4 \
  --ticker "$TICKER" \
  --start "$START_DATE" \
  --end "$END_DATE" \
  --list-only

echo ""
read -p "Proceed with download? (y/n) " -n 1 -r
echo ""

if [[ $REPLY =~ ^[Yy]$ ]]; then
  jbang edgar.java form4 \
    --ticker "$TICKER" \
    --start "$START_DATE" \
    --end "$END_DATE" \
    --output "$OUTPUT_DIR" \
    --csv "$OUTPUT_DIR/${TICKER}_filings.csv" \
    --format both \
    --verbose

  echo ""
  echo "✅ Research data downloaded to: $OUTPUT_DIR"
  echo "📊 CSV summary: $OUTPUT_DIR/${TICKER}_filings.csv"
fi
