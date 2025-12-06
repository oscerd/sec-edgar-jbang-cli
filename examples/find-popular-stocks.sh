#!/bin/bash
#
# Find Popular Stocks - See which stocks multiple funds own
#
# Downloads holdings from top funds and finds overlap
# Uses complete fund composition from all XML files
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

TEMP_FILE="temp_holdings_$$.csv"
OUTPUT_FILE="popular_stocks_$(date +%Y%m%d).txt"

echo "╔══════════════════════════════════════════════════════════════╗"
echo "║           Find Popular Stocks Among Smart Money             ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""

# Download holdings from multiple funds (all XML files for complete data)
jbang edgar.java form13f \
  --fund "Berkshire,Bridgewater,Citadel,ARK,Vanguard,BlackRock" \
  --latest \
  --parse \
  --top 50 \
  --csv "$TEMP_FILE" \
  --verbose

echo ""
echo "Analyzing holdings for overlap..."
echo ""

# Find stocks owned by multiple funds
echo "Stocks Owned by Multiple Top Funds:" > "$OUTPUT_FILE"
echo "====================================" >> "$OUTPUT_FILE"
echo "" >> "$OUTPUT_FILE"

tail -n +2 "$TEMP_FILE" | cut -d',' -f3 | sort | uniq -c | sort -rn | head -30 >> "$OUTPUT_FILE"

echo ""
echo "Top 30 stocks owned by multiple funds:"
echo ""
cat "$OUTPUT_FILE"

echo ""
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║           Analysis Complete                                  ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "Full results saved to: $OUTPUT_FILE"
echo ""

# Cleanup
rm -f "$TEMP_FILE"
