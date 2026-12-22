package radio.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import radio.model.storage.audio.Album;
import radio.repository.AlbumRepository;
import radio.repository.ArtistRepository;
import radio.repository.TrackRepository;

@Controller
public class DashboardController {
	
	@Autowired
	private TrackRepository trackRepository;

	@Autowired
	private AlbumRepository albumRepository;
	
	@Autowired
	private ArtistRepository artistRepository;
	
	@ModelAttribute("page")
	public String sidebarPage() {
		return "home";
	}
	
	@ModelAttribute("album")
	public Album randomTracks() {
		Album album = new Album();
		album.setTracks(trackRepository.getRandomTracks());
		return album;
	}
	
	@GetMapping("/")
	public String aboutPage(Model model) {
		model.addAttribute("albums", albumRepository.count());
		model.addAttribute("artists", artistRepository.count());
		model.addAttribute("tracks", trackRepository.count());
		model.addAttribute("playRandom", true);
		return "index.html";
	}
}
