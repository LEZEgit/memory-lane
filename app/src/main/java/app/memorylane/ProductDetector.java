package app.memorylane;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.media.FaceDetector;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.task.vision.detector.Detection;
import org.tensorflow.lite.task.vision.detector.ObjectDetector;

final class ProductDetector implements AutoCloseable {
    private static final Set<String> PRODUCTS = new HashSet<>(Arrays.asList(
            "laptop", "cell phone", "keyboard", "mouse", "remote", "tv", "clock",
            "microwave", "toaster", "refrigerator", "backpack", "handbag", "suitcase",
            "bicycle", "motorcycle", "tennis racket", "skateboard", "hair drier"));
    private final ObjectDetector detector;

    ProductDetector(Context context) throws IOException {
        detector = ObjectDetector.createFromFileAndOptions(context, "products.tflite",
                ObjectDetector.ObjectDetectorOptions.builder().setScoreThreshold(0.12f).build());
    }

    boolean accepts(Bitmap image) {
        int width = image.getWidth(), height = image.getHeight();
        if (width < 96 || height < 96) return false;
        boolean product = false;
        for (Detection detection : detector.detect(TensorImage.fromBitmap(image))) {
            RectF box = detection.getBoundingBox();
            for (org.tensorflow.lite.support.label.Category category : detection.getCategories()) {
                String label = category.getLabel();
                if ("person".equals(label)) return false;
                if (PRODUCTS.contains(label) && category.getScore() >= 0.65f
                        && box.width() * box.height() >= width * height * 0.15f) product = true;
            }
        }
        if (!product) return false;
        Bitmap rgb = Bitmap.createBitmap(width & ~1, height, Bitmap.Config.RGB_565);
        try {
            new android.graphics.Canvas(rgb).drawBitmap(image, 0, 0, null);
            return new FaceDetector(rgb.getWidth(), height, 1)
                    .findFaces(rgb, new FaceDetector.Face[1]) == 0;
        } finally {
            rgb.recycle();
        }
    }

    @Override public void close() { detector.close(); }
}
