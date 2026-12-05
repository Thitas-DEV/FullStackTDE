package com.unifan.FullStackTDE.service;

import com.unifan.FullStackTDE.dto.MediaUploadResponseDTO;
import com.unifan.FullStackTDE.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

@Service
public class StorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final String KEY_PREFIX = "questions/media/";

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/png", "png",
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/webp", "webp",
            "image/svg+xml", "svg"
    );

    private final S3Client s3Client;

    @Value("${app.bucket.name}")
    private String bucketName;

    public StorageService(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    public MediaUploadResponseDTO uploadQuestionMedia(MultipartFile file, User user) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Arquivo de imagem obrigatório.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O arquivo excede o limite de 5MB.");
        }

        String contentType = normalizeContentType(file);
        String extension = ALLOWED_CONTENT_TYPES.get(contentType);
        if (extension == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato não suportado. Envie PNG, JPG, WEBP ou SVG."
            );
        }

        String key = KEY_PREFIX + user.getId() + "/" + UUID.randomUUID() + "." + extension;
        String originalFileName = file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank()
                ? file.getOriginalFilename()
                : "anexo." + extension;

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(request, RequestBody.fromBytes(file.getBytes()));
        } catch (IOException | S3Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erro ao enviar arquivo para o armazenamento.",
                    ex
            );
        }

        String encodedKey = URLEncoder.encode(key, StandardCharsets.UTF_8);
        return MediaUploadResponseDTO.builder()
                .key(key)
                .url("/api/media/file?key=" + encodedKey)
                .fileName(originalFileName)
                .contentType(contentType)
                .size(file.getSize())
                .build();
    }

    public StoredFile downloadQuestionMedia(String key) {
        validateKey(key);
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(request);
            String contentType = response.response().contentType();
            if (contentType == null || contentType.isBlank()) {
                contentType = guessContentTypeFromKey(key);
            }
            return new StoredFile(response.asByteArray(), contentType);
        } catch (NoSuchKeyException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arquivo não encontrado.");
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arquivo não encontrado.");
            }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro ao recuperar arquivo.", ex);
        }
    }

    public void deleteQuestionMedia(String key, User user) {
        validateKey(key);
        String expectedPrefix = KEY_PREFIX + user.getId() + "/";
        if (!key.startsWith(expectedPrefix)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sem permissão para remover este arquivo.");
        }
        deleteKeySilently(key);
    }

    public void deleteKeySilently(String key) {
        if (key == null || !key.startsWith(KEY_PREFIX) || key.contains("..")) {
            return;
        }
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build());
        } catch (S3Exception ignored) {
            // Best-effort cleanup
        }
    }

    private void validateKey(String key) {
        if (key == null || key.isBlank() || !key.startsWith(KEY_PREFIX) || key.contains("..")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chave de arquivo inválida.");
        }
    }

    private String normalizeContentType(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null && ALLOWED_CONTENT_TYPES.containsKey(contentType.toLowerCase())) {
            String lower = contentType.toLowerCase();
            return "image/jpg".equals(lower) ? "image/jpeg" : lower;
        }
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
        if (name.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (name.endsWith(".webp")) {
            return "image/webp";
        }
        return contentType != null ? contentType.toLowerCase() : "";
    }

    private String guessContentTypeFromKey(String key) {
        String lower = key.toLowerCase();
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".webp")) return "image/webp";
        return "application/octet-stream";
    }

    public record StoredFile(byte[] bytes, String contentType) {
    }
}
