package radio.service;

import radio.constant.ResourceConstant;

/**
 * Per-file outcome of an upload batch, surfaced back to the user so a
 * skipped/rejected file is never silently unaccounted for.
 */
public class UploadResult {

	public enum Status { UPLOADED, DUPLICATE, UNSUPPORTED_TYPE, MISSING_METADATA, ERROR }

	private final String filename;
	private final Status status;
	private final String message;

	private UploadResult(String filename, Status status, String message) {
		this.filename = filename;
		this.status = status;
		this.message = message;
	}

	public static UploadResult uploaded(String filename) {
		return new UploadResult(filename, Status.UPLOADED, "Uploaded");
	}

	public static UploadResult duplicate(String filename) {
		return new UploadResult(filename, Status.DUPLICATE, "Skipped, a file with this name was already uploaded");
	}

	public static UploadResult unsupportedType(String filename) {
		return new UploadResult(filename, Status.UNSUPPORTED_TYPE, "Skipped, only MP3 files are supported");
	}

	public static UploadResult missingMetadata(String filename) {
		return new UploadResult(filename, Status.MISSING_METADATA,
				"Rejected, " + ResourceConstant.ERROR_MISSING_ID3V2_TAG);
	}

	public static UploadResult error(String filename, String reason) {
		return new UploadResult(filename, Status.ERROR, "Failed, " + reason);
	}

	public String getFilename() {
		return filename;
	}

	public Status getStatus() {
		return status;
	}

	public String getMessage() {
		return message;
	}
}
