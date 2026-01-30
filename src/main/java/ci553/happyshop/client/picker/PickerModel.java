package ci553.happyshop.client.picker;

import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.orderManagement.OrderState;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import ci553.happyshop.catalogue.Product;
import ci553.happyshop.utility.ProductListFormatter;

public class PickerModel {
    public PickerView pickerView;
    private OrderHub orderHub = OrderHub.getOrderHub();

    private String displayTaOrderMap="";
    private String displayTaOrderDetail ="";

    private static TreeMap<Integer, OrderState> orderMap = new TreeMap<>();
    private static TreeSet<Integer> lockedOrderIds = new TreeSet<>();

    private TreeSet<Integer> assignedOrderIds = new TreeSet<>();
    private OrderState theOrderState;

    /**
     * Finds an unassigned 'Ordered' item and claims it for this picker.
     */
    public void doProgressing() throws IOException {
        for (Map.Entry<Integer, OrderState> entry : orderMap.entrySet()) {
            int orderId = entry.getKey();
            if (entry.getValue() == OrderState.Ordered && !isOrderLocked(orderId)) { // Find the first unlocked order
                lockOrder(orderId);// Lock the order to prevent other pickers from taking it
                assignedOrderIds.add(orderId); // Save the assigned orderId to this picker
                theOrderState = OrderState.Progressing;
                notifyOrderHub(orderId);// Notify the OrderHub about the state change
                updatePickerView(); // Refresh picker view
                return; // Exit after handling one order
            }
        }
    }

    // Lock an order
    private boolean lockOrder(int orderId) {
        if (lockedOrderIds.contains(orderId)) {
            return false; // Order is already locked
        } else {
            lockedOrderIds.add(orderId);
            return true; // Successfully locked the order
        }
    }

    // Unlock an order
    private void unlockOrder(int orderId) {
        lockedOrderIds.remove(orderId);
    }

    // Check if an order is locked
    private boolean isOrderLocked(int orderId) {
        return lockedOrderIds.contains(orderId);
    }

    public void doCollected() throws IOException {
        if (!assignedOrderIds.isEmpty()) {
            theOrderState = OrderState.Collected;
            for (int orderId : assignedOrderIds) {
                notifyOrderHub(orderId); // Notify the OrderHub about the state change
                unlockOrder(orderId); // Remove from globally locked orders
            }
            assignedOrderIds.clear();
            displayTaOrderDetail = "";
            updatePickerView();
        }
    }

    // Registers this PickerModel instance with the OrderHub
    //so it can receive updates about orderMap changes.
    public void registerWithOrderHub(){
        OrderHub orderHub = OrderHub.getOrderHub();
        orderHub.registerPickerModel(this);
    }

    //Notifies the OrderHub of a change in the order state.
    //If the order is moving to the 'Progressing' state, asks OrderHub to read the order detail
    // from the file system for displaying in the pickerView.
    private void notifyOrderHub(int orderId) throws IOException {
        orderHub.changeOrderStateMoveFile(orderId, theOrderState);
        if (theOrderState == OrderState.Progressing) {
            // Rebuild consolidated order details
            displayTaOrderDetail = buildConsolidatedOrderDetail();
        }
    }

    private String buildConsolidatedOrderDetail() throws IOException {
        if (assignedOrderIds.isEmpty()) return "";
        
        ArrayList<Product> allProducts = new ArrayList<>();
        for (int id : assignedOrderIds) {
            String details = orderHub.getOrderDetailForPicker(id);
            allProducts.addAll(parseProductsFromDetails(details));
        }

        ArrayList<Product> consolidated = consolidateProducts(allProducts);
        
        StringBuilder sb = new StringBuilder("=== Consolidated Pick List ===\n\n");
        sb.append("--- TOTAL ITEMS TO COLLECT ---\n");
        sb.append(ProductListFormatter.buildString(consolidated));
        sb.append("\n");
        
        sb.append("--- ORDER BREAKDOWN ---\n");
        for (int id : assignedOrderIds) {
            sb.append("Order #").append(id).append(":\n");
            sb.append(orderHub.getOrderDetailForPicker(id)).append("\n");
            sb.append("-".repeat(30)).append("\n");
        }
        return sb.toString();
    }

    private ArrayList<Product> parseProductsFromDetails(String details) {
        ArrayList<Product> products = new ArrayList<>();
        String[] lines = details.split("\n");
        boolean itemsSection = false;
        
        for (String line : lines) {
            if (line.trim().equals("Items:")) {
                itemsSection = true;
                continue;
            }
            if (itemsSection) {
                if (line.startsWith("---") || line.contains("Total")) {
                    break;
                }
                // Expected format from ProductListFormatter: " 0001    Description        ( 2) £  29.99"
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                
                try {
                    String[] parts = trimmed.split("\\s+");
                    if (parts.length >= 3) {
                        String id = parts[0];
                        // Description might have spaces, and quantity is in (n) format
                        int qtyIndex = -1;
                        for (int i = 1; i < parts.length; i++) {
                            if (parts[i].startsWith("(")) {
                                qtyIndex = i;
                                break;
                            }
                        }
                        
                        if (qtyIndex != -1) {
                            String qtyStr = parts[qtyIndex].replace("(", "").replace(")", "");
                            int qty = Integer.parseInt(qtyStr);
                            
                            // Extract description
                            StringBuilder descBuilder = new StringBuilder();
                            for (int i = 1; i < qtyIndex; i++) {
                                descBuilder.append(parts[i]).append(" ");
                            }
                            String description = descBuilder.toString().trim();
                            
                            // Extract price (last part, starts with £)
                            String priceStr = parts[parts.length - 1].replace("£", "");
                            double totalPrice = Double.parseDouble(priceStr);
                            double unitPrice = totalPrice / qty;
                            
                            Product p = new Product(id, description, "", unitPrice, 0);
                            p.setOrderedQuantity(qty);
                            products.add(p);
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Could not parse order line: " + line);
                }
            }
        }
        return products;
    }

    private ArrayList<Product> consolidateProducts(ArrayList<Product> proList) {
        Map<String, Product> grouped = new TreeMap<>();
        for (Product p : proList) {
            String id = p.getProductId();
            if (grouped.containsKey(id)) {
                Product existing = grouped.get(id);
                existing.setOrderedQuantity(existing.getOrderedQuantity() + p.getOrderedQuantity());
            } else {
                Product clone = new Product(p.getProductId(), p.getProductDescription(),
                        p.getProductImageName(), p.getUnitPrice(), p.getStockQuantity());
                clone.setOrderedQuantity(p.getOrderedQuantity());
                grouped.put(id, clone);
            }
        }
        return new ArrayList<>(grouped.values());
    }

    // Sets the order map with new data and refreshes the display.
    // This method is called by OrderHub to set orderMap for picker.
    public void setOrderMap(TreeMap<Integer,OrderState> om) {
        orderMap.clear();
        orderMap.putAll(om);
        displayTaOrderMap= buildOrderMapString();
        updatePickerView();
    }

    //Builds a formatted string representing the current order map.
    //Each line contains the order ID followed by its state, aligned with spacing.
    private String buildOrderMapString() {
        StringBuilder sb = new StringBuilder();
        for(Map.Entry<Integer, OrderState> entry : orderMap.entrySet()) {
            int orderId = entry.getKey();
            OrderState orderState = entry.getValue();
            sb.append(orderId).append(" ".repeat(8)).append(orderState).append("\n");
        }
        return sb.toString();
    }

    private void updatePickerView()
    {
        pickerView.update(displayTaOrderMap,displayTaOrderDetail);
    }
}
