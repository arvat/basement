package radio.service;

import radio.constant.ResourceConstant;

/**
 * Per-file preview of what an upload batch would do, computed without
 * touching disk/DB, so the user can confirm before anything is persisted.
 */
public class UploadPreview {

	private final String filename;
	private final UploadResult.Status status;
	private final String message;
	private final String artistName;
	private final String albumTitle;
	private final String title;

	private UploadPreview(String filename, UploadResult.Status status, String message,
			String artistName, String albumTitle, String title) {
		this.filename = filename;
		this.status = status;
		this.message = message;
		this.artistName = artistName;
		this.albumTitle = albumTitle;
		this.title = title;
	}

	public static UploadPreview uploaded(String filename, String artistName, String albumTitle, String title) {
		return new UploadPreview(filename, UploadResult.Status.UPLOADED, null, artistName, albumTitle, title);
	}

	public static UploadPreview duplicate(String filename) {
		return new UploadPreview(filename, UploadResult.Status.DUPLICATE,
				"a file with this name was already uploaded", null, null, null);
	}

	public static UploadPreview unsupportedType(String filename) {
		return new UploadPreview(filename, UploadResult.Status.UNSUPPORTED_TYPE,
				"only MP3 files are supported", null, null, null);
	}

	public static UploadPreview missingMetadata(String filename) {
		return new UploadPreview(filename, UploadResult.Status.MISSING_METADATA,
				ResourceConstant.ERROR_MISSING_ID3V2_TAG, null, null, null);
	}

	public static UploadPreview error(String filename, String reason) {
		return new UploadPreview(filename, UploadResult.Status.ERROR, reason, null, null, null);
	}

	public String getFilename() {
		return filename;
	}

	public UploadResult.Status getStatus() {
		return status;
	}

	public String getMessage() {
		return message;
	}

	public String getArtistName() {
		return artistName;
	}

	public String getAlbumTitle() {
		return albumTitle;
	}

	public String getTitle() {
		return title;
	}
}
