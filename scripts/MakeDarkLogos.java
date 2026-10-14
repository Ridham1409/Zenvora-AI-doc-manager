import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class MakeDarkLogos {
    public static void main(String[] args) throws Exception {
        processLogo(
            "assets/Zenvora_horizontal_logo_layout_2K_20261006230713-removebg-preview.png",
            "app/src/main/res/drawable/zenvora_logo_horizontal_dark.png",
            true // horizontal: text is to the right
        );

        processLogo(
            "assets/Stacked_Zenvora_logo_design_2K_20261006230724-removebg-preview.png",
            "app/src/main/res/drawable/zenvora_logo_stacked_dark.png",
            false // stacked: text is on the bottom
        );
        System.out.println("Dark logos created successfully!");
    }

    private static void processLogo(String inputPath, String outputPath, boolean isHorizontal) throws Exception {
        BufferedImage img = ImageIO.read(new File(inputPath));
        int width = img.getWidth();
        int height = img.getHeight();

        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = img.getRGB(x, y);
                int alpha = (argb >> 24) & 0xff;
                if (alpha == 0) {
                    out.setRGB(x, y, 0);
                    continue;
                }

                int r = (argb >> 16) & 0xff;
                int g = (argb >> 8) & 0xff;
                int b = argb & 0xff;

                // Check if this pixel is in the text region
                // For horizontal, the icon is in the left ~28% of the image. The text is in x > 0.28 * width.
                // For stacked, the icon is in the top ~50% of the image. The text is in y > 0.48 * height.
                boolean inTextRegion = isHorizontal ? (x > width * 0.25) : (y > height * 0.45);

                if (inTextRegion) {
                    // Check if it's dark text (wordmark)
                    // The text in the original is dark navy/black (e.g. r < 80, g < 100, b < 140)
                    // Even with anti-aliasing against transparent background:
                    // We turn the text to pure white (255, 255, 255) while preserving its original alpha!
                    int newArgb = (alpha << 24) | (255 << 16) | (255 << 8) | 255;
                    out.setRGB(x, y, newArgb);
                } else {
                    // Keep original icon pixel untouched!
                    out.setRGB(x, y, argb);
                }
            }
        }

        File outFile = new File(outputPath);
        outFile.getParentFile().mkdirs();
        ImageIO.write(out, "png", outFile);
        System.out.println("Saved: " + outputPath + " (" + width + "x" + height + ")");
    }
}
