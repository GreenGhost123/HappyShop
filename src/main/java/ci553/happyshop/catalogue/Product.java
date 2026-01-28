package ci553.happyshop.catalogue;

public class Product implements Comparable<Product> {
    private String proId;
    private String proDescription;
    private String proImageName;
    private double unitPrice;
    private int orderedQuantity = 1;
    private int stockQuantity;

    public Product(String id, String des, String image, double aPrice, int stockQuantity) {
        proId = id;
        proDescription = des;
        proImageName = image;
        unitPrice = aPrice;
        this.stockQuantity = stockQuantity;
    }

    public String getProductId() { return proId;}
    public String getProductDescription() { return proDescription;}
    public String getProductImageName() { return proImageName;}
    public double getUnitPrice() { return unitPrice;}
    public int getOrderedQuantity() { return orderedQuantity;}
    public int getStockQuantity() { return stockQuantity;}

    public void setOrderedQuantity(int orderedQuantity) {
        this.orderedQuantity = orderedQuantity;
    }

    @Override
    public int compareTo(Product otherProduct) {
        return this.proId.compareTo(otherProduct.proId);
    }

    @Override
    public String toString() {
        return String.format("Id: %s, £%.2f/uint, stock: %d \n%s",
                          proId, unitPrice, stockQuantity, proDescription);
    }
}

