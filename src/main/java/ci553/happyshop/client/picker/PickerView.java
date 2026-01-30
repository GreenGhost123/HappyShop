package ci553.happyshop.client.picker;

import ci553.happyshop.utility.UIStyle;
import ci553.happyshop.utility.WinPosManager;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

public class PickerView  {
    public PickerController pickerController;

    private final int WIDTH = UIStyle.pickerWinWidth;
    private final int HEIGHT = UIStyle.pickerWinHeight;

    private Scene scene;
    private VBox vbOrderMapRoot;
    private VBox vbOrderDetailRoot;

    private TextArea taOrderMap = new TextArea();
    private TextArea taOrderDetail = new TextArea();
    private Label laDetailRootTitle;

    public void start(Stage window) {
        vbOrderMapRoot = createOrderMapRoot();
        vbOrderDetailRoot = createOrderDetailRoot();
        scene = new Scene(vbOrderMapRoot, WIDTH, HEIGHT);
        window.setScene(scene);
        window.setTitle("🛒 HappyShop Order Picker");
        WinPosManager.registerWindow(window,WIDTH,HEIGHT); //calculate position x and y for this window
        window.show();

        // Set the window close request to prevent closing if the order is not collected
        window.setOnCloseRequest(event -> {
            if (!taOrderDetail.getText().equals("")) {
                event.consume(); // Prevent window from closing
                laDetailRootTitle.setText("Pls complete the order before closing.");
            }
        });
    }

    private VBox createOrderMapRoot() {
        Label laOrderMapRootTitle = new Label("Orders Waiting for Processing");
        laOrderMapRootTitle.setStyle(UIStyle.labelTitleStyle);

        taOrderMap.setEditable(false);
        taOrderMap.setPrefSize(WIDTH, HEIGHT - 100);
        taOrderMap.setStyle(UIStyle.textFiledStyle);

        Button btnProgressing = new Button("Add to My Pick List");
        btnProgressing.setOnAction(this::buttonClicked);
        btnProgressing.setStyle(UIStyle.buttonStyle);

        Button btnToDetails = new Button("View My Pick List");
        btnToDetails.setOnAction(e -> scene.setRoot(vbOrderDetailRoot));
        btnToDetails.setStyle(UIStyle.buttonStyle);

        HBox hbBtns = new HBox(15, btnProgressing, btnToDetails);
        hbBtns.setAlignment(Pos.CENTER);

        VBox vbOrdersListRoot = new VBox(15, laOrderMapRootTitle, taOrderMap, hbBtns);
        vbOrdersListRoot.setAlignment(Pos.TOP_CENTER);
        vbOrdersListRoot.setStyle(UIStyle.rootStyleYellow);

        return vbOrdersListRoot;
    }

    private VBox createOrderDetailRoot() {
        laDetailRootTitle = new Label("My Progressing Orders");
        laDetailRootTitle.setStyle(UIStyle.labelTitleStyle);

        taOrderDetail.setEditable(false);
        taOrderDetail.setPrefSize(WIDTH, HEIGHT - 100);
        taOrderDetail.setText("Order details");
        taOrderDetail.setStyle(UIStyle.textFiledStyle);

        Button btnBack = new Button("Add More Orders");
        btnBack.setOnAction(e -> scene.setRoot(vbOrderMapRoot));
        btnBack.setStyle(UIStyle.buttonStyle);

        Button btnCollected = new Button("All Collected");
        btnCollected.setOnAction(this::buttonClicked);
        btnCollected.setStyle(UIStyle.buttonStyle);

        HBox hbBtns = new HBox(15, btnBack, btnCollected);
        hbBtns.setAlignment(Pos.CENTER);

        VBox vbOrderDetailsRoot = new VBox(15, laDetailRootTitle, taOrderDetail, hbBtns);
        vbOrderDetailsRoot.setAlignment(Pos.TOP_CENTER);
        vbOrderDetailsRoot.setStyle(UIStyle.rootStyleBlue);

        return vbOrderDetailsRoot;
    }

    private void buttonClicked(ActionEvent event) {
        Button button = (Button) event.getSource();
        String btnText = button.getText();
        try {
            // Based on the button's text, performs the appropriate action and switches the displayed root.
            switch (btnText) {
                case "Add to My Pick List":
                    pickerController.doProgressing();
                    break;

                case "All Collected":
                    pickerController.doCollected();
                    scene.setRoot(vbOrderMapRoot); // switch back to orderMapRoot
                    break;
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to handle button action: " + btnText, e);
        }
    }

    void update(String strOrderMap, String strOrderDetail) {
        taOrderMap.setText(strOrderMap);
        taOrderDetail.setText(strOrderDetail);
        laDetailRootTitle.setText("My Progressing Orders");
    }
}
