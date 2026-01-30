package ci553.happyshop.storageAccess;

import ci553.happyshop.orderManagement.OrderState;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Manages creation, updating, and relocation of order files.
 */
public class OrderFileManager {

    public static void createOrderFile(Path dir, int orderId, String orderDetail) throws IOException {
        String orderFileName = orderId + ".txt";
        Path path = dir.resolve(orderFileName);
        if (Files.notExists(path)) {
            Files.createFile(path);
            try (BufferedWriter writer = Files.newBufferedWriter(path)) {
                writer.write(orderDetail);
                writer.newLine();
            }
        }
    }

    public static boolean updateAndMoveOrderFile(int orderId, OrderState newState, Path sourceDir, Path targetDir) throws IOException {
        String orderFileName = orderId + ".txt";
        Path sourcePath = sourceDir.resolve(orderFileName);
        Path targetPath = targetDir.resolve(orderFileName);
        if (Files.exists(sourcePath)) {
            updateOrderStateAndTime(sourceDir, orderId, newState);
            if (!sourceDir.equals(targetDir)) {
                Files.move(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        }
        return false;
    }

    private static void updateOrderStateAndTime(Path sourceDir, int orderId, OrderState newState) throws IOException {
        String orderFileName = orderId + ".txt";
        String tempFileName = orderId + "_temp.txt";
        Path sourcePath = sourceDir.resolve(orderFileName);
        Path tempFilePath = sourceDir.resolve(tempFileName);

        try (BufferedReader reader = Files.newBufferedReader(sourcePath, StandardCharsets.UTF_8);
             BufferedWriter writer = Files.newBufferedWriter(tempFilePath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("State")) {
                    line = "State: " + newState;
                } else if (newState == OrderState.Progressing && line.startsWith("ProgressingDateTime")) {
                    line = "ProgressingDateTime: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                } else if (newState == OrderState.Collected && line.startsWith("CollectedDateTime")) {
                    line = "CollectedDateTime: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                }
                writer.write(line);
                writer.newLine();
            }
        }

        try {
            Files.move(tempFilePath, sourcePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Files.deleteIfExists(tempFilePath);
            throw e;
        }
    }

    public static String readOrderFile(Path dir, int orderId) throws IOException {
        String orderFileName = orderId + ".txt";
        Path path = dir.resolve(orderFileName);
        if (!Files.exists(path)) {
            throw new IOException("Order file not found: " + path);
        }
        return String.join("\n", Files.readAllLines(path));
    }
}
