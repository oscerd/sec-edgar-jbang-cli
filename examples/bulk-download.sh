#!/bin/bash
#
# Bulk Download - Download Form 4s for multiple companies
#
# Downloads last 30 days for a list of tickers
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

# Tech giants
TECH_GIANTS="AAPL,MSFT,GOOGL,AMZN,META"

# Semiconductor
SEMICONDUCTORS="NVDA,AMD,INTC,TSM,AVGO"

# EV/Auto
EV_AUTO="TSLA,F,GM,RIVN,LCID"

echo "╔══════════════════════════════════════════════╗"
echo "║    Bulk Download - Last 30 Days              ║"
echo "╚══════════════════════════════════════════════╝"
echo ""

# Download for each sector
download_sector() {
  local SECTOR=$1
  local TICKERS=$2
  local OUTPUT="bulk_download_${SECTOR}"

  echo "📥 Downloading $SECTOR sector..."
  echo "   Tickers: $TICKERS"

  jbang edgar.java form4 \
    --ticker "$TICKERS" \
    --last-days 30 \
    --output "$OUTPUT" \
    --csv "$OUTPUT/filings.csv" \
    --max 100 \
    --verbose

  echo ""
}

download_sector "tech" "$TECH_GIANTS"
download_sector "semiconductors" "$SEMICONDUCTORS"
download_sector "ev_auto" "$EV_AUTO"

echo "╔══════════════════════════════════════════════╗"
echo "║    Bulk Download Complete                    ║"
echo "╚══════════════════════════════════════════════╝"
echo ""
echo "Data organized in:"
echo "  - bulk_download_tech/"
echo "  - bulk_download_semiconductors/"
echo "  - bulk_download_ev_auto/"
