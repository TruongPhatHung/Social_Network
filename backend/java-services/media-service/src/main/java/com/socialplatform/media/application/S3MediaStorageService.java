package com.socialplatform.media.application;

import com.socialplatform.media.api.dto.MediaUploadResponse;
import com.socialplatform.media.domain.MediaAsset;
import com.socialplatform.media.infrastructure.MediaAssetRepository;
import com.socialplatform.media.security.AuthenticatedUser;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

@Service
public class S3MediaStorageService {

    private static final Logger log = LoggerFactory.getLogger(S3MediaStorageService.class);
    private static final int MAX_BATCH_FILES = 10;
    private static final Pattern SAFE_OBJECT_KEY = Pattern.compile("^[a-zA-Z0-9._-]+$");

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif",
            "video/mp4", ".mp4",
            "video/webm", ".webm"
    );

    private static final Map<String, String> EXT_TO_CONTENT_TYPE = Map.of(
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".png", "image/png",
            ".webp", "image/webp",
            ".gif", "image/gif",
            ".mp4", "video/mp4",
            ".webm", "video/webm"
    );

    private final S3Client s3Client;
    private final MediaAssetRepository mediaAssetRepository;
    private final String bucket;
    private final String publicBaseUrl;
    private final AtomicBoolean bucketReady = new AtomicBoolean(false);

    public S3MediaStorageService(
            S3Client s3Client,
            MediaAssetRepository mediaAssetRepository,
            @Value("${app.s3.bucket}") String bucket,
            @Value("${app.media.public-base-url}") String publicBaseUrl) {
        this.s3Client = s3Client;
        this.mediaAssetRepository = mediaAssetRepository;
        this.bucket = bucket;
        this.publicBaseUrl = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
    }

    @PostConstruct
    public void initBucketOnStartup() {
        try {
            ensureBucketExists();
        } catch (Exception ex) {
            log.warn("Chưa thể khởi tạo bucket S3 '{}' lúc khởi động (sẽ thử lại khi upload): {}", bucket, ex.getMessage());
        }
    }

    private void ensureBucketExists() {
        if (bucketReady.get()) {
            return;
        }
        synchronized (this) {
            if (bucketReady.get()) {
                return;
            }
            try {
                s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
                bucketReady.set(true);
            } catch (NoSuchBucketException ex) {
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                bucketReady.set(true);
                log.info("Đã tạo mới bucket S3 '{}'", bucket);
            } catch (S3Exception ex) {
                if (ex.statusCode() == 404) {
                    s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
                    bucketReady.set(true);
                    log.info("Đã tạo mới bucket S3 '{}'", bucket);
                } else {
                    throw ex;
                }
            }
        }
    }

    @Transactional
    public MediaUploadResponse store(AuthenticatedUser user, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Tệp tải lên không được để trống.");
        }

        String rawContentType = file.getContentType();
        String contentType = rawContentType != null ? rawContentType.toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_CONTENT_TYPES.containsKey(contentType)) {
            throw new IllegalArgumentException(
                    "Định dạng tệp không được hỗ trợ. Chỉ chấp nhận JPG, PNG, WEBP, GIF, MP4, WEBM.");
        }

        ensureBucketExists();

        String ext = ALLOWED_CONTENT_TYPES.get(contentType);
        UUID mediaId = UUID.randomUUID();
        String objectKey = user.accountId() + "_" + mediaId + ext;

        PutObjectRequest putReq = PutObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .contentType(contentType)
                .contentLength(file.getSize())
                .build();

        try (InputStream in = file.getInputStream()) {
            s3Client.putObject(putReq, RequestBody.fromInputStream(in, file.getSize()));
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể đọc luồng dữ liệu tệp tải lên.", ex);
        }

        String originalName = file.getOriginalFilename();
        if (originalName != null && originalName.length() > 255) {
            originalName = originalName.substring(0, 255);
        }

        MediaAsset asset = new MediaAsset(
                mediaId,
                user.accountId(),
                objectKey,
                bucket,
                originalName,
                contentType,
                file.getSize()
        );
        mediaAssetRepository.save(asset);

        return new MediaUploadResponse(
                asset.getId(),
                asset.getObjectKey(),
                publicBaseUrl + "/" + asset.getObjectKey(),
                asset.getContentType(),
                asset.getSizeBytes(),
                asset.getOwnerId(),
                asset.getCreatedAt()
        );
    }

    @Transactional
    public List<MediaUploadResponse> storeBatch(AuthenticatedUser user, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("Danh sách tệp tải lên không được để trống.");
        }
        if (files.size() > MAX_BATCH_FILES) {
            throw new IllegalArgumentException("Chỉ được tải lên tối đa " + MAX_BATCH_FILES + " tệp mỗi lần.");
        }
        List<MediaUploadResponse> results = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            results.add(store(user, file));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public LoadedMedia load(String objectKey) {
        validateObjectKey(objectKey);

        MediaAsset asset = mediaAssetRepository.findByObjectKeyAndDeletedAtIsNull(objectKey)
                .orElseThrow(() -> new MediaNotFoundException("Không tìm thấy tệp media: " + objectKey));

        return loadFromS3(asset);
    }

    @Transactional(readOnly = true)
    public LoadedMedia loadById(UUID id) {
        MediaAsset asset = mediaAssetRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new MediaNotFoundException("Không tìm thấy tệp media với ID: " + id));

        return loadFromS3(asset);
    }

    private LoadedMedia loadFromS3(MediaAsset asset) {
        try {
            ResponseInputStream<GetObjectResponse> s3Stream = s3Client.getObject(
                    GetObjectRequest.builder()
                            .bucket(asset.getBucket())
                            .key(asset.getObjectKey())
                            .build()
            );

            String contentType = asset.getContentType();
            if (contentType == null || contentType.isBlank()) {
                contentType = resolveContentTypeByExtension(asset.getObjectKey());
            }
            Long contentLength = s3Stream.response().contentLength();
            long size = contentLength != null ? contentLength : asset.getSizeBytes();

            return new LoadedMedia(new InputStreamResource(s3Stream), contentType, size);
        } catch (NoSuchKeyException ex) {
            throw new MediaNotFoundException("Không tìm thấy tệp trên bộ nhớ S3: " + asset.getObjectKey());
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new MediaNotFoundException("Không tìm thấy tệp trên bộ nhớ S3: " + asset.getObjectKey());
            }
            throw new IllegalStateException("Lỗi khi đọc tệp từ bộ nhớ S3.", ex);
        }
    }

    @Transactional
    public void delete(AuthenticatedUser user, String objectKey) {
        validateObjectKey(objectKey);

        MediaAsset asset = mediaAssetRepository.findByObjectKeyAndDeletedAtIsNull(objectKey)
                .orElseThrow(() -> new MediaNotFoundException("Không tìm thấy tệp media để xóa: " + objectKey));

        boolean isOwner = asset.getOwnerId().equals(user.accountId());
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.role());
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Bạn không có quyền xóa tệp media này.");
        }

        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(asset.getBucket())
                .key(asset.getObjectKey())
                .build());

        asset.softDelete();
        mediaAssetRepository.save(asset);
    }

    private void validateObjectKey(String objectKey) {
        if (objectKey == null || !SAFE_OBJECT_KEY.matcher(objectKey).matches()) {
            throw new IllegalArgumentException("Tên tệp không hợp lệ.");
        }
    }

    private String resolveContentTypeByExtension(String objectKey) {
        String lower = objectKey.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> entry : EXT_TO_CONTENT_TYPE.entrySet()) {
            if (lower.endsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "application/octet-stream";
    }

    public record LoadedMedia(Resource resource, String contentType, long contentLength) {
    }
}
