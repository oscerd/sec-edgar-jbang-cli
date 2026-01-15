#!/bin/bash
#
# Company Filings - Download all recent SEC filings for a company
#
# Downloads Form 4, Form 8-K, and Form 10-K/10-Q
#
# Usage: ./company-filings.sh AAPL
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

TICKER=${1:?Usage: $0 TICKER}
OUTPUT_DIR="filings_${TICKER}_$(date +%Y%m%d)"

echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Complete Filings Download - $TICKER"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""

mkdir -p "$OUTPUT_DIR"

# 1. Latest 10-K and 10-Q reports
echo "📊 Downloading annual and quarterly reports..."
jbang edgar.java form10 \
  --ticker "$TICKER" \
  --count 5 \
  --output "$OUTPUT_DIR/form10" \
  --csv "$OUTPUT_DIR/${TICKER}_10K_10Q.csv"

echo ""

# 2. Recent 8-K material events (last 90 days)
echo "📰 Downloading material events (last 90 days)..."
jbang edgar.java form8k \
  --ticker "$TICKER" \
  --last-days 90 \
  --output "$OUTPUT_DIR/form8k" \
  --csv "$OUTPUT_DIR/${TICKER}_8K.csv" \
  --parse

echo ""

# 3. Recent insider trading (last 90 days)
echo "👔 Downloading insider trading (last 90 days)..."
jbang edgar.java form4 \
  --ticker "$TICKER" \
  --last-days 90 \
  --output "$OUTPUT_DIR/form4" \
  --csv "$OUTPUT_DIR/${TICKER}_form4.csv" \
  --parse

echo ""
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Download Complete"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "All filings saved to: $OUTPUT_DIR/"
echo ""
echo "Files:"
echo "  - ${TICKER}_10K_10Q.csv  (Annual & Quarterly reports)"
echo "  - ${TICKER}_8K.csv       (Material events)"
echo "  - ${TICKER}_form4.csv    (Insider trading)"
