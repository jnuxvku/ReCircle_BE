package com.recircle.classify;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import com.recircle.classify.Classification.Guess;
import com.recircle.common.ApiException;
import com.recircle.post.Category;
import jakarta.annotation.PreDestroy;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** The team's YOLOv5s-cls model (ai/garbage265.onnx), run inside this server. Photos are not stored. */
@Component
class PhotoClassifier {
    /** Below this the user is asked instead of told. */
    static final int SURE = 60;
    /** With this much suspicion of something hazardous, the user is asked even when another item leads. */
    static final int HAZARD_DOUBT = 20;

    private static final int SIDE = 224;
    private static final int CLASSES = 265;
    /** The app sends 640 px. A tiny file can claim a huge picture, which would fill the server's memory. */
    private static final long MAX_PIXELS = 4_000_000;
    private static final float[] MEAN = {0.485f, 0.456f, 0.406f};
    private static final float[] STD = {0.229f, 0.224f, 0.225f};

    private final OrtEnvironment env = OrtEnvironment.getEnvironment();
    private final OrtSession session;
    private final ItemTable items = new ItemTable(CLASSES);
    /** Reused for every photo: memory outside the heap is only given back when the garbage collector happens to run. */
    private final FloatBuffer input = ByteBuffer.allocateDirect(3 * SIDE * SIDE * Float.BYTES).order(ByteOrder.nativeOrder()).asFloatBuffer();

    PhotoClassifier() throws IOException, OrtException {
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            // Sized for a small server: one thread, and memory goes back after each photo
            options.setIntraOpNumThreads(1);
            options.setCPUArenaAllocator(false);
            session = env.createSession(new ClassPathResource("ai/garbage265.onnx").getContentAsByteArray(), options);
        }
    }

    @PreDestroy
    void close() throws OrtException {
        session.close();
    }

    Classification classify(String dataUrl) {
        double[] probabilities;
        // One photo at a time, reading included, to keep memory low. It takes well under a second
        synchronized (this) {
            probabilities = probabilities(read(dataUrl));
        }
        return decide(items.rank(probabilities));
    }

    static Classification decide(List<Guess> ranked) {
        Guess top = ranked.getFirst();
        List<Guess> guesses = ranked.subList(0, 3);
        if (top.confidence() < SURE) return Classification.unsure(top.confidence(), guesses);
        if (top.cat() == Category.HAZARD) return Classification.hazard(top, guesses);
        int hazard = ranked.stream().filter(g -> g.cat() == Category.HAZARD).mapToInt(Guess::confidence).sum();
        return hazard >= HAZARD_DOUBT ? Classification.unsure(top.confidence(), guesses) : Classification.ok(top, guesses);
    }

    synchronized double[] probabilities(BufferedImage photo) {
        input.clear().put(pixels(photo)).flip();
        try (OnnxTensor tensor = OnnxTensor.createTensor(env, input, new long[] {1, 3, SIDE, SIDE});
                OrtSession.Result result = session.run(Map.of("images", tensor))) {
            return softmax(((float[][]) result.get(0).getValue())[0]);
        } catch (OrtException e) {
            throw new IllegalStateException(e);
        }
    }

    static BufferedImage read(String dataUrl) {
        try (ImageInputStream in = ImageIO.createImageInputStream(
                new ByteArrayInputStream(Base64.getDecoder().decode(dataUrl.substring(dataUrl.indexOf(',') + 1))))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw badPhoto();
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) throw badPhoto();
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (ApiException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            // The decoders throw many kinds of errors on broken files
            throw badPhoto();
        }
    }

    private static ApiException badPhoto() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHOTO", "This photo cannot be read. Send a JPEG or PNG of up to 4 megapixels.");
    }

    /** The same steps as in training: middle square, bilinear resize to 224, RGB, ImageNet normalisation. */
    static float[] pixels(BufferedImage photo) {
        int side = Math.min(photo.getWidth(), photo.getHeight());
        int[] rgb = photo.getRGB((photo.getWidth() - side) / 2, (photo.getHeight() - side) / 2, side, side, null, 0, side);
        float[] out = new float[3 * SIDE * SIDE];
        double scale = (double) side / SIDE;
        for (int y = 0; y < SIDE; y++) {
            double sy = Math.clamp((y + 0.5) * scale - 0.5, 0, side - 1);
            int y0 = (int) sy, y1 = Math.min(y0 + 1, side - 1);
            for (int x = 0; x < SIDE; x++) {
                double sx = Math.clamp((x + 0.5) * scale - 0.5, 0, side - 1);
                int x0 = (int) sx, x1 = Math.min(x0 + 1, side - 1);
                double fx = sx - x0, fy = sy - y0;
                for (int c = 0; c < 3; c++) {
                    int shift = 16 - 8 * c;
                    double top = (rgb[y0 * side + x0] >> shift & 255) * (1 - fx) + (rgb[y0 * side + x1] >> shift & 255) * fx;
                    double bottom = (rgb[y1 * side + x0] >> shift & 255) * (1 - fx) + (rgb[y1 * side + x1] >> shift & 255) * fx;
                    out[(c * SIDE + y) * SIDE + x] = (float) ((top * (1 - fy) + bottom * fy) / 255 - MEAN[c]) / STD[c];
                }
            }
        }
        return out;
    }

    private static double[] softmax(float[] logits) {
        double max = Double.NEGATIVE_INFINITY, sum = 0;
        for (float v : logits) max = Math.max(max, v);
        double[] p = new double[logits.length];
        for (int i = 0; i < p.length; i++) sum += p[i] = Math.exp(logits[i] - max);
        for (int i = 0; i < p.length; i++) p[i] /= sum;
        return p;
    }
}
