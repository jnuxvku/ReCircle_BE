package com.recircle.classify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.recircle.classify.Classification.Guess;
import com.recircle.common.ApiException;
import com.recircle.post.Category;
import com.recircle.post.Material;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PhotoClassifierTest {
    private static Guess guess(Category cat, int confidence) {
        return new Guess(cat, Material.OTHER, 0.1, confidence, Map.of("en", "Thing"));
    }

    private static String decide(Guess... ranked) {
        return PhotoClassifier.decide(List.of(ranked)).status();
    }

    @Test
    void asksWhenItIsNotSure() {
        Guess rest = guess(Category.OTHER, 1);
        assertEquals("ok", decide(guess(Category.RECYCLABLE, 60), rest, rest));
        assertEquals("unsure", decide(guess(Category.RECYCLABLE, 59), rest, rest));
        assertEquals("rejected", decide(guess(Category.HAZARD, 60), rest, rest));
        assertEquals("unsure", decide(guess(Category.HAZARD, 59), rest, rest));
        assertEquals("unsure", decide(guess(Category.RECYCLABLE, 70), guess(Category.HAZARD, 20), rest));
    }

    /** Expected numbers come from the training pipeline (Python, OpenCV) on the same picture. */
    @Test
    void preparesPhotosTheWayTheModelWasTrained() throws Exception {
        BufferedImage photo = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 300; y++) {
            for (int x = 0; x < 400; x++) {
                photo.setRGB(x, y, (x * 255 / 399) << 16 | (y * 255 / 299) << 8 | ((x / 40 + y / 40) % 2 == 1 ? 200 : 30));
            }
        }
        PhotoClassifier model = new PhotoClassifier();
        double[] p = model.probabilities(photo);
        model.close();
        assertEquals(203, IntStream.range(0, p.length).boxed().max((a, b) -> Double.compare(p[a], p[b])).orElseThrow());
        assertEquals(0.7197554, p[203], 0.01);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "hello", "data:image/png;base64,iVBORw0KGgo=", "data:image/jpeg;base64,/9j/4AAQSkZJRg=="})
    void refusesWhatIsNotAPhoto(String image) {
        assertEquals("INVALID_PHOTO", assertThrows(ApiException.class, () -> PhotoClassifier.read(image)).code());
    }

    @Test
    void refusesATinyFileThatClaimsAHugePicture() {
        // A PNG header for 60000 x 60000 pixels
        String png = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA6mAAAOpgCAIAAAA=";
        assertEquals("INVALID_PHOTO", assertThrows(ApiException.class, () -> PhotoClassifier.read(png)).code());
    }
}
