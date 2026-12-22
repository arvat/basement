package radio.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import radio.model.User;
import radio.service.UserService;

@ControllerAdvice
public class ThymeleafConfig {

  @Autowired private UserService userService;

  	@ModelAttribute("currentUser")
	public User getCurrentUser() {
  		return userService.getAuthUser();
	}

}
