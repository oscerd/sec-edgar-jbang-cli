#!/bin/bash
#
# Buffett Tracker - Track Warren Buffett's Berkshire Hathaway holdings
#
# Shows what stocks Berkshire owns and their values
# Now includes ALL XML files for complete fund composition
#

set -e

export EDGAR_USER_AGENT="MyCompany me@example.com"  # CHANGE THIS!

echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Warren Buffett's Portfolio (Berkshire Hathaway)      ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""

# Get latest Berkshire 13F with complete holdings from all XML files
jbang edgar.java form13f \
  --fund Berkshire \
  --latest \
  --parse \
  --top 30 \
  --csv "berkshire_holdings_$(date +%Y%m%d).csv" \
  --verbose

echo ""
echo "╔══════════════════════════════════════════════════════════════╗"
echo "║        Analysis Complete                                     ║"
echo "╚══════════════════════════════════════════════════════════════╝"
echo ""
echo "Warren Buffett's top 30 holdings have been saved."
echo ""
echo "💡 Want to see changes from last quarter?"
echo "   Download previous quarter and compare the CSVs"
echo ""
