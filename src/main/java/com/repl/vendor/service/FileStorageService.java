package com.repl.vendor.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/** Attachments on disk: <upload-dir>/<request id>/<file name>. */
public interface FileStorageService {

	/** Saves the file and returns the path to store in the database. */
	String store(long requestId, MultipartFile file);

	/** A stored file of a request, or 404. */
	Resource load(long requestId, String fileName);
}