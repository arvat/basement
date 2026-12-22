package radio.controller;

import java.util.HashSet;
import java.util.Set;

import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import radio.model.Role;
import radio.model.User;
import radio.repository.RoleRepository;
import radio.repository.UserRepository;
import radio.service.PaginationService;
import radio.service.UserService;

@Controller
public class UserController {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private PaginationService paginationService;

	@Autowired
	private UserService userService;

	@ModelAttribute("page")
	public String page() {
		return "users";
	}

	@GetMapping("/users")
	public String userListPage(
			Model model,
			@RequestParam(value = "p", required = false) Integer userPage) {
		PageRequest pageRequest = paginationService.getPageRequest(userPage);
		Page<User> results = userRepository.findAllByOrderByUsernameAsc(pageRequest);

		model.addAttribute("users", results);
		model.addAttribute("servletPath", "/users");

		return "index";
	}

	@GetMapping("/users/{id}/view")
	public String userDetailsPage(Model model, @PathVariable long id) {
		User user = userRepository.findById(id).orElse(null);
		if (user == null) {
			return "redirect:/users";
		}

		model.addAttribute("page", "user");
		model.addAttribute("editedUser", user);
		model.addAttribute("allRoles", roleRepository.findAll());

		return "index";
	}

	@PostMapping("/users/{id}/reset-password")
	public String resetPassword(@PathVariable long id, RedirectAttributes redirectAttributes) {
		User user = userRepository.findById(id).orElse(null);
		if (user == null) {
			return "redirect:/users";
		}
		if (user.getUsername().equals(userService.getAuthUser().getUsername())) {
			return "redirect:/users/" + id + "/view?self-action-denied=true";
		}

		String tempPassword = RandomStringUtils.secure().nextAlphanumeric(12);
		user.setPassword(new BCryptPasswordEncoder().encode(tempPassword));
		userRepository.save(user);

		redirectAttributes.addFlashAttribute("tempPassword", tempPassword);
		return "redirect:/users/" + id + "/view";
	}

	@PostMapping("/users/{id}/status")
	public String updateStatus(@PathVariable long id, @RequestParam boolean enabled) {
		User user = userRepository.findById(id).orElse(null);
		if (user == null) {
			return "redirect:/users";
		}
		if (user.getUsername().equals(userService.getAuthUser().getUsername())) {
			return "redirect:/users/" + id + "/view?self-action-denied=true";
		}

		user.setEnabled(enabled);
		userRepository.save(user);

		return "redirect:/users/" + id + "/view?status-updated=true";
	}

	@PostMapping("/users/{id}/roles")
	public String updateRoles(@PathVariable long id, @RequestParam(value = "roles", required = false) String[] roleNames) {
		User user = userRepository.findById(id).orElse(null);
		if (user == null) {
			return "redirect:/users";
		}
		if (user.getUsername().equals(userService.getAuthUser().getUsername())) {
			return "redirect:/users/" + id + "/view?self-action-denied=true";
		}

		Set<Role> roles = new HashSet<>();
		if (roleNames != null) {
			for (String roleName : roleNames) {
				Role role = roleRepository.findByName(roleName);
				if (role != null) {
					roles.add(role);
				}
			}
		}
		user.setRoles(roles);
		userRepository.save(user);

		return "redirect:/users/" + id + "/view?roles-updated=true";
	}
}
