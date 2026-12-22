package radio.controller;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.commons.io.FilenameUtils;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import radio.model.storage.audio.Album;
import radio.model.storage.audio.Genre;
import radio.model.storage.audio.Track;
import radio.model.storage.audio.wamp.MetaData;
import radio.model.storage.audio.wamp.WampWrapper;
import radio.repository.AlbumRepository;
import radio.repository.ArtistRepository;
import radio.repository.GenreRepository;
import radio.repository.TrackRepository;
import radio.service.PaginationService;
import radio.service.ResourceService;
import radio.service.UploadPreview;
import radio.service.UploadResult;
import radio.service.UserService;

@Controller
public class AlbumController {
	
	@Autowired
	private ArtistRepository artistRepository;
	
	@Autowired
	private AlbumRepository albumRepository;
	
	@Autowired
	private TrackRepository trackRepository;
	
	@Autowired
	private PaginationService paginationService;
	
	@Autowired
	private GenreRepository genreRepository;
	
	@Autowired
	private ResourceService resourceService;
	
	@Autowired
	private UserService userService;
	
	@Value("${directory.recordings}")
	private String rec;
	
	@ModelAttribute("page")
	public String page() {
		return "albums";
	}
	
	@GetMapping("/albums")
	public String albumListPage(
			HttpServletRequest request,
			Model model,
			@RequestParam(value = "g", required = false) Long currentGenreId,
			@RequestParam(value = "p", required = false) Integer artistPage,
			@RequestParam(value = "q", required = false) String q) {
		PageRequest pageRequest = paginationService.getPageRequest(artistPage);
		Page<Album> results = null;
		if (q == null) {
			if (currentGenreId == null || currentGenreId.equals(0L)) {
				results = albumRepository.findAllByOrderByIdDesc(pageRequest);
			} else {
				results = albumRepository.findByGenresIdOrderByTitleAscReleaseYearAsc(currentGenreId, pageRequest);
			}
		} else {
			results = albumRepository.findDistinctByTitleContainingIgnoreCaseOrArtistNameContainingIgnoreCaseOrderByTitleAscReleaseYearAsc(pageRequest, q, q);
		}

		if (results != null && results.getTotalPages() >= pageRequest.getPageNumber()) { 
			model.addAttribute("albums", results);
		} else {
			return "redirect:/albums?p=" + results.getTotalPages();
		}
		
		model.addAttribute("q", q);
		model.addAttribute("currentGenreId", currentGenreId);
		model.addAttribute("servletPath", request.getServletPath());
		model.addAttribute("genres", genreRepository.findAll());

		return "index";
	}
	
	@ResponseBody
	@GetMapping("/albums/{id}")
	public List<WampWrapper> getAlbum(
			@PathVariable long id) {
		return getWampWrapper(trackRepository.findByAlbumIdOrderByNumber(id));
	}

	@GetMapping("/albums/{id}/view")
	public String albumDetailsPage(Model model, @PathVariable long id) {
		Album album = albumRepository.findById(id).orElse(null);
		if (album == null) {
			return "redirect:/albums";
		}

		List<Track> tracks = trackRepository.findByAlbumIdOrderByNumber(id);

		Map<Long, String> trackDurations = new HashMap<>();
		int totalSeconds = 0;
		for (Track track : tracks) {
			int seconds = readTrackDurationSeconds(track);
			if (seconds > 0) {
				trackDurations.put(track.getId(), formatDuration(seconds));
				totalSeconds += seconds;
			}
		}

		model.addAttribute("page", "album");
		model.addAttribute("album", album);
		model.addAttribute("tracks", tracks);
		model.addAttribute("trackDurations", trackDurations);
		model.addAttribute("totalDuration", totalSeconds > 0 ? formatDuration(totalSeconds) : null);
		model.addAttribute("queueAlbumId", id);

		return "index";
	}

	private int readTrackDurationSeconds(Track track) {
		try {
			AudioFile audioFile = AudioFileIO.read(new File(track.getResource().getPath()));
			return audioFile.getAudioHeader().getTrackLength();
		} catch (Exception e) {
			return 0;
		}
	}

	private String formatDuration(int totalSeconds) {
		int minutes = totalSeconds / 60;
		int seconds = totalSeconds % 60;
		return minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
	}
	
	@ResponseBody
	@GetMapping("/albums/random")
	public List<WampWrapper> getRandomAlbum(Model model) {
		return getWampWrapper(trackRepository.getRandomTracks());
	}
	
	private List<WampWrapper> getWampWrapper(List<Track> tracks) {
		List<WampWrapper> wampWrapperList = new ArrayList<>();
		for (Track track : tracks) {
			Album album = track.getAlbum();

			MetaData metaData = new MetaData();
			metaData.setArtist(track.getArtist() != null ? track.getArtist().getName() : null);
			metaData.setTitle(track.getTitle());
			if (album != null) {
				metaData.setAlbum(album.getTitle());
				if (album.getCoverResource() != null) {
					metaData.setCoverUrl("/resource/" + album.getCoverResource().getId() + ".jpg");
				}
			}
			WampWrapper wampWrapper = new WampWrapper();
			wampWrapper.setMetaData(metaData);
			String extension = FilenameUtils.getExtension(track.getResource().getPath());
			wampWrapper.setUrl("/resource/" + track.getResource().getId() + "." + extension);
			wampWrapperList.add(wampWrapper);
		}
		return wampWrapperList;
	}
	
	@PostMapping("/albums")
	public String albumAction(
			@RequestParam String action,
			@RequestParam(value = "album-id", required = false) Long[] albumIdList,
			HttpServletResponse response) throws IOException {
		if (action.equals("DOWNLOAD")) {
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
			String timestamp = LocalDateTime.now().format(formatter);
			
			response.setContentType("application/zip");
			response.setHeader("Content-Disposition", "attachment;filename=\"export_" + timestamp + ".zip\"");
			try (ZipOutputStream zipOut = new ZipOutputStream(response.getOutputStream())) {
				for (Long albumId : albumIdList) {
					Optional<Album> album = albumRepository.findById(albumId);
					if (album.isPresent()) {
			        	for (Track track : album.get().getTracks()) {		        			
			                File file = new File(track.getResource().getPath());
			                if (file.exists() && file.isFile()) {
			                    try (FileInputStream fis = new FileInputStream(file)) {
			                        ZipEntry zipEntry = new ZipEntry(album.get().getTitle() + "/" + track.getResource().getFilename());
			                        zipOut.putNextEntry(zipEntry);
	
			                        byte[] bytes = new byte[1024];
			                        int length;
			                        while ((length = fis.read(bytes)) >= 0) {
			                            zipOut.write(bytes, 0, length);
			                        }
			                        zipOut.closeEntry();
			                    }
			                }
			        	}
					}
				}
			}
		}
		
		if (action.equals("DELETE")) {
			for (Long albumId : albumIdList) {
				Optional<Album> album = albumRepository.findById(albumId);
				if (album.isPresent()) {
					if (album.get().getUploadedBy().equals(userService.getAuthUser().getUsername())) {
						Set<Long> genreIdListToRemove = new HashSet<>();
						if (album.get().getGenres() != null) {
							for (Genre genre : album.get().getGenres()) {
								genreIdListToRemove.add(genre.getId());
							}
						}

						Set<Long> artistIdListToRemove = new HashSet<>();
						for (Track track : album.get().getTracks()) {
							if (track.getArtist() != null) {
								artistIdListToRemove.add(track.getArtist().getId());
							}
						}

						albumRepository.deleteById(albumId);

						for (Long genreId : genreIdListToRemove) {
							if (albumRepository.countByGenresId(genreId) == 0) {
								genreRepository.deleteById(genreId);
							}
						}

						for (Long artistId : artistIdListToRemove) {
							if (trackRepository.countByArtistId(artistId) == 0) {
								artistRepository.deleteById(artistId);
							}
						}
					}
				}
			}
		}
		
	    return "redirect:/albums";
	}
	
	@GetMapping("/upload")
	public String uploadPage(Model model) {
		model.addAttribute("page", "upload");
		model.addAttribute("tempFiles", resourceService.previewTempFiles());
		model.addAttribute("tempDirPath", resourceService.getTempDirPath());
		return "index";
	}

	@PostMapping("/albums/upload/temp")
	public String uploadTemp(
			@RequestParam String action,
			@RequestParam(value = "temp-file", required = false) List<String> tempFiles,
			RedirectAttributes redirectAttributes) {
		if (action.equals("UPLOAD")) {
			List<UploadResult> results = resourceService.uploadTempFiles(tempFiles);
			results.sort(Comparator.comparing(r -> r.getStatus() != UploadResult.Status.UPLOADED));
			redirectAttributes.addFlashAttribute("uploadResults", results);
		}
		if (action.equals("DELETE")) {
			resourceService.deleteTempFiles(tempFiles);
		}
		return "redirect:/upload";
	}

	@PostMapping("/albums/upload")
	public String upload(@RequestParam MultipartFile[] files, RedirectAttributes redirectAttributes) {
		List<UploadResult> results = resourceService.uploadFiles(files);
		results.sort(Comparator.comparing(r -> r.getStatus() != UploadResult.Status.UPLOADED));
		redirectAttributes.addFlashAttribute("uploadResults", results);
        return "redirect:/upload";
    }

	@ResponseBody
	@PostMapping("/albums/upload/preview")
	public List<UploadPreview> uploadPreview(@RequestParam MultipartFile[] files) {
		return resourceService.previewFiles(files);
	}

	@PostMapping("/albums/{id}/cover")
	public String uploadCover(@PathVariable long id, @RequestParam MultipartFile file) throws IOException {
		Album album = albumRepository.findById(id).orElse(null);
		if (album != null && !file.isEmpty()) {
			resourceService.replaceCoverArt(file, album);
		}
		return "redirect:/albums/" + id + "/view";
	}

	@PostMapping("/albums/{id}/cover/delete")
	public String deleteCover(@PathVariable long id) {
		Album album = albumRepository.findById(id).orElse(null);
		if (album != null) {
			resourceService.deleteCoverArt(album);
		}
		return "redirect:/albums/" + id + "/view";
	}
}
