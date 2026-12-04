package com.moviebooking.movie.service;

import com.moviebooking.movie.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps poster images in a folder on disk (a Docker volume in production).
 * The old app saved full paths from one person's computer, which broke on every other machine.
 */
@Component
public class PosterStorage {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(PosterStorage.class);

    private static final Map<String, MediaType> ALLOWED = Map.of(
            "jpg", MediaType.IMAGE_JPEG,
            "jpeg", MediaType.IMAGE_JPEG,
            "png", MediaType.IMAGE_PNG);

    private final Path folder;

    public PosterStorage(@Value("${app.posters.dir}") String folder) throws IOException {
        this.folder = Path.of(folder).toAbsolutePath().normalize();
        Files.createDirectories(this.folder);
    }

    public String save(long movieId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please choose an image file");
        }
        String ext = extensionOf(file.getOriginalFilename());
        try (InputStream in = file.getInputStream()) {
            return store(movieId, ext, in);
        } catch (IOException e) {
            log.error("Could not save poster for movie {}", movieId, e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the poster");
        }
    }

    /** Used by the sample-data loader to copy a poster that already exists on disk. */
    public String copyFrom(long movieId, Path source) throws IOException {
        String ext = extensionOf(source.getFileName().toString());
        try (InputStream in = Files.newInputStream(source)) {
            return store(movieId, ext, in);
        }
    }

    private String store(long movieId, String ext, InputStream in) throws IOException {
        String name = "movie-" + movieId + "-" + UUID.randomUUID() + "." + ext;
        Files.copy(in, resolve(name), StandardCopyOption.REPLACE_EXISTING);
        return name;
    }

    public Resource load(String name) {
        Path path = resolve(name);
        if (!Files.isRegularFile(path)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Poster file is missing");
        }
        return new FileSystemResource(path);
    }

    public MediaType mediaTypeOf(String name) {
        return ALLOWED.getOrDefault(extensionOf(name), MediaType.APPLICATION_OCTET_STREAM);
    }

    public void delete(String name) {
        if (name == null) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(name));
        } catch (IOException ignored) {
            // A leftover file is harmless; don't fail the request for it.
        }
    }

    private Path resolve(String name) {
        Path path = folder.resolve(name).normalize();
        if (!path.startsWith(folder)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Bad file name");
        }
        return path;
    }

    private static String extensionOf(String filename) {
        String ext = "";
        if (filename != null && filename.lastIndexOf('.') >= 0) {
            ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED.containsKey(ext)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only .jpg, .jpeg and .png images are allowed");
        }
        return ext;
    }
}
