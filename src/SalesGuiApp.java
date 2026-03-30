import javax.swing.*; //classes in building the gui
import javax.swing.table.DefaultTableModel; //manages data for the jtable
import java.awt.*; //for the layout(border,grid) and gui design
import java.io.*; // for reading the csv files eith buffer reader and file reader
import java.util.*; // for list,arraylist and map to store and process data
import java.util.List;
import java.util.stream.Collectors; //group salesby product and calculate the total revenue per product

public class SalesGuiApp extends JFrame {

    // --- Data Model ---
    // A Java record is used here to represent a single sale entry.
    // It stores date, category, product, units sold, and price.
    // The getTotal() method calculates revenue for that sale.
    public record Sale(String date, String category, String product, int units, double price) {
        public double getTotal() { return units * price; }
    }

    // --- GUI Components ---
    private final JTable table;                  // Table to display sales data
    private final DefaultTableModel tableModel;  // Model to manage table rows
    private final JLabel lblRevenue;             // Label to show total revenue
    private final JLabel lblTopProduct;          // Label to show top product
    private final JLabel lblPrediction;          // Label to show forecast

    // --- Constructor: Builds the GUI ---
    public SalesGuiApp() {
        setTitle("TrendAnalyzer - Sales Intelligence"); // Window title
        setSize(800, 500);                              // Window size
        setDefaultCloseOperation(EXIT_ON_CLOSE);        // Close app when window closes
        setLayout(new BorderLayout());                  // Layout manager

        // --- 1. Top Panel (Controls) ---
        JPanel topPanel = new JPanel();                 // Panel for buttons
        JButton btnLoad = new JButton("Upload Sales CSV"); // Button to load CSV
        topPanel.add(btnLoad);                          // Add button to panel
        add(topPanel, BorderLayout.NORTH);              // Place panel at top

        // --- 2. Center Panel (Data Table) ---
        String[] columns = {"Date", "Category", "Product", "Units", "Price", "Total"};
        tableModel = new DefaultTableModel(columns, 0); // Table model with column headers
        table = new JTable(tableModel);                 // JTable bound to model
        add(new JScrollPane(table), BorderLayout.CENTER); // Scrollable table in center

        // --- 3. Bottom Panel (Analytics Dashboard) ---
        JPanel statsPanel = new JPanel(new GridLayout(1, 3)); // Panel with 3 columns
        statsPanel.setBorder(BorderFactory.createTitledBorder("Live Insights")); // Title border

        lblRevenue = new JLabel("Total Revenue: $0.00");       // Revenue display
        lblTopProduct = new JLabel("Top Product: N/A");        // Top product display
        lblPrediction = new JLabel("Next Month Forecast: $0.00"); // Forecast display

        // Add labels to stats panel
        statsPanel.add(lblRevenue);
        statsPanel.add(lblTopProduct);
        statsPanel.add(lblPrediction);
        add(statsPanel, BorderLayout.SOUTH); // Place panel at bottom

        // --- 4. Logic Connection ---
        // When button is clicked, trigger file upload handler
        btnLoad.addActionListener(e -> handleFileUpload());
    }

    // --- File Upload Handler ---
    private void handleFileUpload() {
        JFileChooser fileChooser = new JFileChooser(); // File chooser dialog
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile(); // Get selected file
            processData(file);                         // Process CSV data
        }
    }

    // --- Process CSV Data ---
    private void processData(File file) {
        List<Sale> sales = new ArrayList<>();          // List to store sales
        tableModel.setRowCount(0);                     // Clear old table data

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line = br.readLine(); // Skip header line
            while ((line = br.readLine()) != null) {
                String[] v = line.split(","); // Split CSV line by commas
                Sale s = new Sale(v[0], v[1], v[2], Integer.parseInt(v[3]), Double.parseDouble(v[4]));
                sales.add(s); // Add sale to list

                // Add sale to GUI table
                tableModel.addRow(new Object[]{s.date(), s.category(), s.product(), s.units(), s.price(), s.getTotal()});
            }
            updateAnalytics(sales); // Update dashboard after loading data
        } catch (Exception ex) {
            // Show error message if parsing fails
            JOptionPane.showMessageDialog(this, "Error parsing CSV: " + ex.getMessage());
        }
    }

    // --- Update Analytics Dashboard ---
    private void updateAnalytics(List<Sale> sales) {
        // 1. Total Revenue
        double total = sales.stream().mapToDouble(Sale::getTotal).sum();
        lblRevenue.setText(String.format("Total Revenue: $%.2f", total));

        // 2. Top Product (group by product and sum totals)
        sales.stream()
                .collect(Collectors.groupingBy(Sale::product, Collectors.summingDouble(Sale::getTotal)))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue()) // Find product with max revenue
                .ifPresent(e -> lblTopProduct.setText("Top Product: " + e.getKey()));

        // 3. Forecast (Simple Linear Regression)
        double prediction = calculateForecast(sales);
        lblPrediction.setText(String.format("Next Month Forecast: $%.2f", prediction));
    }

    // --- Forecast Calculation (Linear Regression) ---
    private double calculateForecast(List<Sale> sales) {
        int n = sales.size();
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;

        // Loop through sales to compute regression sums
        for (int i = 0; i < n; i++) {
            double x = i + 1;              // Time index
            double y = sales.get(i).getTotal(); // Revenue
            sumX += x; sumY += y;
            sumXY += (x * y); sumX2 += (x * x);
        }

        // Regression formula: slope and intercept
        double slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
        double intercept = (sumY - slope * sumX) / n;

        // Forecast for next month (n+1)
        return slope * (n + 1) + intercept;
    }

    // --- Main Method ---
    static void main(String[] args) {
        // Run GUI safely on Event Dispatch Thread
        SwingUtilities.invokeLater(() -> new SalesGuiApp().setVisible(true));
    }
}

