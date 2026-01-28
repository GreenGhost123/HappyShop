package ci553.happyshop.utility;

import ci553.happyshop.catalogue.Product;

import java.util.ArrayList;

/**
 * Formats a list of products into a receipt-style summary.
 */
public class ProductListFormatter {
    public static String buildString(ArrayList<Product> proList) {
        StringBuilder sb = new StringBuilder();
        double totalPrice = 0;
        for (Product pr : proList) {
            int orderedQuantity = pr.getOrderedQuantity();
            String aProduct = String.format(" %-7s %-18.18s (%2d) £%7.2f\n",
                    pr.getProductId(),
                    pr.getProductDescription(),
                    pr.getOrderedQuantity(),
                    pr.getUnitPrice() * orderedQuantity);

            sb.append(aProduct);
            totalPrice += pr.getUnitPrice() * orderedQuantity;
        }

        String lineSeparator = "-".repeat(44) + "\n";
        String total = String.format(" %-35s £%7.2f\n", "Total", totalPrice);

        sb.append(lineSeparator);
        sb.append(total);
        return sb.toString();
    }
}
