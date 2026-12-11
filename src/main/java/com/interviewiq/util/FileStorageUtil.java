package com.interviewiq.util;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class FileStorageUtil {
  private final Path root;

  public FileStorageUtil(@Value("${app.upload.directory}") String directory) {
    root = Path.of(directory).toAbsolutePath().normalize();
  }

  /**
   * Creates the upload directory, generates a random PDF filename, checks the normalized path stays
   * under the root, and copies the upload to disk.
   */
  public String save(MultipartFile file) throws IOException {
    Files.createDirectories(root);
    String key = UUID.randomUUID() + ".pdf";
    Path target = root.resolve(key).normalize();
    if (!target.startsWith(root)) throw new IOException("Invalid storage path");
    try (var input = file.getInputStream()) {
      Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
    }
    return target.toString();
  }

  /**
   * Normalizes a requested path and deletes it only when it is inside the configured upload root.
   */
  public void delete(String path) throws IOException {
    Path target = Path.of(path).toAbsolutePath().normalize();
    if (target.startsWith(root)) Files.deleteIfExists(target);
  }
}
