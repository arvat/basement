package radio.controller;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import radio.model.User;
import radio.repository.UserRepository;

@Controller
public class AuthController {
	
	@Autowired UserRepository userRepository;
	
	@GetMapping("/signin")
	public String signin(Model model) {
		model.addAttribute("page", "signin");
		return "index";
	}
	
	@GetMapping("/signup")
	public String signup(
			Model model,
			@RequestParam(value = "token", required = false) String token) {
		model.addAttribute("token", token);
		model.addAttribute("page", "signup");
		return "index";
	}
	
	@PostMapping("/signup")
	public String signupSubmit(
	      @RequestParam(value = "username", required = false) String username,
	      @RequestParam(value = "password", required = false) String password,
	      @RequestParam(value = "passwordRepeat", required = false) String passwordRepeat,
	      @RequestParam(value = "token", required = false) String token) {

		if (token == null) {
			return "redirect:/signup?token-not-found=true";
		}
		
		User invitedBy = userRepository.findByToken(token);
		if (invitedBy == null) {
			return "redirect:/signup?token-not-found=true";
		} else {
			invitedBy.setToken(UUID.randomUUID().toString());
	    	userRepository.save(invitedBy);
		}
		
		if (password == null || passwordRepeat == null || !password.equals(passwordRepeat)) {
			return "redirect:/signup?password-not-match=true";
		}
		
		if (username == null || username.isBlank()) {
			return "redirect:/signup?user-exist=true";
		}
		
	    User user = userRepository.findByUsername(username);
	    if (user == null) {
	    	user = User.builder()
	    			.token(UUID.randomUUID().toString())
	    			.invitedBy(invitedBy != null ? invitedBy.getUsername() : null)
	    			.username(username)
	    			.password(new BCryptPasswordEncoder().encode(password))
	    			.build();
	    	userRepository.save(user);
	    } else {
	    	return "redirect:/signup?user-exist=true";
	    }
	    
	    return "redirect:/signin?user-created=true";
	}
}
