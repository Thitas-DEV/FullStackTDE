package com.unifan.FullStackTDE.controller;

import com.unifan.FullStackTDE.dto.MediaUploadResponseDTO;
import com.unifan.FullStackTDE.model.User;
import com.unifan.FullStackTDE.service.StorageService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/media")
public class MediaController {

    private final StorageService storageService;

    public MediaController(StorageService storageService) {
        this.storageService = storageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<MediaUploadResponseDTO> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User loggedInUser) {
        return ResponseEntity.ok(storageService.uploadQuestionMedia(file, loggedInUser));
    }

    @GetMapping("/file")
    public ResponseEntity<byte[]> getFile(@RequestParam("key") String key) {
        StorageService.StoredFile stored = storageService.downloadQuestionMedia(key);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(stored.contentType()))
                .cacheControl(CacheControl.maxAge(365, TimeUnit.DAYS).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .body(stored.bytes());
    }

    @DeleteMapping("/file")
    @PreAuthorize("hasAnyRole('PROFESSOR', 'COORDENADOR')")
    public ResponseEntity<Void> deleteFile(
            @RequestParam("key") String key,
            @AuthenticationPrincipal User loggedInUser) {
        storageService.deleteQuestionMedia(key, loggedInUser);
        return ResponseEntity.noContent().build();
    }
}
