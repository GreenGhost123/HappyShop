package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.Order;
import ci553.happyshop.catalogue.Product;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.utility.StorageLocation;
import ci553.happyshop.utility.ProductListFormatter;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;

public class CustomerModel {
    public CustomerView cusView;
    public DatabaseRW databaseRW;
    public RemoveProductNotifier removeProductNotifier;

    private Product theProduct = null;
    private ArrayList<Product> trolley = new ArrayList<>();

    private String imageName = "imageHolder.jpg";
    private String displayLaSearchResult = "No Product was searched yet";
    private String displayTaTrolley = "";
    private String displayTaReceipt = "";

    void search() throws SQLException {
        String productId = cusView.tfId.getText().trim();
        String productName = cusView.tfName.getText().trim();

        if (!productId.isEmpty()) {
            theProduct = databaseRW.searchByProductId(productId);
            if (theProduct != null) {
                displayLaSearchResult = String.format("Product_Id: %s\n%s,\nPrice: £%.2f", 
                    productId, theProduct.getProductDescription(), theProduct.getUnitPrice());
                if (theProduct.getStockQuantity() <= 0) {
                    displayLaSearchResult += "\n*** OUT OF STOCK ***";
                } else if (theProduct.getStockQuantity() < 10) {
                    displayLaSearchResult += String.format("\nOnly %d units left!", theProduct.getStockQuantity());
                }
            } else {
                theProduct = null;
                displayLaSearchResult = "No Product found with ID: " + productId;
            }
        } else if (!productName.isEmpty()) {
            ArrayList<Product> results = databaseRW.searchByProName(productName);
            if (!results.isEmpty()) {
                theProduct = results.get(0);
                displayLaSearchResult = String.format("Product_Id: %s\n%s,\nPrice: £%.2f", 
                    theProduct.getProductId(), theProduct.getProductDescription(), theProduct.getUnitPrice());
                if (theProduct.getStockQuantity() <= 0) {
                    displayLaSearchResult += "\n*** OUT OF STOCK ***";
                } else if (theProduct.getStockQuantity() < 10) {
                    displayLaSearchResult += String.format("\nOnly %d units left!", theProduct.getStockQuantity());
                }
            } else {
                theProduct = null;
                displayLaSearchResult = "No Product found with name: " + productName;
            }
        } else {
            theProduct = null;
            displayLaSearchResult = "Please type ProductID or Name";
        }
        updateView();
    }

    void addToTrolley(){
        if(theProduct!= null){
            int quantity = 1;
            try {
                cusView.spQuantity.getEditor().commitValue();
                quantity = cusView.spQuantity.getValue();
            } catch (Exception e) {
                try {
                    quantity = Integer.parseInt(cusView.spQuantity.getEditor().getText());
                } catch (NumberFormatException nfe) {
                    quantity = 1;
                }
            }
            
            if (quantity < 1) quantity = 1;

            if (theProduct.getStockQuantity() >= quantity) {
                theProduct.setOrderedQuantity(quantity);
                trolley.add(theProduct);
                groupProductsById();
                displayTaTrolley = ProductListFormatter.buildString(trolley);
            } else if (theProduct.getStockQuantity() > 0) {
                displayLaSearchResult = String.format("Not enough stock! Only %d units available.", theProduct.getStockQuantity());
            } else {
                displayLaSearchResult = "Sorry, this product is out of stock and cannot be added.";
            }
        }
        else{
            displayLaSearchResult = "Please search for an available product before adding it to the trolley";
        }
        displayTaReceipt="";
        updateView();
    }

    void checkOut() throws IOException, SQLException {
        if(!trolley.isEmpty()){
            ArrayList<Product> insufficientProducts= databaseRW.purchaseStocks(trolley);

            if(insufficientProducts.isEmpty()){
                OrderHub orderHub =OrderHub.getOrderHub();
                Order theOrder = orderHub.newOrder(trolley);
                trolley.clear();
                displayTaTrolley ="";
                displayTaReceipt = String.format(
                        "Order_ID: %s\nOrdered_Date_Time: %s\n%s",
                        theOrder.getOrderId(),
                        theOrder.getOrderedDateTime(),
                        ProductListFormatter.buildString(theOrder.getProductList())
                );
                if (removeProductNotifier != null) {
                    removeProductNotifier.closeNotifierWindow();
                }
            }
            else{
                StringBuilder errorMsg = new StringBuilder();
                for(Product p : insufficientProducts){
                    errorMsg.append("\u2022 "+ p.getProductId()).append(", ")
                            .append(p.getProductDescription()).append(" (Only ")
                            .append(p.getStockQuantity()).append(" available, ")
                            .append(p.getOrderedQuantity()).append(" requested)\n");
                    
                    trolley.removeIf(item -> item.getProductId().equals(p.getProductId()));
                }
                
                displayTaTrolley = ProductListFormatter.buildString(trolley);
                theProduct=null;
                
                if (removeProductNotifier != null) {
                    removeProductNotifier.showRemovalMsg(errorMsg.toString());
                }
                displayLaSearchResult = "Some items were removed due to insufficient stock.";
            }
        }
        else{
            displayTaTrolley = "Your trolley is empty";
        }
        updateView();
    }

    private void groupProductsById() {
        Map<String, Product> grouped = new TreeMap<>();
        for (Product p : trolley) {
            String id = p.getProductId();
            if (grouped.containsKey(id)) {
                Product existing = grouped.get(id);
                existing.setOrderedQuantity(existing.getOrderedQuantity() + p.getOrderedQuantity());
            } else {
                Product newProduct = new Product(p.getProductId(), p.getProductDescription(),
                        p.getProductImageName(), p.getUnitPrice(), p.getStockQuantity());
                newProduct.setOrderedQuantity(p.getOrderedQuantity());
                grouped.put(id, newProduct);
            }
        }
        trolley = new ArrayList<>(grouped.values());
    }

    void cancel(){
        trolley.clear();
        displayTaTrolley="";
        if (removeProductNotifier != null) {
            removeProductNotifier.closeNotifierWindow();
        }
        updateView();
    }
    void closeReceipt(){
        displayTaReceipt="";
    }

    void updateView() {
        if(theProduct != null){
            imageName = theProduct.getProductImageName();
            String relativeImageUrl = StorageLocation.imageFolder +imageName;
            Path imageFullPath = Paths.get(relativeImageUrl).toAbsolutePath();
            imageName = imageFullPath.toUri().toString();
        }
        else{
            imageName = "imageHolder.jpg";
        }
        cusView.update(imageName, displayLaSearchResult, displayTaTrolley,displayTaReceipt);
    }

    public ArrayList<String> getProductSuggestions() {
        try {
            return databaseRW.getAllProductNames();
        } catch (SQLException e) {
            return new ArrayList<>();
        }
    }

    public ArrayList<Product> getTrolley() {
        return trolley;
    }
}
