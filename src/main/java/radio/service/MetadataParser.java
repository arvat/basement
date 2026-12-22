package radio.service;

import java.io.File;

import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.images.Artwork;

/**
 * Step 7: Extracted from ResourceService.
 * Pure metadata extraction — no DB access, no I/O beyond reading the audio file.
 * Easy to unit-test with real MP3/M4A fixtures.
 */
@Component
public class MetadataParser {

	public ParsedMetadata parse(String filePath) {
		return parse(new File(filePath));
	}

	public ParsedMetadata parse(File file) {
		try {
			AudioFile audioFile = AudioFileIO.read(file);
			Tag tag = audioFile.getTag();
			if (tag == null) {
				return null;
			}

			ParsedMetadata meta = new ParsedMetadata();
			meta.setArtistName(tag.getFirst(FieldKey.ARTIST));
			meta.setAlbumTitle(tag.getFirst(FieldKey.ALBUM));
			meta.setAlbumYear(tag.getFirst(FieldKey.YEAR));
			meta.setGenreDescription(tag.getFirst(FieldKey.GENRE));
			meta.setComment(StringUtils.abbreviate(tag.getFirst(FieldKey.COMMENT), 255));
			meta.setTrackNumber(parseTrackNumber(tag.getFirst(FieldKey.TRACK)));
			meta.setDisc(StringUtils.isNotEmpty(tag.getFirst(FieldKey.DISC_NO))
					? tag.getFirst(FieldKey.DISC_NO).trim()
					: null);
			meta.setTitle(parseTitle(tag.getFirst(FieldKey.TITLE), file.getPath()));
			meta.setBitrate((int) audioFile.getAudioHeader().getBitRateAsNumber());

			Artwork artwork = tag.getFirstArtwork();
			if (artwork != null) {
				meta.setAlbumImage(artwork.getBinaryData());
			}

			return meta;

		} catch (Exception e) {
			throw new MetadataParseException("Failed to parse: " + file.getPath(), e);
		}
	}

	private Integer parseTrackNumber(String rawTrack) {
		if (StringUtils.isEmpty(rawTrack)) {
			return null;
		}
		String digits = rawTrack.replaceAll("[^\\d.]", "");
		return StringUtils.isNotEmpty(digits) ? Integer.valueOf(digits) : null;
	}

	private String parseTitle(String rawTitle, String filePath) {
		String title = StringUtils.isNotEmpty(rawTitle)
				? rawTitle
				: FilenameUtils.getBaseName(filePath);
		return StringUtils.abbreviate(title, 255);
	}

	// =========================================================================
	// Simple DTO — carries everything ResourceService needs.
	// =========================================================================

	public static class ParsedMetadata {
		private String artistName;
		private String albumTitle;
		private String albumYear;
		private String genreDescription;
		private String comment;
		private Integer trackNumber;
		private String disc;
		private String title;
		private int bitrate;
		private byte[] albumImage;

		public String getArtistName()        { return artistName; }
		public void setArtistName(String v)  { this.artistName = v; }

		public String getAlbumTitle()        { return albumTitle; }
		public void setAlbumTitle(String v)  { this.albumTitle = v; }

		public String getAlbumYear()         { return albumYear; }
		public void setAlbumYear(String v)   { this.albumYear = v; }

		public String getGenreDescription()  { return genreDescription; }
		public void setGenreDescription(String v) { this.genreDescription = v; }

		public String getComment()           { return comment; }
		public void setComment(String v)     { this.comment = v; }

		public Integer getTrackNumber()      { return trackNumber; }
		public void setTrackNumber(Integer v){ this.trackNumber = v; }

		public String getDisc()              { return disc; }
		public void setDisc(String v)        { this.disc = v; }

		public String getTitle()             { return title; }
		public void setTitle(String v)       { this.title = v; }

		public int getBitrate()              { return bitrate; }
		public void setBitrate(int v)        { this.bitrate = v; }

		public byte[] getAlbumImage()        { return albumImage; }
		public void setAlbumImage(byte[] v)  { this.albumImage = v; }
	}

	// Unchecked so callers choose whether to catch or propagate
	public static class MetadataParseException extends RuntimeException {
		public MetadataParseException(String message, Throwable cause) {
			super(message, cause);
		}
	}
}
