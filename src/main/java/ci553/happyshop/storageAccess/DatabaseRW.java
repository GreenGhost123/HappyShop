package ci553.happyshop.storageAccess;

import ci553.happyshop.catalogue.Product;

import java.sql.SQLException;
import java.util.ArrayList;

public interface DatabaseRW {

    ArrayList<Product> searchProduct(String keyword) throws SQLException;

    Product searchByProductId(String productId) throws SQLException;

    ArrayList<Product> purchaseStocks(ArrayList<Product> proList) throws SQLException;

    void updateProduct(String id, String des, double price, String imageName, int stock) throws SQLException;

    void deleteProduct(String id) throws SQLException;

    void insertNewProduct(String id, String des, double price, String image, int stock) throws SQLException;

    boolean isProIdAvailable(String productId) throws SQLException;

    ArrayList<Product> searchByProName(String name) throws SQLException;

    ArrayList<String> getAllProductNames() throws SQLException;
}
