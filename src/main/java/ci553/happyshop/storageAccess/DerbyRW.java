package ci553.happyshop.storageAccess;

import ci553.happyshop.catalogue.Product;

import java.sql.*;
import java.util.ArrayList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class DerbyRW implements DatabaseRW {
    private static String dbURL = DatabaseRWFactory.dbURL;
    private Lock lock = new ReentrantLock();

    public ArrayList<Product> searchProduct(String keyword) throws SQLException {
        ArrayList<Product> productList = new ArrayList<>();

        Product product = searchByProductId(keyword);
        if (product != null) {
            productList.add(product);
        } else {
            productList = searchByProName(keyword);
        }

        if (productList.isEmpty()) {
            System.out.println("Product " + keyword + " not found.");
        }
        return productList;
    }

    public Product searchByProductId(String proId) throws SQLException {
        Product product = null;
        String query = "SELECT * FROM ProductTable WHERE productID = ?";

        try (Connection conn = DriverManager.getConnection(dbURL);
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, proId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()){
                    product= makeProObjFromDbRecord(rs);
                    System.out.println("Product " + proId + " found.");
                }else{
                    System.out.println("Product " + proId + " not found.");
                }

            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return product;
    }

    public ArrayList<Product> searchByProName(String name) {
        ArrayList<Product> productList = new ArrayList<>();
        String query = "SELECT * FROM ProductTable WHERE LOWER(description) LIKE LOWER(?)";

        try (Connection conn = DriverManager.getConnection(dbURL);
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, "%" + name.toLowerCase() + "%");

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    productList.add(makeProObjFromDbRecord(rs));
                }

                if (productList.isEmpty()) {
                    System.out.println("Product " + name + " not found.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Database query error: " + e.getMessage());
        }

        return productList;
    }

    public ArrayList<String> getAllProductNames() {
        ArrayList<String> names = new ArrayList<>();
        String query = "SELECT description FROM ProductTable";

        try (Connection conn = DriverManager.getConnection(dbURL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                names.add(rs.getString("description"));
            }
        } catch (SQLException e) {
            System.out.println("Error fetching product names: " + e.getMessage());
        }
        return names;
    }

    private Product makeProObjFromDbRecord(ResultSet rs) throws SQLException {
        Product product = null;
        String productId = rs.getString("productID");
        String description = rs.getString("description");
        String imagePath = rs.getString("image");
        double unitPrice = rs.getDouble("unitPrice");
        int inStock = rs.getInt("inStock");
        product = new Product(productId,description,imagePath,unitPrice,inStock);

        return product;
    }

    public ArrayList<Product> purchaseStocks(ArrayList<Product> proList) throws SQLException {
        lock.lock();
        ArrayList<Product> insufficientProducts = new ArrayList<>();

        String checkSql = "SELECT inStock FROM ProductTable WHERE productId = ?";
        String updateSql = "UPDATE ProductTable SET inStock = inStock - ? WHERE productId = ?";

        try (Connection conn = DriverManager.getConnection(dbURL)) {
            conn.setAutoCommit(false);

            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql);
                 PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {

                boolean allSufficient = true;

                for (Product product : proList) {
                    checkStmt.setString(1, product.getProductId());
                    ResultSet rs = checkStmt.executeQuery();

                    if (rs.next()) {
                        int currentStock = rs.getInt("inStock");
                        int newStock = currentStock - product.getOrderedQuantity();

                        System.out.println("Product ID: " + product.getProductId());
                        System.out.println("Before change: " + currentStock);
                        System.out.println("Quantity Ordered: " + product.getOrderedQuantity());

                        if (newStock >= 0) {
                            updateStmt.setInt(1, product.getOrderedQuantity());
                            updateStmt.setString(2, product.getProductId());
                            updateStmt.addBatch();
                        } else {
                            insufficientProducts.add(product);
                            allSufficient = false;
                        }
                    }
                }

                if (allSufficient) {
                    updateStmt.executeBatch();
                    conn.commit();
                } else {
                    conn.rollback();
                    System.out.println("Insufficient stock for some products, all updates rolled back.");
                }

            } catch (SQLException e) {
                conn.rollback();
                System.out.println("Database update error, update failed");
            }
        } finally {
            lock.unlock();
        }

        return insufficientProducts;
    }

    public void updateProduct(String id, String des, double price, String iName, int stock) throws SQLException {
        lock.lock();
        String selectSql = "SELECT * FROM ProductTable WHERE productID = ?";
        String updateSql = "UPDATE ProductTable SET " +
                "description = ?, " +
                "unitPrice = ?, " +
                "image = ?, "+
                "inStock = ? " +
                "WHERE productID = ?";

        try (Connection conn = DriverManager.getConnection(dbURL);
             PreparedStatement selectStmt = conn.prepareStatement(selectSql);
             PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {

            selectStmt.setString(1, id);
            try (ResultSet rs = selectStmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Product not found: " + id);
                    return;
                }
            }

            updateStmt.setString(1, des);
            updateStmt.setDouble(2, price);
            updateStmt.setString(3, iName);
            updateStmt.setInt(4, stock);
            updateStmt.setString(5, id);
            updateStmt.executeUpdate();
        }
        finally {
            lock.unlock();
        }
    }

    public void deleteProduct(String proId) throws SQLException {
        lock.lock();
        String selectSql = "SELECT * FROM ProductTable WHERE productID = ?";
        String deleteSql = "DELETE FROM ProductTable WHERE productID = ?";

        try (Connection conn = DriverManager.getConnection(dbURL);
             PreparedStatement selectStmt = conn.prepareStatement(selectSql);
             PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
            conn.setAutoCommit(true);

            selectStmt.setString(1, proId);
            try (ResultSet rs = selectStmt.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Product not found: " + proId);
                    return;
                }
            }

            deleteStmt.setString(1, proId);
            deleteStmt.executeUpdate();
            System.out.println("Product " + proId + " deleted from database.");
        }
        finally {
            lock.unlock();
        }
    }

    public boolean isProIdAvailable(String proId) throws SQLException {
        String query = "SELECT COUNT(*) FROM ProductTable WHERE productID = ?";
        try (Connection conn = DriverManager.getConnection(dbURL);
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, proId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                int count = rs.getInt(1);
                if (count == 0) return true;
                else return false;
            }
            return false;
        }
    }

    public void insertNewProduct(String id, String des,double price,String image,int stock) throws SQLException {
        lock.lock();
        String insertSql = "INSERT INTO ProductTable VALUES(?, ?, ?, ?, ?)";
        String selectSql = "SELECT * FROM ProductTable WHERE productID = ?";
        try (Connection conn = DriverManager.getConnection(dbURL);
        PreparedStatement insertStmt = conn.prepareStatement(insertSql);
        PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {
            conn.setAutoCommit(true);
            insertStmt.setString(1, id);
            insertStmt.setString(2, des);
            insertStmt.setDouble(3, price);
            insertStmt.setString(4, image);
            insertStmt.setInt(5, stock);
            selectStmt.setString(1, id);
            insertStmt.executeUpdate();
            
            System.out.println("Insert successful for Product ID: " + id);
        }
        finally {
            lock.unlock();
        }
    }
}
