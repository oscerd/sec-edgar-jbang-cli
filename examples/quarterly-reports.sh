#!/bin/bash
#
# Quarterly Reports Tracker - Download 10-Q filings for a company
#
# Usage: ./quarterly-reports.sh MSFT 2024
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

TICKER=${1:?Usage: $0 TICKER [YEAR]}
YEAR=${2:-$(date +%Y)}

echo "╔══════════════════════════════════════════════╗"
echo "║    Quarterly Reports (10-Q) - $TICKER"
echo "╚══════════════════════════════════════════════╝"
echo ""
echo "Year: $YEAR"
echo ""

# Download 10-Q filings for the specified year
jbang edgar.java form10 \
  --ticker "$TICKER" \
  --type 10-Q \
  --year "$YEAR" \
  --count 4 \
  --csv "${TICKER}_10Q_${YEAR}.csv" \
  --verbose

echo ""
echo "Downloaded 10-Q filings to: form10_filings/${TICKER}/10-Q/"
echo "CSV summary: ${TICKER}_10Q_${YEAR}.csv"
