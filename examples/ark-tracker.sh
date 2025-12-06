#!/bin/bash
#
# ARK Tracker - Track Cathie Wood's ARK Invest holdings
#
# Shows what ARK Innovation ETF is buying
# Downloads all XML files for complete fund composition
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        ARK Invest Holdings (Cathie Wood)                     ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""

# Get latest ARK 13F with all holdings from multiple XML files
jbang edgar.java form13f \
  --fund ARK \
  --latest \
  --parse \
  --top 50 \
  --csv "ark_holdings_$(date +%Y%m%d).csv" \
  --verbose

echo ""
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Analysis Complete                                     ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "ARK's top 50 holdings have been saved."
echo ""
echo "💡 ARK is known for:"
echo "   - Disruptive innovation stocks"
echo "   - High growth tech companies"
echo "   - Tesla is typically #1 holding"
echo ""
