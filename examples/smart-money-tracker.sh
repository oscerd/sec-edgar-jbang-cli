#!/bin/bash
#
# Smart Money Tracker - Track top institutional investors
#
# Downloads and analyzes holdings from top hedge funds
# Includes complete fund composition from all XML files
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

OUTPUT_DIR="smart_money_$(date +%Y%m%d)"
FUNDS="Berkshire,Bridgewater,Citadel,ARK,Vanguard"

echo "╔══════════════════════════════════════════════════════════════╗"
echo "║           Smart Money Tracker                               ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "Tracking funds: $FUNDS"
echo "Output: $OUTPUT_DIR"
echo ""

# Download latest 13F holdings with all XML files for comprehensive data
jbang edgar.java form13f \
  --fund "$FUNDS" \
  --latest \
  --parse \
  --top 20 \
  --output "$OUTPUT_DIR" \
  --csv "$OUTPUT_DIR/all_holdings.csv" \
  --verbose

echo ""
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║           Analysis Complete                                  ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "📊 Results saved to: $OUTPUT_DIR/all_holdings.csv"
echo ""
echo "💡 Next steps:"
echo "   - Find common holdings: cat $OUTPUT_DIR/all_holdings.csv | cut -d',' -f3 | sort | uniq -c | sort -rn"
echo "   - Filter tech stocks: grep -E 'AAPL|MSFT|GOOGL' $OUTPUT_DIR/all_holdings.csv"
echo ""
