#!/bin/bash
#
# Annual Reports Tracker - Download 10-K filings for a company
#
# Usage: ./annual-reports.sh AAPL
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

TICKER=${1:?Usage: $0 TICKER}

echo "╔══════════════════════════════════════════════╗"
echo "║    Annual Reports (10-K) - $TICKER"
echo "╚══════════════════════════════════════════════╝"
echo ""

# Download last 5 years of 10-K filings
jbang edgar.java form10 \
  --ticker "$TICKER" \
  --type 10-K \
  --count 5 \
  --csv "${TICKER}_10K_filings.csv" \
  --verbose

echo ""
echo "Downloaded 10-K filings to: form10_filings/${TICKER}/10-K/"
echo "CSV summary: ${TICKER}_10K_filings.csv"
