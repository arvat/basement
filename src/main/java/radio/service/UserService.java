package radio.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import radio.model.User;
import radio.repository.UserRepository;

@Service
public class UserService {
	
	@Autowired
	private UserRepository userRepository;

	public User getAuthUser() {
		if (SecurityContextHolder.getContext().getAuthentication() != null) {
			return userRepository.findByUsername(SecurityContextHolder.getContext().getAuthentication().getName());
		}
		return null;
	}
}