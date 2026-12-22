package radio.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import radio.model.User;
import radio.repository.UserRepository;
import radio.service.UserService;

@Controller
public class SettingsController {

	@Autowired UserService userService;

	@Autowired UserRepository userRepository;

	@ModelAttribute("page")
	public String page() {
		return "settings";
	}
	
	@GetMapping("/settings")
	public String settings(Model model) {
		model.addAttribute("user", userService.getAuthUser());
		return "index";
	}
	
	@GetMapping("/settings/delete-user")
	public String deleteUser() {
		User user = userService.getAuthUser();
		userRepository.delete(user);
		
		return "redirect:/signout";
	}
	
	@PostMapping("/settings/update-password")
	public String passwordSubmit(
	      @RequestParam(value = "current-password", required = false) String currentPassword,
	      @RequestParam(value = "new-password", required = false) String newPassword,
	      @RequestParam(value = "confirm-new-password", required = false) String confirmNewPassword) {
		
		User user = userService.getAuthUser();
		if (currentPassword == null || !new BCryptPasswordEncoder().matches(currentPassword, user.getPassword())) {
			return "redirect:/settings?wrong-current-password=true";
		}
		
		if (newPassword == null || confirmNewPassword == null || !newPassword.equals(confirmNewPassword)) {
			return "redirect:/settings?password-not-match=true";
		}
		
	    user.setPassword(new BCryptPasswordEncoder().encode(newPassword));
	    userRepository.save(user);
	    	
	    return "redirect:/settings?password-changed=true";
	}
	
	@PostMapping("/settings/user-profile")
	public String profileSubmit(
	      @RequestParam int theme) {

		User user = userService.getAuthUser();
	    user.setTheme(theme);
	    userRepository.save(user);
	    
	    return "redirect:/settings?profile-updated=true";
	}
	
}
