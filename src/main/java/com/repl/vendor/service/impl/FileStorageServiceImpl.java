package com.repl.vendor.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.repl.vendor.config.AppProperties;
import com.repl.vendor.exception.ApiException;
import com.repl.vendor.service.FileStorageService;

/**
 * Files live at <upload-dir>/<request id>/<original file name> — the same layout as the old
 * backend, and the database stores that path ("/upload/vendor/12/pan.pdf").
 * File names are reduced to their last segment and checked, so "../" cannot escape the folder.
 */
@Service
public class FileStorageServiceImpl implements FileStorageService {

	private final String uploadDir;

	public FileStorageServiceImpl(AppProperties props) {
		var dir = props.uploadDir();
		this.uploadDir = dir.endsWith("/") ? dir : dir + "/";
	}

	@Override
	public String store(long requestId, MultipartFile file) {
		var name = safeName(file.getOriginalFilename());
		var folder = folder(requestId);
		try (InputStream in = file.getInputStream()) {
			Files.createDirectories(folder);
			Files.copy(in, folder.resolve(name), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			throw new IllegalStateException("Could not save attachment " + name, e);
		}
		return uploadDir + requestId + "/" + name;
	}

	@Override
	public Resource load(long requestId, String fileName) {
		var folder = folder(requestId);
		var file = folder.resolve(safeName(fileName)).normalize();
		if (!file.startsWith(folder) || !Files.isRegularFile(file)) {
			throw ApiException.notFound("File");
		}
		return new FileSystemResource(file);
	}

	private Path folder(long requestId) {
		return Path.of(uploadDir, String.valueOf(requestId)).toAbsolutePath().normalize();
	}

	/** The last path segment only; rejects empty names and "." / "..". */
	private static String safeName(String original) {
		var name = original == null ? "" : original.replaceAll("^.*[\\\\/]", "").trim();
		if (name.isEmpty() || name.equals(".") || name.equals("..")) {
			throw ApiException.badRequest("Invalid file name.");
		}
		return name;
	}
}
