#!/bin/bash
#
# Who Owns This Stock - See which institutional investors own a specific stock
#
# Usage: ./who-owns-stock.sh AAPL
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

TICKER=${1:?Usage: $0 TICKER}
TICKER_UPPER=$(echo "$TICKER" | tr '[:lower:]' '[:upper:]')

echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Who Owns $TICKER_UPPER?                                   "
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""

# Check major institutional holders across all their XML filings
jbang edgar.java form13f \
  --fund "Berkshire,Vanguard,BlackRock,ARK,Citadel,Bridgewater,Point72,Tiger" \
  --ticker "$TICKER_UPPER" \
  --latest \
  --parse \
  --verbose

echo ""
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Analysis Complete                                     ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "Showing which major funds hold $TICKER_UPPER"
echo ""
