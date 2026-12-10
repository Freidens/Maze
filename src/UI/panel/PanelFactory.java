package UI.panel;

import UI.Components.Background;
import UI.Components.Button;
import Utilities.Dimension;
import Utilities.Position;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.awt.event.ActionListener;

public class PanelFactory {

    private final ActionListener actionListener;

    private final int screenWidth = Toolkit.getDefaultToolkit().getScreenSize().width;
    private final int screenHeight = Toolkit.getDefaultToolkit().getScreenSize().height;
    private int designWidth = screenWidth;
    private int designHeight = screenHeight;

    public PanelFactory(ActionListener actionListener) {
        this.actionListener = actionListener;
    }

    public Panel create(String panel) {
        // Campaign map art is authored on a 1280x720 coordinate grid,
        // even though its scrollable background is 2560x720.
        designWidth = "Campaign_Map".equals(panel) ? 1280 : screenWidth;
        designHeight = "Campaign_Map".equals(panel) ? 720 : screenHeight;
        String jsonPath = "/config/panel.json";

        try (InputStream input = getClass().getResourceAsStream(jsonPath);
             Reader reader = new InputStreamReader(
                     Objects.requireNonNull(
                             input,
                             "Panel JSON not found: " + jsonPath
                     )
             )) {

            JsonObject loader = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject panelData = loader.getAsJsonObject(panel);

            if (panelData == null) throw new IOException("Panel not found: " + panel);

            Background background = createBackground(
                    panelData.get("background").getAsString()
            );

            Button[] buttons = createButtons(
                    panelData.getAsJsonObject("buttons")
            );

            InnerPanel[] panels = createInnerPanels(
                    panelData.getAsJsonArray("panels")
            );

            return new Panel(background, buttons, panels);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Panel retrieval error: " + e.getMessage(), e
            );
        }
    }

    private Button[] createButtons(JsonObject buttonsData) throws IOException {
        if (buttonsData == null || buttonsData.isEmpty()) {
            return new Button[0];
        }

        List<Button> buttons = new ArrayList<>();
        for (var entry : buttonsData.entrySet()) {
            buttons.add(
                    createButton(entry.getValue().getAsJsonObject())
            );
        }

        return buttons.toArray(new Button[0]);
    }

    private InnerPanel[] createInnerPanels(JsonArray panelsData) throws IOException {
        if (panelsData == null || panelsData.isEmpty()) {
            return new InnerPanel[0];
        }

        List<InnerPanel> panels = new ArrayList<>();
        for (var element : panelsData) {
            panels.add(
                    createInnerPanel(
                            element.getAsJsonObject()
                    )
            );
        }

        return panels.toArray(new InnerPanel[0]);
    }

    private InnerPanel createInnerPanel(JsonObject data) throws IOException {
        BufferedImage image = loadImage(
                data.get("image").getAsString()
        );

        JsonObject positionData = data.getAsJsonObject("position");
        JsonObject dimensionData = data.getAsJsonObject("dimension");

        int width = dimensionData.get("width").getAsInt();
        int height = dimensionData.get("height").getAsInt();

        double relativeX = positionData.get("x").getAsDouble();
        double relativeY = positionData.get("y").getAsDouble();

        int x = (int) (designWidth * relativeX) - width / 2;
        int y = (int) (designHeight * relativeY) - height / 2;

        Position position = new Position(x, y);
        Dimension dimension = new Dimension(width, height);

        Button[] buttons = createButtons(
                data.getAsJsonObject("buttons")
        );

        return new InnerPanel(image, position, dimension, buttons);
    }

    private Background createBackground(String path) throws IOException {
        return new Background(loadImage(path));
    }

    private Button createButton(JsonObject data) throws IOException {
        JsonObject imagesData = data.getAsJsonObject("images");

        BufferedImage spriteSheet = loadImage(
                imagesData.get("path").getAsString()
        );

        JsonObject normalData = imagesData.getAsJsonObject("normal");
        JsonObject hoveredData = imagesData.getAsJsonObject("hovered");
        JsonObject pressedData = imagesData.getAsJsonObject("pressed");
        JsonObject lockedData = imagesData.getAsJsonObject("locked");

        JsonObject dimensionData = data.getAsJsonObject("dimension");

        int width = dimensionData.get("width").getAsInt();
        int height = dimensionData.get("height").getAsInt();

        BufferedImage[] images = {
                extractSprite(spriteSheet, normalData, width, height),
                extractSprite(spriteSheet, hoveredData, width, height),
                extractSprite(spriteSheet, pressedData, width, height),
                extractSprite(spriteSheet, lockedData, width, height)
        };

        JsonObject positionData = data.getAsJsonObject("position");

        double relativeX = positionData.get("x").getAsDouble();
        double relativeY = positionData.get("y").getAsDouble();

        int x = (int) (designWidth * relativeX) - width / 2;
        int y = (int) (designHeight * relativeY) - height / 2;

        Position position = new Position(x, y);
        Dimension dimension = new Dimension(width, height);

        String command = data.get("action").getAsString();
        boolean isLocked = data.get("isLocked").getAsBoolean();

        return new Button(images, position, dimension, actionListener, command, isLocked);
    }

    private BufferedImage extractSprite(
            BufferedImage spriteSheet,
            JsonObject spriteData,
            int width,
            int height
    ) throws IOException {
        JsonObject position = spriteData.getAsJsonObject("position");

        int x = position.get("x").getAsInt();
        int y = position.get("y").getAsInt();

        if (x < 0 || y < 0 ||
                x + width > spriteSheet.getWidth() ||
                y + height > spriteSheet.getHeight()) {

            throw new IOException(
                    "Sprite coordinates exceed sprite sheet bounds: "
                            + x + ", " + y
            );
        }

        return spriteSheet.getSubimage(x, y, width, height);
    }

    private BufferedImage loadImage(String path) throws IOException {
        InputStream input = null;
        Path filePath = Path.of(path);

        if (Files.isRegularFile(filePath)) {
            input = Files.newInputStream(filePath);
        }

        if (input == null) {
            String resourcePath = path.startsWith("/")
                    ? path
                    : "/" + path;
            input = getClass().getResourceAsStream(resourcePath);
        }

        if (input == null) {
            throw new FileNotFoundException("Image not found: " + path);
        }

        InputStream imageInput = input;

        try (imageInput) {
            BufferedImage image = ImageIO.read(imageInput);

            if (image == null) {
                throw new IOException("Invalid or unsupported image: " + path);
            }

            return image;
        }
    }
}