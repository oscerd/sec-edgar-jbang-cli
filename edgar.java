///usr/bin/env jbang "$0" "$@" ; exit $?
//DEPS org.apache.httpcomponents.client5:httpclient5:5.3
//DEPS com.google.code.gson:gson:2.10.1
//DEPS org.apache.commons:commons-csv:1.10.0
//DEPS info.picocli:picocli:4.7.5

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * SEC EDGAR Unified CLI - Download Form 4 and Form 13F filings
 *
 * Usage:
 *   # Form 4 (Insider Trading)
 *   jbang edgar.java form4 --ticker AAPL --date 2024-12-04
 *   jbang edgar.java form4 --ticker AAPL,MSFT --last-days 7
 *
 *   # Form 13F (Institutional Holdings)
 *   jbang edgar.java form13f --fund Berkshire --latest --parse
 *   jbang edgar.java form13f --fund "Berkshire,ARK" --quarter 2024-Q3 --parse
 */
@Command(name = "edgar",
         mixinStandardHelpOptions = true,
         version = "edgar-cli 1.0",
         description = "SEC EDGAR CLI - Download Form 4 and Form 13F filings",
         subcommands = {
             EdgarCLI.Form4Command.class,
             EdgarCLI.Form13FCommand.class
         })
class EdgarCLI implements Callable<Integer> {

    public static void main(String... args) {
        int exitCode = new CommandLine(new EdgarCLI()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() {
        printBanner();
        System.out.println("Usage: edgar <command> [options]");
        System.out.println();
        System.out.println("Commands:");
        System.out.println("  form4    - Download Form 4 insider trading filings");
        System.out.println("  form13f  - Download Form 13F institutional holdings");
        System.out.println();
        System.out.println("Examples:");
        System.out.println("  edgar form4 --ticker AAPL --date 2024-12-04");
        System.out.println("  edgar form13f --fund Berkshire --latest --parse");
        System.out.println();
        System.out.println("Run 'edgar <command> --help' for command-specific options");
        return 0;
    }

    private void printBanner() {
        System.out.println("""
╔══════════════════════════════════════════════════════════════════════════╗
║                    SEC EDGAR Unified CLI (JBang)                        ║
║                                                                          ║
║  Form 4: Insider Trading  |  Form 13F: Institutional Holdings          ║
╚══════════════════════════════════════════════════════════════════════════╝
        """);
    }

    // ========================================================================
    // FORM 4 COMMAND - Insider Trading Filings
    // ========================================================================

    @Command(name = "form4",
             description = "Download Form 4 insider trading filings")
    static class Form4Command implements Callable<Integer> {

        @Option(names = {"-u", "--user-agent"},
                description = "User-Agent with email (required by SEC)",
                defaultValue = "${EDGAR_USER_AGENT:-EdgarCLI user@example.com}")
        private String userAgent;

        @Option(names = {"-o", "--output"},
                description = "Output directory",
                defaultValue = "form4_filings")
        private String outputDir;

        @Option(names = {"-d", "--date"},
                description = "Single date (YYYY-MM-DD)")
        private String date;

        @Option(names = {"-s", "--start"},
                description = "Start date (YYYY-MM-DD)")
        private String startDate;

        @Option(names = {"-e", "--end"},
                description = "End date (YYYY-MM-DD)")
        private String endDate;

        @Option(names = {"-t", "--ticker"},
                description = "Stock ticker(s), comma-separated",
                split = ",")
        private List<String> tickers;

        @Option(names = {"-c", "--cik"},
                description = "CIK number(s), comma-separated",
                split = ",")
        private List<String> ciks;

        @Option(names = {"-f", "--format"},
                description = "File format: xml, html, or both",
                defaultValue = "xml")
        private String format;

        @Option(names = {"-m", "--max"},
                description = "Maximum number of filings to download")
        private Integer maxFilings;

        @Option(names = {"-l", "--last-days"},
                description = "Download from last N days")
        private Integer lastDays;

        @Option(names = {"--list-only"},
                description = "List filings without downloading")
        private boolean listOnly;

        @Option(names = {"--csv"},
                description = "Output results to CSV file")
        private String csvOutput;

        @Option(names = {"--parse"},
                description = "Parse and display transaction details")
        private boolean parse;

        @Option(names = {"-v", "--verbose"},
                description = "Verbose output")
        private boolean verbose;

        @Override
        public Integer call() throws Exception {
            SECClient client = new SECClient(userAgent);

            if (!client.validateUserAgent()) {
                return 1;
            }

            // Determine date range
            String start, end;
            if (date != null) {
                start = end = date;
            } else if (lastDays != null) {
                LocalDate endDate = LocalDate.now().minusDays(1);
                LocalDate startDate = endDate.minusDays(lastDays - 1);
                start = startDate.format(DateTimeFormatter.ISO_LOCAL_DATE);
                end = endDate.format(DateTimeFormatter.ISO_LOCAL_DATE);
            } else if (startDate != null) {
                start = startDate;
                end = (endDate != null) ? endDate : startDate;
            } else {
                System.err.println("❌ Error: Must specify date(s)");
                System.err.println("   --date 2024-12-04");
                System.err.println("   --start 2024-12-01 --end 2024-12-04");
                System.err.println("   --last-days 7");
                return 1;
            }

            // Convert tickers to CIKs if needed
            List<String> targetCiks = new ArrayList<>();
            if (ciks != null) targetCiks.addAll(ciks);
            if (tickers != null && !tickers.isEmpty()) {
                System.out.println("🔍 Looking up CIKs for tickers: " + String.join(", ", tickers));
                Map<String, String> tickerToCik = client.loadTickerToCikMapping();
                for (String ticker : tickers) {
                    String cik = tickerToCik.get(ticker.toUpperCase());
                    if (cik != null) {
                        targetCiks.add(cik);
                        if (verbose) System.out.println("   " + ticker + " -> CIK " + cik);
                    } else {
                        System.err.println("⚠️  Warning: Ticker '" + ticker + "' not found");
                    }
                }
            }

            System.out.println("\n" + "=".repeat(80));
            System.out.println("Form 4 Configuration:");
            System.out.println("  Date Range: " + start + " to " + end);
            System.out.println("  Filter: " + (targetCiks.isEmpty() ? "ALL companies" : targetCiks.size() + " company/companies"));
            System.out.println("  Format: " + format.toUpperCase());
            System.out.println("  Output: " + outputDir);
            if (maxFilings != null) System.out.println("  Max Filings: " + maxFilings);
            System.out.println("=".repeat(80) + "\n");

            List<Form4Filing> allFilings = client.collectForm4Filings(start, end, targetCiks, verbose);

            if (allFilings.isEmpty()) {
                System.out.println("ℹ️  No Form 4 filings found");
                return 0;
            }

            System.out.println("📊 Found " + allFilings.size() + " Form 4 filing(s)");

            if (maxFilings != null && allFilings.size() > maxFilings) {
                System.out.println("   Limiting to " + maxFilings + " filings");
                allFilings = allFilings.subList(0, maxFilings);
            }

            if (listOnly) {
                listForm4Filings(allFilings);
            } else {
                System.out.println("\n📥 Downloading filings...\n");
                int downloaded = client.downloadForm4Filings(allFilings, outputDir, format, verbose);
                client.createForm4Index(allFilings, outputDir);

                System.out.println("\n" + "=".repeat(80));
                System.out.println("✅ Download Complete!");
                System.out.println("=".repeat(80));
                System.out.println("📊 Summary:");
                System.out.println("   Files downloaded: " + downloaded);
                System.out.println("   Output directory: " + outputDir);
                System.out.println("   Index file: " + outputDir + "/filings_index.csv");
                System.out.println("=".repeat(80));

                if (parse) {
                    parseAndDisplayForm4Transactions(client, allFilings, outputDir, csvOutput);
                }
            }

            if (csvOutput != null && !parse) {
                exportForm4ToCSV(allFilings, csvOutput);
            }

            client.close();
            return 0;
        }

        private void listForm4Filings(List<Form4Filing> filings) {
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Form 4 Filings:");
            System.out.println("=".repeat(80));
            for (int i = 0; i < filings.size(); i++) {
                Form4Filing f = filings.get(i);
                System.out.printf("%4d. %-50s CIK: %s Date: %s%n",
                        i + 1, truncate(f.companyName, 50), f.cik, f.filingDate);
            }
            System.out.println("=".repeat(80));
        }

        private void exportForm4ToCSV(List<Form4Filing> filings, String filename) throws IOException {
            try (FileWriter fw = new FileWriter(filename);
                 CSVPrinter csv = new CSVPrinter(fw, CSVFormat.DEFAULT.withHeader(
                         "CIK", "Company", "Filing Date", "Accession Number"))) {
                for (Form4Filing f : filings) {
                    csv.printRecord(f.cik, f.companyName, f.filingDate, f.accessionNumber);
                }
            }
        }

        private void parseAndDisplayForm4Transactions(SECClient client, List<Form4Filing> filings,
                                                       String outputDir, String csvOutput) throws Exception {
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Insider Trading Transactions:");
            System.out.println("=".repeat(80));

            List<Form4Transaction> allTransactions = new ArrayList<>();

            for (Form4Filing filing : filings) {
                List<Form4Transaction> transactions = client.parseForm4Filing(filing, outputDir);
                allTransactions.addAll(transactions);
            }

            if (allTransactions.isEmpty()) {
                System.out.println("No transactions found in the filings.");
                return;
            }

            // Display summary table
            System.out.println(String.format("\n%-10s %-30s %-25s %-8s %-8s %12s %-8s",
                    "Ticker", "Company", "Insider", "Code", "Type", "Shares", "Price"));
            System.out.println("-".repeat(110));

            for (Form4Transaction txn : allTransactions) {
                System.out.printf("%-10s %-30s %-25s %-8s %-8s %,12.0f $%7.2f%n",
                        truncate(txn.ticker, 10),
                        truncate(txn.companyName, 30),
                        truncate(txn.reportingOwner, 25),
                        truncate(txn.transactionCode, 8),
                        truncate(txn.transactionType, 8),
                        txn.shares,
                        txn.pricePerShare);
            }

            System.out.println("=".repeat(80));
            System.out.println("Total Transactions: " + allTransactions.size());

            // Export to CSV if requested
            if (csvOutput != null) {
                exportForm4TransactionsToCSV(allTransactions, csvOutput);
                System.out.println("💾 Transactions exported to: " + csvOutput);
            }
        }

        private void exportForm4TransactionsToCSV(List<Form4Transaction> transactions, String filename) throws IOException {
            try (FileWriter fw = new FileWriter(filename);
                 CSVPrinter csv = new CSVPrinter(fw, CSVFormat.DEFAULT.withHeader(
                         "Ticker", "Company", "Insider", "Title", "Transaction Code",
                         "Transaction Type", "Shares", "Price", "Date"))) {
                for (Form4Transaction txn : transactions) {
                    csv.printRecord(txn.ticker, txn.companyName, txn.reportingOwner,
                                   txn.reportingOwnerTitle, txn.transactionCode,
                                   txn.transactionType, txn.shares, txn.pricePerShare, txn.transactionDate);
                }
            }
        }
    }

    // ========================================================================
    // FORM 13F COMMAND - Institutional Holdings
    // ========================================================================

    @Command(name = "form13f",
             description = "Download Form 13F institutional holdings filings")
    static class Form13FCommand implements Callable<Integer> {

        @Option(names = {"-u", "--user-agent"},
                description = "User-Agent with email (required by SEC)",
                defaultValue = "${EDGAR_USER_AGENT:-EdgarCLI user@example.com}")
        private String userAgent;

        @Option(names = {"-o", "--output"},
                description = "Output directory",
                defaultValue = "form13f_filings")
        private String outputDir;

        @Option(names = {"-c", "--cik"},
                description = "CIK number(s) of fund(s), comma-separated",
                split = ",")
        private List<String> ciks;

        @Option(names = {"-f", "--fund"},
                description = "Fund name(s), comma-separated (e.g., Berkshire,ARK)",
                split = ",")
        private List<String> fundNames;

        @Option(names = {"-q", "--quarter"},
                description = "Quarter (YYYY-Q1, YYYY-Q2, YYYY-Q3, YYYY-Q4)")
        private String quarter;

        @Option(names = {"-t", "--ticker"},
                description = "Show which funds own this ticker")
        private String ticker;

        @Option(names = {"--latest"},
                description = "Download latest available 13F")
        private boolean latest;

        @Option(names = {"--list-only"},
                description = "List filings without downloading")
        private boolean listOnly;

        @Option(names = {"--parse"},
                description = "Parse and display holdings")
        private boolean parse;

        @Option(names = {"--csv"},
                description = "Export holdings to CSV file")
        private String csvOutput;

        @Option(names = {"--top"},
                description = "Show top N holdings by value",
                defaultValue = "10")
        private int topN;

        @Option(names = {"--min-value"},
                description = "Minimum position value in dollars")
        private Long minValue;

        @Option(names = {"-v", "--verbose"},
                description = "Verbose output")
        private boolean verbose;

        @Override
        public Integer call() throws Exception {
            SECClient client = new SECClient(userAgent);

            if (!client.validateUserAgent()) {
                return 1;
            }

            // Resolve fund names to CIKs
            List<String> targetCiks = new ArrayList<>();
            if (ciks != null) targetCiks.addAll(ciks);
            if (fundNames != null && !fundNames.isEmpty()) {
                for (String name : fundNames) {
                    String cik = resolveFundName(name);
                    if (cik != null) {
                        targetCiks.add(cik);
                        if (verbose) System.out.println("✓ Resolved '" + name + "' to CIK " + cik);
                    } else {
                        System.err.println("⚠️  Warning: Unknown fund '" + name + "'");
                    }
                }
            }

            if (targetCiks.isEmpty()) {
                System.err.println("❌ Error: Must specify fund(s) via --cik or --fund");
                System.err.println("\nPopular funds:");
                System.err.println("  --fund Berkshire     (Warren Buffett)");
                System.err.println("  --fund ARK           (Cathie Wood)");
                System.err.println("  --fund Bridgewater   (Ray Dalio)");
                System.err.println("  --fund Citadel       (Ken Griffin)");
                return 1;
            }

            String targetQuarter = latest ? getLatestQuarter() :
                                  (quarter != null ? quarter : getPreviousQuarter());

            System.out.println("\n" + "=".repeat(80));
            System.out.println("Form 13F Configuration:");
            System.out.println("  Funds: " + targetCiks.size() + " fund(s)");
            System.out.println("  Quarter: " + targetQuarter);
            if (ticker != null) System.out.println("  Filter: Positions in " + ticker);
            System.out.println("  Output: " + outputDir);
            System.out.println("=".repeat(80) + "\n");

            List<Form13FFiling> filings = new ArrayList<>();
            for (String cik : targetCiks) {
                Form13FFiling filing = client.get13FFiling(cik, targetQuarter, verbose);
                if (filing != null) filings.add(filing);
            }

            if (filings.isEmpty()) {
                System.out.println("ℹ️  No 13F filings found");
                return 0;
            }

            System.out.println("📊 Found " + filings.size() + " Form 13F filing(s)");

            if (listOnly) {
                listForm13FFilings(filings);
            } else {
                client.downloadForm13FFilings(filings, outputDir, verbose);
                if (parse) {
                    parseAndDisplayFilings(client, filings, ticker, minValue, topN, csvOutput);
                }
            }

            client.close();
            return 0;
        }

        private String resolveFundName(String name) {
            Map<String, String> KNOWN_FUNDS = Map.ofEntries(
                Map.entry("BERKSHIRE", "0001067983"),
                Map.entry("BRIDGEWATER", "0001350694"),
                Map.entry("CITADEL", "0001423053"),
                Map.entry("VANGUARD", "0000102909"),
                Map.entry("BLACKROCK", "0001086364"),
                Map.entry("ARK", "0001649339"),
                Map.entry("RENAISSANCE", "0001037389"),
                Map.entry("POINT72", "0001603466"),
                Map.entry("TIGER", "0001167483"),
                Map.entry("SOROS", "0001029160")
            );

            String upper = name.toUpperCase();
            if (KNOWN_FUNDS.containsKey(upper)) return KNOWN_FUNDS.get(upper);

            for (Map.Entry<String, String> entry : KNOWN_FUNDS.entrySet()) {
                if (entry.getKey().contains(upper) || upper.contains(entry.getKey())) {
                    return entry.getValue();
                }
            }
            return null;
        }

        private String getLatestQuarter() {
            LocalDate now = LocalDate.now();
            int year = now.getYear();
            int month = now.getMonthValue();
            int quarter = ((month - 1) / 3) + 1;

            if (month % 3 <= 1) {
                quarter -= 2;
                if (quarter <= 0) { quarter += 4; year -= 1; }
            } else {
                quarter -= 1;
                if (quarter <= 0) { quarter = 4; year -= 1; }
            }
            return year + "-Q" + quarter;
        }

        private String getPreviousQuarter() { return getLatestQuarter(); }

        private void listForm13FFilings(List<Form13FFiling> filings) {
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Form 13F Filings:");
            System.out.println("=".repeat(80));
            for (int i = 0; i < filings.size(); i++) {
                Form13FFiling f = filings.get(i);
                System.out.printf("%2d. %-50s %s (Filed: %s)%n",
                        i + 1, truncate(f.fundName, 50), f.quarter, f.filingDate);
            }
            System.out.println("=".repeat(80));
        }

        private void parseAndDisplayFilings(SECClient client, List<Form13FFiling> filings,
                                            String ticker, Long minValue, int topN, String csvOutput)
                throws Exception {
            System.out.println("\n" + "=".repeat(80));
            System.out.println("Holdings Analysis:");
            System.out.println("=".repeat(80));

            List<HoldingRecord> allHoldings = new ArrayList<>();

            for (Form13FFiling filing : filings) {
                if (filing.xmlPath == null && (filing.xmlPaths == null || filing.xmlPaths.isEmpty())) {
                    continue;
                }

                System.out.println("\n📊 " + filing.fundName + " - " + filing.quarter);
                System.out.println("-".repeat(80));

                // Parse all XML files for comprehensive holdings
                List<Holding> holdings = client.parseAllXMLFiles(filing);

                if (ticker != null) {
                    holdings = holdings.stream()
                            .filter(h -> ticker.equalsIgnoreCase(h.ticker))
                            .collect(Collectors.toList());
                }

                if (minValue != null) {
                    holdings = holdings.stream()
                            .filter(h -> h.value >= minValue)
                            .collect(Collectors.toList());
                }

                holdings.sort((a, b) -> Long.compare(b.value, a.value));

                int limit = Math.min(topN, holdings.size());
                long totalValue = holdings.stream().mapToLong(h -> h.value).sum();

                System.out.println("Total Holdings: " + holdings.size());
                System.out.println("Total Value: $" + formatMoney(totalValue));
                System.out.println("\nTop " + limit + " Positions:");
                System.out.println(String.format("%-6s %-35s %15s %12s",
                        "Rank", "Name", "Value", "Shares"));
                System.out.println("-".repeat(80));

                for (int i = 0; i < limit; i++) {
                    Holding h = holdings.get(i);
                    System.out.printf("%4d. %-35s %15s %,12d%n",
                            i + 1, truncate(h.name, 35),
                            "$" + formatMoney(h.value), h.shares);
                    allHoldings.add(new HoldingRecord(filing.fundName, h));
                }
            }

            if (csvOutput != null) {
                exportHoldingsToCSV(allHoldings, csvOutput);
                System.out.println("\n💾 Holdings exported to: " + csvOutput);
            }

            System.out.println("=".repeat(80));
        }

        private void exportHoldingsToCSV(List<HoldingRecord> holdings, String filename) throws IOException {
            try (FileWriter fw = new FileWriter(filename);
                 CSVPrinter csv = new CSVPrinter(fw, CSVFormat.DEFAULT.withHeader(
                         "Fund", "Company", "Ticker", "CUSIP", "Shares", "Value"))) {
                for (HoldingRecord hr : holdings) {
                    csv.printRecord(hr.fundName, hr.holding.name, hr.holding.ticker,
                                   hr.holding.cusip, hr.holding.shares, hr.holding.value);
                }
            }
        }
    }

    // ========================================================================
    // SHARED CLIENT AND UTILITIES
    // ========================================================================

    static class SECClient {
        private static final String BASE_URL = "https://data.sec.gov";
        private static final String SEC_URL = "https://www.sec.gov";
        private static final int RATE_LIMIT_MS = 110;

        private final String userAgent;
        private final CloseableHttpClient httpClient;
        private final Gson gson;

        SECClient(String userAgent) {
            this.userAgent = userAgent;
            this.httpClient = HttpClients.createDefault();
            this.gson = new Gson();
        }

        boolean validateUserAgent() {
            if (!userAgent.contains("@")) {
                System.err.println("❌ Error: User-Agent must include email (required by SEC)");
                System.err.println("   Set: export EDGAR_USER_AGENT='YourCompany you@email.com'");
                return false;
            }
            return true;
        }

        String makeRequest(String url) throws Exception {
            Thread.sleep(RATE_LIMIT_MS);
            HttpGet request = new HttpGet(url);
            request.setHeader("User-Agent", userAgent);
            request.setHeader("Accept-Encoding", "gzip, deflate");

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                int status = response.getCode();
                if (status != 200) throw new IOException("HTTP " + status + " for " + url);
                return EntityUtils.toString(response.getEntity());
            }
        }

        Map<String, String> loadTickerToCikMapping() throws Exception {
            String url = SEC_URL + "/files/company_tickers.json";
            String json = makeRequest(url);
            JsonObject data = gson.fromJson(json, JsonObject.class);

            Map<String, String> map = new HashMap<>();
            for (String key : data.keySet()) {
                JsonObject item = data.getAsJsonObject(key);
                String ticker = item.get("ticker").getAsString().toUpperCase();
                String cik = String.format("%010d", item.get("cik_str").getAsLong());
                map.put(ticker, cik);
            }
            return map;
        }

        List<Form4Filing> collectForm4Filings(String start, String end, List<String> filterCiks,
                                               boolean verbose) throws Exception {
            LocalDate startDate = LocalDate.parse(start);
            LocalDate endDate = LocalDate.parse(end);
            LocalDate current = startDate;

            List<Form4Filing> allFilings = new ArrayList<>();
            Set<String> filterSet = filterCiks.isEmpty() ? Collections.emptySet() :
                    new HashSet<>(filterCiks.stream()
                            .map(c -> String.format("%010d", Long.parseLong(c)))
                            .collect(Collectors.toList()));

            while (!current.isAfter(endDate)) {
                String dateStr = current.format(DateTimeFormatter.ISO_LOCAL_DATE);
                if (verbose) System.out.println("📅 Fetching filings for " + dateStr + "...");

                List<Form4Filing> dayFilings = getForm4FilingsForDate(dateStr);

                if (!filterSet.isEmpty()) {
                    dayFilings = dayFilings.stream()
                            .filter(f -> filterSet.contains(f.cik))
                            .collect(Collectors.toList());
                }

                allFilings.addAll(dayFilings);
                if (verbose && !dayFilings.isEmpty()) {
                    System.out.println("   Found " + dayFilings.size() + " filing(s)");
                }

                current = current.plusDays(1);
            }

            return allFilings;
        }

        List<Form4Filing> getForm4FilingsForDate(String date) throws Exception {
            LocalDate d = LocalDate.parse(date);
            int year = d.getYear();
            int quarter = (d.getMonthValue() - 1) / 3 + 1;
            String dateStr = d.format(DateTimeFormatter.ofPattern("yyyyMMdd"));

            String url = String.format("%s/Archives/edgar/daily-index/%d/QTR%d/master.%s.idx",
                    SEC_URL, year, quarter, dateStr);

            String content;
            try {
                content = makeRequest(url);
            } catch (IOException e) {
                if (e.getMessage().contains("404")) return new ArrayList<>();
                throw e;
            }

            List<Form4Filing> filings = new ArrayList<>();
            String[] lines = content.split("\n");
            boolean inData = false;

            for (String line : lines) {
                if (line.startsWith("CIK|Company Name|Form Type|Date Filed|File Name")) {
                    inData = true;
                    continue;
                }
                if (!inData || line.trim().isEmpty()) continue;

                String[] parts = line.split("\\|");
                if (parts.length >= 5 && "4".equals(parts[2].trim())) {
                    String cik = String.format("%010d", Long.parseLong(parts[0].trim()));
                    String company = parts[1].trim();
                    String filingDate = parts[3].trim();
                    String filename = parts[4].trim();
                    String accession = filename.substring(filename.lastIndexOf('/') + 1).replace(".txt", "");

                    filings.add(new Form4Filing(cik, company, filingDate, accession, filename));
                }
            }

            return filings;
        }

        int downloadForm4Filings(List<Form4Filing> filings, String outputDir, String format,
                                 boolean verbose) throws Exception {
            Path outPath = Paths.get(outputDir);
            Files.createDirectories(outPath);

            int downloaded = 0;
            for (int i = 0; i < filings.size(); i++) {
                Form4Filing filing = filings.get(i);
                System.out.printf("[%d/%d] %s - %s%n",
                        i + 1, filings.size(), truncate(filing.companyName, 40), filing.filingDate);

                try {
                    downloadForm4Filing(filing, outputDir, format, verbose);
                    downloaded++;
                } catch (Exception e) {
                    System.err.println("   ❌ Error: " + e.getMessage());
                }
            }

            return downloaded;
        }

        void downloadForm4Filing(Form4Filing filing, String outputDir, String format,
                                boolean verbose) throws Exception {
            String accessionNoDash = filing.accessionNumber.replace("-", "");
            String primaryDoc = getPrimaryDocument(filing.cik, filing.accessionNumber);

            Path dateDir = Paths.get(outputDir, filing.filingDate, filing.cik);
            Files.createDirectories(dateDir);

            String baseUrl = String.format("%s/Archives/edgar/data/%d/%s",
                    SEC_URL, Integer.parseInt(filing.cik), accessionNoDash);

            List<String> formats = new ArrayList<>();
            if ("xml".equals(format) || "both".equals(format)) formats.add("xml");
            if ("html".equals(format) || "both".equals(format)) formats.add("html");

            for (String fmt : formats) {
                String doc = "xml".equals(fmt) ? primaryDoc : accessionNoDash + "-index.html";
                String url = baseUrl + "/" + doc;
                Path filePath = dateDir.resolve(accessionNoDash + "." + fmt);

                String content = makeRequest(url);
                Files.writeString(filePath, content);

                if (verbose) System.out.println("   ✓ Saved: " + filePath);
            }
        }

        String getPrimaryDocument(String cik, String accession) {
            try {
                String accessionNoDash = accession.replace("-", "");
                String url = String.format("%s/Archives/edgar/data/%d/%s/%s.txt",
                        SEC_URL, Integer.parseInt(cik), accessionNoDash, accession);

                String content = makeRequest(url);
                Pattern pattern = Pattern.compile("<FILENAME>([^\\n<]+\\.xml)");
                Matcher matcher = pattern.matcher(content);
                if (matcher.find()) return matcher.group(1);
            } catch (Exception e) { }
            return "doc4.xml";
        }

        void createForm4Index(List<Form4Filing> filings, String outputDir) throws IOException {
            Path indexPath = Paths.get(outputDir, "filings_index.csv");
            boolean exists = Files.exists(indexPath);

            try (FileWriter fw = new FileWriter(indexPath.toFile(), true);
                 CSVPrinter csv = new CSVPrinter(fw, CSVFormat.DEFAULT)) {

                if (!exists) {
                    csv.printRecord("cik", "companyName", "filingDate", "accessionNumber");
                }

                for (Form4Filing f : filings) {
                    csv.printRecord(f.cik, f.companyName, f.filingDate, f.accessionNumber);
                }
            }

            System.out.println("\nIndex updated: " + indexPath);
        }

        Form13FFiling get13FFiling(String cik, String quarter, boolean verbose) throws Exception {
            cik = String.format("%010d", Long.parseLong(cik));
            String url = BASE_URL + "/submissions/CIK" + cik + ".json";

            if (verbose) System.out.println("📥 Fetching submissions for CIK " + cik + "...");

            String json = makeRequest(url);
            JsonObject data = gson.fromJson(json, JsonObject.class);

            String companyName = data.get("name").getAsString();
            JsonObject recentFilings = data.getAsJsonObject("filings").getAsJsonObject("recent");

            String[] qParts = quarter.split("-Q");
            int targetYear = Integer.parseInt(qParts[0]);
            int targetQuarter = Integer.parseInt(qParts[1]);

            int numFilings = recentFilings.getAsJsonArray("form").size();
            for (int i = 0; i < numFilings; i++) {
                String form = recentFilings.getAsJsonArray("form").get(i).getAsString();
                String filingDate = recentFilings.getAsJsonArray("filingDate").get(i).getAsString();
                String accession = recentFilings.getAsJsonArray("accessionNumber").get(i).getAsString();

                if (form.equals("13F-HR") || form.equals("13F-HR/A")) {
                    LocalDate date = LocalDate.parse(filingDate);
                    int fileYear = date.getYear();
                    int fileQuarter = ((date.getMonthValue() - 1) / 3) + 1;

                    if (fileQuarter == 1) {
                        fileQuarter = 4;
                        fileYear -= 1;
                    } else {
                        fileQuarter -= 1;
                    }

                    if (fileYear == targetYear && fileQuarter == targetQuarter) {
                        return new Form13FFiling(cik, companyName, quarter, filingDate, accession);
                    }
                }
            }

            System.out.println("⚠️  No 13F-HR filing found for " + companyName + " in " + quarter);
            return null;
        }

        void downloadForm13FFilings(List<Form13FFiling> filings, String outputDir, boolean verbose) throws Exception {
            Path outPath = Paths.get(outputDir);
            Files.createDirectories(outPath);

            System.out.println("\n📥 Downloading filings...\n");

            for (int i = 0; i < filings.size(); i++) {
                Form13FFiling filing = filings.get(i);
                System.out.printf("[%d/%d] %s - %s%n",
                        i + 1, filings.size(), truncate(filing.fundName, 40), filing.quarter);

                downloadForm13FFiling(filing, outputDir, verbose);
            }

            System.out.println("\n✅ Download complete!");
        }

        void downloadForm13FFiling(Form13FFiling filing, String outputDir, boolean verbose) throws Exception {
            String accessionNoDash = filing.accessionNumber.replace("-", "");
            Path fundDir = Paths.get(outputDir, filing.quarter, filing.cik);
            Files.createDirectories(fundDir);

            String baseUrl = String.format("%s/Archives/edgar/data/%d/%s",
                    SEC_URL, Integer.parseInt(filing.cik), accessionNoDash);

            // Get all documents from the filing
            List<String> allDocuments = getAllDocumentsFrom13F(filing.cik, filing.accessionNumber);

            if (verbose) {
                System.out.println("   Found " + allDocuments.size() + " document(s) in filing");
            }

            // Download all XML files
            List<String> xmlPaths = new ArrayList<>();
            for (String doc : allDocuments) {
                if (doc.toLowerCase().endsWith(".xml")) {
                    String url = baseUrl + "/" + doc;
                    // Clean up document name for file path
                    String fileName = doc.replace("/", "_");
                    Path xmlPath = fundDir.resolve(fileName);

                    try {
                        String content = makeRequest(url);
                        Files.writeString(xmlPath, content);
                        xmlPaths.add(xmlPath.toString());

                        if (verbose) System.out.println("   ✓ Saved: " + fileName);
                    } catch (Exception e) {
                        if (verbose) System.err.println("   ⚠️  Could not download " + doc);
                    }
                }
            }

            // Also download the complete text filing for reference
            String txtUrl = String.format("%s/Archives/edgar/data/%d/%s/%s.txt",
                    SEC_URL, Integer.parseInt(filing.cik), accessionNoDash, filing.accessionNumber);
            Path txtPath = fundDir.resolve("complete_submission.txt");
            try {
                String content = makeRequest(txtUrl);
                Files.writeString(txtPath, content);
                if (verbose) System.out.println("   ✓ Saved: complete_submission.txt");
            } catch (Exception e) {
                // Not critical
            }

            // Set the primary XML path for parsing (prefer informationTable.xml)
            filing.xmlPaths = xmlPaths;
            for (String path : xmlPaths) {
                if (path.toLowerCase().contains("informationtable")) {
                    filing.xmlPath = path;
                    break;
                }
            }
            if (filing.xmlPath == null && !xmlPaths.isEmpty()) {
                filing.xmlPath = xmlPaths.get(0);
            }
        }

        List<String> getAllDocumentsFrom13F(String cik, String accession) throws Exception {
            String accessionNoDash = accession.replace("-", "");
            String url = String.format("%s/Archives/edgar/data/%d/%s/%s.txt",
                    SEC_URL, Integer.parseInt(cik), accessionNoDash, accession);

            String content = makeRequest(url);

            List<String> documents = new ArrayList<>();
            Pattern pattern = Pattern.compile("<FILENAME>([^\\n<]+)");
            Matcher matcher = pattern.matcher(content);

            while (matcher.find()) {
                String filename = matcher.group(1).trim();
                documents.add(filename);
            }

            return documents;
        }

        String findPrimaryDocument13F(String cik, String accession) throws Exception {
            List<String> docs = getAllDocumentsFrom13F(cik, accession);

            // Prefer informationTable.xml
            for (String doc : docs) {
                if (doc.toLowerCase().contains("informationtable") && doc.endsWith(".xml")) {
                    return doc;
                }
            }

            // Then any primary_doc.xml
            for (String doc : docs) {
                if (doc.toLowerCase().contains("primary_doc") && doc.endsWith(".xml")) {
                    return doc;
                }
            }

            // Then any XML file
            for (String doc : docs) {
                if (doc.endsWith(".xml")) {
                    return doc;
                }
            }

            return "primary_doc.xml";
        }

        List<Holding> parseInformationTable(String xmlPath) throws Exception {
            List<Holding> holdings = new ArrayList<>();

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new File(xmlPath));

            NodeList infoTableNodes = doc.getElementsByTagName("infoTable");

            for (int i = 0; i < infoTableNodes.getLength(); i++) {
                Element infoTable = (Element) infoTableNodes.item(i);

                String name = getTagValue(infoTable, "nameOfIssuer");
                String ticker = getTagValue(infoTable, "titleOfClass");
                String cusip = getTagValue(infoTable, "cusip");
                long shares = getTagLong(infoTable, "sshPrnamt");
                long value = getTagLong(infoTable, "value") * 1000; // Value is in thousands

                // Get voting authority info (optional)
                String soleVoting = getTagValue(infoTable, "Sole");
                String sharedVoting = getTagValue(infoTable, "Shared");
                String noVoting = getTagValue(infoTable, "None");

                // Get investment discretion
                String investmentDiscretion = getTagValue(infoTable, "investmentDiscretion");

                holdings.add(new Holding(name, ticker, cusip, shares, value));
            }

            return holdings;
        }

        List<Holding> parseAllXMLFiles(Form13FFiling filing) throws Exception {
            List<Holding> allHoldings = new ArrayList<>();
            Set<String> seenCusips = new HashSet<>();

            if (filing.xmlPaths == null || filing.xmlPaths.isEmpty()) {
                if (filing.xmlPath != null) {
                    return parseInformationTable(filing.xmlPath);
                }
                return allHoldings;
            }

            // Parse all XML files and deduplicate by CUSIP
            for (String xmlPath : filing.xmlPaths) {
                try {
                    List<Holding> holdings = parseInformationTable(xmlPath);
                    for (Holding h : holdings) {
                        if (!seenCusips.contains(h.cusip)) {
                            allHoldings.add(h);
                            seenCusips.add(h.cusip);
                        }
                    }
                } catch (Exception e) {
                    // Skip files that can't be parsed
                }
            }

            return allHoldings;
        }

        String getTagValue(Element element, String tagName) {
            NodeList nodeList = element.getElementsByTagName(tagName);
            if (nodeList.getLength() > 0) {
                Node node = nodeList.item(0);
                if (node != null && node.getFirstChild() != null) {
                    return node.getFirstChild().getNodeValue();
                }
            }
            return "";
        }

        long getTagLong(Element element, String tagName) {
            String value = getTagValue(element, tagName);
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        double getTagDouble(Element element, String tagName) {
            String value = getTagValue(element, tagName);
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }

        String getNestedValue(Element element, String tagName) {
            // For Form 4 XML which uses nested <value> tags
            NodeList nodes = element.getElementsByTagName(tagName);
            if (nodes.getLength() > 0) {
                Element tagElement = (Element) nodes.item(0);
                NodeList valueNodes = tagElement.getElementsByTagName("value");
                if (valueNodes.getLength() > 0 && valueNodes.item(0).getFirstChild() != null) {
                    return valueNodes.item(0).getFirstChild().getNodeValue().trim();
                }
            }
            return "";
        }

        double getNestedDouble(Element element, String tagName) {
            String value = getNestedValue(element, tagName);
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }

        List<Form4Transaction> parseForm4Filing(Form4Filing filing, String outputDir) throws Exception {
            List<Form4Transaction> transactions = new ArrayList<>();

            // Construct path to XML file
            String accessionNoDash = filing.accessionNumber.replace("-", "");
            Path xmlPath = Paths.get(outputDir, filing.filingDate, filing.cik, accessionNoDash + ".xml");

            if (!Files.exists(xmlPath)) {
                return transactions; // File not found, return empty list
            }

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlPath.toFile());

            // Get issuer ticker (if available)
            String ticker = "";
            NodeList issuerTradingSymbol = doc.getElementsByTagName("issuerTradingSymbol");
            if (issuerTradingSymbol.getLength() > 0) {
                Node node = issuerTradingSymbol.item(0);
                if (node != null && node.getFirstChild() != null) {
                    ticker = node.getFirstChild().getNodeValue();
                }
            }

            // Get reporting owner info
            String reportingOwner = "";
            String reportingOwnerTitle = "";
            NodeList reportingOwnerNodes = doc.getElementsByTagName("reportingOwner");
            if (reportingOwnerNodes.getLength() > 0) {
                Element ownerElement = (Element) reportingOwnerNodes.item(0);

                // Try to get name from rptOwnerName tag
                NodeList rptOwnerNameNodes = ownerElement.getElementsByTagName("rptOwnerName");
                if (rptOwnerNameNodes.getLength() > 0 && rptOwnerNameNodes.item(0).getFirstChild() != null) {
                    reportingOwner = rptOwnerNameNodes.item(0).getFirstChild().getNodeValue().trim();
                }

                // Try individual name if rptOwnerName is empty
                if (reportingOwner.isEmpty()) {
                    NodeList firstNameNodes = ownerElement.getElementsByTagName("firstName");
                    NodeList lastNameNodes = ownerElement.getElementsByTagName("lastName");
                    String firstName = "";
                    String lastName = "";

                    if (firstNameNodes.getLength() > 0 && firstNameNodes.item(0).getFirstChild() != null) {
                        firstName = firstNameNodes.item(0).getFirstChild().getNodeValue();
                    }
                    if (lastNameNodes.getLength() > 0 && lastNameNodes.item(0).getFirstChild() != null) {
                        lastName = lastNameNodes.item(0).getFirstChild().getNodeValue();
                    }
                    reportingOwner = (firstName + " " + lastName).trim();
                }

                // Get title/relationship
                NodeList relationshipNodes = ownerElement.getElementsByTagName("reportingOwnerRelationship");
                if (relationshipNodes.getLength() > 0) {
                    Element relElement = (Element) relationshipNodes.item(0);
                    List<String> titles = new ArrayList<>();
                    if ("1".equals(getTagValue(relElement, "isDirector"))) titles.add("Director");
                    if ("1".equals(getTagValue(relElement, "isOfficer"))) {
                        String officerTitle = getTagValue(relElement, "officerTitle");
                        titles.add(officerTitle.isEmpty() ? "Officer" : officerTitle);
                    }
                    if ("1".equals(getTagValue(relElement, "isTenPercentOwner"))) titles.add("10% Owner");
                    if ("1".equals(getTagValue(relElement, "isOther"))) titles.add("Other");
                    reportingOwnerTitle = String.join(", ", titles);
                }
            }

            // Parse non-derivative transactions
            NodeList nonDerivativeTransactions = doc.getElementsByTagName("nonDerivativeTransaction");
            for (int i = 0; i < nonDerivativeTransactions.getLength(); i++) {
                Element txnElement = (Element) nonDerivativeTransactions.item(i);

                String txnDate = getNestedValue(txnElement, "transactionDate");
                String txnCode = getNestedValue(txnElement, "transactionCode");
                double shares = getNestedDouble(txnElement, "transactionShares");
                double price = getNestedDouble(txnElement, "transactionPricePerShare");

                // Determine transaction type (A=Acquire, D=Dispose)
                String txnType = "";
                String acquiredDisposedCode = getNestedValue(txnElement, "transactionAcquiredDisposedCode");
                if ("A".equals(acquiredDisposedCode)) {
                    txnType = "Buy";
                } else if ("D".equals(acquiredDisposedCode)) {
                    txnType = "Sell";
                }

                transactions.add(new Form4Transaction(
                    ticker,
                    filing.companyName,
                    reportingOwner,
                    reportingOwnerTitle,
                    txnCode,
                    txnType,
                    shares,
                    price,
                    txnDate,
                    filing.cik
                ));
            }

            // Parse derivative transactions
            NodeList derivativeTransactions = doc.getElementsByTagName("derivativeTransaction");
            for (int i = 0; i < derivativeTransactions.getLength(); i++) {
                Element txnElement = (Element) derivativeTransactions.item(i);

                String txnDate = getNestedValue(txnElement, "transactionDate");
                String txnCode = getNestedValue(txnElement, "transactionCode");
                double shares = getNestedDouble(txnElement, "transactionShares");
                double price = getNestedDouble(txnElement, "transactionPricePerShare");

                // Determine transaction type
                String txnType = "";
                String acquiredDisposedCode = getNestedValue(txnElement, "transactionAcquiredDisposedCode");
                if ("A".equals(acquiredDisposedCode)) {
                    txnType = "Buy";
                } else if ("D".equals(acquiredDisposedCode)) {
                    txnType = "Sell";
                }

                // Get security title for derivatives (options, etc.)
                String securityTitle = getNestedValue(txnElement, "securityTitle");

                transactions.add(new Form4Transaction(
                    ticker,
                    filing.companyName + (securityTitle.isEmpty() ? "" : " (" + securityTitle + ")"),
                    reportingOwner,
                    reportingOwnerTitle,
                    txnCode,
                    txnType,
                    shares,
                    price,
                    txnDate,
                    filing.cik
                ));
            }

            return transactions;
        }

        void close() throws IOException {
            httpClient.close();
        }
    }

    // ========================================================================
    // DATA MODELS
    // ========================================================================

    static class Form4Filing {
        String cik;
        String companyName;
        String filingDate;
        String accessionNumber;
        String filename;

        Form4Filing(String cik, String companyName, String filingDate,
                   String accessionNumber, String filename) {
            this.cik = cik;
            this.companyName = companyName;
            this.filingDate = filingDate;
            this.accessionNumber = accessionNumber;
            this.filename = filename;
        }
    }

    static class Form4Transaction {
        String ticker;
        String companyName;
        String reportingOwner;
        String reportingOwnerTitle;
        String transactionCode;
        String transactionType;
        double shares;
        double pricePerShare;
        String transactionDate;
        String cik;

        Form4Transaction(String ticker, String companyName, String reportingOwner,
                        String reportingOwnerTitle, String transactionCode, String transactionType,
                        double shares, double pricePerShare, String transactionDate, String cik) {
            this.ticker = ticker;
            this.companyName = companyName;
            this.reportingOwner = reportingOwner;
            this.reportingOwnerTitle = reportingOwnerTitle;
            this.transactionCode = transactionCode;
            this.transactionType = transactionType;
            this.shares = shares;
            this.pricePerShare = pricePerShare;
            this.transactionDate = transactionDate;
            this.cik = cik;
        }
    }

    static class Form13FFiling {
        String cik;
        String fundName;
        String quarter;
        String filingDate;
        String accessionNumber;
        String xmlPath;
        List<String> xmlPaths;

        Form13FFiling(String cik, String fundName, String quarter, String filingDate, String accessionNumber) {
            this.cik = cik;
            this.fundName = fundName;
            this.quarter = quarter;
            this.filingDate = filingDate;
            this.accessionNumber = accessionNumber;
            this.xmlPaths = new ArrayList<>();
        }
    }

    static class Holding {
        String name;
        String ticker;
        String cusip;
        long shares;
        long value;

        Holding(String name, String ticker, String cusip, long shares, long value) {
            this.name = name;
            this.ticker = ticker;
            this.cusip = cusip;
            this.shares = shares;
            this.value = value;
        }
    }

    static class HoldingRecord {
        String fundName;
        Holding holding;

        HoldingRecord(String fundName, Holding holding) {
            this.fundName = fundName;
            this.holding = holding;
        }
    }

    // ========================================================================
    // UTILITIES
    // ========================================================================

    static String truncate(String str, int length) {
        if (str == null) return "";
        return str.length() <= length ? str : str.substring(0, length - 3) + "...";
    }

    static String formatMoney(long amount) {
        if (amount >= 1_000_000_000) {
            return String.format("%.2fB", amount / 1_000_000_000.0);
        } else if (amount >= 1_000_000) {
            return String.format("%.2fM", amount / 1_000_000.0);
        } else if (amount >= 1_000) {
            return String.format("%.2fK", amount / 1_000.0);
        } else {
            return String.format("%,d", amount);
        }
    }
}
