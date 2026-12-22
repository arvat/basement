package radio.service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import radio.model.User;
import radio.model.storage.Resource;
import radio.model.storage.audio.Album;
import radio.model.storage.audio.Artist;
import radio.model.storage.audio.Track;
import radio.repository.AlbumRepository;
import radio.repository.ArtistRepository;
import radio.repository.GenreRepository;
import radio.repository.ResourceRepository;
import radio.repository.TrackRepository;
import radio.service.MetadataParser.ParsedMetadata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceServiceTest {

	@Mock
	private TrackRepository trackRepository;
	@Mock
	private AlbumRepository albumRepository;
	@Mock
	private ArtistRepository artistRepository;
	@Mock
	private ResourceRepository resourceRepository;
	@Mock
	private GenreRepository genreRepository;
	@Mock
	private UserService userService;
	@Mock
	private MetadataParser metadataParser;

	@TempDir
	Path tempDir;

	private ResourceService resourceService;

	@BeforeEach
	void setUp() {
		resourceService = new ResourceService(
				tempDir.resolve("media").toString(),
				tempDir.resolve("cover").toString(),
				tempDir.resolve("temp").toString(),
				trackRepository,
				albumRepository,
				artistRepository,
				resourceRepository,
				genreRepository,
				userService,
				metadataParser);
	}

	@Test
	void uploadFiles_rejectsUnsupportedFileType() {
		MultipartFile file = new MockMultipartFile("files", "notes.txt", "text/plain", "hello".getBytes());

		List<UploadResult> results = resourceService.uploadFiles(new MultipartFile[] { file });

		assertThat(results).hasSize(1);
		assertThat(results.get(0).getStatus()).isEqualTo(UploadResult.Status.UNSUPPORTED_TYPE);
		verifyNoInteractions(resourceRepository);
	}

	@Test
	void uploadFiles_skipsFileWithDuplicateFilename() {
		MultipartFile file = new MockMultipartFile("files", "song.mp3", "audio/mpeg", "data".getBytes());
		when(resourceRepository.findFirstByFilename("song.mp3")).thenReturn(new Resource());

		List<UploadResult> results = resourceService.uploadFiles(new MultipartFile[] { file });

		assertThat(results.get(0).getStatus()).isEqualTo(UploadResult.Status.DUPLICATE);
		verify(resourceRepository, never()).save(any());
	}

	@Test
	void uploadFiles_rejectsFileWithNoMetadataTagAndCleansUpResource() {
		MultipartFile file = new MockMultipartFile("files", "song.mp3", "audio/mpeg", "data".getBytes());
		when(resourceRepository.findFirstByFilename("song.mp3")).thenReturn(null);
		when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
		when(metadataParser.parse(anyString())).thenReturn(null);

		List<UploadResult> results = resourceService.uploadFiles(new MultipartFile[] { file });

		assertThat(results.get(0).getStatus()).isEqualTo(UploadResult.Status.MISSING_METADATA);
		verify(resourceRepository).delete(any(Resource.class));
		verify(trackRepository, never()).save(any());
	}

	@Test
	void uploadFiles_reportsErrorWhenTagsAreCorruptAndCleansUpResource() {
		MultipartFile file = new MockMultipartFile("files", "song.mp3", "audio/mpeg", "data".getBytes());
		when(resourceRepository.findFirstByFilename("song.mp3")).thenReturn(null);
		when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));
		when(metadataParser.parse(anyString()))
				.thenThrow(new MetadataParser.MetadataParseException("bad tag", new RuntimeException()));

		List<UploadResult> results = resourceService.uploadFiles(new MultipartFile[] { file });

		assertThat(results.get(0).getStatus()).isEqualTo(UploadResult.Status.ERROR);
		verify(resourceRepository).delete(any(Resource.class));
	}

	@Test
	void uploadFiles_createsTrackAndAlbumWhenMetadataIsPresent() {
		MultipartFile file = new MockMultipartFile("files", "song.mp3", "audio/mpeg", "song bytes".getBytes());
		when(resourceRepository.findFirstByFilename("song.mp3")).thenReturn(null);
		when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> inv.getArgument(0));

		ParsedMetadata meta = new ParsedMetadata();
		meta.setArtistName("Artist");
		meta.setAlbumTitle("Album");
		meta.setTitle("Title");
		when(metadataParser.parse(anyString())).thenReturn(meta);

		when(albumRepository.findFirstByTitle("Album")).thenReturn(null);
		when(albumRepository.save(any(Album.class))).thenAnswer(inv -> inv.getArgument(0));
		when(artistRepository.findFirstByName("Artist")).thenReturn(null);
		when(artistRepository.save(any(Artist.class))).thenAnswer(inv -> inv.getArgument(0));

		User user = new User();
		user.setUsername("tester");
		when(userService.getAuthUser()).thenReturn(user);

		List<UploadResult> results = resourceService.uploadFiles(new MultipartFile[] { file });

		assertThat(results.get(0).getStatus()).isEqualTo(UploadResult.Status.UPLOADED);
		verify(trackRepository).save(any(Track.class));
		assertThat(tempDir.resolve("media").toFile()).exists().isDirectory();
	}

	@Test
	void previewFiles_doesNotPersistAnythingOrWriteToRecordingsDirectory() {
		ParsedMetadata meta = new ParsedMetadata();
		meta.setArtistName("Artist");
		meta.setAlbumTitle("Album");
		meta.setTitle("Title");
		when(metadataParser.parse(any(File.class))).thenReturn(meta);
		when(resourceRepository.findFirstByFilename("song.mp3")).thenReturn(null);

		MultipartFile file = new MockMultipartFile("files", "song.mp3", "audio/mpeg", "song bytes".getBytes());

		List<UploadPreview> previews = resourceService.previewFiles(new MultipartFile[] { file });

		assertThat(previews).hasSize(1);
		assertThat(previews.get(0).getStatus()).isEqualTo(UploadResult.Status.UPLOADED);
		assertThat(previews.get(0).getArtistName()).isEqualTo("Artist");
		assertThat(previews.get(0).getAlbumTitle()).isEqualTo("Album");
		verify(resourceRepository, never()).save(any());
		assertThat(tempDir.resolve("media").toFile()).doesNotExist();
	}

	@Test
	void previewFiles_flagsDuplicateWithoutParsingMetadata() {
		when(resourceRepository.findFirstByFilename("song.mp3")).thenReturn(new Resource());

		MultipartFile file = new MockMultipartFile("files", "song.mp3", "audio/mpeg", "song bytes".getBytes());

		List<UploadPreview> previews = resourceService.previewFiles(new MultipartFile[] { file });

		assertThat(previews.get(0).getStatus()).isEqualTo(UploadResult.Status.DUPLICATE);
		verifyNoInteractions(metadataParser);
	}

	@Test
	void previewTempFiles_listsFilesByRelativePath() throws Exception {
		Path album = Files.createDirectories(tempDir.resolve("temp/album"));
		Files.write(album.resolve("song.mp3"), "song bytes".getBytes());
		Files.write(album.resolve("cover.jpg"), "image".getBytes());
		when(metadataParser.parse(any(File.class))).thenReturn(new ParsedMetadata());

		List<UploadPreview> previews = resourceService.previewTempFiles();

		assertThat(previews).extracting(UploadPreview::getFilename)
				.containsExactly("album/cover.jpg", "album/song.mp3");
		assertThat(previews).extracting(UploadPreview::getStatus)
				.containsExactly(UploadResult.Status.UNSUPPORTED_TYPE, UploadResult.Status.UPLOADED);
	}

	@Test
	void uploadTempFiles_removesSourceOnlyAfterSuccessfulUpload() throws Exception {
		Path temp = Files.createDirectories(tempDir.resolve("temp"));
		Files.write(temp.resolve("song.mp3"), "song bytes".getBytes());
		when(resourceRepository.save(any(Resource.class))).thenAnswer(inv -> {
			Resource r = inv.getArgument(0);
			r.setId(1L);
			return r;
		});
		when(metadataParser.parse(anyString())).thenReturn(null);

		List<UploadResult> results = resourceService.uploadTempFiles(List.of("song.mp3"));

		assertThat(results.get(0).getStatus()).isEqualTo(UploadResult.Status.MISSING_METADATA);
		assertThat(temp.resolve("song.mp3")).exists();
	}

	@Test
	void deleteTempFiles_ignoresPathsOutsideTempFolder() throws Exception {
		Files.createDirectories(tempDir.resolve("temp"));
		Path outside = Files.write(tempDir.resolve("keep.mp3"), "bytes".getBytes());

		resourceService.deleteTempFiles(List.of("../keep.mp3"));

		assertThat(outside).exists();
	}
}
