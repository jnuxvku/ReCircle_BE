package com.recircle.classify;

import com.recircle.common.ApiException;
import com.recircle.post.Category;
import com.recircle.post.Material;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@RestController
class ClassifyController {
    private static final Logger log = LoggerFactory.getLogger(ClassifyController.class);

    /** {@code hint} is the presenter's shortcut (keys 1-3) and only affects sample results. */
    record Body(@Size(max = 3_000_000) String image, @Pattern(regexp = "ok|unsure|rejected") String hint) {}

    private final RestClient ai;

    ClassifyController(@Value("${recircle.ai-server-url}") String url) {
        this.ai = url.isBlank() ? null : client(url);
    }

    private static RestClient client(String url) {
        // HTTP/1.1: common Python servers (uvicorn) do not take the h2c upgrade
        HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(3)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(20));
        return RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @PostMapping("/classify")
    Classification classify(@Valid @RequestBody Body body) {
        // Without a photo there is nothing to classify: the demo shutter always gets a sample
        if (ai == null || body.image() == null) return sample(body.hint());
        try {
            Classification result = ai.post().uri("/classify").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("image", body.image())).retrieve().body(Classification.class);
            if (result != null && result.isValid()) return result;
            log.warn("AI server returned an unusable result: {}", result);
        } catch (RestClientException e) {
            log.warn("AI server call failed: {}", e.toString());
        }
        throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_UNAVAILABLE", "The classifier did not answer. Please try again.");
    }

    private static Classification sample(String hint) {
        return switch (hint == null ? "ok" : hint) {
            case "unsure" -> new Classification("unsure", null, null, null, null, 52, null, null, null);
            case "rejected" -> new Classification("rejected", null, null, null, null, 91, null, null, "hazard");
            default -> new Classification("ok", Category.RECYCLABLE, Material.PET, 0.4, 12, 94, "result.item", null, null);
        };
    }
}
