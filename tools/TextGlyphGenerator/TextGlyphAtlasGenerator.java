import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class TextGlyphAtlasGenerator {
    private static final String DEFAULT_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
            "abcdefghijklmnopqrstuvwxyz" +
            "0123456789" +
            " .,!?:;_-+*/()[]{}#@%&\"'";

    private static class Config {
        Path outRoot;
        String fontName;
        Path fontFile;
        int fontSize = 64;
        int atlasSize = 1024;
        int padding = 2;
        String chars = DEFAULT_CHARS;
        String fontId = "LobbySans";
        boolean doubleSided = true;
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Config cfg = parseArgs(args);
        if (cfg.outRoot == null) {
            System.err.println("--out <path> is required (e.g. Plugins/SurvivalGames/src/main/resources)");
            System.exit(2);
        }

        Font font = loadFont(cfg);
        FontMetrics fm = getFontMetrics(font);
        int maxWidth = 1;
        int maxHeight = Math.max(1, fm.getHeight());
        for (int i = 0; i < cfg.chars.length(); i++) {
            int w = fm.charWidth(cfg.chars.charAt(i));
            if (w > maxWidth) maxWidth = w;
        }
        int glyphSize = nextPow2(Math.max(maxWidth, maxHeight));
        int cellSize = glyphSize + cfg.padding * 2;
        if (cellSize > cfg.atlasSize) {
            throw new IllegalArgumentException("Cell size exceeds atlas size. Reduce font size or increase atlas size.");
        }

        int cols = cfg.atlasSize / cellSize;
        int rowsPerPage = cfg.atlasSize / cellSize;
        int glyphsPerPage = cols * rowsPerPage;
        if (glyphsPerPage <= 0) {
            throw new IllegalStateException("Invalid atlas layout. Check atlas size and padding.");
        }

        Path commonItemsDir = cfg.outRoot
                .resolve("Common")
                .resolve("Items")
                .resolve("FloatingText")
                .resolve(cfg.fontId);
        Path serverModelsDir = cfg.outRoot
                .resolve("Server")
                .resolve("Models")
                .resolve("FloatingText")
                .resolve(cfg.fontId);
        Path particleTexturesDir = cfg.outRoot
                .resolve("Common")
                .resolve("Particles")
                .resolve("Textures")
                .resolve("FloatingText")
                .resolve(cfg.fontId);
        Path particleSystemsDir = cfg.outRoot
                .resolve("Server")
                .resolve("Particles");
        Path particleSpawnersDir = cfg.outRoot
                .resolve("Server")
                .resolve("Particles")
                .resolve("Spawner");
        Files.createDirectories(commonItemsDir);
        Files.createDirectories(serverModelsDir);
        Files.createDirectories(particleTexturesDir);
        Files.createDirectories(particleSystemsDir);
        Files.createDirectories(particleSpawnersDir);

        List<BufferedImage> pages = new ArrayList<>();
        List<Graphics2D> graphics = new ArrayList<>();

        int totalGlyphs = cfg.chars.length();
        int totalPages = (int) Math.ceil((double) totalGlyphs / glyphsPerPage);
        for (int p = 0; p < totalPages; p++) {
            BufferedImage img = new BufferedImage(cfg.atlasSize, cfg.atlasSize, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = img.createGraphics();
            g2d.setFont(font);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(java.awt.Color.WHITE);
            pages.add(img);
            graphics.add(g2d);
        }

        Path mapFile = cfg.outRoot.resolve("Common").resolve("Items").resolve("FloatingText").resolve(cfg.fontId + "_glyph_map.txt");
        try (BufferedWriter map = Files.newBufferedWriter(mapFile, StandardCharsets.UTF_8)) {
            for (int i = 0; i < totalGlyphs; i++) {
                char ch = cfg.chars.charAt(i);
                int page = i / glyphsPerPage;
                int indexOnPage = i % glyphsPerPage;
                int col = indexOnPage % cols;
                int row = indexOnPage / cols;

                int cellX = col * cellSize + cfg.padding;
                int cellY = row * cellSize + cfg.padding;

                int charWidth = fm.charWidth(ch);
                int x = cellX + (glyphSize - charWidth) / 2;
                int y = cellY + (glyphSize - (fm.getAscent() + fm.getDescent())) / 2 + fm.getAscent();

                Graphics2D g2d = graphics.get(page);
                g2d.drawString(String.valueOf(ch), x, y);

                String hex = String.format("%04X", (int) ch);
                String blockyName = "U" + hex + ".blockymodel";
                String modelId = cfg.fontId + "_U" + hex;
                String modelName = modelId + ".json";
                String atlasName = "atlas_" + page + ".png";
                String particleId = "FloatingText_" + cfg.fontId + "_U" + hex;
                String particleName = particleId + ".particlespawner";
                String particleSystemName = particleId + ".particlesystem";
                int frameIndex = indexOnPage;

                writeBlockyModel(commonItemsDir.resolve(blockyName), glyphSize, cellX, cellY, cfg.doubleSided);
                writeModelAsset(serverModelsDir.resolve(modelName), cfg.fontId, modelId, hex, atlasName);
                writeParticleSpawner(
                        particleSpawnersDir.resolve(particleName),
                        "Particles/Textures/FloatingText/" + cfg.fontId + "/" + atlasName,
                        cellSize,
                        frameIndex
                );
                writeParticleSystem(
                        particleSystemsDir.resolve(particleSystemName),
                        particleId
                );

                map.write(modelId + "=" + ch + "\n");
            }
        }

        for (int p = 0; p < totalPages; p++) {
            graphics.get(p).dispose();
            Path atlas = commonItemsDir.resolve("atlas_" + p + ".png");
            javax.imageio.ImageIO.write(pages.get(p), "PNG", atlas.toFile());
            Path particleAtlas = particleTexturesDir.resolve("atlas_" + p + ".png");
            javax.imageio.ImageIO.write(pages.get(p), "PNG", particleAtlas.toFile());
        }

        System.out.println("Generated " + totalGlyphs + " glyphs in " + totalPages + " atlas page(s). Output: " + cfg.outRoot);
    }

    private static Font loadFont(Config cfg) throws IOException, FontFormatException {
        Font font;
        if (cfg.fontFile != null) {
            font = Font.createFont(Font.TRUETYPE_FONT, cfg.fontFile.toFile());
        } else if (cfg.fontName != null) {
            font = new Font(cfg.fontName, Font.PLAIN, cfg.fontSize);
        } else {
            font = new Font("SansSerif", Font.PLAIN, cfg.fontSize);
        }
        if (cfg.fontName != null) {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            boolean found = false;
            for (String name : ge.getAvailableFontFamilyNames()) {
                if (name.equalsIgnoreCase(cfg.fontName)) {
                    found = true;
                    break;
                }
            }
            if (!found && cfg.fontFile == null) {
                System.out.println("Warning: font name not found, falling back to SansSerif");
                font = new Font("SansSerif", Font.PLAIN, cfg.fontSize);
            }
        }
        return font.deriveFont((float) cfg.fontSize);
    }

    private static FontMetrics getFontMetrics(Font font) {
        BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();
        g2d.setFont(font);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.dispose();
        return fm;
    }

    private static int nextPow2(int value) {
        int v = 1;
        while (v < value) v <<= 1;
        return v;
    }

    private static void writeBlockyModel(Path path, int size, int x, int y, boolean doubleSided) throws IOException {
        Files.createDirectories(path.getParent());
        try (BufferedWriter out = new BufferedWriter(new FileWriter(path.toFile(), StandardCharsets.UTF_8))) {
            out.write("{\n");
            out.write("  \"nodes\": [\n");
            out.write("    {\n");
            out.write("      \"id\": \"1\",\n");
            out.write("      \"name\": \"glyph\",\n");
            out.write("      \"position\": {\"x\": 0, \"y\": 0, \"z\": 0},\n");
            out.write("      \"orientation\": {\"x\": 0, \"y\": 1, \"z\": 0, \"w\": 0},\n");
            out.write("      \"shape\": {\n");
            out.write("        \"type\": \"quad\",\n");
            out.write("        \"offset\": {\"x\": 0, \"y\": 0, \"z\": 0},\n");
            out.write("        \"stretch\": {\"x\": 1, \"y\": 1, \"z\": 1},\n");
            out.write("        \"settings\": {\n");
            out.write("          \"isPiece\": false,\n");
            out.write("          \"size\": {\"x\": " + size + ", \"y\": " + size + "},\n");
            out.write("          \"normal\": \"+Z\",\n");
            out.write("          \"isStaticBox\": true\n");
            out.write("        },\n");
            out.write("        \"textureLayout\": {\n");
            out.write("          \"front\": {\n");
            out.write("            \"offset\": {\"x\": " + x + ", \"y\": " + y + "},\n");
            out.write("            \"mirror\": {\"x\": false, \"y\": false},\n");
            out.write("            \"angle\": 0\n");
            out.write("          }\n");
            out.write("        },\n");
            out.write("        \"unwrapMode\": \"custom\",\n");
            out.write("        \"visible\": true,\n");
            out.write("        \"doubleSided\": " + (doubleSided ? "true" : "false") + ",\n");
            out.write("        \"shadingMode\": \"flat\"\n");
            out.write("      }\n");
            out.write("    }\n");
            out.write("  ],\n");
            out.write("  \"format\": \"prop\",\n");
            out.write("  \"lod\": \"auto\"\n");
            out.write("}\n");
        }
    }

    private static void writeModelAsset(Path path, String fontId, String modelId, String hex, String atlasFile) throws IOException {
        Files.createDirectories(path.getParent());
        try (BufferedWriter out = new BufferedWriter(new FileWriter(path.toFile(), StandardCharsets.UTF_8))) {
            out.write("{\n");
            out.write("  \"Model\": \"Items/FloatingText/" + fontId + "/U" + hex + ".blockymodel\",\n");
            out.write("  \"Texture\": \"Items/FloatingText/" + fontId + "/" + atlasFile + "\",\n");
            out.write("  \"HitBox\": {\n");
            out.write("    \"Max\": {\"X\": 0.02, \"Y\": 0.05, \"Z\": 0.02},\n");
            out.write("    \"Min\": {\"X\": 0, \"Y\": 0, \"Z\": 0}\n");
            out.write("  },\n");
            out.write("  \"MinScale\": 0.25,\n");
            out.write("  \"MaxScale\": 3\n");
            out.write("}\n");
        }
    }

    private static void writeParticleSpawner(Path path, String texturePath, int frameSize, int frameIndex) throws IOException {
        Files.createDirectories(path.getParent());
        try (BufferedWriter out = new BufferedWriter(new FileWriter(path.toFile(), StandardCharsets.UTF_8))) {
            out.write("{\n");
            out.write("  \"RenderMode\": \"BlendLinear\",\n");
            out.write("  \"ParticleRotationInfluence\": \"Billboard\",\n");
            out.write("  \"ParticleRotateWithSpawner\": true,\n");
            out.write("  \"MaxConcurrentParticles\": 1,\n");
            out.write("  \"ParticleLifeSpan\": {\n");
            out.write("    \"Min\": 30,\n");
            out.write("    \"Max\": 30\n");
            out.write("  },\n");
            out.write("  \"SpawnRate\": {\n");
            out.write("    \"Min\": 1.0,\n");
            out.write("    \"Max\": 1.0\n");
            out.write("  },\n");
            out.write("  \"Particle\": {\n");
            out.write("    \"Texture\": \"" + texturePath + "\",\n");
            out.write("    \"ScaleRatioConstraint\": \"None\",\n");
            out.write("    \"SoftParticles\": \"Disable\",\n");
            out.write("    \"UVOption\": \"None\",\n");
            out.write("    \"Animation\": {\n");
            out.write("      \"0\": {\n");
            out.write("        \"FrameIndex\": {\n");
            out.write("          \"Min\": " + frameIndex + ",\n");
            out.write("          \"Max\": " + frameIndex + "\n");
            out.write("        },\n");
            out.write("        \"Scale\": {\n");
            out.write("          \"X\": {\"Min\": 1.0, \"Max\": 1.0},\n");
            out.write("          \"Y\": {\"Min\": 1.0, \"Max\": 1.0}\n");
            out.write("        },\n");
            out.write("        \"Opacity\": 1,\n");
            out.write("        \"Color\": \"#ffffff\"\n");
            out.write("      }\n");
            out.write("    },\n");
            out.write("    \"InitialAnimationFrame\": {\n");
            out.write("      \"FrameIndex\": {\n");
            out.write("        \"Min\": " + frameIndex + ",\n");
            out.write("        \"Max\": " + frameIndex + "\n");
            out.write("      },\n");
            out.write("      \"Scale\": {\n");
            out.write("        \"X\": {\"Min\": 1.0, \"Max\": 1.0},\n");
            out.write("        \"Y\": {\"Min\": 1.0, \"Max\": 1.0}\n");
            out.write("      },\n");
            out.write("      \"Opacity\": 1,\n");
            out.write("      \"Color\": \"#ffffff\"\n");
            out.write("    },\n");
            out.write("    \"FrameSize\": {\n");
            out.write("      \"Width\": " + frameSize + ",\n");
            out.write("      \"Height\": " + frameSize + "\n");
            out.write("    }\n");
            out.write("  },\n");
            out.write("  \"SpawnBurst\": true,\n");
            out.write("  \"Shape\": \"Sphere\"\n");
            out.write("}\n");
        }
    }

    private static void writeParticleSystem(Path path, String particleId) throws IOException {
        Files.createDirectories(path.getParent());
        try (BufferedWriter out = new BufferedWriter(new FileWriter(path.toFile(), StandardCharsets.UTF_8))) {
            out.write("{\n");
            out.write("  \"Spawners\": [\n");
            out.write("    {\n");
            out.write("      \"SpawnerId\": \"" + particleId + "\",\n");
            out.write("      \"PositionOffset\": {\"X\": 0, \"Y\": 0, \"Z\": 0},\n");
            out.write("      \"RotationOffset\": {\"Yaw\": 0, \"Pitch\": 0, \"Roll\": 0},\n");
            out.write("      \"FixedRotation\": false,\n");
            out.write("      \"SpawnRate\": {\"Min\": 1.0, \"Max\": 1.0},\n");
            out.write("      \"LifeSpan\": {\"Min\": 30.0, \"Max\": 30.0},\n");
            out.write("      \"StartDelay\": 0,\n");
            out.write("      \"WaveDelay\": {\"Min\": 0.0, \"Max\": 0.0},\n");
            out.write("      \"TotalSpawners\": 1,\n");
            out.write("      \"MaxConcurrent\": 1,\n");
            out.write("      \"InitialVelocity\": {\"Yaw\": {\"Min\": 0.0, \"Max\": 0.0}, \"Pitch\": {\"Min\": 0.0, \"Max\": 0.0}, \"Speed\": {\"Min\": 0.0, \"Max\": 0.0}},\n");
            out.write("      \"EmitOffset\": {\"X\": {\"Min\": 0.0, \"Max\": 0.0}, \"Y\": {\"Min\": 0.0, \"Max\": 0.0}, \"Z\": {\"Min\": 0.0, \"Max\": 0.0}}\n");
            out.write("    }\n");
            out.write("  ],\n");
            out.write("  \"LifeSpan\": 30.0,\n");
            out.write("  \"CullDistance\": 128.0,\n");
            out.write("  \"BoundingRadius\": 1.0,\n");
            out.write("  \"IsImportant\": false\n");
            out.write("}\n");
        }
    }

    private static Config parseArgs(String[] args) {
        Config cfg = new Config();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            switch (a) {
                case "--out" -> cfg.outRoot = Paths.get(nextArg(args, ++i, "--out"));
                case "--font-name" -> cfg.fontName = nextArg(args, ++i, "--font-name");
                case "--font-file" -> cfg.fontFile = Paths.get(nextArg(args, ++i, "--font-file"));
                case "--size" -> cfg.fontSize = Integer.parseInt(nextArg(args, ++i, "--size"));
                case "--atlas-size" -> cfg.atlasSize = Integer.parseInt(nextArg(args, ++i, "--atlas-size"));
                case "--padding" -> cfg.padding = Integer.parseInt(nextArg(args, ++i, "--padding"));
                case "--chars" -> cfg.chars = nextArg(args, ++i, "--chars");
                case "--id" -> cfg.fontId = nextArg(args, ++i, "--id");
                case "--double-sided" -> cfg.doubleSided = Boolean.parseBoolean(nextArg(args, ++i, "--double-sided"));
                default -> {
                    if (a.startsWith("--")) {
                        throw new IllegalArgumentException("Unknown arg: " + a);
                    }
                }
            }
        }
        return cfg;
    }

    private static String nextArg(String[] args, int i, String flag) {
        if (i >= args.length) {
            throw new IllegalArgumentException("Missing value for " + flag);
        }
        return args[i];
    }
}
