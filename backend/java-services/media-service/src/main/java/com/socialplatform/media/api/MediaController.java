package com.socialplatform.media.api;

import com.socialplatform.media.api.dto.MediaUploadResponse;
import com.socialplatform.media.application.S3MediaStorageService;
import com.socialplatform.media.security.AuthenticatedUser;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {

    private final S3MediaStorageService storageService;

    public MediaController(S3MediaStorageService storageService) {
        this.storageService = storageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public MediaUploadResponse uploadSingle(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestPart("file") MultipartFile file) {
        return storageService.store(me, file);
    }

    @PostMapping(value = "/upload/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<MediaUploadResponse> uploadBatch(
            @AuthenticationPrincipal AuthenticatedUser me,
            @RequestPart("files") List<MultipartFile> files) {
        return storageService.storeBatch(me, files);
    }

    @GetMapping("/files/by-id/{id}")
    public ResponseEntity<Resource> serveFileById(@PathVariable UUID id) {
        S3MediaStorageService.LoadedMedia media = storageService.loadById(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(media.contentType()))
                .contentLength(media.contentLength())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(media.resource());
    }

    @GetMapping("/files/{fileName}")
    public ResponseEntity<Resource> serveFile(@PathVariable String fileName) {
        S3MediaStorageService.LoadedMedia media = storageService.load(fileName);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(media.contentType()))
                .contentLength(media.contentLength())
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(media.resource());
    }

    @DeleteMapping("/files/{fileName}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFile(
            @AuthenticationPrincipal AuthenticatedUser me,
            @PathVariable String fileName) {
        storageService.delete(me, fileName);
    }
}
