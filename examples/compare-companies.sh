#!/bin/bash
#
# Compare Companies - Download latest 10-K for multiple companies
#
# Usage: ./compare-companies.sh AAPL MSFT GOOGL
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

if [ $# -lt 2 ]; then
  echo "Usage: $0 TICKER1 TICKER2 [TICKER3 ...]"
  echo "Example: $0 AAPL MSFT GOOGL"
  exit 1
fi

TICKERS=$(IFS=,; echo "$*")
OUTPUT_DIR="compare_$(date +%Y%m%d)"

echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Company Comparison - Latest 10-K"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "Companies: $TICKERS"
echo ""

# Download latest 10-K for all companies
jbang edgar.java form10 \
  --ticker "$TICKERS" \
  --type 10-K \
  --latest \
  --output "$OUTPUT_DIR" \
  --csv "$OUTPUT_DIR/comparison.csv" \
  --verbose

echo ""
echo "Downloaded to: $OUTPUT_DIR/"
echo "Summary: $OUTPUT_DIR/comparison.csv"
