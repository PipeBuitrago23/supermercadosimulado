import java.util.*;
import java.util.concurrent.*;
import java.text.DecimalFormat;

public class SupermercadoSimulacion {

    // Ajustes de la simulación
    private static final int NUM_CAJERAS = 5;
    private static final int NUM_CLIENTES = 10;

    public static void main(String[] args) throws Exception {
        System.out.println("=== Simulación de Cobro en Supermercado (concurrencia Java) ===\n");

        List<Customer> customers = generateSampleCustomers(NUM_CLIENTES);

        ExecutorService cajerasPool = Executors.newFixedThreadPool(NUM_CAJERAS);
        List<Future<Receipt>> futures = new ArrayList<>();

        long startAll = System.nanoTime();

        for (Customer c : customers) {
            futures.add(cajerasPool.submit(() -> processCustomer(c)));
        }

        List<Receipt> receipts = new ArrayList<>();
        double grandTotal = 0.0;

        for (Future<Receipt> f : futures) {
            Receipt r = f.get();
            receipts.add(r);
        }

        long endAll = System.nanoTime();
        cajerasPool.shutdown();

        DecimalFormat money = new DecimalFormat("#,##0.00");

        System.out.println("\n--- Detalle por cliente ---");
        for (Receipt r : receipts) {
            System.out.println(r.formatReceipt());
            grandTotal += r.totalCost;
        }

        double totalSeconds = (endAll - startAll) / 1_000_000_000.0;
        System.out.println("\nTiempo total para procesar todas las compras: " + String.format("%.3f", totalSeconds) + " segundos");
        System.out.println("Suma total recaudada: $" + money.format(grandTotal));
        System.out.println("\nSimulación finalizada.");
    }

    private static Receipt processCustomer(Customer c) {
        long start = System.nanoTime();
        List<Receipt.ProductLine> lines = new ArrayList<>();
        double totalCost = 0.0;

        for (Product p : c.products) {
            long startProd = System.nanoTime();
            try {
                Thread.sleep(p.processingTimeMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            long endProd = System.nanoTime();
            double timeSeconds = (endProd - startProd) / 1_000_000_000.0;

            lines.add(new Receipt.ProductLine(p.name, p.price, p.processingTimeMillis, timeSeconds));
            totalCost += p.price;
        }

        long end = System.nanoTime();
        double totalSeconds = (end - start) / 1_000_000_000.0;

        return new Receipt(c.id, lines, totalCost, totalSeconds);
    }

    private static List<Customer> generateSampleCustomers(int count) {
        Random rnd = new Random();
        List<Product> catalog = Arrays.asList(
                new Product("Leche 1L", 3.50, 300),
                new Product("Pan", 1.20, 200),
                new Product("Huevos x12", 8.00, 400),
                new Product("Arroz 1kg", 4.50, 350),
                new Product("Pollo 1kg", 12.00, 500),
                new Product("Manzana", 0.80, 150),
                new Product("Banano", 0.40, 100),
                new Product("Detergente", 6.00, 450),
                new Product("Aceite 1L", 7.00, 300),
                new Product("Queso 250g", 5.50, 250)
        );

        List<Customer> customers = new ArrayList<>();

        for (int i = 1; i <= count; i++) {
            int items = 1 + rnd.nextInt(6);
            List<Product> itemsList = new ArrayList<>();

            for (int j = 0; j < items; j++) {
                Product base = catalog.get(rnd.nextInt(catalog.size()));
                itemsList.add(new Product(base.name, base.price, base.processingTimeMillis));
            }

            customers.add(new Customer("Cliente " + i, itemsList));
        }
        return customers;
    }

    static class Product {
        final String name;
        final double price;
        final long processingTimeMillis;

        Product(String name, double price, long processingTimeMillis) {
            this.name = name;
            this.price = price;
            this.processingTimeMillis = processingTimeMillis;
        }
    }

    static class Customer {
        final String id;
        final List<Product> products;

        Customer(String id, List<Product> products) {
            this.id = id;
            this.products = Collections.unmodifiableList(new ArrayList<>(products));
        }
    }

    static class Receipt {
        final String customerId;
        final List<ProductLine> lines;
        final double totalCost;
        final double totalTimeSeconds;

        Receipt(String customerId, List<ProductLine> lines, double totalCost, double totalTimeSeconds) {
            this.customerId = customerId;
            this.lines = lines;
            this.totalCost = totalCost;
            this.totalTimeSeconds = totalTimeSeconds;
        }

        static class ProductLine {
            final String productName;
            final double price;
            final long processingMillis;
            final double actualSeconds;

            ProductLine(String productName, double price, long processingMillis, double actualSeconds) {
                this.productName = productName;
                this.price = price;
                this.processingMillis = processingMillis;
                this.actualSeconds = actualSeconds;
            }
        }

        String formatReceipt() {
            DecimalFormat money = new DecimalFormat("#,##0.00");
            StringBuilder sb = new StringBuilder();
            sb.append("\nCliente: ").append(customerId).append("\n");
            sb.append("Productos:\n");

            for (ProductLine pl : lines) {
                sb.append(String.format("  - %s | $%s | tiempo simulado: %d ms | tiempo medido: %.3f s\n",
                        pl.productName, money.format(pl.price), pl.processingMillis, pl.actualSeconds));
            }

            sb.append(String.format("Total compra: $%s | Tiempo total compra: %.3f s\n",
                    money.format(totalCost), totalTimeSeconds));

            return sb.toString();
        }
    }
}
