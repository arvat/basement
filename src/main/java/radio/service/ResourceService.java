package radio.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import radio.constant.ResourceConstant;
import radio.model.storage.Resource;
import radio.model.storage.audio.Album;
import radio.model.storage.audio.Artist;
import radio.model.storage.audio.Genre;
import radio.model.storage.audio.Track;
import radio.repository.AlbumRepository;
import radio.repository.ArtistRepository;
import radio.repository.GenreRepository;
import radio.repository.ResourceRepository;
import radio.repository.TrackRepository;
import radio.service.MetadataParser.ParsedMetadata;

@Service
public class ResourceService {

	private static final Logger log = LoggerFactory.getLogger(ResourceService.class);

	private static final List<String> SUPPORTED_AUDIO_EXTENSIONS = Arrays.asList("mp3", "m4a");

	// Step 8: descriptive names
	private final String recordingsDir;
	private final String coverDir;
	private final String tempDir;

	// Step 6: constructor injection — immutable fields, no reflection needed,
	// easy to instantiate in tests without Spring context.
	private final TrackRepository trackRepository;
	private final AlbumRepository albumRepository;
	private final ArtistRepository artistRepository;
	private final ResourceRepository resourceRepository;
	private final GenreRepository genreRepository;
	private final UserService userService;
	private final MetadataParser metadataParser; // Step 7: injected parser

	public ResourceService(
			@Value("${directory.recordings}") String recordingsDir,
			@Value("${directory.cover}") String coverDir,
			@Value("${directory.temp}") String tempDir,
			TrackRepository trackRepository,
			AlbumRepository albumRepository,
			ArtistRepository artistRepository,
			ResourceRepository resourceRepository,
			GenreRepository genreRepository,
			UserService userService,
			MetadataParser metadataParser) {
		this.recordingsDir = recordingsDir;
		this.coverDir = coverDir;
		this.tempDir = tempDir;
		this.trackRepository = trackRepository;
		this.albumRepository = albumRepository;
		this.artistRepository = artistRepository;
		this.resourceRepository = resourceRepository;
		this.genreRepository = genreRepository;
		this.userService = userService;
		this.metadataParser = metadataParser;
	}

	// =========================================================================
	// Upload entry point
	// =========================================================================

	public List<UploadResult> uploadFiles(MultipartFile[] files) {
		List<UploadResult> results = new ArrayList<>();
		if (files == null) {
			return results;
		}
		for (MultipartFile file : files) {
			// Step: each file is isolated so one bad/corrupt file can't abort the rest of the batch.
			results.add(processSingleFile(file));
		}
		return results;
	}

	// =========================================================================
	// Upload preview — same checks as the real upload, but nothing is written
	// to the recordings directory or the database, so the user can confirm
	// first (metadata is read from a throwaway temp file).
	// =========================================================================

	public List<UploadPreview> previewFiles(MultipartFile[] files) {
		List<UploadPreview> previews = new ArrayList<>();
		if (files == null) {
			return previews;
		}
		for (MultipartFile file : files) {
			previews.add(previewSingleFile(file));
		}
		return previews;
	}

	private UploadPreview previewSingleFile(MultipartFile file) {
		String originalFilename = file.getOriginalFilename();

		UploadPreview rejected = checkUploadable(originalFilename, originalFilename);
		if (rejected != null) {
			return rejected;
		}

		File tempFile = null;
		try {
			tempFile = File.createTempFile("upload-preview-", "." + FilenameUtils.getExtension(originalFilename));
			file.transferTo(tempFile);
			return previewMetadata(originalFilename, tempFile);

		} catch (IOException e) {
			log.warn("Failed to read file while previewing: {}", originalFilename, e);
			return UploadPreview.error(originalFilename, "failed to read file");

		} finally {
			if (tempFile != null) {
				FileUtils.deleteQuietly(tempFile);
			}
		}
	}

	// Returns a rejection preview, or null when the file passes the name-based checks.
	private UploadPreview checkUploadable(String displayName, String originalFilename) {
		if (!FilenameUtils.isExtension(originalFilename, SUPPORTED_AUDIO_EXTENSIONS)) {
			return UploadPreview.unsupportedType(displayName);
		}
		if (resourceRepository.findFirstByFilename(originalFilename) != null) {
			return UploadPreview.duplicate(displayName);
		}
		return null;
	}

	private UploadPreview previewMetadata(String displayName, File file) {
		try {
			ParsedMetadata meta = metadataParser.parse(file);
			if (meta == null) {
				return UploadPreview.missingMetadata(displayName);
			}
			return UploadPreview.uploaded(displayName, meta.getArtistName(), meta.getAlbumTitle(), meta.getTitle());

		} catch (MetadataParser.MetadataParseException e) {
			log.warn("Failed to parse metadata while previewing file: {}", displayName, e);
			return UploadPreview.error(displayName, "could not read audio tags, file may be corrupt");
		}
	}

	// =========================================================================
	// Temp folder — files dropped into the temp directory on the server
	// (e.g. over scp) can be imported or discarded from the upload page.
	// Files are identified by their path relative to the temp directory.
	// =========================================================================

	public String getTempDirPath() {
		return Paths.get(tempDir).toAbsolutePath().normalize().toString();
	}

	public List<UploadPreview> previewTempFiles() {
		Path root = Paths.get(tempDir).toAbsolutePath().normalize();
		if (!Files.isDirectory(root)) {
			return Collections.emptyList();
		}

		try (Stream<Path> paths = Files.walk(root)) {
			return paths.filter(Files::isRegularFile)
					.sorted()
					.map(path -> previewTempFile(root.relativize(path).toString(), path.toFile()))
					.collect(Collectors.toList());
		} catch (IOException e) {
			log.error("Failed to list temp directory: {}", root, e);
			return Collections.emptyList();
		}
	}

	private UploadPreview previewTempFile(String relativePath, File file) {
		UploadPreview rejected = checkUploadable(relativePath, file.getName());
		return rejected != null ? rejected : previewMetadata(relativePath, file);
	}

	public List<UploadResult> uploadTempFiles(List<String> relativePaths) {
		List<UploadResult> results = new ArrayList<>();
		if (relativePaths == null) {
			return results;
		}
		for (String relativePath : relativePaths) {
			File source = resolveTempFile(relativePath);
			if (source == null) {
				results.add(UploadResult.error(relativePath, "file not found in temp folder"));
				continue;
			}

			UploadResult result = processSingleFile(source.getName(),
					path -> FileUtils.copyFile(source, new File(path)));
			if (result.getStatus() == UploadResult.Status.UPLOADED) {
				FileUtils.deleteQuietly(source);
			}
			results.add(result);
		}
		deleteEmptyTempDirectories();
		return results;
	}

	public void deleteTempFiles(List<String> relativePaths) {
		if (relativePaths == null) {
			return;
		}
		for (String relativePath : relativePaths) {
			File file = resolveTempFile(relativePath);
			if (file != null) {
				FileUtils.deleteQuietly(file);
			}
		}
		deleteEmptyTempDirectories();
	}

	// Resolves a client-supplied relative path, refusing anything that escapes the temp directory.
	private File resolveTempFile(String relativePath) {
		if (StringUtils.isEmpty(relativePath)) {
			return null;
		}
		Path root = Paths.get(tempDir).toAbsolutePath().normalize();
		Path path = root.resolve(relativePath).normalize();
		if (!path.startsWith(root) || !Files.isRegularFile(path)) {
			return null;
		}
		return path.toFile();
	}

	// Removes folders left empty once their files were uploaded or deleted; the temp root itself is kept.
	private void deleteEmptyTempDirectories() {
		Path root = Paths.get(tempDir).toAbsolutePath().normalize();
		if (!Files.isDirectory(root)) {
			return;
		}
		try (Stream<Path> paths = Files.walk(root)) {
			paths.filter(Files::isDirectory)
					.filter(dir -> !dir.equals(root))
					.sorted(Collections.reverseOrder())
					.forEach(dir -> dir.toFile().delete());
		} catch (IOException e) {
			log.warn("Failed to clean up temp directory: {}", root, e);
		}
	}

	private UploadResult processSingleFile(MultipartFile file) {
		return processSingleFile(file.getOriginalFilename(), path -> saveFileToDisk(path, file.getBytes()));
	}

	private UploadResult processSingleFile(String originalFilename, AudioWriter writer) {
		if (!FilenameUtils.isExtension(originalFilename, SUPPORTED_AUDIO_EXTENSIONS)) {
			return UploadResult.unsupportedType(originalFilename);
		}
		if (resourceRepository.findFirstByFilename(originalFilename) != null) {
			log.debug("Skipping duplicate file: {}", originalFilename);
			return UploadResult.duplicate(originalFilename);
		}

		Resource resource = createResource(null, ResourceConstant.TYPE_AUDIO);
		String path = buildAudioPath(resource.getId(), FilenameUtils.getExtension(originalFilename));

		try {
			writer.write(path);

			resource.setPath(path);
			resource.setFilename(originalFilename);
			resourceRepository.save(resource);

			createTrack(resource);
			return UploadResult.uploaded(originalFilename);

		} catch (MetadataParser.MetadataParseException e) {
			log.error("Failed to parse metadata for file: {}", originalFilename, e);
			resourceRepository.delete(resource);
			FileUtils.deleteQuietly(new File(path));
			return UploadResult.error(originalFilename, "could not read audio tags, file may be corrupt");

		} catch (MissingMetadataException e) {
			log.warn("No metadata tag found in file: {}", originalFilename);
			resourceRepository.delete(resource);
			FileUtils.deleteQuietly(new File(path));
			return UploadResult.missingMetadata(originalFilename);

		} catch (IOException e) {
			log.error("Failed to process file: {}", originalFilename, e);
			resourceRepository.delete(resource);
			FileUtils.deleteQuietly(new File(path));
			return UploadResult.error(originalFilename, "failed to save file");
		}
	}

	// =========================================================================
	// Track creation
	// Step 7: metadata parsing delegated to MetadataParser; this method only
	// maps the DTO to entities and persists them.
	// Step 9: @Transactional — track + album + artist + genre + cover resource
	// should all commit together or not at all.
	// =========================================================================

	@Transactional
	void createTrack(Resource resource) {
		ParsedMetadata meta = metadataParser.parse(resource.getPath());
		if (meta == null) {
			throw new MissingMetadataException(resource.getFilename());
		}

		Track track = new Track();
		track.setResource(resource);
		track.setArtist(findOrCreateArtist(meta.getArtistName()));
		track.setAlbum(findOrCreateAlbum(meta));
		track.setComment(meta.getComment());
		track.setNumber(meta.getTrackNumber());
		track.setDisc(meta.getDisc());
		track.setTitle(meta.getTitle());

		trackRepository.save(track);
	}

	// Step 10: was public, only called internally
	private Resource createResource(String path, int type) {
		Resource resource = new Resource();
		resource.setPath(path);
		resource.setType(type);
		return resourceRepository.save(resource);
	}

	// =========================================================================
	// Album
	// =========================================================================

	private Album findOrCreateAlbum(ParsedMetadata meta) {
		Album album = albumRepository.findFirstByTitle(meta.getAlbumTitle());

		if (album == null) {
			album = createNewAlbum(meta);
		} else {
			updateVariousArtists(album);
		}

		mergeGenres(album, meta.getGenreDescription());
		saveCoverArt(meta.getAlbumImage(), album);
		return album;
	}

	private Album createNewAlbum(ParsedMetadata meta) {
		Album album = new Album();

		if (StringUtils.isNotEmpty(meta.getAlbumTitle())) {
			album.setTitle(StringUtils.abbreviate(meta.getAlbumTitle(), 255));
		}
		if (StringUtils.isNotEmpty(meta.getAlbumYear())) {
			album.setReleaseYear(NumberUtils.toInt(meta.getAlbumYear()));
		}

		album.setArtistName(meta.getArtistName());
		album.setBitrate(meta.getBitrate());
		album.setUploadedBy(userService.getAuthUser().getUsername());

		return albumRepository.save(album);
	}

	// Genres are accumulated across every track added to the album, since
	// different tracks in the same album can carry different genre tags.
	private void mergeGenres(Album album, String genreDescription) {
		Set<Genre> parsedGenres = findOrCreateGenres(genreDescription);
		if (parsedGenres.isEmpty()) {
			return;
		}

		if (album.getGenres() == null) {
			album.setGenres(new HashSet<>());
		}
		if (album.getGenres().addAll(parsedGenres)) {
			albumRepository.save(album);
		}
	}

	private void updateVariousArtists(Album album) {
		List<Track> tracks = trackRepository.findByAlbum(album);
		if (tracks == null || tracks.isEmpty()) {
			return;
		}

		String artistName = album.getArtistName();
		boolean allSameArtist = tracks.stream()
				.allMatch(t -> t.getArtist() != null && t.getArtist().getName().equals(artistName));
		boolean allNull = tracks.stream()
				.allMatch(t -> t.getArtist() == null);

		if (!allSameArtist && !allNull) {
			album.setArtistName("Various Artists");
			albumRepository.save(album);
		}
	}

	private void saveCoverArt(byte[] imageData, Album album) {
		if (imageData == null || album.getCoverResource() != null) {
			return;
		}

		try {
			String path = buildCoverPath(album.getId());
			saveFileToDisk(path, imageData);

			Resource coverResource = createResource(path, ResourceConstant.TYPE_COVER);

			album = albumRepository.findById(album.getId()).orElse(null);
			if (album != null) {
				album.setCoverResource(coverResource);
				albumRepository.save(album);
			}
		} catch (IOException e) {
			log.error("Failed to save cover art for album: {}", album.getTitle(), e);
		}
	}

	@Transactional
	public void replaceCoverArt(MultipartFile file, Album album) throws IOException {
		deleteExistingCoverResource(album);

		String path = buildCoverPath(album.getId());
		saveFileToDisk(path, file.getBytes());

		Resource coverResource = createResource(path, ResourceConstant.TYPE_COVER);
		album.setCoverResource(coverResource);
		albumRepository.save(album);
	}

	@Transactional
	public void deleteCoverArt(Album album) {
		deleteExistingCoverResource(album);
		album.setCoverResource(null);
		albumRepository.save(album);
	}

	private void deleteExistingCoverResource(Album album) {
		Resource existingCover = album.getCoverResource();
		if (existingCover == null) {
			return;
		}

		FileUtils.deleteQuietly(new File(existingCover.getPath()));
		album.setCoverResource(null);
		albumRepository.save(album);
		resourceRepository.delete(existingCover);
	}

	// =========================================================================
	// Genre / Artist — Step 8: renamed to findOrCreate* for clarity
	// =========================================================================

	// ID3 genre tags are sometimes written as a single field holding several
	// genres (e.g. "Rock/Pop", "Hip-Hop; R&B", "Metal, Industrial").
	private static final Pattern GENRE_DELIMITERS = Pattern.compile("[,;/|]+");

	private Set<Genre> findOrCreateGenres(String description) {
		Set<Genre> genres = new HashSet<>();
		for (String title : splitGenres(description)) {
			genres.add(findOrCreateGenre(title));
		}
		return genres;
	}

	private List<String> splitGenres(String description) {
		if (StringUtils.isEmpty(description)) {
			return Collections.emptyList();
		}
		return Arrays.stream(GENRE_DELIMITERS.split(description))
				.map(String::trim)
				.filter(StringUtils::isNotEmpty)
				.distinct()
				.collect(Collectors.toList());
	}

	private Genre findOrCreateGenre(String title) {
		Genre genre = genreRepository.findFirstByTitle(title);
		if (genre == null) {
			genre = new Genre();
			genre.setTitle(title);
			return genreRepository.save(genre);
		}
		return genre;
	}

	private Artist findOrCreateArtist(String name) {
		if (StringUtils.isEmpty(name)) {
			return null;
		}

		Artist artist = artistRepository.findFirstByName(name);
		if (artist == null) {
			artist = new Artist();
			artist.setName(name);
			return artistRepository.save(artist);
		}
		return artist;
	}

	// =========================================================================
	// I/O helpers
	// =========================================================================

	private String buildAudioPath(long resourceId, String extension) {
		String padded = String.format("%08d", resourceId);
		return recordingsDir + "/"
				+ padded.substring(0, 2) + "/"
				+ padded.substring(2, 4) + "/"
				+ padded.substring(4, 6) + "/"
				+ resourceId + "." + extension;
	}

	private String buildCoverPath(long albumId) {
		String padded = String.format("%06d", albumId);
		return coverDir + "/"
				+ padded.substring(0, 2) + "/"
				+ padded.substring(2, 4) + "/"
				+ albumId + ".jpg";
	}

	private void saveFileToDisk(String path, byte[] data) throws IOException {
		FileUtils.writeByteArrayToFile(new File(path), data);
	}

	@FunctionalInterface
	private interface AudioWriter {
		void write(String path) throws IOException;
	}

	// Thrown when a file has no readable metadata tag at all, so the caller
	// can clean up the reserved Resource/file instead of leaving an orphan with no Track.
	static class MissingMetadataException extends RuntimeException {
		MissingMetadataException(String filename) {
			super("No metadata tag found: " + filename);
		}
	}
}
