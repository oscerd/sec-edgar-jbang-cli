#!/bin/bash
#
# Quick Check - List filings without downloading
#
# Usage: ./quick-check.sh AAPL
#

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

TICKER=${1:-AAPL}
YESTERDAY=$(date -d "yesterday" +%Y-%m-%d 2>/dev/null || date -v-1d +%Y-%m-%d)

echo "Checking Form 4 filings for $TICKER on $YESTERDAY..."
echo ""

jbang edgar.java form4 \
  --ticker "$TICKER" \
  --date "$YESTERDAY" \
  --list-only

echo ""
echo "To download these filings, remove --list-only flag"
