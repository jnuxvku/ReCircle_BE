package com.recircle.post;

import com.recircle.common.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Entity
public class Photo {
    /** SHARE and REVIEW photos are shown in the app. PROOF and RECEIPT are only kept as records. */
    public enum Kind { SHARE, REVIEW, PROOF, RECEIPT }

    public static final int MAX_BYTES = 2_000_000;
    // Raster formats only: SVG can carry scripts
    private static final Pattern DATA_URL = Pattern.compile("data:(image/(?:jpeg|png|webp));base64,(.+)", Pattern.DOTALL);

    @Id
    private String id;
    @Enumerated(EnumType.STRING)
    private Kind kind;
    /** Id of the post, pickup, drop-off or review this belongs to. */
    private String refId;
    private int idx;
    private String contentType;
    @Column(length = MAX_BYTES)
    private byte[] data;

    protected Photo() {}

    public static Photo of(Kind kind, String refId, int idx, String dataUrl) {
        Matcher m = DATA_URL.matcher(dataUrl == null ? "" : dataUrl);
        if (!m.matches()) throw ApiException.badRequest("INVALID_PHOTO", "Photos must be JPEG, PNG or WebP data URLs.");
        Photo p = new Photo();
        try {
            p.data = Base64.getDecoder().decode(m.group(2));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("INVALID_PHOTO", "The photo is not valid base64.");
        }
        if (p.data.length > MAX_BYTES) throw ApiException.badRequest("PHOTO_TOO_LARGE", "A photo can be up to 2 MB.");
        p.id = UUID.randomUUID().toString();
        p.kind = kind;
        p.refId = refId;
        p.idx = idx;
        p.contentType = m.group(1);
        return p;
    }

    public String getId() { return id; }
    public Kind getKind() { return kind; }
    public String getContentType() { return contentType; }
    public byte[] getData() { return data; }
}
